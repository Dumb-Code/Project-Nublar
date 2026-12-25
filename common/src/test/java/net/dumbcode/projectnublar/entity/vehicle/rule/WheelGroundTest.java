package net.dumbcode.projectnublar.entity.vehicle.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * How a car lies on ramps, kerbs and edges. The world is a set of block columns, and the measures
 * are those of {@code VehicleSpec}. At yaw 0 a car looks along z, and its left side is at +x.
 */
class WheelGroundTest {
    private static final double[] JEEP_FORWARD = {1.69, -1.69, 1.69, -1.69};
    private static final double[] JEEP_LEFT = {1.08, 1.08, -1.08, -1.08};
    private static final double[] TRUCK_FORWARD = {-0.5, -6.0, -7.82, -0.5, -6.0, -7.82};
    private static final double[] TRUCK_LEFT = {1.37, 1.37, 1.37, -1.37, -1.37, -1.37};

    private static final WheelGround.Columns FLAT = (x, z) -> 0.0;

    /** Half a block up per block. With one point per wheel the Jeep would jerk by 10 degrees. */
    private static final WheelGround.Columns SLABS = (x, z) -> 0.5 * z;

    /** The mean of the two halves of a stair. */
    private static final WheelGround.Columns STAIRS = (x, z) -> z + 0.75;

    @Test
    void onFlatGroundACarStandsLevel() {
        for (Car car : cars()) {
            car.at(FLAT, 3.3, 0.0, 7.7, 33.0F);
            assertPose(car, 0.0, 0.0, 0.0, 1.0E-9);
        }
    }

    /** The ground of a slab ramp is an even plane, so the pitch is that of the ramp everywhere. */
    @Test
    void aSlabRampIsAnEvenSlope() {
        for (Car car : cars()) {
            double before = Double.NaN;
            for (double z = 40.0; z < 42.0; z += 0.05) {
                car.at(SLABS, 4.5, highestUnder(car, z), z, 0.0F);
                assertEquals(26.6, car.pose.pitchDegrees(), 0.1, "at z " + z);
                assertEquals(0.0, car.pose.rollDegrees(), 1.0E-9);
                double height = car.height();
                if (!Double.isNaN(before)) {
                    assertEquals(0.025, height - before, 1.0E-6, "the rise at z " + z);
                }
                before = height;
            }
        }
    }

    /** The noses of the two cars reach 2.80 and 1.63 blocks ahead. */
    private static double highestUnder(Car car, double z) {
        return 0.5 * Math.floor(z + (car.truck ? 1.63 : 2.80));
    }

    @Test
    void aStairRampIsAnEvenSlopeToo() {
        Car jeep = jeep();
        for (double z = 40.0; z < 42.0; z += 0.05) {
            jeep.at(STAIRS, 4.5, Math.floor(z + 2.80) + 1.0, z, 0.0F);
            // GroundPose holds a pitch of 45 degrees at 37.
            assertEquals(37.0, jeep.pose.pitchDegrees(), 1.0E-9, "at z " + z);
        }
    }

    /** A wheel rolls up a kerb of one block over the length of a block, not in one jump. */
    @Test
    void aKerbLiftsTheFrontEvenly() {
        Car jeep = jeep();
        WheelGround.Columns kerb = (x, z) -> z >= 10 ? 1.0 : 0.0;
        // The front axle is 1.69 ahead: half a block before the edge, on it, half a block behind.
        jeep.at(kerb, 4.5, 1.0, 10.0 - 1.69 - 0.5, 0.0F);
        assertPose(jeep, 0.0, 0.0, 0.0, 1.0E-9);
        jeep.at(kerb, 4.5, 1.0, 10.0 - 1.69, 0.0F);
        assertPose(jeep, 0.25, 8.4, 0.0, 0.05);
        jeep.at(kerb, 4.5, 1.0, 10.0 - 1.69 + 0.5, 0.0F);
        assertPose(jeep, 0.5, 16.5, 0.0, 0.05);
    }

