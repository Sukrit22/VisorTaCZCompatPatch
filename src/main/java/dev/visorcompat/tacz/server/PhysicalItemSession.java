package dev.visorcompat.tacz.server;

import dev.visorcompat.tacz.physical.Handling;
import dev.visorcompat.tacz.physical.Handling.Phase;
import dev.visorcompat.tacz.physical.Handling.Target;
import dev.visorcompat.tacz.physical.ItemHandlingSession;
import dev.visorcompat.tacz.physical.MagazineReservation;
import org.joml.Vector3f;
import org.joml.Vector3fc;

/** One item, one interaction. Input edges, operators and feedback belong to the caller. */
class PhysicalItemSession<T> extends ItemHandlingSession<T> {
    private final MagazineReservation reservation;
    private final MagazineReservation.Storage<T> storage;
    Phase phase = Phase.READY, rackFrom = Phase.READY;
    boolean held, pulled, shot;
    final Vector3f start = new Vector3f();
    Vector3f previous;

    PhysicalItemSession(int slot, T item, MagazineReservation reservation, MagazineReservation.Storage<T> storage) {
        super(slot, item);
        this.reservation = reservation;
        this.storage = storage;
        if (removed()) phase = Phase.NO_MAG;
    }

    final boolean removed() { return reservation.present(storage, stack); }

    final boolean restore() { return reservation.restore(storage, stack); }

    final boolean commitInsertion(int currentSlot, T currentItem) {
        return phase == Phase.NEW_MAG && owns(currentSlot, currentItem) && restore();
    }

    final boolean removeMagazine() {
        if (!reservation.reserve(storage, stack)) return false;
        phase = held && phase == Phase.REMOVING ? Phase.OLD_MAG : Phase.NO_MAG;
        return true;
    }

    final boolean moveMagazine(Vector3fc local) {
        return held && phase == Phase.REMOVING && Handling.magazinePulled(start, local) && removeMagazine();
    }

    final void begin(Target target, Vector3fc local) {
        if (held) return;
        switch (target) {
            case MAGAZINE -> {
                if (phase != Phase.READY && phase != Phase.NEED_RACK) return;
                phase = Phase.REMOVING;
            }
            case POUCH -> {
                if (phase != Phase.NO_MAG) return;
                phase = Phase.NEW_MAG;
            }
            case RACK -> {
                rackFrom = phase;
                phase = rackFrom == Phase.NO_MAG ? Phase.RACKING_EMPTY : Phase.RACKING;
            }
            case CASING -> { rackFrom = phase; phase = Phase.PLUCKING; }
            case SUPPORT -> phase = Phase.SUPPORT;
            default -> { return; }
        }
        held = true;
        pulled = false;
        previous = null;
        start.set(local);
    }

    /** Complete or cancel a gesture after route-specific validation and effects. */
    final void finish(boolean ready) {
        held = false;
        pulled = false;
        previous = null;
        phase = switch (phase) {
            case OLD_MAG, NEW_MAG -> Phase.NO_MAG;
            case RACKING_EMPTY -> Phase.NO_MAG;
            case REMOVING, RACKING, SUPPORT -> ready ? Phase.READY : Phase.NEED_RACK;
            case PLUCKING -> rackFrom;
            default -> phase;
        };
    }

    final void inserted(boolean ready) {
        finish(ready);
        phase = ready ? Phase.READY : Phase.NEED_RACK;
        rackFrom = phase;
    }

    final int progress(Vector3fc local, int limit) {
        if (!held || local == null) return 0;
        float travel = Handling.racking(phase) ? local.z() - start.z :
            phase == Phase.REMOVING ? start.y - local.y() : 0;
        return Math.min(limit, Math.max(0, Math.round(travel * 200)));
    }
}
