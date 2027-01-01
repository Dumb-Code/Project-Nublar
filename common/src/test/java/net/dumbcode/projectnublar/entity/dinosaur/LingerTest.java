package net.dumbcode.projectnublar.entity.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.util.RandomSource;
import org.junit.jupiter.api.Test;

/** Checks when an animal with no herd may stroll: after its pause, and after each stay. */
class LingerTest {
    private static final long SEED = 7;

    private final Linger linger = new Linger();
    private final RandomSource random = RandomSource.create(SEED);

    @Test
    void theFirstAskAfterAStrollStartsOnePause() {
        int shortest = Integer.MAX_VALUE;
        int longest = 0;
        for (long seed = 0; seed < 1000; seed++) {
            int pause = pauseOf(seed);
            Linger ofSeed = new Linger();
            RandomSource dice = RandomSource.create(seed);
            assertFalse(ofSeed.mayStroll(1000, dice), "the first ask, seed " + seed);
            assertFalse(ofSeed.mayStroll(1000 + pause - 1, dice), "one tick early, seed " + seed);
            assertTrue(ofSeed.mayStroll(1000 + pause, dice), "the end of the pause, seed " + seed);
            shortest = Math.min(shortest, pause);
            longest = Math.max(longest, pause);
        }
        assertTrue(shortest >= 200 && shortest < 210, "the shortest pause: " + shortest);
        assertTrue(longest <= 600 && longest > 590, "the longest pause: " + longest);
    }

    @Test
    void thePauseIsDrawnOnce() {
        for (int ask = 0; ask < 1000; ask++) {
            assertFalse(linger.mayStroll(ask % 200, random), "ask " + ask);
        }

        RandomSource afterOneDraw = RandomSource.create(SEED);
        draw(afterOneDraw);
        assertEquals(afterOneDraw.nextLong(), random.nextLong());
    }

    @Test
    void afterAYesTheNextAskDrawsANewPause() {
        RandomSource same = RandomSource.create(SEED);
        int first = draw(same);
        int second = draw(same);

        assertFalse(linger.mayStroll(0, random));
        assertTrue(linger.mayStroll(first, random));
        int walked = first + 50;
        assertFalse(linger.mayStroll(walked, random), "the ask after the stroll");
        assertFalse(linger.mayStroll(walked + second - 1, random));
        assertTrue(linger.mayStroll(walked + second, random));
    }

    /** About a third of the strolls on flat ground find no place to go to. */
    @Test
    void aStrollThatFoundNoPlaceTriesAgainInTheNextTick() {
        assertFalse(linger.mayStroll(0, random));
        for (int tick = 600; tick < 610; tick++) {
            assertTrue(linger.mayStroll(tick, random), "tick " + tick);
        }

        assertFalse(linger.mayStroll(611, random), "it walked in tick 610");
    }

    @Test
    void aStayAndAPauseGiveTheLongerOfTheTwo() {
        linger.stayFor(0, 900);
        assertFalse(linger.mayStroll(0, random));
        assertFalse(linger.mayStroll(600, random), "the pause is over, the stay is not");
        assertFalse(linger.mayStroll(899, random));
        assertTrue(linger.mayStroll(900, random));

        Linger shortStay = new Linger();
        shortStay.stayFor(0, 100);
        assertFalse(shortStay.mayStroll(0, RandomSource.create(SEED)));
        assertFalse(shortStay.mayStroll(100, random), "the stay is over, the pause is not");
        assertTrue(shortStay.mayStroll(pauseOf(SEED), random));
    }

    @Test
    void aShorterSecondStayDoesNotCutALongerOne() {
        linger.stayFor(0, 900);
        linger.stayFor(10, 100);

        assertFalse(linger.mayStroll(0, random));
        assertFalse(linger.mayStroll(899, random));
        assertTrue(linger.mayStroll(900, random));
    }

    /** The stroll was over before its first step. The pause of the one after it is as ever. */
    @Test
    void aSkippedPauseIsForOneStrollOnly() {
        linger.skipPause();
        assertTrue(linger.mayStroll(5, random), "the ask after the stroll that led nowhere");

        int walked = 50;
        int pause = pauseOf(SEED);
        assertFalse(linger.mayStroll(walked, random), "the ask after the next stroll");
        assertFalse(linger.mayStroll(walked + pause - 1, random));
        assertTrue(linger.mayStroll(walked + pause, random));
    }

    @Test
    void aStayGoesOnWhenThePauseIsSkipped() {
        linger.stayFor(0, 100);
        linger.skipPause();

        assertFalse(linger.mayStroll(99, random));
        assertTrue(linger.mayStroll(100, random));
    }

    /** The first pause that an animal with this random source draws, in ticks. */
    private static int pauseOf(long seed) {
        return draw(RandomSource.create(seed));
    }

    private static int draw(RandomSource random) {
        return random.nextIntBetweenInclusive(200, 600);
    }
}
