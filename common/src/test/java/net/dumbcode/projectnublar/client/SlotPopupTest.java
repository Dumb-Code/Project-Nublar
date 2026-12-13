package net.dumbcode.projectnublar.client;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.dumbcode.projectnublar.gui.widget.SlotPopup;
import org.junit.jupiter.api.Test;

/** When the slot pop-up shows its frame and inventory. */
class SlotPopupTest {
    @Test
    void theContentWaitsForTheRing() {
        assertFalse(SlotPopup.isContentShown(true, 0.29, false));
        assertTrue(SlotPopup.isContentShown(true, 0.3, false));
    }

    @Test
    void reducedMotionShowsTheContentAtOnce() {
        assertTrue(SlotPopup.isContentShown(true, 0, true));
    }

    @Test
    void aClosedPopupShowsNoContent() {
        assertFalse(SlotPopup.isContentShown(false, 0.3, false));
        assertFalse(SlotPopup.isContentShown(false, 0, true));
    }
}
