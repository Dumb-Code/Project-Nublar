package net.dumbcode.projectnublar.processor.rule;

/**
 * DNA yield multiplier of a Processor filter, and the run that wears the filter out. Wear shortens
 * a filter's life but never lowers its boost (D556), so one fossil on one filter type always gives
 * the same percent.
 */
public final class FilterBoost {
    /**
     * The smallest genome fraction in a tube: 1 %. Rounding takes a small amber yield to 0, and a
     * tube of 0 % shows no DNA line.
     */
    public static final double MIN_TUBE_YIELD = 0.01;

    private FilterBoost() {
        throw new AssertionError();
    }

    /** Returns the yield multiplier of a filter whose type adds this boost, at any wear. */
    public static double multiplier(double boost) {
        return 1.0 + boost;
    }

    /**
     * Returns the genome fraction of the tube that a run makes: the input yield times the filter's
     * multiplier, at most the whole genome, rounded, and at least {@link #MIN_TUBE_YIELD}.
     *
     * @param inputYield the genome fraction of the input
     * @param boost the boost of the filter's type
     * @param rounding the configured rounding
     */
    public static double tubeYield(double inputYield, double boost, DnaRounding rounding) {
        return Math.max(
                MIN_TUBE_YIELD, rounding.apply(Math.min(1.0, inputYield * multiplier(boost))));
    }

    /**
     * Returns whether the run after {@code runsUsed} completed runs is the filter's last: that run
     * breaks it. A filter at or past a lowered limit has one last run.
     */
    public static boolean isLastRun(int runsUsed, int durabilityRuns) {
        return runsUsed >= durabilityRuns - 1;
    }
}
