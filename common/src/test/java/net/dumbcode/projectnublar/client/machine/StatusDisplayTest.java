package net.dumbcode.projectnublar.client.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * Which machines show a status panel, how it fades and scales with distance, and how much
 * of each bar is filled.
 */
class StatusDisplayTest {
    private static final double EPSILON = 1.0E-6;

    @Test
    void eightBlocksShowsAndNineDoesNot() {
        assertTrue(StatusDisplay.visible(64.0, 8, true, true), "8 blocks away at range 8");
        assertFalse(StatusDisplay.visible(81.0, 8, true, true), "9 blocks away at range 8");
    }

    @Test
    void offShowsNothing() {
        assertFalse(StatusDisplay.visible(0.0, 8, false, true));
        assertFalse(StatusDisplay.visible(64.0, 32, false, true));
    }

    @Test
    void anUnfinishedMachineShowsNoPanel() {
        assertFalse(StatusDisplay.visible(0.0, 8, true, false), "a base alone, close by");
        assertFalse(StatusDisplay.visible(64.0, 32, true, false), "a base alone, in range");
    }

    @Test
    void barPixelsClamp() {
        assertEquals(0, StatusDisplay.barPixels(-0.1F, 40));
        assertEquals(20, StatusDisplay.barPixels(0.5F, 40));
        assertEquals(40, StatusDisplay.barPixels(1.2F, 40));
    }

    @Test
    void thePanelIsOpaqueUpToThreeQuartersOfItsRange() {
        assertEquals(1.0, StatusDisplay.opacity(0.0, 12), EPSILON);
        assertEquals(1.0, StatusDisplay.opacity(9.0, 12), EPSILON);
        assertEquals(1.0, StatusDisplay.opacity(6.0, 8), EPSILON);
    }

    @Test
    void thePanelIsGoneAtItsRange() {
        assertEquals(0.0, StatusDisplay.opacity(12.0, 12), EPSILON);
        assertEquals(0.0, StatusDisplay.opacity(8.0, 8), EPSILON);
        assertEquals(0.0, StatusDisplay.opacity(13.0, 12), EPSILON);
    }

    @Test
    void theOpacityFallsEvenlyInTheLastQuarter() {
        assertEquals(0.75, StatusDisplay.opacity(9.75, 12), EPSILON);
        assertEquals(0.5, StatusDisplay.opacity(10.5, 12), EPSILON);
        assertEquals(0.25, StatusDisplay.opacity(11.25, 12), EPSILON);
        assertEquals(0.5, StatusDisplay.opacity(7.0, 8), EPSILON);
    }

    @Test
    void thePanelHasFullSizeFromSixBlocks() {
        assertEquals(1.0, StatusDisplay.sizeFactor(6.0), EPSILON);
        assertEquals(1.0, StatusDisplay.sizeFactor(12.0), EPSILON);
    }

    @Test
    void thePanelIsSmallerOnTheScreenAtThreeBlocksThanAtSix() {
        double atThree = StatusDisplay.sizeFactor(3.0) / 3.0;
        double atSix = StatusDisplay.sizeFactor(6.0) / 6.0;
        assertEquals(Math.sqrt(0.5), atThree / atSix, EPSILON);
    }

    @Test
    void theSizeFactorStopsAtItsFloor() {
        assertEquals(0.125, StatusDisplay.sizeFactor(1.5), EPSILON);
        assertEquals(0.125, StatusDisplay.sizeFactor(1.0), EPSILON);
        assertEquals(0.125, StatusDisplay.sizeFactor(0.0), EPSILON);
    }
}
