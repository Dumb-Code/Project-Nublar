package net.dumbcode.projectnublar.client.sequencer.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class GlowPulseTest {
    @Test
    void oneWorkingPulseStartsFullDimsAndReturnsToFull() {
        assertEquals(1, GlowPulse.brightness(0, 1), 1e-9);
        assertEquals(.8, GlowPulse.brightness(.5, 1), 1e-9);
        assertEquals(.6, GlowPulse.brightness(1, 1), 1e-9);
        assertEquals(1, GlowPulse.brightness(2, 1), 1e-9);
        assertEquals(.8, GlowPulse.brightness(1, .5), 1e-9);
    }

    @Test
    void pulseAndRingFadeFromTheShareVisibleAtTheWorkEdge() {
        double share = GlowPulse.workShare(0, true, .15);
        assertEquals(.877833604, share, .0001);
        assertEquals(share, GlowPulse.workShare(share, false, 0), 1e-9);
        assertEquals(1, GlowPulse.workShare(share, true, .3), 1e-9);
        assertEquals(1, GlowPulse.brightness(1, GlowPulse.workShare(share, false, .3)), 1e-9);
    }
}