    /** The picture rolls its wheels over the real blocks. */
    @Test
    void eachWheelKnowsTheRealTopOfItsOwnBlockColumn() {
        // Half a block higher per block to the south, and one more on the left side.
        WheelGround.Columns steps =
                (x, z) -> z >= 14 ? Double.NaN : (z >= 10 ? 0.5 : 0.0) + (x >= 5 ? 1.0 : 0.0);
        Car jeep = jeep();
        jeep.at(steps, 5.0, 1.5, 10.0, 0.0F);
        // Left front, left rear, right front, right rear, above the car's place of 1.5.
        assertEquals(0.0, jeep.ground.top(0), 1.0E-9);
        assertEquals(-0.5, jeep.ground.top(1), 1.0E-9);
        assertEquals(-1.0, jeep.ground.top(2), 1.0E-9);
        assertEquals(-1.5, jeep.ground.top(3), 1.0E-9);

        jeep.at(steps, 5.0, 1.5, 13.0, 0.0F);
        assertTrue(Double.isNaN(jeep.ground.top(0)), "no ground in reach");
        assertEquals(0.0, jeep.ground.top(1), 1.0E-9);
    }

    /** The car stands on the ground, and what is higher beside it is not under its wheels. */
    @Test
    void aKerbOrAWallBesideTheCarDoesNotLiftIt() {
        for (Car car : cars()) {
            double side = car.truck ? 1.82 : 1.41;
            for (double top : new double[] {0.5, 1.0, 3.0}) {
                car.at((x, z) -> x >= 8 ? top : 0.0, 8.0 - side, 0.0, 30.3, 0.0F);
                assertPose(car, 0.0, 0.0, 0.0, 1.0E-9);
            }
        }
    }

    /** Off a kerb of one block: half over it leans by the slope of one block to the track. */
    @Test
    void overTheSideOfAOneBlockRampTheCarLeansEvenlyAndEndsLevel() {
        for (Car car : cars()) {
            crossTheSide(car, 1.0, car.truck ? 20.05 : 24.84);
            assertPose(car, 0.0, 0.0, 0.0, 1.0E-9);
        }
    }

    /** With a drop of two blocks or of twenty beside it the car leans no more than with one. */
    @Test
    void overTheSideOfAHigherRampTheCarLeansByOneBlockAndKeepsThat() {
        for (Car car : cars()) {
            double lean = car.truck ? 20.05 : 24.84;
            for (double height : new double[] {2.0, 20.0}) {
                crossTheSide(car, height, lean);
                // The body still lies on the edge with a few centimetres. It falls from this pose.
                assertEquals(lean, car.pose.rollDegrees(), 0.02);
                assertEquals(height - 0.5, car.height(), 0.02);
            }
        }
    }

    /**
     * Moves a car sideways over the side edge of a platform, one centimetre at a time. It leans to
     * the left, evenly, and goes no way back.
     */
    private static void crossTheSide(Car car, double height, double lean) {
        WheelGround.Columns platform = (x, z) -> x < 20 ? height : 0.0;
        double half = car.truck ? 1.37 : 1.08;
        double roll = 0.0;
        double most = 0.0;
        for (double x = 20.0 - half - 0.6; x < 20.0 + half + 0.6; x += 0.01) {
            car.at(platform, x, height, 30.3, 0.0F);
            double now = car.pose.rollDegrees();
            assertTrue(now >= -1.0E-9, "it leans to the wrong side at x " + x);
            assertTrue(Math.abs(now - roll) < 0.45, "a jump to " + now + " at x " + x);
            assertEquals(0.0, car.pose.pitchDegrees(), 1.0E-9);
            roll = now;
            most = Math.max(most, now);
        }
        assertEquals(lean, most, 0.02);
    }

    @Test
    void overACliffAheadTheCarStaysLevel() {
        for (Car car : cars()) {
            WheelGround.Columns cliff = (x, z) -> z < 50 ? 3.0 : 0.0;
            double tail = car.truck ? 10.04 : 3.09;
            for (double z = 44.0; z < 50.0 + tail; z += 0.05) {
                car.at(cliff, 4.5, 3.0, z, 0.0F);
                assertPose(car, 3.0, 0.0, 0.0, 1.0E-9);
            }
            assertTrue(car.ground.isFrontHanging());
        }
    }

    /** The slope goes down to the edge; the car does not lift its nose there. */
    @Test
    void overACliffAtTheEndOfASlopeTheCarKeepsTheSlope() {
        Car jeep = jeep();
        WheelGround.Columns slope = (x, z) -> z < 50 ? 10.0 - 0.5 * (z - 40) : -20.0;
        jeep.at(slope, 4.5, 7.5, 48.6, 0.0F);
        assertTrue(jeep.ground.isFrontHanging());
        assertTrue(jeep.pose.pitchDegrees() < -17.0, "pitch " + jeep.pose.pitchDegrees());
    }

