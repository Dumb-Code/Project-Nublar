package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

/** The rules of the walk backward that need no world: what is behind, the speed and the bodies. */
class ReverseMoveTest {
    /** An animal that looks to higher z. */
    private static final Vec3 FACING = new Vec3(0, 0, 1);

    private static final double TOLERANCE = 1.0E-9;

    @Test
    void aThreatStraightBehindOr75DegreesFromStraightBackIsBehind() {
        assertTrue(ReverseMove.isBehind(FACING, fromStraightBack(0)));
        assertTrue(ReverseMove.isBehind(FACING, fromStraightBack(75)));
        assertTrue(ReverseMove.isBehind(FACING, fromStraightBack(-75)));
    }

    @Test
    void oneTenDegreesAheadOfTheSideIsNot() {
        assertFalse(ReverseMove.isBehind(FACING, fromStraightBack(100)));
        assertFalse(ReverseMove.isBehind(FACING, fromStraightBack(-100)));
        assertFalse(ReverseMove.isBehind(FACING, fromStraightBack(180)));
    }

    /** The way to a place 5 blocks away, at an angle in degrees from straight back. */
    private static Vec3 fromStraightBack(double degrees) {
        double angle = Math.toRadians(degrees);
        return new Vec3(5 * Math.sin(angle), 0, -5 * Math.cos(angle));
    }

    /** A Triceratops: 0.07 blocks per tick, 20 acceleration ticks, so full speed after 13.3. */
    @Test
    void theSpeedReachesAThirdOfTheWalkSpeedAfterTwoThirdsOfTheAccelerationTicks() {
        double topSpeed = ReverseMove.topSpeed(0.07);
        assertEquals(0.07 / 3, topSpeed, TOLERANCE);

        double speed = 0;
        for (int tick = 1; tick <= 40; tick++) {
            speed = ReverseMove.speedUp(speed, topSpeed, 20);
            if (tick <= 13) {
                assertEquals(0.00175 * tick, speed, TOLERANCE, "at tick " + tick);
            } else {
                assertEquals(0.07 / 3, speed, TOLERANCE, "at tick " + tick);
            }
        }
    }

    /** A body at 5 blocks per tick that brakes by 1 goes 5 + 4 + 3 + 2 + 1 = 15 blocks. */
    @Test
    void theSpeedLeavesRoomForTheBrakingWithinTheBlocks() {
        assertEquals(5, ReverseMove.speedToStopWithin(15, 100, 1), TOLERANCE);
        assertEquals(1, ReverseMove.speedToStopWithin(1, 100, 1), TOLERANCE);
    }

    @Test
    void theSpeedLeavesRoomForTheBrakingWithinTheTicks() {
        assertEquals(3, ReverseMove.speedToStopWithin(100, 3, 1), TOLERANCE);
        assertEquals(1, ReverseMove.speedToStopWithin(100, 1, 1), TOLERANCE);
        assertEquals(0, ReverseMove.speedToStopWithin(100, 0, 1), TOLERANCE);
    }

    /** A step is never longer than the way that is left. */
    @Test
    void theLastStepEndsAtTheLimit() {
        assertEquals(0.25, ReverseMove.speedToStopWithin(0.25, 100, 1), TOLERANCE);
        assertEquals(0, ReverseMove.speedToStopWithin(0, 100, 1), TOLERANCE);
        assertEquals(0, ReverseMove.speedToStopWithin(-0.5, 100, 1), TOLERANCE);
    }

    @Test
    void twoBodiesAreAsDeepInEachOtherAsTheShortestLevelWayThatPartsThem() {
        AABB body = new AABB(0, 1, 0, 1, 3, 1);
        assertEquals(0.25, ReverseMove.overlap(body, new AABB(0.75, 1, 0, 2, 3, 1)), TOLERANCE);
        assertEquals(0.5, ReverseMove.overlap(body, new AABB(0.25, 1, 0.5, 2, 3, 2)), TOLERANCE);
        assertEquals(0, ReverseMove.overlap(body, new AABB(1.5, 1, 0, 2, 3, 1)), TOLERANCE);
    }

    /** The other one is half a block high, and stands one block lower. */
    @Test
    void aBodyBelowAnotherIsNotInItButIsInItsWayDown() {
        AABB body = new AABB(0, 1, 0, 1, 3, 1);
        AABB below = new AABB(0.75, 0, 0, 1.25, 0.5, 0.5);
        assertEquals(0, ReverseMove.overlap(body, below), TOLERANCE);
        assertEquals(0.25, ReverseMove.overlap(body.setMinY(0), below), TOLERANCE);
    }

    /**
     * An animal waits only for a mate that leaves its way back free: one that faces the same way.
     * Two that back toward each other would wait for ever.
     */
    @Test
    void onlyAMateThatFacesTheSameWayBacksAway() {
        Vec3 north = new Vec3(0, 0, -1);
        assertTrue(ReverseMove.isSameWay(north, 180));
        assertTrue(ReverseMove.isSameWay(north, 135));
        assertFalse(ReverseMove.isSameWay(north, 0));
        assertFalse(ReverseMove.isSameWay(north, -45));
    }
}
