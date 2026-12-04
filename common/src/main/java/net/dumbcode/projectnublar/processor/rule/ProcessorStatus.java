package net.dumbcode.projectnublar.processor.rule;

/** Processor status chip priority and whole-minute and second countdown. */
public final class ProcessorStatus {
    private static final int TICKS_PER_SECOND = 20;
    private static final int SECONDS_PER_MINUTE = 60;

    /** Message shown on the status chip. */
    public enum Kind {
        INSERT_FILTER,
        ADD_WATER,
        INSERT_TEST_TUBE,
        INSERT_FOSSIL,
        PROCESSING,
        DONE
    }

    /**
     * Supplies available for the next run.
     *
     * @param filter whether a filter is present
     * @param water whether the tank holds enough water for one run
     * @param testTube whether an empty test tube is present
     * @param fossil whether an extractable input is present
     */
    public record Inputs(boolean filter, boolean water, boolean testTube, boolean fossil) {}

    private ProcessorStatus() {
        throw new AssertionError();
    }

    /** Returns the running status, completed output, or first missing supply in priority order. */
    public static Kind of(Inputs inputs, boolean dnaTubeInGrid) {
        if (inputs.filter() && inputs.water() && inputs.testTube() && inputs.fossil()) {
            return Kind.PROCESSING;
        }
        if (dnaTubeInGrid) {
            return Kind.DONE;
        }
        if (!inputs.filter()) {
            return Kind.INSERT_FILTER;
        }
        if (!inputs.water()) {
            return Kind.ADD_WATER;
        }
        if (!inputs.testTube()) {
            return Kind.INSERT_TEST_TUBE;
        }
        return Kind.INSERT_FOSSIL;
    }

    /** Returns the minutes in the countdown after rounding up to a whole second. */
    public static int minutesLeft(int ticksLeft) {
        return totalSecondsLeft(ticksLeft) / SECONDS_PER_MINUTE;
    }

    /** Returns the seconds remaining after the displayed minutes have been counted. */
    public static int secondsLeft(int ticksLeft) {
        return totalSecondsLeft(ticksLeft) % SECONDS_PER_MINUTE;
    }

    private static int totalSecondsLeft(int ticksLeft) {
        return Math.ceilDiv(Math.max(0, ticksLeft), TICKS_PER_SECOND);
    }
}
