package net.dumbcode.projectnublar.client.sequencer.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.client.gui.navigation.ScreenRectangle;
import org.junit.jupiter.api.Test;

/** The zoom in small steps, the pan by hand and the slow turn of a preview (F1.4d, D910). */
class PreviewViewTest {
    private static final double TOLERANCE = 1.0e-3;

    /** The wide preview of the Edit tab, and a pointer in it off its middle. */
    private static final ScreenRectangle WINDOW = EditLayout.previewBox(false);

    private static final float POINTER_X = 150;
    private static final float POINTER_Y = 50;

    @Test
    void theWheelZoomsAQuarterStepAtATimeFromOneToFourTimes() {
        PreviewView view = new PreviewView();

        assertFalse(zoomAt(view, -1));
        assertTrue(zoomAt(view, 1));
        assertEquals(1.25F, view.zoom());
        assertEquals("1.25", view.zoomText());
        assertTrue(zoomAt(view, 1));
        assertEquals("1.5", view.zoomText());
        // A fast wheel gives two steps at once, a fine one gives a whole step.
        assertTrue(zoomAt(view, 2));
        assertEquals(2, view.zoom());
        assertEquals("2", view.zoomText());
        assertTrue(zoomAt(view, -0.3));
        assertEquals(1.75F, view.zoom());

        assertTrue(zoomAt(view, 99));
        assertEquals(PreviewView.MAX_ZOOM, view.zoom());
        assertFalse(zoomAt(view, 1));
        assertTrue(zoomAt(view, -1));
        assertEquals(3.75F, view.zoom());
        // Back to 1x exactly: the ring and the zoom chip compare with it.
        assertTrue(zoomAt(view, -99));
        assertEquals(PreviewView.MIN_ZOOM, view.zoom());
    }

    @Test
    void aQuarterStepKeepsThePointUnderThePointerInPlace() {
        PreviewView view = new PreviewView();
        zoomAt(view, 1);
        assertEquals(1.25F, view.zoom());
        assertEquals(POINTER_X, screenX(view, POINTER_X), TOLERANCE);
        assertEquals(POINTER_Y, screenY(view, POINTER_Y), TOLERANCE);

        zoomAt(view, 6);
        assertEquals(2.75F, view.zoom());
        assertEquals(POINTER_X, screenX(view, POINTER_X), TOLERANCE);
        assertEquals(POINTER_Y, screenY(view, POINTER_Y), TOLERANCE);
    }

    @Test
    void aPanMovesThePictureAndStopsAtTheEdgesOfTheZoomedPreview() {
        PreviewView view = new PreviewView();
        zoomAt(view, 4);
        float x = screenX(view, POINTER_X);
        float y = screenY(view, POINTER_Y);

        pan(view, 7.5, -4);
        assertEquals(x + 7.5, screenX(view, POINTER_X), TOLERANCE);
        assertEquals(y - 4, screenY(view, POINTER_Y), TOLERANCE);

        // Far to the right and down: the left top corner of the preview stops at the window's.
        pan(view, 10_000, 10_000);
        assertEquals(WINDOW.left(), screenX(view, WINDOW.left()), TOLERANCE);
        assertEquals(WINDOW.top(), screenY(view, WINDOW.top()), TOLERANCE);
        pan(view, -10_000, -10_000);
        assertEquals(WINDOW.right(), screenX(view, WINDOW.right()), TOLERANCE);
        assertEquals(WINDOW.bottom(), screenY(view, WINDOW.bottom()), TOLERANCE);
    }

    @Test
    void atOneTimesAPanDoesNothing() {
        PreviewView view = new PreviewView();
        pan(view, 30, -20);
        assertEquals(POINTER_X, screenX(view, POINTER_X), TOLERANCE);
        assertEquals(POINTER_Y, screenY(view, POINTER_Y), TOLERANCE);

        // The same pan at 2x moves the picture.
        zoomAt(view, 4);
        pan(view, 30, -20);
        assertEquals(POINTER_X + 30, screenX(view, POINTER_X), TOLERANCE);
        assertEquals(POINTER_Y - 20, screenY(view, POINTER_Y), TOLERANCE);
    }

    @Test
    void aQuarterTurnTakesThreeSeconds() {
        PreviewView view = new PreviewView();

        view.turn(3);
        assertEquals(CardModel.START_DEGREES + 90, view.degrees(), TOLERANCE);
        view.turn(6);
        assertEquals(CardModel.START_DEGREES + 90 + 180, view.degrees(), TOLERANCE);
        // A whole turn comes back to the same angle.
        view.turn(12);
        assertEquals(CardModel.START_DEGREES + 90 + 180, view.degrees(), TOLERANCE);
    }

    @Test
    void aPausedViewStillTurnsByHand() {
        PreviewView view = new PreviewView();
        assertFalse(view.isPaused());
        view.setPaused(true);

        view.drag(30);
        assertEquals(CardModel.START_DEGREES + 30, view.degrees(), TOLERANCE);

        // A double-click or a new animal starts the view again and keeps the pause.
        view.reset();
        assertEquals(CardModel.START_DEGREES, view.degrees(), TOLERANCE);
        assertTrue(view.isPaused());
        view.setPaused(false);
        assertFalse(view.isPaused());
    }

    private static boolean zoomAt(PreviewView view, double wheel) {
        return view.zoomAt(
                wheel,
                POINTER_X,
                POINTER_Y,
                WINDOW.left(),
                WINDOW.top(),
                WINDOW.right(),
                WINDOW.bottom());
    }

    private static void pan(PreviewView view, double dx, double dy) {
        view.pan(dx, dy, WINDOW.left(), WINDOW.top(), WINDOW.right(), WINDOW.bottom());
    }

    private static float screenX(PreviewView view, float x) {
        return view.screenX(x, PreviewView.middle(WINDOW.left(), WINDOW.right()));
    }

    private static float screenY(PreviewView view, float y) {
        return view.screenY(y, PreviewView.middle(WINDOW.top(), WINDOW.bottom()));
    }
}
