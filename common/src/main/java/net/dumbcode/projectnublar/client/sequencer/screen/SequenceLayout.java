package net.dumbcode.projectnublar.client.sequencer.screen;

import net.dumbcode.projectnublar.client.machine.MachineScreen;
import net.dumbcode.projectnublar.gui.widget.EmptySlotIcon;
import net.dumbcode.projectnublar.gui.widget.StatusBarWidget;
import net.minecraft.client.gui.navigation.ScreenRectangle;

/**
 * The places of the Sequence tab in the wide and in the narrow frame, from {@code drawSeq} and
 * {@code drawSeqN} of the approved mock-up {@code
 * docs/mockups/2026-10-30-sequencer-m3e-mockup.html}. Every place is in GUI pixels from the left
 * top corner of the frame. No two parts cross, also not the status bar, which lies over the frame's
 * left edge in a small window.
 *
 * @param narrow true for the 320 px frame
 */
record SequenceLayout(boolean narrow) {
    /** The item of a slot is this far inside its 21 px box. */
    static final int ITEM_STEP = 3;

    private static final int SLOT_BOX = 21;
    private static final int UPPER_SLOT_Y = 42;
    private static final int LOWER_SLOT_Y = 150;
    private static final int HELIX_Y = 152;
    private static final int LIST_PANEL_Y = 42;
    private static final int LIST_PANEL_HEIGHT = 102;
    private static final int CARD_PANEL_Y = 37;
    private static final int CARD_PANEL_HEIGHT = 108;

    /** The free room between a slot's label and the status bar, and at the right frame edge. */
    private static final int LABEL_GAP = 1;

    private static final int LABEL_ROOM_RIGHT = 8;

    /** Returns the box of the drive slot. */
    ScreenRectangle driveBox() {
        return slotBox(8, UPPER_SLOT_Y);
    }

    /** Returns the box of the input slot. */
    ScreenRectangle sampleBox() {
        return slotBox(this.narrow ? 8 : 24, LOWER_SLOT_Y);
    }

    /** Returns the box of the leftover slot. */
    ScreenRectangle leftoverBox() {
        return slotBox(this.narrow ? 283 : 305, LOWER_SLOT_Y);
    }

    private static ScreenRectangle slotBox(int x, int y) {
        return new ScreenRectangle(x, y, SLOT_BOX, SLOT_BOX);
    }

    /** Returns the box of the helix, which has its full length in both frames. */
    ScreenRectangle helix() {
        return new ScreenRectangle(
                this.narrow ? 36 : 56, HELIX_Y, HelixTrack.WIDTH, HelixTrack.HEIGHT);
    }

    /** Returns the panel of the list. In the narrow frame it fills the width. */
    ScreenRectangle listPanel() {
        return new ScreenRectangle(36, LIST_PANEL_Y, this.narrow ? 264 : 150, LIST_PANEL_HEIGHT);
    }

    /**
     * Returns the panel of the card: right of the list, or in the narrow frame in its place. The
     * corner brackets are 1 px around it.
     */
    ScreenRectangle cardPanel() {
        return new ScreenRectangle(
                this.narrow ? 36 : 197, CARD_PANEL_Y, this.narrow ? 264 : 142, CARD_PANEL_HEIGHT);
    }

    /** Returns the box of the card's Inspect view over the page: the one of the Edit tab. */
    ScreenRectangle inspect() {
        return EditLayout.forFrame(this.narrow).inspect;
    }

    /** Returns where the text "Regular" ends. */
    int regularRight() {
        return this.narrow ? 158 : 174;
    }

    /** Returns where the text "Isolated" starts. */
    int isolatedLeft() {
        return this.narrow ? 164 : 180;
    }

    /** Returns the right edge of the status chip. */
    int chipRight() {
        return this.narrow ? 309 : 340;
    }

    /** Returns the middle of the event message. */
    int messageCentreX() {
        return this.narrow ? 160 : 176;
    }

    /**
     * Returns the middle of the label under a slot: the middle of the slot, or as near to it as the
     * status bar and the right edge of the frame allow.
     *
     * @param slotBox the box of the slot
     * @param labelWidth the width of the label
     * @param frameLeft the left edge of the frame in the window
     */
    int labelMiddle(ScreenRectangle slotBox, int labelWidth, int frameLeft) {
        int statusBarRight =
                MachineScreen.statusBarLeft(frameLeft) + StatusBarWidget.WIDTH - frameLeft;
        int half = labelWidth / 2;
        int first = Math.max(0, statusBarRight) + LABEL_GAP + half;
        int last =
                (this.narrow ? SequencerFrameLayout.NARROW_WIDTH : SequencerFrameLayout.WIDE_WIDTH)
                        - LABEL_ROOM_RIGHT
                        - (labelWidth - half);
        int slotMiddle = slotBox.left() + ITEM_STEP + EmptySlotIcon.SIZE / 2;
        return Math.max(first, Math.min(slotMiddle, last));
    }
}
