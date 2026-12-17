package net.dumbcode.projectnublar.client.sequencer.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import org.junit.jupiter.api.Test;

/** The hand on a preview (F1.4d, D910): the left button turns, the right button pans. */
class PreviewHandTest {
    private static final double TOLERANCE = 1.0e-3;
    private static final ScreenRectangle BOX = EditLayout.previewBox(false);
    private static final int MIDDLE_X = PreviewView.middle(BOX.left(), BOX.right());
    private static final int MIDDLE_Y = PreviewView.middle(BOX.top(), BOX.bottom());

    private final PreviewView view = new PreviewView();
    private int viewChanges;
    private final PreviewHand hand =
            new PreviewHand(this.view, new BoxWindow(), () -> this.viewChanges++);

    @Test
    void aRightPressDragAndReleasePansAndTurnsNothing() {
        assertTrue(this.hand.mouseScrolled(MIDDLE_X, MIDDLE_Y, 0, 4));
        assertEquals(2, this.view.zoom());
        assertEquals(1, this.viewChanges);
        MouseButtonEvent right = event(InputConstants.MOUSE_BUTTON_RIGHT);

        this.hand.onClick(right, false);
        assertFalse(this.hand.held());
        assertTrue(this.hand.mouseDragged(right, 12, -5));
        assertEquals(MIDDLE_X + 12, this.view.screenX(MIDDLE_X, MIDDLE_X), TOLERANCE);
        assertEquals(MIDDLE_Y - 5, this.view.screenY(MIDDLE_Y, MIDDLE_Y), TOLERANCE);
        assertEquals(CardModel.START_DEGREES, this.view.degrees(), TOLERANCE);

        // After the release a drag with no new press moves nothing.
        assertTrue(this.hand.mouseReleased(right));
        this.hand.mouseDragged(right, 12, -5);
        assertEquals(MIDDLE_X + 12, this.view.screenX(MIDDLE_X, MIDDLE_X), TOLERANCE);
    }

    @Test
    void aLeftDragTurnsAndPansNothing() {
        this.hand.mouseScrolled(MIDDLE_X, MIDDLE_Y, 0, 4);
        MouseButtonEvent left = event(InputConstants.MOUSE_BUTTON_LEFT);

        this.hand.onClick(left, false);
        assertTrue(this.hand.held());
        assertTrue(this.hand.mouseDragged(left, 12, -5));
        assertEquals(CardModel.START_DEGREES + 12, this.view.degrees(), TOLERANCE);
        assertEquals(MIDDLE_X, this.view.screenX(MIDDLE_X, MIDDLE_X), TOLERANCE);
        assertEquals(MIDDLE_Y, this.view.screenY(MIDDLE_Y, MIDDLE_Y), TOLERANCE);

        // A right press and release while the left button is down do not let go of the animal.
        MouseButtonEvent right = event(InputConstants.MOUSE_BUTTON_RIGHT);
        this.hand.onClick(right, false);
        this.hand.mouseReleased(right);
        assertTrue(this.hand.held());
        assertTrue(this.hand.mouseReleased(left));
        assertFalse(this.hand.held());
    }

    @Test
    void onlyALeftDoubleClickResetsTheView() {
        this.hand.mouseScrolled(MIDDLE_X, MIDDLE_Y, 0, 4);
        // Two quick pans are two right presses in the time of a double-click.
        this.hand.onClick(event(InputConstants.MOUSE_BUTTON_RIGHT), true);
        assertEquals(2, this.view.zoom());
        this.hand.onClick(event(InputConstants.MOUSE_BUTTON_LEFT), true);
        assertEquals(PreviewView.MIN_ZOOM, this.view.zoom());
        assertEquals(2, this.viewChanges);
    }

    private static MouseButtonEvent event(int button) {
        return new MouseButtonEvent(MIDDLE_X, MIDDLE_Y, new MouseButtonInfo(button, 0));
    }

    /** The wide preview of the Edit tab on a page at the screen's left top corner. */
    private static final class BoxWindow implements PreviewHand.Window {
        @Override
        public boolean isPointerOn(double mouseX, double mouseY) {
            return BOX.containsPoint((int) mouseX, (int) mouseY);
        }

        @Override
        public int left() {
            return BOX.left();
        }

        @Override
        public int top() {
            return BOX.top();
        }

        @Override
        public int right() {
            return BOX.right();
        }

        @Override
        public int bottom() {
            return BOX.bottom();
        }
    }
}
