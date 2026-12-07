package net.dumbcode.projectnublar.processor.rule;

/** DNA yield multiplier supplied by a Processor filter as it wears. */
public final class FilterBoost {
    private static final double WORN_BOOST_FRACTION = 0.25;

    private FilterBoost() {
        throw new AssertionError();
    }

    /** Returns the unused fraction of the filter, or one for a filter without durability. */
    public static double remainingFraction(int runsUsed, int durabilityRuns) {
        if (durabilityRuns <= 0) {
            return 1.0;
        }
        return 1.0 - (double) Math.clamp(runsUsed, 0, durabilityRuns) / durabilityRuns;
    }

    /** Returns the yield multiplier for a fresh-filter boost and its remaining fraction. */
    public static double multiplier(double boost, double remainingFraction) {
        return 1.0
                + boost * (WORN_BOOST_FRACTION + (1.0 - WORN_BOOST_FRACTION) * remainingFraction);
    }
}
