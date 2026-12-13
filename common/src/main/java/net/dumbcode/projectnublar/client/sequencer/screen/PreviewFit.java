package net.dumbcode.projectnublar.client.sequencer.screen;

import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityDimensions;

/**
 * The boxes of the Edit tab's preview ({@link EditPreview}, F1.5 Task 17) and their rules as pure
 * functions: where the animal and the player stand and how large they draw, how far the box is on
 * its way toward a panel, the room that takes the pointer, and the room that the texts fit. The
 * animal is as large as the room allows at every angle of its turn, and the player stands beside it
 * at the same scale ({@code preview} of {@code docs/mockups/2026-10-30-sequencer-m3e-mockup.html}).
 * While a panel opens or closes, the box's width moves on a spring, and the fit follows the box's
 * whole-pixel width in each frame.
 */
final class PreviewFit {
    /** The preview box, and the box while a picker or a gene control is open beside it. */
    static final ScreenRectangle WIDE_BOX = EditLayout.previewBox(false);

    static final ScreenRectangle NARROW_BOX = EditLayout.previewBox(true);

    /** The box while the colour window is open: moved right and down over the effect panel. */
    static final ScreenRectangle COLOUR_BOX = EditLayout.colourPreviewBox();

    /** Where the picture may draw on the colour box's way: the wide box and the colour box. */
    static final ScreenRectangle COLOUR_PICTURE =
            new ScreenRectangle(
                    WIDE_BOX.left(),
                    WIDE_BOX.top(),
                    WIDE_BOX.width(),
                    COLOUR_BOX.bottom() - WIDE_BOX.top());

    /** The Inspect view over the page (D811 mock-up, picture 5, measured at 2.4x). */
    static final ScreenRectangle INSPECT_BOX = new ScreenRectangle(8, 20, 335, 160);

    /**
     * How far the drawn player reaches to each side of its middle, in blocks: the arms reach 8 of
     * the model's 16 px (0.5 block), and turned toward the mouse (up to 31 degrees by vanilla's
     * rule) with an item in the hand the player reaches about 0.75 block. Wider than the 0.6-block
     * box of the player, and used for its depth in front of the animal as well. A technical
     * default.
     */
    static final float PLAYER_DRAWN_HALF_WIDTH = 0.75F;

    /** The room above the animal: the chip row of the box ({@code chipA} at y + 3, 11 high). */
    private static final int ROOM_ABOVE = 15;

    /** The animal's feet above the bottom of the box: the mock-up's ring at {@code o.h - 12}. */
    private static final int FLOOR_ABOVE_BOTTOM = 12;

    /** The Inspect view's room above the animal (the row of "‹ Back") and its floor. */
    private static final int INSPECT_ROOM_ABOVE = 16;

    private static final int INSPECT_FLOOR_ABOVE_BOTTOM = 20;

    /** The free room beside the animal at both sides together, as on the info card. */
    private static final int ROOM_BESIDE = 2;

    /** The player's middle from the left of the box: the mock-up's player at x + 11, 16 wide. */
    private static final int PLAYER_CENTRE_X = 19;

    private PreviewFit() {
        throw new AssertionError("No instances");
    }

    /** The margins of the two places that the preview draws in. */
    enum Stage {
        /** The preview box of the Edit page. */
        PREVIEW(ROOM_ABOVE, FLOOR_ABOVE_BOTTOM),
        /** The Inspect view over the page. */
        INSPECT(INSPECT_ROOM_ABOVE, INSPECT_FLOOR_ABOVE_BOTTOM);

        private final int roomAbove;
        private final int floorAboveBottom;

        Stage(int roomAbove, int floorAboveBottom) {
            this.roomAbove = roomAbove;
            this.floorAboveBottom = floorAboveBottom;
        }
    }

    /**
     * Where the animal and the player stand in a room and how large they draw, before the zoom.
     *
     * @param centreX the middle of the animal's turning circle, in page pixels: a whole pixel
     * @param floorY the line that the animal stands on, in page pixels
     * @param pixelsPerBlock the GUI pixels of one block, for the animal and the player alike
     * @param playerX the middle of the player, in page pixels
     */
    record Fit(float centreX, float floorY, float pixelsPerBlock, float playerX) {}

