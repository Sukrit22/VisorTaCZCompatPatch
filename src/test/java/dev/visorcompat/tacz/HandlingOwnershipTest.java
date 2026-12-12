package dev.visorcompat.tacz;

import dev.visorcompat.tacz.client.CompatSettings.Grab;
import dev.visorcompat.tacz.client.CompatSettings.HandlingMode;
import dev.visorcompat.tacz.physical.ItemHandlingSession;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class HandlingOwnershipTest {
    @Test void physicalKeepsHotbarFreeForEitherContextBinding() {
        for (Grab grab : Grab.values()) {
            assertFalse(HandlingMode.PHYSICAL.assistsWith(2, grab));
            assertTrue(HandlingMode.PHYSICAL.assistsWith(grab == Grab.USE ? 1 : 0, grab));
            assertFalse(HandlingMode.PHYSICAL.assistsWith(grab == Grab.USE ? 0 : 1, grab));
            assertTrue(HandlingMode.ADVANCED.assistsWith(2, grab));
            for (int action = 0; action < 3; action++) assertFalse(HandlingMode.BUTTON.assistsWith(action, grab));
        }
        assertTrue(HandlingMode.PHYSICAL.equipsSelectedItem());
        assertFalse(HandlingMode.ADVANCED.equipsSelectedItem());
        assertFalse(HandlingMode.BUTTON.equipsSelectedItem());
    }

    @Test void identicalLookingItemsKeepSeparateSessionOwners() {
        String first = new String("same profile");
        String replacement = new String("same profile");
        var left = new ItemHandlingSession<String>(1, first) {};
        var right = new ItemHandlingSession<String>(6, replacement) {};
        assertTrue(left.owns(1, first));
        assertFalse(left.owns(1, replacement));
        assertFalse(left.owns(6, first));
        assertTrue(right.owns(6, replacement));
    }
}
