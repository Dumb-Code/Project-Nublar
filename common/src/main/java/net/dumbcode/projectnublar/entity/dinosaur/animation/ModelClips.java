package net.dumbcode.projectnublar.entity.dinosaur.animation;

import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.object.LoopType;
import com.geckolib.cache.animation.Animation;
import com.geckolib.cache.animation.BakedAnimations;
import net.dumbcode.projectnublar.api.animation.IdleHabits;
import net.dumbcode.projectnublar.entity.dinosaur.GaitMix;
import net.dumbcode.projectnublar.util.DinoAnimationAvailability;
import net.dumbcode.projectnublar.util.DinoAnimationLengths;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import org.jetbrains.annotations.Nullable;

/**
 * What the {@link DinoAnimator} of one animal keeps of the animation file of the model that the
 * animal draws: the mix of its walk and its run, the picks among its clips, and the clip that
 * plays. An animal that gets another model gets a new object ({@link #of}), and so does each animal
 * after a resource reload. So nothing of the old file stays, and no clip is asked for that the new
 * file lacks.
 *
 * <p>Two clips that a file may lack have a stand-in here: {@link #STAND_STILL} for the main idle,
 * and the lie-down clip, held on its last frame, for the rest ({@link #rest}).
 *
 * <p>Client thread only. After the first look-up of a file nothing here allocates per frame.
 */
final class ModelClips {
    /**
     * The main idle of a model whose file has none: no clip plays, and the animal stands in its
     * base pose. GeckoLib never gets it ({@link DinoAnimator#show}).
     */
    static final RawAnimation STAND_STILL = RawAnimation.begin();

    /** The lie-down clip of a model with no clip for the rest: its last frame stays. */
    static final RawAnimation LIE_DOWN = heldLieDown();

    /**
     * The last frame of {@link #LIE_DOWN} alone, for an animal that lay when the client first saw
     * it: it does not stand up to lie down again.
     */
    static final RawAnimation LYING = heldLieDown();

    /**
     * The least ticks of an act that holds its last frame (guess): some looks turn the head in half
     * a second, and the head must stay there for a while.
     */
    static final int LEAST_HOLD_TICKS = 40;

    /** The act in which the animal goes up on two legs, by its index: the last one of the list. */
    private static final int RISING_ACT = AnimationChoice.IDLE.size() - 1;

    /** The clip of an animal that ducks ({@code LowPose}). */
    private static final String STALK_CLIP = "stalk";

    /** The name of the made clip of {@link #stalk}. No animation file has it. */
    static final String STALK = "move.stalk";

    /** The name of the made clip of {@link #gaitOnTwoLegs}. No animation file has it. */
    static final String GAIT_ON_TWO_LEGS = "move.gait_on_two_legs";

    /** The loaded files of the game. */
    private static final Files LOADED =
            new Files() {
                @Override
                public int[] available(Identifier model, AnimationChoice choice) {
                    return DinoAnimationAvailability.available(model, choice);
                }

                @Override
                public @Nullable BakedAnimations loaded(Identifier model) {
                    return DinoAnimationAvailability.loadedFileOf(model);
                }
            };

    private final Identifier model;
    private final Files files;

    /** The file that the picks and lengths below come from; null while none is loaded. */
    private final @Nullable BakedAnimations file;

    /** The answer of {@link #gait}; null before the first one, or when the file has no walk. */
    private @Nullable MixedGait gait;

    /** The answer of {@link #stalk}; null before the first one, or with no such clip. */
    private @Nullable MixedGait stalk;

    /** The answer of {@link #gaitOnTwoLegs}; null before the first one, or with no such walk. */
    private @Nullable MixedGait gaitOnTwoLegs;

    /** How an animal that walks on four legs goes up on two; null for a file with no such clips. */
    private final @Nullable TwoLegs twoLegs;

    /** The animal has come to a stand on two legs, and its next idle is the way down. */
    private boolean comesDown;