    @Test
    void theEndOfARampLiesAcrossAndItsSideDoesNot() {
        Car jeep = jeep();
        WheelGround.Columns end = (x, z) -> z < 50 ? 2.0 : 0.0;
        jeep.at(end, 4.5, 2.0, 48.0, 0.0F);
        assertFalse(jeep.ground.isFrontHanging());
        jeep.at(end, 4.5, 2.0, 48.5, 0.0F);
        assertTrue(jeep.ground.isFrontHanging());
        assertTrue(jeep.ground.isDropAcross(true));
        assertFalse(jeep.ground.isRearHanging());
        jeep.at(end, 4.5, 2.0, 48.8, 20.0F);
        assertTrue(jeep.ground.isFrontHanging() && jeep.ground.isDropAcross(true));

        // Ten degrees off the line of the edge: both front wheels are past it, one behind the
        // other.
        WheelGround.Columns side = (x, z) -> x < 20 ? 2.0 : 0.0;
        jeep.at(side, 20.9, 2.0, 30.0, -10.0F);
        assertTrue(jeep.ground.isFrontHanging());
        assertFalse(jeep.ground.isDropAcross(true));

        // At 30 degrees both of them still have the ramp behind them, one much nearer.
        jeep.at(side, 20.3, 2.0, 30.0, -30.0F);
        assertTrue(jeep.ground.isFrontHanging());
        assertFalse(jeep.ground.isDropAcross(true));
    }

    /** The fall over a side is no jump: the keys do not tilt the car there. */
    @Test
    void aCarThatDrivesOverASideKnowsItUntilItsWheelsHaveGroundAgain() {
        for (int side = -1; side <= 1; side += 2) {
            for (Car car : cars()) {
                boolean east = side > 0;
                WheelGround.Columns ledge = (x, z) -> x < 20 == east ? 2.0 : 0.0;
                drive(car, ledge, 20.0 - 2.2 * side, 2.0, 30.0, side * -10.0F, 0.5);
                assertTrue(car.ground.isHanging());
                assertTrue(car.ground.isOverASide(), "side " + side);

                car.at((x, z) -> 0.0, 20.0 + 3.0 * side, 0.0, 60.0, side * -10.0F);
                assertFalse(car.ground.isOverASide(), "it is down");
            }
        }
    }

    /**
     * At 45 degrees an edge is as much beside the car as ahead of it. Far out in the world the
     * rounding made a side of it in one place and a front in the next.
     */
    @Test
    void anEdgeAtFortyFiveDegreesIsASideEverywhereInTheWorld() {
        for (double far :
                new double[] {0.0, 1_234_567.0, -5_925_307.0, -9_000_097.0, 29_000_000.0}) {
            for (Car car : cars()) {
                WheelGround.Columns ledge = (x, z) -> x < far + 20.0 ? 2.0 : 0.0;
                drive(car, ledge, far + 17.0, 2.0, far + 30.3, -45.0F, 0.2);
                assertTrue(car.ground.isHanging());
                assertTrue(car.ground.isOverASide(), "at " + far);
            }
        }
    }

    /** At a slant one front wheel leaves the cliff first, and the last one hangs alone. */
    @Test
    void aCarThatDrivesOverACliffAheadIsNeverOverASide() {
        WheelGround.Columns cliff = (x, z) -> z < 50 ? 2.0 : 0.0;
        for (Car car : cars()) {
            for (float yaw = -20.0F; yaw <= 20.0F; yaw += 5.0F) {
                for (double step : new double[] {0.1, 0.4, 1.4}) {
                    Car next = new Car(car.truck);
                    double z = 40.0;
                    double x = 4.5;
                    while (!next.ground.isHanging()) {
                        next.at(cliff, x, 2.0, z, yaw);
                        assertFalse(next.ground.isOverASide(), "yaw " + yaw + " at z " + z);
                        x -= step * Math.sin(Math.toRadians(yaw));
                        z += step * Math.cos(Math.toRadians(yaw));
                    }
                }
            }
        }
    }

