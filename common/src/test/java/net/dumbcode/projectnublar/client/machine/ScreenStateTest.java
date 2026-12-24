package net.dumbcode.projectnublar.client.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.dumbcode.projectnublar.gui.motion.Easing;
import org.junit.jupiter.api.Test;

class ScreenStateTest {
    private static final double TOLERANCE = 1e-6;

    @Test
    void aPowerReturnInTheMiddleOfTheClosingOpensFromTheShownPicture() {
        for (int ticks : new int[] {1, 5, 6, 9, 12, 13}) {
            var state = new ScreenState();
            state.step(0, true, true, -1);
            state.step(1, true, true, -1);
            state.step(1, false, false, 0);
            double now = 1 + ticks / 20.0;
            state.step(now, false, false, ticks);
            double width = state.width();
            double height = state.height();
            double light = state.pictureLight();
            double housing = state.housingLight();
            assertTrue(light > 0);
            state.step(now, false, true, 0);
            assertEquals(width, state.width(), TOLERANCE);
            assertEquals(height, state.height(), TOLERANCE);
            assertEquals(light, state.pictureLight(), TOLERANCE);
            assertEquals(housing, state.housingLight(), TOLERANCE);
            state.step(now + .05, false, true, 1);
            assertTrue(state.width() >= width && state.height() >= height);
            assertTrue(state.pictureLight() > 0);
            state.step(now + .75, false, true, 15);
            assertEquals(1, state.width(), TOLERANCE);
            assertEquals(1, state.height(), TOLERANCE);
            assertEquals(1, state.pictureLight(), TOLERANCE);
        }
    }

    @Test
    void aCutAndReturnBetweenFramesNeverBlanksThePicture() {
        var state = new ScreenState(1);
        // The last frame was only a quarter of a tick before the new edge.
        state.step(10.0875, true, true, -1);
        state.progress(0, 0, .5, true);
        state.step(10.1, true, true, 0);
        state.progress(0, 0, .5, true);
        assertEquals(1, state.width(), TOLERANCE);
        assertEquals(1, state.height(), TOLERANCE);
        assertEquals(1, state.pictureLight(), TOLERANCE);
        assertEquals(.5, state.fill(0), TOLERANCE);
    }

    @Test
    void aPowerReturnKeepsTheMeters() {
        for (int age : new int[] {27, 40}) {
            var state = new ScreenState(2);
            state.step(2, true, true, age);
            state.progress(0, 0, .7, true);
            state.level(1, .4);
            double share = age == 27 ? Easing.STANDARD.apply(.5) : 1;
            state.step(2.25, false, false, 5);
            state.progress(0, 0, .8, false);
            state.level(1, .3);
            state.step(2.25, true, true, 0);
            state.progress(0, 0, .8, true);
            state.level(1, .3);
            assertEquals(.7 * share, state.fill(0), TOLERANCE);
            assertEquals(.4 * share, state.fill(1), TOLERANCE);
            state.step(3, true, true, 15);
            state.progress(0, 0, .8, true);
            state.level(1, .3);
            assertEquals(.8, state.fill(0), TOLERANCE);
            assertEquals(.3, state.fill(1), TOLERANCE);
        }
    }

    @Test
    void aFullClosingLetsTheNextPictureAndMetersStartDarkEvenWithSkippedFrames() {
        var state = new ScreenState(1);
        state.step(0, true, true, -1);
        state.progress(0, 0, .7, true);
        state.step(.25, false, false, 5);
        state.step(.7, true, true, 0);
        state.progress(0, 0, .7, true);
        assertEquals(0, state.width(), TOLERANCE);
        assertEquals(0, state.height(), TOLERANCE);
        assertEquals(0, state.pictureLight(), TOLERANCE);
        assertEquals(0, state.fill(0), TOLERANCE);
    }