    /** The picks of the last attack, meal and drink; null before the first. */
    private @Nullable RawAnimation attackPick;

    private @Nullable RawAnimation eatPick;
    private @Nullable RawAnimation drinkPick;

    /** What the main controller was last asked to play; null after it stopped. */
    private @Nullable RawAnimation playing;

    /** Plays from its start even if it plays already: a new attack. */
    private @Nullable RawAnimation restartTarget;

    /** When the animal is calm while it stands, and when it acts. */
    private final IdleRhythm idleRhythm = new IdleRhythm();

    /** How long each idle plays as an act, by its index, without the blend into it. */
    private final int[] actTicks;

    /** The last answer of {@link #idle} or {@link #mainIdle}; null before the first. */
    private @Nullable RawAnimation idle;

    private ModelClips(Identifier model, Files files, @Nullable BakedAnimations file) {
        this.model = model;
        this.files = files;
        this.file = file;
        this.twoLegs = TwoLegs.of(file);
        this.actTicks = new int[AnimationChoice.IDLE.size()];
        for (int act = 0; act < this.actTicks.length; act++) {
            this.actTicks[act] = this.ticksOfAct(act);
        }
    }

    /**
     * Returns the clips of the model that an animal draws now.
     *
     * @param before the clips of the animal until now; null for none
     * @param model the name of the model files ({@code Dinosaur.drawnModel})
     * @return {@code before} for the same model with the same loaded file, else a new object with
     *     no pick and no clip
     */
    static ModelClips of(@Nullable ModelClips before, Identifier model) {
        return of(before, model, LOADED);
    }

    /** {@link #of(ModelClips, Identifier)} with the clips of each file given. */
    static ModelClips of(@Nullable ModelClips before, Identifier model, Files files) {
        BakedAnimations file = files.loaded(model);
        return before != null && before.file == file && before.model.equals(model)
                ? before
                : new ModelClips(model, files, file);
    }

    /**
     * Returns a clip of the loaded file by its name, to play alone for any time ({@link
     * DinoAnimator#preview}): it loops when the file says so, else its last frame stays. Null when
     * the file has no such clip.
     */
    @Nullable
    RawAnimation alone(String name) {
        Animation clip = this.file == null ? null : this.file.getAnimation(name);
        if (clip == null) {
            return null;
        }
        RawAnimation raw = RawAnimation.begin();
        return clip.loopType() == LoopType.LOOP ? raw.thenLoop(name) : raw.thenPlayAndHold(name);
    }

    private static RawAnimation heldLieDown() {
        return RawAnimation.begin().thenPlayAndHold(AnimationChoice.SIT.name(0));
    }

    // The lengths, by the rules of DinoAnimationLengths, but of the file that the client plays.

    /** The length of one candidate of {@code choice}. */
    private int lengthTicks(AnimationChoice choice, int candidate) {
        if (this.file == null) {
            return DinoAnimationLengths.lengthTicks(this.model, choice, candidate);
        }
        Animation clip = this.file.getAnimation(choice.name(candidate));
        return clip == null
                ? AnimationChoice.LENGTH_NOT_DEFINED
                : AnimationChoice.ticks(clip.length());
    }

    /** One whole cycle of an idle, or at least {@link #LEAST_HOLD_TICKS} of one that holds. */
    private int ticksOfAct(int act) {
        if (this.twoLegs != null && act == RISING_ACT) {
            return this.twoLegs.actTicks();
        }
        int ticks = this.lengthTicks(AnimationChoice.IDLE, act);
        Animation clip =
                this.file == null ? null : this.file.getAnimation(AnimationChoice.IDLE.name(act));
        boolean holds = clip != null && clip.loopType() == LoopType.HOLD_ON_LAST_FRAME;
        return holds ? Math.max(ticks, LEAST_HOLD_TICKS) : ticks;
    }

    // The legs.

