package net.dumbcode.projectnublar.entity.dinosaur.ai.task;

import net.minecraft.SharedConstants;

/**
 * The clock of one drink: whole rounds of the drink clip, and what the animal drinks in them.
 *
 * <p>The clip loops, so only the first round has the blend into it. The blend gives no water. For
 * the game thread only.
 */
final class DrinkRounds {
    /** The tick of the first frame of the round that runs. In the blend it is still to come. */
    private long roundStart;

    private int clipTicks;

    /**
     * Starts a drink, also when an earlier one still runs.
     *
     * @param now the game time
     * @param firstTicks the ticks of the first round: the blend into the clip and the clip
     * @param clipTicks the ticks of each later round: the clip alone
     */
    void start(long now, int firstTicks, int clipTicks) {
        this.roundStart = now + firstTicks - clipTicks;
        this.clipTicks = clipTicks;
    }

    /** Returns whether the clip of the round has played to its end. */
    boolean isRoundEnd(long now) {
        return now >= this.roundStart + this.clipTicks;
    }

    /**
     * Returns the thirst points for the ticks that the clip played in this round, and starts the
     * next round at {@code now}: no tick is paid twice.
     *
     * @param now the game time
     * @param maxThirst the thirst bar of the animal when it is full
     * @param secondsToFull the clip time that fills an empty bar
     */
    float sip(long now, float maxThirst, double secondsToFull) {
        int played = Math.clamp(now - this.roundStart, 0, this.clipTicks);
        this.roundStart = now;
        return (float) (maxThirst * played / (SharedConstants.TICKS_PER_SECOND * secondsToFull));
    }
}
