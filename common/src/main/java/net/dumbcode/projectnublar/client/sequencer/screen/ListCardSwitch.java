package net.dumbcode.projectnublar.client.sequencer.screen;

import net.dumbcode.projectnublar.gui.motion.Easing;
import org.jetbrains.annotations.Nullable;

/**
 * Which of its two panels a view of the Sequence tab shows. The wide frame has room for the list
 * and the card. The narrow frame shows the list, and the card of a row in the place of the list
 * until the player goes back, as {@code drawSeqN} and {@code drawIsoN} of the approved mock-up
 * {@code docs/mockups/2026-10-30-sequencer-m3e-mockup.html}.
 *
 * <p>The new panel shows from the first frame. It slides 12 px in 0.22 s: the card from the right,
 * the list from the left. With reduced motion it does not slide. Client thread only.
 */
final class ListCardSwitch {
    private static final int SLIDE_PIXELS = 12;

    private boolean narrow;
    private boolean cardOpen;
    private Easing.@Nullable Tween slide;

    /**
     * Sets the frame. The wide frame closes the card of the narrow one; a resize within the narrow
     * widths keeps it open.
     *
     * @param narrow true for the narrow frame
     */
    void setNarrow(boolean narrow) {
        this.narrow = narrow;
        this.slide = null;
        if (!narrow) {
            this.cardOpen = false;
        }
    }

    /** Returns true while the list is on the screen. */
    boolean showsList() {
        return !this.narrow || !this.cardOpen;
    }

    /** Returns true while the card is on the screen. */
    boolean showsCard() {
        return !this.narrow || this.cardOpen;
    }

    /** Returns true while the card has the place of the list, with a link back to it. */
    boolean isCardOpen() {
        return this.cardOpen;
    }

    /**
     * Shows the card in the place of the list. Only for the narrow frame.
     *
     * @param nowSeconds the frame time in seconds
     */
    void openCard(double nowSeconds) {
        show(true, nowSeconds);
    }

    /**
     * Shows the list again.
     *
     * @param nowSeconds the frame time in seconds
     */
    void closeCard(double nowSeconds) {
        show(false, nowSeconds);
    }

    private void show(boolean card, double nowSeconds) {
        if (!this.narrow || card == this.cardOpen) {
            return;
        }
        this.cardOpen = card;
        this.slide =
                new Easing.Tween(
                        nowSeconds, Easing.NARROW_CARD_SECONDS, Easing.EMPHASIZED_DECELERATE);
    }

    /** Goes back to the list with no slide, for another view or another tab. */
    void reset() {
        this.cardOpen = false;
        this.slide = null;
    }

    /**
     * Returns how far right of its place the panel is, in steps of half a GUI pixel; below 0 for
     * left of it.
     *
     * @param nowSeconds the frame time in seconds
     */
    float slideOffset(double nowSeconds) {
        Easing.Tween current = this.slide;
        if (current == null) {
            return 0;
        }
        if (current.isDone(nowSeconds)) {
            this.slide = null;
            return 0;
        }
        float left = Math.round((1 - current.progress(nowSeconds)) * SLIDE_PIXELS * 2) / 2F;
        return this.cardOpen ? left : -left;
    }
}
