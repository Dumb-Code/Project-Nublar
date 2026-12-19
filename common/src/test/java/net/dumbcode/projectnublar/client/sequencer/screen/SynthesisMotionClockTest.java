package net.dumbcode.projectnublar.client.sequencer.screen;

import static net.dumbcode.projectnublar.client.sequencer.screen.SynthesisMotionClock.State.PENDING;
import static net.dumbcode.projectnublar.client.sequencer.screen.SynthesisMotionClock.State.REST;
import static net.dumbcode.projectnublar.client.sequencer.screen.SynthesisMotionClock.State.RUN;
import static net.dumbcode.projectnublar.sequencer.rule.SynthesisBlock.NONE;
import static net.dumbcode.projectnublar.sequencer.rule.SynthesisBlock.NO_POWER;
import static net.dumbcode.projectnublar.sequencer.rule.SynthesisBlock.OUTPUT_FULL;
import static net.dumbcode.projectnublar.sequencer.rule.SynthesisBlock.WAIT;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** The Synthesis page and the frame share one sample, even when a command is still in flight. */
class SynthesisMotionClockTest {
    private static final double EPSILON = 1.0e-6;
    private static final double FRAME = 1.0 / 60;

    private static SynthesisMotionClock ready() {
        SynthesisMotionClock clock = new SynthesisMotionClock();
        clock.enter(false, NONE, false, 0);
        clock.sample(0, false);
        return clock;
    }

    private static SynthesisMotionClock runningAt(double seconds) {
        SynthesisMotionClock clock = ready();
        clock.begin();
        clock.tick(true, NONE, true, 0);
        clock.sample(seconds, false);
        return clock;
    }

    @Test
    void eachRowOfTheEventTableGivesItsState() {
        SynthesisMotionClock clock = ready();
        assertEquals(REST, clock.state());
        clock.begin();
        assertEquals(PENDING, clock.state());
        clock.cancel();
        assertEquals(REST, clock.state());
        clock.tick(false, NONE, false, 0);
        clock.tick(true, NONE, false, 0);
        assertEquals(PENDING, clock.state());
        clock.tick(true, NONE, true, 0);
        assertEquals(RUN, clock.state());
        clock.tick(true, NO_POWER, true, 0);
        assertEquals(REST, clock.state());
        clock.tick(true, NONE, true, 0);
        assertEquals(RUN, clock.state());
        clock.tick(false, NONE, false, 0);
        assertEquals(REST, clock.state());
        clock.begin();
        clock.tick(false, OUTPUT_FULL, false, 0);
        assertEquals(REST, clock.state());
        clock.leave();
        clock.enter(true, NONE, true, 2);
        assertEquals(RUN, clock.state());
        clock.enter(false, NONE, false, 3);
        clock.sample(1, true);
        assertEquals(RUN, clock.state());
        clock.cancel();
        assertEquals(REST, clock.state());
        clock.tick(false, NONE, false, 2);
        clock.tick(true, NONE, true, 2);
        assertEquals(RUN, clock.state());
        clock.tick(true, NONE, true, 3);
        assertEquals(REST, clock.state());
        clock.leave();
        clock.enter(true, NO_POWER, true, 3);
        assertEquals(REST, clock.state());
        clock.tick(true, NONE, true, 3);
        assertEquals(RUN, clock.state());
        clock.leave();
        assertEquals(REST, clock.state());
    }

    @Test
    void aPressThenProgressPlaysTheTimelineOnce() {
        SynthesisMotionClock clock = ready();
        clock.begin();
        assertSame(clock, clock.sample(0, false));
        assertEquals(1.02, clock.lightFront(), EPSILON);
        clock.sample(0.3, false);
        clock.tick(true, NONE, false, 0);
        clock.tick(true, NONE, true, 0);
        clock.sample(0.5, false);
        assertEquals(0.51, clock.lightFront(), EPSILON);
        clock.tick(true, NONE, true, 0);
        clock.sample(1, false);
        assertEquals(0.38, clock.embryoScale(), EPSILON);
        clock.sample(2.65, false);
        assertEquals(0.65, clock.litShare(0.3), EPSILON);
        clock.tick(true, NONE, true, 0);
        clock.sample(4, false);
        assertEquals(0.32, clock.litShare(0.32), EPSILON);
        assertEquals(4, clock.seconds(), EPSILON);
    }