    @Test
    void aFullMeterHoldsThenDrainsAfterTheClockResets() {
        ScreenState state = new ScreenState(1);
        state.step(0, true, true, -1);
        state.progress(0, 0, 1, true);
        state.step(1, false, true, -1);
        state.progress(0, 0, 0, false);
        assertEquals(1, state.fill(0), TOLERANCE);
        state.step(1.4, false, true, -1);
        state.progress(0, 0, 0, false);
        assertEquals(1, state.fill(0), TOLERANCE);
        state.step(1.65, false, true, -1);
        state.progress(0, 0, 0, false);
        assertEquals(1 - Easing.STANDARD.apply(.5), state.fill(0), TOLERANCE);
        state.step(1.9, false, true, -1);
        state.progress(0, 0, 0, false);
        assertEquals(0, state.fill(0), TOLERANCE);
    }

    @Test
    void aFullLevelEasesDownOneStepWithoutACompletionHold() {
        ScreenState state = new ScreenState(1);
        double step = 1.0 / 32;
        state.step(0, false, true, -1);
        state.level(0, 1);
        assertEquals(1, state.fill(0), TOLERANCE);
        state.step(1, false, true, -1);
        state.level(0, 1 - step);
        assertEquals(1, state.fill(0), TOLERANCE);
        state.step(1.25, false, true, -1);
        state.level(0, 1 - step);
        assertEquals(1 - step * Easing.STANDARD.apply(.5), state.fill(0), TOLERANCE);
        state.step(1.5, false, true, -1);
        state.level(0, 1 - step);
        assertEquals(1 - step, state.fill(0), TOLERANCE);
    }

    @Test
    void theMonitorMovesToAnotherJobInHalfASecond() {
        ScreenState state = new ScreenState(1);
        state.step(0, true, true, -1);
        state.progress(0, 0, .7, true);
        state.step(1, true, true, -1);
        state.progress(0, 1, .2, true);
        assertEquals(.7, state.fill(0), TOLERANCE);
        state.step(1.25, true, true, -1);
        state.progress(0, 1, .25, true);
        assertEquals(.7 - .45 * Easing.STANDARD.apply(.5), state.fill(0), TOLERANCE);
        state.step(1.5, true, true, -1);
        state.progress(0, 1, .3, true);
        assertEquals(.3, state.fill(0), TOLERANCE);
    }

    @Test
    void aPowerCutDuringTheLoadClosesFromTheVisibleFill() {
        ScreenState state = new ScreenState(1);
        state.step(.75, true, true, 15);
        state.progress(0, 0, .6, true);
        assertEquals(0, state.fill(0), TOLERANCE);
        state.step(1.35, true, true, 27);
        state.progress(0, 0, .6, true);
        double visible = .6 * Easing.STANDARD.apply(.5);
        assertEquals(visible, state.fill(0), TOLERANCE);
        assertEquals(1, state.glowBrightness(), TOLERANCE);
        assertEquals(0, state.lightShare(0), TOLERANCE);
        state.step(1.35, false, false, 0);
        state.progress(0, 0, .7, false);
        assertEquals(visible, state.fill(0), TOLERANCE);
        assertEquals(1, state.height(), TOLERANCE);
        state.step(1.6, false, false, 5);
        state.progress(0, 0, .7, false);
        assertEquals(visible, state.fill(0), TOLERANCE);
        assertTrue(state.height() > 0 && state.height() < 1);
        state.step(2.05, false, false, 14);
        assertEquals(0, state.pictureLight(), TOLERANCE);
    }

    @Test
    void anIdleMachineShowsTheWholeStillPictureAndAlsoCloses() {
        ScreenState state = new ScreenState(3);
        state.step(10, false, true, -1);
        assertEquals(1, state.width(), TOLERANCE);
        assertEquals(1, state.height(), TOLERANCE);
        assertEquals(1, state.pictureLight(), TOLERANCE);
        for (int i = 0; i < 3; i++) {
            state.progress(i, i, 0, false);
            assertEquals(0, state.fill(i), TOLERANCE);
            assertEquals(0, state.lightShare(i), TOLERANCE);
        }
        state.step(10.35, false, false, 7);
        assertEquals(0, state.height(), TOLERANCE);
        assertTrue(state.width() > 0);
        state.step(10.6, false, false, 12);
        assertEquals(0, state.width(), TOLERANCE);
    }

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
        for (boolean powered : new boolean[] {false, true}) {
            ScreenState state = new ScreenState();
            if (powered) {
                state.step(0, false, false, 14);
            }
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
