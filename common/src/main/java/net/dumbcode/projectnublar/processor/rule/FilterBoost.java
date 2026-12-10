package net.dumbcode.projectnublar.processor.rule;

/**
 * DNA yield multiplier of a Processor filter, and the run that wears the filter out. Wear shortens
 * a filter's life but never lowers its boost (D556), so one fossil on one filter type always gives
 * the same percent.
 */
public final class FilterBoost {
    private FilterBoost() {
        throw new AssertionError();
    }

    /** Returns the yield multiplier of a filter whose type adds this boost, at any wear. */
    public static double multiplier(double boost) {
        return 1.0 + boost;
    }

    /**
     * Returns whether the run after {@code runsUsed} completed runs is the filter's last: that run
     * breaks it. A filter at or past a lowered limit has one last run.
     */
    public static boolean isLastRun(int runsUsed, int durabilityRuns) {
        return runsUsed >= durabilityRuns - 1;
    }
}
