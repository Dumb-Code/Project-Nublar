package net.dumbcode.projectnublar.entity.dinosaur.animation;

import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.object.LoopType;
import com.geckolib.cache.animation.Animation;
import com.geckolib.cache.animation.BakedAnimations;
import net.dumbcode.projectnublar.util.DinoAnimationAvailability;
import net.dumbcode.projectnublar.util.DinoAnimationLengths;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import org.jetbrains.annotations.Nullable;

/**
 * What the {@link DinoAnimator} of one animal keeps of the animation file of the model that the
 * animal draws: the lengths of its walk and its run, the leg clips made from them, the picks among
 * its clips, and the clip that plays. An animal that gets another model gets a new object ({@link
 * #of}), and so does each animal after a resource reload. So nothing of the old file stays, and no
 * clip is asked for that the new file lacks.
 *
 * <p>Two clips that a file may lack have a stand-in here: {@link #STAND_STILL} for the main idle,
 * and the lie-down clip, held on its last frame, for the rest ({@link #rest}).
 *
 * <p>Client thread only. After the first look-up of a file nothing here allocates per frame, except
 * the two leg clips at a new render scale.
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

    private final int walkCycleTicks;
    private final int runCycleTicks;
    private final MovementGait.Strides strides;

    /** The render scale that the two leg clips are made for; NaN before the first. */
    private float clipScale = Float.NaN;

    private MovementGait.LegClip walkClip = MovementGait.LegClip.NOT_MEASURED;
    private MovementGait.LegClip runClip = MovementGait.LegClip.NOT_MEASURED;

    /** The picks of the last attack, meal and drink; null before the first. */
    private @Nullable RawAnimation attackPick;

    private @Nullable RawAnimation eatPick;
    private @Nullable RawAnimation drinkPick;

    /** What the main controller was last asked to play; null after it stopped. */
    private @Nullable RawAnimation playing;

    /** Plays from its start even if it plays already (a new attack, a repeated idle). */
    private @Nullable RawAnimation restartTarget;

    private @Nullable RawAnimation idlePick;
    private long idlePickedAt;
    private long idleChangeAt;

    /** The pick's timer roll and cycle length, kept for a restart after an interruption. */
    private long idleTimerTicks;

    private int idleCycleTicks;

    private ModelClips(
            Identifier model, Identifier species, Files files, @Nullable BakedAnimations file) {
        this.model = model;
        this.files = files;
        this.file = file;
        this.walkCycleTicks = this.lengthTicks(AnimationChoice.WALK);
        this.runCycleTicks = this.lengthTicks(AnimationChoice.RUN);
        MovementGait.Strides measured = MovementGait.strides(model.getPath());
        this.strides =
                measured == MovementGait.Strides.NOT_MEASURED
                        ? MovementGait.strides(species.getPath())
                        : measured;
    }

    /**
     * Returns the clips of the model that an animal draws now.
     *
     * @param before the clips of the animal until now; null for none
     * @param model the name of the model files ({@code Dinosaur.drawnModel})
     * @param species the id of the species, whose strides count for a model that has none measured
     * @return {@code before} for the same model with the same loaded file, else a new object with
     *     no pick and no clip
     */
    static ModelClips of(@Nullable ModelClips before, Identifier model, Identifier species) {
        return of(before, model, species, LOADED);
    }

    /** {@link #of(ModelClips, Identifier, Identifier)} with the clips of each file given. */
    static ModelClips of(
            @Nullable ModelClips before, Identifier model, Identifier species, Files files) {
        BakedAnimations file = files.loaded(model);
        return before != null && before.file == file && before.model.equals(model)
                ? before
                : new ModelClips(model, species, files, file);
    }

    /** Whether the loaded file has a clip of this name; false while none is loaded. */
    boolean hasClip(String name) {
        return this.file != null && this.file.getAnimation(name) != null;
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

    /** The length of the first candidate of {@code choice} that the file has. */
    private int lengthTicks(AnimationChoice choice) {
        if (this.file == null) {
            return DinoAnimationLengths.lengthTicks(this.model, choice);
        }
        for (int candidate = 0; candidate < choice.size(); candidate++) {
            int ticks = this.lengthTicks(choice, candidate);
            if (ticks != AnimationChoice.LENGTH_NOT_DEFINED) {
                return ticks;
            }
        }
        return AnimationChoice.LENGTH_NOT_DEFINED;
    }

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

    // The legs.

    /**
     * Makes the leg clips for a render scale. The scale grows with the animal (growth stage, SIZE
     * gene), and the speeds that its leg clips are made for grow with it.
     */
    void followScale(float scale) {
        if (scale == this.clipScale) {
            return;
        }
        this.clipScale = scale;
        this.walkClip = MovementGait.LegClip.of(this.strides.walk(), scale, this.walkCycleTicks);
        // A model with no run clip plays its walk for a run, so its run is the walk clip.
        this.runClip =
                this.runCycleTicks == AnimationChoice.LENGTH_NOT_DEFINED
                        ? this.walkClip
                        : MovementGait.LegClip.of(this.strides.run(), scale, this.runCycleTicks);
    }

    /** The walk at the scale of the last {@link #followScale}. */
    MovementGait.LegClip walkClip() {
        return this.walkClip;
    }

    /** The run at the scale of the last {@link #followScale}. */
    MovementGait.LegClip runClip() {
        return this.runClip;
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

    /** Whether the main controller was last asked for a clip or for {@link #STAND_STILL}. */
    boolean isPlaying() {
        return this.playing != null;
    }

    /** The main controller plays nothing from now on. */
    void stop() {
        this.playing = null;
    }

    /** Whether the main controller was last asked for the clip of the idle pick. */
    boolean playsIdlePick() {
        return this.playing != null && this.playing != STAND_STILL && this.playing == this.idlePick;
    }

    /**
     * Returns the standing idle to play now: a weighted pick of the file's idles, changed after a
     * finished cycle or after 4-8 s, but not before one full cycle of the pick played ({@link
     * AnimationChoice#idleChangeAt}). A pick that plays again after an interruption starts from its
     * first frame, so its timer starts again ({@link AnimationChoice#idleTimerStarts}). With no
     * main idle in the file, {@link #STAND_STILL} takes its place, its weight and its timer.
     *
     * @param finished whether the cycle of the pick has ended ({@link #playsIdlePick})
     * @param now the age of the animal, in ticks
     * @param blendTicks the blend into a clip that starts now, which its cycle waits for
     */
    RawAnimation idle(boolean finished, long now, int blendTicks, RandomSource random) {
        boolean picked =
                this.idlePick == null
                        || AnimationChoice.shouldRepickIdle(
                                finished, now, this.idlePickedAt, this.idleChangeAt);
        if (picked) {
            int[] available = this.files.available(this.model, AnimationChoice.IDLE);
            int index = AnimationChoice.pickIdle(available, random.nextDouble());
            RawAnimation next =
                    index == AnimationChoice.MAIN_IDLE
                            ? this.mainIdle()
                            : DinoAnimationAvailability.raw(AnimationChoice.IDLE, index);
            if (next == this.idlePick && finished) {
                this.restartTarget = next;
            }
            this.keepIdle(next, index, random);
        }
        if (AnimationChoice.idleTimerStarts(picked, this.playing == this.idlePick)) {
            this.startIdleTimer(now, blendTicks);
        }
        return this.idlePick;
    }

    /**
     * Returns the main idle, or {@link #STAND_STILL} when the file has none, and holds its timer at
     * its start. Every {@code misc.idle} loops (its file), so no restart after a finished cycle is
     * needed here.
     *
     * @param now the age of the animal, in ticks
     */
    RawAnimation mainIdle(long now, RandomSource random) {
        RawAnimation main = this.mainIdle();
        if (this.idlePick != main) {
            this.keepIdle(main, AnimationChoice.MAIN_IDLE, random);
        }
        this.startIdleTimer(now, DinoAnimator.MAIN_TRANSITION_TICKS);
        return main;
    }

    private RawAnimation mainIdle() {
        int[] available = this.files.available(this.model, AnimationChoice.IDLE);
        return AnimationChoice.hasMainIdle(available)
                ? DinoAnimationAvailability.raw(AnimationChoice.IDLE, AnimationChoice.MAIN_IDLE)
                : STAND_STILL;
    }

    private void keepIdle(RawAnimation pick, int index, RandomSource random) {
        this.idlePick = pick;
        this.idleTimerTicks = AnimationChoice.idleTicks(random.nextDouble());
        this.idleCycleTicks = this.lengthTicks(AnimationChoice.IDLE, index);
    }

    private void startIdleTimer(long now, int blendTicks) {
        this.idlePickedAt = now;
        this.idleChangeAt =
                AnimationChoice.idleChangeAt(
                        now, this.idleTimerTicks, this.idleCycleTicks, blendTicks);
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