    /** A teleport or a new driver starts anew: the edge of the old place counts no more. */
    @Test
    void aCarThatIsSomewhereElseIsNoLongerOverTheOldSide() {
        Car jeep = jeep();
        WheelGround.Columns ledge = (x, z) -> x < 20 ? 2.0 : 0.0;
        drive(jeep, ledge, 17.8, 2.0, 30.0, -10.0F, 0.5);
        assertTrue(jeep.ground.isOverASide());
        jeep.ground.forget();
        WheelGround.Columns cliff = (x, z) -> z < 50 ? 2.0 : 0.0;
        jeep.at(cliff, 4.5, 2.0, 48.5, 0.0F);
        assertTrue(jeep.ground.isFrontHanging());
        assertFalse(jeep.ground.isOverASide());

        // In the air over low ground no edge is near.
        jeep.ground.forget();
        jeep.at(cliff, 4.5, 2.0, 70.0, 0.0F);
        assertTrue(jeep.ground.isHanging());
        assertFalse(jeep.ground.isOverASide());
    }

    /** Drives a car straight on by some steps, or until it has no wheel on the ground. */
    private static void drive(
            Car car,
            WheelGround.Columns world,
            double fromX,
            double height,
            double fromZ,
            float yaw,
            double step) {
        for (int i = 0; i < 80 && !car.ground.isHanging(); i++) {
            double x = fromX - i * step * Math.sin(Math.toRadians(yaw));
            double z = fromZ + i * step * Math.cos(Math.toRadians(yaw));
            car.at(world, x, height, z, yaw);
        }
    }

    /** The tail still lies on the edge. A middle axle over the ground holds the truck. */
    @Test
    void aCarHangsWhenItsLastAxleHasLeftTheEdge() {
        WheelGround.Columns cliff = (x, z) -> z < 50 ? 2.0 : 0.0;
        for (Car car : cars()) {
            double lastAxle = car.truck ? 7.82 : 1.69;
            car.at(cliff, 4.5, 2.0, 50.0 + lastAxle - 0.1, 0.0F);
            assertFalse(car.ground.isHanging());
            car.at(cliff, 4.5, 2.0, 50.0 + lastAxle + 0.1, 0.0F);
            assertTrue(car.ground.isHanging());
            // Backward, with the nose on the edge.
            double firstAxle = car.truck ? -0.5 : 1.69;
            Car back = new Car(car.truck);
            back.at((x, z) -> z >= 50 ? 2.0 : 0.0, 4.5, 2.0, 49.9 - firstAxle, 0.0F);
            assertTrue(back.ground.isHanging());
        }
        Car truck = truck();
        truck.at((x, z) -> z >= 43 && z < 45 ? 2.0 : 0.0, 4.5, 2.0, 50.0, 0.0F);
        assertFalse(truck.ground.isHanging());
    }

    /** A car that slides off an edge comes down onto this ground. */
    @Test
    void theHighestGroundUnderTheWheelsIsKnownWhereverTheyHang() {
        Car jeep = jeep();
        jeep.at((x, z) -> z < 50 ? 6.0 : x < 4 ? 1.0 : 2.0, 4.5, 6.0, 51.8, 0.0F);
        assertTrue(jeep.ground.isHanging());
        assertEquals(2.0, jeep.ground.highestUnderWheels(), 0.0);
        jeep.at((x, z) -> z < 50 ? 6.0 : x < 4 ? 1.0 : Double.NaN, 4.5, 6.0, 51.8, 0.0F);
        assertEquals(1.0, jeep.ground.highestUnderWheels(), 0.0);
        jeep.at((x, z) -> z < 50 ? 6.0 : Double.NaN, 4.5, 6.0, 51.8, 0.0F);
        assertTrue(Double.isNaN(jeep.ground.highestUnderWheels()));
    }

    /** Its tail is on a ledge, and its wheels stand on the floor: it can brake. */
    @Test
    void aCarWithItsWheelsOnTheFloorDoesNotHang() {
        Car jeep = jeep();
        jeep.at((x, z) -> z < 20 ? 1.0 : 0.0, 4.5, 1.0, 22.8, 0.0F);
        jeep.at((x, z) -> z < 20 ? 2.0 : 0.0, 4.5, 2.0, 22.9, 0.0F);
        assertTrue(jeep.ground.isFrontHanging() && jeep.ground.isRearHanging());
        assertFalse(jeep.ground.isHanging());
        assertEquals(0.0, jeep.ground.lowestStanding(), 1.0E-9);
    }

