package net.dumbcode.projectnublar.client.sequencer.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ScreenSqueezeTest {
    @Test
    void shutdownOverlapsClosingNarrowingAndFading() {
        assertEquals(1, ScreenSqueeze.height(false, 0), 1e-9);
        assertEquals(1, ScreenSqueeze.width(false, .25), 1e-9);
        assertEquals(0, ScreenSqueeze.height(false, .35), 1e-9);
        assertTrue(ScreenSqueeze.width(false, .35) > 0 && ScreenSqueeze.width(false, .35) < 1);
        assertEquals(0, ScreenSqueeze.width(false, .6), 1e-9);
        assertEquals(1, ScreenSqueeze.light(false, .5), 1e-9);
        assertTrue(ScreenSqueeze.light(false, .6) > 0 && ScreenSqueeze.light(false, .6) < 1);
        assertEquals(0, ScreenSqueeze.light(false, .7), 1e-9);
    }

    @Test
    void powerUpOpensEmptyThenLoadsToTheHeldValue() {
        assertEquals(0, ScreenSqueeze.width(true, 0), 1e-9);
        assertEquals(1, ScreenSqueeze.light(true, .1), 1e-9);
        assertEquals(0, ScreenSqueeze.height(true, .25), 1e-9);
        assertEquals(1, ScreenSqueeze.width(true, .35), 1e-9);
        assertEquals(1, ScreenSqueeze.height(true, .75), 1e-9);
        assertEquals(0, ScreenSqueeze.meterShare(.75), 1e-9);
        assertEquals(.877833604, ScreenSqueeze.meterShare(1.35), .0001);
        assertEquals(1, ScreenSqueeze.meterShare(1.95), 1e-9);
    }
}
