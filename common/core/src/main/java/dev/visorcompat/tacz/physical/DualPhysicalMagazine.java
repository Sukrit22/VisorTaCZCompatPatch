package dev.visorcompat.tacz.physical;

/** Eligibility rules for the current dual Physical rollout. */
public final class DualPhysicalMagazine {
    private DualPhysicalMagazine() {}
    public static boolean supported(String id){return "tacz:glock_17".equals(id);}
    public static boolean free(boolean gunHeld,boolean otherHeld,boolean otherAllowed){return gunHeld&&!otherHeld&&otherAllowed;}
    public static boolean canFire(boolean manipulating,boolean locked,boolean jammed,Chamber chamber){return !manipulating&&!locked&&!jammed&&chamber.loaded();}
}
