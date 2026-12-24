package net.dumbcode.projectnublar.client.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class LoopFadeTest {
    private static final float TOLERANCE = 1e-6F;

    @Test
    void theVolumeIsFullAfter10WorkingTicks() {
        float fade = 0.0F;
        for (int tick = 1; tick <= 10; tick++) {
            fade = LoopFade.step(fade, true);
            assertEquals(tick / 10.0F, fade, TOLERANCE);
        }
        assertEquals(1.0F, fade);
        assertEquals(1.0F, LoopFade.step(fade, true));
    }

    @Test
    void itIsHalfAfter20TicksOfTheFadeOutAnd0After40() {
        float fade = 1.0F;
        for (int tick = 1; tick <= 40; tick++) {
            fade = LoopFade.step(fade, false);
            assertEquals((40 - tick) / 40.0F, fade, TOLERANCE);
        }
        assertEquals(0.0F, fade);
        assertEquals(0.0F, LoopFade.step(fade, false));
    }

    @Test
    void workThatStartsAgainInTheFadeRaisesTheSameValue() {
        float fade = LoopFade.step(0.5F, false);
        assertEquals(0.475F, fade, TOLERANCE);
        assertEquals(0.575F, LoopFade.step(fade, true), TOLERANCE);
    }

    @Test
    void aFadeOutFromHalfTakes20Ticks() {
        float fade = 0.0F;
        for (int tick = 0; tick < 5; tick++) {
            fade = LoopFade.step(fade, true);
        }
        assertEquals(0.5F, fade, TOLERANCE);
        for (int tick = 0; tick < 19; tick++) {
            fade = LoopFade.step(fade, false);
        }
        assertEquals(0.025F, fade, TOLERANCE);
        assertEquals(0.0F, LoopFade.step(fade, false));
    }
}
