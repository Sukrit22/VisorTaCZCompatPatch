package dev.visorcompat.tacz.physical;

/** An inventory replacement must never inherit the displaced item's session. */
public abstract class ItemHandlingSession<T> {
    public final int slot;
    public final T stack;

    protected ItemHandlingSession(int slot, T stack) {
        this.slot = slot;
        this.stack = stack;
    }

    public final boolean owns(int selectedSlot, T current) {
        return selectedSlot == slot && current == stack;
    }
}
