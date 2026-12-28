package net.dumbcode.projectnublar.entity.dinosaur.animation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.dumbcode.projectnublar.api.dinosaur.MassRules;
import net.dumbcode.projectnublar.entity.dinosaur.GaitMix;
import net.dumbcode.projectnublar.entity.dinosaur.animation.WalkLegs.Leg;
import org.junit.jupiter.api.Test;

/**
 * The point of the step, its landings and its fade, with the numbers of the F2.2 design. The test
 * is in this package for the real landing phases of {@link WalkLegs}.
 */
class GaitMixTest {
    private static final double TOLERANCE = 1e-9;

    /** The design gives its sample times to three places. */
    private static final double SAMPLE_TOLERANCE = 1e-3;

    /** A synced state has 65536 parts of a cycle. */
    private static final double STATE_TOLERANCE = 1.0 / 65536;

    private static final double TICKS_PER_SECOND = 20;

    /** The legs take this long to go back; any number above 0 serves. */
    private static final int RETURN_TICKS = 20;

    private static final WalkLegs REX_LEGS = WalkLegs.of("tyrannosaurus_rex");
    private static final WalkLegs TRICERATOPS_LEGS = WalkLegs.of("triceratops");

    private static final GaitMix.Numbers REX = rex(1);

    /**
     * Its legs stay as they landed: no settle time. Its shifts stand in the order of {@link Leg},
     * so {@code ordinal} finds the shift of a leg here.
     */
    private static final GaitMix.Numbers TRICERATOPS =
            new GaitMix.Numbers(
                    0.84,
                    3.89,
                    2.51,
                    3.56,
                    60,
                    18.33,
                    0.010,
                    new double[] {-0.034, 0.084, -0.180, 0.140},
                    TRICERATOPS_LEGS.startPhase(),
                    0,
                    RETURN_TICKS);

    private static final GaitMix.Numbers GALLIMIMUS =
            new GaitMix.Numbers(
                    1.44,
                    7.59,
                    2.70,
                    6.01,
                    37.5,
                    15.83,
                    0.050,
                    new double[] {0.013, -0.016},
                    0.938,
                    20,
                    RETURN_TICKS);

    /** The Tyrannosaurus at a render scale: its speeds and ways shrink, its clips do not. */
    private static GaitMix.Numbers rex(double scale) {
        return new GaitMix.Numbers(
                2.81 * scale,
                6.64 * scale,
                4.70 * scale,
                8.30 * scale,
                33.4,
                25,
                0.505,
                new double[] {0.013, -0.010},
                REX_LEGS.startPhase(),
                30,
                RETURN_TICKS);
    }

    @Test
    void atTheWalkClipSpeedOneCycleOfWayIsOneCycle() {
        GaitMix.Phase phase = new GaitMix.Phase();
        int ticks = 100;
        for (int i = 0; i < ticks; i++) {
            phase.tick(REX.walkCycle() / ticks, REX.walkClipSpeed(), REX);
        }

        assertEquals(REX.startPhase() + 1, phase.pointAt(1), TOLERANCE);
        assertEquals(0, phase.shareAt(1), "only the walk clip");
    }

    @Test
    void theSampleTimesOfTheDesign() {
        assertSamples(Leg.LEFT, 0.233, 0.257);
        assertSamples(Leg.FRONT_LEFT, 0.160, 0.330);
        assertSamples(Leg.RIGHT, 0.292, 0.198);
        assertSamples(Leg.FRONT_RIGHT, 0.320, 0.170);
    }

    private static void assertSamples(Leg leg, double walk, double run) {
        double shift = TRICERATOPS.legShifts()[leg.ordinal()];
        double runShift = TRICERATOPS.runShift();
        assertEquals(walk, GaitMix.walkSample(0.25, 0.5, shift), SAMPLE_TOLERANCE, leg + " walk");
        assertEquals(
                run, GaitMix.runSample(0.25, 0.5, runShift, shift), SAMPLE_TOLERANCE, leg + " run");
    }

