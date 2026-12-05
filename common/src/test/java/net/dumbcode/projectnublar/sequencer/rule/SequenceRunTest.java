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

    @Test
    void aDriveTimeBelowOneSecondThrows() {
        assertThrows(IllegalArgumentException.class, () -> SequenceRun.runTicks(0));
    }
}
