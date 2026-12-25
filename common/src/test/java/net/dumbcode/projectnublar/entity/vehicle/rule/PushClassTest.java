package net.dumbcode.projectnublar.entity.vehicle.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** Which animal moves which parked vehicle, and how fast, in blocks per second. */
class PushClassTest {
    private static final double TOLERANCE = 1.0E-9;
    private static final PushClass.Limits LIMITS = new PushClass.Limits(0.95, 0.9);

    // As the game has them: the width of a box is a float.
    private static final double TRICERATOPS_WIDTH = 1.45F;
    private static final double COW_WIDTH = 0.9F;
    private static final double CHICKEN_WIDTH = 0.4F;

    @Test
    void anAdultTriceratopsMovesTheJeepAndNotTheTruck() {
        assertEquals(1.0, jeep(1.0, TRICERATOPS_WIDTH, false), TOLERANCE);
        assertEquals(0.0, truck(1.0, TRICERATOPS_WIDTH, false), TOLERANCE);
    }

    @Test
    void anAnimalInTheTruckTagMovesTheTruck() {
        assertEquals(0.5, truck(1.0, 1.56F, true), TOLERANCE);
        assertEquals(1.0, jeep(1.0, 1.56F, true), TOLERANCE);
    }

    /** A young Tyrannosaurus is in the tag too, but it is too light. */
    @Test
    void aLightAnimalInTheTruckTagDoesNotMoveTheTruck() {
        assertEquals(0.0, truck(0.94, 1.2F, true), TOLERANCE);
        assertEquals(0.25, jeep(0.94, 1.2F, true), TOLERANCE);
    }

    @Test
    void aCowSizedAnimalOnlyNudgesTheJeep() {
        assertEquals(0.25, jeep(0.0, COW_WIDTH, false), TOLERANCE);
        assertEquals(0.0, truck(0.0, COW_WIDTH, false), TOLERANCE);
        assertEquals(0.0, jeep(0.0, 0.89F, false), TOLERANCE);
    }

    @Test
    void aChickenMovesNothing() {
        assertEquals(0.0, jeep(0.0, CHICKEN_WIDTH, false), TOLERANCE);
        assertEquals(0.0, truck(0.0, CHICKEN_WIDTH, false), TOLERANCE);
    }

    @Test
    void theResistanceAloneMakesAnAnimalHeavy() {
        assertEquals(1.0, jeep(0.95, CHICKEN_WIDTH, false), TOLERANCE);
    }

    private static double jeep(double resistance, double width, boolean inTruckTag) {
        return PushClass.of(resistance, width, inTruckTag, false, LIMITS)
                .speed(VehicleHandling.JEEP_START.hits());
    }

    private static double truck(double resistance, double width, boolean inTruckTag) {
        return PushClass.of(resistance, width, inTruckTag, true, LIMITS)
                .speed(VehicleHandling.TRUCK_START.hits());
    }
}
