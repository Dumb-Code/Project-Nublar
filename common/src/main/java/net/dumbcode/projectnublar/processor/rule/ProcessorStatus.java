package net.dumbcode.projectnublar.processor.rule;

import net.dumbcode.projectnublar.machine.rule.MachineIssue;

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
        DONE,
        /** All four supplies are in, but the machine has too little energy to go on (D531). */
        NO_POWER,
        /** All four supplies are in, but the output grid has no room for the tube (D531). */
        OUTPUT_FULL
    }

    private ProcessorStatus() {
        throw new AssertionError();
    }

    /**
     * Returns processing when all four supplies are present, unless a fault holds the run: then
     * {@code NO_POWER} while that issue bit is set, else {@code OUTPUT_FULL} while that one is set,
     * as in the fault order of {@link MachineIssue}. With a missing supply, returns done if a DNA
     * tube lies in the output grid. Otherwise requests the first missing filter, water, test tube
     * or fossil, in that order.
     *
     * @param filter whether a filter is installed
     * @param water whether the tank holds enough water for one run
     * @param testTube whether the test tube input is filled
     * @param fossil whether the fossil input is filled
     * @param dnaTubeInGrid whether the output grid contains a DNA tube
     * @param issueMask the machine's issue mask, one bit per {@link MachineIssue}
     * @return the status to show on the Processor chip
     */
    public static Kind of(
            boolean filter,
            boolean water,
            boolean testTube,
            boolean fossil,
            boolean dnaTubeInGrid,
            int issueMask) {
        if (filter && water && testTube && fossil) {
            if (has(issueMask, MachineIssue.NO_POWER)) {
                return Kind.NO_POWER;
            }
            return has(issueMask, MachineIssue.OUTPUT_FULL) ? Kind.OUTPUT_FULL : Kind.PROCESSING;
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

    private static boolean has(int issueMask, MachineIssue issue) {
        return (issueMask & (1 << issue.bit())) != 0;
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
