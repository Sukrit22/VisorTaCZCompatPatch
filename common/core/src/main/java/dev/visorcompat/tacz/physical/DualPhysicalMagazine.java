package dev.visorcompat.tacz.physical;

/** Eligibility rules for the current dual Physical rollout. */
public final class DualPhysicalMagazine {
    private DualPhysicalMagazine() {}
    public static boolean canFire(boolean manipulating,boolean locked,boolean jammed,Chamber chamber){return !manipulating&&!locked&&!jammed&&chamber.loaded();}
}
