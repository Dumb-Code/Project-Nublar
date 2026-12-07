package net.dumbcode.projectnublar.sequencer.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

/** The run time of a drive and its draw, with the default config values. */
class SequenceRunTest {

    private static final int HARD_DRIVE_SECONDS = 10;
    private static final int SSD_SECONDS = 5;
    private static final int BASE_DRAW_FE = 20;
    private static final double SSD_RUN_COST_FACTOR = 1.05;

    @Test
    void aHardDriveRunsTwoHundredTicksAndDrawsTwenty() {
        int hardDriveTicks = SequenceRun.runTicks(HARD_DRIVE_SECONDS);

        assertEquals(200, hardDriveTicks);
        assertEquals(
                20, SequenceRun.drawFePerTick(BASE_DRAW_FE, hardDriveTicks, hardDriveTicks, 1.0));
    }

    /** The SSD counts as upgrade tier 1: 20 × (200 ÷ 100) × 1.05 = 42 (decision 6). */
    @Test
    void anSsdRunsOneHundredTicksAndDrawsFortyTwo() {
        int hardDriveTicks = SequenceRun.runTicks(HARD_DRIVE_SECONDS);
        int ssdTicks = SequenceRun.runTicks(SSD_SECONDS);

        assertEquals(100, ssdTicks);
        assertEquals(
                42,
                SequenceRun.drawFePerTick(
                        BASE_DRAW_FE, hardDriveTicks, ssdTicks, SSD_RUN_COST_FACTOR));
    }

    /** The menu sends each value as a signed short; a run of 3,600 s is 72,000 ticks. */
    @Test
    void theTimeLeftOfTheLongestRunFitsAShort() {
        int longest = SequenceRun.runTicks(3_600);

        assertEquals(72_000, longest);
        assertEquals(3_600, SequenceRun.secondsLeft(1, longest), "rounded up");
        assertEquals(1_800, SequenceRun.secondsLeft(36_000, longest));
        assertEquals(1, SequenceRun.secondsLeft(longest - 1, longest));
        assertEquals(0, SequenceRun.secondsLeft(longest, longest));
        assertEquals(0, SequenceRun.secondsLeft(150, 20), "turbo in the middle of a run");
        assertEquals(9, SequenceRun.secondsLeft(26, 200), "8.7 s reads as 9 s");
    }

    @Test
    void aDriveTimeBelowOneSecondThrows() {
        assertThrows(IllegalArgumentException.class, () -> SequenceRun.runTicks(0));
    }
}
