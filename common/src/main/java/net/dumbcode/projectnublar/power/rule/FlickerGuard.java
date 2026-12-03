package net.dumbcode.projectnublar.power.rule;

/**
 * The flicker guard of one power network: after {@value #FLIPS_TO_HOLD} flips of the network's
 * {@code powered} flag within {@value #WINDOW_TICKS} ticks, the network stays unpowered for {@value
 * #HOLD_TICKS} ticks. So a network at its limit does not flip every tick.
 *
 * <p>Game-thread-only and not thread-safe. Game times passed in must not go back. Allocates nothing
 * after construction.
 */
public final class FlickerGuard {

    /** The flips that start a hold when they fall within {@link #WINDOW_TICKS}. */
    public static final int FLIPS_TO_HOLD = 4;

    /** The span of game time in which {@link #FLIPS_TO_HOLD} flips start a hold. */
    public static final int WINDOW_TICKS = 100;

    /** How long a hold keeps the network unpowered. */
    public static final int HOLD_TICKS = 100;

    /** The game times of the last flips, a ring of {@link #FLIPS_TO_HOLD} entries. */
    private final long[] flipTimes = new long[FLIPS_TO_HOLD];

    private int flipCount;
    private int nextFlip;
    private long holdEndTime = Long.MIN_VALUE;

    /** Creates a guard with no flips and no hold. */
    public FlickerGuard() {
        // Nothing to set: the fields start with no flips and no hold.
    }

    /**
     * Records one change of the network's {@code powered} flag. When it is the {@value
     * #FLIPS_TO_HOLD}th flip within {@value #WINDOW_TICKS} ticks, a hold of {@value #HOLD_TICKS}
     * ticks starts at {@code gameTime}.
     *
     * @param gameTime the level's game time of the flip
     */
    public void recordFlip(long gameTime) {
        this.flipTimes[this.nextFlip] = gameTime;
        this.nextFlip = (this.nextFlip + 1) % FLIPS_TO_HOLD;
        if (this.flipCount < FLIPS_TO_HOLD) {
            this.flipCount++;
        }
        // Once the ring is full, the slot after the newest flip holds the oldest of the last four.
        if (this.flipCount == FLIPS_TO_HOLD
                && gameTime - this.flipTimes[this.nextFlip] < WINDOW_TICKS) {
            this.holdEndTime = gameTime + HOLD_TICKS;
        }
    }

    /**
     * Returns whether the guard holds the network unpowered at {@code gameTime}.
     *
     * @param gameTime the level's game time
     * @return {@code true} from the flip that started a hold until {@value #HOLD_TICKS} ticks later
     */
    public boolean isHolding(long gameTime) {
        return gameTime < this.holdEndTime;
    }

    @Override
    public String toString() {
        return "FlickerGuard[flips=" + this.flipCount + ", holdEndTime=" + this.holdEndTime + "]";
    }
}
