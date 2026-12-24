package net.dumbcode.projectnublar.entity.vehicle.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** The sound of an engine with gas, at speed and as it passes a listener. */
class EngineToneTest {

    private static final double TOLERANCE = 1.0E-9;

    @Test
    void fullThrottleAtRestIsHigherThanCoastingAtRest() {
        assertEquals(1.05, EngineTone.pitch(1.0, 0.0), TOLERANCE);
        assertEquals(0.80, EngineTone.pitch(0.0, 0.0), TOLERANCE);
    }

    @Test
    void theGasIsHeardFastAndFadesSlowly() {
        double throttle = 0.0;
        for (int tick = 1; tick <= 4; tick++) {
            throttle = EngineTone.throttle(throttle, true);
            assertEquals(tick * 0.25, throttle, TOLERANCE);
        }
        assertEquals(1.0, EngineTone.throttle(throttle, true), 0.0);
        assertEquals(0.0, EngineTone.idleVolume(throttle), TOLERANCE);

        for (int tick = 1; tick <= 9; tick++) {
            throttle = EngineTone.throttle(throttle, false);
            assertEquals(1.0 - tick * 0.1, throttle, TOLERANCE);
        }
        assertEquals(0.9, EngineTone.idleVolume(throttle), TOLERANCE);
        throttle = EngineTone.throttle(EngineTone.throttle(throttle, false), false);
        assertEquals(0.0, throttle, 0.0);
    }

    @Test
    void thePitchStaysBetweenPointEightAndOnePointTwo() {
        assertEquals(1.0, EngineTone.pitch(0.5, 0.5), TOLERANCE);
        assertEquals(1.2, EngineTone.pitch(1.0, 1.0), TOLERANCE);
        // A boost drives the car faster than its top speed.
        assertEquals(1.2, EngineTone.pitch(1.0, 1.6), 0.0);
        assertEquals(0.8, EngineTone.pitch(0.0, -1.0), 0.0);
    }

    @Test
    void aCarThatComesCloserSoundsHigher() {
        assertTrue(EngineTone.doppler(0.85) > 1.0);
        assertEquals(1.05, EngineTone.doppler(0.85), TOLERANCE);
        assertEquals(0.95, EngineTone.doppler(-0.85), TOLERANCE);
        assertEquals(1.0, EngineTone.doppler(0.0), 0.0);
        assertEquals(1.1, EngineTone.doppler(2.2), 0.0);
        assertEquals(0.9, EngineTone.doppler(-2.2), 0.0);
    }
}
