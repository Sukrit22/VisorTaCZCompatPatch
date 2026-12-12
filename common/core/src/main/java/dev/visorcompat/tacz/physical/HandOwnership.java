package dev.visorcompat.tacz.physical;

/** Slot -1 is an unassigned Visor offhand. A stowed item keeps its slot, not the hand. */
public final class HandOwnership {
    private HandOwnership() {}

    public enum Content { EMPTY, PROFILED, OTHER }

    /** Bind a press to both slots and its original hand until release. */
    public record Claim(int ownerHand, int ownerSlot, int helperSlot) {
        public boolean matches(int hand, int owner, int helper) {
            return ownerHand == hand && ownerSlot == owner && helperSlot == helper;
        }
    }

    public static boolean permits(boolean dual, Content content) {
        return content == Content.EMPTY || (dual && content == Content.PROFILED);
    }

    public static boolean canAssist(int ownerSlot, int helperSlot, boolean ownerHeld, boolean helperHeld,
                                    Content selected, Content vanillaOffhand) {
        return ownerHeld && !helperHeld && ownerSlot >= 0 && ownerSlot < 9
            && helperSlot >= -1 && helperSlot < 9 && helperSlot != ownerSlot
            && (helperSlot != -1 || selected == Content.EMPTY)
            && permits(true, selected) && permits(true, vanillaOffhand);
    }

    public static boolean sameBinding(int boundMain, int boundOff, int selectedMain, int selectedOff) {
        return boundMain == selectedMain && boundOff == selectedOff;
    }
}
