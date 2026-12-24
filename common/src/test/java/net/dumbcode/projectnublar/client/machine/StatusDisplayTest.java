package net.dumbcode.projectnublar.client.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.dumbcode.projectnublar.machine.FaultSmoke;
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
    void thePanelKeepsItsOldScaleBeyondTenBlocks() {
        assertEquals(.025, StatusDisplay.scale(10.01, 11, 1), EPSILON);
        assertEquals(.025, StatusDisplay.scale(12, 12, 1), EPSILON);
    }

    @Test
    void thePanelTextIsAtLeastSixPixelsFromTwoToTenBlocks() {
        for (int fov : new int[] {70, 90, 110}) {
            double projection = 1 / Math.tan(Math.toRadians(fov / 2.0));
            for (int distance = 2; distance <= 10; distance++) {
                double depth = processorDepth(distance);
                double scale = StatusDisplay.scale(distance, depth, projection);
                double pixels = 5 * scale * 480 * projection / (2 * depth);
                assertTrue(pixels >= 6 - EPSILON);
                assertEquals(6, pixels, EPSILON);
            }
        }
    }

    // The Processor master is the front corner. Look at the bottom of the panel.
    private static double processorDepth(int distance) {
        double across = Math.sqrt(distance * distance - 1.12 * 1.12);
        return Math.hypot(Math.hypot(across + .5, .5), 3.5 - 1.62);
    }

    @Test
    void noSmokeStartsInsideTheBarOfThePanel() {
        double projection = 1 / Math.tan(Math.toRadians(35));
        for (int distance : new int[] {2, 6, 10}) {
            double depth = processorDepth(distance);
            double across = Math.sqrt(depth * depth - 1.88 * 1.88);
            double scale = StatusDisplay.scale(distance, depth, projection);
            // The lowest bar is six panel pixels above the anchor, even without a fault.
            double barBottom = 6 * scale * 240 * projection / depth;
            for (int angle = 0; angle < 360; angle += 45) {
                double x = Math.sin(Math.toRadians(angle)) * across;
                double z = Math.cos(Math.toRadians(angle)) * across;
                double dx = FaultSmoke.sideOffset(z, across);
                double dz = -FaultSmoke.sideOffset(x, across);
                assertEquals(.75, Math.hypot(dx, dz), EPSILON);
                double along = (dx * x + dz * z) / across;
                double rise = FaultSmoke.HEIGHT_ABOVE_TOP - .5;
                double smokeDepth = depth + (along * across + rise * 1.88) / depth;
                double smokeY = (rise * across - along * 1.88) / depth;
                assertTrue(smokeY * 240 * projection / smokeDepth < barBottom);
            }
        }
    }

    @Test
    void theSizeFactorStopsAtItsFloor() {
        assertEquals(.003125, StatusDisplay.scale(1.5, 2, 1), EPSILON);
        assertEquals(.003125, StatusDisplay.scale(1.0, 2, 1), EPSILON);
        assertEquals(.003125, StatusDisplay.scale(0.0, 2, 1), EPSILON);
    }
}
