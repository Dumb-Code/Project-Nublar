package net.dumbcode.projectnublar.client.sequencer.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class SequencerFrameLayoutTest {
    private static final double TOLERANCE = 1.0e-9;

    @Test
    void theFrameIsWideFrom351PixelsAndNarrowBelow() {
        assertEquals(351, SequencerFrameLayout.frameWidth(351));
        assertEquals(351, SequencerFrameLayout.frameWidth(1_000));
        assertEquals(320, SequencerFrameLayout.frameWidth(350));
        assertEquals(320, SequencerFrameLayout.frameWidth(320));
        assertFalse(SequencerFrameLayout.isNarrow(351));
        assertTrue(SequencerFrameLayout.isNarrow(350));
    }

    @Test
    void theNarrowFrameIsCentredOnTheWideScreen() {
        assertEquals(40, SequencerFrameLayout.frameLeft(40, 431));
        assertEquals(0, SequencerFrameLayout.frameLeft(-15, 320));
    }

    @Test
    void theNarrowFrameUsesTheTwoOuter160PixelHalves() {
        assertEquals(0, SequencerFrameLayout.halfSourceU(0));
        assertEquals(191, SequencerFrameLayout.halfSourceU(1));
        assertEquals(160, SequencerFrameLayout.HALF_WIDTH);
        assertEquals(351, SequencerFrameLayout.halfSourceU(1) + SequencerFrameLayout.HALF_WIDTH);
        assertEquals(320, 2 * SequencerFrameLayout.HALF_WIDTH);
    }

    @Test
    void theTabMarkerSitsUnderTheTabName() {
        // The approved mock-up: name centres 131, 215, 304 wide and 100, 184, 272 narrow; the line
        // starts 2 px left of the name and is 4 px wider than it.
        assertEquals(131 - 20 - 2, SequencerFrameLayout.markerX(0, false, 40));
        assertEquals(215 - 10 - 2, SequencerFrameLayout.markerX(1, false, 20));
        assertEquals(304 - 22 - 2, SequencerFrameLayout.markerX(2, false, 45));
        assertEquals(100 - 20 - 2, SequencerFrameLayout.markerX(0, true, 40));
        assertEquals(184 - 10 - 2, SequencerFrameLayout.markerX(1, true, 20));
        assertEquals(272 - 22 - 2, SequencerFrameLayout.markerX(2, true, 45));
        assertEquals(49, SequencerFrameLayout.markerWidth(45));
    }

    @Test
    void theTabsSitOnTheTabShapesOfTheTexture() {
        assertEquals(92, SequencerFrameLayout.tabShapeX(0, false));
        assertEquals(178, SequencerFrameLayout.tabShapeX(1, false));
        assertEquals(264, SequencerFrameLayout.tabShapeX(2, false));
        assertEquals(61, SequencerFrameLayout.tabShapeX(0, true));
        assertEquals(147, SequencerFrameLayout.tabShapeX(1, true));
        assertEquals(233, SequencerFrameLayout.tabShapeX(2, true));
        assertEquals(131 - 38, SequencerFrameLayout.tabHitX(0, false));
    }

    @Test
    void theRingsTurn18DegreesPerSecondAndStandStillWithReducedMotion() {
        assertEquals(18, SequencerFrameLayout.ringAngleDegrees(1, false), TOLERANCE);
        assertEquals(180, SequencerFrameLayout.ringAngleDegrees(10, false), TOLERANCE);
        assertEquals(9, SequencerFrameLayout.ringAngleDegrees(20.5, false), TOLERANCE);
        assertEquals(0, SequencerFrameLayout.ringAngleDegrees(7.3, true), TOLERANCE);
    }
}
