package net.dumbcode.projectnublar.client.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.dumbcode.projectnublar.gui.motion.Easing;
import org.junit.jupiter.api.Test;

class ScreenStateTest {
    private static final double TOLERANCE = 1e-6;

    @Test
    void workStartsAtFullBrightnessAndSettlesBackToFullInThreeTenthsOfASecond() {
        ScreenState state = new ScreenState();
        state.step(8, false, true, -1);
        state.step(9, true, true, -1);
        assertEquals(1, state.glowBrightness(), TOLERANCE);
        state.step(10, true, true, -1);
        assertEquals(.6, state.glowBrightness(), TOLERANCE);
        state.step(10, false, true, -1);
        assertEquals(.6, state.glowBrightness(), TOLERANCE);
        state.step(10.25, false, true, -1);
        assertTrue(state.glowBrightness() > .6 && state.glowBrightness() < 1);
        state.step(10.3, false, true, -1);
        assertEquals(1, state.glowBrightness(), TOLERANCE);
        state.step(11.7, false, true, -1);
        assertEquals(1, state.glowBrightness(), TOLERANCE);
    }

    @Test
    void restartingDuringTheSettleKeepsTheVisiblePulse() {
        ScreenState state = new ScreenState();
        state.step(0, true, true, -1);
        state.step(1, false, true, -1);
        state.step(1.1, false, true, -1);
        float visible = state.glowBrightness();
        assertTrue(visible > .6 && visible < 1);
        state.step(1.1, true, true, -1);
        assertEquals(visible, state.glowBrightness(), TOLERANCE);
    }

    @Test
    void bothPowerEdgesFadeOverTenTicksFromTheirSyncedAge() {
        ScreenState state = new ScreenState();
        for (boolean powered : new boolean[] {false, true}) {
            state.step(0, false, powered, 0);
            assertEquals(powered ? 0 : 1, state.housingLight(), TOLERANCE);
            state.step(.25, false, powered, 5);
            double halfway = Easing.STANDARD.apply(.5);
            assertEquals(powered ? halfway : 1 - halfway, state.housingLight(), TOLERANCE);
            state.step(.5, false, powered, 10);
            assertEquals(powered ? 1 : 0, state.housingLight(), TOLERANCE);
        }
    }

    @Test
    void aClientJoiningMidFadeSamplesTheSamePartialTick() {
        ScreenState watching = new ScreenState();
        ScreenState joining = new ScreenState();
        watching.step(1, true, true, -1);
        watching.step(2, false, false, 0);
        double age = ScreenState.flipAgeTicks(40, 43, .5F);
        assertEquals(3.5, age, TOLERANCE);
        watching.step(2.175, false, false, age);
        joining.step(2.175, false, false, age);
        assertEquals(1 - Easing.STANDARD.apply(.35), joining.housingLight(), TOLERANCE);
        assertEquals(watching.housingLight(), joining.housingLight(), TOLERANCE);
    }

    @Test
    void aLoadHasNoPowerMotionAndAClockBehindTheFlipStartsAtZero() {
        ScreenState state = new ScreenState();
        double noFlip = ScreenState.flipAgeTicks(-1, 100, .5F);
        state.step(5, false, false, noFlip);
        assertEquals(0, state.housingLight(), TOLERANCE);
        state.step(5, false, true, noFlip);
        assertEquals(1, state.housingLight(), TOLERANCE);
        assertEquals(0, ScreenState.flipAgeTicks(101, 100, .5F), TOLERANCE);
    }
}
