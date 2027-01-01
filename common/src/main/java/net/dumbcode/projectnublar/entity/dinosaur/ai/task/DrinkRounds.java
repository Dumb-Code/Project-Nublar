package net.dumbcode.projectnublar.entity.dinosaur.ai.task;

import net.minecraft.SharedConstants;

/**
 * The clock of one drink: whole rounds of the drink clip, and what the animal drinks in them.
 *
 * <p>The clip loops, so only the first round has the blend into it. The blend gives no water. The
 * rounds end where the clip ends at a client: a caller that comes late for one end does not move
 * the next. For the game thread only.
 */
final class DrinkRounds {
    /** The tick up to which the clip is paid. In the blend its first frame is still to come. */
    private long paidUntil;

    /** The tick of the last frame of the round that runs. */
    private long roundEnd;

    private int clipTicks;

    /**
     * Starts a drink, also when an earlier one still runs.
     *
     * @param now the game time
     * @param firstTicks the ticks of the first round: the blend into the clip and the clip
     * @param clipTicks the ticks of each later round: the clip alone
     */
    void start(long now, int firstTicks, int clipTicks) {
        this.paidUntil = now + firstTicks - clipTicks;
        this.roundEnd = now + firstTicks;
        this.clipTicks = clipTicks;
    }

    /** Returns whether the clip of the round has played to its end. */
    boolean isRoundEnd(long now) {
        return now >= this.roundEnd;
    }

    /**
     * Returns the thirst points for all ticks that the clip played since the last sip, a full bar
     * at most. No tick is paid twice. When the round is over, the next one runs.
     *
     * @param now the game time
     * @param maxThirst the thirst bar of the animal when it is full
     * @param secondsToFull the clip time that fills an empty bar
     */
    float sip(long now, float maxThirst, double secondsToFull) {
        long played = Math.max(0, now - this.paidUntil);
        this.paidUntil += played;
        while (this.roundEnd <= now) {
            this.roundEnd += this.clipTicks;
        }
        double points = maxThirst * played / (SharedConstants.TICKS_PER_SECOND * secondsToFull);
        return (float) Math.min(maxThirst, points);
    }
}