    @Test
    void anotherPlayersBeginCanAlreadyBeMakingProgress() {
        SynthesisMotionClock clock = ready();
        clock.tick(true, NONE, true, 0);
        assertEquals(RUN, clock.state());
        clock.sample(0.47, false);
        assertEquals(0.69, clock.embryoScale(), EPSILON);
        assertEquals(0.55, clock.ringScale(0), EPSILON);
    }

    @Test
    void aPressThatGetsNoProgressInTwentyTicksGoesBackToRest() {
        for (boolean on : new boolean[] {false, true}) {
            SynthesisMotionClock clock = ready();
            clock.begin();
            for (int tick = 1; tick < 20; tick++) {
                clock.tick(on, NONE, false, 0);
                assertEquals(PENDING, clock.state());
            }
            clock.tick(on, NONE, false, 0);
            assertEquals(REST, clock.state());
        }
    }

    @Test
    void aRefusalEndsThePendingStateAtOnce() {
        SynthesisMotionClock clock = ready();
        clock.begin();
        clock.sample(0.25, false);
        clock.tick(false, NO_POWER, false, 0);
        assertEquals(REST, clock.state());
        assertEquals(0, clock.lightFront(), EPSILON);
        clock.sample(0.65, false);
        assertRest(clock);
    }

    @Test
    void aRunOfTenTicksThatEndsBeforeItsFirstProgressEndsAtRest() {
        SynthesisMotionClock clock = ready();
        clock.begin();
        for (int tick = 1; tick < 10; tick++) {
            clock.tick(false, NONE, false, 0);
        }
        assertEquals(PENDING, clock.state());
        clock.tick(false, NONE, false, 1);
        assertEquals(REST, clock.state());
    }

    @Test
    void aLateSwitchIsIgnoredUntilCancelTimesOutOrTheFinishedRunSwitchesOff() {
        for (boolean cancelled : new boolean[] {false, true}) {
            SynthesisMotionClock clock = runningAt(1.2);
            int done = cancelled ? 0 : 1;
            if (cancelled) {
                clock.cancel();
            } else {
                clock.tick(true, OUTPUT_FULL, false, done);
            }
            int ignoredTicks = cancelled ? 19 : 25;
            for (int tick = 0; tick < ignoredTicks; tick++) {
                clock.tick(true, NONE, true, done);
                assertEquals(REST, clock.state());
            }
            if (cancelled) {
                clock.tick(true, NONE, true, done);
                assertEquals(RUN, clock.state());
                assertEquals(60, clock.seconds(), EPSILON);
            }
            clock.tick(false, NONE, false, done);
            clock.tick(true, NONE, true, done);
            assertEquals(RUN, clock.state());
            assertEquals(0, clock.seconds(), EPSILON);
        }
    }

    @Test
    void cancelThenBeginContinuesTheGatherWhenTheSwitchStaysOn() {
        SynthesisMotionClock clock = runningAt(4);
        clock.cancel();
        clock.begin();
        for (int tick = 1; tick < 20; tick++) {
            clock.tick(true, NONE, true, 0);
            clock.sample(4 + tick / 20.0, false);
            assertEquals(PENDING, clock.state());
        }
        clock.tick(true, NONE, true, 0);
        clock.sample(5, false);
        assertEquals(RUN, clock.state());
        assertEquals(1, clock.seconds(), EPSILON);
        assertEquals(0.38, clock.embryoScale(), EPSILON);
        clock.sample(6, false);
        assertEquals(4, clock.phase(), EPSILON);
        assertTrue(clock.ringCyan() > 0.55);
        assertTrue(clock.glow() > 0.75);
    }

    @Test
    void progressWithNoPressJoinsWithNoStartAnimation() {
        SynthesisMotionClock clock = new SynthesisMotionClock();
        clock.enter(true, NO_POWER, true, 0);
        clock.sample(0, false);
        clock.tick(true, NONE, true, 0);
        assertEquals(60, clock.seconds(), EPSILON);
        assertRest(clock);
        clock.sample(0.2, false);
        // Halfway through the standard curve the blend is 87.78336% complete.
        assertEquals(0.55 * 0.877834, clock.ringCyan(), EPSILON);
        assertEquals(0.75 * 0.877834, clock.glow(), EPSILON);
        assertEquals(0.3, clock.litShare(0.3), EPSILON);
        clock.sample(0.4, false);
        assertRun(clock);
    }

