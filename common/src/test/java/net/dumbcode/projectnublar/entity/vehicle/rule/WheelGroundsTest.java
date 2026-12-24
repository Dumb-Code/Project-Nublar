package net.dumbcode.projectnublar.entity.vehicle.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Random;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** The picture sees deeper ground than the car drives on, and the driving does not feel it. */
class WheelGroundsTest {
    private static final double[] JEEP_FORWARD = {1.69, -1.69, 1.69, -1.69};
    private static final double[] JEEP_LEFT = {1.08, 1.08, -1.08, -1.08};
    private static final double[] TRUCK_FORWARD = {-0.5, -6.0, -7.82, -0.5, -6.0, -7.82};
    private static final double[] TRUCK_LEFT = {1.37, 1.37, 1.37, -1.37, -1.37, -1.37};

    /** Even ground at 40, and from z 0 on a stair down at 45 degrees. */
    private static double downhill(int x, int z) {
        return z < 0 ? 40.0 : 39.75 - z;
    }

    /**
     * Over the top of a long stair ramp a Jeep flies at 28 blocks per second and comes down on the
     * slope. The highest block under it is at its tail, and its front wheels are 5 below that. It
     * lands as if they had less ground: with its real angle it would lose half of its speed.
     */
    @Test
    void aJeepThatLandsOnASteepSlopeDownGetsTheAngleThatItAlwaysGot() {
        double[][] landings = {
            {10.0, -3.2269}, {10.1, -17.9235}, {10.5, -11.5713}, {10.9, -4.9184}
        };
        for (double[] landing : landings) {
            double z = landing[0];
            double y = 40.0 - Math.floor(z - 3.09);
            WheelGrounds grounds = jeep();
            grounds.read(WheelGroundsTest::downhill, 4.5, y + 1.0, z - 1.4, 0.0F);
            // In the tick of the landing the car forgets its wheels, and only then it asks.
            grounds.driven().forget();
            grounds.read(WheelGroundsTest::downhill, 4.5, y, z, 0.0F);

            assertEquals(landing[1], pitch(grounds.driven()), 1.0E-4, "the landing at z " + z);
            assertEquals(-37.0, pitch(grounds.drawn()), 1.0E-9, "the picture at z " + z);
        }
    }

    /** A car that lands forgets its wheels. Else the picture would sink to the ground slowly. */
    @Test
    void afterALandingThePictureStandsOnTheNewGroundAtOnce() {
        WheelGrounds grounds = jeep();
        grounds.read((x, z) -> 40.0, 4.5, 40.0, 0.0, 0.0F);
        grounds.driven().forget();
        grounds.read((x, z) -> 37.0, 4.5, 37.0, 0.0, 0.0F);
        assertEquals(37.0, grounds.driven().middleHeight(), 1.0E-9);
        assertEquals(37.0, grounds.drawn().middleHeight(), 1.0E-9);
    }

    /** On a slope of 45 degrees the last wheels are as far below the nose as they are behind it. */
    @Test
    void thePictureLooksOneBlockBelowTheLastWheelsOnTheSteepestRamp() {
        assertEquals(5.49, jeep().reach(), 1.0E-9);
        assertEquals(10.45, truck().reach(), 1.0E-9);
    }

    /** The old reader of half a length is the measure, over wild ground with deep holes. */
    @Test
    void whatACarDrivesOnIsTheGroundWithinHalfItsLength() {
        Random random = new Random(43);
        double[] tops = new double[64 * 64];
        for (int column = 0; column < tops.length; column++) {
            tops[column] = 0.5 * random.nextInt(4) - (random.nextInt(4) == 0 ? 6.0 : 0.0);
        }
        WheelGround.Columns wild = (x, z) -> tops[(x & 63) * 64 + (z & 63)];
        for (boolean truck : new boolean[] {false, true}) {
            double reach = truck ? 5.835 : 2.945;
            WheelGrounds grounds = truck ? truck() : jeep();
            WheelGround old =
                    truck
                            ? new WheelGround(1.63, -10.04, TRUCK_FORWARD, TRUCK_LEFT)
                            : new WheelGround(2.80, -3.09, JEEP_FORWARD, JEEP_LEFT);
            boolean differs = false;
            for (int tick = 0; tick < 2000; tick++) {
                double x = 20.0 + 0.31 * tick;
                double y = 0.5 * random.nextInt(4);
                double z = 20.0 + 0.77 * tick;
                float yaw = 0.7F * tick;
                old.read(
                        (i, k) -> wild.top(i, k) >= y - reach ? wild.top(i, k) : Double.NaN,
                        x,
                        y,
                        z,
                        yaw);
                grounds.read(wild, x, y, z, yaw);
                assertSame(old, grounds.driven(), "tick " + tick);
                differs |= grounds.drawn().middleHeight() != old.middleHeight();
            }
            assertTrue(differs, "the picture has ground that the car has not");
        }
    }

    /** Deep columns cost block reads, so no column may be asked twice for the two readers. */
    @Test
    void theWorldIsReadOnceForBoth() {
        Set<Long> asked = new HashSet<>();
        WheelGrounds grounds = truck();
        for (int tick = 0; tick < 20; tick++) {
            asked.clear();
            grounds.read(
                    (x, z) -> {
                        assertTrue(asked.add(((long) x << 32) ^ (z & 0xFFFFFFFFL)), "once");
                        return downhill(x, z);
                    },
                    4.5,
                    41.0 - tick,
                    10.0 + tick,
                    30.0F);
            assertTrue(asked.size() <= 60, asked.size() + " columns");
        }
    }

    private static void assertSame(WheelGround expected, WheelGround actual, String when) {
        for (double forward : new double[] {1.69, -1.69}) {
            for (double left : new double[] {1.0, -1.0}) {
                assertEquals(expected.at(forward, left), actual.at(forward, left), when);
            }
        }
        assertEquals(expected.middleHeight(), actual.middleHeight(), when);
        assertEquals(expected.lowestStanding(), actual.lowestStanding(), when);
        assertEquals(expected.highestUnderWheels(), actual.highestUnderWheels(), when);
        assertEquals(expected.isFrontHanging(), actual.isFrontHanging(), when);
        assertEquals(expected.isRearHanging(), actual.isRearHanging(), when);
        assertEquals(expected.isHanging(), actual.isHanging(), when);
        assertEquals(expected.isDropAcross(true), actual.isDropAcross(true), when);
        assertEquals(expected.isDropAcross(false), actual.isDropAcross(false), when);
    }

    /** Returns the pitch that a Jeep takes on this ground when it has just come there. */
    private static double pitch(WheelGround ground) {
        GroundPose pose = new GroundPose(4);
        GroundPose.solve(pose, ground, JEEP_FORWARD, JEEP_LEFT, 3.37, 2.16, 0.17);
        return pose.pitchDegrees();
    }

    private static WheelGrounds jeep() {
        return new WheelGrounds(2.80, -3.09, JEEP_FORWARD, JEEP_LEFT, 2.945);
    }

    private static WheelGrounds truck() {
        return new WheelGrounds(1.63, -10.04, TRUCK_FORWARD, TRUCK_LEFT, 5.835);
    }
}
