package net.dumbcode.projectnublar.incubator.rule;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

/**
 * The arm at each part of a turn, a chain and a return. The egg of the first turn is straight at
 * the arm's side: its wrist point is 12 px from the upright axis at a yaw of 90.
 */
class ArmTimelineTest {
    private static final double TOLERANCE = 0.001;
    private static final long START = 1000;
    private static final float AXIS_Z = 0.037_57F;

    /** The level distance from the upright axis to the wrist of the folded arm. */
    private static final double FOLDED_OUT = 12.050_07;

    private static final HandPose EGG = new HandPose(10.5F, 26, AXIS_Z, 0.6F, -0.8F, 0, 0, 20);
    private static final HandPose AFTER_EGG =
            new HandPose(10.5F, 26, AXIS_Z, 0.6F, -0.8F, 0, 270, 40);
    private static final HandPose NEXT_EGG =
            new HandPose(8.5F, 25, AXIS_Z + 6, 0.36F, -0.8F, 0.48F, 0, 10);

    private static final ArmEvent FIRST =
            new ArmEvent(ArmEvent.Kind.TURN, 4, START, 1, HandPose.REST, EGG, 20, 0, 0);
    private static final ArmEvent SECOND =
            new ArmEvent(ArmEvent.Kind.TURN, 5, START, 2, AFTER_EGG, NEXT_EGG, 10, 180, 16);
    private static final ArmEvent BACK = returnFrom(AFTER_EGG);

    /** The place of the egg that a turn swings to a new direction. */
    private static final int TURNED_PLACE = 4;

    @Test
    void thePhaseAtEachTickOfAFirstTurn() {
        double folded = -1.5 + FOLDED_OUT;
        assertHand(FIRST, 0, -1.5, 31.5, -12.012_5, 0, 0);
        assertHand(FIRST, 19, -1.5, 31.5, -12.012_5, 0, 0);
        assertHand(FIRST, 20, -1.5, 31.5, -12.012_5, 0, 0);
        assertHand(FIRST, 39, 10.512_92, 31.5, -0.907_87, 0, 0);
        assertHand(FIRST, 40, folded, 31.5, AXIS_Z, 0, 0);
        assertHand(FIRST, 54, folded, 31.5, AXIS_Z, 0, 0);
        assertHand(FIRST, 55, folded, 31.5, AXIS_Z, 0, 0);
        assertHand(FIRST, 74, 10.502_50, 31.025, AXIS_Z, 0, 38);
        assertHand(FIRST, 75, 10.5, 31, AXIS_Z, 0, 40);
        assertHand(FIRST, 84, 10.5, 26.5, AXIS_Z, 81, 40);
        assertHand(FIRST, 85, 10.5, 26, AXIS_Z, 90, 40);
        assertHand(FIRST, 94, 10.5, 26, AXIS_Z, 90, 22);
        assertHand(FIRST, 95, 10.5, 26, AXIS_Z, 90, 20);
        assertHand(FIRST, 144, 10.5, 26, AXIS_Z, 266.4, 20);
        assertHand(FIRST, 145, 10.5, 26, AXIS_Z, 270, 20);
        assertHand(FIRST, 154, 10.5, 26, AXIS_Z, 270, 38);
        assertHand(FIRST, 155, 10.5, 26, AXIS_Z, 270, 40);
    }

    @Test
    void theHandTurnsFromTheFoldedArmToTheEgg() {
        assertDirection(FIRST, 20, 0, 0, -1);
        assertDirection(FIRST, 30, 0.707_11, 0, -0.707_11);
        assertDirection(FIRST, 55, 1, 0, 0);
        // Half of the slope of 53.13 degrees, at the same yaw.
        assertDirection(FIRST, 65, 0.894_43, -0.447_21, 0);
        assertDirection(FIRST, 75, 0.6, -0.8, 0);
        assertDirection(FIRST, 155, 0.6, -0.8, 0);
    }

    @Test
    void theArmStandsStillWhileTheLidLifts() {
        for (int tick = 0; tick <= 20; tick++) {
            ArmFrame frame = frame(FIRST, START + tick, 0);
            assertHand(FIRST, tick, -1.5, 31.5, -12.012_5, 0, 0);
            assertEquals(0, frame.yaw, TOLERANCE);
        }
        assertTrue(frame(FIRST, START + 20, 0.5F).yaw > 1);
    }

    @Test
    void theFoldedArmTurnsTheShortWayRound() {
        HandPose folded = new HandPose(0.592_47F, 31.5F, 11.904_57F, 0.173_65F, 0, 0.984_81F, 0, 0);
        HandPose egg = new HandPose(-3.236_48F, 26, 9.885_65F, 0, -1, 0, 0, 0);
        ArmEvent event = new ArmEvent(ArmEvent.Kind.TURN, 0, START, 1, folded, egg, 20, 0, 0);
        assertEquals(170, frame(event, START + 20, 0).yaw, 0.01);
        assertEquals(175, frame(event, START + 25, 0).yaw, 0.01);
        assertEquals(-175, frame(event, START + 35, 0).yaw, 0.01);
        assertEquals(-170, frame(event, START + 40, 0).yaw, 0.01);
        assertHand(event, 30, -1.5, 31.5, AXIS_Z + FOLDED_OUT, 0, 0);
    }

