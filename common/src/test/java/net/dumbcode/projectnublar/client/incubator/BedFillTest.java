package net.dumbcode.projectnublar.client.incubator;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.dumbcode.projectnublar.gui.motion.MotionSettings;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

final class BedFillTest {
    private static final double FRAME = 1 / 64.0;

    private final BedFill fill = new BedFill();

    @AfterEach
    void restoreMotion() {
        MotionSettings.setSource(MotionSettings.DEFAULTS);
    }

    @Test
    void theGaugeAtTheOpeningOfTheScreenShowsAtOnce() {
        assertEquals(65, fill.shown(65, 0));
        assertEquals(65, fill.shown(65, 0.1));
    }

    @Test
    void aStackGrowsInUnitByUnitInThreePointTwoSeconds() {
        fill.shown(0, 1);
        int last = 0;
        double full = 0;
        for (int frame = 1; frame <= 300; frame++) {
            int shown = fill.shown(64, 1 + frame * FRAME);
            assertTrue(shown == last || shown == last + 1, "from " + last + " to " + shown);
            if (shown == 64 && last < 64) {
                full = frame * FRAME;
            }
            last = shown;
        }
        assertEquals(64, last);
        assertEquals(3.2, full, 2 * FRAME);
    }

    @Test
    void aLongFrameCatchesUp() {
        fill.shown(0, 0);
        assertEquals(10, fill.shown(64, 0.5));
        assertEquals(64, fill.shown(64, 60));
    }

    @Test
    void theRestBeforeAnIntakeDoesNotCount() {
        fill.shown(10, 0);
        fill.shown(10, 60);
        assertEquals(10, fill.shown(20, 60 + FRAME));
    }

    @Test
    void moreLeavesInTheMiddleGoOnFromTheShownBed() {
        fill.shown(0, 0);
        assertEquals(5, fill.shown(10, 0.25));
        assertEquals(5, fill.shown(30, 0.25));
        assertEquals(10, fill.shown(30, 0.5));
    }

    @Test
    void aLowerGaugeShowsAtOnceAlsoInTheMiddle() {
        fill.shown(20, 0);
        assertEquals(19, fill.shown(19, 1));
        assertEquals(24, fill.shown(60, 1.25));
        assertEquals(3, fill.shown(3, 1.25));
    }

    @Test
    void withReducedMotionTheBedFillsAtOnceAndStaysFull() {
        fill.shown(0, 0);
        MotionSettings.setSource(
                new MotionSettings.Fixed(true, MotionSettings.DEFAULTS.contrast()));
        assertEquals(64, fill.shown(64, 0.25));
        MotionSettings.setSource(MotionSettings.DEFAULTS);
        assertEquals(64, fill.shown(64, 0.5));
    }
}