    @Test
    void aSampleBelowZeroIsReadFromTheEndOfTheClip() {
        assertEquals(0.9, GaitMix.walkSample(-2.1, 0, 0), TOLERANCE);
        assertEquals(0, GaitMix.walkSample(-1e-20, 0, 0), "the end of a clip is its start");
    }

    @Test
    void backwardThePointFallsAndTheShareIsZero() {
        GaitMix.Phase phase = new GaitMix.Phase();
        walk(phase, REX, 5, 40);
        assertTrue(phase.shareAt(1) > 0, "a mix before the way back");
        double before = phase.pointAt(1);

        walk(phase, REX, -2.6, 1);

        assertEquals(
                before - 2.6 / TICKS_PER_SECOND / REX.walkCycle(), phase.pointAt(1), TOLERANCE);
        assertEquals(0, phase.shareAt(1));
        phase.tick(0, 2.6, REX);
        assertEquals(0, phase.shareAt(1), "a blocked step on the way back is no run");
    }

    @Test
    void oneLandingPerLegAndCycleForward() {
        assertLandings(1, 10);
    }

    @Test
    void oneLandingPerLegAndCycleBackward() {
        assertLandings(-1, 10);
    }

    @Test
    void oneLandingPerLegAcrossAWholeNumber() {
        GaitMix.Phase phase = new GaitMix.Phase();
        // From the start phase to 1.033, back to 0.933 and on to -0.067.
        double cycle = TRICERATOPS.walkCycle();
        assertEquals(1, landings(phase, TRICERATOPS, 0.95 * cycle, 50, 0, 0));
        assertEquals(1, landings(phase, TRICERATOPS, -0.1 * cycle, 5, 0, 0));
        assertEquals(1, landings(phase, TRICERATOPS, -cycle, 50, 0, 0));

        assertEquals(TRICERATOPS.startPhase() - 0.15, phase.pointAt(1), TOLERANCE);
    }

    /** Walks whole cycles at the pace of the walk clip and counts the landings of the four legs. */
    private static void assertLandings(int direction, int cycles) {
        for (Leg leg : Leg.values()) {
            GaitMix.Phase phase = new GaitMix.Phase();
            double landsAt = TRICERATOPS_LEGS.steps().get(leg).lands();
            double blocks = direction * cycles * TRICERATOPS.walkCycle();
            int landings =
                    landings(phase, TRICERATOPS, blocks, cycles * 60, leg.ordinal(), landsAt);
            assertEquals(cycles, landings, leg.name());
        }
    }

    @Test
    void oneLandingPerLegWhileTheShareSwings() {
        GaitMix.Phase phase = new GaitMix.Phase();
        int cycles = 1_000;
        int[] landings = new int[Leg.values().length];
        double least = 1;
        double most = 0;
        // The share is 0.2 at 1.74 and 0.8 at 2.96 blocks per second.
        walk(phase, TRICERATOPS, 1.75, 40);
        double from = phase.pointAt(1);
        for (int i = 0; phase.pointAt(1) < from + cycles; i++) {
            double speed = 2.35 - 0.6 * Math.cos(i / 9.0);
            walk(phase, TRICERATOPS, speed, 1);
            least = Math.min(least, phase.shareAt(1));
            most = Math.max(most, phase.shareAt(1));
            for (Leg leg : Leg.values()) {
                double landsAt = TRICERATOPS_LEGS.steps().get(leg).lands();
                landings[leg.ordinal()] += phase.landings(leg.ordinal(), landsAt);
            }
        }

        assertTrue(least > 0.2 && least < 0.3 && most > 0.7 && most < 0.8, least + " to " + most);
        for (Leg leg : Leg.values()) {
            assertEquals(cycles, landings[leg.ordinal()], 1, leg.name());
        }
    }

