package net.dumbcode.projectnublar.client.sequencer.screen;

/**
 * The places of the Sequencer screen frame as pure functions of the window width, from the approved
 * mock-up ({@code docs/mockups/2026-10-30-sequencer-m3e-mockup.html}, {@code chrome} and {@code
 * bgN}). Every x is relative to the frame's left edge and every y to the screen's top edge, in GUI
 * pixels.
 *
 * <p>The frame is the 351 px art of {@code gui/sequencer.png}. In a window narrower than that it is
 * 320 px: the two outer 160 px halves of the art side by side, with the tab shapes, the two cyan
 * lines and the corner piece placed again and the logo in the new middle. Nothing stretches.
 */
final class SequencerFrameLayout {
    /** The width of the wide frame and of the legacy pages. */
    static final int WIDE_WIDTH = 351;

    /** The width of the narrow frame. */
    static final int NARROW_WIDTH = 320;

    /** The height of the frame. */
    static final int HEIGHT = 199;

    /** The width of each half of the art in the narrow frame. */
    static final int HALF_WIDTH = 160;

    /** The number of tabs: Sequence, Edit and Synthesis. */
    static final int TAB_COUNT = 3;

    /** The top edge of the tab shapes and of the tab names. */
    static final int TAB_TOP = 5;

    /** The width of one tab shape of the art. */
    static final int TAB_SHAPE_WIDTH = 79;

    /** The height of one tab shape of the art. */
    static final int TAB_SHAPE_HEIGHT = 10;

    /** The top edge of a tab's click box: the mock-up's hit box. */
    static final int TAB_HIT_TOP = 3;

    /** The width of a tab's click box. */
    static final int TAB_HIT_WIDTH = 76;

    /** The height of a tab's click box. */
    static final int TAB_HIT_HEIGHT = 13;

    /** What {@link #tabAt} returns for a point on no tab. */
    static final int NO_TAB = -1;

    /** The widest name that fits the lower edge of a tab shape, where the name ends. */
    static final int TAB_NAME_WIDTH = 65;

    /** The top edge of the line under the chosen tab's name. */
    static final int MARKER_TOP = 15;

    /** The height of the line under the chosen tab's name. */
    static final int MARKER_HEIGHT = 2;

    /** The room between a name and each end of its line. */
    private static final int MARKER_OVERHANG = 2;

    /** The size of one ring arc of {@code gui/center_pieces.png}. */
    static final int RING_SIZE = 175;

    /** The size of the "PN" logo of {@code gui/center_pieces.png}. */
    static final int LOGO_SIZE = 63;

    /** The rings make one turn in this time (spec: one turn per 20 s). */
    private static final double RING_TURN_SECONDS = 20;

    private static final double FULL_TURN_DEGREES = 360;

    /** The room between the inventory of an open slot pop-up and the left and right edges. */
    private static final int INVENTORY_INSET_X = 87;

    /** The room between the inventory of an open slot pop-up and the top and bottom edges. */
    private static final int INVENTORY_INSET_Y = 31;

    /** What a click does while a slot pop-up is open. */
    enum PopupClick {
        /** The pop-up's slots take the click. */
        TO_POPUP,
        /** The pop-up closes and the tab under the pointer opens. */
        OPEN_TAB,
        /** The pop-up closes and the click ends: what it hit is under the dim. */
        CLOSE,
        /** The pop-up closes and the click goes on, to drop a stack or open a linked machine. */
        CLOSE_AND_PASS
    }

    private SequencerFrameLayout() {
        throw new AssertionError("no instances");
    }

    /**
     * Returns the width of the frame for a window: 351 px, or 320 px when the scaled window is
     * narrower than 351 px.
     *
     * @param windowWidth the scaled window width in GUI pixels
     */
    static int frameWidth(int windowWidth) {
        return isNarrow(windowWidth) ? NARROW_WIDTH : WIDE_WIDTH;
    }

    /**
     * Returns true when the scaled window is narrower than the wide frame.
     *
     * @param windowWidth the scaled window width in GUI pixels
     */
    static boolean isNarrow(int windowWidth) {
        return windowWidth < WIDE_WIDTH;
    }

    /**
     * Returns the left edge of the frame. The screen keeps the 351 px place of the legacy pages,
     * and the narrow frame sits in its middle.
     *
     * @param screenLeft the left edge of the 351 px screen
     * @param windowWidth the scaled window width in GUI pixels
     */
    static int frameLeft(int screenLeft, int windowWidth) {
        return screenLeft + (WIDE_WIDTH - frameWidth(windowWidth)) / 2;
    }

    /**
     * Returns where a half of the narrow frame starts in the art: the left half at 0, the right
     * half at the art's right edge less 160 px.
     *
     * @param half 0 for the left half, 1 for the right half
     */
    static int halfSourceU(int half) {
        return half == 0 ? 0 : WIDE_WIDTH - HALF_WIDTH;
    }

