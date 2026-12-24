package net.dumbcode.projectnublar.entity.dinosaur;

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
 */
public class DinoBodyRotationControl extends BodyRotationControl {

    /** A body this near to the yaw has caught up with it, in degrees. */
    private static final float CAUGHT_UP_DEGREES = 0.1F;

    private final Dinosaur dinosaur;
    /** The body follows the yaw, also while it stands. */
    private boolean followsYaw;

    public DinoBodyRotationControl(Dinosaur dinosaur) {
        super(dinosaur);
        this.dinosaur = dinosaur;
    }

    @Override
    public void clientTick() {
        float before = this.dinosaur.yBodyRot;
        super.clientTick();
        float yaw = this.dinosaur.getYRot();
        this.followsYaw = followsYaw(this.followsYaw, Mth.degreesDifferenceAbs(this.dinosaur.yRotO, yaw),
                Mth.degreesDifferenceAbs(before, yaw));
        float wanted = this.followsYaw
                ? wantedYaw(before, this.dinosaur.yBodyRot, yaw, this.dinosaur.yRotO)
                : this.dinosaur.yBodyRot;
        this.dinosaur.yBodyRot = before + TurnEasing.bodyStep(Mth.wrapDegrees(wanted - before), this.dinosaur.maxTurnDegrees());
        this.dinosaur.yHeadRot = Mth.rotateIfNecessary(this.dinosaur.yHeadRot, this.dinosaur.yBodyRot, (float) this.dinosaur.getMaxHeadYRot());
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
