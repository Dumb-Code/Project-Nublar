package net.dumbcode.projectnublar.client.sequencer.screen;

import net.minecraft.util.Mth;

/**
 * The player's hand on the preview: the turn, the zoom and the pan of the zoom. A point of the
 * unzoomed preview draws at the window's middle plus the pan plus the zoom times its distance from
 * that middle. At 1x there is no pan; at a larger zoom the pan never shows anything past the edges
 * of the zoomed preview. Not thread-safe: the client thread only.
 */
final class PreviewView {
    /** The smallest and the largest zoom (D811). */
    static final int MIN_ZOOM = 1;

    static final int MAX_ZOOM = 4;

    /**
     * The zoom that one step of the wheel adds or takes: a small step (F1.4d). No source sets the
     * value: a guess. A quarter is exact in a float, so the steps meet 1x, 2x, 3x and 4x.
     */
    static final float ZOOM_STEP = 0.25F;

    /** How far a drag turns the animal. No source sets it: a technical default. */
    static final double DRAG_DEGREES_PER_PIXEL = 1;

    private double degrees = CardModel.START_DEGREES;
    private float zoom = MIN_ZOOM;
    private float panX;
    private float panY;

    /** True while the player paused the slow turn; a reset keeps it, and nothing saves it. */
    private boolean paused;

    /** Returns the whole-pixel middle between two edges: the left or upper one of two. */
    static int middle(int low, int high) {
        return low + (high - low) / 2;
    }

    /** Returns the animal's turn in degrees, 0 to 360. */
    double degrees() {
        return this.degrees;
    }

    /** Returns the zoom, 1 to 4; exactly {@link #MIN_ZOOM} when the preview is not zoomed. */
    float zoom() {
        return this.zoom;
    }

    /** Returns the zoom as a zoom chip writes it: "2", "1.5" or "1.25". */
    String zoomText() {
        int whole = (int) this.zoom;
        return whole == this.zoom ? Integer.toString(whole) : Float.toString(this.zoom);
    }

    /** Returns true while the player paused the slow turn; a drag still turns the animal. */
    boolean isPaused() {
        return this.paused;
    }

    /** Pauses the slow turn, or lets it go on. */
    void setPaused(boolean paused) {
        this.paused = paused;
    }

    /** Turns the animal slowly by a frame's time in seconds, at the info card's speed. */
    void turn(double seconds) {
        this.degrees = wrap(this.degrees + seconds * CardModel.TURN_DEGREES_PER_SECOND);
    }

    /** Turns the animal by hand: the pointer moved that many GUI pixels to the right. */
    void drag(double pixels) {
        this.degrees = wrap(this.degrees + pixels * DRAG_DEGREES_PER_PIXEL);
    }

    private static double wrap(double degrees) {
        double wrapped = degrees % 360;
        return wrapped < 0 ? wrapped + 360 : wrapped;
    }

    /**
     * Zooms in or out toward the pointer, one {@link #ZOOM_STEP} for each step of the wheel: the
     * point of the preview under the pointer stays under it, unless that would show past the zoomed
     * preview's edges.
     *
     * @param wheel the wheel's turn; above 0 zooms in, below 0 out
     * @param pointerX the pointer's x, in the pixels of the window's edges
     * @param pointerY the pointer's y, in the pixels of the window's edges
     * @param left the window's left edge
     * @param top the window's top edge
     * @param right the window's right edge
     * @param bottom the window's bottom edge
     * @return true when the zoom changed
     */
    boolean zoomAt(
            double wheel,
            double pointerX,
            double pointerY,
            int left,
            int top,
            int right,
            int bottom) {
        if (wheel == 0) {
            return false;
        }
        // A fast wheel can give more than one step at once; a fine one gives less.
        float change = ZOOM_STEP * Math.max(1, Math.round(Math.abs(wheel)));
        float next = Mth.clamp(this.zoom + (wheel > 0 ? change : -change), MIN_ZOOM, MAX_ZOOM);
        if (next == this.zoom) {
            return false;
        }
        int middleX = middle(left, right);
        int middleY = middle(top, bottom);
        float pointX = (float) (pointerX - middleX - this.panX) / this.zoom;
        float pointY = (float) (pointerY - middleY - this.panY) / this.zoom;
        this.panX = (float) (pointerX - middleX) - next * pointX;
        this.panY = (float) (pointerY - middleY) - next * pointY;
        this.zoom = next;
        clampPan(left, top, right, bottom);
        return true;
    }

    /**
     * Moves the zoomed preview by hand, up to its edges; at 1x it stays in its place (D910).
     *
     * @param dx how far the pointer moved to the right
     * @param dy how far the pointer moved down
     * @param left the window's left edge
     * @param top the window's top edge
     * @param right the window's right edge
     * @param bottom the window's bottom edge
     */
    void pan(double dx, double dy, int left, int top, int right, int bottom) {
        this.panX += (float) dx;
        this.panY += (float) dy;
        clampPan(left, top, right, bottom);
    }

    /**
     * Cuts the pan so the zoomed preview still covers a window: call it when the window changes, as
     * the box does on its spring toward a panel.
     */
    void clampPan(int left, int top, int right, int bottom) {
        float grown = this.zoom - 1;
        int middleX = middle(left, right);
        int middleY = middle(top, bottom);
        this.panX = Mth.clamp(this.panX, -grown * (right - middleX), grown * (middleX - left));
        this.panY = Mth.clamp(this.panY, -grown * (bottom - middleY), grown * (middleY - top));
    }

    /** Puts the zoomed preview back in the middle of its window; the zoom stays. */
    void centre() {
        this.panX = 0;
        this.panY = 0;
    }

    /**
     * Goes back to the start: no zoom and the start angle (a double-click, a new animal). A paused
     * turn stays paused.
     */
    void reset() {
        this.degrees = CardModel.START_DEGREES;
        this.zoom = MIN_ZOOM;
        centre();
    }

    /** Returns where the x of a point of the unzoomed preview draws, about a middle. */
    float screenX(float x, int middleX) {
        return middleX + this.panX + this.zoom * (x - middleX);
    }

    /** Returns where the y of a point of the unzoomed preview draws, about a middle. */
    float screenY(float y, int middleY) {
        return middleY + this.panY + this.zoom * (y - middleY);
    }
}
