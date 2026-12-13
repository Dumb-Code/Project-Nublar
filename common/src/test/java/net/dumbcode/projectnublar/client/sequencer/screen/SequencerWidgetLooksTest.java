package net.dumbcode.projectnublar.client.sequencer.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import javax.imageio.ImageIO;
import net.dumbcode.projectnublar.gui.motion.MotionSettings;
import net.dumbcode.projectnublar.gui.widget.NextInputGlow;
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

    /**
     * The open picker's glow (plan Task 16, playtest P3): the ring of its sprite lies on the
     * panel's edge, so the page draws it over the panel; under the panel and its shadow only a halo
     * of at most 8 % alpha was left, and the glow did not show. At the faintest point of the pulse
     * the ring keeps 30 % opacity.
     */
    @Test
    void thePickerGlowRingLiesOnThePanelEdgeAndShowsThroughThePulse() throws IOException {
        BufferedImage glow;
        String path = "/assets/projectnublar/textures/gui/sprites/sequencer/glow_panel.png";
        try (InputStream in = SequencerWidgetLooksTest.class.getResourceAsStream(path)) {
            assertNotNull(in, path);
            glow = ImageIO.read(in);
        }
        NextInputGlow.Look look = SequencerWidgetLooks.PANEL_GLOW;
        assertEquals(SequencerSprites.GLOW_PANEL, look.sprite());
        int middle = glow.getHeight() / 2;
        int ring = 0;
        for (int x = 1; x < glow.getWidth() / 2; x++) {
            if (alpha(glow, x, middle) > alpha(glow, ring, middle)) {
                ring = x;
            }
        }
        assertEquals(look.clearance(), ring, "the ring is not on the panel's edge");
        for (int x = 0; x < ring; x++) {
            assertTrue(alpha(glow, x, middle) <= 0.08, "the halo outside the edge, x " + x);
        }
        MotionSettings.setSource(MotionSettings.DEFAULTS);
        double faintest = alpha(glow, ring, middle) * look.alphaFor(NextInputGlow.opacityAt(0));
        assertEquals(0.30, faintest, 0.01);
    }

    private static double alpha(BufferedImage image, int x, int y) {
        return (image.getRGB(x, y) >>> 24) / 255.0;
    }
}