    @Test
    void aStopAtAnyMomentBlendsToRestInFourTenthsOfASecondWithNoJump() {
        for (double stop : new double[] {0.2, 0.5, 0.94, 1, 1.3, 2, 3, 8}) {
            SynthesisMotionClock clock = runningAt(stop);
            double cyan = clock.ringCyan();
            double[] before = blendedValues(clock);
            clock.tick(true, NONE, false, 0);
            clock.sample(stop, false);
            assertArrayEquals(before, blendedValues(clock), EPSILON);
            clock.sample(stop + FRAME, false);
            double[] first = blendedValues(clock);
            for (int i = 0; i < first.length; i++) {
                double range = i < 10 && i % 2 == 1 ? 8 : 1;
                assertEquals(before[i], first[i], range * 0.025);
            }
            clock.sample(stop + 0.2, false);
            assertEquals(0.122166 * cyan, clock.ringCyan(), EPSILON);
            clock.sample(stop + 0.4, false);
            assertRest(clock);
        }
    }

    @Test
    void beginDuringTheReturnStartsAtTheLastDrawnValues() {
        SynthesisMotionClock clock = runningAt(0.94);
        clock.cancel();
        clock.sample(0.99, false);
        double[] last = blendedValues(clock);
        clock.begin();
        clock.sample(0.99, false);
        assertEquals(PENDING, clock.state());
        assertArrayEquals(last, blendedValues(clock), EPSILON);
        assertEquals(1.02, clock.lightFront(), EPSILON);
        clock.tick(false, NONE, false, 0);
        clock.tick(true, NONE, true, 0);
        clock.sample(1.46, false);
        assertEquals(0.69, clock.embryoScale(), EPSILON);
        assertEquals(0.55, clock.ringScale(4), EPSILON);
    }

    @Test
    void aStopCutsTheLightsAndShowsTheRealFillAtOnce() {
        for (double stop : new double[] {0.5, 1.25, 2.4}) {
            SynthesisMotionClock clock = runningAt(stop);
            if (stop < 1) {
                assertTrue(clock.lightFront() > 0);
            } else if (stop < 2) {
                assertTrue(clock.burstAlpha() > 0);
                assertTrue(clock.shockAlpha() > 0);
            } else {
                assertTrue(clock.litShare(0.24) > 0.24);
            }
            clock.cancel();
            clock.sample(stop, false);
            assertNoLights(clock);
        }
    }

    @Test
    void theFloatStopsItsWaveAtOnceAndReturnsInAStraightLine() {
        SynthesisMotionClock clock = runningAt(4);
        double x = clock.floatX();
        double y = clock.floatY();
        double last = Math.hypot(x, y);
        assertTrue(last > 1);
        clock.tick(true, NO_POWER, true, 0);
        for (int frame = 1; frame <= 24; frame++) {
            clock.sample(4 + frame * FRAME, false);
            assertEquals(3, clock.phase(), EPSILON);
            assertEquals(x * clock.floatY(), y * clock.floatX(), EPSILON);
            double distance = Math.hypot(clock.floatX(), clock.floatY());
            assertTrue(distance < last);
            last = distance;
        }
        assertEquals(0, last, EPSILON);
    }

    @Test
    void theFloatGoesOnFromItsPhaseWhenTheRunGoesOn() {
        SynthesisMotionClock clock = runningAt(4);
        clock.tick(true, OUTPUT_FULL, false, 0);
        clock.sample(5, false);
        clock.tick(true, NONE, true, 0);
        clock.sample(5.9, false);
        assertEquals(3.9, clock.phase(), EPSILON);
        assertEquals(-0.625 * Math.sin(Math.TAU * 3.9 / 4.5), clock.floatY(), EPSILON);
    }

