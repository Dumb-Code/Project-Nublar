package net.dumbcode.projectnublar.entity.dinosaur.animation;

import net.dumbcode.projectnublar.api.animation.IdleHabits;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

/**
 * When one standing animal is calm, and when it acts. It is calm for a time that its species gives
 * ({@link IdleHabits}). Then it does one act, such as a sniff, from its start to its end, and it is
 * calm again. It never does one of its last two acts while it has a third one.
 *
 * <p>It draws the length of a calm time once, when that time begins. No act comes in the moment in
 * which the animal stops walking or doing something else: {@link #stop} says that something else
 * plays, and what follows is a whole calm time.
 *
 * <p>Pure: the caller gives the clock, the dice and the lengths of the clips. An idle is named by
 * its index in {@link AnimationChoice#IDLE}, and the main idle is the calm. Not thread-safe.
 */
final class IdleRhythm {
    /** The idle of now. */
    private int idle = AnimationChoice.MAIN_IDLE;

    /** Whether the idle of now has an end yet. */
    private boolean isRunning;

    private long endsAt;
    private int lastAct = AnimationChoice.NO_ACT;
    private int actBeforeLast = AnimationChoice.NO_ACT;

    /**
     * Something else plays, or only the main idle may play: the calm time begins with the first
     * {@link #next} after it.
     */
    void stop() {
        this.idle = AnimationChoice.MAIN_IDLE;
        this.isRunning = false;
    }

    /**
     * The animal comes back into view. When its calm time ran out while nobody saw it, it is calm
     * for a whole new time from the next {@link #next}. A calm time that still runs goes on, and so
     * does an act.
     *
     * @param now the age of the animal, in ticks
     */
    void renewCalm(long now) {
        if (this.idle == AnimationChoice.MAIN_IDLE && now >= this.endsAt) {
            this.isRunning = false;
        }
    }

    /**
     * An act begins that the animal did not pick, such as the way down from two legs after a walk.
     *
     * @param act the act, one of {@link AnimationChoice#IDLE}
     * @param endsAt the age of the animal at which it is over, in ticks
     */
    void begin(int act, long endsAt) {
        this.idle = act;
        this.isRunning = true;
        this.endsAt = endsAt;
    }

    /** Returns the ticks until the idle of now is over; 0 or less when it is. */
    long ticksLeft(long now) {
        return this.isRunning ? this.endsAt - now : 0;
    }

    /** Returns the idle of the last {@link #next}, or the main idle after a {@link #stop}. */
    int current() {
        return this.idle;
    }

    /**
     * Returns the idle to play now. The caller asks in each frame in which the animal stands.
     *
     * @param now the age of the animal, in ticks
     * @param blendTicks the least blend into an act that begins now
     * @param available the idles that the model has
     * @param actTicks the ticks of each idle, by its index, without the blend into it
     * @param habits the calm time and the weights of the species
     * @return the main idle, also for a model that has none, or one of {@code available}
     */
    int next(
            long now,
            int blendTicks,
            int[] available,
            int[] actTicks,
            IdleHabits habits,
            RandomSource random) {
        if (this.isRunning && now < this.endsAt) {
            return this.idle;
        }

        boolean wasCalm = this.isRunning && this.idle == AnimationChoice.MAIN_IDLE;
        int act = AnimationChoice.NO_ACT;
        if (wasCalm) {
            act =
                    AnimationChoice.pickIdle(
                            available,
                            habits,
                            this.lastAct,
                            this.actBeforeLast,
                            random.nextDouble());
        }

        this.isRunning = true;
        if (act == AnimationChoice.NO_ACT) {
            this.idle = AnimationChoice.MAIN_IDLE;
            int least = habits.calmTicks().minInclusive();
            this.endsAt = now + Mth.nextInt(random, least, habits.calmTicks().maxInclusive());
            return this.idle;
        }
        this.idle = act;
        this.actBeforeLast = this.lastAct;
        this.lastAct = act;
        int blend = Math.max(blendTicks, AnimationChoice.IDLE.entryTicks(act));
        this.endsAt = now + blend + actTicks[act];
        return act;
    }
}
