package net.dumbcode.projectnublar.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;
import net.dumbcode.projectnublar.gui.motion.MotionSettings;
import net.dumbcode.projectnublar.gui.widget.StatusChip;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/**
 * The run icon of a status chip, in the two forms that the machines use: separate sprites in turn
 * (the Sequencer, 7 a second) and one strip with its frames one under the other (the Processor's
 * ring, 16 frames at 14 a second).
 */
class StatusChipTest {
    private static final Identifier SPRITE =
            Identifier.fromNamespaceAndPath("projectnublar", "test/icon");
    private static final Identifier OTHER =
            Identifier.fromNamespaceAndPath("projectnublar", "test/other");

    @AfterEach
    void fullMotion() {
        MotionSettings.setSource(MotionSettings.DEFAULTS);
    }

    @Test
    void aStripStepsThroughItsFramesAtItsOwnRate() {
        StatusChip.Icon ring = new StatusChip.IconStrip(SPRITE, 16, 14);

        assertEquals(0, ring.frameAt(0));
        assertEquals(1, ring.frameAt(1.5 / 14));
        assertEquals(14, ring.frameAt(1));
        assertEquals(15, ring.frameAt(15.5 / 14));
        assertEquals(0, ring.frameAt(16.0 / 14), "starts again after the last frame");
    }

    @Test
    void separateSpritesStepAtTheirOwnRate() {
        StatusChip.Icon steps = new StatusChip.IconSteps(List.of(SPRITE, OTHER, SPRITE, OTHER), 7);

        assertEquals(0, steps.frameAt(0));
        assertEquals(1, steps.frameAt(1.5 / 7));
        assertEquals(3, steps.frameAt(1), "step 7 of a cycle of 4");
    }

    @Test
    void aStillIconAndReducedMotionHoldTheFirstFrame() {
        assertEquals(0, StatusChip.IconSteps.still(SPRITE).frameAt(12.3));

        MotionSettings.setSource(
                new MotionSettings.Fixed(true, MotionSettings.DEFAULTS.contrast()));
        assertEquals(0, new StatusChip.IconStrip(SPRITE, 16, 14).frameAt(1));
    }

    @Test
    void aBadIconIsRefused() {
        assertThrows(IllegalArgumentException.class, () -> new StatusChip.IconStrip(SPRITE, 0, 14));
        assertThrows(IllegalArgumentException.class, () -> new StatusChip.IconStrip(SPRITE, 16, 0));
        assertThrows(IllegalArgumentException.class, () -> new StatusChip.IconSteps(List.of(), 7));
        assertThrows(
                IllegalArgumentException.class, () -> new StatusChip.IconSteps(List.of(SPRITE), 0));
    }
}
