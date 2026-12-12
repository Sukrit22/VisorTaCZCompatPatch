package dev.visorcompat.tacz.physical;

/** The item owns the reservation. A session never caches a second copy of its value. */
public enum MagazineReservation {
    SINGLE("visor_tacz_reserved_magazine"),
    DUAL("visor_tacz_dual_reserved_magazine");

    public final String key;

    MagazineReservation(String key) { this.key = key; }

    public interface Storage<T> {
        int count(T item);
        void count(T item, int value);
        /** Null means absent. A saved zero is still a reservation. */
        Integer read(T item, String key);
        void save(T item, String key, int value);
        void clear(T item, String key);
    }

    public <T> boolean present(Storage<T> storage, T item) {
        return storage.read(item, key) != null;
    }

    public <T> boolean reserve(Storage<T> storage, T item) {
        if (SINGLE.present(storage, item) || DUAL.present(storage, item)) return false;
        storage.save(item, key, Math.max(0, storage.count(item)));
        storage.count(item, 0);
        return true;
    }

    /** Consume only our own marker, including when recovering without a live session. */
    public <T> boolean restore(Storage<T> storage, T item) {
        Integer saved = storage.read(item, key);
        if (saved == null) return false;
        // Never crash world join on a corrupt old marker or wrap the native count.
        long total = (long) storage.count(item) + Math.max(0, saved);
        if (total < 0 || total > Integer.MAX_VALUE) return false;
        storage.count(item, (int) total);
        storage.clear(item, key);
        return true;
    }
}
