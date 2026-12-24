package net.dumbcode.projectnublar.entity.vehicle;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** At which heights a car counts as a leader. */
class VehicleSlipstreamTest {
    private static final double JEEP_HEIGHT = 2.85;
    private static final double TRUCK_HEIGHT = 3.81;

    @Test
    void aLeaderOnTheSameHillOrLedgeIsOnTheSameRoad() {
        assertTrue(VehicleSlipstream.isOneRoad(0.0, JEEP_HEIGHT), "on flat ground");
        assertTrue(VehicleSlipstream.isOneRoad(1.0, JEEP_HEIGHT), "a ledge up");
        assertTrue(VehicleSlipstream.isOneRoad(-1.0, JEEP_HEIGHT), "a ledge down");
        assertTrue(VehicleSlipstream.isOneRoad(3.0, JEEP_HEIGHT), "uphill");
        assertTrue(VehicleSlipstream.isOneRoad(-3.0, JEEP_HEIGHT), "downhill");
        assertTrue(VehicleSlipstream.isOneRoad(4.0, TRUCK_HEIGHT), "uphill before a truck");
    }

    /** A Jeep needs 3 blocks under a bridge and a truck 4; the thinnest bridge is a slab. */
    @Test
    void aLeaderOnABridgeAboveOrOnTheRoadBelowIsOnAnother() {
        assertFalse(VehicleSlipstream.isOneRoad(3.5, JEEP_HEIGHT), "a slab over a Jeep");
        assertFalse(VehicleSlipstream.isOneRoad(4.0, JEEP_HEIGHT), "a block over a Jeep");
        assertFalse(VehicleSlipstream.isOneRoad(-3.5, JEEP_HEIGHT), "a Jeep under the slab");
        assertFalse(VehicleSlipstream.isOneRoad(4.5, TRUCK_HEIGHT), "a slab over a truck");
        assertFalse(VehicleSlipstream.isOneRoad(-4.5, TRUCK_HEIGHT), "a truck under the slab");
    }
}
