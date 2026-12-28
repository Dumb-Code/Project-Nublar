package net.dumbcode.projectnublar.entity.vehicle.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** The handling values refuse nonsense and tell the server's guard how fast a car may turn. */
class VehicleHandlingTest {

    @Test
    void aTopSpeedOfZeroIsRefused() {
        assertRefused(0.0);
    }

    @Test
    void aTopSpeedAboveFortyFourOrNoNumberIsRefused() {
        assertRefused(44.1);
        assertRefused(Double.NaN);
    }

    @Test
    void aChargeOfNoTicksIsRefused() {
        IllegalArgumentException refusal =
                assertThrows(
                        IllegalArgumentException.class,
                        () ->
                                new VehicleHandling.Drift(
                                        38.0, 0.4, 0.045, 20, 0, 0.25, 20, 40, 20, true));
        assertTrue(refusal.getMessage().contains("driftFullTicks"), refusal.getMessage());
    }

    /** Lead: 8 and 10 seconds, a cable of 24 blocks with 3 blocks per second, and the drift on. */
    @Test
    void theStartValuesOfTheEngineTheWinchAndTheDriftSwitch() {
        assertStart(VehicleHandling.JEEP_START, 8.0, 24.0, 3.0);
        assertStart(VehicleHandling.TRUCK_START, 10.0, 0.0, 0.0);
    }

    private static void assertStart(
            VehicleHandling start, double seconds, double cable, double pull) {
        assertEquals(seconds, start.engine().secondsToTopSpeed(), 0.0);
        assertEquals(cable, start.extras().winchRange(), 0.0);
        assertEquals(pull, start.extras().winchSpeed(), 0.0);
        assertTrue(start.drift().enabled());
    }

    @Test
    void theLargestHeadingTurnOfTheJeepIsFivePointSevenThreeDegrees() {
        assertEquals(5.73, VehicleHandling.JEEP_START.largestHeadingTurnDegrees(3.37), 0.005);
        assertEquals(3.08, VehicleHandling.TRUCK_START.largestHeadingTurnDegrees(6.41), 0.005);
    }

    @Test
    void moreGripOnOneGroundRaisesTheLargestHeadingTurn() {
        VehicleHandling start = VehicleHandling.JEEP_START;
        VehicleHandling.GroundTable ground = start.ground();
        VehicleHandling.Surface sticky = new VehicleHandling.Surface(1.0, 1.44);
        VehicleHandling stickyMud =
                new VehicleHandling(
                        start.engine(),
                        start.steering(),
                        start.drift(),
                        start.slipstream(),
                        start.air(),
                        new VehicleHandling.GroundTable(
                                ground.road(),
                                ground.grass(),
                                ground.dirt(),
                                ground.sand(),
                                sticky,
                                ground.ice(),
                                ground.wadeSpeedShare(),
                                ground.deepWaterSpeed()),
                        start.hits(),
                        start.extras());

        // 1.2 times the turn on a road: the turn grows with the root of the grip.
        assertEquals(6.876, stickyMud.largestHeadingTurnDegrees(3.37), 0.006);
    }

    private static void assertRefused(double topSpeed) {
        IllegalArgumentException refusal =
                assertThrows(
                        IllegalArgumentException.class,
                        () ->
                                new VehicleHandling.Engine(
                                        topSpeed, 4.0, 1.012, 0.3, 20.0, 0.5, 3.0));
        assertTrue(refusal.getMessage().contains("topSpeed"), refusal.getMessage());
    }
}
