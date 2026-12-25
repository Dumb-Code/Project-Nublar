package net.dumbcode.projectnublar.entity.vehicle.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** When the state of a driven car goes to the server. */
class StateSenderTest {
    private static final int DRIVER = 7;
    private static final int GAS = 1;
    private static final int BRAKING = 2;

    private final StateSender sender = new StateSender();

    @Test
    void anUnchangedStateDoesNotGoOutAgain() {
        assertTrue(sender.isDue(DRIVER, GAS, 0.0F, false), "the first state");
        for (int tick = 0; tick < 100; tick++) {
            assertFalse(sender.isDue(DRIVER, GAS, 0.0F, false), "tick " + tick);
        }
    }

    @Test
    void aChangedBitGoesOutInTheSameTick() {
        sender.isDue(DRIVER, GAS, 0.0F, false);
        assertTrue(sender.isDue(DRIVER, GAS | BRAKING, 0.0F, false), "the brake goes on");
        assertFalse(sender.isDue(DRIVER, GAS | BRAKING, 0.0F, false), "the brake stays on");
        assertTrue(sender.isDue(DRIVER, GAS, 0.0F, false), "the brake goes off");
    }

    @Test
    void afterASeatChangeTheSameStateGoesOutAgain() {
        sender.isDue(DRIVER, GAS, 0.0F, false);
        sender.forget();
        assertTrue(sender.isDue(DRIVER, GAS, 0.0F, false), "back behind the wheel");
        assertFalse(sender.isDue(DRIVER, GAS, 0.0F, false), "once is enough");
    }

    @Test
    void afterAChangeOfTheDriverTheSameStateGoesOutAgain() {
        sender.isDue(DRIVER, GAS, 0.0F, false);
        assertTrue(sender.isDue(DRIVER + 1, GAS, 0.0F, false), "the new driver");
        assertFalse(sender.isDue(DRIVER + 1, GAS, 0.0F, false), "once is enough");
    }

    /** The car leans 3 degrees more in each tick. */
    @Test
    void theRollGoesOutAtMostEachTwoTicks() {
        assertTrue(sender.isDue(DRIVER, GAS, 0.0F, false), "the first state");
        boolean[] goesOut = {false, true, false, true, false, true};
        for (int tick = 0; tick < goesOut.length; tick++) {
            float roll = 3.0F * (tick + 1);
            assertEquals(goesOut[tick], sender.isDue(DRIVER, GAS, roll, false), "roll " + roll);
        }
    }

    @Test
    void aRollOfLessThanOneDegreeWaits() {
        sender.isDue(DRIVER, GAS, 10.0F, false);
        for (int tick = 0; tick < 10; tick++) {
            assertFalse(sender.isDue(DRIVER, GAS, 10.9F, false), "tick " + tick);
        }
        assertTrue(sender.isDue(DRIVER, GAS, 9.0F, false), "one degree to the other side");
    }

    @Test
    void aLandingAlwaysGoesOut() {
        sender.isDue(DRIVER, GAS, 0.0F, false);
        assertTrue(sender.isDue(DRIVER, GAS, 0.0F, true), "a landing");
        assertTrue(sender.isDue(DRIVER, GAS, 0.0F, true), "a landing in the next tick");
        assertFalse(sender.isDue(DRIVER, GAS, 0.0F, false), "after the landings");
    }
}