    @Test
    void backOverALandingAndForwardAgainCountsTwo() {
        GaitMix.Phase phase = new GaitMix.Phase();
        walk(phase, REX, 2, 1);
        double landsAt = phase.pointAt(1) + 0.05;
        double overIt = 0.1 * REX.walkCycle();

        assertEquals(1, landings(phase, REX, overIt, 5, 0, landsAt), "forward");
        int again = landings(phase, REX, -overIt, 5, 0, landsAt);
        again += landings(phase, REX, overIt, 5, 0, landsAt);

        assertEquals(2, again);
    }

    @Test
    void aFootThatHasJustLandedDoesNotLandAgainOnTheWayBack() {
        GaitMix.Phase phase = new GaitMix.Phase();
        walk(phase, REX, 2, 1);
        double landsAt = phase.pointAt(1);
        assertEquals(1, phase.landings(0, landsAt), "the end of a tick counts");

        walk(phase, REX, -2, 1);

        assertEquals(0, phase.landings(0, landsAt), "its start does not");
    }

    @Test
    void aShareThatChangesOnAStandingPointCountsWhatItCrossed() {
        GaitMix.Phase phase = new GaitMix.Phase();
        walk(phase, TRICERATOPS, 0.8, 20);
        double before = phase.pointAt(1);
        int frontLeft = Leg.FRONT_LEFT.ordinal();
        double landsAt = before - 0.1;
        int landings = 0;
        for (int i = 0; i < 40; i++) {
            phase.tick(0, 6, TRICERATOPS);
            landings += phase.landings(frontLeft, landsAt);
        }

        assertEquals(before, phase.pointAt(1), "the point stands");
        assertEquals(1, phase.shareAt(1));
        assertEquals(1, landings, "the phase of the leg fell by 0.18, over the landing");
    }

    @Test
    void atAFifthOfABlockPerSecondThePointStillMoves() {
        GaitMix.Phase phase = new GaitMix.Phase();
        walk(phase, REX, 0.2, 100);

        assertEquals(0, phase.shown(), "below 0.12 of the walk clip's speed");
        assertEquals(REX.startPhase() + 1 / REX.walkCycle(), phase.pointAt(1), TOLERANCE);
    }

    @Test
    void itFadesWithATimeConstantOfThreeTicks() {
        GaitMix.Phase phase = new GaitMix.Phase();
        double justShown = 0.12 * REX.walkClipSpeed() + 0.001;
        walk(phase, REX, justShown, 100);
        assertEquals(1, phase.shown(), "exactly the mix alone");

        phase.tick(0, 0, REX);
        phase.tick(0, 0, REX);
        phase.tick(0, 0, REX);

        assertEquals(Math.exp(-1), phase.shown(), TOLERANCE);
    }

    @Test
    void aStopReachesExactlyZeroAndFiresTheIdleEdgeOnce() {
        GaitMix.Phase phase = new GaitMix.Phase();
        walk(phase, REX, 6.5, 100);
        int edges = 0;
        for (int i = 0; i < 200; i++) {
            boolean showed = phase.shown() > 0;
            phase.tick(0, 0, REX);
            if (showed && phase.shown() == 0) {
                edges++;
            }
        }

        assertEquals(1, edges);
        assertEquals(0, phase.shown());
    }

    @Test
    void theStepGoesOnAllThroughTheFade() {
        GaitMix.Phase phase = new GaitMix.Phase();
        walk(phase, REX, 2, 40);
        int fading = 0;
        while (phase.shown() > 0 && fading < 100) {
            double before = phase.pointAt(1);
            walk(phase, REX, 0.2, 1);
            fading++;
            double step = 0.2 / TICKS_PER_SECOND / REX.walkCycle();
            assertEquals(before + step, phase.pointAt(1), TOLERANCE, "tick " + fading);
        }

        assertTrue(fading > 10 && fading < 100, "a fade of " + fading + " ticks");
    }

