package net.dumbcode.projectnublar.client.sequencer.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Times, sizes and light levels of the approved Synthesis start. */
class SynthesisMotionTest {
    private static final double EPSILON = 1.0e-6;
    private static final double STEP = 0.001;
    private static final double IDLE = Math.TAU / 20;
    private final int[] periods = {31, 24, 20, 16, 13};

    @Test
    void aRingIsFaintWhereItCrossesANumber() {
        int shade = SynthesisMotion.numberShade(0);
        assertEquals(0.35, 1 - (shade >>> 24) / 255.0, 1.0 / 255);
        assertEquals(0xFFFFFF, shade & 0xFFFFFF);
        int dim = SynthesisMotion.numberShade(0.5);
        assertEquals(shade >>> 24, dim >>> 24);
        assertEquals(0.5, (dim & 0xFF) / 255.0, 1.0 / 255);
    }

    @Test
    void everyValueIsAtRestAtZero() {
        for (int ring = 0; ring < 5; ring++) {
            assertEquals(1, SynthesisMotion.ringScale(ring, 0), EPSILON);
            assertEquals(IDLE, SynthesisMotion.ringSpeed(ring, 0), EPSILON);
        }
        assertEquals(1, SynthesisMotion.embryoScale(0), EPSILON);
        assertEquals(1.02, SynthesisMotion.lightFront(0), EPSILON);
        assertEquals(0, SynthesisMotion.dim(0), EPSILON);
        assertEquals(1, SynthesisMotion.logoAlpha(0), EPSILON);
        assertEquals(0, SynthesisMotion.shockAlpha(0), EPSILON);
        assertEquals(0, SynthesisMotion.burstAlpha(0), EPSILON);
        assertEquals(0, SynthesisMotion.ringCyan(0), EPSILON);
        assertEquals(0, SynthesisMotion.ringPale(0), EPSILON);
        assertEquals(0, SynthesisMotion.glow(0), EPSILON);
        assertEquals(0, SynthesisMotion.floatX(1, 0), EPSILON);
        assertEquals(0, SynthesisMotion.floatY(1, 0), EPSILON);
    }

    @Test
    void theGatherValuesHoldFromPointNineFourToOneSecond() {
        for (double t : new double[] {0.94, 0.97, 1}) {
            for (int ring = 0; ring < 5; ring++) {
                assertEquals(0.10, SynthesisMotion.ringScale(ring, t), EPSILON);
                assertEquals(
                        Math.TAU / this.periods[ring] + 7.5,
                        SynthesisMotion.ringSpeed(ring, t),
                        EPSILON);
            }
            assertEquals(0.38, SynthesisMotion.embryoScale(t), EPSILON);
            assertEquals(0.42, SynthesisMotion.dim(t), EPSILON);
            assertEquals(0, SynthesisMotion.logoAlpha(t), EPSILON);
            assertEquals(1, SynthesisMotion.ringCyan(t), EPSILON);
            assertEquals(0.35, SynthesisMotion.ringPale(t), EPSILON);
        }
        assertEquals(0.002010, SynthesisMotion.lightFront(0.94), EPSILON);
        assertEquals(0, SynthesisMotion.lightFront(1), EPSILON);
        assertEquals(0.95, SynthesisMotion.glow(1), EPSILON);
    }

    @Test
    void everyDrawnValueIsContinuousAtEachBorder() {
        for (double border :
                new double[] {
                    0.5, 0.94, 1, 1.05, 1.1, 1.15, 1.2, 1.8, 1.9, 2, 2.3, 2.35, 2.5, 2.55, 2.6,
                    2.65, 2.7, 3.3
                }) {
            double a = border - STEP;
            double b = border + STEP;
            for (int ring = 0; ring < 5; ring++) {
                close(
                        SynthesisMotion.ringScale(ring, a),
                        SynthesisMotion.ringScale(ring, b),
                        0.009);
                close(SynthesisMotion.ringSpeed(ring, a), SynthesisMotion.ringSpeed(ring, b), 0.05);
            }
            close(SynthesisMotion.embryoScale(a), SynthesisMotion.embryoScale(b), 0.0062);
            close(SynthesisMotion.lightFront(a), SynthesisMotion.lightFront(b), 0.0102);
            close(SynthesisMotion.litShare(a, 0), SynthesisMotion.litShare(b, 0), 0.01);
            close(SynthesisMotion.dim(a), SynthesisMotion.dim(b), 0.0042);
            close(SynthesisMotion.logoAlpha(a), SynthesisMotion.logoAlpha(b), 0.01);
            close(SynthesisMotion.ringCyan(a), SynthesisMotion.ringCyan(b), 0.01);
            close(SynthesisMotion.ringPale(a), SynthesisMotion.ringPale(b), 0.0035);
            close(SynthesisMotion.glow(a), SynthesisMotion.glow(b), 0.0095);
        }
        for (double border : new double[] {1, 1.1, 1.9, 2.3}) {
            double a = border - STEP;
            double b = border + STEP;
            close(SynthesisMotion.shockAlpha(a), SynthesisMotion.shockAlpha(b), 0.006);
            close(SynthesisMotion.burstAlpha(a), SynthesisMotion.burstAlpha(b), 0.0038);
        }
    }

