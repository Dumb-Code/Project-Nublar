package net.dumbcode.projectnublar.incubator.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import org.junit.jupiter.api.Test;

/** The lid's move up and down, also when it turns back in the middle. */
class LidLiftTest {
    private static final float TOLERANCE = 0.001F;
    private static final LidLift OPENING = LidLift.DOWN.flipped(true, 100);

    @Test
    void theLidTakesTwentyTicksUpAndTwentyDown() {
        assertTrue(OPENING.up());
        assertEquals(0, OPENING.ticks(100, 0));
        assertEquals(19, OPENING.ticks(119, 0));
        assertTrue(OPENING.moving(119));
        assertEquals(20, OPENING.ticks(120, 0));
        assertFalse(OPENING.moving(120));
        assertEquals(20, OPENING.ticks(500, 0));

        LidLift closing = OPENING.flipped(false, 200);
        assertEquals(20, closing.ticks(200, 0));
        assertEquals(1, closing.ticks(219, 0));
        assertTrue(closing.moving(219));
        assertEquals(0, closing.ticks(220, 0));
        assertFalse(closing.moving(220));
    }

    @Test
    void theHeightIsTheSineEaseOfSixteenPixels() {
        float[] heights = {0, 2.343F, 8, 13.657F, 16};
        for (int i = 0; i < heights.length; i++) {
            assertEquals(heights[i], OPENING.heightPx(100 + 5L * i, 0), TOLERANCE);
        }
    }

    @Test
    void thePartialTickCounts() {
        assertEquals(2.5F, OPENING.ticks(102, 0.5F));
        LidLift closing = OPENING.flipped(false, 200);
        assertEquals(17.5F, closing.ticks(202, 0.5F));
    }

    @Test
    void aFlipInTheMiddleGoesBackFromWhereItIs() {
        LidLift back = OPENING.flipped(false, 108);
        assertFalse(back.up());
        assertEquals(8, back.ticks(108, 0));
        assertEquals(4, back.ticks(112, 0));
        assertEquals(0, back.ticks(116, 0));
        assertEquals(0, back.ticks(300, 0));
        assertTrue(back.moving(115));
        assertFalse(back.moving(116));
    }

    @Test
    void aFlipToTheSameStateReturnsTheSameObject() {
        assertSame(OPENING, OPENING.flipped(true, 108));
        assertSame(LidLift.DOWN, LidLift.DOWN.flipped(false, 108));
    }

    @Test
    void aTimeBeforeTheFlipCountsAsTheFlip() {
        assertEquals(0, OPENING.ticks(99, 0.75F));
        assertEquals(8, OPENING.flipped(false, 108).ticks(90, 0.75F));
    }

    @Test
    void aSettledLidDoesNotMove() {
        LidLift open = LidLift.settled(true);
        assertTrue(open.up());
        assertFalse(open.moving(0));
        assertEquals(16, open.heightPx(0, 0), TOLERANCE);
        assertEquals(16, open.heightPx(5000, 0.5F), TOLERANCE);
        assertFalse(LidLift.DOWN.up());
        assertFalse(LidLift.DOWN.moving(0));
        assertEquals(0, LidLift.DOWN.heightPx(5000, 0.5F), TOLERANCE);
    }

    @Test
    void aCountOutsideZeroToTwentyIsRefused() {
        for (float count : new float[] {-0.5F, 20.5F, 21}) {
            JsonObject saved = new JsonObject();
            saved.addProperty("up", true);
            saved.addProperty("flip_game_time", 100);
            saved.addProperty("ticks_at_flip", 20);
            assertTrue(LidLift.CODEC.parse(JsonOps.INSTANCE, saved).isSuccess());
            saved.addProperty("ticks_at_flip", count);
            assertTrue(LidLift.CODEC.parse(JsonOps.INSTANCE, saved).isError());
            assertThrows(IllegalArgumentException.class, () -> new LidLift(true, 100, count));
        }
        assertThrows(IllegalArgumentException.class, () -> new LidLift(true, 100, Float.NaN));
    }

    @Test
    void theCodecRoundTrips() {
        LidLift lid = new LidLift(true, 4_200_000_000L, 7.5F);
        var encoded = LidLift.CODEC.encodeStart(JsonOps.INSTANCE, lid).getOrThrow();
        assertEquals(lid, LidLift.CODEC.parse(JsonOps.INSTANCE, encoded).getOrThrow());
    }
}