    /**
     * Returns the mix of the walk clip and the run clip of the file. It is made once, at the first
     * call, and takes the numbers of each call ({@link MixedGait#follow}). An animal with two gaits
     * ({@link #hasTwoGaits}) runs on two legs, so on four it shows its walk clip alone.
     *
     * @param numbers the gait numbers of the animal on four legs, or on its only two
     * @param phase the step of the animal, which the mix shows
     * @return the mix, or null when no file is loaded or the file has no walk
     */
    @Nullable
    MixedGait gait(GaitMix.Numbers numbers, GaitMix.Phase phase) {
        if (this.gait == null) {
            Animation walk = this.legClip(AnimationChoice.WALK);
            if (walk != null) {
                Animation run = this.hasTwoGaits() ? null : this.legClip(AnimationChoice.RUN);
                this.gait = new MixedGait(walk, run, numbers, phase);
            }
        } else {
            this.gait.follow(numbers);
        }
        return this.gait;
    }

    /**
     * Returns the mix of the walk on two legs and the run, for an animal that walks on four legs
     * too ({@link TwoLegs}).
     *
     * @param numbers the gait numbers of the animal on two legs
     * @param phase the step of the animal, which the mix shows
     * @return the mix, or null for a file with one gait
     */
    @Nullable
    MixedGait gaitOnTwoLegs(GaitMix.Numbers numbers, GaitMix.Phase phase) {
        if (this.gaitOnTwoLegs == null && this.hasTwoGaits()) {
            this.gaitOnTwoLegs =
                    new MixedGait(
                            GAIT_ON_TWO_LEGS,
                            this.legClip(AnimationChoice.WALK_UPRIGHT),
                            this.legClip(AnimationChoice.RUN),
                            numbers,
                            phase);
        } else if (this.gaitOnTwoLegs != null) {
            this.gaitOnTwoLegs.follow(numbers);
        }
        return this.gaitOnTwoLegs;
    }

    /** Whether the animal walks on four legs and goes up on two ({@link TwoLegs}). */
    boolean hasTwoGaits() {
        return this.twoLegs != null;
    }

    /**
     * Returns the stalk clip of the file for an animal in its low pose. It shows the step of the
     * animal, as the mix does, and that step has the way per cycle of this clip ({@code
     * GaitNumbers}). While the animal stands it stays in the step in which it stopped.
     *
     * @param numbers the gait numbers of the animal
     * @param phase the step of the animal
     * @return the clip, or null when no file is loaded or the file has no such clip
     */
    @Nullable
    MixedGait stalk(GaitMix.Numbers numbers, GaitMix.Phase phase) {
        if (this.stalk == null) {
            Animation clip = this.file == null ? null : this.file.getAnimation(STALK_CLIP);
            if (clip != null) {
                this.stalk = MixedGait.of(STALK, clip, numbers, phase);
            }
        }
        return this.stalk;
    }

    private @Nullable Animation legClip(AnimationChoice choice) {
        RawAnimation first = this.first(choice);
        return first == null || this.file == null
                ? null
                : this.file.getAnimation(first.getAnimationStages().getFirst().animationName());
    }

    // On two legs.

    /**
     * The animal has come to a stand on two legs: the next {@link #idle} takes it down on four.
     *
     * @param now the age of the animal, in ticks
     * @param blendTicks the blend into the way down
     */
    void comeDown(long now, int blendTicks) {
        if (this.twoLegs != null) {
            this.comesDown = true;
            this.idleRhythm.begin(RISING_ACT, now + blendTicks + this.twoLegs.dropTicks());
        }
    }

    /**
     * Whether a clip is the meal of an animal that stands on two legs, and the file is of one that
     * goes up for it.
     */
    boolean isHighMeal(RawAnimation clip) {
        return this.twoLegs != null
                && clip
                        == DinoAnimationAvailability.raw(
                                AnimationChoice.EAT, AnimationChoice.EAT.size() - 1);
    }

    /** Whether the animal is on its way down from two legs, which nothing calm cuts short. */
    boolean isComingDown(long now) {
        return this.comesDown
                || this.playing == TwoLegs.DROP
                        && this.idle == TwoLegs.DROP
                        && this.idleRhythm.ticksLeft(now) > 0;
    }