    @Test
    void theSettleShakePeaksAtAboutThreeDegreesAndEndsAtZero() {
        double largest = 0;
        for (int tick = 0; tick < 15; tick++) {
            largest = Math.max(largest, Math.abs(ArmTimeline.settle(tick / 15.0F)));
        }
        assertTrue(largest >= 2.5 && largest <= 3.0, "The peak is " + largest);
        assertEquals(0, ArmTimeline.settle(0), TOLERANCE);
        assertEquals(0, ArmTimeline.settle(0.5F), TOLERANCE);
        assertEquals(0, ArmTimeline.settle(1), TOLERANCE);

        // One tick of the 15 is 96 degrees of the swing, with a size of 2.6 degrees.
        assertEquals(2.585_757, ArmTimeline.settle(1 / 15.0F), TOLERANCE);
        assertEquals(92.585_757, frame(FIRST, START + 41, 0).yaw, TOLERANCE);
        assertEquals(2.585_757, frame(BACK, START + 51, 0).yaw, TOLERANCE);
    }

    @Test
    void theWristComesStraightDownOntoTheEgg() {
        for (int tick = 75; tick <= 85; tick++) {
            ArmFrame frame = frame(FIRST, START + tick, 0);
            assertEquals(10.5F, frame.x);
            assertEquals(AXIS_Z, frame.z);
            assertEquals(31 - 0.5 * (tick - 75), frame.y, TOLERANCE);
        }
    }

    @Test
    void theSpinIs180DegreesIn50TicksAt3Point6PerTick() {
        assertEquals(0, ArmTimeline.eggSpin(FIRST, START + 95, 0), TOLERANCE);
        for (int tick = 1; tick <= 50; tick++) {
            assertEquals(3.6 * tick, ArmTimeline.eggSpin(FIRST, START + 95 + tick, 0), TOLERANCE);
            ArmFrame frame = frame(FIRST, START + 95 + tick, 0);
            assertEquals(90 + 3.6 * tick, frame.roll, TOLERANCE);
        }
        assertEquals(180, ArmTimeline.eggSpin(FIRST, START + 155, 0), TOLERANCE);
        assertEquals(1.8, ArmTimeline.eggSpin(FIRST, START + 95, 0.5F), TOLERANCE);
    }

    @Test
    void theEggOfAnEvenChainStepSpinsBackFromItsOwnSpin() {
        assertEquals(180, ArmTimeline.eggSpin(SECOND, START, 0), TOLERANCE);
        assertEquals(180, ArmTimeline.eggSpin(SECOND, START + 50, 0), TOLERANCE);
        assertEquals(90, ArmTimeline.eggSpin(SECOND, START + 75, 0), TOLERANCE);
        assertEquals(0, ArmTimeline.eggSpin(SECOND, START + 110, 0), TOLERANCE);
    }

    @Test
    void aMovedEggEndsAtItsRestAngle() {
        // The first egg has turned 90 degrees. The second has turned 162 the other way.
        for (ArmEvent turn : List.of(FIRST, SECOND)) {
            long at = START + (turn == FIRST ? 120 : 95);
            ArmEvent back = turn.startReturn(at, frame(turn, at, 0).toHandPose(), true);
            var saved = ArmEvent.CODEC.encodeStart(JsonOps.INSTANCE, back).getOrThrow();
            ArmEvent read = ArmEvent.CODEC.parse(JsonOps.INSTANCE, saved).getOrThrow();
            assertEquals(back, read);
            assertTrue(read.movedEgg());
            float rest = turn == FIRST ? 0 : 180;
            int duration = turn == FIRST ? 25 : 45;
            assertEquals(turn == FIRST ? 90 : 18, read.spinAtStart(), TOLERANCE);
            for (int half = 0; half <= 132; half++) {
                double left = Math.max(0, duration - half * 0.5) * 3.6;
                double expected = rest + (turn == FIRST ? left : -left);
                assertEquals(
                        expected,
                        ArmTimeline.returnSpin(read, rest, at + half / 2, half % 2 * 0.5F),
                        TOLERANCE);
            }
        }
    }

    private static EggSpot oldSpot(int shape) {
        return EggSpot.of(14, -3, 72, 50, shape);
    }

    private static EggSpot newSpot(int shape) {
        return EggSpot.of(14, -3, 35, -55, shape);
    }