    /** A ditch of one block under a wheel is no drop that the car falls into. */
    @Test
    void aHoleUnderAnAxleDoesNotTiltTheCar() {
        Car jeep = jeep();
        jeep.at((x, z) -> z == 31 ? -4.0 : 0.0, 4.5, 0.0, 30.0, 0.0F);
        assertPose(jeep, 0.0, 0.0, 0.0, 1.0E-9);
    }

    @Test
    void withNoGroundAnywhereTheLastPoseStays() {
        Car jeep = jeep();
        jeep.at(SLABS, 4.5, highestUnder(jeep, 40.0), 40.0, 0.0F);
        double pitch = jeep.pose.pitchDegrees();
        jeep.at((x, z) -> Double.NaN, 4.5, 60.0, 40.0, 0.0F);
        assertEquals(pitch, jeep.pose.pitchDegrees(), 0.0);
        assertTrue(Double.isNaN(jeep.ground.middleHeight()));
    }

    /** Its wheels are on the floor, and its tail slides from a low ledge onto a high one. */
    @Test
    void anEdgeUnderTheTailDoesNotLiftWheelsThatStandOnTheFloor() {
        for (Car car : cars()) {
            double tail = car.truck ? 9.7 : 2.8;
            car.at((x, z) -> z < 20 ? 1.0 : 0.0, 4.5, 1.0, 20.0 + tail, 0.0F);
            assertPose(car, 0.0, 0.0, 0.0, 1.0E-9);
            car.at((x, z) -> z < 20 ? 2.0 : 0.0, 4.5, 2.0, 20.1 + tail, 0.0F);
            assertPose(car, 0.0, 0.0, 0.0, 1.0E-9);
        }
    }

    /** One side is on a ramp and climbs a step. The other wheels leave the floor after it. */
    @Test
    void theOuterWheelsRiseNoFasterThanTheCarRolls() {
        Car jeep = jeep();
        jeep.at(FLAT, 20.0, 0.0, 30.0, 0.0F);
        for (int tick = 1; tick <= 4; tick++) {
            jeep.at((x, z) -> x < 20 ? 2.0 : 0.0, 20.0, 2.0, 30.0 + 0.1 * tick, 0.0F);
            // One and a half blocks per block of way and a tenth: a quarter of a block per tick.
            assertEquals(0.25 * tick, 2.0 + jeep.ground.at(1.69, 1.08), 1.0E-9);
        }
    }

    /** It comes down by a quarter of a block per tick, and not two blocks in one. */
    @Test
    void aCarThatIsSetDownFromAnEdgeSettlesInAFewTicks() {
        for (Car car : cars()) {
            double tail = car.truck ? 9.7 : 2.8;
            car.at((x, z) -> z < 20 ? 2.0 : 0.0, 4.5, 2.0, 20.0 + tail, 0.0F);
            assertPose(car, 2.0, 0.0, 0.0, 1.0E-9);
            for (int tick = 1; tick <= 8; tick++) {
                car.at(FLAT, 4.5, 0.0, 20.0 + tail + 0.1 * tick, 0.0F);
                assertPose(car, 2.0 - 0.25 * tick, 0.0, 0.0, 1.0E-9);
            }
        }
    }

    /** The picture asks in each tick of a fall too. The ledge that it left does not count then. */
    @Test
    void afterAFallTheWheelsAreOnTheGroundAndNotOnTheLedge() {
        for (Car car : cars()) {
            car.at((x, z) -> 8.0, 4.5, 8.0, 30.0, 0.0F);
            for (double y = 7.0; y > 0.0; y -= 0.9) {
                car.at(FLAT, 4.5, y, 30.0, 0.0F);
            }
            car.at(FLAT, 4.5, 0.0, 30.0, 0.0F);
            assertPose(car, 0.0, 0.0, 0.0, 1.0E-9);
        }
    }

