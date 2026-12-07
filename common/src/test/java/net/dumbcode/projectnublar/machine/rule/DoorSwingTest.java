package net.dumbcode.projectnublar.machine.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** The door swing: 9 degrees per tick, linear, from the angle at the last flip. */
class DoorSwingTest {

    private static final float TOLERANCE = 1.0E-4F;
    private static final long FLIP = 1000L;

    @Test
    void aFullSwingTakesTenTicks() {
        assertEquals(81.0F, DoorSwing.angle(true, FLIP, 0.0F, FLIP + 9, 0.0F), TOLERANCE);
        assertEquals(90.0F, DoorSwing.angle(true, FLIP, 0.0F, FLIP + 10, 0.0F), TOLERANCE);
        assertEquals(9.0F, DoorSwing.angle(false, FLIP, 90.0F, FLIP + 9, 0.0F), TOLERANCE);
        assertEquals(0.0F, DoorSwing.angle(false, FLIP, 90.0F, FLIP + 10, 0.0F), TOLERANCE);
    }

    @Test
    void aFlipInTheMiddleStartsFromTheCurrentAngle() {
        float openedFor4Ticks = DoorSwing.angle(true, FLIP, 0.0F, FLIP + 4, 0.0F);
        assertEquals(36.0F, openedFor4Ticks, TOLERANCE);

        long closeFlip = FLIP + 4;
        assertEquals(
                36.0F,
                DoorSwing.angle(false, closeFlip, openedFor4Ticks, closeFlip, 0.0F),
                TOLERANCE,
                "no jump at the flip");
        assertEquals(
                9.0F,
                DoorSwing.angle(false, closeFlip, openedFor4Ticks, closeFlip + 3, 0.0F),
                TOLERANCE);
        assertEquals(
                0.0F,
                DoorSwing.angle(false, closeFlip, openedFor4Ticks, closeFlip + 4, 0.0F),
                TOLERANCE);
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
        assertEquals(22.5F, DoorSwing.angle(true, FLIP, 0.0F, FLIP + 2, 0.5F), TOLERANCE);
        assertEquals(67.5F, DoorSwing.angle(false, FLIP, 90.0F, FLIP + 2, 0.5F), TOLERANCE);
    }

    @Test
    void aRestingDoorIsNotMoving() {
        assertFalse(DoorSwing.moving(true, FLIP, 0.0F, FLIP + 10, 0.0F));
        assertFalse(DoorSwing.moving(false, FLIP, 90.0F, FLIP + 10, 0.0F));
        assertFalse(DoorSwing.moving(false, FLIP, 0.0F, FLIP, 0.0F));
        assertTrue(DoorSwing.moving(true, FLIP, 0.0F, FLIP + 9, 0.0F));
        assertTrue(DoorSwing.moving(false, FLIP, 36.0F, FLIP + 1, 0.0F));
    }
}
