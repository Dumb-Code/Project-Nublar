package net.dumbcode.projectnublar.entity.dinosaur.ai.task;

/**
 * The clock of one meal: whole rounds of the eat clip, and a bite each {@link #BITE_TICKS} ticks of
 * clip time.
 *
 * <p>The bites are counted from the first frame of the clip and go on across the rounds, so a clip
 * of any length gives one bite each 3 seconds. The blend into the clip holds no bite.
 *
 * <p>A caller need not ask in every tick: one that comes late gets each bite that fell due since it
 * asked last, and it finds the end of a round that has passed. A clock that was never started is
 * over. For the game thread only.
 */
public final class MealRounds {
    /** The clip time from one bite to the next, in ticks. */
    public static final int BITE_TICKS = 60;

    /**
     * The ticks that an animal stands still before its caller starts the meal (start value). A
     * client gets a position in pieces of 3 ticks, so the clip never starts on a body that still
     * glides.
     */
    public static final int SETTLE_TICKS = 3;

    /** {@link #endTick} of a meal that nobody ended yet. */
    private static final long NO_END = Long.MAX_VALUE;

    /** {@link #endTick} of a meal that is over at any time. */
    private static final long ENDED = Long.MIN_VALUE;

    /** The tick of the first frame of the clip, after the blend into it. */
    private long clipStart;

    private int clipTicks = 1;

    /** The game time of the next bite. */
    private long nextBite;

    private long endTick = ENDED;

    /**
     * Starts a meal, also when an earlier one still runs.
     *
     * @param now the game time
     * @param firstTicks the ticks of the first round: the blend into the clip and the clip
     * @param clipTicks the ticks of each later round: the clip alone
     * @throws IllegalArgumentException if the clip has no length or is longer than the first round
     */
    public void start(long now, int firstTicks, int clipTicks) {
        if (clipTicks < 1 || firstTicks < clipTicks) {
            throw new IllegalArgumentException(
                    "No round of " + clipTicks + " ticks with a first round of " + firstTicks);
        }

        this.clipStart = now + firstTicks - clipTicks;
        this.clipTicks = clipTicks;
        this.nextBite = this.clipStart + BITE_TICKS;
        this.endTick = NO_END;
    }

    /**
     * Returns how many bites fell due up to {@code now} that no earlier call returned. Each bite
     * comes out once: the caller lands it, or it is lost. There is none after {@link #finish} or a
     * stop.
     *
     * @param now the game time
     */
    public int bitesDue(long now) {
        if (this.endTick != NO_END || now < this.nextBite) {
            return 0;
        }
        int due = 1 + (int) ((now - this.nextBite) / BITE_TICKS);
        this.nextBite += (long) due * BITE_TICKS;
        return due;
    }

    /**
     * Ends the bites, because the animal is full or ate the last piece. The round that runs at
     * {@code now} plays to its end, and then the meal is over. In the last tick of a round, that is
     * this tick. Does nothing when the meal already ends or is over.
     *
     * @param now the game time
     */
    public void finish(long now) {
        if (this.endTick != NO_END) {
            return;
        }

        long rounds = Math.max(1, Math.ceilDiv(now - this.clipStart, this.clipTicks));
        this.endTick = this.clipStart + rounds * this.clipTicks;
    }

    /**
     * Ends the meal at once, in the middle of a round, because its food is gone or out of reach.
     */
    public void stop() {
        this.endTick = ENDED;
    }

    /**
     * Returns whether the meal is over: after {@link #stop}, and from the end of the round in which
     * {@link #finish} was called.
     */
    public boolean isOver(long now) {
        return now >= this.endTick;
    }
}
