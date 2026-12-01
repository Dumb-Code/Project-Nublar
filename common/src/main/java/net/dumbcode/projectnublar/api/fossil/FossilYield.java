package net.dumbcode.projectnublar.api.fossil;

/** Stateless DNA yield calculation for one fossil piece. */
public final class FossilYield {
    private FossilYield() {
        throw new AssertionError("No instances");
    }

    /** Returns the yield fraction, including the multiplier for a special piece. */
    public static double fraction(double yieldPercent, boolean special, double specialMultiplier) {
        double fraction = yieldPercent / 100;
        return special ? fraction * specialMultiplier : fraction;
    }
}
