package net.dumbcode.projectnublar.client.sequencer.screen;

import net.minecraft.client.gui.navigation.ScreenRectangle;

/**
 * The places of the Edit tab in the wide frame, from {@code drawEB} and {@code drawEA} of the
 * approved mock-up {@code docs/mockups/2026-10-30-sequencer-m3e-mockup.html}. Every place is in GUI
 * pixels from the left top corner of the 351 px page. The page reads them in {@code init} only, on
 * open and on resize. The narrow frame gets its own places in F1.5 Task 21.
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

    private static final int PREVIEW_Y = 24;
    private static final int PREVIEW_HEIGHT = 101;

    /** The width of the preview while a picker or a gene control is open: half of its space. */
    private static final int PREVIEW_NARROW_WIDTH = 118;

    /** The picker and the gene control: the mock-up's raised panel at x 232, 109 px wide. */
    private static final int PANEL_X = 232;

    private static final int PANEL_WIDTH = 109;
    private static final int PANEL_HEIGHT = 100;

    private EditLayout() {
        throw new AssertionError("no instances");
    }

    /**
     * Returns the box of the Basic and Advanced labels and their trapezoid, which is cut to it: the
     * strip of the frame's top bar left of the tabs.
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
        return new ScreenRectangle(RIGHT_SIDE_X, 186, RIGHT_SIDE_WIDTH, 9);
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
        return new ScreenRectangle(206, PREVIEW_Y, 135, 157);
    }
}
