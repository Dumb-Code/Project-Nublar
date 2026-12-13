package net.dumbcode.projectnublar.client.sequencer.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.dumbcode.projectnublar.client.screen.GuiEntityGroupRenderer;
import net.dumbcode.projectnublar.config.EditGates;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.world.entity.EntityDimensions;
import org.junit.jupiter.api.Test;

/**
 * The rules of the Edit tab's preview (F1.5 Task 17, D811): the fit at every angle, the player's
 * scale and place, the turn, the zoom toward the pointer, the drawn depth, the censor and the room
 * left of a panel.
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

    /** {@code VelociraptorEntity}'s model bounds (reach 5.174, top 3.490) at its scale 0.6. */
    private static final EntityDimensions VELOCIRAPTOR =
            EntityDimensions.scalable(2 * 5.174F, 3.490F).scale(0.6F);

    /** The Inspect view over the page (D811). */
    private static final ScreenRectangle INSPECT = new ScreenRectangle(8, 20, 335, 160);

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
        assertPlayerInside(box, fit);
        // A large animal sets the one scale; at it the player is small beside the animal.
        EditPreview.Fit large =
                EditPreview.fit(box, EditPreview.Stage.PREVIEW, BRACHIOSAURUS, PLAYER);
        float roomHeight = box.height() - FLOOR_ABOVE_BOTTOM - CHIP_ROW;
        assertEquals(roomHeight, BRACHIOSAURUS.height() * large.pixelsPerBlock(), TOLERANCE);
        float playerHeight = PLAYER.height() * large.pixelsPerBlock();
        assertEquals(
                PLAYER.height() / BRACHIOSAURUS.height(), playerHeight / roomHeight, TOLERANCE);
        // The mock-up's place of the player, 19 px from the left, while its arms fit there.
        assertEquals(box.left() + 19, large.playerX(), TOLERANCE);
    }

    @Test
    void aSmallSpeciesLeavesRoomForThePlayersArmsInTheInspectView() {
        EditPreview.Fit fit =
                EditPreview.fit(INSPECT, EditPreview.Stage.INSPECT, VELOCIRAPTOR, PLAYER);

        // The drawn arms, not the 0.6-block box, stay inside the view: the player steps right.
        assertTrue(EditPreview.PLAYER_DRAWN_HALF_WIDTH > PLAYER.width() / 2);
        assertPlayerInside(INSPECT, fit);
        assertTrue(fit.playerX() > INSPECT.left() + 19);
        assertFitsAtEveryAngle(INSPECT, fit, VELOCIRAPTOR, EditPreview.Stage.INSPECT);
    }

    @Test
    void theAngleGrowsWithTimeAndADragAddsToIt() {
        PreviewView view = new PreviewView();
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
        PreviewView view = new PreviewView();
        view.drag(-50);
        assertEquals(350, view.degrees(), TOLERANCE);
    }

    @Test
    void belowThirtyPercentTheAnimalIsCensoredAndAtThirtyItIsNot() {
        int below = EditGates.DEFAULTS.previewCensorBelow();
        assertEquals(30, below);

        assertTrue(EditPreview.isCensored(0, below));
        assertTrue(EditPreview.isCensored(29.99, below));
        assertFalse(EditPreview.isCensored(30, below));
        assertFalse(EditPreview.isCensored(100, below));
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
        ScreenRectangle wideBox = EditLayout.previewBox(false);
        ScreenRectangle narrowBox = EditLayout.previewBox(true);
        EditPreview.Fit wide =
                EditPreview.fit(wideBox, EditPreview.Stage.PREVIEW, TYRANNOSAURUS, PLAYER);
        EditPreview.Fit narrow =
                EditPreview.fit(narrowBox, EditPreview.Stage.PREVIEW, TYRANNOSAURUS, PLAYER);

        assertTrue(narrow.centreX() < wide.centreX());
        assertTrue(
                narrow.centreX() + TYRANNOSAURUS.width() / 2 * narrow.pixelsPerBlock()
                        <= EditLayout.panelBox().left());
        // The box narrows on the spring, and the animal stays in the middle of it.
        assertEquals(wideBox.right(), EditPreview.boxRight(0));
        assertEquals(narrowBox.right(), EditPreview.boxRight(1));
        int halfWay = EditPreview.boxRight(0.5F);
        assertTrue(halfWay < wideBox.right() && halfWay > narrowBox.right());
        assertEquals(wide.centreX(), PreviewView.middle(wideBox.left(), wideBox.right()));
        assertEquals(narrow.centreX(), PreviewView.middle(narrowBox.left(), narrowBox.right()));
    }

    @Test
    void whileAPanelIsOpenTheZoomCentresOnTheNarrowBox() {
        ScreenRectangle wideBox = EditLayout.previewBox(false);
        ScreenRectangle narrowBox = EditLayout.previewBox(true);
        int middle = PreviewView.middle(narrowBox.left(), narrowBox.right());
        PreviewView view = new PreviewView();
        // Zoomed toward the right side of the wide box, before the picker opens.
        for (int step = 0; step < 3; step++) {
            zoomAt(view, 1, wideBox.right() - 10, wideBox.top() + 50, wideBox);
        }

        // The box narrows: the pan is cut to it, so the zoomed preview still covers the box.
        clampPan(view, narrowBox);
        assertTrue(screenX(view, narrowBox.left(), narrowBox) <= narrowBox.left() + TOLERANCE);
        assertTrue(screenX(view, narrowBox.right(), narrowBox) >= narrowBox.right() - TOLERANCE);
        // A centred 4x zoom keeps the animal in the middle of the narrow box.
        view.centre();
        assertEquals(middle, view.screenX(middle, middle), TOLERANCE);
    }

    @Test
    void theInspectViewDrawsTheAnimalLargerAndStillWhole() {
        EditPreview.Fit box =
                EditPreview.fit(
                        EditLayout.previewBox(false),
                        EditPreview.Stage.PREVIEW,
                        BRACHIOSAURUS,
                        PLAYER);
        EditPreview.Fit fit =
                EditPreview.fit(INSPECT, EditPreview.Stage.INSPECT, BRACHIOSAURUS, PLAYER);

        assertTrue(fit.pixelsPerBlock() > box.pixelsPerBlock());
        assertTrue(fit.floorY() - BRACHIOSAURUS.height() * fit.pixelsPerBlock() >= INSPECT.top());
        assertTrue(fit.floorY() < INSPECT.bottom());
        // The odd width: the middle is a whole pixel, and the turning circle is inside the edges.
        assertEquals(Math.round(fit.centreX()), fit.centreX(), TOLERANCE);
        assertFitsAtEveryAngle(INSPECT, fit, BRACHIOSAURUS, EditPreview.Stage.INSPECT);
        EditPreview.Fit tyrannosaurus =
                EditPreview.fit(INSPECT, EditPreview.Stage.INSPECT, TYRANNOSAURUS, PLAYER);
        assertFitsAtEveryAngle(INSPECT, tyrannosaurus, TYRANNOSAURUS, EditPreview.Stage.INSPECT);
    }

    @Test
    void theWheelZoomsOneStepAtATimeFromOneToFourTimes() {
        PreviewView view = new PreviewView();
        ScreenRectangle window = EditLayout.previewBox(false);
        double x = window.left() + window.width() / 2.0;
        double y = window.top() + window.height() / 2.0;

        assertFalse(zoomAt(view, -1, x, y, window));
        assertTrue(zoomAt(view, 1, x, y, window));
        assertTrue(zoomAt(view, 1, x, y, window));
        assertTrue(zoomAt(view, 1, x, y, window));
        assertEquals(4, view.zoom());
        assertFalse(zoomAt(view, 1, x, y, window));
        assertEquals(PreviewView.MAX_ZOOM, view.zoom());
        assertTrue(zoomAt(view, -1, x, y, window));
        assertEquals(3, view.zoom());
        // A fast wheel gives two steps at once; the zoom stops at 1x.
        assertTrue(zoomAt(view, -2, x, y, window));
        assertEquals(1, view.zoom());
        assertTrue(zoomAt(view, 9, x, y, window));
        assertEquals(PreviewView.MAX_ZOOM, view.zoom());
    }

    @Test
    void aZoomKeepsThePointUnderThePointerInPlace() {
        PreviewView view = new PreviewView();
        ScreenRectangle window = EditLayout.previewBox(false);
        float pointerX = 150;
        float pointerY = 50;

        zoomAt(view, 1, pointerX, pointerY, window);
        assertEquals(pointerX, screenX(view, pointerX, window), TOLERANCE);
        assertEquals(pointerY, screenY(view, pointerY, window), TOLERANCE);
        // The point under the pointer at 2x stays there at 3x as well.
        zoomAt(view, 1, pointerX, pointerY, window);
        assertEquals(pointerX, screenX(view, pointerX, window), TOLERANCE);
        assertEquals(pointerY, screenY(view, pointerY, window), TOLERANCE);
    }

    @Test
    void aZoomAtTheEdgeShowsNothingPastThePreview() {
        PreviewView view = new PreviewView();
        for (ScreenRectangle window :
                new ScreenRectangle[] {EditLayout.previewBox(false), INSPECT}) {
            for (int step = 0; step < 3; step++) {
                zoomAt(view, 1, window.left() - 40, window.bottom() + 40, window);
            }
            assertTrue(screenX(view, window.left(), window) <= window.left() + TOLERANCE);
            assertTrue(screenX(view, window.right(), window) >= window.right() - TOLERANCE);
            assertTrue(screenY(view, window.top(), window) <= window.top() + TOLERANCE);
            assertTrue(screenY(view, window.bottom(), window) >= window.bottom() - TOLERANCE);
            // Back at 1x every point is where it was.
            zoomAt(view, -3, 0, 0, window);
            assertEquals(window.left(), screenX(view, window.left(), window), TOLERANCE);
            assertEquals(window.top(), screenY(view, window.top(), window), TOLERANCE);
        }
    }

    @Test
    void aDoubleClickResetsTheZoomAndTheTurn() {
        PreviewView view = new PreviewView();
        ScreenRectangle window = EditLayout.previewBox(false);
        zoomAt(view, 1, 150, 50, window);
        zoomAt(view, 1, 150, 50, window);
        view.drag(70);

        view.reset();
        assertEquals(PreviewView.MIN_ZOOM, view.zoom());
        assertEquals(CardModel.START_DEGREES, view.degrees(), TOLERANCE);
        assertEquals(150, screenX(view, 150, window), TOLERANCE);
        assertEquals(50, screenY(view, 50, window), TOLERANCE);
    }

    @Test
    void theZoomedGroupStaysInsideTheDrawnDepth() {
        for (EntityDimensions animal : new EntityDimensions[] {TYRANNOSAURUS, BRACHIOSAURUS}) {
            EditPreview.Fit fit =
                    EditPreview.fit(INSPECT, EditPreview.Stage.INSPECT, animal, PLAYER);
            float perBlock = fit.pixelsPerBlock() * PreviewView.MAX_ZOOM;
            float radius = animal.width() / 2 * perBlock;
            // The far side of the turning animal, and the near side of the player in front of it.
            float far = -radius;
            float near = radius + EditPreview.PLAYER_DRAWN_HALF_WIDTH * perBlock;
            for (int guiScale = 1; guiScale <= 8; guiScale++) {
                float depth =
                        GuiEntityGroupRenderer.depthRange(
                                (INSPECT.width() - 2) * guiScale,
                                (INSPECT.height() - 2) * guiScale);
                assertTrue(
                        near * guiScale <= depth, "The near side leaves the depth at " + guiScale);
                assertTrue(
                        far * guiScale >= -depth, "The far side leaves the depth at " + guiScale);
            }
        }
        // Vanilla's 1,000 px would cut a 4x Tyrannosaurus at GUI scale 4.
        EditPreview.Fit fit =
                EditPreview.fit(INSPECT, EditPreview.Stage.INSPECT, TYRANNOSAURUS, PLAYER);
        float radius = TYRANNOSAURUS.width() / 2 * fit.pixelsPerBlock() * PreviewView.MAX_ZOOM;
        assertTrue(radius * 4 > GuiEntityGroupRenderer.VANILLA_DEPTH);
    }

    private static boolean zoomAt(
            PreviewView view, double wheel, double x, double y, ScreenRectangle window) {
        return view.zoomAt(
                wheel, x, y, window.left(), window.top(), window.right(), window.bottom());
    }

    private static void clampPan(PreviewView view, ScreenRectangle window) {
        view.clampPan(window.left(), window.top(), window.right(), window.bottom());
    }

    private static float screenX(PreviewView view, float x, ScreenRectangle window) {
        return view.screenX(x, PreviewView.middle(window.left(), window.right()));
    }

    private static float screenY(PreviewView view, float y, ScreenRectangle window) {
        return view.screenY(y, PreviewView.middle(window.top(), window.bottom()));
    }

    /** The player's drawn arms stay inside the room, clear of its 1 px border. */
    private static void assertPlayerInside(ScreenRectangle room, EditPreview.Fit fit) {
        float arms = EditPreview.PLAYER_DRAWN_HALF_WIDTH * fit.pixelsPerBlock();
        assertTrue(
                fit.playerX() - arms >= room.left() + 1 - TOLERANCE,
                "The player's arms leave the room on the left: " + (fit.playerX() - arms));
        assertTrue(fit.playerX() + arms <= room.right() - 1 + TOLERANCE);
    }

    private static void assertFitsAtEveryAngle(
            ScreenRectangle box, EditPreview.Fit fit, EntityDimensions animal) {
        assertFitsAtEveryAngle(box, fit, animal, EditPreview.Stage.PREVIEW);
        assertEquals(box.bottom() - FLOOR_ABOVE_BOTTOM, fit.floorY(), TOLERANCE);
    }

    /** The turning animal's farthest point stays inside the box's border at every angle. */
    private static void assertFitsAtEveryAngle(
            ScreenRectangle box,
            EditPreview.Fit fit,
            EntityDimensions animal,
            EditPreview.Stage stage) {
        float reach = animal.width() / 2 * fit.pixelsPerBlock();
        for (int degrees = 0; degrees < 360; degrees++) {
            double x = fit.centreX() + reach * Math.cos(Math.toRadians(degrees));
            assertTrue(
                    x >= box.left() + 1 - TOLERANCE && x <= box.right() - 1 + TOLERANCE,
                    "The animal leaves the box at " + degrees + " degrees: x " + x);
        }
        float top = fit.floorY() - animal.height() * fit.pixelsPerBlock();
        int chipRow = stage == EditPreview.Stage.PREVIEW ? CHIP_ROW : 16;
        assertTrue(
                top >= box.top() + chipRow - TOLERANCE, "The animal reaches the chip row: " + top);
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
