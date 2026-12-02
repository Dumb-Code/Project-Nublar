package net.dumbcode.projectnublar.client.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * Which machines show a status panel, and how long a panel bar's fill is: a finished machine
 * within the range shows a panel, a farther one does not, an unfinished one does not, the switch
 * hides them all, and the fill stays inside the bar.
 */
class StatusDisplayTest {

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
}
