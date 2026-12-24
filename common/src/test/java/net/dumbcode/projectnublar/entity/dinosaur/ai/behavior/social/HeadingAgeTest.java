package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Random;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * No member of a herd walks by an old heading, and none stands long for a new one. The tests run the
 * rule and the budget of the herd in a loop of their own. That the steering asks the rule is held by
 * the scale scene of 20 animals ({@code HerdScaleGameTests}).
 */
class HeadingAgeTest {
    private static final int TICKS = 4_000;
    private static final int HALT_EVERY_TICKS = 50;
    private static final int HALT_TICKS = 10;

    /**
     * The whole herd stops every 50 ticks and goes on in one tick, and between that single members
     * wait at random. So more members want an evaluation than a tick has.
     *
     * @param members the members of the herd
     * @param bands the bands of the herd: up to 24 animals in one, else 12 in each; the last case is
     *     one band of 50, as a data pack can have it
     * @param oldest the oldest heading by which a member may walk, in ticks
     * @param longestStand the most ticks in a row that a member stands for its evaluation
     */
    @ParameterizedTest
    @CsvSource({
        "12, 1, 3, 1",
        "20, 1, 3, 1",
        "24, 1, 3, 2",
        "50, 5, 3, 0",
        "100, 9, 3, 1",
        "50, 1, 5, 4"
    })
    void aMemberThatWaitedStandsUntilItHasANewHeading(
            int members, int bands, int oldest, int longestStand) {
        Herd herd = new Herd(members, bands, oldest);
        Random random = new Random(29);
        long[] waitsUntil = new long[members];
        for (long now = 1; now <= TICKS; now++) {
            for (int i = 0; i < members; i++) {
                if (now % HALT_EVERY_TICKS < HALT_TICKS || now < waitsUntil[i]) {
                    herd.waits(i);
                    continue;
                }
                herd.goesOn(i, now);
                if (random.nextInt(20) == 0) {
                    waitsUntil[i] = now + 1 + random.nextInt(24);
                }
            }
        }
        assertEquals(longestStand, herd.longestStand, "the longest stand, in ticks");
    }

    /** With a limit of 3 ticks each member of such a band would stand in one tick of five. */
    @Test
    void aBandOfFiftyThatWalksOnNeverStandsForAHeading() {
        Herd herd = new Herd(50, 1, 5);
        for (long now = 1; now <= TICKS; now++) {
            for (int i = 0; i < 50; i++) {
                herd.goesOn(i, now);
            }
        }
        assertEquals(0, herd.longestStand, "the longest stand, in ticks");
    }

    @Test
    void aHeadingOfThreeTicksIsStillGoodAndInALargeBandOneAsOldAsItsCadence() {
        assertFalse(HerdSteering.isTooOld(3, 2));
        assertTrue(HerdSteering.isTooOld(4, 2));
        assertFalse(HerdSteering.isTooOld(5, 5));
        assertTrue(HerdSteering.isTooOld(6, 5));
    }

    /** The members ask in the same order in each tick, as animals tick. */
    private static final class Herd {
        private final DinoGroup group;
        private final int bands;
        private final int cadence;
        private final int oldest;
        private final long[] evaluatedAt;
        private final int[] stands;
        private int longestStand;

        Herd(int members, int bands, int oldest) {
            this.group = new DinoGroup(members);
            this.bands = bands;
            this.cadence = HerdSteering.cadence(Math.ceilDiv(members, bands));
            this.oldest = oldest;
            this.evaluatedAt = new long[members];
            this.stands = new int[members];
            for (int i = 0; i < members; i++) {
                // As the steering does: the first evaluations are spread over the cadence.
                this.evaluatedAt[i] = 1 - this.cadence + i % this.cadence;
            }
        }

        void waits(int member) {
            this.stands[member] = 0;
        }

        void goesOn(int member, long now) {
            boolean isDue = now - this.evaluatedAt[member] >= this.cadence;
            if (isDue && this.group.tryEvaluate(now, this.bands)) {
                this.evaluatedAt[member] = now;
            }
            long age = now - this.evaluatedAt[member];
            boolean walks = !HerdSteering.isTooOld(age, this.cadence);
            assertTrue(!walks || age <= this.oldest, "it walks by a heading of " + age + " ticks");
            this.stands[member] = walks ? 0 : this.stands[member] + 1;
            this.longestStand = Math.max(this.longestStand, this.stands[member]);
        }
    }
}
