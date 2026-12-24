package net.dumbcode.projectnublar.entity.vehicle.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Where a new Jeep body and a new truck chassis stand, seen from the player who places them. */
class BodyPlaceTest {
    private static final double PLAYER_X = 10.0;
    private static final double PLAYER_Z = 20.0;
    private static final double TOLERANCE = 1.0E-4;

    @Test
    void theNearEndIsAtTheClickAndTheVehicleReachesAwayFromThePlayer() {
        // He looks to the south, and the click is 2.5 blocks ahead.
        assertPlace(10.0, 25.59, Vehicle.JEEP.place(10.0, 22.5, 0.0F));
        assertPlace(10.0, 24.13, Vehicle.TRUCK.place(10.0, 22.5, 0.0F));
        // To the west.
        assertPlace(4.41, 20.0, Vehicle.JEEP.place(7.5, 20.0, 90.0F));
        assertPlace(5.87, 20.0, Vehicle.TRUCK.place(7.5, 20.0, 90.0F));
        // To the south-east.
        assertPlace(14.18496, 24.18496, Vehicle.JEEP.place(12.0, 22.0, -45.0F));
        assertPlace(13.15258, 23.15258, Vehicle.TRUCK.place(12.0, 22.0, -45.0F));

        // The ends: 5.89 blocks of Jeep and 11.67 blocks of truck begin at the click.
        double[] jeep = Vehicle.JEEP.place(10.0, 22.5, 0.0F);
        assertPlace(10.0, 22.5, point(jeep, -3.09, 0.0));
        assertPlace(10.0, 28.39, point(jeep, 2.80, 0.0));
        double[] truck = Vehicle.TRUCK.place(10.0, 22.5, 0.0F);
        assertPlace(10.0, 22.5, point(truck, 1.63, 0.0));
        assertPlace(10.0, 34.17, point(truck, -10.04, 0.0));
    }

    @Test
    void aClickHalfABlockAheadPutsTheNearEndOneBlockAhead() {
        // He looks to the north, so the near end is at z 19.
        assertPlace(10.0, 15.91, Vehicle.JEEP.place(10.0, 19.5, 180.0F));
        assertPlace(10.0, 17.37, Vehicle.TRUCK.place(10.0, 19.5, 180.0F));
        // The same for a click at his feet and for one a little behind them.
        assertPlace(10.0, 15.91, Vehicle.JEEP.place(10.0, 20.0, 180.0F));
        assertPlace(10.0, 17.37, Vehicle.TRUCK.place(10.0, 20.2, 180.0F));
        // A click to the side of his view moves along the view only.
        assertPlace(10.2, 15.91, Vehicle.JEEP.place(10.2, 19.5, 180.0F));

        // One block ahead is far enough: from there on the click counts.
        assertPlace(10.0, 15.91, Vehicle.JEEP.place(10.0, 19.0, 180.0F));
        assertPlace(10.0, 15.81, Vehicle.JEEP.place(10.0, 18.9, 180.0F));
    }

    @Test
    void atEachOfEightYawsNoPointOfTheOutlineIsNearerThanOneBlock() {
        for (Vehicle vehicle : Vehicle.values()) {
            for (int turn = 0; turn < 8; turn++) {
                float yaw = turn * 45.0F;
                double nearest = nearestPoint(vehicle, vehicle.place(PLAYER_X, PLAYER_Z, yaw));
                assertEquals(1.0, nearest, TOLERANCE, vehicle + " at yaw " + yaw);
            }
        }
    }

