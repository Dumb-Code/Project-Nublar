package net.dumbcode.projectnublar.printer.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** The travel of the printer parts and the size of the printed egg in model pixels. */
class PrinterPoseTest {
    @Test
    void theTriangleWaveHasItsFourPoints() {
        float[] points = {0, 1, 0, -1, 0};
        for (int quarter = 0; quarter < points.length; quarter++) {
            assertEquals(points[quarter], PrinterPose.triangle(quarter * 5, 20));
            assertEquals(points[quarter], PrinterPose.triangle(quarter, 4));
        }
    }

    @Test
    void theTriangleWaveIsLinearBetweenItsPoints() {
        assertEquals(0.5F, PrinterPose.triangle(2.5, 20));
        assertEquals(-0.5F, PrinterPose.triangle(12.5, 20));
        assertEquals(-0.5F, PrinterPose.triangle(-2.5, 20));
    }

    @Test
    void theWaveHasNoDriftAtALargeGameTime() {
        assertEquals(0, PrinterPose.triangle(4_200_000, 20));
        assertEquals(1, PrinterPose.triangle(4_200_005, 20));
        assertEquals(0.5F, PrinterPose.railZPx(1, 4_200_000, 0.25F));
        assertEquals(0.1F, PrinterPose.needleXPx(1, 4_200_000, 0.25F));
    }

    @Test
    void theNeedleMovesTwoPixelsEachWay() {
        assertEquals(2, PrinterPose.needleXPx(1, 5, 0));
        assertEquals(-2, PrinterPose.needleXPx(1, 15, 0));
        assertEquals(1, PrinterPose.needleXPx(0.5F, 5, 0));
    }

    @Test
    void theRailMakesFiveSweepsPerNeedleSweep() {
        for (int tick = 0; tick < 20; tick += 4) {
            assertEquals(0, PrinterPose.railZPx(1, tick, 0));
            assertEquals(2, PrinterPose.railZPx(1, tick + 1, 0));
            assertEquals(0, PrinterPose.railZPx(1, tick + 2, 0));
            assertEquals(-2, PrinterPose.railZPx(1, tick + 3, 0));
        }
    }

    @Test
    void aSizeOfZeroHoldsNeedleAndRailInTheCentre() {
        assertEquals(0, PrinterPose.needleXPx(0, 5, 0));
        assertEquals(0, PrinterPose.railZPx(0, 5, 0));
    }

    @Test
    void thePlatformTargetFollowsTheProgressOnlyWhileItPrints() {
        assertEquals(0, PrinterPose.platformTargetPx(true, EggShow.PRINTING, -0.5F));
        assertEquals(0, PrinterPose.platformTargetPx(true, EggShow.PRINTING, 0));
        assertEquals(0.25F, PrinterPose.platformTargetPx(true, EggShow.PRINTING, 0.5F));
        assertEquals(0.5F, PrinterPose.platformTargetPx(true, EggShow.PRINTING, 1));
        assertEquals(0.5F, PrinterPose.platformTargetPx(true, EggShow.PRINTING, 1.5F));
        assertEquals(0.5F, PrinterPose.platformTargetPx(true, EggShow.NONE, 0));
        assertEquals(0.5F, PrinterPose.platformTargetPx(true, EggShow.READY, 0));
        assertEquals(0, PrinterPose.platformTargetPx(false, EggShow.READY, 1));
    }

    @Test
    void theEggCutMovesInStepsOfOneSixtyFourthAndEndsAtTheFullHeight() {
        assertEquals(0, PrinterPose.eggCutPx(0, 10.1F));
        assertEquals(5.046875F, PrinterPose.eggCutPx(0.5F, 10.1F));
        assertEquals(10.1F, PrinterPose.eggCutPx(1, 10.1F));
        assertEquals(10.1F, PrinterPose.eggCutPx(1.5F, 10.1F));
    }

    @Test
    void onlyAnEggOverTheRoomIsDrawnSmaller() {
        assertEquals(0.8333F, PrinterPose.eggScale(12.6F), 0.0001F);
        assertEquals(1, PrinterPose.eggScale(10.1F));
        assertEquals(1, PrinterPose.eggScale(6.4F));
    }
}