    /** Returns a turn of the egg at {@link #oldSpot} that ends at {@link #newSpot}. */
    private static ArmEvent turnToNewSpot(int shape, int chainStep, int quarterTurns) {
        return new ArmEvent(
                        ArmEvent.Kind.TURN,
                        TURNED_PLACE,
                        START,
                        chainStep,
                        HandPose.REST,
                        ArmSolver.grip(oldSpot(shape)),
                        EggShapes.gripDegrees(shape),
                        90,
                        0)
                .endingAt(newSpot(shape), quarterTurns);
    }

    private static ArmTimeline.EggLean lean(
            EggSpot stored, ArmEvent event, long gameTime, float partialTick) {
        ArmTimeline.EggLean lean = new ArmTimeline.EggLean();
        lean.set(stored, event, TURNED_PLACE, gameTime, partialTick);
        return lean;
    }

    private static void assertSameLean(
            ArmTimeline.EggLean expected, ArmTimeline.EggLean lean, String at) {
        assertEquals(expected.sideRadians(), lean.sideRadians(), 1.0E-5, at);
        assertEquals(expected.tiltRadians(), lean.tiltRadians(), 1.0E-5, at);
        assertEquals(expected.baseY(), lean.baseY(), TOLERANCE, at);
    }

    /** The claw and the egg move as one body: the hand is always the grip of the shown egg. */
    @Test
    void theClawStaysOnTheEggInEachTickOfATurn() {
        for (int shape = 0; shape < EggShapes.COUNT; shape++) {
            for (int chainStep = 1; chainStep <= 2; chainStep++) {
                for (int quarters = 1; quarters <= 3; quarters++) {
                    ArmEvent turn = turnToNewSpot(shape, chainStep, quarters);
                    int closed = chainStep == 1 ? 95 : 50;
                    for (int half = 0; half <= 120; half++) {
                        long time = START + closed + half / 2;
                        assertHeld(turn, shape, time, half % 2 * 0.5F);
                    }
                }
            }
        }
    }

    private static void assertHeld(ArmEvent turn, int shape, long time, float partialTick) {
        ArmTimeline.EggLean lean = lean(oldSpot(shape), turn, time, partialTick);
        double level = Math.sin(lean.tiltRadians());
        EggSpot shown =
                new EggSpot(
                        14,
                        -3,
                        (float) (-Math.sin(lean.sideRadians()) * level),
                        (float) Math.cos(lean.tiltRadians()),
                        (float) (Math.cos(lean.sideRadians()) * level),
                        shape);
        HandPose grip = ArmSolver.grip(shown);
        ArmFrame hand = frame(turn, time, partialTick);
        String at = turn + " at " + (time - START);
        assertEquals(ArmSolver.baseY(shown), lean.baseY(), TOLERANCE, at);
        assertEquals(grip.x(), hand.x, TOLERANCE, at);
        assertEquals(grip.y(), hand.y, TOLERANCE, at);
        assertEquals(grip.z(), hand.z, TOLERANCE, at);
        assertEquals(grip.dirX(), hand.dirX, TOLERANCE, at);
        assertEquals(grip.dirY(), hand.dirY, TOLERANCE, at);
        assertEquals(grip.dirZ(), hand.dirZ, TOLERANCE, at);
        float spun = ArmTimeline.eggSpin(turn, time, partialTick) - turn.spinAtStart();
        assertEquals(turn.chainStep() == 1 ? 90 : -90, hand.roll - spun, TOLERANCE, at);
    }

    /** The way goes evenly: half of the 105 degrees of yaw and of the 37 of pitch at half time. */
    @Test
    void theEndPoseIsTheNewRestPose() {
        for (int shape = 0; shape < EggShapes.COUNT; shape++) {
            ArmTimeline.EggLean before = lean(oldSpot(shape), ArmEvent.AT_REST, START, 0);
            ArmTimeline.EggLean after = lean(newSpot(shape), ArmEvent.AT_REST, START, 0);
            for (int quarters = 1; quarters <= 3; quarters++) {
                ArmEvent turn = turnToNewSpot(shape, 1, quarters);
                String at = turn.toString();
                assertSameLean(before, lean(oldSpot(shape), turn, START + 95, 0), at);
                assertSameLean(after, lean(oldSpot(shape), turn, START + 145, 0), at);
                assertSameLean(after, lean(oldSpot(shape), turn, START + 155, 0), at);
                ArmTimeline.EggLean middle = lean(oldSpot(shape), turn, START + 120, 0);
                assertEquals(
                        (before.sideRadians() + after.sideRadians()) / 2,
                        middle.sideRadians(),
                        1.0E-5);
                assertEquals(
                        (before.tiltRadians() + after.tiltRadians()) / 2,
                        middle.tiltRadians(),
                        1.0E-5);

                assertEquals(90 + 90 * quarters, ArmTimeline.eggSpin(turn, START + 155, 0));
                HandPose grip = ArmSolver.grip(newSpot(shape));
                ArmFrame hand = frame(turn, START + 155, 0);
                assertEquals(grip.x(), hand.x, TOLERANCE, at);
                assertEquals(grip.y(), hand.y, TOLERANCE, at);
                assertEquals(grip.z(), hand.z, TOLERANCE, at);
                assertEquals(ArmTimeline.CLAW_OPEN, hand.claw, TOLERANCE, at);
            }
        }
    }