    @Test
    void theJeepLooksAwayAndTheTruckLooksAtThePlayer() {
        assertEquals(30.0, Vehicle.JEEP.place(PLAYER_X, PLAYER_Z, 30.0F)[2], TOLERANCE);
        assertEquals(-150.0, Vehicle.TRUCK.place(PLAYER_X, PLAYER_Z, 30.0F)[2], TOLERANCE);
        assertEquals(-120.0, Vehicle.JEEP.place(PLAYER_X, PLAYER_Z, -120.0F)[2], TOLERANCE);
        assertEquals(60.0, Vehicle.TRUCK.place(PLAYER_X, PLAYER_Z, -120.0F)[2], TOLERANCE);

        // Placed at his feet: the Jeep's nose is 6.89 blocks away, the truck's nose 1 block.
        double[] jeep = Vehicle.JEEP.place(PLAYER_X, PLAYER_Z, 30.0F);
        assertEquals(6.89, distance(point(jeep, 2.80, 0.0)), TOLERANCE);
        assertEquals(1.0, distance(point(jeep, -3.09, 0.0)), TOLERANCE);
        double[] truck = Vehicle.TRUCK.place(PLAYER_X, PLAYER_Z, 30.0F);
        assertEquals(1.0, distance(point(truck, 1.63, 0.0)), TOLERANCE);
        assertEquals(12.67, distance(point(truck, -10.04, 0.0)), TOLERANCE);
    }

    @Test
    void theYawOfTheTruckStaysInsideOneHundredEightyDegrees() {
        float[] playerYaws = {0.0F, 90.0F, 179.0F, 180.0F, -1.0F, -180.0F, -270.0F, 540.0F, 725.0F};
        double[] truckYaws = {-180.0, -90.0, -1.0, 0.0, 179.0, 0.0, -90.0, 0.0, -175.0};
        for (int i = 0; i < playerYaws.length; i++) {
            double yaw = Vehicle.TRUCK.place(PLAYER_X, PLAYER_Z, playerYaws[i])[2];
            assertEquals(truckYaws[i], yaw, TOLERANCE, "player yaw " + playerYaws[i]);
        }
    }

    /** The outlines, in blocks ahead of the vehicle's place. */
    private enum Vehicle {
        JEEP(2.80, -3.09, 2.80, true),
        TRUCK(1.63, -10.04, 3.63, false);

        private final double nose;
        private final double tail;
        private final double width;
        private final boolean looksAway;

        Vehicle(double nose, double tail, double width, boolean looksAway) {
            this.nose = nose;
            this.tail = tail;
            this.width = width;
            this.looksAway = looksAway;
        }

        /** Returns the x, the z and the yaw of this vehicle for a click of the player. */
        double[] place(double clickX, double clickZ, float playerYaw) {
            double nearEnd = looksAway ? -tail : nose;
            double[] xzYaw = new double[3];
            BodyPlace.of(clickX, clickZ, PLAYER_X, PLAYER_Z, playerYaw, nearEnd, looksAway, xzYaw);
            return xzYaw;
        }
    }

    /** Returns how far from the player the nearest point of the outline is, in steps of 5 cm. */
    private static double nearestPoint(Vehicle vehicle, double[] place) {
        double nearest = Double.POSITIVE_INFINITY;
        int alongSteps = 240;
        int acrossSteps = 80;
        for (int i = 0; i <= alongSteps; i++) {
            double forward = vehicle.tail + (vehicle.nose - vehicle.tail) * i / alongSteps;
            for (int j = 0; j <= acrossSteps; j++) {
                double left = vehicle.width * j / acrossSteps - vehicle.width / 2.0;
                nearest = Math.min(nearest, distance(point(place, forward, left)));
            }
        }
        return nearest;
    }

    /** Returns the x and the z of a point on a vehicle; yaw 0 is south and 90 is west. */
    private static double[] point(double[] place, double forward, double left) {
        double yaw = Math.toRadians(place[2]);
        return new double[] {
            place[0] - forward * Math.sin(yaw) + left * Math.cos(yaw),
            place[1] + forward * Math.cos(yaw) + left * Math.sin(yaw)
        };
    }

    private static double distance(double[] point) {
        return Math.hypot(point[0] - PLAYER_X, point[1] - PLAYER_Z);
    }

    private static void assertPlace(double x, double z, double[] place) {
        assertTrue(
                Math.hypot(place[0] - x, place[1] - z) < TOLERANCE,
                "at " + place[0] + ", " + place[1] + " and not at " + x + ", " + z);
    }
}
