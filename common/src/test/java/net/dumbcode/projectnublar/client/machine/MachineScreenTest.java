package net.dumbcode.projectnublar.client.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import net.dumbcode.projectnublar.machine.rule.MachineIssue;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.ScreenNarrationCollector;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import org.junit.jupiter.api.Test;

/**
 * Screen placement and fault narration. The screen has no warning tab (D531), so its narration hint
 * names the top issue, before the screen's own state text unless that text names the issue already.
 */
class MachineScreenTest {
    @Test
    void aTallWindowKeepsTheScreenInTheMiddle() {
        assertEquals(30, MachineScreen.screenTop(290, 230));
        assertEquals(20, MachineScreen.screenTop(270, 230));
    }

    @Test
    void aShortWindowGivesTheTabsAllTheRoom() {
        assertEquals(10, MachineScreen.screenTop(240, 230));
        assertEquals(18, MachineScreen.screenTop(240, 222));
        assertEquals(20, MachineScreen.screenTop(240, 199));
    }

    @Test
    void aWindowOf256PxShowsWholeTabs() {
        assertEquals(20, MachineScreen.screenTop(256, 230));
    }

    @Test
    void aScreenTallerThanTheWindowStaysInTheMiddle() {
        assertEquals(-15, MachineScreen.screenTop(200, 230));
    }

    private static Component words(MachineIssue issue) {
        return Component.translatable(issue.translationKey());
    }

    @Test
    void theTopIssueReachesTheNarration() {
        int both = MachineIssue.maskOf(MachineIssue.OUTPUT_FULL, MachineIssue.NO_POWER);
        ScreenNarrationCollector narration = new ScreenNarrationCollector();

        narration.update(output ->
                output.add(NarratedElementType.HINT, MachineScreen.withFault(both, null)));

        assertEquals(
                words(MachineIssue.NO_POWER).getString(), narration.collectNarrationText(false));
    }

    @Test
    void aMachineWithNoIssueNarratesOnlyItsState() {
        Component done = Component.literal("Done");

        assertNull(MachineScreen.withFault(0, null));
        assertNull(MachineScreen.withFault(0, Component.empty()));
        assertSame(done, MachineScreen.withFault(0, done));
    }

    /** The red chip reads "No power" itself, so the narration does not say it twice. */
    @Test
    void aChipThatNamesTheFaultIsNotRepeated() {
        Component chip = words(MachineIssue.NO_POWER);

        assertSame(chip, MachineScreen.withFault(MachineIssue.maskOf(MachineIssue.NO_POWER), chip));
    }

    /** The Processor after the filter's last run: the chip reads "Done", the fault is no filter. */
    @Test
    void theDoneChipKeepsTheNoFilterFault() {
        Component done = Component.literal("Done");

        assertEquals(
                CommonComponents.joinForNarration(words(MachineIssue.NO_FILTER), done).getString(),
                MachineScreen.withFault(MachineIssue.maskOf(MachineIssue.NO_FILTER), done)
                        .getString());
    }

    /**
     * The Sequence tab while a synthesis waits: the chip asks for a drive, the fault is no input.
     */
    @Test
    void theInsertADriveChipKeepsTheNoInputFault() {
        Component chip = Component.literal("Insert a drive");

        assertEquals(
                CommonComponents.joinForNarration(words(MachineIssue.NO_INPUT), chip).getString(),
                MachineScreen.withFault(MachineIssue.maskOf(MachineIssue.NO_INPUT), chip)
                        .getString());
    }

    /** An open pop-up on the Edit or Synthesis tab narrates its title after the fault. */
    @Test
    void aPopUpTitleKeepsTheFault() {
        Component title = Component.literal("Sample");

        assertEquals(
                CommonComponents.joinForNarration(words(MachineIssue.NO_POWER), title).getString(),
                MachineScreen.withFault(MachineIssue.maskOf(MachineIssue.NO_POWER), title)
                        .getString());
    }
}
