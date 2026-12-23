package net.dumbcode.projectnublar.client.incubator;

import com.geckolib.animation.state.BoneSnapshot;
import com.geckolib.renderer.base.BoneSnapshots;
import net.dumbcode.projectnublar.incubator.rule.ArmFrame;
import net.dumbcode.projectnublar.incubator.rule.ArmSolver;

/**
 * The turns of the arm's bones for one {@link ArmFrame}, each in the space of its parent bone.
 * Mutable and reused, so a frame makes no object. Client render thread only.
 *
 * <p>GeckoLib draws the x of a model file mirrored and turns a bone by z * y * x in that mirrored
 * space. So a turn about x keeps the sign that it has among the cubes of the file, and a turn about
 * y or z has the other sign.
 */
final class ArmBones {
    /** The angle of the upper arm above the level in the rest pose of the model, in degrees. */
    private static final float UPPER_AT_REST = 90;

    /** The x, y and z axis of the hand among the cubes of the file, each as three numbers. */
    private final double[] hand = new double[9];

    // All turns are in radians, as GeckoLib takes them.
    private float yaw;
    private float upper;
    private float fore;
    private float handX;
    private float handY;
    private float handZ;
    private float claw;

    /** Works out the turns for a solved frame. */
    void set(ArmFrame frame) {
        yaw = (float) Math.toRadians(frame.yaw);
        // The upper arm and the forearm lie in one upright plane, so their angles add up.
        upper = (float) Math.toRadians(frame.upper - UPPER_AT_REST);
        fore = (float) Math.toRadians(frame.fore - (frame.upper - UPPER_AT_REST));
        claw = (float) Math.toRadians(frame.claw);
        setHand(frame);
    }

    /**
     * Sets the turn of the hand: the turn that it has in the model, with the turn of the forearm
     * taken off. The hand can point beside the plane of the arm, so the angles cannot be taken off
     * one by one.
     */
    private void setHand(ArmFrame frame) {
        ArmSolver.handAxes(frame, hand);
        double yawCos = Math.cos(Math.toRadians(frame.yaw));
        double yawSin = Math.sin(Math.toRadians(frame.yaw));
        double foreCos = Math.cos(Math.toRadians(frame.fore));
        double foreSin = Math.sin(Math.toRadians(frame.fore));
        double upX = -foreSin * yawSin;
        double upZ = foreSin * yawCos;
        double backX = -foreCos * yawSin;
        double backZ = foreCos * yawCos;

        // Row and column of the hand's turn in the space of the forearm. In the mirrored space of
        // GeckoLib a number with exactly one 0 in its name has the other sign.
        double m00 = along(0, yawCos, 0, yawSin);
        double m01 = -along(1, yawCos, 0, yawSin);
        double m02 = -along(2, yawCos, 0, yawSin);
        double m10 = -along(0, upX, foreCos, upZ);
        double m11 = along(1, upX, foreCos, upZ);
        double m12 = along(2, upX, foreCos, upZ);
        double m20 = -along(0, backX, -foreSin, backZ);

        // The z turn comes first and the other two are read after it is taken off. So the three
        // still give the right turn when the y turn is 90 degrees and x and z share one axis.
        double z = Math.atan2(m10, m00);
        double cos = Math.cos(z);
        double sin = Math.sin(z);
        handX = (float) Math.atan2(sin * m02 - cos * m12, cos * m11 - sin * m01);
        handY = (float) Math.atan2(-m20, cos * m00 + sin * m10);
        handZ = (float) z;
    }

    /** Returns how far an axis of the hand (0 to 2) goes along a direction of the model. */
    private double along(int axis, double x, double y, double z) {
        int at = 3 * axis;
        return hand[at] * x + hand[at + 1] * y + hand[at + 2] * z;
    }

    /** Turns the bones of this frame. A bone that the model does not have is left out. */
    void turn(BoneSnapshots snapshots) {
        turn(snapshots, "RoboticHand1", 0, yaw, 0);
        turn(snapshots, "RoboticHand2", upper, 0, 0);
        turn(snapshots, "RoboticHand3", fore, 0, 0);
        turn(snapshots, "RoboticHand4", handX, handY, handZ);
        turn(snapshots, "RoboticHand5", 0, -claw, 0);
        turn(snapshots, "RoboticHand6", 0, claw, 0);
    }

    private static void turn(BoneSnapshots snapshots, String bone, float x, float y, float z) {
        BoneSnapshot snapshot = snapshots.get(bone).orElse(null);
        if (snapshot != null) {
            snapshot.setRotation(x, y, z);
        }
    }
}