    /**
     * Returns the centre of a tab's name.
     *
     * @param tab the tab, 0 to 2
     * @param narrow true for the narrow frame
     */
    static int tabCentre(int tab, boolean narrow) {
        return switch (tab) {
            case 0 -> narrow ? 100 : 131;
            case 1 -> narrow ? 184 : 215;
            case 2 -> narrow ? 272 : 304;
            default -> throw new IndexOutOfBoundsException("no tab " + tab);
        };
    }

    /**
     * Returns the left edge of a tab's shape in the frame.
     *
     * @param tab the tab, 0 to 2
     * @param narrow true for the narrow frame
     */
    static int tabShapeX(int tab, boolean narrow) {
        // The narrow frame drops the 31 px between the halves; each tab shape moves left by it.
        return narrow ? tabSourceU(tab) - (WIDE_WIDTH - NARROW_WIDTH) : tabSourceU(tab);
    }

    /**
     * Returns the left edge of a tab's shape in the art.
     *
     * @param tab the tab, 0 to 2
     */
    static int tabSourceU(int tab) {
        return switch (tab) {
            case 0 -> 92;
            case 1 -> 178;
            case 2 -> 264;
            default -> throw new IndexOutOfBoundsException("no tab " + tab);
        };
    }

    /**
     * Returns the left edge of a tab's click box.
     *
     * @param tab the tab, 0 to 2
     * @param narrow true for the narrow frame
     */
    static int tabHitX(int tab, boolean narrow) {
        return tabCentre(tab, narrow) - TAB_HIT_WIDTH / 2;
    }

    /**
     * Returns the tab whose click box holds a point of the frame, or {@link #NO_TAB}.
     *
     * @param frameX the x from the frame's left edge
     * @param frameY the y from the frame's top edge
     * @param narrow true for the narrow frame
     */
    static int tabAt(int frameX, int frameY, boolean narrow) {
        if (frameY < TAB_HIT_TOP || frameY >= TAB_HIT_TOP + TAB_HIT_HEIGHT) {
            return NO_TAB;
        }
        for (int tab = 0; tab < TAB_COUNT; tab++) {
            int left = tabHitX(tab, narrow);
            if (frameX >= left && frameX < left + TAB_HIT_WIDTH) {
                return tab;
            }
        }
        return NO_TAB;
    }

    /**
     * Returns true for a point outside the inventory of an open slot pop-up.
     *
     * @param x the x from the left edge of the 351 px screen
     * @param y the y from the screen's top edge
     */
    static boolean isOutsideInventory(double x, double y) {
        return x < INVENTORY_INSET_X
                || x > WIDE_WIDTH - INVENTORY_INSET_X
                || y < INVENTORY_INSET_Y
                || y > HEIGHT - INVENTORY_INSET_Y;
    }

    /**
     * Returns true for a point inside the 351 px area of the frame and the page's slots.
     *
     * @param x the x from the left edge of the 351 px screen
     * @param y the y from the screen's top edge
     */
    static boolean isInFrame(double x, double y) {
        return x >= 0 && x < WIDE_WIDTH && y >= 0 && y < HEIGHT;
    }

    /**
     * Returns what a click does while a slot pop-up is open.
     *
     * @param outsideInventory true when the click is outside the pop-up's inventory
     * @param inFrame true when the click is inside the frame
     * @param tab the tab under the pointer, or {@link #NO_TAB}
     */
    static PopupClick popupClick(boolean outsideInventory, boolean inFrame, int tab) {
        if (!outsideInventory) {
            return PopupClick.TO_POPUP;
        }
        if (tab != NO_TAB) {
            return PopupClick.OPEN_TAB;
        }
        return inFrame ? PopupClick.CLOSE : PopupClick.CLOSE_AND_PASS;
    }

    /**
     * Returns the left edge of a tab's name, centred on the tab.
     *
     * @param tab the tab, 0 to 2
     * @param narrow true for the narrow frame
     * @param nameWidth the width of the name in GUI pixels
     */
    static int nameX(int tab, boolean narrow, int nameWidth) {
        return tabCentre(tab, narrow) - nameWidth / 2;
    }

    /**
     * Returns the left edge of the line under a tab's name: 2 px left of the name.
     *
     * @param tab the tab, 0 to 2
     * @param narrow true for the narrow frame
     * @param nameWidth the width of the bold name in GUI pixels
     */
    static int markerX(int tab, boolean narrow, int nameWidth) {
        return nameX(tab, narrow, nameWidth) - MARKER_OVERHANG;
    }

    /**
     * Returns the width of the line under a name: 2 px wider than the name at each end.
     *
     * @param nameWidth the width of the bold name in GUI pixels
     */
    static int markerWidth(int nameWidth) {
        return nameWidth + 2 * MARKER_OVERHANG;
    }

    /**
     * Returns the angle of the rings at a frame time: one turn in 20 s, 0 to 360 degrees. With
     * reduced motion the rings stand still at 0.
     *
     * @param seconds the frame time in seconds since the screen opened
     * @param reducedMotion true when the player asked for reduced motion
     */
    static double ringAngleDegrees(double seconds, boolean reducedMotion) {
        if (reducedMotion) {
            return 0;
        }
        double turns = seconds / RING_TURN_SECONDS;
        return (turns - Math.floor(turns)) * FULL_TURN_DEGREES;
    }
}
