package net.dumbcode.projectnublar.printer.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.serialization.JsonOps;
import org.junit.jupiter.api.Test;

/** The ten ticks of a pose change, including a change of direction. */
class BlendTest {
    private static final float TOLERANCE = 1.0E-6F;
    private static final Blend START = Blend.REST.flipped(true, 100, 0);

    @Test
    void aBlendTakesTenTicksToItsTarget() {
        assertTrue(START.active());
        assertTrue(START.moving(100));
        assertEquals(0.5F, START.value(1, 105, 0));
        assertTrue(START.moving(109));
        assertEquals(1, START.value(1, 110, 0));
        assertFalse(START.moving(110));
        assertEquals(1, START.value(1, 150, 0));
    }

    @Test
    void thePartialTickCounts() {
        assertEquals(0.25F, START.value(1, 102, 0.5F));
    }

    @Test
    void aFlipInTheMiddleTakesTenTicksFromTheValueOfThatMoment() {
        Blend back = START.flipped(false, 104, START.value(1, 104, 0));
        assertFalse(back.active());
        assertEquals(0.4F, back.value(0, 104, 0));
        assertEquals(0.2F, back.value(0, 109, 0));
        assertTrue(back.moving(113));
        assertEquals(0, back.value(0, 114, 0));
        assertFalse(back.moving(114));
    }

    @Test
    void aMovingTargetGivesNoJump() {
        float first = START.value(0.1F, 105, 0);
        float next = START.value(0.2F, 106, 0);
        assertEquals(0.05F, first, TOLERANCE);
        assertEquals(0.12F, next, TOLERANCE);
        assertTrue(Math.abs(next - first) < 0.11F);
    }

    @Test
    void aFlipToTheSameStateReturnsTheSameObject() {
        assertSame(START, START.flipped(true, 104, 0.4F));
    }

    @Test
    void aRestartKeepsTheStateAndStartsFromTheGivenValue() {
        Blend restarted = START.restarted(true, 200, 0.5F);
        assertTrue(restarted.active());
        assertEquals(0.5F, restarted.value(0.1F, 200, 0));
        assertEquals(0.3F, restarted.value(0.1F, 205, 0), TOLERANCE);
        assertEquals(0.1F, restarted.value(0.1F, 210, 0), TOLERANCE);
    }

    @Test
    void aTimeBeforeTheFlipCountsAsTheFlip() {
        assertEquals(0, START.value(1, 99, 0.75F));
        assertFalse(START.moving(99));
    }

    @Test
    void aSettledBlendIsAtItsTargetAndDoesNotMove() {
        Blend settled = Blend.settled(true, 0.25F);
        assertTrue(settled.active());
        assertFalse(settled.moving(0));
        assertEquals(0.25F, settled.value(0.25F, 0, 0));
        assertEquals(0.5F, settled.value(0.5F, 1, 0));
        assertFalse(Blend.REST.active());
        assertFalse(Blend.REST.moving(0));
        assertEquals(0, Blend.REST.value(0, 0, 0));
    }

    @Test
    void theCodecRoundTrips() {
        Blend blend = new Blend(true, 4_200_000_000L, 0.4F);
        var encoded = Blend.CODEC.encodeStart(JsonOps.INSTANCE, blend).getOrThrow();
        assertEquals(blend, Blend.CODEC.parse(JsonOps.INSTANCE, encoded).getOrThrow());
    }
}
