package dev.visorcompat.tacz.server;

import dev.visorcompat.tacz.physical.Handling.Phase;
import dev.visorcompat.tacz.physical.Handling.Target;
import dev.visorcompat.tacz.physical.MagazineReservation;
import java.util.HashMap;
import java.util.Map;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static dev.visorcompat.tacz.physical.MagazineReservation.*;

class PhysicalItemSessionTest {
    static final class Item {
        int count;
        boolean loaded = true;
        final Map<String, Integer> tags = new HashMap<>();
        Item(int count) { this.count = count; }
    }

    static final MagazineReservation.Storage<Item> STORE = new MagazineReservation.Storage<>() {
        public int count(Item item) { return item.count; }
        public void count(Item item, int n) { item.count = n; }
        public Integer read(Item item, String key) { return item.tags.get(key); }
        public void save(Item item, String key, int value) { item.tags.put(key, value); }
        public void clear(Item item, String key) { item.tags.remove(key); }
    };

    private static PhysicalItemSession<Item> session(MagazineReservation mode, Item item) {
        return new PhysicalItemSession<>(2, item, mode, STORE);
    }

    @Test void repeatedRemovalCannotOverwriteReservation() {
        for (var mode : values()) {
            var s = session(mode, new Item(16));
            var position = new Vector3f();
            s.begin(Target.MAGAZINE, position);
            position.y = -.04f;
            assertFalse(s.moveMagazine(position));
            assertEquals(8, s.progress(position, 14));
            position.y = -.1f;
            assertTrue(s.moveMagazine(position));
            assertEquals(Phase.OLD_MAG, s.phase);
            assertFalse(s.removeMagazine());
            assertEquals(16, s.stack.tags.get(mode.key));
            assertEquals(0, s.stack.count);
            assertTrue(s.stack.loaded);
            s.finish(true);
            assertFalse(s.held);
            assertEquals(Phase.NO_MAG, s.phase);
            assertEquals(0, s.progress(position, 14));
        }
    }

    @Test void disconnectRestoresExactlyOnceEvenWithStaleSession() {
        for (var mode : values()) {
            var s = session(mode, new Item(7));
            assertTrue(s.removeMagazine());
            s.stack.loaded = false;
            var resumed = session(mode, s.stack);
            assertEquals(Phase.NO_MAG, resumed.phase);
            assertTrue(mode.restore(STORE, s.stack));
            assertFalse(s.restore());
            assertFalse(resumed.restore());
            assertFalse(s.stack.loaded);
            assertEquals(7, s.stack.count);
            assertTrue(s.stack.tags.isEmpty());
        }
    }

    @Test void canceledInsertionKeepsReservationUntilCommit() {
        for (var mode : values()) {
            var s = session(mode, new Item(12));
            s.removeMagazine();
            s.begin(Target.POUCH, new Vector3f());
            assertEquals(Phase.NEW_MAG, s.phase);
            s.finish(false);
            assertEquals(Phase.NO_MAG, s.phase);
            assertTrue(s.removed());
            s.begin(Target.POUCH, new Vector3f());
            assertTrue(s.commitInsertion(2, s.stack));
            assertFalse(s.commitInsertion(2, s.stack));
            s.inserted(true);
            assertEquals(Phase.READY, s.phase);
            assertFalse(s.held);
            assertFalse(s.removed());
            assertEquals(12, s.stack.count);
        }
    }

    @Test void staleReloadEventCannotCommitToReplacementOrWrongSlot() {
        for (var mode : values()) {
            var s = session(mode, new Item(6));
            s.removeMagazine();
            assertFalse(s.commitInsertion(2, s.stack));
            s.begin(Target.POUCH, new Vector3f());
            var replacement = new Item(6);
            assertFalse(s.commitInsertion(2, replacement));
            assertFalse(s.commitInsertion(5, s.stack));
            assertTrue(s.removed());
            assertEquals(0, s.stack.count);
            assertEquals(6, replacement.count);
            assertTrue(s.restore());
            assertEquals(6, s.stack.count);
        }
    }

    @Test void malformedTotalCannotCrashJoinOrWrapCount() {
        var item = new Item(1);
        item.tags.put(SINGLE.key, Integer.MAX_VALUE);
        assertFalse(SINGLE.restore(STORE, item));
        assertEquals(1, item.count);
        assertTrue(SINGLE.present(STORE, item));
    }

    @Test void canceledInputResetsMotionButKeepsOriginalItemState() {
        for (var mode : values()) {
            var s = session(mode, new Item(10));
            s.begin(Target.MAGAZINE, new Vector3f());
            s.begin(Target.RACK, new Vector3f(1,1,1));
            assertEquals(Phase.REMOVING, s.phase);
            s.finish(false);
            assertEquals(Phase.NEED_RACK, s.phase);
            assertFalse(s.removed());
            assertEquals(10, s.stack.count);
            s.removeMagazine();
            s.begin(Target.RACK, new Vector3f());
            assertEquals(Phase.RACKING_EMPTY, s.phase);
            s.pulled = true;
            s.previous = new Vector3f();
            s.finish(true);
            assertEquals(Phase.NO_MAG, s.phase);
            assertNull(s.previous);
            assertFalse(s.pulled);
            assertFalse(s.held);
        }
    }

    @Test void identicalItemsAndReplacementsStayIndependent() {
        var a = session(DUAL, new Item(7));
        var b = new PhysicalItemSession<>(6, new Item(7), DUAL, STORE);
        a.removeMagazine();
        b.removeMagazine();
        var replacement = new Item(7);
        assertFalse(a.owns(2, replacement));
        assertFalse(a.owns(6, b.stack));
        assertFalse(DUAL.restore(STORE, replacement));
        assertTrue(a.restore());
        assertEquals(7, replacement.count);
        assertEquals(7, a.stack.count);
        assertEquals(0, b.stack.count);
        assertTrue(b.removed());
        assertTrue(b.restore());
        assertEquals(7, b.stack.count);
    }

    @Test void oldSavesAndModeSwitchRespectZeroAndMarkerOwnership() {
        var item = new Item(0);
        item.tags.put("visor_tacz_reserved_magazine", 0);
        assertTrue(session(SINGLE, item).removed());
        assertFalse(DUAL.restore(STORE, item));
        assertFalse(DUAL.reserve(STORE, item));
        assertTrue(SINGLE.restore(STORE, item));
        assertEquals(0, item.count);
        item.tags.put("visor_tacz_dual_reserved_magazine", 8);
        assertFalse(SINGLE.restore(STORE, item));
        assertTrue(DUAL.restore(STORE, item));
        assertEquals(8, item.count);
        assertTrue(SINGLE.reserve(STORE, item));
        assertFalse(DUAL.restore(STORE, item));
        assertTrue(SINGLE.restore(STORE, item));
        assertEquals(8, item.count);
    }
}
