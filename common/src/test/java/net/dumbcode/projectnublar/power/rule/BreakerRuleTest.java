package net.dumbcode.projectnublar.power.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.dumbcode.projectnublar.power.rule.BreakerRule.Click;
import net.dumbcode.projectnublar.power.rule.BreakerRule.State;
import org.junit.jupiter.api.Test;

/** Clicks on the pump, including a clear followed by a fresh start. */
class BreakerRuleTest {
    @Test
    void aClickStartsAnOffGenerator() {
        assertEquals(State.OFF, BreakerRule.state(true, false, false));
        assertEquals(Click.START, BreakerRule.onClick(State.OFF, 15));
        assertEquals(Click.START, BreakerRule.onClick(State.OFF, Long.MAX_VALUE));
    }

    @Test
    void aClickWhileStartingDoesNothing() {
        assertEquals(State.STARTING, BreakerRule.state(true, true, false));
        assertEquals(Click.NONE, BreakerRule.onClick(State.STARTING, 0));
        assertEquals(Click.NONE, BreakerRule.onClick(State.STARTING, 62));
        assertEquals(Click.NONE, BreakerRule.onClick(State.STARTING, 63));
    }

    @Test
    void theEngineStartsAtTick63AndNotAt62() {
        assertEquals(63, BreakerRule.ENGINE_START_TICKS);
        assertFalse(BreakerRule.engineStarts(62));
        assertTrue(BreakerRule.engineStarts(63));
        assertTrue(BreakerRule.engineStarts(400));
    }

    @Test
    void aClickSwitchesARunningGeneratorOff() {
        assertEquals(State.ON, BreakerRule.state(false, false, false));
        assertEquals(Click.STOP, BreakerRule.onClick(State.ON, 63));
        assertEquals(Click.STOP, BreakerRule.onClick(State.ON, 200));
    }

    @Test
    void aClickAfterATripGivesOffAndTheNextStarts() {
        assertEquals(Click.CLEAR_TRIP, BreakerRule.onClick(State.TRIPPED, 0));
        assertEquals(Click.CLEAR_TRIP, BreakerRule.onClick(State.TRIPPED, 100));
        assertEquals(Click.START, BreakerRule.onClick(State.OFF, 15));
    }

    @Test
    void aClickInTheOffStrokeDoesNothing() {
        assertEquals(15, BreakerRule.STROKE_TICKS);
        assertEquals(Click.NONE, BreakerRule.onClick(State.OFF, 0));
        assertEquals(Click.NONE, BreakerRule.onClick(State.OFF, 14));
    }

    @Test
    void trippedWinsOverStartingAndTheSwitch() {
        assertEquals(State.TRIPPED, BreakerRule.state(false, false, true));
        assertEquals(State.TRIPPED, BreakerRule.state(true, true, true));
        assertEquals(State.TRIPPED, BreakerRule.state(false, true, true));
        assertEquals(State.TRIPPED, BreakerRule.state(true, false, true));
        assertEquals(State.STARTING, BreakerRule.state(false, true, false));
    }
}
