package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

/**
 * Stuck detection (spec "Stuck and re-path"): stuck means less than {@link #MIN_PROGRESS} blocks of
 * progress in one window ({@link #windowTicks}: {@link #WINDOW_TICKS}, longer for a slow animal) while not
 * waiting. Progress is a number that grows as the member
 * gets on: the arc on the trail in travel, minus the distance to the spot in graze. Waiting (held back on
 * purpose, or yielding to members) restarts the window. Reports once per window. A stuck report restarts
 * the window but does not count as progress: {@link #lastProgressTick()} keeps the tick of the last real
 * progress, wait or reset, so a member that stays stuck is visible to checks. All times are game time, never a
 * count of calls: a member that ticks with gaps is judged by the time that passed. Pure; one per follower.
 */
final class ProgressMonitor {

    /** The window of an animal at {@link #TUNED_ATTRIBUTE} or faster. */
    static final int WINDOW_TICKS = 40;
    /** The longest window, however slow the animal is. */
    static final int MAX_WINDOW_TICKS = 120;
    /** The {@code MOVEMENT_SPEED} that {@link #WINDOW_TICKS} is tuned for. */
    private static final double TUNED_ATTRIBUTE = 0.25D;
    static final double MIN_PROGRESS = 0.5D;

    private double baseline = Double.NaN;
    private long baselineTick;
    /** The ticks of this window in which the animal turned ({@link #holdForTurn}). */
    private int turnTicks;
    private long lastProgressTick;

    /**
     * The window for an animal with this {@code MOVEMENT_SPEED}: as much longer than {@link #WINDOW_TICKS} as the
     * animal's own ground speed is slower than the one at {@link #TUNED_ATTRIBUTE}, rounded up. A slow follower that
     * walks to the trail from the side is then not called stuck on its way.
     */
    static int windowTicks(double attribute) {
        if (attribute >= TUNED_ATTRIBUTE) {
            return WINDOW_TICKS;
        }
        double slower = GroundSpeed.groundSpeed(1D, TUNED_ATTRIBUTE) / GroundSpeed.groundSpeed(1D, attribute);
        return (int) Math.min(MAX_WINDOW_TICKS, Math.ceil(WINDOW_TICKS * slower));
    }

    /** Starts a new window at {@code measure}; with NaN the next {@link #update} sets the baseline. */
    void reset(double measure, long now) {
        this.baseline = measure;
        this.baselineTick = now;
        this.turnTicks = 0;
        this.lastProgressTick = now;
    }

    /**
     * Stops the window for this tick, because the animal turns and gets no further. At most
     * {@link TurnGate#HALF_TURN_TICKS} in one window: an animal that turns to and fro is stuck all the same.
     */
    void holdForTurn() {
        if (this.turnTicks < TurnGate.HALF_TURN_TICKS) {
            this.turnTicks++;
            this.baselineTick++;
        }
    }

    /**
     * @param windowTicks the length of the window ({@link #windowTicks})
     * @return {@code true} if the member is stuck; the window then restarts
     */
    boolean update(double measure, boolean waiting, long now, int windowTicks) {
        if (Double.isNaN(this.baseline) || waiting || measure - this.baseline >= MIN_PROGRESS) {
            reset(measure, now);
            return false;
        }
        if (now - this.baselineTick >= windowTicks) {
            this.baseline = measure;
            this.baselineTick = now;
            this.turnTicks = 0;
            return true;
        }
        return false;
    }

    /** The tick of the last real progress, wait or reset; a stuck window restart does not move it. */
    long lastProgressTick() {
        return this.lastProgressTick;
    }
}
