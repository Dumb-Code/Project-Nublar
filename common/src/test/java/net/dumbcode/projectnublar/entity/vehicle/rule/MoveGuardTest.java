package net.dumbcode.projectnublar.entity.vehicle.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** The limits that the server holds against a changed client. */
class MoveGuardTest {
    private static final double TOLERANCE = 1.0E-6;
    private static final double LAUNCH = 0.7;
    private static final double JEEP_WHEELBASE = 3.37;
    private static final double TRUCK_WHEELBASE = 6.41;

    @Test
    void theGuardSpeedOfTheJeepIsThirtyEightPointFive() {
        assertEquals(38.5, MoveGuard.guardSpeed(VehicleHandling.JEEP_START), TOLERANCE);
        assertEquals(1.925, MoveGuard.wayPerTick(VehicleHandling.JEEP_START), TOLERANCE);
        assertEquals(27.5, MoveGuard.guardSpeed(VehicleHandling.TRUCK_START), TOLERANCE);
    }

    @Test
    void aGroundFactorAboveOneRaisesTheGuardSpeed() {
        assertEquals(46.2, MoveGuard.guardSpeed(jeep(28.0, 1.2)), TOLERANCE);
    }

    @Test
    void theGuardSpeedNeverPassesFortyEightPointFour() {
        assertEquals(48.4, MoveGuard.guardSpeed(jeep(44.0, 1.5)), TOLERANCE);
    }

    /** The heading turns by at most 5.73 and 3.08 degrees, and a slide of 38 goes in 6 ticks. */
    @Test
    void theTurnOfOneTickIsTheSharpestCurveAndTheEndOfASlide() {
        assertEquals(
                13.27, MoveGuard.turnPerTick(VehicleHandling.JEEP_START, JEEP_WHEELBASE), 0.01);
        assertEquals(
                10.36, MoveGuard.turnPerTick(VehicleHandling.TRUCK_START, TRUCK_WHEELBASE), 0.01);
    }

    @Test
    void theCeilingIsZeroAtTheStartAndPeaksNearSixBlocks() {
        assertEquals(0.0, MoveGuard.ceiling(0, LAUNCH), TOLERANCE);
        assertEquals(0.7, MoveGuard.ceiling(1, LAUNCH), TOLERANCE);
        assertEquals(1.36, MoveGuard.ceiling(2, LAUNCH), TOLERANCE);

        double peak = 0.0;
        for (int moves = 0; moves < 200; moves++) {
            peak = Math.max(peak, MoveGuard.ceiling(moves, LAUNCH));
        }
        assertEquals(6.48, peak, TOLERANCE);
    }

    @Test
    void atTheEndTheCeilingFallsByOneBlockPerMove() {
        for (int moves = 43; moves < 2000; moves += 41) {
            double fall = MoveGuard.ceiling(moves, LAUNCH) - MoveGuard.ceiling(moves + 1, LAUNCH);
            assertEquals(1.0, fall, TOLERANCE);
        }
        assertEquals(-6.02, MoveGuard.ceiling(43, LAUNCH), TOLERANCE);
    }

    /** With no launch the ceiling is the fall of a car that rolls off a cliff. */
    @Test
    void withNoLaunchTheCeilingNeverRises() {
        assertEquals(0.0, MoveGuard.ceiling(1, 0.0), TOLERANCE);
        assertEquals(-0.04, MoveGuard.ceiling(2, 0.0), TOLERANCE);
        assertEquals(-0.12, MoveGuard.ceiling(3, 0.0), TOLERANCE);
    }

    /** Set back at any point of its fall, a car that then falls from rest stays under the limit. */
    @Test
    void aCarThatIsSetBackAgainAndAgainInOneFallStaysUnderTheSinkLimit() {
        assertEquals(0.0, MoveGuard.sink(5), TOLERANCE);
        assertEquals(-0.04, MoveGuard.sink(6), TOLERANCE);

        for (int movesPerFall = 6; movesPerFall < 40; movesPerFall++) {
            double height = 0.0;
            int moves = 0;
            for (int start = 0; start < 20; start++) {
                double speed = 0.0;
                for (int move = 0; move < movesPerFall; move++) {
                    height += speed;
                    speed = Math.max(-1.0, speed - 0.04);
                    moves++;
                    assertTrue(
                            height <= MoveGuard.sink(moves) + TOLERANCE,
                            "move " + moves + " with " + movesPerFall + " moves per fall");
                }
            }
        }
    }

    private static VehicleHandling jeep(double topSpeed, double roadSpeed) {
        VehicleHandling start = VehicleHandling.JEEP_START;
        VehicleHandling.Engine engine = start.engine();
        VehicleHandling.GroundTable ground = start.ground();
        return new VehicleHandling(
                new VehicleHandling.Engine(
                        topSpeed,
                        engine.secondsToTopSpeed(),
                        engine.engineTrim(),
                        engine.reverseShare(),
                        engine.braking(),
                        engine.hardBrakeShare(),
                        engine.coasting()),
                start.steering(),
                start.drift(),
                start.slipstream(),
                start.air(),
                new VehicleHandling.GroundTable(
                        new VehicleHandling.Surface(roadSpeed, 1.0),
                        ground.grass(),
                        ground.dirt(),
                        ground.sand(),
                        ground.mud(),
                        ground.ice(),
                        ground.wadeSpeedShare(),
                        ground.deepWaterSpeed()),
                start.hits(),
                start.extras());
    }
}