    @Test
    void aDriftStepsForwardAndCountsNoLanding() {
        GaitMix.Phase phase = new GaitMix.Phase();
        walk(phase, REX, 2, 40);
        double before = phase.pointAt(1);
        int landings = 0;
        for (int i = 0; i < 100; i++) {
            phase.drift(-0.1, REX);
            landings += phase.landings(0, 0.5);
        }

        assertEquals(before + 10 / REX.walkCycle(), phase.pointAt(1), TOLERANCE);
        assertEquals(0, landings);
        assertFalse(GaitMix.isStepping(phase.state()));

        phase.tick(0, 0, REX);
        assertEquals(0, phase.landings(0, 0.5), "the next tick does not count them either");
    }

    @Test
    void noFootLandsAfterADriftUntilTheAnimalStepsAgain() {
        int starts = 200;
        for (int start = 1; start <= starts; start++) {
            GaitMix.Phase phase = new GaitMix.Phase();
            phase.tick(TRICERATOPS.walkCycle() * start / starts / 60, 0.8, TRICERATOPS);
            walk(phase, TRICERATOPS, 0.8, start);
            for (int i = 0; i < 20; i++) {
                phase.drift(0.2, TRICERATOPS);
            }
            assertTrue(phase.shareAt(1) > 0.5, "the push shows the run clip");

            // The share falls, and with it the phase of each leg.
            for (int i = 0; i < 60; i++) {
                phase.tick(0, 0, TRICERATOPS);
                for (Leg leg : Leg.values()) {
                    double landsAt = TRICERATOPS_LEGS.steps().get(leg).lands();
                    assertEquals(0, phase.landings(leg.ordinal(), landsAt), leg + " " + start);
                }
            }

            assertEquals(1, landings(phase, TRICERATOPS, TRICERATOPS.walkCycle(), 60, 0, 0.5));
        }
    }

    @Test
    void aWalkBeforeTheStanceIsHalfBackKeepsThePointAndALaterOneStartsAtTheStartPhase() {
        int halfBack = REX.settleTicks() + RETURN_TICKS / 2;
        assertEquals(0.1, pointAfterAStand(REX, halfBack - 1), TOLERANCE);
        assertEquals(REX.startPhase(), pointAfterAStand(REX, halfBack), TOLERANCE);
        assertEquals(0.1, pointAfterAStand(TRICERATOPS, 10_000), TOLERANCE, "never settles");
    }

    @Test
    void aLeapOutOfALongStandBeginsAtTheStartPhase() {
        GaitMix.Phase phase = new GaitMix.Phase();
        walk(phase, REX, 2, 40);
        standAfterTheFade(phase, 60);

        phase.tick(0, 8, REX);
        assertTrue(phase.shown() > 0);
        assertEquals(REX.startPhase(), phase.pointAt(0), "from the first tick that shows it");
        for (int i = 0; i < 11; i++) {
            phase.tick(0, 8, REX);
        }

        phase.tick(0.1, 2, REX);
        assertEquals(REX.startPhase(), phase.pointAt(0), "the step after it does not jump");
    }

    @Test
    void aLeapOutOfAShortStandStartsTheCountOfTheStandAnew() {
        GaitMix.Phase phase = new GaitMix.Phase();
        walk(phase, REX, 2, 40);
        double kept = phase.pointAt(1);
        int halfBack = REX.settleTicks() + RETURN_TICKS / 2;
        standAfterTheFade(phase, halfBack - 5);
        phase.tick(0, 8, REX);
        standAfterTheFade(phase, halfBack - 5);

        phase.tick(0.1, 2, REX);

        assertEquals(kept, phase.pointAt(0));
    }

    /** The Tyrannosaurus stands until the idle shows alone, and then for some ticks more. */
    private static void standAfterTheFade(GaitMix.Phase phase, int ticks) {
        while (phase.shown() > 0) {
            phase.tick(0, 0, REX);
        }
        for (int i = 0; i < ticks; i++) {
            phase.tick(0, 0, REX);
        }
    }

