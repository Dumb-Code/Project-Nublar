package net.dumbcode.projectnublar.entity.dinosaur.ai.task;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Checks when the bites of a meal fall due and when the meal is over. */
class MealRoundsTest {
    /** The game time at which each meal starts. */
    private static final long START = 1_000;

    /** The blend into the clip. The clip times below are counted from its end. */
    private static final int ENTRY = 10;

    private final MealRounds meal = new MealRounds();

    @Test
    void bitesGoOnAcrossTheRoundsOfALongClip() {
        startClip(150);

        assertEquals(List.of(60L, 120L, 180L, 240L), biteTimes(299));
    }

    @Test
    void bitesGoOnAcrossTheRoundsOfAShortClip() {
        startClip(78);

        assertEquals(List.of(60L, 120L, 180L), biteTimes(239));
    }

    @Test
    void aRoundEndsWithTheClip() {
        for (long roundEnd : new long[] {78, 156, 234}) {
            startClip(78);
            // In the first tick of the round.
            meal.finish(at(roundEnd - 77));

            assertFalse(meal.isOver(at(roundEnd - 1)), "before " + roundEnd);
            assertTrue(meal.isOver(at(roundEnd)), "at " + roundEnd);
        }
    }

    /**
     * A bite falls due at 63, 123, 183, 243 and 303. A stride of 20 has none of these ticks, and
     * one of 7 has only the first. Each brain runs until its first tick at or after tick 310.
     */
    @Test
    void aStrideOf7ThatNeverMeetsTheBitePhaseStillLandsEveryBite() {
        int onEveryTick = bitesOnStride(1);

        assertTrue(onEveryTick >= 5, "only " + onEveryTick + " bites on a stride of 1");
        for (int stride : new int[] {2, 3, 7, 20}) {
            assertEquals(onEveryTick, bitesOnStride(stride), "the bites on a stride of " + stride);
        }
    }

    private int bitesOnStride(int stride) {
        // The blend of 3 ticks: the first frame of the clip comes at tick 3.
        meal.start(START, 3 + 80, 80);
        int bites = 0;
        int tick = 0;
        while (tick < 310) {
            tick += stride;
            bites += meal.bitesDue(START + tick);
        }
        return bites;
    }

    @Test
    void aGapOf130TicksLandsTheTwoBitesThatFellDueAndNotAThird() {
        startClip(150);
        assertEquals(0, meal.bitesDue(at(0)));

        assertEquals(2, meal.bitesDue(at(130)));

        assertEquals(0, meal.bitesDue(at(131)), "the same bites again");
        assertEquals(0, meal.bitesDue(at(179)));
        assertEquals(1, meal.bitesDue(at(180)), "the third bite in its own tick");
    }

    @Test
    void noBiteLandsAfterTheMealStopped() {
        MealRounds goesOn = new MealRounds();
        goesOn.start(START, ENTRY + 150, 150);
        startClip(150);

        meal.stop();

        assertEquals(0, meal.bitesDue(at(130)));
        assertEquals(2, goesOn.bitesDue(at(130)), "a meal that nothing stops");

        goesOn.finish(at(130));
        assertEquals(0, goesOn.bitesDue(at(299)), "after the last piece");
    }

    @Test
    void theRoundEndIsFoundOnALateTick() {
        startClip(78);
        meal.finish(at(60));
        assertFalse(meal.isOver(at(77)));
        assertTrue(meal.isOver(at(83)));

        // The last bite lands late, in the second round: that round plays to its end.
        startClip(78);
        meal.finish(at(130));
        assertFalse(meal.isOver(at(155)));
        assertTrue(meal.isOver(at(160)));
    }

    @Test
    void aModelWithNoClipTakesOneBiteInEachRound() {
        meal.start(START, 60, 60);

        List<Long> bites = new ArrayList<>();
        for (long tick = 0; tick <= 180; tick++) {
            if (meal.bitesDue(START + tick) == 1) {
                bites.add(tick);
            }
        }
        assertEquals(List.of(60L, 120L, 180L), bites);

        meal.finish(START + 180);
        assertFalse(meal.isOver(START + 179));
        assertTrue(meal.isOver(START + 180));
    }

