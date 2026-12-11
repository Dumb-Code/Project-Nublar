package net.dumbcode.projectnublar.client.sequencer.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.dumbcode.projectnublar.block.entity.SequencerMachine;
import net.dumbcode.projectnublar.client.sequencer.screen.SequenceTabRules.Chip;
import net.dumbcode.projectnublar.client.sequencer.screen.SequenceTabRules.Sample;
import net.dumbcode.projectnublar.machine.rule.MachineIssue;
import org.junit.jupiter.api.Test;

/**
 * The input that the Sequence tab asks for next (D305): only one slot glows, or none. The drive
 * slot with no drive; else the input slot with no sample, or with one that gives the drive nothing;
 * else the leftover slot while the run waits for room. The status chip follows the same choice.
 */
class NextInputTest {

    @Test
    void withNoDriveTheDriveSlotIsNext() {
        assertEquals(
                SequencerMachine.SLOT_STORAGE,
                SequenceTabRules.nextInput(false, Sample.MISSING, false));
        assertEquals(
                SequencerMachine.SLOT_STORAGE,
                SequenceTabRules.nextInput(false, Sample.USABLE, true));
    }

    @Test
    void withADriveAndNoSampleTheInputSlotIsNext() {
        assertEquals(
                SequencerMachine.SLOT_DNA_INPUT,
                SequenceTabRules.nextInput(true, Sample.MISSING, false));
        assertEquals(
                SequencerMachine.SLOT_DNA_INPUT,
                SequenceTabRules.nextInput(true, Sample.MISSING, true));
    }

    @Test
    void aSampleWhoseEntryIsFullMustLeaveTheInputSlot() {
        int next = SequenceTabRules.nextInput(true, Sample.FULL, false);

        assertEquals(SequencerMachine.SLOT_DNA_INPUT, next);
        assertEquals(Chip.SAMPLE_FULL, SequenceTabRules.chip(next, Sample.FULL, false, false));
        assertEquals(
                Chip.SAMPLE_FULL,
                SequenceTabRules.chip(next, Sample.FULL, true, true),
                "also with a leftover item and a fault");
        assertEquals(Chip.SAMPLE_FULL, SequenceTabRules.isolatedViewChip(Chip.SAMPLE_FULL));
    }

    @Test
    void aRunThatWaitsForRoomAsksForTheLeftoverSlot() {
        assertEquals(
                SequencerMachine.SLOT_EMPTY_VIAL_OUTPUT,
                SequenceTabRules.nextInput(true, Sample.USABLE, true));
    }

    @Test
    void aRunningSequencerNeedsNoInput() {
        assertEquals(SequenceTabRules.NONE, SequenceTabRules.nextInput(true, Sample.USABLE, false));
    }

    @Test
    void exactlyOneSlotOrNoneIsChosenInEveryCase() {
        for (Sample sample : Sample.values()) {
            for (int bits = 0; bits < 4; bits++) {
                int next = SequenceTabRules.nextInput((bits & 1) != 0, sample, (bits & 2) != 0);
                boolean oneSlot =
                        next == SequencerMachine.SLOT_STORAGE
                                || next == SequencerMachine.SLOT_DNA_INPUT
                                || next == SequencerMachine.SLOT_EMPTY_VIAL_OUTPUT;
                assertTrue(oneSlot || next == SequenceTabRules.NONE, "case " + sample + " " + bits);
            }
        }
    }

    @Test
    void theChipFollowsTheNextInput() {
        assertEquals(
                Chip.INSERT_DRIVE,
                SequenceTabRules.chip(SequencerMachine.SLOT_STORAGE, Sample.MISSING, false, false));
        assertEquals(
                Chip.INSERT_SAMPLE,
                SequenceTabRules.chip(
                        SequencerMachine.SLOT_DNA_INPUT, Sample.MISSING, false, false));
        assertEquals(
                Chip.COLLECT_LEFTOVER,
                SequenceTabRules.chip(
                        SequencerMachine.SLOT_EMPTY_VIAL_OUTPUT, Sample.USABLE, true, false));
    }

    @Test
    void aFullOutputShowsOutputFullOnTheRedChip() {
        int issues = MachineIssue.maskOf(MachineIssue.OUTPUT_FULL);
        int next = SequenceTabRules.nextInput(true, Sample.USABLE, true);
        assertEquals(SequencerMachine.SLOT_EMPTY_VIAL_OUTPUT, next);
        assertEquals(Chip.FAULT, SequenceTabRules.chip(next, Sample.USABLE, true, issues != 0));
        assertEquals(MachineIssue.OUTPUT_FULL, MachineIssue.top(issues));
        assertSame(SequencerWidgetLooks.CHIP_FAULT, SequencerWidgetLooks.faultChip(issues));
    }

    @Test
    void noPowerWithAFullOutputShowsNoPowerOnTheRedChip() {
        int issues = MachineIssue.maskOf(MachineIssue.OUTPUT_FULL, MachineIssue.NO_POWER);
        int next = SequenceTabRules.nextInput(true, Sample.USABLE, true);
        assertEquals(Chip.FAULT, SequenceTabRules.chip(next, Sample.USABLE, true, issues != 0));
        assertEquals(MachineIssue.NO_POWER, MachineIssue.top(issues));
        assertSame(SequencerWidgetLooks.CHIP_FAULT, SequencerWidgetLooks.faultChip(issues));
    }

    @Test
    void aFinishedRunShowsDoneUntilTheNextSampleGoesIn() {
        assertEquals(
                Chip.DONE,
                SequenceTabRules.chip(
                        SequencerMachine.SLOT_DNA_INPUT, Sample.MISSING, true, false));
    }

    @Test
    void aRunShowsItsProgressOrItsFault() {
        assertEquals(
                Chip.SEQUENCING,
                SequenceTabRules.chip(SequenceTabRules.NONE, Sample.USABLE, false, false));
        assertEquals(
                Chip.FAULT,
                SequenceTabRules.chip(SequenceTabRules.NONE, Sample.USABLE, true, true));
    }
}
