package net.dumbcode.projectnublar.client.sequencer.screen;

import net.dumbcode.projectnublar.gui.motion.ExactSpring;

/**
 * The scroll state of a list of the Sequence tab: how far its rows are scrolled, the thumb of its
 * bar, and which row is at a place. The numbers are those of {@code slist} in the approved mock-up
 * {@code docs/mockups/2026-10-30-sequencer-m3e-mockup.html}: rows of 16 px with 2 px of room at
 * both ends for a species or gene list, and a thumb of 12 px or more. Scrolling eases to its new
 * place on a spring that never passes it; with reduced motion it moves at once.
 *
 * <p>Every y is in GUI pixels from the top of the list's view. Client thread only.
 */
final class ListScroll {
    private static final int LIST_PITCH = 16;
    private static final int LIST_ROOM = 2;
    private static final int MIN_THUMB_HEIGHT = 12;
    private static final int TRACK_INSET = 1;

    /** The mock-up's scroll spring. */
    private static final ExactSpring.Tuning EASE = new ExactSpring.Tuning(260, 1);

    private int viewHeight;

    /** The distance from one row to the next. */
    private final int pitch;

    /** The room above the first row and below the last. */
    private final int room;

    private final ExactSpring position = new ExactSpring(EASE, 0);
    private int rowCount;
    private double target;

    /**
     * Makes the scroll state of a species or gene list with no rows.
     *
     * @param viewHeight the height of the list's view in GUI pixels
     */
    ListScroll(int viewHeight) {
        this(viewHeight, LIST_PITCH, LIST_ROOM);
    }

    /**
     * Makes the scroll state of a list with no rows.
     *
     * @param viewHeight the height of the list's view in GUI pixels
     * @param pitch the distance from one row to the next
     * @param room the room above the first row and below the last
     */
    ListScroll(int viewHeight, int pitch, int room) {
        this.viewHeight = viewHeight;
        this.pitch = pitch;
        this.room = room;
    }

    /**
     * Sets the height of the list's view, and moves back when it is now scrolled past its end.
     *
     * @param viewHeight the height in GUI pixels
     */
    void setViewHeight(int viewHeight) {
        this.viewHeight = viewHeight;
        scrollTo(this.target);
    }

    /** Goes to the first row at once, for a list that now shows other things. */
    void reset() {
        this.target = 0;
        this.position.snap(0);
    }

    /** Sets how many rows the list has, and moves back when it is now scrolled past its end. */
    void setRowCount(int rowCount) {
        this.rowCount = rowCount;
        scrollTo(this.target);
    }

    private int contentHeight() {
        return this.rowCount * this.pitch + 2 * this.room;
    }

    /** Returns how far the list can scroll in GUI pixels; 0 when every row fits. */
    int maxOffset() {
        return Math.max(0, contentHeight() - this.viewHeight);
    }

    /** Returns true when the rows are taller than the view, so the list shows its bar. */
    boolean canScroll() {
        return maxOffset() > 0;
    }

    private void scrollTo(double offset) {
        this.target = Math.clamp(offset, 0.0, (double) maxOffset());
        this.position.set(this.target);
    }

    /**
     * Scrolls by the mouse wheel, one row for each step.
     *
     * @param steps the wheel steps, above 0 for a scroll up
     */
    void wheel(double steps) {
        scrollTo(this.target - steps * this.pitch);
    }

    /**
     * Scrolls so that the middle of the thumb is at a place: a press on the bar or a drag of it.
     *
     * @param y the pointer's y
     */
    void dragTo(double y) {
        int thumb = thumbHeight();
        scrollTo((y - thumb / 2.0) / (this.viewHeight - thumb) * maxOffset());
    }

    /**
     * Scrolls just far enough to show a whole row.
     *
     * @param row the row's index
     */
    void reveal(int row) {
        int highest = row * this.pitch;
        int lowest = (row + 1) * this.pitch + 2 * this.room - this.viewHeight;
        scrollTo(Math.clamp(this.target, Math.min(lowest, highest), highest));
    }

    /** Moves the scrolling on by one frame. */
    void step(double stepSeconds) {
        this.position.step(stepSeconds);
    }

    /** Returns the offset that the list scrolls to. */
    double target() {
        return this.target;
    }

    /** Returns the offset of this frame. */
    double offset() {
        return this.position.value();
    }

    /** Returns the top of a row at this frame, in steps of half a GUI pixel. */
    float rowTop(int row) {
        return Math.round((this.room + row * this.pitch - offset()) * 2) / 2F;
    }

    /** Returns the first row that shows at least in part; the row count when there is none. */
    int firstVisibleRow() {
        int first = (int) Math.floor((offset() - this.room) / this.pitch);
        return Math.clamp(first, 0, this.rowCount);
    }

    /** Returns the row after the last one that shows at least in part. */
    int endOfVisibleRows() {
        int end = (int) Math.floor((offset() + this.viewHeight - this.room) / this.pitch) + 1;
        return Math.clamp(end, 0, this.rowCount);
    }

    /** Returns the row at a place, or -1 for none. */
    int rowAt(double y) {
        if (y < 0 || y >= this.viewHeight) {
            return -1;
        }
        int row = (int) Math.floor((y + offset() - this.room) / this.pitch);
        return row >= 0 && row < this.rowCount ? row : -1;
    }

    /** Returns the height of the bar's track; it starts 1 px below the top of the view. */
    int trackHeight() {
        return this.viewHeight - 2 * TRACK_INSET;
    }

    /** Returns the length of the thumb: the share of the rows that shows. */
    int thumbHeight() {
        double share = (double) this.viewHeight / contentHeight();
        int height = (int) Math.round(this.viewHeight * share);
        return Math.clamp(height, MIN_THUMB_HEIGHT, trackHeight());
    }

    /**
     * Returns the top of the thumb for an offset.
     *
     * @param offset the offset, 0 to {@link #maxOffset}
     */
    int thumbTop(double offset) {
        int max = maxOffset();
        double share = max == 0 ? 0 : offset / max;
        return TRACK_INSET + (int) Math.round((trackHeight() - thumbHeight()) * share);
    }
}
