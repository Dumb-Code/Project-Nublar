package net.dumbcode.projectnublar.entity.dinosaur.ai.task;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Checks when a round of a drink ends and what the animal drinks in it, with a Dilophosaurus. */
class DrinkRoundsTest {
    /** The game time at which the clip starts to blend in. */
    private static final long START = 1_000;

    private static final int BLEND = 10;
    private static final int CLIP = 80;
    private static final float MAX_THIRST = 23;
    private static final double SECONDS_TO_FULL = 12;

    /** 23 points in 240 ticks. */
    private static final float ROUND_SIP = MAX_THIRST * 80 / 240;

    private static final float DELTA = 1.0E-4F;

    private final DrinkRounds rounds = new DrinkRounds();

    @Test
    void aRoundGivesTheShareOfItsClipTime() {
        rounds.start(START, BLEND + CLIP, CLIP);

        assertFalse(rounds.isRoundEnd(START + BLEND + CLIP - 1));
        assertTrue(rounds.isRoundEnd(START + BLEND + CLIP));
        assertEquals(ROUND_SIP, sipAt(BLEND + CLIP), DELTA);

        // Two rounds of a Brachiosaurus fill its bar of 140 in 41 seconds of clip time.
        rounds.start(START, BLEND + 415, 415);
        assertEquals(140F * 415 / 820, rounds.sip(START + BLEND + 415, 140, 41), DELTA);
    }

    /** Only the first round has the blend, and the third one ends the drink. */
    @Test
    void threeRoundsOfADilophosaurusFillAnEmptyBar() {
        rounds.start(START, BLEND + CLIP, CLIP);

        float bar = 0;
        int endedRounds = 0;
        for (int tick = 0; tick <= BLEND + 3 * CLIP; tick++) {
            if (rounds.isRoundEnd(START + tick)) {
                endedRounds++;
                assertEquals(BLEND + endedRounds * CLIP, tick, "the end of round " + endedRounds);
                assertTrue(bar < MAX_THIRST - 1, "it is full before round " + endedRounds);
                bar += sipAt(tick);
            }
        }

        assertEquals(3, endedRounds);
        assertEquals(23.0F, bar, DELTA);
    }

    @Test
    void aStopInTheMiddleOfARoundGivesTheTicksOfTheClip() {
        rounds.start(START, BLEND + CLIP, CLIP);
        assertEquals(ROUND_SIP / 2, sipAt(BLEND + 40), DELTA);

        rounds.start(START, BLEND + CLIP, CLIP);
        assertEquals(ROUND_SIP, sipAt(BLEND + CLIP), DELTA);
        assertEquals(ROUND_SIP / 2, sipAt(BLEND + CLIP + 40), DELTA, "in the second round");
    }

    @Test
    void aStopInTheBlendGivesNothing() {
        rounds.start(START, BLEND + CLIP, CLIP);
        assertEquals(0, sipAt(BLEND - 1));

        rounds.start(START, BLEND + CLIP, CLIP);
        assertEquals(0, sipAt(BLEND), "the first frame of the clip");
    }

    private float sipAt(int tick) {
        return rounds.sip(START + tick, MAX_THIRST, SECONDS_TO_FULL);
    }
}
