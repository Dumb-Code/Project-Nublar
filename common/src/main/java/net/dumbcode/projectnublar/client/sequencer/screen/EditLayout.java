package net.dumbcode.projectnublar.client.sequencer.screen;

import net.minecraft.client.gui.navigation.ScreenRectangle;

/**
 * The Edit tab in frame-relative GUI pixels. The wide places follow {@code drawEB} and {@code
 * drawEA}, the 320 px ones {@code drawEBN} and {@code drawEAN} in {@code
 * docs/mockups/2026-10-30-sequencer-m3e-mockup.html}. Both layouts are immutable.
 */
final class EditLayout {
    /** The middle of the event message ("Wolf added as a donor"): the mock-up's toast. */
    static final int MESSAGE_CENTRE_X = 164;

    /** The top of the event message. */
    static final int MESSAGE_TOP = 108;

    /** The left edge of the preview, the effect panel and the risk strip. */
    private static final int RIGHT_SIDE_X = 105;

    /** The width of the preview with no panel beside it, and of the effect panel. */
    private static final int RIGHT_SIDE_WIDTH = 236;

    /** The width of the risk strip: its texts end 4 px before the frame's "PN" corner piece. */
    private static final int RISK_WIDTH = 217;

    private static final int PREVIEW_Y = 24;
    private static final int PREVIEW_HEIGHT = 101;

    /** The width of the preview while a picker or a gene control is open: half of its space. */
    private static final int PREVIEW_NARROW_WIDTH = 118;

    /** The picker and the gene control: the mock-up's raised panel at x 232, 109 px wide. */
    private static final int PANEL_X = 232;

    private static final int PANEL_WIDTH = 109;
    private static final int PANEL_HEIGHT = 100;

    private static final EditLayout WIDE = new EditLayout(false);
    private static final EditLayout NARROW = new EditLayout(true);

    final boolean narrow;
    final ScreenRectangle labels;
    final ScreenRectangle back = new ScreenRectangle(10, 24, 90, TextButton.HEIGHT);
    final ScreenRectangle layers = new ScreenRectangle(9, 41, 94, 137);
    final ScreenRectangle preview;
    final ScreenRectangle besidePanel;
    final ScreenRectangle picker;
    final ScreenRectangle genePanel;
    final ScreenRectangle effects;
    final ScreenRectangle risk;
    final ScreenRectangle besideColour;
    final ScreenRectangle colourPicture;
    final ScreenRectangle inspect;
    final ScreenRectangle swap;
    final int messageCentre;

    private EditLayout(boolean narrow) {
        this.narrow = narrow;
        this.labels = narrow ? new ScreenRectangle(100, 19, 126, 14) : viewSwitch();
        this.preview = narrow ? new ScreenRectangle(105, 33, 205, 91) : previewBox(false);
        this.picker = narrow ? new ScreenRectangle(201, 33, PANEL_WIDTH, 91) : panelBox();
        // A choice list still needs its 80 px of rows below the title.
        this.genePanel =
                new ScreenRectangle(
                        this.picker.left(), this.picker.top(), PANEL_WIDTH, PANEL_HEIGHT);
        this.besidePanel =
                narrow
                        ? new ScreenRectangle(
                                this.preview.left(),
                                this.preview.top(),
                                this.picker.left() - this.preview.left(),
                                this.preview.height())
                        : previewBox(true);
        this.effects = narrow ? new ScreenRectangle(105, 135, 205, 43) : effectPanel();
        this.risk = narrow ? new ScreenRectangle(9, 186, RIGHT_SIDE_WIDTH, 9) : riskStrip();
        this.messageCentre = narrow ? SequencerFrameLayout.HALF_WIDTH : MESSAGE_CENTRE_X;

        // Keep the colour tools at their C5 size. Only the room to their right loses width.
        int lost = RIGHT_SIDE_WIDTH - this.preview.width();
        this.besideColour = new ScreenRectangle(206, PREVIEW_Y, 135 - lost, 157);
        this.colourPicture =
                new ScreenRectangle(
                        RIGHT_SIDE_X,
                        PREVIEW_Y,
                        this.preview.width(),
                        this.besideColour.bottom() - PREVIEW_Y);
        this.inspect = new ScreenRectangle(8, 20, 335 - lost, 160);
        int middle = this.effects.left() + this.effects.width() / 2;
        this.swap = new ScreenRectangle(middle - 5, 152, 10, 9);
    }

