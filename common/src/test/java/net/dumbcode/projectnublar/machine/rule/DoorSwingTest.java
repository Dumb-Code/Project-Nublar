package net.dumbcode.projectnublar.machine.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * The door swing: 10 ticks for a full swing, eased out when it opens and eased in when it closes,
 * from the angle at the last flip.
 */
class DoorSwingTest {

    private static final float TOLERANCE = 1.0E-4F;
    private static final long FLIP = 1000L;
    private static final int FULL_SWING_TICKS = 10;

    /** The step, in ticks, at which the monotony test samples a swing. */
    private static final float SAMPLE_STEP_TICKS = 0.05F;

    @Test
    void aFullSwingTakesTenTicks() {
        assertEquals(0.0F, DoorSwing.angle(true, FLIP, 0.0F, FLIP, 0.0F), TOLERANCE);
        assertTrue(DoorSwing.angle(true, FLIP, 0.0F, FLIP + 9, 0.99F) < DoorSwing.OPEN_ANGLE);
        assertEquals(90.0F, DoorSwing.angle(true, FLIP, 0.0F, FLIP + 10, 0.0F), TOLERANCE);

        assertEquals(90.0F, DoorSwing.angle(false, FLIP, 90.0F, FLIP, 0.0F), TOLERANCE);
        assertTrue(DoorSwing.angle(false, FLIP, 90.0F, FLIP + 9, 0.99F) > DoorSwing.CLOSED_ANGLE);
        assertEquals(0.0F, DoorSwing.angle(false, FLIP, 90.0F, FLIP + 10, 0.0F), TOLERANCE);
    }

    @Test
    void theDoorEasesOutWhenItOpensAndInWhenItCloses() {
        float opening = DoorSwing.angle(true, FLIP, 0.0F, FLIP + 5, 0.0F);
        float closing = DoorSwing.angle(false, FLIP, 90.0F, FLIP + 5, 0.0F);
        assertTrue(opening > 45.0F, "the opening door is past 45 degrees at tick 5: " + opening);
        assertTrue(closing > 45.0F, "the closing door is above 45 degrees at tick 5: " + closing);

        // Quadratic: the opening door is at 90 (1 - (1 - t)^2), the closing one at 90 (1 - t^2).
        assertEquals(67.5F, opening, TOLERANCE);
        assertEquals(67.5F, closing, TOLERANCE);
        assertEquals(17.1F, DoorSwing.angle(true, FLIP, 0.0F, FLIP + 1, 0.0F), TOLERANCE);
        assertEquals(89.1F, DoorSwing.angle(false, FLIP, 90.0F, FLIP + 1, 0.0F), TOLERANCE);
    }

    @Test
    void theAngleNeverGoesBackDuringOneSwing() {
        for (float start = 0.0F; start <= 90.0F; start += 15.0F) {
            assertMonotone(true, start);
            assertMonotone(false, start);
        }
    }

    @Test
    void aFlipInTheMiddleStartsFromTheCurrentAngle() {
        for (int ticks = 1; ticks < FULL_SWING_TICKS; ticks++) {
            long flip = FLIP + ticks;

            float opened = DoorSwing.angle(true, FLIP, 0.0F, flip, 0.0F);
            assertFlipHasNoJump(true, opened, flip, "a close " + ticks + " ticks into the open");

            float closed = DoorSwing.angle(false, FLIP, 90.0F, flip, 0.0F);
            assertFlipHasNoJump(false, closed, flip, "an open " + ticks + " ticks into the close");
        }
    }

    @Test
    void aFlipSwingsBackAlongTheSameCurveInTheTimeThatIsLeft() {
        for (int ticks = 1; ticks < FULL_SWING_TICKS; ticks++) {
            long close = FLIP + ticks;
            float opened = DoorSwing.angle(true, FLIP, 0.0F, close, 0.0F);

            for (int back = 0; back <= ticks; back++) {
                assertEquals(
                        DoorSwing.angle(true, FLIP, 0.0F, close - back, 0.0F),
                        DoorSwing.angle(false, close, opened, close + back, 0.0F),
                        TOLERANCE,
                        back + " ticks after a close " + ticks + " ticks into the open");
            }
            assertTrue(DoorSwing.moving(false, close, opened, close + ticks - 1, 0.0F));
            assertFalse(DoorSwing.moving(false, close, opened, close + ticks, 0.0F));
        }
    }

