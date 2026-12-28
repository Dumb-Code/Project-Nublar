package net.dumbcode.projectnublar.entity.dinosaur.ai.task;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.function.LongPredicate;

/** Checks in which ticks a meal takes its bites, ends its rounds and is over. */
class MealRoundsTest {
    /** The game time at which each meal starts. */
    private static final long START = 1_000;

    /** The blend into the clip. The clip times below are counted from its end. */
    private static final int ENTRY = 10;

    private final MealRounds meal = new MealRounds();

    @Test
    void bitesGoOnAcrossTheRoundsOfALongClip() {
        startClip(150);

        assertEquals(List.of(60L, 120L, 180L, 240L), clipTimes(299, meal::isBiteDue));
    }

    @Test
    void bitesGoOnAcrossTheRoundsOfAShortClip() {
        startClip(78);

        assertEquals(List.of(60L, 120L, 180L), clipTimes(239, meal::isBiteDue));
    }

    @Test
    void aRoundEndsWithTheClip() {
        startClip(78);

        assertEquals(List.of(78L, 156L, 234L), clipTimes(239, meal::isRoundEnd));
    }

    @Test
    void aModelWithNoClipTakesOneBiteInEachRound() {
        meal.start(START, 60, 60);

        List<Long> bites = new ArrayList<>();
        List<Long> roundEnds = new ArrayList<>();
        for (long tick = 0; tick <= 200; tick++) {
            if (meal.isBiteDue(START + tick)) {
                bites.add(tick);
            }
            if (meal.isRoundEnd(START + tick)) {
                roundEnds.add(tick);
            }
        }

        assertEquals(List.of(60L, 120L, 180L), bites);
        assertEquals(bites, roundEnds);
    }

    @Test
    void theEntryBlendHoldsNoBiteAndNoRoundEnd() {
        // A blend that is longer than the time between two bites.
        meal.start(START, 130 + 80, 80);

        for (long tick = 0; tick <= 130; tick++) {
            assertFalse(meal.isBiteDue(START + tick), "bite at tick " + tick);
            assertFalse(meal.isRoundEnd(START + tick), "round end at tick " + tick);
        }
        assertTrue(meal.isBiteDue(START + 130 + 60));
        assertTrue(meal.isRoundEnd(START + 130 + 80));
    }

    @Test
    void satisfiedAfterTheThirdBiteGivesNoFourth() {
        startClip(150);

        List<Long> bites = new ArrayList<>();
        long clipTime = -ENTRY;
        while (!meal.isOver(at(clipTime)) && clipTime < 1_000) {
            if (meal.isBiteDue(at(clipTime))) {
                bites.add(clipTime);
                if (bites.size() == 3) {
                    meal.finish(at(clipTime));
                }
            }
            clipTime++;
        }

        assertEquals(List.of(60L, 120L, 180L), bites);
        assertEquals(300, clipTime);
        assertTrue(meal.isRoundEnd(at(300)));
    }

    @Test
    void theLastPieceEndsAtTheRoundEnd() {
        startClip(137);

        assertTrue(meal.isBiteDue(at(60)));
        meal.finish(at(60));

        assertFalse(meal.isOver(at(136)));
        assertTrue(meal.isRoundEnd(at(137)));
        assertTrue(meal.isOver(at(137)));
        assertTrue(meal.isOver(at(138)));
        assertFalse(meal.isRoundEnd(at(274)));
    }

    @Test
    void aFinishInTheLastTickOfARoundEndsTheMealInThatTick() {
        meal.start(START, 60, 60);

        assertTrue(meal.isBiteDue(START + 60));
        meal.finish(START + 60);

        assertTrue(meal.isRoundEnd(START + 60));
        assertTrue(meal.isOver(START + 60));
    }

    @Test
    void aFinishInTheEntryBlendEndsAtTheEndOfTheFirstRound() {
        startClip(150);

        meal.finish(START + 4);

        assertFalse(meal.isOver(START + 159));
        assertTrue(meal.isOver(START + 160));
        assertFalse(meal.isBiteDue(at(60)));
    }

    @Test
    void aFinishNeedsNoQuestionBeforeIt() {
        startClip(150);

        meal.finish(START + 200);

        assertFalse(meal.isOver(START + 309));
        assertTrue(meal.isRoundEnd(START + 310));
        assertTrue(meal.isOver(START + 310));
    }

    @Test
    void aFinishOfAClockThatNeverStartedChangesNothing() {
        meal.finish(START);

        assertTrue(meal.isOver(START));
        assertFalse(meal.isRoundEnd(START + 1));
    }

    @Test
    void aSecondFinishDoesNotMoveTheEnd() {
        startClip(80);
        assertTrue(meal.isBiteDue(at(60)));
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
        assertFalse(meal.isBiteDue(at(60)));
        assertFalse(meal.isRoundEnd(at(150)));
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
        assertEquals(List.of(60L, 120L), clipTimes(150, meal::isBiteDue));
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

    /** Asks in every tick from the start of the meal and returns the clip times of each yes. */
    private static List<Long> clipTimes(long lastClipTime, LongPredicate question) {
        List<Long> times = new ArrayList<>();
        for (long clipTime = -ENTRY; clipTime <= lastClipTime; clipTime++) {
            if (question.test(at(clipTime))) {
                times.add(clipTime);
            }
        }
        return times;
    }
}