    @Test
    void theEntryBlendHoldsNoBiteAndNoRoundEnd() {
        // A blend that is longer than the time between two bites.
        meal.start(START, 130 + 80, 80);

        for (long tick = 0; tick <= 130; tick++) {
            assertEquals(0, meal.bitesDue(START + tick), "bites at tick " + tick);
        }
        assertEquals(1, meal.bitesDue(START + 130 + 60));

        meal.start(START, 130 + 80, 80);
        meal.finish(START + 130);
        assertFalse(meal.isOver(START + 130 + 79));
        assertTrue(meal.isOver(START + 130 + 80));
    }

    @Test
    void satisfiedAfterTheThirdBiteGivesNoFourth() {
        startClip(150);

        List<Long> bites = new ArrayList<>();
        long clipTime = -ENTRY;
        while (!meal.isOver(at(clipTime)) && clipTime < 1_000) {
            if (meal.bitesDue(at(clipTime)) == 1) {
                bites.add(clipTime);
                if (bites.size() == 3) {
                    meal.finish(at(clipTime));
                }
            }
            clipTime++;
        }

        assertEquals(List.of(60L, 120L, 180L), bites);
        assertEquals(300, clipTime);
    }

    @Test
    void theLastPieceEndsAtTheRoundEnd() {
        startClip(137);

        assertEquals(1, meal.bitesDue(at(60)));
        meal.finish(at(60));

        assertFalse(meal.isOver(at(136)));
        assertTrue(meal.isOver(at(137)));
        assertTrue(meal.isOver(at(138)));
    }

    @Test
    void aFinishInTheLastTickOfARoundEndsTheMealInThatTick() {
        meal.start(START, 60, 60);

        assertEquals(1, meal.bitesDue(START + 60));
        meal.finish(START + 60);

        assertTrue(meal.isOver(START + 60));
    }

    @Test
    void aFinishInTheEntryBlendEndsAtTheEndOfTheFirstRound() {
        startClip(150);

        meal.finish(START + 4);

        assertFalse(meal.isOver(START + 159));
        assertTrue(meal.isOver(START + 160));
        assertEquals(0, meal.bitesDue(at(60)));
    }

    @Test
    void aFinishNeedsNoQuestionBeforeIt() {
        startClip(150);

        meal.finish(START + 200);

        assertFalse(meal.isOver(START + 309));
        assertTrue(meal.isOver(START + 310));
    }

    @Test
    void aFinishOfAClockThatNeverStartedChangesNothing() {
        meal.finish(START);

        assertTrue(meal.isOver(START));
        assertEquals(0, meal.bitesDue(START + 1));
    }

    @Test
    void aSecondFinishDoesNotMoveTheEnd() {
        startClip(80);
        assertEquals(1, meal.bitesDue(at(60)));
        meal.finish(at(60));

        assertTrue(meal.isOver(at(81)));
        meal.finish(at(81));

        assertTrue(meal.isOver(at(81)));
    }

    @Test
    void aStopEndsTheMealInItsTick() {
        startClip(150);
        assertFalse(meal.isOver(at(30)));

        meal.stop();

        assertTrue(meal.isOver(at(30)));
        assertEquals(0, meal.bitesDue(at(60)));
        meal.finish(at(31));
        assertTrue(meal.isOver(at(31)));
    }

    @Test
    void aStoppedClockStartsANewMeal() {
        assertTrue(meal.isOver(START));
        startClip(150);
        meal.stop();

        startClip(72);

        assertFalse(meal.isOver(at(0)));
        assertEquals(List.of(60L, 120L), biteTimes(150));
    }

    @Test
    void lengthsThatGiveNoRoundAreRefused() {
        assertThrows(IllegalArgumentException.class, () -> meal.start(START, 10, 0));
        assertThrows(IllegalArgumentException.class, () -> meal.start(START, 79, 80));
    }

    private void startClip(int clipTicks) {
        meal.start(START, ENTRY + clipTicks, clipTicks);
    }

    private static long at(long clipTime) {
        return START + ENTRY + clipTime;
    }

    /** Asks in every tick from the start of the meal and returns the clip time of each bite. */
    private List<Long> biteTimes(long lastClipTime) {
        List<Long> times = new ArrayList<>();
        for (long clipTime = -ENTRY; clipTime <= lastClipTime; clipTime++) {
            for (int due = meal.bitesDue(at(clipTime)); due > 0; due--) {
                times.add(clipTime);
            }
        }
        return times;
    }
}