    @Test
    void theSameValuesGiveTheSameAngle() {
        for (int ticks = 0; ticks <= FULL_SWING_TICKS; ticks++) {
            assertEquals(
                    DoorSwing.angle(false, FLIP, 57.6F, FLIP + ticks, 0.3F),
                    DoorSwing.angle(false, FLIP, 57.6F, FLIP + ticks, 0.3F));
            assertEquals(
                    DoorSwing.angle(true, FLIP, 12.0F, FLIP + ticks, 0.7F),
                    DoorSwing.angle(true, FLIP, 12.0F, FLIP + ticks, 0.7F));
        }
    }

    @Test
    void theAngleNeverLeavesZeroToNinety() {
        assertEquals(90.0F, DoorSwing.angle(true, FLIP, 0.0F, FLIP + 500, 0.5F), TOLERANCE);
        assertEquals(0.0F, DoorSwing.angle(false, FLIP, 90.0F, FLIP + 500, 0.5F), TOLERANCE);
        assertEquals(90.0F, DoorSwing.angle(true, FLIP, 200.0F, FLIP, 0.0F), TOLERANCE);
        assertEquals(0.0F, DoorSwing.angle(false, FLIP, -30.0F, FLIP, 0.0F), TOLERANCE);
        // A client whose clock is behind the flip shows the angle at the flip, not one beyond it.
        assertEquals(40.0F, DoorSwing.angle(true, FLIP, 40.0F, FLIP - 5, 0.0F), TOLERANCE);
    }

    @Test
    void partialTickMovesTheAngleBetweenTicks() {
        assertEquals(39.375F, DoorSwing.angle(true, FLIP, 0.0F, FLIP + 2, 0.5F), TOLERANCE);
        assertEquals(84.375F, DoorSwing.angle(false, FLIP, 90.0F, FLIP + 2, 0.5F), TOLERANCE);
    }

    @Test
    void aRestingDoorIsNotMoving() {
        assertFalse(DoorSwing.moving(true, FLIP, 0.0F, FLIP + 10, 0.0F));
        assertFalse(DoorSwing.moving(false, FLIP, 90.0F, FLIP + 10, 0.0F));
        assertFalse(DoorSwing.moving(false, FLIP, 0.0F, FLIP, 0.0F));
        assertTrue(DoorSwing.moving(true, FLIP, 0.0F, FLIP + 9, 0.0F));
        assertTrue(DoorSwing.moving(false, FLIP, 36.0F, FLIP + 1, 0.0F));
    }

    /** Checks that one swing from {@code start} only moves toward its end, sampled finely. */
    private static void assertMonotone(boolean open, float start) {
        float previous = DoorSwing.angle(open, FLIP, start, FLIP, 0.0F);
        for (float ticks = SAMPLE_STEP_TICKS; ticks <= 12.0F; ticks += SAMPLE_STEP_TICKS) {
            long whole = (long) ticks;
            float angle = DoorSwing.angle(open, FLIP, start, FLIP + whole, ticks - whole);
            assertTrue(
                    open ? angle >= previous : angle <= previous,
                    "the door "
                            + (open ? "opening" : "closing")
                            + " from "
                            + start
                            + " goes back at tick "
                            + ticks
                            + ": "
                            + previous
                            + " to "
                            + angle);
            previous = angle;
        }
    }

    /**
     * Checks that a flip at {@code flip}, with the angle {@code angleAtFlip} that the old swing had
     * then, gives that angle at the flip and an angle a hair away from it just after.
     */
    private static void assertFlipHasNoJump(
            boolean oldOpen, float angleAtFlip, long flip, String what) {
        boolean newOpen = !oldOpen;
        long oldFlip = FLIP;
        float oldStart = oldOpen ? 0.0F : 90.0F;
        float justBefore = DoorSwing.angle(oldOpen, oldFlip, oldStart, flip - 1, 0.999F);
        float atFlip = DoorSwing.angle(newOpen, flip, angleAtFlip, flip, 0.0F);
        float justAfter = DoorSwing.angle(newOpen, flip, angleAtFlip, flip, 0.001F);

        assertEquals(angleAtFlip, atFlip, TOLERANCE, what + ": at the flip");
        assertEquals(atFlip, justBefore, 0.05F, what + ": one moment before");
        assertEquals(atFlip, justAfter, 0.05F, what + ": one moment after");
    }
}