    private static void close(double before, double after, double limit) {
        assertTrue(Math.abs(after - before) < limit, () -> before + " to " + after);
    }

    @Test
    void everyOpenAndEveryTailStartsFromRest() {
        for (int ring = 0; ring < 5; ring++) {
            double t = 1 + (4 - ring) * 0.05 + STEP;
            close(0.10, SynthesisMotion.ringScale(ring, t), 0.90e-4);
            close(Math.TAU / this.periods[ring] + 7.5, SynthesisMotion.ringSpeed(ring, t), 7.5e-4);
        }
        close(0.38, SynthesisMotion.embryoScale(1 + STEP), 0.62e-4);
        close(0.42, SynthesisMotion.dim(1 + STEP), 0.42e-4);
        close(1, SynthesisMotion.ringCyan(1 + STEP), 0.45e-4);
        close(0.35, SynthesisMotion.ringPale(1 + STEP), 0.35e-4);
        close(0.95, SynthesisMotion.glow(1 + STEP), 0.20e-4);
        close(0, SynthesisMotion.shockAlpha(1 + STEP), 0.60e-4);
        close(0, SynthesisMotion.burstAlpha(1 + STEP), 0.38e-4);
    }

    @Test
    void theRingsCloseThenOpenAndNeverLeaveTenthToOne() {
        for (int ring = 0; ring < 5; ring++) {
            double last = 1;
            for (int frame = 1; frame <= 240; frame++) {
                double scale = SynthesisMotion.ringScale(ring, frame / 60.0);
                assertTrue(scale >= 0.1 - EPSILON && scale <= 1);
                assertTrue(frame <= 60 ? scale <= last + EPSILON : scale >= last - EPSILON);
                last = scale;
            }
            double start = 1 + (4 - ring) * 0.05;
            assertEquals(0.94375, SynthesisMotion.ringScale(ring, start + 0.75), EPSILON);
            assertEquals(1, SynthesisMotion.ringScale(ring, start + 1.5), EPSILON);
        }
    }

    @Test
    void theInnerRingOpensFirst() {
        for (int ring = 0; ring < 4; ring++) {
            double start = 1 + (4 - ring) * 0.05;
            assertEquals(0.10, SynthesisMotion.ringScale(ring, start), EPSILON);
            assertTrue(SynthesisMotion.ringScale(ring + 1, start) > 0.10);
        }
    }

    @Test
    void theEmbryoNeverLeavesThirtyEightPercentToFull() {
        for (int frame = 0; frame <= 240; frame++) {
            double scale = SynthesisMotion.embryoScale(frame / 60.0);
            assertTrue(scale >= 0.38 - EPSILON && scale <= 1);
        }
        assertEquals(0.69, SynthesisMotion.embryoScale(0.47), EPSILON);
        assertEquals(0.877531, SynthesisMotion.embryoScale(1.45), EPSILON);
        assertEquals(1, SynthesisMotion.embryoScale(2.35), EPSILON);
    }

    @Test
    void theGatherLightsOppositeEndsAndMeetsWithoutAGapOnEachCopy() {
        for (int factor = 2; factor <= 4; factor++) {
            for (int row = 0; row < 128; row += 8) {
                assertEquals(0, EmbryoPicture.gatherWidth(row, 1.02F, factor));
                int left = EmbryoPicture.gatherWidth(row, 0, factor);
                int right = EmbryoPicture.gatherWidth(120 - row, 0, factor);
                assertEquals(128 * factor, left + right);
            }
            // At half distance the first strip ends at the centre of column 60.
            assertEquals(Math.round(60.5F * factor), EmbryoPicture.gatherWidth(0, 0.5F, factor));
            assertEquals(0, EmbryoPicture.gatherWidth(120, 0.5F, factor));
            assertEquals(0, EmbryoPicture.gatherWidth(64, 0.5F, factor));
        }
    }

    @Test
    void theLightGoesDownToTheRealProgressByThreePointThreeSeconds() {
        assertEquals(0.51, SynthesisMotion.lightFront(0.5), EPSILON);
        for (double progress : new double[] {0, 0.3, 1}) {
            assertEquals(1, SynthesisMotion.litShare(1, progress), EPSILON);
            assertEquals(1, SynthesisMotion.litShare(2, progress), EPSILON);
            assertEquals((1 + progress) / 2, SynthesisMotion.litShare(2.65, progress), EPSILON);
            assertEquals(progress, SynthesisMotion.litShare(3.3, progress), EPSILON);
            assertEquals(progress, SynthesisMotion.litShare(8, progress), EPSILON);
        }
    }