    private static JsonObject saved(ArmEvent event) {
        return ArmEvent.CODEC.encodeStart(JsonOps.INSTANCE, event).getOrThrow().getAsJsonObject();
    }

    /** The claw lets go at different ticks. The egg settles from there to where it is stored. */
    @Test
    void aReturnInMidTurnStartsAtTheInBetweenPose() {
        int shape = EggShapes.NORMAL;
        for (int chainStep = 1; chainStep <= 2; chainStep++) {
            ArmEvent turn = turnToNewSpot(shape, chainStep, 3);
            int closed = chainStep == 1 ? 95 : 50;
            for (int tick : new int[] {-20, 0, 1, 10, 25, 49, 50, 58}) {
                long at = START + closed + tick;
                ArmEvent back = turn.startReturn(at, frame(turn, at, 0).toHandPose(), true);
                assertNull(back.turnTo());
                EggSpot stored = tick > 0 ? newSpot(shape) : oldSpot(shape);
                assertEquals(tick > 0, ArmTimeline.isEggTurned(turn, at));
                String when = "tick " + tick + " of step " + chainStep;
                assertSameLean(lean(oldSpot(shape), turn, at, 0), lean(stored, back, at, 0), when);

                float shown = ArmTimeline.eggSpin(turn, at, 0);
                float first = ArmTimeline.returnSpin(back, 90, at, 0);
                assertEquals(0, Math.IEEEremainder(shown - first, 360), TOLERANCE, when);
                assertTrue(Math.abs(first - 90) <= 180, when + " settles the long way");
                assertSettles(back, stored, at);
            }
        }
    }

    /** Checks that the egg goes on by at most 3.6 degrees in a tick and rests before the end. */
    private static void assertSettles(ArmEvent back, EggSpot stored, long start) {
        ArmTimeline.EggLean last = lean(stored, back, start, 0);
        float lastSpin = ArmTimeline.returnSpin(back, 90, start, 0);
        for (int tick = 1; tick <= 65; tick++) {
            ArmTimeline.EggLean now = lean(stored, back, start + tick, 0);
            double side = now.sideRadians() - last.sideRadians();
            double tilt = now.tiltRadians() - last.tiltRadians();
            double step = Math.toDegrees(Math.hypot(side, tilt));
            assertTrue(step <= 3.601, "a lean of " + step + " degrees at tick " + tick);
            float spin = ArmTimeline.returnSpin(back, 90, start + tick, 0);
            assertTrue(Math.abs(spin - lastSpin) <= 3.601, "a spin at tick " + tick);
            last = now;
            lastSpin = spin;
        }
        assertSameLean(lean(stored, ArmEvent.AT_REST, start, 0), last, "at rest");
        assertEquals(90, lastSpin, TOLERANCE);
    }

    @Test
    void theFingersAreLevelOnTheWayAndTurnOnlyOnTheWayDown() {
        for (int tick = 55; tick <= 75; tick++) {
            assertEquals(0, frame(FIRST, START + tick, 0).roll, TOLERANCE);
        }
        assertEquals(45, frame(FIRST, START + 80, 0).roll, TOLERANCE);
        assertEquals(90, frame(FIRST, START + 85, 0).roll, TOLERANCE);
    }

    @Test
    void theClawMakesOneFullTurnPerEgg() {
        assertEquals(0, frame(FIRST, START, 0).roll, TOLERANCE);
        assertEquals(270, frame(FIRST, START + 155, 0).roll, TOLERANCE);
        assertEquals(270, frame(SECOND, START, 0).roll, TOLERANCE);
        assertEquals(360, frame(SECOND, START + 10, 0).roll, TOLERANCE);
    }

    @Test
    void theSenseOfTheRollFlipsWithEachChainStep() {
        assertEquals(360, frame(SECOND, START + 30, 0).roll, TOLERANCE);
        assertEquals(270, frame(SECOND, START + 40, 0).roll, TOLERANCE);
        assertEquals(90, frame(SECOND, START + 110, 0).roll, TOLERANCE);

        HandPose afterSecond = frame(SECOND, START + 110, 0).toHandPose();
        ArmEvent thirdTurn =
                new ArmEvent(ArmEvent.Kind.TURN, 4, START, 3, afterSecond, EGG, 20, 0, 48);
        assertEquals(0, frame(thirdTurn, START + 10, 0).roll, TOLERANCE);
        assertEquals(90, frame(thirdTurn, START + 40, 0).roll, TOLERANCE);
        assertEquals(270, frame(thirdTurn, START + 110, 0).roll, TOLERANCE);
    }

