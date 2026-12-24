package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** The numbers are those of an adult Tyrannosaurus: walk 2.2, run 6.5 blocks per second. */
class TurnCircleTest {
    private static final double WALK = 0.11;
    private static final double RUN = 0.325;
    private static final double RADIUS = 5;
    private static final double TOP = 10;
    private static final double TOLERANCE = 0.001;

    @Test
    void atOrBelowTheWalkSpeedTheTopRateHolds() {
        assertEquals(10, turn(0), TOLERANCE);
        assertEquals(10, turn(0.05), TOLERANCE);
        assertEquals(10, turn(WALK), TOLERANCE);
    }

    /** 57.3 x 0.325 / 5. A Brachiosaurus runs 2.9 blocks per second on a circle of 6. */
    @Test
    void atTheRunATyrannosaurusTurnsThreePointSevenDegrees() {
        assertEquals(3.724, turn(RUN), TOLERANCE);
        assertEquals(1.385, TurnCircle.allowedTurnDegrees(0.145, 0.065, 0.145, 6, TOP), TOLERANCE);
    }

    /** Half way between the walk and the run: (10 + 3.724) / 2. A quarter: 10 - 6.276 / 4. */
    @Test
    void betweenWalkAndRunTheRateChangesInAStraightLine() {
        assertEquals(6.862, turn(0.2175), TOLERANCE);
        assertEquals(8.431, turn(0.16375), TOLERANCE);
    }

    @Test
    void aRadiusOfZeroGivesTheTopRate() {
        assertEquals(10, TurnCircle.allowedTurnDegrees(RUN, WALK, RUN, 0, TOP), TOLERANCE);
        assertEquals(10, TurnCircle.allowedTurnDegrees(1, WALK, RUN, 0, TOP), TOLERANCE);
    }

    /** 57.3 x 0.4 / 5. A Velociraptor at its run would turn 10.7 degrees on its circle of 2. */
    @Test
    void aboveTheRunItFollowsTheCircleAndNeverPassesTheTopRate() {
        assertEquals(4.584, turn(0.4), TOLERANCE);
        assertEquals(10, TurnCircle.allowedTurnDegrees(0.375, WALK, 0.375, 2, TOP), TOLERANCE);
        assertEquals(10, turn(2), TOLERANCE);
    }

    /** A species with one speed only: above it the circle holds at once. */
    @Test
    void aRunThatIsNoFasterThanTheWalkHasNoLineBetweenThem() {
        assertEquals(10, TurnCircle.allowedTurnDegrees(WALK, WALK, WALK, 5, TOP), TOLERANCE);
        assertEquals(1.375, TurnCircle.allowedTurnDegrees(0.12, WALK, WALK, 5, TOP), TOLERANCE);
    }

    @Test
    void theRadiusIsTheSpeedOverTheTurn() {
        assertEquals(5, TurnCircle.radiusBlocks(RUN, 3.724), TOLERANCE);
        assertEquals(0.63, TurnCircle.radiusBlocks(WALK, 10), TOLERANCE);
        assertEquals(0, TurnCircle.radiusBlocks(0, 10), TOLERANCE);
    }

    private static double turn(double groundSpeed) {
        return TurnCircle.allowedTurnDegrees(groundSpeed, WALK, RUN, RADIUS, TOP);
    }
}
