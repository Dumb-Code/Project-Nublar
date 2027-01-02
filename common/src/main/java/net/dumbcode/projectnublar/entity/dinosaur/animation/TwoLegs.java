package net.dumbcode.projectnublar.entity.dinosaur.animation;

import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.object.LoopType;
import com.geckolib.cache.animation.Animation;
import com.geckolib.cache.animation.BakedAnimations;
import org.jetbrains.annotations.Nullable;

/**
 * The clips of an animal that stands and walks on four legs and goes up on two: the Parasaurolophus
 * (D1238). It runs on two legs, slows down from a run on two, and now and then takes a calm walk on
 * two; the server decides on how many legs it goes ({@code FootSteps}). While it stands it
 * sometimes goes up to look around: it rises, looks for a while, and comes down again.
 *
 * <p>A model file gives its animal this by the clips that it has. Immutable, and one object for
 * each loaded file and animal.
 *
 * @param riseTicks how long it takes to go up from four legs to two
 * @param dropTicks how long it takes to come down again
 */
record TwoLegs(int riseTicks, int dropTicks) {
    /** How long it stays up to look around, in ticks (start value for the playtest). */
    static final int LOOK_TICKS = 100;

    /** The clip in which it looks around. It loops and has no length. */
    static final String LOOK_CLIP = "stood_idle";

    /** The clip in which it comes down. */
    static final String DROP_CLIP = "drop_to_quadruped";

    static final RawAnimation RISE = RawAnimation.begin().thenPlayAndHold(AnimationChoice.RISE);

    static final RawAnimation LOOK = RawAnimation.begin().thenLoop(LOOK_CLIP);

    static final RawAnimation DROP = RawAnimation.begin().thenPlayAndHold(DROP_CLIP);

    /**
     * Returns the clips of a loaded file, or null for a file that lacks one of them, or for none.
     */
    static @Nullable TwoLegs of(@Nullable BakedAnimations file) {
        if (file == null
                || file.getAnimation(LOOK_CLIP) == null
                || file.getAnimation(AnimationChoice.WALK_UPRIGHT.name(0)) == null) {
            return null;
        }
        int rise = ticksOf(file.getAnimation(AnimationChoice.RISE));
        int drop = ticksOf(file.getAnimation(DROP_CLIP));
        return rise > 0 && drop > 0 ? new TwoLegs(rise, drop) : null;
    }

    private static int ticksOf(@Nullable Animation clip) {
        boolean isWhole = clip != null && clip.loopType() == LoopType.HOLD_ON_LAST_FRAME;
        return isWhole ? AnimationChoice.ticks(clip.length()) : AnimationChoice.LENGTH_UNKNOWN;
    }

    /** Returns the ticks of the whole act: up, the look around, and down. */
    int actTicks() {
        return actTicks(this.riseTicks, this.dropTicks);
    }

    /** Returns the ticks of the whole act from the lengths of the way up and the way down. */
    static int actTicks(int riseTicks, int dropTicks) {
        return riseTicks + LOOK_TICKS + dropTicks;
    }

    /**
     * Returns the clip of the act.
     *
     * @param ticksLeft the ticks until the act is over
     */
    RawAnimation clipAt(long ticksLeft) {
        if (ticksLeft <= this.dropTicks) {
            return DROP;
        }
        return ticksLeft <= this.dropTicks + LOOK_TICKS ? LOOK : RISE;
    }
}
