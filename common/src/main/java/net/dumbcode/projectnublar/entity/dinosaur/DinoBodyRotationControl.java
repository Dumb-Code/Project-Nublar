package net.dumbcode.projectnublar.entity.dinosaur;

import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.NewcomerLook;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.TurnEasing;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.control.BodyRotationControl;

/**
 * Body yaw with easing (playtest 4 fix P12b, motion cause 3). Vanilla's body control copies the yaw into the
 * body yaw while the animal moves, so the drawn body followed every step of the yaw, and after a stop it
 * jumped to the yaw in one tick. This control lets vanilla choose the body yaw it wants (the yaw while
 * moving, toward the head while standing), then moves the body only part of the way there each tick
 * ({@link TurnEasing#bodyStep}, with the animal's own top turn on both sides). Vanilla clamps the head yaw to
 * {@link Mob#getMaxHeadYRot} of the body yaw it chose; the eased body lags that, so the head is clamped again
 * against the eased body (fix round 1), and the
 * drawn head never turns farther from the body than the limit. It runs on both sides, like vanilla's.
 * <p>
 * A turn on the spot (F2.2): vanilla takes the yaw into the body only while the body moves, so an animal that turned
 * where it stood was drawn in its old direction, and swung round when it walked off. From the first tick in which the
 * yaw turns, a standing body follows the yaw too, until it has caught up ({@link #followsYaw}, {@link #wantedYaw}). A
 * look turns the body with no change of the yaw, so that stays vanilla's.
 * <p>
 * A look at a newcomer of the herd (D732): an animal that may turn its body for it ({@link NewcomerLook#turnTo})
 * makes a turn on the spot to it, with stepping legs. Any other one that stands keeps its body where it is. The body
 * of an animal that is down never turns.
 */
public class DinoBodyRotationControl extends BodyRotationControl {

    /** A body this near to the yaw has caught up with it, in degrees. */
    private static final float CAUGHT_UP_DEGREES = 0.1F;

    private final Dinosaur dinosaur;
    /** The body follows the yaw, also while it stands. */
    private boolean followsYaw;
    /** In the last tick the animal looked at a newcomer that did not turn its body. */
    private boolean heldBefore;

    public DinoBodyRotationControl(Dinosaur dinosaur) {
        super(dinosaur);
        this.dinosaur = dinosaur;
    }

    /** Returns whether an animal is down: it sits down, lies or gets up. Both sides. */
    public static boolean isDown(Dinosaur dinosaur) {
        return dinosaur.isSitting() || dinosaur.isResting() || dinosaur.isRising();
    }

    @Override
    public void clientTick() {
        // No client and no animal without AI looks at a newcomer.
        Dinosaur newcomer = this.dinosaur.isEffectiveAi() ? this.dinosaur.newcomerToLookAt() : null;
        boolean isHeld = newcomer != null && !NewcomerLook.turnTo(this.dinosaur, newcomer);
        // Vanilla's look control goes on for one tick after the look, and the body would follow the head.
        boolean isHeldByLook = isHeld || this.heldBefore;
        this.heldBefore = isHeld;
        float before = this.dinosaur.yBodyRot;
        super.clientTick();
        float wanted = isDown(this.dinosaur) ? before : this.chooseYaw(before, isHeldByLook);
        this.dinosaur.yBodyRot = before + TurnEasing.bodyStep(Mth.wrapDegrees(wanted - before), this.dinosaur.maxTurnDegrees());
        this.dinosaur.yHeadRot = Mth.rotateIfNecessary(this.dinosaur.yHeadRot, this.dinosaur.yBodyRot, (float) this.dinosaur.getMaxHeadYRot());
    }

    /**
     * The yaw that the body turns to, after vanilla has set the one that it wants.
     *
     * @param before       the yaw of the body before this tick
     * @param isHeldByLook the look of this tick does not turn a standing body
     */
    private float chooseYaw(float before, boolean isHeldByLook) {
        float vanilla = this.dinosaur.yBodyRot;
        float yaw = this.dinosaur.getYRot();
        this.followsYaw = followsYaw(this.followsYaw, Mth.degreesDifferenceAbs(this.dinosaur.yRotO, yaw),
                Mth.degreesDifferenceAbs(before, yaw));
        if (this.followsYaw) {
            return wantedYaw(before, vanilla, yaw, this.dinosaur.yRotO);
        }
        // Vanilla takes the yaw itself while the animal moves.
        return isHeldByLook && vanilla != yaw ? before : vanilla;
    }

    /**
     * Returns whether a body follows the yaw in this tick. It begins with a tick in which the yaw turns as in a step of
     * a turn ({@link Dinosaur#TURN_STEP_DEGREES}): a client gets the yaw of a standing animal rounded, and the
     * correction of that, 0.47 degrees per tick, is no turn.
     *
     * @param followed whether it followed in the last tick
     * @param yawTurn  how far the yaw turned in this tick, in degrees, 0 or more
     * @param gap      how far the body is from the yaw, in degrees, 0 or more
     */
    static boolean followsYaw(boolean followed, float yawTurn, float gap) {
        return yawTurn >= Dinosaur.TURN_STEP_DEGREES || followed && gap > CAUGHT_UP_DEGREES;
    }

    /**
     * Returns the yaw that a body which follows the yaw turns to. While the yaw comes nearer to a standing body, the
     * body waits for it: after a look the yaw of an animal lies behind its body, and a client sees it come back over
     * some ticks before the turn begins.
     *
     * @param body    the yaw of the body
     * @param vanilla the body yaw that vanilla wants: the yaw while the animal moves
     * @param yaw     the yaw
     * @param lastYaw the yaw one tick before
     */
    static float wantedYaw(float body, float vanilla, float yaw, float lastYaw) {
        boolean waits = vanilla != yaw
                && Mth.degreesDifferenceAbs(body, yaw) < Mth.degreesDifferenceAbs(body, lastYaw);
        return waits ? body : yaw;
    }
}
