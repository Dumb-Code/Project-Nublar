package net.dumbcode.projectnublar.client.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.dumbcode.projectnublar.machine.rule.MachineIssue;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.ScreenNarrationCollector;
import net.minecraft.network.chat.Component;
import org.junit.jupiter.api.Test;

/**
 * A machine screen's fault in the narration. The screen has no warning tab (D531), so the screen
 * itself narrates its top issue, and a screen that names the fault in its own state text, such as a
 * status chip, narrates that text in its place.
 */
class MachineScreenTest {
    @Test
    void theTopIssueReachesTheNarration() {
        int both = MachineIssue.maskOf(MachineIssue.OUTPUT_FULL, MachineIssue.NO_POWER);
        ScreenNarrationCollector narration = new ScreenNarrationCollector();

        narration.update(output -> MachineScreen.narrateFault(output, both));

        assertEquals(
                Component.translatable(MachineIssue.NO_POWER.translationKey()).getString(),
                narration.collectNarrationText(false));
    }

    @Test
    void aMachineWithNoIssueNarratesNoFault() {
        ScreenNarrationCollector narration = new ScreenNarrationCollector();

        narration.update(output -> MachineScreen.narrateFault(output, 0));

        assertEquals("", narration.collectNarrationText(false));
    }

    /** The Processor's chip and the Sequence tab add their text after the base, as a hint. */
    @Test
    void aScreenStateTextAddedLaterTakesThePlaceOfTheFault() {
        int noFilter = MachineIssue.maskOf(MachineIssue.NO_FILTER);
        ScreenNarrationCollector narration = new ScreenNarrationCollector();

        narration.update(output -> {
            MachineScreen.narrateFault(output, noFilter);
            output.add(NarratedElementType.HINT, Component.literal("Insert a filter"));
        });

        assertEquals("Insert a filter", narration.collectNarrationText(false));
    }
}
