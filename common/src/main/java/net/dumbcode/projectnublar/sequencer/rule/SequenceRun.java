package net.dumbcode.projectnublar.sequencer.rule;

import net.dumbcode.projectnublar.machine.rule.RunCost;

/**
 * The run time and power draw of one sequencing run. The drive in the slot sets the run time: a
 * Hard Drive is the base tier, and a faster drive (the SSD, upgrade tier 1) draws more per tick
 * through the run-cost rule (D141).
 */
public final class SequenceRun {

    /** Game ticks per second; a plain value, so this rule needs no game class. */
    private static final int TICKS_PER_SECOND = 20;

    private SequenceRun() {
        throw new AssertionError("No instances");
    }

    /**
     * Returns the ticks of one run on a drive.
     *
     * @param driveSeconds the drive's run time in seconds, from the config ({@code
     *     sequencer.drive_seconds}), at least 1
     * @return the run time in ticks
     * @throws IllegalArgumentException if {@code driveSeconds} is below 1, or the ticks are above
     *     the {@code int} range
     */
    public static int runTicks(int driveSeconds) {
        if (driveSeconds < 1) {
            throw new IllegalArgumentException("drive time " + driveSeconds + " s is below 1 s");
        }
        return Math.multiplyExact(driveSeconds, TICKS_PER_SECOND);
    }

    /**
     * Returns the time left of a run in whole seconds, rounded up.
     *
     * @param doneTicks the ticks that the run has done
     * @param totalTicks the ticks of the whole run
     * @return the seconds; 0 when the run has done all its ticks
     */
    public static int secondsLeft(int doneTicks, int totalTicks) {
        return Math.ceilDiv(Math.max(0, totalTicks - doneTicks), TICKS_PER_SECOND);
    }

    /**
     * Returns the energy that a run draws per working tick: the base draw times the drive's speed
     * against a Hard Drive times the run-cost factor, as {@link RunCost#drawFePerTick}.
     *
     * @param baseDrawFe the draw with a Hard Drive in FE per tick, at least 0 ({@code
     *     power.machine_draw.sequencer.sequence})
     * @param hardDriveTicks the run time of a Hard Drive in ticks, at least 1
     * @param driveTicks the run time of the drive in the slot in ticks, at least 1
     * @param runCostFactor the run-cost factor of the drive's upgrade tier; 1.0 for a Hard Drive
     * @return the draw in FE per tick
     * @throws IllegalArgumentException if a value is outside its range
     */
    public static int drawFePerTick(
            int baseDrawFe, int hardDriveTicks, int driveTicks, double runCostFactor) {
        return RunCost.drawFePerTick(baseDrawFe, hardDriveTicks, driveTicks, runCostFactor);
    }
}
