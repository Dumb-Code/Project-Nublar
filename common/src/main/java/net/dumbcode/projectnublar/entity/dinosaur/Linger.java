package net.dumbcode.projectnublar.entity.dinosaur;

import net.minecraft.util.InclusiveRange;
import net.minecraft.util.RandomSource;

/**
 * Holds the next stroll of an animal with no herd: it stays where it drank or ate, and it stands
 * for a while between two strolls. A walk with a reason, such as to water, a hunt or a flight, does
 * not ask it.
 *
 * <p>One object per animal, for the server's game thread. It is not saved: after a load the pause
 * starts again.
 */
public final class Linger {
    /** The shortest pause between two strolls, in ticks. Temporary: F2.3 removes it. */
    public static final int PAUSE_MIN_TICKS = 200;

    /** The longest pause between two strolls, in ticks. Temporary: F2.3 removes it. */
    public static final int PAUSE_MAX_TICKS = 600;

    /** The game time at which every stay and the pause are over. */
    private long until;

    /** Whether the pause after the last stroll is drawn. */
    private boolean isPauseDrawn;

    /** The game time of the last yes of {@link #mayStroll}. */
    private long lastYes = Long.MIN_VALUE;

    /**
     * Keeps the animal where it is until {@code now + ticks}, or longer when it already stays
     * longer.
     *
     * @param now the game time
     * @param ticks how long it stays at least
     */
    public void stayFor(long now, int ticks) {
        this.until = Math.max(this.until, now + ticks);
    }

    /**
     * Keeps the animal where it is for a time between two numbers of its species, or longer when it
     * already stays longer.
     *
     * @param now the game time
     * @param ticks the least and the most ticks
     * @param random where the time is drawn from
     */
    public void stayFor(long now, InclusiveRange<Integer> ticks, RandomSource random) {
        this.stayFor(
                now, random.nextIntBetweenInclusive(ticks.minInclusive(), ticks.maxInclusive()));
    }

    /**
     * Lets the next stroll start with no pause, because the last one led nowhere: it was over
     * before its first step. A stay at food or water goes on.
     */
    public void skipPause() {
        // It counts as drawn, and no time is added for it.
        this.isPauseDrawn = true;
    }

    /**
     * Returns whether a stroll may start now. Ask it only when the animal has no walk target and
     * nothing else stops a stroll: the first ask after a stroll starts the pause and says no. An
     * ask in the tick after a yes is no new stroll: the animal found no place to go to, which is
     * common, and may try again at once.
     *
     * @param now the game time
     * @param random where the length of the pause is drawn from, one time for each pause
     */
    public boolean mayStroll(long now, RandomSource random) {
        // Temporary: F2.3 removes the pause. Then this is only "every stay is over".
        boolean triesAgain = now == this.lastYes + 1;
        if (!this.isPauseDrawn && !triesAgain) {
            this.isPauseDrawn = true;
            this.stayFor(now, random.nextIntBetweenInclusive(PAUSE_MIN_TICKS, PAUSE_MAX_TICKS));
        }
        if (now < this.until) {
            return false;
        }
        this.isPauseDrawn = false;
        this.lastYes = now;
        return true;
    }
}
