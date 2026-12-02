package net.dumbcode.projectnublar.machine.rule;

/**
 * A run's progress as a per-mille fraction, 0 to 1,000. The menu syncs this value, never raw
 * ticks: {@code ContainerData} sends signed 16-bit values, and a run can take longer than 32,767
 * ticks (the 30-minute Incubator run takes 36,000).
 */
public final class MachineProgress {
    /** The per-mille value of a finished run. */
    public static final int FULL = 1000;

    private MachineProgress() {
        throw new AssertionError("No instances");
    }

    /**
     * Returns the share of a run that is done, in thousandths, rounded down. It works for any run
     * time up to {@link Integer#MAX_VALUE} ticks.
     *
     * @param progressTicks the ticks done; a value below 0 gives 0 and a value above the run time
     *                      gives {@link #FULL}
     * @param runTimeTicks  the ticks of the whole run, at least 1
     * @return {@code progressTicks * 1000 / runTimeTicks}, 0 to 1,000
     * @throws IllegalArgumentException if {@code runTimeTicks} is below 1
     */
    public static int perMille(int progressTicks, int runTimeTicks) {
        if (runTimeTicks < 1) {
            throw new IllegalArgumentException("run time " + runTimeTicks + " ticks is below 1");
        }
        // long: progressTicks * 1000 leaves the int range above about 2.1 million ticks.
        return Math.clamp(progressTicks * (long) FULL / runTimeTicks, 0, FULL);
    }
}
