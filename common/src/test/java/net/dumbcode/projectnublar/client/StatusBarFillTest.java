package net.dumbcode.projectnublar.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.dumbcode.projectnublar.client.machine.MachineSprites;
import net.dumbcode.projectnublar.gui.widget.StatusBarWidget;
import org.junit.jupiter.api.Test;

/**
 * The green fill of the status bar (G1): its height in pixels of the track, from the stored
 * energy in per-mille. 216 is the track of the mock-up's 222 px bar (q1-green-bar.png).
 */
class StatusBarFillTest {

    private static final int TRACK = 216;

    @Test
    void emptyIsZero() {
        assertEquals(0, StatusBarWidget.fillPixels(0, TRACK));
    }

    @Test
    void fullFillsTheTrack() {
        assertEquals(216, StatusBarWidget.fillPixels(1000, TRACK));
    }

    @Test
    void threeQuartersOfTheMockUp() {
        assertEquals(162, StatusBarWidget.fillPixels(750, TRACK));
    }

    @Test
    void aLittleEnergyShowsOnePixel() {
        assertEquals(1, StatusBarWidget.fillPixels(1, TRACK));
    }

    @Test
    void aValueAboveFullIsClamped() {
        assertEquals(216, StatusBarWidget.fillPixels(1200, TRACK));
    }

    /** The widget in nublar-gui cannot read MachineSprites, so it repeats two sprite sizes. */
    @Test
    void theWidgetMatchesTheStatusBarSprite() {
        assertEquals(MachineSprites.STATUS_BAR_WIDTH, StatusBarWidget.WIDTH);
        assertEquals(MachineSprites.STATUS_BAR_TRACK_INSET, StatusBarWidget.TRACK_INSET);
    }
}
