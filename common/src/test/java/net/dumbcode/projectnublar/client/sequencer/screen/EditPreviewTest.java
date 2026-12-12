package net.dumbcode.projectnublar.client.sequencer.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.dumbcode.projectnublar.config.EditGates;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.world.entity.EntityDimensions;
import org.junit.jupiter.api.Test;

/**
 * The rules of the Edit tab's preview (F1.5 Task 17, D811): the fit at every angle, the player's
 * scale, the turn, the zoom toward the pointer, the censor and the room left of a panel.
 */
class EditPreviewTest {
    private static final double TOLERANCE = 1.0e-3;

    /** The vanilla player: 0.6 by 1.8 blocks. */
    private static final EntityDimensions PLAYER = EntityDimensions.scalable(0.6F, 1.8F);

    /** {@code BrachiosaurusEntity}'s model bounds (reach 4.666, top 7.723) at its scale 1.61. */
    private static final EntityDimensions BRACHIOSAURUS =
            EntityDimensions.scalable(2 * 4.666F, 7.723F).scale(1.61F);

    /** {@code TyrannosaurusRexEntity}'s model bounds (reach 6.194, top 4.023) at its scale 1. */
    private static final EntityDimensions TYRANNOSAURUS =
            EntityDimensions.scalable(2 * 6.194F, 4.023F);

    /** The chip row above the animal and the ring under it, as the preview keeps them free. */
    private static final int CHIP_ROW = 15;

    private static final int FLOOR_ABOVE_BOTTOM = 12;

    @Test
    void theAdultBrachiosaurusFitsTheBoxAtEveryAngle() {
        for (boolean panelOpen : new boolean[] {false, true}) {
            ScreenRectangle box = EditLayout.previewBox(panelOpen);
            EditPreview.Fit fit =
                    EditPreview.fit(box, EditPreview.Stage.PREVIEW, BRACHIOSAURUS, PLAYER);

            assertFitsAtEveryAngle(box, fit, BRACHIOSAURUS);
            assertIsTheLargestFit(box, fit, BRACHIOSAURUS);
        }
    }

    @Test
    void theAdultTyrannosaurusFitsWithAThirtyPercentSizeEdit() {
        EntityDimensions edited = TYRANNOSAURUS.scale(1.3F);
        ScreenRectangle box = EditLayout.previewBox(false);
        EditPreview.Fit plain =
                EditPreview.fit(box, EditPreview.Stage.PREVIEW, TYRANNOSAURUS, PLAYER);
        EditPreview.Fit fit = EditPreview.fit(box, EditPreview.Stage.PREVIEW, edited, PLAYER);

        assertFitsAtEveryAngle(box, fit, edited);
        assertIsTheLargestFit(box, fit, edited);
        // The larger animal is drawn smaller per block: its size shows beside the player.
        assertEquals(plain.pixelsPerBlock() / 1.3F, fit.pixelsPerBlock(), TOLERANCE);
    }

    @Test
    void thePlayerHasTheAnimalsScale() {
        ScreenRectangle box = EditLayout.previewBox(false);
        // A small animal: the player beside it is the taller one and sets the scale.
        EntityDimensions small = EntityDimensions.scalable(1.0F, 0.5F);
        EditPreview.Fit fit = EditPreview.fit(box, EditPreview.Stage.PREVIEW, small, PLAYER);

        float playerTop = fit.floorY() - PLAYER.height() * fit.pixelsPerBlock();
        assertEquals(box.top() + CHIP_ROW, playerTop, TOLERANCE);
        float playerHalfWidth = PLAYER.width() / 2 * fit.pixelsPerBlock();
        assertTrue(box.left() + 19 - playerHalfWidth > box.left());
        // A large animal sets the one scale; at it the player is small beside the animal.
        EditPreview.Fit large =
                EditPreview.fit(box, EditPreview.Stage.PREVIEW, BRACHIOSAURUS, PLAYER);
        float roomHeight = box.height() - FLOOR_ABOVE_BOTTOM - CHIP_ROW;
        assertEquals(roomHeight, BRACHIOSAURUS.height() * large.pixelsPerBlock(), TOLERANCE);
        float playerHeight = PLAYER.height() * large.pixelsPerBlock();
        assertEquals(
                PLAYER.height() / BRACHIOSAURUS.height(), playerHeight / roomHeight, TOLERANCE);
    }

