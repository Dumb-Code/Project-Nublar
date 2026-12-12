package net.dumbcode.projectnublar.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.dumbcode.projectnublar.gui.motion.MotionSettings;
import net.dumbcode.projectnublar.gui.widget.RaisedPanel;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/**
 * The raised panel of the animal picker and the gene control, at the place of the approved mock-up:
 * 109 x 100 px at (232, 24).
 */
class RaisedPanelTest {
    private static final ScreenRectangle BOX = new ScreenRectangle(232, 24, 109, 100);
    private static final double OPENED = 5.0;

    @AfterEach
    void fullMotion() {
        MotionSettings.setSource(MotionSettings.DEFAULTS);
    }

    private static RaisedPanel panel() {
        RaisedPanel panel =
                new RaisedPanel(
                        new RaisedPanel.Look(id("panel"), id("shadow"), id("close"), 0xFF8FB3D1));
        panel.place(BOX);
        return panel;
    }

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath("projectnublar", "test/" + path);
    }

    @Test
    void thePanelIsThereInTheFrameItOpensAndSlidesEightPixelsInFromTheRight() {
        RaisedPanel panel = panel();
        assertFalse(panel.isOpen());

        panel.open(Component.literal("Pick a donor"), 0xFF5FD3F3, OPENED);

        assertTrue(panel.isOpen());
        assertEquals("Pick a donor", panel.title().getString());
        assertEquals(RaisedPanel.SLIDE_PIXELS, panel.slideOffset(OPENED));
        int early = panel.slideOffset(OPENED + 0.02);
        assertTrue(early > 0 && early < RaisedPanel.SLIDE_PIXELS, "on its way: " + early);
        assertEquals(0, panel.slideOffset(OPENED + 0.2));
        assertEquals(0, panel.slideOffset(OPENED + 3));
    }

    @Test
    void withReducedMotionThePanelDoesNotSlide() {
        MotionSettings.setSource(
                new MotionSettings.Fixed(true, MotionSettings.DEFAULTS.contrast()));
        RaisedPanel panel = panel();

        panel.open(Component.literal("Immunity"), 0xFFB07CFF, OPENED);

        assertEquals(0, panel.slideOffset(OPENED));
    }

    @Test
    void aPointIsInsideOnlyWhileThePanelIsOpen() {
        RaisedPanel panel = panel();
        assertFalse(panel.contains(250, 50), "a closed panel holds no point");

        panel.open(Component.literal("Pick a donor"), 0xFF5FD3F3, OPENED);

        assertTrue(panel.contains(232, 24));
        assertTrue(panel.contains(340, 123));
        assertFalse(panel.contains(341, 50));
        assertFalse(panel.contains(231, 50));
        assertFalse(panel.contains(250, 124));

        panel.close();
        assertFalse(panel.isOpen());
        assertFalse(panel.contains(250, 50));
    }

    @Test
    void theCloseMarkIsInTheTopRightCorner() {
        RaisedPanel panel = panel();
        panel.open(Component.literal("Pick a donor"), 0xFF5FD3F3, OPENED);

        assertTrue(panel.isOnCloseMark(232 + 100, 24 + 6));
        assertFalse(panel.isOnCloseMark(232 + 50, 24 + 6));
        assertFalse(panel.isOnCloseMark(232 + 100, 24 + 30));
    }
}