    static EditLayout forFrame(boolean narrow) {
        return narrow ? NARROW : WIDE;
    }

    /**
     * Returns the middle of the event message from the page's left edge: the page's spot, or, while
     * the colour window is open, the middle of the room beside it, where it covers none of the
     * window's labels and controls. A message wider than that room keeps inside its right edge.
     *
     * @param colourOpen true while the colour window is open
     * @param bodyWidth the width of the message body
     */
    int messageCentreX(boolean colourOpen, int bodyWidth) {
        if (!colourOpen) {
            return this.messageCentre;
        }
        int middle = this.besideColour.left() + this.besideColour.width() / 2;
        return Math.min(middle, this.besideColour.right() - (bodyWidth + 1) / 2);
    }

    /** The room for the badge and Apply when the colour window is closed. */
    ScreenRectangle outsideRoom(boolean inspecting, boolean panelOpen) {
        if (inspecting) {
            return this.inspect;
        }
        return panelOpen ? this.besidePanel : this.preview;
    }

    /** An opening panel takes the pointer immediately, even during the preview spring. */
    int hitRight(boolean inspecting, boolean panelOpen, int windowRight) {
        return panelOpen && !inspecting
                ? Math.min(windowRight, this.besidePanel.right())
                : windowRight;
    }

    /** Keep the short labels until the preview is fully open again. */
    int textRoom(boolean inspecting, boolean panelOpen, int windowRight) {
        if (inspecting) {
            return this.inspect.width();
        }
        return panelOpen || windowRight < this.preview.right()
                ? this.besidePanel.width()
                : this.preview.width();
    }

    /**
     * Returns the box of the Basic and Advanced labels and the line under the chosen one: the strip
     * of the frame's top bar left of the tabs.
     */
    static ScreenRectangle viewSwitch() {
        return new ScreenRectangle(4, 0, 94, 19);
    }

    /**
     * Returns the left column: the base and donor rows with the DNA mix bar in the Basic view, the
     * gene grid with its group strips and its key in the Advanced view.
     */
    static ScreenRectangle rowColumn() {
        return new ScreenRectangle(9, 24, 90, 149);
    }

    /**
     * Returns the box of the turning animal and the player: the whole right side, or its left half
     * while a picker or a gene control is open.
     *
     * @param panelOpen true while a picker or a gene control is open
     */
    static ScreenRectangle previewBox(boolean panelOpen) {
        return new ScreenRectangle(
                RIGHT_SIDE_X,
                PREVIEW_Y,
                panelOpen ? PREVIEW_NARROW_WIDTH : RIGHT_SIDE_WIDTH,
                PREVIEW_HEIGHT);
    }

    /** Returns the place of the animal picker and of the gene control, right of the preview. */
    static ScreenRectangle panelBox() {
        return new ScreenRectangle(PANEL_X, PREVIEW_Y, PANEL_WIDTH, PANEL_HEIGHT);
    }

    /** Returns the panel of the effect rows, in two columns under the preview. */
    static ScreenRectangle effectPanel() {
        return new ScreenRectangle(RIGHT_SIDE_X, 135, RIGHT_SIDE_WIDTH, 43);
    }

    /** Returns the strip of the hatch risk and the odd behaviour chance, under the effect panel. */
    static ScreenRectangle riskStrip() {
        return new ScreenRectangle(RIGHT_SIDE_X, 186, RISK_WIDTH, 9);
    }

    /**
     * Returns the raised colour window over the gene grid side (picture C5 option B, D583: about
     * 198 x 173).
     */
    static ScreenRectangle colourWindow() {
        return new ScreenRectangle(4, 23, 198, 173);
    }

    /**
     * Returns the preview's box while the colour window is open: moved right and narrowed, down
     * over the hidden effect panel (picture C5 option B: about 135 x 157).
     */
    static ScreenRectangle colourPreviewBox() {
        return WIDE.besideColour;
    }
}
