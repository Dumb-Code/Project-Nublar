package net.dumbcode.projectnublar.entity.vehicle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.dumbcode.projectnublar.entity.vehicle.rule.CarModel;
import org.junit.jupiter.api.Test;

/** What the others hear and see of what a driver's client tells. */
class VehicleDriverLinkTest {
    @Test
    void onlyTheFirstLandingOfATickCounts() {
        VehicleDriverLink.State state = new VehicleDriverLink.State();
        assertTrue(state.takeLanding(0L), "the first landing of all");
        for (int packet = 2; packet <= 9; packet++) {
            assertFalse(state.takeLanding(0L), "landing " + packet + " in one tick");
        }
        assertTrue(state.takeLanding(1L), "the first landing of the next tick");
        assertFalse(state.takeLanding(1L), "the second one there");
    }

    @Test
    void eachVehicleCountsItsOwnLandings() {
        VehicleDriverLink.State one = new VehicleDriverLink.State();
        VehicleDriverLink.State other = new VehicleDriverLink.State();
        assertTrue(one.takeLanding(40L));
        assertTrue(other.takeLanding(40L));
    }

    @Test
    void aCarOnTheGroundDoesNotFallOverASide() {
        int falls = CarModel.GAS | CarModel.AIR | CarModel.SIDE_FALL;
        assertEquals(falls, VehicleDriverLink.withoutAFallOnTheGround(falls));
        int forged = CarModel.GAS | CarModel.SIDE_FALL;
        assertEquals(CarModel.GAS, VehicleDriverLink.withoutAFallOnTheGround(forged));
    }
}