    @Test
    void theDarkAndTheLogoComeBack() {
        assertEquals(0.5, SynthesisMotion.logoAlpha(0.25), EPSILON);
        assertEquals(0, SynthesisMotion.logoAlpha(0.5), EPSILON);
        assertEquals(0, SynthesisMotion.logoAlpha(1.8), EPSILON);
        assertEquals(0.5, SynthesisMotion.logoAlpha(2.25), EPSILON);
        assertEquals(1, SynthesisMotion.logoAlpha(2.7), EPSILON);
        assertEquals(0.21, SynthesisMotion.dim(0.47), EPSILON);
        assertEquals(0.253156, SynthesisMotion.dim(1.45), EPSILON);
        assertEquals(0.812237, SynthesisMotion.ringCyan(1.45), EPSILON);
        assertEquals(0.203962, SynthesisMotion.ringPale(1.45), EPSILON);
        assertEquals(0.851831, SynthesisMotion.glow(1.45), EPSILON);
        assertEquals(4.708887, SynthesisMotion.ringSpeed(4, 1.45), EPSILON);
    }

    @Test
    void theFaintRingEndsAtTwoHundredPixelsWithNoAlpha() {
        assertEquals(10, SynthesisMotion.shockRadius(1), EPSILON);
        assertEquals(0, SynthesisMotion.shockAlpha(1), EPSILON);
        assertEquals(188.125, SynthesisMotion.shockRadius(1.65), EPSILON);
        assertEquals(0.3, SynthesisMotion.shockAlpha(1.65), EPSILON);
        assertEquals(200, SynthesisMotion.shockRadius(2.3), EPSILON);
        assertEquals(0, SynthesisMotion.shockAlpha(2.3), EPSILON);
        assertEquals(40, SynthesisMotion.burstRadius(1), EPSILON);
        assertEquals(0, SynthesisMotion.burstAlpha(1), EPSILON);
        assertEquals(124.375, SynthesisMotion.burstRadius(1.45), EPSILON);
        assertEquals(0.19, SynthesisMotion.burstAlpha(1.45), EPSILON);
        assertEquals(130, SynthesisMotion.burstRadius(1.9), EPSILON);
        assertEquals(0, SynthesisMotion.burstAlpha(1.9), EPSILON);
    }

    @Test
    void atSixtySecondsEveryValueIsItsRunValue() {
        for (int ring = 0; ring < 5; ring++) {
            assertEquals(1, SynthesisMotion.ringScale(ring, 60), EPSILON);
            assertEquals(
                    Math.TAU / this.periods[ring], SynthesisMotion.ringSpeed(ring, 60), EPSILON);
        }
        assertEquals(1, SynthesisMotion.embryoScale(60), EPSILON);
        assertEquals(0, SynthesisMotion.lightFront(60), EPSILON);
        assertEquals(0.3, SynthesisMotion.litShare(60, 0.3), EPSILON);
        assertEquals(0, SynthesisMotion.dim(60), EPSILON);
        assertEquals(1, SynthesisMotion.logoAlpha(60), EPSILON);
        assertEquals(0, SynthesisMotion.shockAlpha(60), EPSILON);
        assertEquals(0, SynthesisMotion.burstAlpha(60), EPSILON);
        assertEquals(0.55, SynthesisMotion.ringCyan(60), EPSILON);
        assertEquals(0, SynthesisMotion.ringPale(60), EPSILON);
        assertEquals(0.75, SynthesisMotion.glow(60), EPSILON);
    }

    @Test
    void theFloatIsNeverAboveOnePointTwoFiveAndHalfAPixel() {
        for (int frame = 0; frame <= 600; frame++) {
            double phase = frame / 60.0;
            assertTrue(Math.abs(SynthesisMotion.floatY(phase, 1)) <= 1.25);
            assertTrue(Math.abs(SynthesisMotion.floatX(phase, 1)) <= 0.5);
        }
        assertEquals(-0.625, SynthesisMotion.floatY(1.125, 0.5), EPSILON);
        assertEquals(0.25, SynthesisMotion.floatX(1.9125, 0.5), EPSILON);
    }

    @Test
    void theFloatGoesUpAndDownOnceInFourPointFiveSecondsAndToTheSideOnceInSevenPointSixFive() {
        double[] heights = {0, -1.25, 0, 1.25, 0};
        double[] offsets = {0, 0.5, 0, -0.5, 0};
        for (int quarter = 0; quarter <= 4; quarter++) {
            assertEquals(heights[quarter], SynthesisMotion.floatY(quarter * 4.5 / 4, 1), EPSILON);
            assertEquals(offsets[quarter], SynthesisMotion.floatX(quarter * 7.65 / 4, 1), EPSILON);
        }
    }

    @Test
    void noFrameMovesTheEmbryoMoreThanATenthOfAPixel() {
        double x = 0;
        double y = 0;
        for (int frame = 1; frame <= 600; frame++) {
            double phase = frame / 60.0;
            double nextX = SynthesisMotion.floatX(phase, phase / 1.8);
            double nextY = SynthesisMotion.floatY(phase, phase / 1.8);
            assertTrue(Math.hypot(nextX - x, nextY - y) < 0.1);
            x = nextX;
            y = nextY;
        }
    }
}
