package net.dumbcode.projectnublar.entity.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** How much side room a body needs in open ground. */
class TightGroundTest {
    private static final double TOLERANCE = 1.0E-9;

    /** A body of 1.2 blocks. Side room comes in steps of half a block, so 3.5 is open. */
    private static final double THRESHOLD = TightGround.tightThreshold(1.2);

    @Test
    void groundIsTightWhereNeitherSideHasTheWidthTwiceAndOneBlockOfRoom() {
        assertEquals(1.2 + 1 + 1.2, THRESHOLD, TOLERANCE);
        assertFalse(TightGround.isTight(5.5F, 0, THRESHOLD, false), "open on one side is open");
        assertFalse(TightGround.isTight(0, 3.5F, THRESHOLD, false));
        assertTrue(TightGround.isTight(3, 3, THRESHOLD, false), "the middle of a passage");
        assertTrue(TightGround.isTight(0, 0, THRESHOLD, false));
    }

    @Test
    void tightGroundStaysTightUntilTheRoomIsOneStepPastTheThreshold() {
        assertTrue(TightGround.isTight(3.5F, 0, THRESHOLD, true));
        assertFalse(TightGround.isTight(3.5F, 0, THRESHOLD, false));
        assertFalse(TightGround.isTight(4, 0, THRESHOLD, true));
        assertEquals(THRESHOLD + 0.5, TightGround.tightLimit(THRESHOLD, true), TOLERANCE);
        assertEquals(THRESHOLD, TightGround.tightLimit(THRESHOLD, false), TOLERANCE);
    }

    /** Without the limit an adult Brachiosaurus would stand in tight ground on an open field. */
    @Test
    void noBodyAsksForMoreRoomThanIsMeasured() {
        double widest = TightGround.tightThreshold(2.37);
        assertFalse(TightGround.isTight((float) BodyFit.MAX_SIDE_ROOM, 0, widest, false));
        assertFalse(TightGround.isTight((float) BodyFit.MAX_SIDE_ROOM, 0, widest, true));
    }
}
