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

    private ProcessorStatus() {
        throw new AssertionError();
    }

    /**
     * Returns processing when all four supplies are present. With a missing supply, returns done if
     * a DNA tube lies in the output grid. Otherwise requests the first missing filter, water, test
     * tube or fossil, in that order.
     *
     * @param filter whether a filter is installed
     * @param water whether the tank holds enough water for one run
     * @param testTube whether the test tube input is filled
     * @param fossil whether the fossil input is filled
     * @param dnaTubeInGrid whether the output grid contains a DNA tube
     * @return the status to show on the Processor chip
     */
    public static Kind of(
            boolean filter,
            boolean water,
            boolean testTube,
            boolean fossil,
            boolean dnaTubeInGrid) {
        if (filter && water && testTube && fossil) {
            return Kind.PROCESSING;
        }
        if (dnaTubeInGrid) {
            return Kind.DONE;
        }
        if (!filter) {
            return Kind.INSERT_FILTER;
        }
        if (!water) {
            return Kind.ADD_WATER;
        }
        if (!testTube) {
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