    /**
     * Returns the point at which a walk goes on that begins some ticks after the idle shows alone.
     * The walk before it ended at 0.1.
     */
    private static double pointAfterAStand(GaitMix.Numbers numbers, int ticks) {
        GaitMix.Phase phase = new GaitMix.Phase();
        double cycle = numbers.walkCycle();
        for (int i = 0; i < 200; i++) {
            phase.tick(
                    (1.1 - numbers.startPhase()) * cycle / 200, numbers.walkClipSpeed(), numbers);
        }
        while (phase.shown() > 0) {
            phase.tick(0, 0, numbers);
        }
        for (int i = 1; i < ticks; i++) {
            phase.tick(0, 0, numbers);
        }

        phase.tick(0.01, 0.2, numbers);
        double point = phase.pointAt(0);
        return point - Math.floor(point);
    }

    @Test
    void aStateThatIsTakenPutsThePointThereAndCountsNoLanding() {
        GaitMix.Phase server = new GaitMix.Phase();
        GaitMix.Phase client = new GaitMix.Phase();
        walk(server, REX, 2, 60);
        walk(client, REX, 2, 50);
        double serverPoint = server.pointAt(1);
        double behind = serverPoint - client.pointAt(1);
        double landsAt = serverPoint - behind / 2;

        client.take(server.state());
        int landings = 0;
        for (int i = 0; i < 5; i++) {
            client.tick(0, 2, REX);
            landings += client.landings(0, landsAt);
        }

        assertTrue(behind > 0.1, "behind by " + behind);
        assertEquals(serverPoint, client.pointAt(1), STATE_TOLERANCE);
        assertEquals(0, landings);
        client.tick(0, 2, REX);
        assertEquals(serverPoint, client.pointAt(1), STATE_TOLERANCE, "and it stays there");
    }

    @Test
    void aStateIsTakenTheShortWayRoundTheCycle() {
        GaitMix.Phase server = new GaitMix.Phase();
        GaitMix.Phase client = new GaitMix.Phase();
        walk(server, REX, 2, 32);
        walk(client, REX, 2, 30);
        assertTrue(server.pointAt(1) > 1 && client.pointAt(1) < 1, "a whole number between them");

        client.take(server.state());
        for (int i = 0; i < 5; i++) {
            client.tick(0, 2, REX);
        }

        assertEquals(server.pointAt(1), client.pointAt(1), STATE_TOLERANCE);
    }

    @Test
    void aWalkThatTheServerHasBegunGoesOnFromItsPoint() {
        GaitMix.Phase server = new GaitMix.Phase();
        walk(server, REX, 2, 60);
        assertTrue(GaitMix.isStepping(server.state()));

        GaitMix.Phase client = new GaitMix.Phase();
        client.take(server.state());
        walk(client, REX, 2, 1);
        walk(server, REX, 2, 1);

        double apart = server.pointAt(1) - client.pointAt(1);
        assertEquals(Math.rint(apart), apart, STATE_TOLERANCE, "whole cycles apart");
    }

    @Test
    void aTeleportLeavesThePoint() {
        GaitMix.Phase phase = new GaitMix.Phase();
        walk(phase, REX, 2, 40);
        double before = phase.pointAt(1);
        double shareBefore = phase.shareAt(1);

        phase.tick(3.01, 60.2, REX);

        assertEquals(before, phase.pointAt(1));
        assertEquals(shareBefore, phase.shareAt(1), "it is no run");
        phase.drift(3.01, REX);
        assertEquals(before, phase.pointAt(1), "nor is a push so far");
        phase.tick(0.115, 200, REX);
        assertEquals(before, phase.pointAt(1), "nor is a move to the side");
        assertEquals(shareBefore, phase.shareAt(1));
    }

    @Test
    void aTeleportOfAStandingAnimalShowsNoMix() {
        GaitMix.Phase phase = new GaitMix.Phase();
        phase.tick(0, 0, TRICERATOPS);

        phase.tick(0, 60.2, TRICERATOPS);
        assertEquals(0, phase.shown());
        phase.tick(0.115, 200, TRICERATOPS);
        assertEquals(0, phase.shown(), "to the side");
        phase.tick(0, 0, TRICERATOPS);
        assertEquals(0, phase.shown(), "and the average did not take it");
    }

