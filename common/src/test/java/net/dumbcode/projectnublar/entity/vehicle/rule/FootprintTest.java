package net.dumbcode.projectnublar.entity.vehicle.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** The boxes with which the Jeep and the truck meet walls. */
class FootprintTest {

    private static final double TOLERANCE = 1.0E-9;
    private static final double JEEP_LENGTH = 5.89;
    private static final double JEEP_WIDTH = 2.80;
    private static final double JEEP_NOSE = 2.80;
    private static final double TRUCK_LENGTH = 11.67;
    private static final double TRUCK_WIDTH = 3.63;
    private static final double TRUCK_NOSE = 1.63;

    private final double[] x = new double[85];
    private final double[] z = new double[85];

    @Test
    void theJeepHasThirtyTwoBoxesAndTheTruckEightyFive() {
        assertEquals(32, jeep(0.0));
        assertEquals(85, truck(123.0));
        assertEquals(8, Footprint.boxesAlong(JEEP_LENGTH));
        assertEquals(4, Footprint.boxesAlong(JEEP_WIDTH));
        assertEquals(17, Footprint.boxesAlong(TRUCK_LENGTH));
        assertEquals(5, Footprint.boxesAlong(TRUCK_WIDTH));
    }

    @Test
    void theRowsGoFromTheNoseToTheTailAndFromLeftToRight() {
        // Yaw 0 looks south (+z), and east (+x) is on the left.
        jeep(0.0);
        assertEquals(0.90, x[0], TOLERANCE);
        assertEquals(2.30, z[0], TOLERANCE);
        assertEquals(0.30, x[1], TOLERANCE);
        assertEquals(-0.90, x[3], TOLERANCE);
        assertEquals(2.30, z[3], TOLERANCE);
        assertEquals(2.30 - 4.89 / 7.0, z[4], TOLERANCE);
        assertEquals(-2.59, z[31], TOLERANCE);

        // Yaw 90 looks west (-x), and south (+z) is on the left.
        jeep(90.0);
        assertEquals(-2.30, x[0], TOLERANCE);
        assertEquals(0.90, z[0], TOLERANCE);
    }

    @Test
    void atFortyFiveDegreesNoModelCornerIsMoreThanAQuarterBlockOutsideItsBox() {
        for (int yaw = 45; yaw < 360; yaw += 90) {
            int jeep = jeep(yaw);
            assertCorners(jeep, yaw, JEEP_NOSE, JEEP_LENGTH, JEEP_WIDTH);
            int truck = truck(yaw);
            assertCorners(truck, yaw, TRUCK_NOSE, TRUCK_LENGTH, TRUCK_WIDTH);
        }
    }

    private void assertCorners(int count, double yaw, double nose, double length, double width) {
        for (double forward : new double[] {nose, nose - length}) {
            for (double left : new double[] {width / 2.0, -width / 2.0}) {
                double outside = outside(count, yaw, forward, left);
                assertEquals(0.2071, outside, 1.0E-3, "corner " + forward + ", " + left);
            }
        }
    }

    @Test
    void atEveryYawNoPointMoreThanAQuarterBlockInsideTheOutlineIsOutsideEveryBox() {
        for (int yaw = 0; yaw < 360; yaw += 3) {
            int jeep = jeep(yaw);
            assertCovered(jeep, yaw, JEEP_NOSE, JEEP_LENGTH, JEEP_WIDTH);
            int truck = truck(yaw);
            assertCovered(truck, yaw, TRUCK_NOSE, TRUCK_LENGTH, TRUCK_WIDTH);
        }
    }

    private void assertCovered(int count, double yaw, double nose, double length, double width) {
        double half = width / 2.0 - 0.25;
        for (double forward = nose - 0.25; forward >= nose - length + 0.25; forward -= 0.09) {
            for (double left = -half; left <= half; left += 0.09) {
                double outside = outside(count, yaw, forward, left);
                assertTrue(
                        outside <= TOLERANCE,
                        "a hole at yaw " + yaw + ", forward " + forward + ", left " + left);
            }
        }
    }

    @Test
    void theTruckBoxesReachItsTailAtMinusTenPointZeroFour() {
        int count = truck(0.0);
        double tail = 0.0;
        double nose = 0.0;
        for (int i = 0; i < count; i++) {
            tail = Math.min(tail, z[i] - 0.5);
            nose = Math.max(nose, z[i] + 0.5);
        }
        assertEquals(-10.04, tail, TOLERANCE);
        assertEquals(1.63, nose, TOLERANCE);
    }

    private int jeep(double yaw) {
        return Footprint.boxes(JEEP_LENGTH, JEEP_WIDTH, JEEP_NOSE, yaw, x, z);
    }

    private int truck(double yaw) {
        return Footprint.boxes(TRUCK_LENGTH, TRUCK_WIDTH, TRUCK_NOSE, yaw, x, z);
    }

    /** Returns how far a point of the car, in its own frame, is outside the nearest box. */
    private double outside(int count, double yaw, double forward, double left) {
        double angle = Math.toRadians(yaw);
        double pointX = left * Math.cos(angle) - forward * Math.sin(angle);
        double pointZ = left * Math.sin(angle) + forward * Math.cos(angle);
        double nearest = Double.POSITIVE_INFINITY;
        for (int i = 0; i < count; i++) {
            double overX = Math.max(0.0, Math.abs(pointX - x[i]) - 0.5);
            double overZ = Math.max(0.0, Math.abs(pointZ - z[i]) - 0.5);
            nearest = Math.min(nearest, Math.hypot(overX, overZ));
        }
        return nearest;
    }
}
