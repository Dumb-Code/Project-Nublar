package net.dumbcode.projectnublar.power.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** What a slot or a store shows to a replay of the time away. */
class SlotCreditTest {

    @Test
    void threeFossilsThenSixtyOneMoreKeepThree() {
        assertEquals(3, SlotCredit.kept(true, 3, 64));
        assertEquals(61, SlotCredit.parked(true, 64, 3));
    }

    @Test
    void fewerThanAtFirstKeepWhatIsThere() {
        assertEquals(1, SlotCredit.kept(true, 3, 1));
        assertEquals(0, SlotCredit.parked(true, 1, 1));
    }

    @Test
    void anotherItemKeepsNothing() {
        assertEquals(0, SlotCredit.kept(false, 3, 64));
        assertEquals(64, SlotCredit.parked(false, 64, 0));
    }

    @Test
    void anOutputThatWasEmptiedShowsItsFirstCount() {
        assertEquals(12, SlotCredit.shownAbove(12, 0));
    }

    @Test
    void anOutputThatNobodyTouchedShowsNothingAbove() {
        assertEquals(0, SlotCredit.shownAbove(12, 12));
    }

    @Test
    void theReplaySeesTheSmallerAmount() {
        assertEquals(250, SlotCredit.amount(250, 1_000));
        assertEquals(250, SlotCredit.amount(1_000, 250));
    }
}
