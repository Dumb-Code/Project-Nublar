package net.dumbcode.projectnublar.client.sequencer.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.dumbcode.projectnublar.block.entity.SequencerMachine;
import org.junit.jupiter.api.Test;

/**
 * The input that the Sequence tab asks for next (D305): only one slot glows, or none. The drive
 * slot with no drive; else the input slot with no sample; else the leftover slot while the run
 * waits for room. The status chip follows the same choice.
 */
class NextInputTest {

    @Test
    void withNoDriveTheDriveSlotIsNext() {
        assertEquals(
                SequencerMachine.SLOT_STORAGE, SequenceTabRules.nextInput(false, false, false));
        assertEquals(SequencerMachine.SLOT_STORAGE, SequenceTabRules.nextInput(false, true, true));
    }

    @Test
    void withADriveAndNoSampleTheInputSlotIsNext() {
        assertEquals(
                SequencerMachine.SLOT_DNA_INPUT, SequenceTabRules.nextInput(true, false, false));
        assertEquals(
                SequencerMachine.SLOT_DNA_INPUT, SequenceTabRules.nextInput(true, false, true));
    }

    @Test
    void aRunThatWaitsForRoomAsksForTheLeftoverSlot() {
        assertEquals(
                SequencerMachine.SLOT_EMPTY_VIAL_OUTPUT,
                SequenceTabRules.nextInput(true, true, true));
    }

    @Test
    void aRunningSequencerNeedsNoInput() {
        assertEquals(SequenceTabRules.NONE, SequenceTabRules.nextInput(true, true, false));
    }

    @Test
    void exactlyOneSlotOrNoneIsChosenInEveryCase() {
        for (int bits = 0; bits < 8; bits++) {
            int next =
                    SequenceTabRules.nextInput((bits & 1) != 0, (bits & 2) != 0, (bits & 4) != 0);
            boolean oneSlot =
                    next == SequencerMachine.SLOT_STORAGE
                            || next == SequencerMachine.SLOT_DNA_INPUT
                            || next == SequencerMachine.SLOT_EMPTY_VIAL_OUTPUT;
            assertTrue(oneSlot || next == SequenceTabRules.NONE, "case " + bits);
        }
    }

    @Test
    void theChipFollowsTheNextInput() {
        assertEquals(
                SequenceTabRules.Chip.INSERT_DRIVE,
                SequenceTabRules.chip(SequencerMachine.SLOT_STORAGE, false, false));
        assertEquals(
                SequenceTabRules.Chip.INSERT_SAMPLE,
                SequenceTabRules.chip(SequencerMachine.SLOT_DNA_INPUT, false, false));
        assertEquals(
                SequenceTabRules.Chip.COLLECT_LEFTOVER,
                SequenceTabRules.chip(SequencerMachine.SLOT_EMPTY_VIAL_OUTPUT, true, true));
    }

    @Test
    void aFinishedRunShowsDoneUntilTheNextSampleGoesIn() {
        assertEquals(
                SequenceTabRules.Chip.DONE,
                SequenceTabRules.chip(SequencerMachine.SLOT_DNA_INPUT, true, false));
    }

    @Test
    void aRunShowsItsProgressOrItsFault() {
        assertEquals(
                SequenceTabRules.Chip.SEQUENCING,
                SequenceTabRules.chip(SequenceTabRules.NONE, false, false));
        assertEquals(
                SequenceTabRules.Chip.FAULT,
                SequenceTabRules.chip(SequenceTabRules.NONE, true, true));
    }
}
