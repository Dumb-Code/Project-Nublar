package net.dumbcode.projectnublar.entity.vehicle;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** How many landings of a driver's client the others hear and see. */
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
}