    /**
     * Returns the fit in a room: the largest scale at which the turning animal and the player's
     * drawn arms stay inside it at every angle. A dinosaur's model bounds are as wide as its
     * turning circle ({@code Dinosaur#modelBounds}). The middle is a whole pixel, so an odd room
     * loses no half pixel at one side.
     *
     * @param room the room, in GUI pixels
     * @param stage the margins of the preview or of the Inspect view
     * @param animal the turning circle's width and the height of the animal, in blocks
     * @param player the width and the height of the player, in blocks
     */
    static Fit fit(
            ScreenRectangle room, Stage stage, EntityDimensions animal, EntityDimensions player) {
        float perBlock = perBlockAt(room.width(), room.height(), stage, animal, player);
        return new Fit(
                room.left() + room.width() / 2,
                floorY(room.bottom(), stage),
                perBlock,
                playerX(room.left(), perBlock));
    }

    /**
     * Returns the GUI pixels per block of the fit in a room of a whole-pixel size, with no
     * allocation, for the box in each frame of its spring.
     *
     * @param width the room's width in GUI pixels
     * @param height the room's height in GUI pixels
     * @param stage the margins of the preview or of the Inspect view
     * @param animal the turning circle's width and the height of the animal, in blocks
     * @param player the width and the height of the player, in blocks
     */
    static float perBlockAt(
            int width, int height, Stage stage, EntityDimensions animal, EntityDimensions player) {
        float roomWidth = 2 * (width / 2) - ROOM_BESIDE;
        float perBlock =
                CardModel.fitPixelsPerBlock(
                        animal.width(),
                        Math.max(animal.height(), player.height()),
                        roomWidth,
                        height - stage.floorAboveBottom - stage.roomAbove);
        // The player's drawn arms fit the room too.
        return Math.min(perBlock, roomWidth / (2 * PLAYER_DRAWN_HALF_WIDTH));
    }

    /** Returns the line that the animal stands on, for a room's bottom edge. */
    static float floorY(int bottom, Stage stage) {
        return bottom - stage.floorAboveBottom;
    }

    /**
     * Returns the player's middle for a room's left edge: 19 px in, as in the mock-up, or further
     * right when its drawn arms need the room at this scale.
     */
    static float playerX(int left, float perBlock) {
        return left + Math.max(PLAYER_CENTRE_X, 1 + PLAYER_DRAWN_HALF_WIDTH * perBlock);
    }

    /**
     * Returns how far the box is on its way toward a panel, 0 to 1, for the value of its spring:
     * the spring may overshoot its end a little, and the box stays between the wide and the narrow
     * one.
     *
     * @param springValue the value of the box's spring, 0 wide and 1 narrow at rest
     */
    static float boxPart(double springValue) {
        return (float) Mth.clamp(springValue, 0.0, 1.0);
    }

    /**
     * Returns the right edge of the box on its way toward a panel, in page pixels.
     *
     * @param part 0 for the wide box, 1 for the narrow box left of a panel ({@link #boxPart})
     */
    static int boxRight(float part) {
        return WIDE_BOX.left() + Math.round(Mth.lerp(part, WIDE_BOX.width(), NARROW_BOX.width()));
    }

    /**
     * Returns an edge of the box on its way from the wide box toward a panel's box, in whole page
     * pixels (F1.5 Task 20: the colour window's box moves its left, right and bottom edges).
     *
     * @param part 0 for the wide box, 1 for the panel's box ({@link #boxPart})
     * @param wideEdge the edge of the wide box
     * @param sideEdge the same edge of the panel's box
     */
    static int edge(float part, int wideEdge, int sideEdge) {
        return Math.round(Mth.lerp(part, wideEdge, sideEdge));
    }

    /**
     * Returns the right edge up to which the preview takes the pointer: the window, except that an
     * open panel takes its own room at once, while the box still narrows on its spring. The Inspect
     * view takes the whole window over the panel.
     *
     * @param inspecting true while the Inspect view shows
     * @param panelOpen true while a picker or a gene control is open
     * @param windowRight the window's right edge in this frame
     */
    static int hitRight(boolean inspecting, boolean panelOpen, int windowRight) {
        return panelOpen && !inspecting ? Math.min(windowRight, NARROW_BOX.right()) : windowRight;
    }

    /**
     * Returns the width that the chips and the hint fit: the narrow box's while a panel is open or
     * the box is still narrower than the wide one, so a text grows only once the box has room.
     *
     * @param inspecting true while the Inspect view shows
     * @param panelOpen true while a picker or a gene control is open
     * @param windowRight the window's right edge in this frame
     */
    static int textRoom(boolean inspecting, boolean panelOpen, int windowRight) {
        if (inspecting) {
            return INSPECT_BOX.width();
        }
        boolean narrow = panelOpen || windowRight < WIDE_BOX.right();
        return narrow ? NARROW_BOX.width() : WIDE_BOX.width();
    }
}
