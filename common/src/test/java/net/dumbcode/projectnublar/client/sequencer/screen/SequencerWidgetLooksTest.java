package net.dumbcode.projectnublar.client.sequencer.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import net.dumbcode.projectnublar.gui.widget.StatusChip;
import net.dumbcode.projectnublar.machine.rule.MachineIssue;
import org.junit.jupiter.api.Test;

class SequencerWidgetLooksTest {
    @Test
    void noPowerAndAFullOutputGiveTheRedChip() {
        assertSame(
                SequencerWidgetLooks.CHIP_FAULT,
                SequencerWidgetLooks.faultChip(MachineIssue.maskOf(MachineIssue.NO_POWER)));
        assertSame(
                SequencerWidgetLooks.CHIP_FAULT,
                SequencerWidgetLooks.faultChip(MachineIssue.maskOf(MachineIssue.OUTPUT_FULL)));
    }

    @Test
    void everyOtherIssueKeepsTheAmberChip() {
        for (MachineIssue issue : MachineIssue.values()) {
            if (issue != MachineIssue.NO_POWER && issue != MachineIssue.OUTPUT_FULL) {
                assertSame(
                        SequencerWidgetLooks.CHIP_NEXT,
                        SequencerWidgetLooks.faultChip(MachineIssue.maskOf(issue)),
                        issue.name());
            }
        }
    }

    @Test
    void theTopIssueChoosesTheLook() {
        assertSame(
                SequencerWidgetLooks.CHIP_FAULT,
                SequencerWidgetLooks.faultChip(
                        MachineIssue.maskOf(MachineIssue.NO_INPUT, MachineIssue.NO_POWER)));
        assertSame(
                SequencerWidgetLooks.CHIP_NEXT,
                SequencerWidgetLooks.faultChip(
                        MachineIssue.maskOf(MachineIssue.OUTPUT_FULL, MachineIssue.NO_INPUT)));
    }

    @Test
    void theRedChipIsTheAmberFrameInRedWithTheRedAlert() {
        StatusChip.MaskFrame red = (StatusChip.MaskFrame) SequencerWidgetLooks.CHIP_FAULT.frame();
        StatusChip.MaskFrame amber = (StatusChip.MaskFrame) SequencerWidgetLooks.CHIP_NEXT.frame();
        assertEquals(amber.mask(), red.mask());
        assertEquals(amber.plateColour(), red.plateColour());
        assertEquals(0x33DC2828, red.stateColour());
        assertEquals(
                StatusChip.IconSteps.still(SequencerSprites.CHIP_ALERT_FAULT),
                SequencerWidgetLooks.CHIP_FAULT.icon());
        assertEquals(
                SequencerWidgetLooks.CHIP_NEXT.textColour(),
                SequencerWidgetLooks.CHIP_FAULT.textColour());
    }
}