    @Test
    void aReturnFromTheMiddleOfASpinTurnsTheRollTheShortWayToAFullTurn() {
        double[][] cases = {{200, 280, 360}, {100, 50, 0}, {-200, -280, -360}, {-100, -50, 0}};
        for (double[] rolls : cases) {
            ArmEvent event = returnFrom(withRoll((float) rolls[0]));
            assertEquals(rolls[0], frame(event, START, 0).roll, TOLERANCE);
            assertEquals(rolls[1], frame(event, START + 5, 0).roll, TOLERANCE);
            assertEquals(rolls[2], frame(event, START + 10, 0).roll, TOLERANCE);
            assertEquals(rolls[2], frame(event, START + 65, 0).roll, TOLERANCE);
        }
    }

    @Test
    void aChainStepLiftsStraightUpGoesAcrossAtY31AndComesStraightDown() {
        double nextZ = AXIS_Z + 6;
        assertHand(SECOND, 0, 10.5, 26, AXIS_Z, 270, 40);
        assertHand(SECOND, 5, 10.5, 28.5, AXIS_Z, 315, 40);
        assertHand(SECOND, 10, 10.5, 31, AXIS_Z, 360, 40);
        assertHand(SECOND, 20, 9.5, 31, AXIS_Z + 3, 360, 40);
        assertHand(SECOND, 30, 8.5, 31, nextZ, 360, 40);
        assertHand(SECOND, 35, 8.5, 28, nextZ, 315, 40);
        assertHand(SECOND, 40, 8.5, 25, nextZ, 270, 40);
        assertHand(SECOND, 50, 8.5, 25, nextZ, 270, 10);
        assertHand(SECOND, 100, 8.5, 25, nextZ, 90, 10);
        assertHand(SECOND, 110, 8.5, 25, nextZ, 90, 40);
        for (int tick = 10; tick <= 30; tick++) {
            assertEquals(31, frame(SECOND, START + tick, 0).y, TOLERANCE);
        }
        assertDirection(SECOND, 10, 0.6, -0.8, 0);
        // Half way between the yaws 90 and 143.13, with the slope that both hands have.
        assertDirection(SECOND, 20, 0.536_66, -0.8, 0.268_33);
        assertDirection(SECOND, 30, 0.36, -0.8, 0.48);
    }

    @Test
    void aChainTurnTakes110TicksAndAFirstTurn155() {
        assertFalse(ArmTimeline.over(FIRST, START - 1));
        assertFalse(ArmTimeline.over(FIRST, START + 154));
        assertTrue(ArmTimeline.over(FIRST, START + 155));
        assertFalse(ArmTimeline.over(SECOND, START + 109));
        assertTrue(ArmTimeline.over(SECOND, START + 110));
        assertFalse(ArmTimeline.over(ArmEvent.AT_REST, Long.MAX_VALUE));
    }

    @Test
    void nineEggsTakeOneChainOf1035Ticks() {
        long time = 0;
        for (int step = 1; step <= 9; step++) {
            ArmEvent event =
                    new ArmEvent(ArmEvent.Kind.TURN, 0, time, step, AFTER_EGG, EGG, 20, 0, 0);
            while (!ArmTimeline.over(event, time)) {
                time++;
            }
        }
        assertEquals(1035, time);
    }

    @Test
    void aReturnLiftsFoldsTurnsAndSettlesIn65Ticks() {
        assertHand(BACK, 0, 10.5, 26, AXIS_Z, 270, 40);
        assertHand(BACK, 5, 10.5, 28.5, AXIS_Z, 315, 40);
        assertHand(BACK, 10, 10.5, 31, AXIS_Z, 360, 40);
        assertHand(BACK, 20, 10.5 + 0.050_07 / 2, 31.25, AXIS_Z, 360, 20);
        assertHand(BACK, 30, -1.5 + FOLDED_OUT, 31.5, AXIS_Z, 360, 0);
        assertDirection(BACK, 30, 1, 0, 0);
        assertHand(BACK, 40, 7.020_69, 31.5, -8.483_12, 360, 0);
        assertHand(BACK, 50, -1.5, 31.5, -12.012_5, 360, 0);
        assertHand(BACK, 65, -1.5, 31.5, -12.012_5, 360, 0);
        assertDirection(BACK, 65, 0, 0, -1);
        assertFalse(ArmTimeline.over(BACK, START + 64));
        assertTrue(ArmTimeline.over(BACK, START + 65));
    }

