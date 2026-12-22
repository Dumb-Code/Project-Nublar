package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class TurnBrakeTest {
    /** The modifier of a hunt, the movement speed and the turn rate of a large adult. */
    private static final double HUNT = 1.5;

    private static final double SPEED = 0.25;
    private static final double TURN = 10;

    /** Half the width of an adult Tyrannosaurus: vanilla calls a path node reached from there. */
    private static final double NODE_REACH = 0.78;

    @Test
    void aStraightOrWideTurnKeepsTheSpeed() {
        assertEquals(HUNT, TurnBrake.modifier(HUNT, SPEED, TURN, 0, 1));
        assertEquals(HUNT, TurnBrake.modifier(HUNT, SPEED, TURN, 20, 1.5));
        assertEquals(HUNT, TurnBrake.modifier(HUNT, SPEED, TURN, 90, 4));
    }

    /**
     * A place 1 block to the side lies on a circle with the radius 0.5. At 10 degrees per tick that
     * is a speed of 0.5 x 0.1745 = 0.0873 blocks per tick, and a hunt runs at 2.2026 x 0.375 x
     * 0.375 = 0.3097. The root of the ratio is 0.5308.
     */
    @Test
    void aPlaceInsideTheTurningCircleSlowsTheAnimal() {
        double expected = HUNT * 0.5308;
        assertEquals(expected, TurnBrake.modifier(HUNT, SPEED, TURN, 90, 1), 0.001);
        assertEquals(expected, TurnBrake.modifier(HUNT, SPEED, TURN, -90, 1), 0.001);
        assertEquals(expected, TurnBrake.modifier(HUNT, SPEED, TURN, 180, 1), 0.001);
    }

    @Test
    void theBrakeNeverStopsAnAnimalNorSpeedsItUp() {
        assertEquals(0.45, TurnBrake.modifier(HUNT, SPEED, TURN, 180, 0.01));
        assertEquals(0.3, TurnBrake.modifier(0.3, SPEED, TURN, 180, 0.01));
    }

    @Test
    void aBodyAtThePlaceKeepsTheModifier() {
        assertEquals(HUNT, TurnBrake.modifier(HUNT, SPEED, TURN, 0, 0));
        assertEquals(HUNT, TurnBrake.modifier(HUNT, SPEED, TURN, 180, 0));
    }

    /**
     * A hunt runs at 0.3097 blocks per tick, and 0.546 of the speed is left after each tick: 0.3097
     * / 0.454 = 0.682. At 0.375 blocks per tick it is 0.826.
     */
    @Test
    void aFasterBodyRollsFarther() {
        assertEquals(0.682, TurnBrake.rollBlocks(HUNT, SPEED), 0.001);
        double fasterSpeed = GroundSpeed.modifierFor(0.375, HUNT);
        assertEquals(0.826, TurnBrake.rollBlocks(HUNT, fasterSpeed), 0.001);
        assertEquals(0, TurnBrake.rollBlocks(0, SPEED));
    }

    /**
     * Each place 1 to 3 blocks round the body: with the brake it gets there, without it circles.
     */
    @Test
    void aBodyThatWalksAndTurnsReachesEachPlaceAroundIt() {
        for (double distance = 1; distance <= 3; distance += 0.5) {
            for (int angle = 0; angle < 360; angle += 15) {
                assertTrue(reaches(distance, angle, true), distance + " blocks away at " + angle);
            }
        }
        assertFalse(reaches(1.5, 90, false), "a body with no brake does not circle");
    }

    /** Walks a body from the origin, with its heading along x, for 200 ticks. */
    private static boolean reaches(double distance, int angle, boolean hasBrake) {
        double placeX = distance * Math.cos(Math.toRadians(angle));
        double placeZ = distance * Math.sin(Math.toRadians(angle));
        double x = 0;
        double z = 0;
        double heading = 0;
        double turn = 0;
        for (int tick = 0; tick < 200; tick++) {
            double dx = placeX - x;
            double dz = placeZ - z;
            if (Math.abs(dx) < NODE_REACH && Math.abs(dz) < NODE_REACH) {
                return true;
            }
            double wanted = Math.toDegrees(Math.atan2(dz, dx));
            double gap = Math.IEEEremainder(wanted - heading, 360);
            double modifier =
                    hasBrake
                            ? TurnBrake.modifier(HUNT, SPEED, TURN, gap, Math.hypot(dx, dz))
                            : HUNT;
            turn = TurnEasing.yawStep((float) gap, (float) turn, TURN);
            heading += turn;
            double step = GroundSpeed.groundSpeed(modifier, SPEED);
            x += step * Math.cos(Math.toRadians(heading));
            z += step * Math.sin(Math.toRadians(heading));
        }
        return false;
    }
}
