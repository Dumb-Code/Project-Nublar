package net.dumbcode.projectnublar.entity.vehicle.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** On which free place a clicked wheel goes, with the wheel places of the Jeep and the truck. */
class WheelPickTest {

    private static final double[] JEEP_FORWARD = {1.69, -1.69, 1.69, -1.69};
    private static final double[] JEEP_LEFT = {1.08, 1.08, -1.08, -1.08};
    private static final double[] TRUCK_FORWARD = {-0.50, -6.00, -7.82, -0.50, -6.00, -7.82};
    private static final double[] TRUCK_LEFT = {1.37, 1.37, 1.37, -1.37, -1.37, -1.37};

    /** The parts mask of a placed body with nothing on it. */
    private static final int BODY = 0b1;

    @Test
    void aClickAtTheFrontLeftPicksThatWheel() {
        assertEquals(0, jeep(2.0, 1.4, BODY));
        // The other places, so that no fixed order can pass.
        assertEquals(1, jeep(-2.0, 1.4, BODY));
        assertEquals(2, jeep(2.0, -1.4, BODY));
        assertEquals(3, jeep(-2.0, -1.4, BODY));
        assertEquals(1, truck(-6.3, 1.8, BODY));
        assertEquals(5, truck(-9.5, -1.2, BODY));
    }

    @Test
    void aPlacedWheelIsNeverPickedAgain() {
        // The front left wheel (bit 1) is on: the front right place is the next one, not the rear.
        assertEquals(2, jeep(2.0, 1.4, BODY | 0b10));
        assertEquals(1, jeep(2.0, 1.4, BODY | 0b1010));
        assertEquals(3, jeep(2.0, 1.4, BODY | 0b1110));
        // The cab, the deck and the seats (bits 7 to 9) take no wheel place.
        assertEquals(0, truck(1.0, 1.4, BODY | 0b11_1000_0000));
    }

    @Test
    void withAllWheelsOnNoneIsPicked() {
        assertEquals(-1, jeep(2.0, 1.4, 0b1_1111));
        assertEquals(-1, truck(-6.0, 1.4, 0b111_1111));
    }

    private static int jeep(double forward, double left, int parts) {
        return WheelPick.nearestFree(forward, left, JEEP_FORWARD, JEEP_LEFT, parts);
    }

    private static int truck(double forward, double left, int parts) {
        return WheelPick.nearestFree(forward, left, TRUCK_FORWARD, TRUCK_LEFT, parts);
    }
}