    @Test
    void aHatchlingIsHeldToTwoCycleLengths() {
        // A tenth of the adult, at 0.6 of its top pace: its legs would need 5.9 times the rate of
        // its run clip.
        GaitMix.Numbers hatchling = rex(0.1);
        GaitMix.Phase phase = new GaitMix.Phase();
        walk(phase, hatchling, 0.6 * 6.5, 40);
        assertEquals(1, phase.shareAt(1));
        double step = phase.pointAt(1) - phase.pointAt(0);
        assertEquals(2 / hatchling.runTicks(), step, TOLERANCE);

        walk(phase, hatchling, -2.6, 1);
        double back = phase.pointAt(1) - phase.pointAt(0);
        assertEquals(-2 / hatchling.walkTicks(), back, TOLERANCE);
    }

    @Test
    void aGallimimusAtItsTopPaceKeepsItsFeet() {
        GaitMix.Phase phase = new GaitMix.Phase();
        walk(phase, GALLIMIMUS, 8.6, 60);
        double before = phase.pointAt(1);

        walk(phase, GALLIMIMUS, 8.6, 20);

        assertEquals(before + 8.6 / GALLIMIMUS.runCycle(), phase.pointAt(1), TOLERANCE);
    }

    @Test
    void aModelWithNoRunClipShowsItsWalkClip() {
        assertEquals(0, MassRules.runClipShare(0.5, 1.44, Double.POSITIVE_INFINITY), TOLERANCE);
        assertEquals(0, MassRules.runClipShare(8.6, 1.44, Double.POSITIVE_INFINITY), TOLERANCE);
    }

    @Test
    void theNewestTickIsThreeTenthsOfTheSpeed() {
        GaitMix.Phase phase = new GaitMix.Phase();
        walk(phase, REX, 6.5, 4);

        double average = 6.5 * (1 - 0.7 * 0.7 * 0.7 * 0.7);
        double share = MassRules.runClipShare(average, REX.walkClipSpeed(), REX.runClipSpeed());
        assertTrue(share > 0.1 && share < 0.9);
        assertEquals(share, phase.shareAt(1), TOLERANCE);
    }

    @Test
    void itRunsEvenlyThroughTheTick() {
        GaitMix.Phase phase = new GaitMix.Phase();
        walk(phase, REX, 5, 3);
        double pointBefore = phase.pointAt(1);
        double shareBefore = phase.shareAt(1);
        walk(phase, REX, 5, 1);

        assertTrue(phase.shareAt(1) > shareBefore);
        assertEquals(pointBefore, phase.pointAt(0));
        assertEquals(shareBefore, phase.shareAt(0));
        assertEquals((pointBefore + phase.pointAt(1)) / 2, phase.pointAt(0.5F), TOLERANCE);
        assertEquals((shareBefore + phase.shareAt(1)) / 2, phase.shareAt(0.5F), TOLERANCE);
    }

    /** Walks at a steady speed, in blocks per second; below 0 backward. */
    private static void walk(
            GaitMix.Phase phase, GaitMix.Numbers numbers, double speed, int ticks) {
        for (int i = 0; i < ticks; i++) {
            phase.tick(speed / TICKS_PER_SECOND, Math.abs(speed), numbers);
        }
    }

    /** Walks a way evenly, with only the walk clip, and returns the landings of a leg. */
    private static int landings(
            GaitMix.Phase phase,
            GaitMix.Numbers numbers,
            double blocks,
            int ticks,
            int leg,
            double landsAt) {
        int landings = 0;
        for (int i = 0; i < ticks; i++) {
            phase.tick(blocks / ticks, 0.8, numbers);
            landings += phase.landings(leg, landsAt);
        }
        return landings;
    }
}
