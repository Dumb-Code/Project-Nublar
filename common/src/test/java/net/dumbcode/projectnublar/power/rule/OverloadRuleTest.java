package net.dumbcode.projectnublar.power.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** The overload rule: when a network trips, and when it may start again. */
class OverloadRuleTest {

    private static final int ONE_GENERATOR = PowerBudget.BASIC_GENERATOR_FE_PER_TICK;

    @Test
    void starterParkAt180DoesNotTrip() {
        assertFalse(OverloadRule.trips(PowerBudget.STARTER_PARK_FE_PER_TICK, ONE_GENERATOR, true));
    }

    @Test
    void secondPaddockAt280Trips() {
        assertTrue(OverloadRule.trips(PowerBudget.SECOND_PADDOCK_FE_PER_TICK, ONE_GENERATOR, true));
    }

    @Test
    void demandEqualToSupplyDoesNotTrip() {
        assertFalse(OverloadRule.trips(ONE_GENERATOR, ONE_GENERATOR, true));
        assertTrue(OverloadRule.trips(ONE_GENERATOR + 1, ONE_GENERATOR, true));
    }

    @Test
    void noFuelIsNotAnOverload() {
        assertFalse(OverloadRule.trips(PowerBudget.SECOND_PADDOCK_FE_PER_TICK, 0, true));
    }

    @Test
    void theSwitchOffNeverTrips() {
        assertFalse(
                OverloadRule.trips(PowerBudget.SECOND_PADDOCK_FE_PER_TICK, ONE_GENERATOR, false));
    }

    @Test
    void theNeedIsLoadLessOffersAndNeverBelowZero() {
        assertEquals(200L, OverloadRule.rideNeedFe(1000, 800));
        assertEquals(0L, OverloadRule.rideNeedFe(800, 800));
        assertEquals(0L, OverloadRule.rideNeedFe(700, 800));
        assertEquals(3_000_000_000L, OverloadRule.rideNeedFe(3_000_000_800L, 800));
    }

    @Test
    void restartNeedsSupplyAtOrAboveDemand() {
        assertTrue(OverloadRule.canRestart(ONE_GENERATOR, ONE_GENERATOR));
        assertFalse(OverloadRule.canRestart(ONE_GENERATOR + 1, ONE_GENERATOR));
        assertFalse(OverloadRule.canRestart(PowerBudget.SECOND_PADDOCK_FE_PER_TICK, ONE_GENERATOR));
        assertTrue(
                OverloadRule.canRestart(PowerBudget.SECOND_PADDOCK_FE_PER_TICK, 2 * ONE_GENERATOR));
    }

    @Test
    void aDemandPastTheLargestIntTripsAtTheLargestSupply() {
        assertTrue(OverloadRule.trips(2_147_483_650L, Integer.MAX_VALUE, true));
    }

    @Test
    void aDemandPastTheLargestIntDoesNotStartAgainAtTheLargestSupply() {
        assertFalse(OverloadRule.canRestart(2_147_483_650L, Integer.MAX_VALUE));
    }

    @Test
    void aNegativeValueThrows() {
        assertThrows(IllegalArgumentException.class, () -> OverloadRule.trips(-1, 200, true));
        assertThrows(IllegalArgumentException.class, () -> OverloadRule.trips(10, -1, true));
        assertThrows(IllegalArgumentException.class, () -> OverloadRule.canRestart(-1, 200));
        assertThrows(IllegalArgumentException.class, () -> OverloadRule.canRestart(10, -1));
    }
}
