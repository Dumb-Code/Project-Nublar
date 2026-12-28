package net.dumbcode.projectnublar.entity.dinosaur.animation;

import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.object.PlayState;
import com.geckolib.animation.state.AnimationPoint;
import org.jetbrains.annotations.Nullable;

/**
 * How one animal stands: in the phase of the walk in which its last walk ended. Its next walk goes
 * on from there. When it stands for some time, its legs go back to the default pose of its species
 * ({@link StanceController}). It has that pose too before its first walk and after an action that
 * moved the legs.
 *
 * <p>Three controllers use it, on each frame in this order: the movement controller ({@link
 * #walks}, {@link #stops}), the main controller, and the stance controller ({@link #play}). Client
 * thread only.
 */
final class Stance {
    private final @Nullable WalkLegs legs;

    /** The phase in which the last walk ended, or NaN when the legs are in their default pose. */
    private double phase = Double.NaN;

    /** How much of the walk showed when it ended: less than 1 when it still blended in. */
    private double walkShare = 1;

    /** The phase in which a walk begins that starts now. */
    private double nextWalk;

    /**
     * Whether a walk from the default pose has just started, and its legs in the air are lifted.
     */
    private boolean isStarting;

    /**
     * Whether the movement controller played a leg clip on the last frame, and whether the walk.
     */
    private boolean movedLegs;

    private boolean walked;

    /** Whether that walk was the back step, which plays the walk from its end. */
    private boolean walkedBack;

    /** The length of the blend between the stance and the leg clip, in ticks. */
    private int blendTicks = DinoAnimator.MOVEMENT_TRANSITION_TICKS;

    /** The speed of the blend into the walk that plays now. */
    private double blendSpeed = 1;

    /** The last clip of the main controller, and whether it leaves the legs where they are. */
    private @Nullable RawAnimation action;

    private boolean actionKeepsLegs;

    /**
     * @param legs the legs of the species, or {@code null} for one that is not measured: it stands
     *     in its default pose, and its walk begins at the first frame of the clip
     */
    Stance(@Nullable WalkLegs legs) {
        this.legs = legs;
        this.nextWalk = legs == null ? 0 : legs.startPhase();
    }

    /**
     * The movement controller plays a leg clip on this frame.
     *
     * @param isWalk whether that is the walk clip
     * @param legRate the rate at which the clip plays
     * @return the phase in which the clip begins when it starts on this frame
     */
    double walks(boolean isWalk, double legRate) {
        boolean starts = isWalk && !this.movedLegs;
        this.movedLegs = true;
        this.walked = isWalk;
        this.walkedBack = false;
        if (starts) {
            boolean isFromDefault = Double.isNaN(this.phase);
            this.isStarting = this.legs != null && isFromDefault;
            this.blendTicks =
                    isFromDefault ? DinoAnimator.WALK_START_TICKS : DinoAnimator.WALK_ON_TICKS;
        } else if (!isWalk) {
            this.blendTicks = DinoAnimator.MOVEMENT_TRANSITION_TICKS;
        }
        this.blendSpeed = RestartableAnimationController.blendSpeed(legRate, this.blendTicks);
        return starts ? this.nextWalk : 0;
    }

    /**
     * The movement controller plays the back step on this frame: the walk clip from its end ({@link
     * ReversedClip}). A pose is there as long before the end as it is after the start of the walk,
     * so a phase p of the walk is 1 - p of the back step.
     *
     * @param legRate the rate at which the clip plays
     * @return the phase in which the back step begins when it starts on this frame
     */
    double walksBack(double legRate) {
        double start = 1 - walks(true, legRate);
        this.walkedBack = true;
        return start;
    }

    /** The animal has its legs in the default pose from now on, or in the walk that plays. */
    void forget() {
        this.phase = Double.NaN;
        this.isStarting = false;
        this.nextWalk = this.legs == null ? 0 : this.legs.startPhase();
    }

    /** Returns the length of the blend into a leg clip that starts from a stand, in ticks. */
    int blendTicks() {
        return this.blendTicks;
    }

    /**
     * The movement controller plays no leg clip on this frame. When it did on the last one, the
     * animal stands in the phase of the pose that this frame showed.
     */
    void stops(RestartableAnimationController<?> movement) {
        AnimationPoint shown = movement.getCurrentAnimationPoint();
        if (this.walked && shown != null && shown.animation().length() > 0) {
            double played = movement.clipTime() / shown.animation().length();
            this.phase = this.walkedBack ? 1 - played : played;
            this.walkShare = movement.easedInShare();
        }
        this.movedLegs = false;
        this.walked = false;
        this.blendTicks = DinoAnimator.MOVEMENT_TRANSITION_TICKS;
        this.blendSpeed = 1;
    }

    /**
     * What the stance controller plays on this frame.
     *
     * @param controller the stance controller
     * @param walk the walk clip, or {@code null} for a species with none
     * @param isOnFeet whether the animal stands on the ground and is alive
     * @param main the main controller, or {@code null} before its first frame
     */
    PlayState play(
            StanceController<?> controller,
            @Nullable RawAnimation walk,
            boolean isOnFeet,
            @Nullable AnimationController<?> main) {
        // The stance blends out as the walk blends in.
        controller.setTransitionTicks(this.blendTicks);
        PlayState state = playNow(controller, walk, isOnFeet, main);
        controller.setAnimationSpeed(this.blendSpeed);
        return state;
    }

    private PlayState playNow(
            StanceController<?> controller,
            @Nullable RawAnimation walk,
            boolean isOnFeet,
            @Nullable AnimationController<?> main) {
        if (this.legs == null || walk == null) {
            return controller.blendToRest();
        }
        if (this.isStarting) {
            boolean acts = main != null && main.getCurrentRawAnimation() != null;
            if (this.walked && !acts && controller.liftForStart(this.legs) == PlayState.CONTINUE) {
                return PlayState.CONTINUE;
            }
            this.isStarting = false;
        }
        double returned = 1;
        if (!Double.isNaN(this.phase) && isOnFeet && keepsLegs(main)) {
            controller.hold(walk, this.legs, this.phase, this.walkShare);
            returned = controller.returnedShare();
        }
        // Half of the legs back, or more: the default pose is nearer.
        this.nextWalk = returned < 0.5 ? this.phase : this.legs.startPhase();
        if (returned < 1) {
            return PlayState.CONTINUE;
        }
        this.phase = Double.NaN;
        return controller.blendToRest();
    }

    /**
     * Whether the clip of the main controller leaves the legs to the stance. Looked up per clip.
     */
    private boolean keepsLegs(@Nullable AnimationController<?> main) {
        RawAnimation now = main == null ? null : main.getCurrentRawAnimation();
        AnimationPoint point = main == null ? null : main.getCurrentAnimationPoint();
        if (now == null || point == null) {
            this.action = null;
            return true;
        }
        if (now != this.action) {
            this.action = now;
            this.actionKeepsLegs = this.legs.canStandIn(point);
        }
        return this.actionKeepsLegs;
    }
}
