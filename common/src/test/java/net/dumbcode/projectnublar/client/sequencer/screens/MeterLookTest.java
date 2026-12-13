package net.dumbcode.projectnublar.client.sequencer.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class MeterLookTest {
    @Test
    void fractionalFillLeavesAGapTrackAndStopMark() {
        for (int pixel = 0; pixel < 6; pixel++) {
            assertEquals(1, MeterLook.fillCoverage(pixel, 13, .5), 1e-9);
        }
        assertEquals(.5, MeterLook.fillCoverage(6, 13, .5), 1e-9);
        assertEquals(0, MeterLook.fillCoverage(7, 13, .5), 1e-9);
        assertEquals(.5, MeterLook.monitorTrackCoverage(7, .5), 1e-9);
        assertEquals(1, MeterLook.monitorTrackCoverage(11, .5), 1e-9);
        assertEquals(0, MeterLook.monitorTrackCoverage(12, .5), 1e-9);
        assertEquals(1, MeterLook.monitorStopCoverage(12, .5), 1e-9);
        assertEquals(.5, MeterLook.monitorStopCoverage(12, 12.5 / 13), 1e-9);
        assertEquals(.5, MeterLook.monitorTrackCoverage(0, .25 / 13), 1e-9);
        assertEquals(.5, MeterLook.fillCoverage(1, 3, .5), 1e-9);
    }

    @Test
    void lowGreenAndTravellingLightMatchTheTwoMeterSizes() {
        assertEquals(0x30B029, MeterLook.monitorInk(1));
        assertEquals(0x47C234, MeterLook.monitorInk(2));
        assertEquals(0x30B029, MeterLook.smallInk(0));
        assertEquals(0x47C234, MeterLook.smallInk(1));
        assertEquals(1, MeterLook.shine(.5, 1, .5), 1e-9);
        assertEquals(Math.exp(-1), MeterLook.shine(.66, 1, 1.5), 1e-9);
        assertEquals(0, MeterLook.shine(.5, 0, .5), 1e-9);
    }

    @Test
    void fullMeterHoldsThenDrainsAndMonitorChangesJobsOnTheSameCurve() {
        assertEquals(1, MeterLook.completedFill(.4), 1e-9);
        assertEquals(.122166396, MeterLook.completedFill(.65), .0001);
        assertEquals(0, MeterLook.completedFill(.9), 1e-9);
        assertEquals(.62, MeterLook.switchJob(.62, .3, 0), 1e-9);
        assertEquals(.62 + (.3 - .62) * .877833604, MeterLook.switchJob(.62, .3, .25), .0001);
        assertEquals(.3, MeterLook.switchJob(.62, .3, .5), 1e-9);
    }

    @Test
    void powerCutDuringLoadClosesOnThePartialFillEvenIfTheClockChanges() {
        MeterLook meter = new MeterLook();
        assertEquals(0, meter.displayedFill(true, .75, .62), 1e-9);
        double shown = meter.displayedFill(true, 1.35, .62);
        assertEquals(.62 * .877833604, shown, .0001);
        assertEquals(shown, meter.displayedFill(false, 0, .8), 1e-9);
        assertEquals(shown, meter.displayedFill(false, .25, .9), 1e-9);
        assertEquals(0, meter.displayedFill(true, .25, .9), 1e-9);
        assertEquals(.9, meter.displayedFill(true, 2, .9), 1e-9);
    }
}