    @Test
    void aReturnFromAWristAboveTheCarryHeightDoesNotLower() {
        // The folded arm at a yaw of 90, as in the settle time of a first turn.
        HandPose folded = frame(FIRST, START + 55, 0).toHandPose();
        ArmEvent event = returnFrom(folded);
        for (int tick = 0; tick <= 65; tick++) {
            assertEquals(31.5, frame(event, START + tick, 0).y, TOLERANCE);
        }
        assertHand(event, 30, -1.5 + FOLDED_OUT, 31.5, AXIS_Z, 0, 0);
    }

    @Test
    void theLidIsWantedForATurnAndForTheFirst50TicksOfAReturn() {
        assertTrue(ArmTimeline.wantsLid(FIRST, START));
        assertTrue(ArmTimeline.wantsLid(FIRST, START + 155));
        assertTrue(ArmTimeline.wantsLid(SECOND, START));
        assertTrue(ArmTimeline.wantsLid(BACK, START));
        assertTrue(ArmTimeline.wantsLid(BACK, START + 49));
        assertFalse(ArmTimeline.wantsLid(BACK, START + 50));
        assertFalse(ArmTimeline.wantsLid(ArmEvent.AT_REST, START));
    }

    @Test
    void theFingersOpenOnTheWayCloseInTheGripAndOpenAtRelease() {
        assertEquals(0, frame(FIRST, START + 55, 0).claw, TOLERANCE);
        assertEquals(20, frame(FIRST, START + 65, 0).claw, TOLERANCE);
        assertEquals(40, frame(FIRST, START + 75, 0).claw, TOLERANCE);
        assertEquals(20, frame(FIRST, START + 95, 0).claw, TOLERANCE);
        assertEquals(20, frame(FIRST, START + 145, 0).claw, TOLERANCE);
        assertEquals(40, frame(FIRST, START + 155, 0).claw, TOLERANCE);
        for (int shape = 0; shape < EggShapes.COUNT; shape++) {
            assertTrue(EggShapes.gripDegrees(shape) < ArmTimeline.CLAW_OPEN);
        }
    }

    /** The two views share a time six times in a second, which is each 3 1/3 ticks. */
    @Test
    void theSameEventGivesTheSameFrameAtAnyFrameRate() {
        ArmFrame slow = new ArmFrame();
        ArmFrame fast = new ArmFrame();
        int slowFrame = 0;
        int fastFrame = 0;
        int shared = 0;
        step(fast, fastFrame, 144);
        while (slowFrame * 20 <= 155 * 30) {
            step(slow, slowFrame, 30);
            while (fastFrame * 30 < slowFrame * 144) {
                fastFrame++;
                step(fast, fastFrame, 144);
            }
            if (fastFrame * 30 == slowFrame * 144) {
                assertEquals(slow.toHandPose(), fast.toHandPose(), "frame " + slowFrame);
                assertEquals(slow.yaw, fast.yaw);
                assertEquals(slow.upper, fast.upper);
                assertEquals(slow.fore, fast.fore);
                shared++;
            }
            slowFrame++;
        }
        assertEquals(47, shared);
    }

    private static void step(ArmFrame view, int frame, int framesPerSecond) {
        int ticks = frame * 20;
        float partialTick = (float) (ticks % framesPerSecond) / framesPerSecond;
        ArmTimeline.pose(FIRST, START + ticks / framesPerSecond, partialTick, view);
    }

    @Test
    void anEventReadInTheMiddleGivesThePoseOfAWatcher() {
        List<ArmEvent> events =
                List.of(
                        FIRST,
                        SECOND,
                        BACK,
                        ArmEvent.AT_REST,
                        FIRST.endingAt(null, 3),
                        turnToNewSpot(EggShapes.ROUND, 1, 1),
                        turnToNewSpot(EggShapes.TALL_3, 2, 3));
        for (ArmEvent event : events) {
            var saved = ArmEvent.CODEC.encodeStart(JsonOps.INSTANCE, event).getOrThrow();
            ArmEvent read = ArmEvent.CODEC.parse(JsonOps.INSTANCE, saved).getOrThrow();
            assertEquals(event, read);
            ArmFrame watcher = new ArmFrame();
            for (int tick = 0; tick <= 120; tick++) {
                ArmTimeline.pose(event, START + tick, 0.25F, watcher);
            }
            ArmFrame late = frame(read, START + 120, 0.25F);
            assertEquals(watcher.toHandPose(), late.toHandPose());
            assertEquals(watcher.yaw, late.yaw);
        }
    }