    /** The left side is +x at yaw 0, and a roll above 0 means that the left side is low. */
    @Test
    void theLowNoseOfAFlyingCarTouchesFirst() {
        Car jeep = jeep();
        assertFalse(jeep.touches(FLAT, 1.0, -30.0, 0.0));
        assertTrue(jeep.touches(FLAT, 0.8, -30.0, 0.0));
        assertTrue(jeep.touches(FLAT, 0.8, 30.0, 0.0));
        assertFalse(jeep.touches(FLAT, 0.6, 0.0, 30.0));
        assertTrue(jeep.touches(FLAT, 0.5, 0.0, 30.0));
        assertTrue(jeep.touches((x, z) -> x > 4 ? 0.0 : -9.0, 0.5, 0.0, 30.0));
        assertFalse(jeep.touches((x, z) -> x > 4 ? 0.0 : -9.0, 0.5, 0.0, -30.0));
        assertFalse(jeep.touches((x, z) -> Double.NaN, 0.5, -30.0, 30.0));
    }

    /**
     * The nose of a Jeep is down by 30 degrees and one side by 20. Its low front wheel is 1.46
     * blocks ahead for the pitch alone, and the roll brings it 0.18 back: from z 12.16 to 11.98.
     */
    @Test
    void withPitchAndRollTheLowWheelTouchesTheBlockUnderIt() {
        Car jeep = jeep();
        assertTrue(touchesOnly(jeep, 5, 11, 20.0), "the left wheel is over this block");
        assertFalse(touchesOnly(jeep, 5, 12, 20.0), "no wheel is over the block ahead of it");
        assertTrue(touchesOnly(jeep, 3, 11, -20.0), "the right wheel");
        assertFalse(touchesOnly(jeep, 3, 12, -20.0));
    }

    /** One block column is the only ground there is. */
    private static boolean touchesOnly(Car jeep, int blockX, int blockZ, double roll) {
        WheelGround.Columns one = (x, z) -> x == blockX && z == blockZ ? 0.0 : Double.NaN;
        return jeep.ground.touches(one, 4.5, 1.1, 10.7, 0.0F, -30.0, roll);
    }

    /** What a moving car costs in each tick. */
    @Test
    void eachColumnIsReadOnceAndNotMoreThanTheseAre() {
        assertEquals(25, mostReads(jeep()));
        assertEquals(46, mostReads(truck()));
    }

    private static int mostReads(Car car) {
        int most = 0;
        for (int step = 0; step < 720; step++) {
            java.util.Set<Long> seen = new java.util.HashSet<>();
            car.at(
                    (x, z) -> {
                        assertTrue(seen.add(x * 1000L + z), "a column was read twice");
                        return 0.0;
                    },
                    30.0 + step * 0.037,
                    0.0,
                    30.0 + step * 0.053,
                    step * 0.5F);
            assertEquals(seen.size(), car.ground.reads());
            most = Math.max(most, car.ground.reads());
        }
        return most;
    }

    private static void assertPose(
            Car car, double height, double pitch, double roll, double tolerance) {
        assertEquals(height, car.height(), tolerance, "height");
        assertEquals(pitch, car.pose.pitchDegrees(), tolerance, "pitch");
        assertEquals(roll, car.pose.rollDegrees(), tolerance, "roll");
    }

    private static Car jeep() {
        return new Car(false);
    }

    private static Car truck() {
        return new Car(true);
    }

    private static Car[] cars() {
        return new Car[] {jeep(), truck()};
    }

    /** One car with its reader and its pose. */
    private static final class Car {
        private final boolean truck;
        private final double[] forward;
        private final double[] left;
        private final WheelGround ground;
        private final GroundPose pose;
        private double y;

        Car(boolean truck) {
            this.truck = truck;
            forward = truck ? TRUCK_FORWARD : JEEP_FORWARD;
            left = truck ? TRUCK_LEFT : JEEP_LEFT;
            ground = new WheelGround(truck ? 1.63 : 2.80, truck ? -10.04 : -3.09, forward, left);
            pose = new GroundPose(forward.length);
        }

        void at(WheelGround.Columns world, double x, double height, double z, float yaw) {
            y = height;
            ground.read(world, x, height, z, yaw);
            GroundPose.solve(
                    pose,
                    ground,
                    forward,
                    left,
                    truck ? 7.32 : 3.37,
                    truck ? 2.74 : 2.16,
                    truck ? 0.223 : 0.17);
        }

        boolean touches(WheelGround.Columns world, double height, double pitch, double roll) {
            return ground.touches(world, 4.5, height, 30.0, 0.0F, pitch, roll);
        }

        /** The height of the drawn car in the world. */
        double height() {
            return y + pose.chassisHeight();
        }
    }
}