    @Test
    void theFloatNeverStartsBeforeOneSecondOrOutsideRun() {
        SynthesisMotionClock clock = ready();
        clock.sample(2, false);
        clock.begin();
        clock.sample(3.5, false);
        assertEquals(0, clock.phase(), EPSILON);
        clock.tick(true, NONE, true, 0);
        clock.sample(3.6, false);
        assertEquals(0.1, clock.phase(), EPSILON);
        SynthesisMotionClock early = runningAt(0.94);
        early.sample(1, false);
        assertEquals(0, early.phase(), EPSILON);
        early.sample(1.9, false);
        assertEquals(0.9, early.phase(), EPSILON);
        assertEquals(-0.625 * Math.sin(Math.TAU * 0.9 / 4.5), early.floatY(), EPSILON);
    }

    @Test
    void aLongFrameAcrossANewGatherLetsThePreviousFloatGoBackFirst() {
        SynthesisMotionClock clock = runningAt(4);
        clock.cancel();
        clock.tick(false, NONE, false, 0);
        clock.begin();
        clock.tick(true, NONE, true, 0);
        clock.sample(5.9, false);
        assertEquals(3.9, clock.phase(), EPSILON);
        assertEquals(-0.625 * Math.sin(Math.TAU * 3.9 / 4.5), clock.floatY(), EPSILON);
    }

    @Test
    void enteringTheTabStartsNoAnimationAndNoBlend() {
        SynthesisMotionClock clock = new SynthesisMotionClock();
        clock.enter(true, NONE, true, 7);
        clock.sample(42, false);
        assertEquals(60, clock.seconds(), EPSILON);
        assertRun(clock);
        assertEquals(0, clock.phase(), EPSILON);
        clock.leave();
        clock.enter(true, WAIT, false, 0);
        assertNull(clock.sample(44, false));
        clock.tick(true, NONE, true, 7);
        assertEquals(60, clock.seconds(), EPSILON);
        assertRun(clock);
    }

    @Test
    void theFirstMenuAnswerCannotLookLikeAnotherPlayersBegin() {
        SynthesisMotionClock clock = new SynthesisMotionClock();
        clock.enter(false, WAIT, false, 0);
        clock.sample(0, false);
        clock.tick(true, NONE, true, 5);
        clock.sample(0, false);
        assertEquals(RUN, clock.state());
        assertRun(clock);
    }

    @Test
    void aResizeAPopUpAndASecondTabClickChangeNothing() {
        SynthesisMotionClock clock = runningAt(0.5);
        for (int event = 0; event < 3; event++) {
            clock.enter(true, NONE, true, 0);
            clock.sample(0.6 + event * 0.1, false);
            assertEquals(0.6 + event * 0.1, clock.seconds(), EPSILON);
        }
        clock.sample(0.94, false);
        assertEquals(0.1, clock.ringScale(0), EPSILON);
    }

    @Test
    void leavingTheTabDropsTheExtraTurn() {
        SynthesisMotionClock clock = runningAt(1.25);
        assertTrue(clock.extraTurn(4) > 0);
        clock.leave();
        clock.tick(true, NONE, true, 0);
        assertEquals(REST, clock.state());
        assertNull(clock.sample(2, false));
        clock.enter(false, NONE, false, 1);
        assertNull(clock.sample(3, false));
        assertEquals(0, clock.extraTurn(4), EPSILON);
    }

    @Test
    void reducedMotionGivesTheReducedSampleInTheNextFrameAlsoInTheMiddleOfABlend() {
        for (double t : new double[] {0.5, 1.25, 4}) {
            SynthesisMotionClock clock = runningAt(t);
            clock.sample(t + FRAME, true);
            assertEquals(RUN, clock.state());
            assertReduced(clock);
            assertEquals(0.55, clock.ringCyan(), EPSILON);
            assertEquals(0.75, clock.glow(), EPSILON);
            clock.sample(t + 2 * FRAME, false);
            assertRun(clock);
        }
        SynthesisMotionClock clock = runningAt(1.3);
        clock.cancel();
        clock.sample(1.4, false);
        assertTrue(clock.dim() > 0);
        clock.sample(1.4 + FRAME, true);
        assertReduced(clock);
        assertEquals(0, clock.ringCyan(), EPSILON);
        assertEquals(0, clock.glow(), EPSILON);
        clock.sample(1.5, false);
        assertRest(clock);
        clock.begin();
        clock.sample(1.6, true);
        assertEquals(PENDING, clock.state());
        assertReduced(clock);
        assertEquals(0, clock.ringCyan(), EPSILON);
    }