    @Test
    void aBrokenEventIsRefused() {
        JsonObject saved =
                ArmEvent.CODEC.encodeStart(JsonOps.INSTANCE, FIRST).getOrThrow().getAsJsonObject();
        for (int place : new int[] {-2, 9}) {
            JsonObject broken = saved.deepCopy();
            broken.addProperty("place", place);
            assertTrue(ArmEvent.CODEC.parse(JsonOps.INSTANCE, broken).isError());
        }
        JsonObject noKind = saved.deepCopy();
        noKind.addProperty("kind", "dance");
        assertTrue(ArmEvent.CODEC.parse(JsonOps.INSTANCE, noKind).isError());
        JsonObject noReturn = saved.deepCopy();
        noReturn.addProperty("moved_egg", true);
        assertTrue(ArmEvent.CODEC.parse(JsonOps.INSTANCE, noReturn).isError());
        JsonObject noTurn = saved(turnToNewSpot(EggShapes.ROUND, 1, 1));
        noTurn.addProperty("kind", "return");
        assertTrue(ArmEvent.CODEC.parse(JsonOps.INSTANCE, noTurn).isError());
        JsonObject noDirection = saved.deepCopy();
        noDirection.getAsJsonObject("to").addProperty("dir_y", 0);
        assertTrue(ArmEvent.CODEC.parse(JsonOps.INSTANCE, noDirection).isError());
        for (String angle : new String[] {"grip_degrees", "spin_at_start", "spin_at_end"}) {
            JsonObject noAngle = saved.deepCopy();
            noAngle.addProperty(angle, Float.NaN);
            assertTrue(ArmEvent.CODEC.parse(JsonOps.INSTANCE, noAngle).isError());
        }
        for (int mask : new int[] {-1, 512}) {
            JsonObject noMask = saved.deepCopy();
            noMask.addProperty("turned_mask", mask);
            assertTrue(ArmEvent.CODEC.parse(JsonOps.INSTANCE, noMask).isError());
        }
    }

    /** Only an arm at rest has no egg place (-1) and no chain step (0). */
    @Test
    void anEventIsCheckedByItsKind() {
        assertStep(true, ArmEvent.Kind.REST, -1, 0);
        assertStep(false, ArmEvent.Kind.REST, 4, 0);
        assertStep(false, ArmEvent.Kind.REST, -1, 1);
        for (ArmEvent.Kind kind : new ArmEvent.Kind[] {ArmEvent.Kind.TURN, ArmEvent.Kind.RETURN}) {
            assertStep(true, kind, 0, 1);
            assertStep(true, kind, 8, 9);
            assertStep(false, kind, -1, 1);
            assertStep(false, kind, 9, 1);
            assertStep(false, kind, 4, 0);
            assertStep(false, kind, 4, -1);
        }
        assertThrows(IllegalArgumentException.class, () -> turnWith(Float.NaN, 0));
        assertThrows(IllegalArgumentException.class, () -> turnWith(20, Float.POSITIVE_INFINITY));
    }

    /** Checks the constructor, and that a save with these values gives no exception. */
    private static void assertStep(boolean valid, ArmEvent.Kind kind, int place, int chainStep) {
        JsonObject saved =
                ArmEvent.CODEC.encodeStart(JsonOps.INSTANCE, FIRST).getOrThrow().getAsJsonObject();
        saved.addProperty("kind", kind.name().toLowerCase(Locale.ROOT));
        saved.addProperty("place", place);
        saved.addProperty("chain_step", chainStep);
        String step = kind + " with place " + place + " and chain step " + chainStep;
        assertEquals(valid, ArmEvent.CODEC.parse(JsonOps.INSTANCE, saved).isSuccess(), step);

        Executable make =
                () -> new ArmEvent(kind, place, START, chainStep, HandPose.REST, EGG, 20, 0, 0);
        if (valid) {
            assertDoesNotThrow(make, step);
        } else {
            assertThrows(IllegalArgumentException.class, make, step);
        }
    }

    private static ArmEvent turnWith(float gripDegrees, float spinAtStart) {
        return new ArmEvent(
                ArmEvent.Kind.TURN, 4, START, 1, HandPose.REST, EGG, gripDegrees, spinAtStart, 0);
    }

    @Test
    void aRestEventIsTheRestPose() {
        ArmFrame frame = frame(ArmEvent.AT_REST, START, 0.5F);
        assertEquals(HandPose.REST, frame.toHandPose());
        assertEquals(0, frame.yaw, TOLERANCE);
        assertEquals(90, frame.upper, 0.1);
        assertEquals(0, frame.fore, 0.1);
    }

    @Test
    void aTimeBeforeTheStartCountsAsTheStart() {
        assertEquals(EGG.x(), frame(BACK, START - 1, 0.5F).x);
        assertEquals(EGG.y(), frame(BACK, START - 1, 0.5F).y);
        assertEquals(180, ArmTimeline.eggSpin(SECOND, START - 500, 0), TOLERANCE);
    }