    // The picks.

    /** The first candidate of {@code choice} that the file has, or null when it has none. */
    @Nullable
    RawAnimation first(AnimationChoice choice) {
        int[] available = this.files.available(this.model, choice);
        return available.length == 0 ? null : DinoAnimationAvailability.raw(choice, available[0]);
    }

    /** A random variant of {@code choice} among those that the file has, or null. */
    private @Nullable RawAnimation pick(AnimationChoice choice, RandomSource random) {
        int[] available = this.files.available(this.model, choice);
        int index = choice.pick(available, random.nextDouble());
        return index < 0 ? null : DinoAnimationAvailability.raw(choice, index);
    }

    /** An attack starts: another variant, from its first frame. */
    void startAttack(RandomSource random) {
        this.attackPick = this.pick(AnimationChoice.ATTACK, random);
        this.restartTarget = this.attackPick;
    }

    /** The clip of the attack of now, or null when the file has none. */
    @Nullable
    RawAnimation attack(RandomSource random) {
        if (this.attackPick == null) {
            this.attackPick = this.pick(AnimationChoice.ATTACK, random);
        }
        return this.attackPick;
    }

    /**
     * The candidate that the server picked, or null when the file has none of {@code choice}. A
     * file that lacks this one (a resource pack) gives its first candidate.
     *
     * @param variant the candidate index, or -1 when the server picked none
     */
    private @Nullable RawAnimation variant(AnimationChoice choice, int variant) {
        for (int candidate : this.files.available(this.model, choice)) {
            if (candidate == variant) {
                return DinoAnimationAvailability.raw(choice, candidate);
            }
        }
        return this.first(choice);
    }

    /**
     * A meal starts.
     *
     * @param variant the variant that the server picked ({@code Dinosaur.actionVariant})
     */
    void startEating(int variant) {
        this.eatPick = this.variant(AnimationChoice.EAT, variant);
    }

    /** The clip of the meal of now, or null when the file has none. */
    @Nullable
    RawAnimation eat() {
        return this.eatPick != null ? this.eatPick : this.first(AnimationChoice.EAT);
    }

    /**
     * A drink starts.
     *
     * @param variant the variant that the server picked ({@code Dinosaur.actionVariant})
     */
    void startDrinking(int variant) {
        this.drinkPick = this.variant(AnimationChoice.DRINK, variant);
    }

    /** The clip of the drink of now, or null when the file has none. */
    @Nullable
    RawAnimation drink() {
        return this.drinkPick != null ? this.drinkPick : this.first(AnimationChoice.DRINK);
    }

    /**
     * The clip of an animal that lies down, or null when the file has none. Its last frame stays
     * when the file has no clip for the rest that follows.
     */
    @Nullable
    RawAnimation lieDown() {
        RawAnimation clip = this.first(AnimationChoice.SIT);
        return clip == null || this.first(AnimationChoice.REST) != null ? clip : LIE_DOWN;
    }

    /**
     * The clip of an animal at rest. In a file without one the lie-down clip goes on and keeps its
     * last frame.
     *
     * @param sawItBegin whether the client saw the animal lie down, or begin to rest after a flinch
     *     or the like. An animal that already lay shows the last frame at once
     * @return the clip, or null when the file has neither
     */
    @Nullable
    RawAnimation rest(boolean sawItBegin) {
        RawAnimation own = this.first(AnimationChoice.REST);
        if (own != null || this.first(AnimationChoice.SIT) == null) {
            return own;
        }
        return sawItBegin ? LIE_DOWN : LYING;
    }

    /**
     * Whether the clip of a state goes with the age of that state ({@code DinoAnimator.held}). It
     * does not where the state has no clip, and at rest with a clip of its own, which loops.
     */
    boolean holds(AnimationChoice state) {
        if (state == AnimationChoice.REST) {
            return this.first(AnimationChoice.REST) == null
                    && this.first(AnimationChoice.SIT) != null;
        }
        return this.first(state) != null;
    }