    @Test
    void theAngleGrowsWithTimeAndADragAddsToIt() {
        EditPreview.View view = new EditPreview.View();
        assertEquals(CardModel.START_DEGREES, view.degrees(), TOLERANCE);

        view.turn(0.5);
        assertEquals(40 + 50, view.degrees(), TOLERANCE);
        view.drag(30);
        assertEquals(120, view.degrees(), TOLERANCE);
        // The slow turn goes on from where the hand left the animal.
        view.turn(0.1);
        assertEquals(130, view.degrees(), TOLERANCE);
        view.turn(3.0);
        assertEquals((130 + 300) % 360, view.degrees(), TOLERANCE);
    }

    @Test
    void reducedMotionStandsStill() {
        assertTrue(EditPreview.turnsByItself(false, false));
        assertFalse(EditPreview.turnsByItself(true, false));
        // A drag holds the animal: the slow turn waits, the hand turns it.
        assertFalse(EditPreview.turnsByItself(false, true));
        EditPreview.View view = new EditPreview.View();
        view.drag(-50);
        assertEquals(350, view.degrees(), TOLERANCE);
    }

    @Test
    void belowThirtyPercentTheAnimalIsCensoredAndAtThirtyItIsNot() {
        EditGates gates = EditGates.DEFAULTS;

        assertTrue(EditPreview.isCensored(0, gates));
        assertTrue(EditPreview.isCensored(29.99, gates));
        assertFalse(EditPreview.isCensored(30, gates));
        assertFalse(EditPreview.isCensored(100, gates));
    }

    @Test
    void theStaticShowsANewFrameEveryTenthOfASecond() {
        assertEquals(0, EditPreview.staticFrame(0));
        assertEquals(0, EditPreview.staticFrame(0.09));
        assertEquals(1, EditPreview.staticFrame(0.1));
        assertEquals(3, EditPreview.staticFrame(0.35));
        assertEquals(0, EditPreview.staticFrame(0.4));
    }

    @Test
    void thePreviewMovesLeftWhileAPanelIsOpen() {
        EditPreview.Fit wide =
                EditPreview.fit(
                        EditLayout.previewBox(false),
                        EditPreview.Stage.PREVIEW,
                        TYRANNOSAURUS,
                        PLAYER);
        EditPreview.Fit narrow =
                EditPreview.fit(
                        EditLayout.previewBox(true),
                        EditPreview.Stage.PREVIEW,
                        TYRANNOSAURUS,
                        PLAYER);

        assertTrue(narrow.centreX() < wide.centreX());
        assertTrue(
                narrow.centreX() + TYRANNOSAURUS.width() / 2 * narrow.pixelsPerBlock()
                        <= EditLayout.panelBox().left());
        EditPreview.Fit halfWay = wide.towards(narrow, 0.5F);
        assertTrue(halfWay.centreX() < wide.centreX() && halfWay.centreX() > narrow.centreX());
        assertEquals(narrow, wide.towards(narrow, 1));
    }

    @Test
    void theInspectViewDrawsTheAnimalLargerAndStillWhole() {
        ScreenRectangle inspect = new ScreenRectangle(8, 20, 335, 160);
        EditPreview.Fit box =
                EditPreview.fit(
                        EditLayout.previewBox(false),
                        EditPreview.Stage.PREVIEW,
                        BRACHIOSAURUS,
                        PLAYER);
        EditPreview.Fit fit =
                EditPreview.fit(inspect, EditPreview.Stage.INSPECT, BRACHIOSAURUS, PLAYER);

        assertTrue(fit.pixelsPerBlock() > box.pixelsPerBlock());
        assertTrue(fit.floorY() - BRACHIOSAURUS.height() * fit.pixelsPerBlock() >= inspect.top());
        assertTrue(fit.floorY() < inspect.bottom());
    }

    @Test
    void theWheelZoomsOneStepAtATimeFromOneToFourTimes() {
        EditPreview.View view = new EditPreview.View();
        ScreenRectangle window = EditLayout.previewBox(false);
        double x = window.left() + window.width() / 2.0;
        double y = window.top() + window.height() / 2.0;

        assertFalse(view.zoomAt(-1, x, y, window));
        assertTrue(view.zoomAt(1, x, y, window));
        assertTrue(view.zoomAt(1, x, y, window));
        assertTrue(view.zoomAt(1, x, y, window));
        assertEquals(4, view.zoom());
        assertFalse(view.zoomAt(1, x, y, window));
        assertEquals(EditPreview.MAX_ZOOM, view.zoom());
        assertTrue(view.zoomAt(-1, x, y, window));
        assertEquals(3, view.zoom());
        // A fast wheel gives two steps at once; the zoom stops at 1x.
        assertTrue(view.zoomAt(-2, x, y, window));
        assertEquals(1, view.zoom());
        assertTrue(view.zoomAt(9, x, y, window));
        assertEquals(EditPreview.MAX_ZOOM, view.zoom());
    }