    @Test
    void theExtraTurnOfARingIsKeptAfterAStop() {
        SynthesisMotionClock clock = runningAt(1);
        assertEquals(7.5, clock.extraTurn(2), EPSILON);
        clock.tick(false, NONE, false, 0);
        assertEquals(7.5, clock.extraTurn(2), EPSILON);
        clock.sample(1.2, false);
        double turn = clock.extraTurn(2);
        assertTrue(turn > 7.5);
        clock.sample(1.4, false);
        assertSame(clock, clock.sample(5, false));
        assertEquals(turn, clock.extraTurn(2), EPSILON);
    }

    @Test
    void aClockAtRestWithNoExtraTurnGivesNoMotion() {
        SynthesisMotionClock clock = ready();
        assertNull(clock.sample(5, false));
        clock.begin();
        clock.cancel();
        assertNull(clock.sample(5, false));
        assertNull(clock.sample(6, false));
    }

    @Test
    void aSecondSampleAtTheSameTimeChangesNothing() {
        SynthesisMotionClock clock = runningAt(2.3);
        double[] values = blendedValues(clock);
        double turn = clock.extraTurn(0);
        double x = clock.floatX();
        double y = clock.floatY();
        assertSame(clock, clock.sample(2.3, false));
        assertArrayEquals(values, blendedValues(clock), EPSILON);
        assertEquals(turn, clock.extraTurn(0), EPSILON);
        assertEquals(x, clock.floatX(), EPSILON);
        assertEquals(y, clock.floatY(), EPSILON);
        assertEquals(1.3, clock.phase(), EPSILON);
    }

    private static double[] blendedValues(SynthesisMotionClock clock) {
        double[] values = new double[16];
        for (int ring = 0; ring < 5; ring++) {
            values[2 * ring] = clock.ringScale(ring);
            values[2 * ring + 1] = clock.ringSpeed(ring);
        }
        values[10] = clock.embryoScale();
        values[11] = clock.dim();
        values[12] = clock.logoAlpha();
        values[13] = clock.ringCyan();
        values[14] = clock.ringPale();
        values[15] = clock.glow();
        return values;
    }

    private static void assertNoLights(SynthesisMotionClock clock) {
        assertEquals(0, clock.lightFront(), EPSILON);
        assertEquals(0, clock.shockAlpha(), EPSILON);
        assertEquals(0, clock.burstAlpha(), EPSILON);
        assertEquals(0.24, clock.litShare(0.24), EPSILON);
    }

    private static void assertFullSize(SynthesisMotionClock clock) {
        for (int ring = 0; ring < 5; ring++) {
            assertEquals(1, clock.ringScale(ring), EPSILON);
        }
        assertEquals(1, clock.embryoScale(), EPSILON);
        assertEquals(0, clock.dim(), EPSILON);
        assertEquals(1, clock.logoAlpha(), EPSILON);
        assertEquals(0, clock.ringPale(), EPSILON);
        assertNoLights(clock);
    }

    private static void assertRest(SynthesisMotionClock clock) {
        assertFullSize(clock);
        for (int ring = 0; ring < 5; ring++) {
            assertEquals(Math.TAU / 20, clock.ringSpeed(ring), EPSILON);
        }
        assertEquals(0, clock.ringCyan(), EPSILON);
        assertEquals(0, clock.glow(), EPSILON);
        assertEquals(0, clock.floatX(), EPSILON);
        assertEquals(0, clock.floatY(), EPSILON);
    }

    private static void assertRun(SynthesisMotionClock clock) {
        assertFullSize(clock);
        assertEquals(Math.TAU / 31, clock.ringSpeed(0), EPSILON);
        assertEquals(0.55, clock.ringCyan(), EPSILON);
        assertEquals(0.75, clock.glow(), EPSILON);
    }

    private static void assertReduced(SynthesisMotionClock clock) {
        assertFullSize(clock);
        for (int ring = 0; ring < 5; ring++) {
            assertEquals(0, clock.ringSpeed(ring), EPSILON);
            assertEquals(0, clock.extraTurn(ring), EPSILON);
        }
        assertEquals(0, clock.floatX(), EPSILON);
        assertEquals(0, clock.floatY(), EPSILON);
    }
}
