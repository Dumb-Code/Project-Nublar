package net.dumbcode.projectnublar.sequencer.rule;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** When the leftover slot can take the empty tube or syringe of a finished run. */
class LeftoverRuleTest {

    private static final int MAX_STACK = 64;

    @Test
    void anEmptySlotHasRoom() {
        assertTrue(LeftoverRule.hasRoom(true, false, 0, MAX_STACK));
    }

    @Test
    void theSameItemBelowItsStackLimitHasRoom() {
        assertTrue(LeftoverRule.hasRoom(false, true, 1, MAX_STACK));
        assertTrue(LeftoverRule.hasRoom(false, true, MAX_STACK - 1, MAX_STACK));
    }

    @Test
    void aFullSlotHasNoRoom() {
        assertFalse(LeftoverRule.hasRoom(false, true, MAX_STACK, MAX_STACK));
        assertFalse(LeftoverRule.hasRoom(false, true, 1, 1));
    }

    @Test
    void anotherItemHasNoRoom() {
        assertFalse(LeftoverRule.hasRoom(false, false, 1, MAX_STACK));
    }
}
