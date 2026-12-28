package net.dumbcode.projectnublar.entity.dinosaur.animation;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OneShotStateTest {

    @Test
    void countdownEndsAfterTheGivenTicks() {
        OneShotState state = new OneShotState();
        assertTrue(state.start(OneShotAction.STARTLED, 3));
        assertSame(OneShotAction.STARTLED, state.current());
        assertFalse(state.tick());
        assertFalse(state.tick());
        assertTrue(state.tick(), "ends on the third tick");
        assertSame(OneShotAction.NONE, state.current());
        assertFalse(state.tick(), "nothing left to end");
    }

    @Test
    void zeroTicksOrNoneDoNotStart() {
        OneShotState state = new OneShotState();
        assertFalse(state.start(OneShotAction.STARTLED, 0));
        assertFalse(state.start(OneShotAction.NONE, 10));
        assertSame(OneShotAction.NONE, state.current());
    }

    @Test
    void anActionThatPlaysDoesNotRestart() {
        OneShotState state = new OneShotState();
        assertTrue(state.start(OneShotAction.STARTLED, 2));
        assertFalse(state.start(OneShotAction.STARTLED, 50));
        assertFalse(state.tick());
        assertTrue(state.tick(), "the time of the first start counts");
    }

    @Test
    void clearEndsAtOnce() {
        OneShotState state = new OneShotState();
        state.start(OneShotAction.STARTLED, 50);
        state.clear();
        assertSame(OneShotAction.NONE, state.current());
        assertTrue(state.start(OneShotAction.STARTLED, 50));
    }

    @Test
    void lengthComesFromTheFileOrTheFallback() {
        assertEquals(74, OneShotAction.STARTLED.lengthTicks(74), "the time of the clip alone");
        assertEquals(0, OneShotAction.STARTLED.lengthTicks(AnimationChoice.LENGTH_NOT_DEFINED), "a species without the clip");
        assertEquals(OneShotAction.STARTLED_FALLBACK_TICKS, OneShotAction.STARTLED.lengthTicks(AnimationChoice.LENGTH_UNKNOWN));
        assertEquals(0, OneShotAction.NONE.lengthTicks(AnimationChoice.LENGTH_UNKNOWN));
    }

    @Test
    void idsRoundTrip() {
        for (OneShotAction action : OneShotAction.values()) {
            assertSame(action, OneShotAction.byId(action.id()));
        }
        assertSame(OneShotAction.NONE, OneShotAction.byId((byte) 99), "an unknown id is no action");
    }
}