    @Test
    void aZoomKeepsThePointUnderThePointerInPlace() {
        EditPreview.View view = new EditPreview.View();
        ScreenRectangle window = EditLayout.previewBox(false);
        float pointerX = 150;
        float pointerY = 50;

        view.zoomAt(1, pointerX, pointerY, window);
        assertEquals(pointerX, view.screenX(pointerX, window), TOLERANCE);
        assertEquals(pointerY, view.screenY(pointerY, window), TOLERANCE);
        // The point under the pointer at 2x stays there at 3x as well.
        view.zoomAt(1, pointerX, pointerY, window);
        assertEquals(pointerX, view.screenX(pointerX, window), TOLERANCE);
        assertEquals(pointerY, view.screenY(pointerY, window), TOLERANCE);
    }

    @Test
    void aZoomAtTheEdgeShowsNothingPastThePreview() {
        EditPreview.View view = new EditPreview.View();
        ScreenRectangle window = EditLayout.previewBox(false);

        for (int step = 0; step < 3; step++) {
            view.zoomAt(1, window.left() - 40, window.bottom() + 40, window);
        }
        assertTrue(view.screenX(window.left(), window) <= window.left() + TOLERANCE);
        assertTrue(view.screenX(window.right(), window) >= window.right() - TOLERANCE);
        assertTrue(view.screenY(window.top(), window) <= window.top() + TOLERANCE);
        assertTrue(view.screenY(window.bottom(), window) >= window.bottom() - TOLERANCE);
        // Back at 1x every point is where it was.
        view.zoomAt(-1, 0, 0, window);
        view.zoomAt(-1, 0, 0, window);
        view.zoomAt(-1, 0, 0, window);
        assertEquals(window.left(), view.screenX(window.left(), window), TOLERANCE);
        assertEquals(window.top(), view.screenY(window.top(), window), TOLERANCE);
    }

    @Test
    void aDoubleClickResetsTheZoomAndTheTurn() {
        EditPreview.View view = new EditPreview.View();
        ScreenRectangle window = EditLayout.previewBox(false);
        view.zoomAt(1, 150, 50, window);
        view.zoomAt(1, 150, 50, window);
        view.drag(70);

        view.reset();
        assertEquals(EditPreview.MIN_ZOOM, view.zoom());
        assertEquals(CardModel.START_DEGREES, view.degrees(), TOLERANCE);
        assertEquals(150, view.screenX(150, window), TOLERANCE);
        assertEquals(50, view.screenY(50, window), TOLERANCE);
    }

    @Test
    void aLargeZoomMovesTheModelsBackIntoTheDrawnDepth() {
        assertEquals(0, EditPreview.depthShift(100, 2), TOLERANCE);
        float shift = EditPreview.depthShift(400, 4);
        assertTrue(shift > 0);
        assertEquals(EditPreview.DEPTH_ROOM, (400 - shift) * 4, TOLERANCE);
    }

    /** The turning animal's farthest point and its top stay in the box at every angle. */
    private static void assertFitsAtEveryAngle(
            ScreenRectangle box, EditPreview.Fit fit, EntityDimensions animal) {
        float reach = animal.width() / 2 * fit.pixelsPerBlock();
        for (int degrees = 0; degrees < 360; degrees++) {
            double x = fit.centreX() + reach * Math.cos(Math.toRadians(degrees));
            assertTrue(
                    x >= box.left() && x <= box.right(),
                    "The animal leaves the box at " + degrees + " degrees: x " + x);
        }
        float top = fit.floorY() - animal.height() * fit.pixelsPerBlock();
        assertTrue(top >= box.top() + CHIP_ROW, "The animal reaches the chip row: top " + top);
        assertEquals(box.bottom() - FLOOR_ABOVE_BOTTOM, fit.floorY(), TOLERANCE);
    }

    /** The width or the height of the box stops a larger scale. */
    private static void assertIsTheLargestFit(
            ScreenRectangle box, EditPreview.Fit fit, EntityDimensions animal) {
        float width = animal.width() * fit.pixelsPerBlock();
        float height = Math.max(animal.height(), PLAYER.height()) * fit.pixelsPerBlock();
        float roomHeight = box.height() - FLOOR_ABOVE_BOTTOM - CHIP_ROW;
        assertTrue(
                Math.abs(width - (box.width() - 2)) < TOLERANCE
                        || Math.abs(height - roomHeight) < TOLERANCE,
                "A larger scale would fit: " + width + " by " + height);
    }
}