    @Test
    void eachTickHasOnePhase() {
        assertEquals(
                List.of(
                        "LID 20",
                        "SWING 20",
                        "SETTLE 15",
                        "REACH 20",
                        "DOWN 10",
                        "GRIP 10",
                        "TURN 50",
                        "RELEASE 10"),
                phases(FIRST, ArmTimeline.FIRST_TURN_TICKS));
        assertEquals(
                List.of("LIFT 10", "REACH 20", "DOWN 10", "GRIP 10", "TURN 50", "RELEASE 10"),
                phases(SECOND, ArmTimeline.CHAIN_TURN_TICKS));
        assertEquals(
                List.of("LIFT 10", "FOLD 20", "SWING_BACK 20", "SETTLE 15"),
                phases(BACK, ArmTimeline.RETURN_TICKS));
        assertEquals(ArmTimeline.Phase.OVER, ArmTimeline.phaseAt(ArmEvent.AT_REST, START));
        assertEquals(ArmTimeline.Phase.LID, ArmTimeline.phaseAt(FIRST, START - 1));
    }

    /** Returns each phase of a move with its number of ticks. The tick after them is over. */
    private static List<String> phases(ArmEvent event, int ticks) {
        List<String> phases = new ArrayList<>();
        ArmTimeline.Phase phase = ArmTimeline.phaseAt(event, START);
        int began = 0;
        for (int tick = 1; tick <= ticks; tick++) {
            ArmTimeline.Phase next = ArmTimeline.phaseAt(event, START + tick);
            if (next != phase) {
                phases.add(phase + " " + (tick - began));
                phase = next;
                began = tick;
            }
        }
        assertEquals(ArmTimeline.Phase.OVER, phase, "after " + ticks + " ticks");
        return phases;
    }

    /** The server starts the turn earlier by the ticks that the lid has lifted already. */
    @Test
    void aFirstTurnUnderALiftedLidStartsPastTheLidPhase() {
        ArmEvent lifted = firstTurnFrom(START - LidLift.TICKS);
        assertEquals(ArmTimeline.Phase.LID, ArmTimeline.phaseAt(lifted, START - 1));
        assertEquals(ArmTimeline.Phase.SWING, ArmTimeline.phaseAt(lifted, START));
        ArmEvent lifting = firstTurnFrom(START - 8);
        assertEquals(ArmTimeline.Phase.LID, ArmTimeline.phaseAt(lifting, START + 11));
        assertEquals(ArmTimeline.Phase.SWING, ArmTimeline.phaseAt(lifting, START + 12));
    }

    private static ArmEvent firstTurnFrom(long startGameTime) {
        return new ArmEvent(ArmEvent.Kind.TURN, 4, startGameTime, 1, HandPose.REST, EGG, 20, 0, 0);
    }

    @Test
    void aTimeAfterTheEndHoldsTheLastPose() {
        for (int tick : new int[] {155, 156, 100_000}) {
            assertHand(FIRST, tick, 10.5, 26, AXIS_Z, 270, 40);
            assertDirection(FIRST, tick, 0.6, -0.8, 0);
            assertHand(SECOND, tick, 8.5, 25, AXIS_Z + 6, 90, 40);
            assertDirection(SECOND, tick, 0.36, -0.8, 0.48);
            assertHand(BACK, tick, -1.5, 31.5, -12.012_5, 360, 0);
            assertDirection(BACK, tick, 0, 0, -1);
        }
        assertEquals(270, frame(FIRST, START + 155, 0.75F).roll, TOLERANCE);
        assertEquals(90, frame(SECOND, START + 110, 0.75F).roll, TOLERANCE);
        assertEquals(0, frame(BACK, START + 65, 0.75F).yaw, TOLERANCE);
    }

    private static ArmEvent returnFrom(HandPose from) {
        return new ArmEvent(ArmEvent.Kind.RETURN, 4, START, 1, from, EGG, 20, 0, 16);
    }

    private static HandPose withRoll(float roll) {
        return new HandPose(10.5F, 26, AXIS_Z, 0.6F, -0.8F, 0, roll, 20);
    }

    private static ArmFrame frame(ArmEvent event, long gameTime, float partialTick) {
        ArmFrame frame = new ArmFrame();
        ArmTimeline.pose(event, gameTime, partialTick, frame);
        return frame;
    }

    private static void assertHand(
            ArmEvent event, int tick, double x, double y, double z, double roll, double claw) {
        ArmFrame frame = frame(event, START + tick, 0);
        String at = "tick " + tick;
        assertEquals(x, frame.x, TOLERANCE, at);
        assertEquals(y, frame.y, TOLERANCE, at);
        assertEquals(z, frame.z, TOLERANCE, at);
        assertEquals(roll, frame.roll, TOLERANCE, at);
        assertEquals(claw, frame.claw, TOLERANCE, at);
    }

    private static void assertDirection(ArmEvent event, int tick, double x, double y, double z) {
        ArmFrame frame = frame(event, START + tick, 0);
        String at = "tick " + tick;
        assertEquals(x, frame.dirX, TOLERANCE, at);
        assertEquals(y, frame.dirY, TOLERANCE, at);
        assertEquals(z, frame.dirZ, TOLERANCE, at);
    }
}