    /**
     * The main controller plays {@code animation} from now on.
     *
     * @return whether it must start from its first frame. GeckoLib does not restart an animation
     *     that it already plays, so a new start of the same one, or the first play after a stop,
     *     needs a reset
     */
    boolean play(RawAnimation animation) {
        boolean starts = animation != this.playing || animation == this.restartTarget;
        this.playing = animation;
        this.restartTarget = null;
        return starts;
    }

    /** The main controller plays nothing from now on. */
    void stop() {
        this.playing = null;
    }

    /**
     * Returns the idle of a standing animal to play now ({@link IdleRhythm}): the main idle for a
     * calm time, then one act, and the main idle again. The calm time begins in the first frame
     * after anything else played, or after {@link #mainIdle}. With no main idle in the file, {@link
     * #STAND_STILL} takes its place.
     *
     * @param now the age of the animal, in ticks
     * @param blendTicks the least blend into an act that begins now ({@link #idleEntryTicks})
     * @param habits the calm time and the weights of the species
     */
    RawAnimation idle(long now, int blendTicks, IdleHabits habits, RandomSource random) {
        if (this.playing != this.idle && !this.comesDown) {
            this.idleRhythm.stop();
        }
        boolean goesDown = this.comesDown || this.idle == TwoLegs.DROP;
        this.comesDown = false;
        int[] available = this.files.available(this.model, AnimationChoice.IDLE);
        int next = this.idleRhythm.next(now, blendTicks, available, this.actTicks, habits, random);
        if (next == AnimationChoice.MAIN_IDLE) {
            this.idle = this.mainIdleOf(available);
        } else if (next == RISING_ACT && this.twoLegs != null) {
            this.idle =
                    goesDown ? TwoLegs.DROP : this.twoLegs.clipAt(this.idleRhythm.ticksLeft(now));
        } else {
            this.idle = DinoAnimationAvailability.raw(AnimationChoice.IDLE, next);
        }
        return this.idle;
    }

    /**
     * Returns the main idle, or {@link #STAND_STILL} when the file has none. No act comes while the
     * animal is asked for it, nor in the calm time that follows.
     */
    RawAnimation mainIdle() {
        this.idleRhythm.stop();
        this.comesDown = false;
        this.idle = this.mainIdleOf(this.files.available(this.model, AnimationChoice.IDLE));
        return this.idle;
    }

    /**
     * No frame drew the animal for a time. When its calm time ran out in that time, it is calm for
     * a whole new one from now, or each animal in view would act in the frame in which the player
     * looks at them again. After a short look away the calm time goes on.
     *
     * @param now the age of the animal, in ticks
     */
    void comeBackIntoView(long now) {
        this.idleRhythm.renewCalm(now);
    }

    /** The blend into the last answer of {@link #idle} or {@link #mainIdle}, in ticks. */
    int idleEntryTicks() {
        return AnimationChoice.IDLE.entryTicks(this.idleRhythm.current());
    }

    /**
     * Every {@code misc.idle} loops (its file), so it needs no new start while the animal is calm.
     */
    private RawAnimation mainIdleOf(int[] available) {
        return AnimationChoice.hasMainIdle(available)
                ? DinoAnimationAvailability.raw(AnimationChoice.IDLE, AnimationChoice.MAIN_IDLE)
                : STAND_STILL;
    }

    /** The animation files of the models ({@link DinoAnimationAvailability}). */
    @FunctionalInterface
    interface Files {
        /** The candidate indices of {@code choice} that the file of {@code model} has. */
        int[] available(Identifier model, AnimationChoice choice);

        /**
         * The loaded file of {@code model}: another object after each resource reload. Null while
         * none is loaded; the lengths then come from the file in the mod.
         */
        default @Nullable BakedAnimations loaded(Identifier model) {
            return null;
        }
    }
}
