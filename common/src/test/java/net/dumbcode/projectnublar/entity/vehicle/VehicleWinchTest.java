package net.dumbcode.projectnublar.entity.vehicle;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

/** Where the hook of a winch holds on to another vehicle. */
class VehicleWinchTest {
    private static final float EXACT = 1.0E-5F;
    private static final int REAR_LEFT = 6;
    private static final int FRONT_RIGHT = 1;
    private static final int TRUCK_TAIL_LEFT = 12;

    /** From 5 blocks behind the tail, a hand to the left, at the height of the winch. */
    @Test
    void theHookHoldsOnToTheTailOfAJeepStraightAhead() {
        assertPlace(
                -3.09F,
                0.3F,
                0.8F,
                VehicleWinch.placeOn(VehicleSpec.JEEP, REAR_LEFT, -8, 0.3, 0.8));
    }

    /** The solid boxes of a Jeep reach 0.07 block farther to the side than its body. */
    @Test
    void theHookHoldsOnToTheBodyAndNotToTheAirBesideIt() {
        assertPlace(
                1.85F,
                -1.4F,
                0.5F,
                VehicleWinch.placeOn(VehicleSpec.JEEP, FRONT_RIGHT, 1.85, -9.0, -3.0));
        assertPlace(
                -2.0F,
                1.4F,
                1.75F,
                VehicleWinch.placeOn(VehicleSpec.JEEP, REAR_LEFT, -2.0, 9.0, 3.0));
    }

    /** The deck of a truck stands 0.9 above the ground. */
    @Test
    void theHookHoldsOnToTheDeckOfATruckAndNotToTheAirUnderIt() {
        assertPlace(
                -10.04F,
                0.0F,
                0.9F,
                VehicleWinch.placeOn(VehicleSpec.TRUCK, TRUCK_TAIL_LEFT, -15.0, 0.0, 0.8));
    }

    private static void assertPlace(float forward, float left, float up, Vector3f place) {
        assertEquals(forward, place.x, EXACT);
        assertEquals(left, place.y, EXACT);
        assertEquals(up, place.z, EXACT);
    }
}
