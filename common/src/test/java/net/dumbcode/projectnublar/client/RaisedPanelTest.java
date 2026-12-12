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
    private static final double RESTED = OPENED + 1;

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
        assertFalse(panel.contains(250, 50, RESTED), "a closed panel holds no point");

        panel.open(Component.literal("Pick a donor"), 0xFF5FD3F3, OPENED);

        assertTrue(panel.contains(232, 24, RESTED));
        assertTrue(panel.contains(340, 123, RESTED));
        assertFalse(panel.contains(341, 50, RESTED));
        assertFalse(panel.contains(231, 50, RESTED));
        assertFalse(panel.contains(250, 124, RESTED));

        panel.close();
        assertFalse(panel.isOpen());
        assertFalse(panel.contains(250, 50, RESTED));
    }

    @Test
    void theCloseMarkIsInTheTopRightCorner() {
        RaisedPanel panel = panel();
        panel.open(Component.literal("Pick a donor"), 0xFF5FD3F3, OPENED);

        assertTrue(panel.isOnCloseMark(232 + 100, 24 + 6, RESTED));
        assertFalse(panel.isOnCloseMark(232 + 50, 24 + 6, RESTED));
        assertFalse(panel.isOnCloseMark(232 + 100, 24 + 30, RESTED));
    }

    @Test
    void theHitTestsFollowThePanelWhileItSlides() {
        RaisedPanel panel = panel();
        panel.open(Component.literal("Pick a donor"), 0xFF5FD3F3, OPENED);
        int slide = RaisedPanel.SLIDE_PIXELS;

        assertTrue(panel.contains(341 + slide - 1, 50, OPENED), "the drawn right edge");
        assertFalse(panel.contains(232 + slide - 1, 50, OPENED), "left of the drawn panel");
        assertTrue(panel.isOnCloseMark(341 - 4 + slide, 24 + 6, OPENED), "the drawn close mark");
        assertFalse(panel.isOnCloseMark(341 - 13, 24 + 6, OPENED), "where it will rest");
        assertTrue(panel.isOnCloseMark(341 - 13, 24 + 6, RESTED));
    }
}
