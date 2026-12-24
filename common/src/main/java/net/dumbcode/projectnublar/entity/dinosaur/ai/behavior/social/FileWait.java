package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

/**
 * Whether a follower before a narrow place gets on along the trail. A yield to a mate starts the
 * stuck window of {@link FollowFormation.Headway} again. So a follower that yields, walks past the
 * opening and yields again was never stuck, and paced before its own free gap. Here such a wait in
 * pieces is as long as one in one piece may be ({@link ContextSteering#MAX_WAIT_TICKS}).
 *
 * <p>Pure; one per follower.
 */
final class FileWait {
    private final ProgressMonitor progress = new ProgressMonitor();
    private long lastLook = DinoGroup.UNSET;

    /** The time was over at a look at which the follower might not ask yet. */
    private boolean isOver;

    /**
     * One look, in each tick in which the follower wants to go on. A tick without a look, such as
     * one in which it waits for its turn in the file, begins a new wait.
     *
     * @param arc its place on the trail
     * @param isHeld whether it stands on purpose, and not for a mate that closes its way
     * @param mayAsk whether it may ask for a path in this tick; if not, the answer waits until then
     * @return whether it got no farther for the whole time; the time begins again then
     */
    boolean isTooLong(double arc, boolean isHeld, boolean mayAsk, long now) {
        if (this.lastLook != now - 1) {
            this.progress.reset(arc, now);
        }
        this.lastLook = now;
        boolean isOverNow =
                this.progress.update(arc, isHeld, now, ContextSteering.MAX_WAIT_TICKS);
        // The monitor notes this tick when it got on, or when a new wait began.
        this.isOver = isOverNow || this.isOver && this.progress.lastProgressTick() != now;
        if (!this.isOver || !mayAsk) {
            return false;
        }
        this.isOver = false;
        return true;
    }
}
