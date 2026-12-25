package net.dumbcode.projectnublar.printer.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.EggModels;
import net.dumbcode.projectnublar.machine.rule.RunClock;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The travel of the printer parts and the size of the printed egg in model pixels. */
class PrinterPoseTest {
    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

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
        assertEquals(0.5F, PrinterPose.railZPx(4, 4_200_000.25));
        assertEquals(0.1F, PrinterPose.needleXPx(4, 4_200_000.25));
    }

    @Test
    void theNeedleNeverLeavesTheBody() {
        assertEquals(7.5F, PrinterPose.needleXPx(30, 5));
        assertEquals(-7.5F, PrinterPose.needleXPx(30, 15));
        assertEquals(5.5F, PrinterPose.railZPx(30, 1));
        assertEquals(-5.5F, PrinterPose.railZPx(30, 3));
        assertEquals(0.5F, PrinterPose.needleXPx(0, 5));
        assertEquals(0.5F, PrinterPose.railZPx(0.2F, 1));
        for (int sample = 0; sample <= 200; sample++) {
            double tick = sample / 10.0;
            float x = 8 + PrinterPose.needleXPx(30, tick);
            float z = PrinterPose.railZPx(30, tick);
            assertTrue(x - 0.5 >= 0 && x + 0.5 <= 16);
            assertTrue(z - 0.5 >= -8 && z + 0.5 <= 6);
        }
    }

    @Test
    void theRailMakesFiveSweepsPerNeedleSweep() {
        for (int tick = 0; tick < 20; tick += 4) {
            assertEquals(0, PrinterPose.railZPx(4, tick));
            assertEquals(2, PrinterPose.railZPx(4, tick + 1));
            assertEquals(0, PrinterPose.railZPx(4, tick + 2));
            assertEquals(-2, PrinterPose.railZPx(4, tick + 3));
        }
    }

    @Test
    void theTopOfTheEggIsAtTheNeedleAtEveryStepOfTheCut() {
        assertEquals(10.0F, PrinterPose.NEEDLE_GAP_PX);
        assertEquals(5, EggModels.all().size());
        Blend live = Blend.settled(true, -10);
        RunClock clock = new RunClock(0, 0, 100_000, true);
        for (var model : EggModels.all()) {
            PrinterFrame frame = new PrinterFrame();
            float height = EggModels.heightPx(model);
            float scale = Math.min(1, 10.5F / height);
            for (int step = 0; step <= Math.ceil(height * 64); step++) {
                float cut = Math.min(height, step / 64F);
                // Sample just inside each layer. Tick 10 is still below the first step.
                int tick = step == 0 ? 10 : Math.min(100_000, (int) (cut / height * 100_000) + 1);
                frame.set(live, live, Blend.REST, clock, EggShow.PRINTING, height, tick, 0);
                assertEquals(cut, frame.eggCutPx, model.toString());
                assertEquals(scale, frame.eggScale, 0.00001F);
                float top = 3.5F - frame.dropPx + frame.eggCutPx * frame.eggScale;
                assertEquals(13.5F, top, 0.00001F, model.toString());
            }
        }
    }

    @Test
    void anOccupiedOutputHoldsThePlatformDown() {
        assertEquals(0.5F, PrinterPose.platformTargetPx(true, EggShow.NONE, 0));
        assertEquals(0.5F, PrinterPose.platformTargetPx(true, EggShow.READY, 6.4F));
        assertEquals(0, PrinterPose.platformTargetPx(false, EggShow.GHOST, 0));
        assertEquals(0, PrinterPose.platformTargetPx(false, EggShow.NONE, 0));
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
        assertEquals(0.8333F, PrinterPose.eggScale(12.6F, 1), 0.0001F);
        assertEquals(1, PrinterPose.eggScale(10.1F, 1));
        assertEquals(1, PrinterPose.eggScale(6.4F, 1));
        assertEquals(1.5F, PrinterPose.eggScale(6.4F, 1.5F));
        assertEquals(0.5F, PrinterPose.eggScale(12.6F, 0.5F));
        assertEquals(10.5F, 6.4F * PrinterPose.eggScale(6.4F, 2), 0.00001F);
    }
}
