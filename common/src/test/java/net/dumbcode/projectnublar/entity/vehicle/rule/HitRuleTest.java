package net.dumbcode.projectnublar.entity.vehicle.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** What a creature gets from a vehicle that meets it. The damage is in half hearts. */
class HitRuleTest {
    private static final double TOLERANCE = 1.0E-9;
    private static final double JEEP_TOP = 28.0;
    private static final double FULL_RESISTANCE = 0.95;

    @Test
    void belowHalfSpeedNoDamage() {
        assertEquals(0.0, jeep(13.99), TOLERANCE);
        assertEquals(0.0, jeep(5.0), TOLERANCE);
        assertEquals(0.0, jeep(0.0), TOLERANCE);
    }

    @Test
    void atHalfSpeedTwoHearts() {
        assertEquals(4.0, jeep(14.0), TOLERANCE);
    }

    @Test
    void atTopSpeedTenHearts() {
        assertEquals(20.0, jeep(28.0), TOLERANCE);
    }

    @Test
    void theDamageRisesInAStraightLine() {
        assertEquals(12.0, jeep(21.0), TOLERANCE);
        assertEquals(8.0, jeep(17.5), TOLERANCE);
    }

    @Test
    void aBoostNeverGivesMoreThanTenHearts() {
        assertEquals(20.0, jeep(35.0), TOLERANCE);
        assertEquals(20.0, jeep(44.0), TOLERANCE);
    }

    /** At 14 blocks per second the truck is at 70 % of its top speed, the Jeep at half of it. */
    @Test
    void theTruckHitsHarderThanTheJeepAtTheSameSpeed() {
        assertEquals(10.4, truck(14.0), TOLERANCE);
        assertTrue(truck(14.0) > jeep(14.0));
        assertEquals(20.0, truck(20.0), TOLERANCE);
    }

    /** The damage asks for no resistance, so a wall animal takes all of it. */
    @Test
    void fullResistanceTakesTheDamageAndNoShove() {
        assertEquals(20.0, jeep(28.0), TOLERANCE);
        assertEquals(0.0, HitRule.shove(0.95, FULL_RESISTANCE), TOLERANCE);
        assertEquals(0.0, HitRule.shove(1.0, FULL_RESISTANCE), TOLERANCE);
    }

    @Test
    void theShoveShrinksWithTheResistance() {
        assertEquals(1.0, HitRule.shove(0.0, FULL_RESISTANCE), TOLERANCE);
        assertEquals(0.35, HitRule.shove(0.65, FULL_RESISTANCE), TOLERANCE);
    }

    @Test
    void reverseAtAThirdOfTopSpeedOnlyPushes() {
        assertEquals(0.0, jeep(-28.0 / 3.0), TOLERANCE);
        assertEquals(12.0, jeep(-21.0), TOLERANCE);
    }

    @Test
    void atOneFourteenAndTwentyEightBlocksPerSecondTheJeepGivesNoneTwoAndTenHearts() {
        assertEquals(0.0, jeep(1.0), TOLERANCE);
        assertEquals(4.0, jeep(14.0), TOLERANCE);
        assertEquals(20.0, jeep(28.0), TOLERANCE);
    }

    /**
     * On a shallow road the Jeep drives 14 blocks per second. At z 150 the server takes the way of
     * a tick, 0.7 blocks, from two numbers that leave a hair less. It is the same far away from the
     * middle of the world and on its other side.
     */
    @Test
    void theRoundingOfAPlaceInTheWorldDoesNotTakeTheHitAway() {
        double atOneHundredFifty = (150.7 - 150.0) * 20.0;
        assertTrue(atOneHundredFifty < 14.0, "no rounding, so this test shows nothing");
        assertEquals(4.0, jeep(atOneHundredFifty), 1.0E-6);
        for (double z = -29_999_000.0; z < 30_000_000.0; z += 1_234_567.8) {
            assertEquals(4.0, jeep((z + 0.7 - z) * 20.0), 1.0E-6, "at z " + z);
            assertEquals(4.0, jeep((z - 0.7 - z) * 20.0), 1.0E-6, "in reverse at z " + z);
        }
        assertEquals(0.0, jeep(13.9999), TOLERANCE);
    }

    /** An owner may set the first hit that hurts to the top speed itself. */
    @Test
    void withTheThresholdAtTopSpeedAHitGivesTheMaximum() {
        VehicleHandling.Hits hits = new VehicleHandling.Hits(1.0, 4.0, 20.0, 4, 6, 2, 1, 0.25);
        assertEquals(0.0, HitRule.damage(27.9, JEEP_TOP, hits), TOLERANCE);
        assertEquals(20.0, HitRule.damage(28.0, JEEP_TOP, hits), TOLERANCE);
    }

    private static double jeep(double speed) {
        return HitRule.damage(speed, JEEP_TOP, VehicleHandling.JEEP_START.hits());
    }

    private static double truck(double speed) {
        return HitRule.damage(speed, 20.0, VehicleHandling.TRUCK_START.hits());
    }
}
