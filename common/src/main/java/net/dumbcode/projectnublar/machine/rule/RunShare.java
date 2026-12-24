package net.dumbcode.projectnublar.machine.rule;

/**
 * The work done in one run. A speed change affects only the next paid tick. Keep the share until
 * the run ends and round only for display.
 */
public final class RunShare {
    /** One complete run. Even the longest run of 11,520,000 ticks has room for rounding. */
    public static final long FULL = 1L << 50;

    private RunShare() {
        throw new AssertionError("No instances");
    }

    /**
     * Returns the work of one paid tick. Rounding up reaches the end on tick N. The previous tick
     * cannot reach it while {@code N * (N - 1) < FULL}.
     *
     * @throws IllegalArgumentException if the run takes less than one tick
     */
    public static long perTick(int runTimeTicks) {
        if (runTimeTicks < 1) {
            throw new IllegalArgumentException("Run time below one tick: " + runTimeTicks);
        }
        return Math.ceilDiv(FULL, runTimeTicks);
    }

    /**
     * Returns the work of the given ticks, limited to zero through the last incomplete tick.
     *
     * @throws IllegalArgumentException if the run takes less than one tick
     */
    public static long ofTicks(int ticks, int runTimeTicks) {
        long step = perTick(runTimeTicks);
        return Math.clamp(ticks, 0, runTimeTicks - 1) * step;
    }

    /**
     * Returns the nearest tick for an unfinished share, with half a tick rounded up. The last paid
     * tick must still end the run.
     *
     * @throws IllegalArgumentException if the run takes less than one tick
     */
    public static int ticks(long done, int runTimeTicks) {
        // Multiplying the share by the duration would overflow for long runs.
        long step = perTick(runTimeTicks);
        return (int) Math.min(runTimeTicks - 1, (done + step / 2) / step);
    }

    /** Returns the share in thousandths of a run, rounded down. */
    public static int perMille(long done) {
        return (int) (done * MachineProgress.FULL / FULL);
    }
}
