package net.dumbcode.projectnublar.entity.dinosaur.animation;

import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.object.PlayState;
import com.geckolib.animation.state.AnimationPoint;
import net.dumbcode.projectnublar.entity.dinosaur.GaitMix;
import org.jetbrains.annotations.Nullable;

/**
 * How one animal stands: in the step in which its last walk ended. After the time that its species
 * gives, its legs go back to their default pose ({@link StanceController}); a species with no such
 * time stands on as its walk left it. The legs have their default pose too before the first walk
 * and after an action that moved them. {@link GaitMix.Phase} says from which point the next walk
 * goes on.
 *
 * <p>Three controllers use it, on each frame in this order: the movement controller ({@link
 * #walks}, {@link #stops}), the main controller, and the stance controller ({@link #play}). Client
 * thread only.
 */
final class Stance {
    private static final double TICKS_PER_SECOND = 20;

    private final @Nullable WalkLegs legs;

    /** The step in which the last walk ended, or null when the legs are in their default pose. */
    private @Nullable Stop stop;

    /**
     * Whether a walk from the default pose has just started, and its legs in the air are lifted.
     */
    private boolean isStarting;

    /** The point of the step in which the walk that plays started. */
    private double startPoint;

    /** Whether the movement controller played the walk on the last frame. */
    private boolean walked;

    /** The length of the blend between the stance and the walk, in ticks. */
    private int blendTicks = DinoAnimator.MOVEMENT_TRANSITION_TICKS;

    /** The last clip of the main controller, and whether it leaves the legs where they are. */
    private @Nullable RawAnimation action;

    private boolean actionKeepsLegs;

    /**
     * @param legs the legs of the species, or {@code null} for one that is not measured: it stands
     *     in its default pose
     */
    Stance(@Nullable WalkLegs legs) {
        this.legs = legs;
    }

    /**
     * The movement controller plays the walk on this frame.
     *
     * @param point the point of the step on this frame
     */
    void walks(double point) {
        if (!this.walked) {
            boolean isFromDefault = this.stop == null;
            this.isStarting = this.legs != null && isFromDefault;
            this.startPoint = point;
            this.blendTicks =
                    isFromDefault ? DinoAnimator.WALK_START_TICKS : DinoAnimator.WALK_ON_TICKS;
        }
        this.walked = true;
    }

    /** The animal has its legs in the default pose from now on, or in the walk that plays. */
    void forget() {
        this.stop = null;
        this.isStarting = false;
    }

    /** Returns the length of the blend into a walk that starts from a stand, in ticks. */
    int blendTicks() {
        return this.blendTicks;
    }

    /**
     * The movement controller plays no walk on this frame. When it did on the last one, the animal
     * stands in the step that shows.
     *
     * @param point the point of the step on this frame
     * @param share the share of the run clip on this frame
     * @param shown how much of the walk showed on the last frame: less than 1 when it still blended
     *     in
     */
    void stops(double point, double share, double shown) {
        if (!this.walked) {
            return;
        }
        this.stop = this.legs == null ? null : new Stop(point, share, shown);
        this.walked = false;
        this.blendTicks = DinoAnimator.MOVEMENT_TRANSITION_TICKS;
    }

    /**
     * What the stance controller plays on this frame.
     *
     * @param controller the stance controller
     * @param gait the mix of the walk and the run, or {@code null} for a species with none
     * @param settleTicks the ticks until the legs begin to go back to their default pose ({@link
     *     GaitMix.Numbers#settleTicks}); 0 for legs that stay
     * @param isOnFeet whether the animal stands on the ground and is alive
     * @param main the main controller, or {@code null} before its first frame
     */
    PlayState play(
            StanceController<?> controller,
            @Nullable MixedGait gait,
            int settleTicks,
            boolean isOnFeet,
            @Nullable AnimationController<?> main) {
        // The stance blends out as the walk blends in.
        controller.setTransitionTicks(this.blendTicks);
        if (this.legs == null || gait == null) {
            return controller.blendToRest();
        }
        if (this.isStarting) {
            boolean acts = main != null && main.getCurrentRawAnimation() != null;
            if (this.walked
                    && !acts
                    && controller.liftForStart(this.legs, this.startPoint) == PlayState.CONTINUE) {
                return PlayState.CONTINUE;
            }
            this.isStarting = false;
        }
        if (this.stop != null && isOnFeet && keepsLegs(main)) {
            double settleSeconds =
                    settleTicks == 0 ? Double.POSITIVE_INFINITY : settleTicks / TICKS_PER_SECOND;
            controller.hold(gait, this.legs, this.stop, settleSeconds);
            if (!controller.areLegsBack()) {
                return PlayState.CONTINUE;
            }
        }
        this.stop = null;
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

    /**
     * The step in which a walk ended.
     *
     * @param point the point of the step
     * @param share the share of the run clip, 0 to 1
     * @param shown how much of the mix showed, 0 to 1
     */
    record Stop(double point, double share, double shown) {}
}
