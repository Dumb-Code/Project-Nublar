package net.dumbcode.projectnublar.incubator.rule;

import static net.dumbcode.projectnublar.incubator.rule.ArmGeometry.AXIS_X;
import static net.dumbcode.projectnublar.incubator.rule.ArmGeometry.AXIS_Z;
import static net.dumbcode.projectnublar.incubator.rule.ArmGeometry.CARRY_Y;
import static net.dumbcode.projectnublar.incubator.rule.ArmGeometry.FORE_PX;
import static net.dumbcode.projectnublar.incubator.rule.ArmGeometry.GRIP_DEPTH_PX;
import static net.dumbcode.projectnublar.incubator.rule.ArmGeometry.HAND_PX;
import static net.dumbcode.projectnublar.incubator.rule.ArmGeometry.SHOULDER_OUT;
import static net.dumbcode.projectnublar.incubator.rule.ArmGeometry.SHOULDER_Y;
import static net.dumbcode.projectnublar.incubator.rule.ArmGeometry.UPPER_PX;

import java.util.List;

/**
 * The angles that bring the arm's claw to a place, in closed form. The upper arm and the forearm
 * lie in one upright plane through the shoulder, with the elbow up.
 */
public final class ArmSolver {
    /** The shortest reach from the shoulder. The folded arm has no angle at 0. */
    private static final double REACH_MIN = 0.5;

    /** The longest reach from the shoulder, a little short of the two links in one line. */
    private static final double REACH_MAX = 19.9;

    /** The longest step between two directions of an egg that are tested on its way. */
    private static final double LONGEST_STEP_DEGREES = 15;

    /** A direction with a smaller level part has no side of its own. */
    static final double UPRIGHT = 1.0E-6;

    private ArmSolver() {
        throw new AssertionError("No instances");
    }

    /**
     * Works out the yaw, the upper and the fore angle that bring the wrist to the frame's point.
     *
     * @return false when the point is out of reach; the arm then points at it
     */
    public static boolean solve(ArmFrame frame) {
        double fromAxisX = frame.x - AXIS_X;
        double fromAxisZ = frame.z - AXIS_Z;
        double out = Math.sqrt(fromAxisX * fromAxisX + fromAxisZ * fromAxisZ) - SHOULDER_OUT;
        double up = frame.y - SHOULDER_Y;
        double distance = Math.sqrt(out * out + up * up);
        double reach = Math.clamp(distance, REACH_MIN, REACH_MAX);

        double rise = Math.atan2(up, out);
        double squares = UPPER_PX * UPPER_PX + reach * reach - FORE_PX * FORE_PX;
        double upper = rise + Math.acos(squares / (2 * UPPER_PX * reach));
        double foreOut = reach * Math.cos(rise) - UPPER_PX * Math.cos(upper);
        double foreUp = reach * Math.sin(rise) - UPPER_PX * Math.sin(upper);

        frame.yaw = (float) yawDegrees(frame.x, frame.z);
        frame.upper = (float) Math.toDegrees(upper);
        frame.fore = (float) Math.toDegrees(Math.atan2(foreUp, foreOut));
        return distance == reach;
    }

    /** Returns the arm's yaw toward a model point, -180 to 180; 0 for a point on the axis. */
    static double yawDegrees(double x, double z) {
        return Math.toDegrees(Math.atan2(x - AXIS_X, AXIS_Z - z));
    }

    /**
     * Returns the model y of the egg's base centre: the lowest corner of the tilted egg rests on
     * the tray. An egg that the claw turns keeps this height, or it would slide in the grip. So its
     * edges go up to 0.47 px into the tray in the middle of a turn.
     */
    public static float baseY(EggSpot spot) {
        return baseY(spot.dirX(), spot.dirY(), spot.dirZ(), spot.shape());
    }

    /** As the public one, for an egg with this pickup direction. */
    static float baseY(float dirX, float dirY, float dirZ, int shape) {
        double level = Math.sqrt(dirX * dirX + dirZ * dirZ);
        List<ArmGeometry.Cube> cubes = ArmGeometry.EGGS.get(shape);
        double lowest = Double.POSITIVE_INFINITY;
        for (int i = 0; i < cubes.size(); i++) {
            ArmGeometry.Cube cube = cubes.get(i);
            double bottom = (cube.y() - cube.halfY()) * dirY;
            lowest = Math.min(lowest, bottom - cube.halfZ() * level);
        }
        return (float) (IncubatorRules.TRAY_TOP_Y - lowest);
    }

    /**
     * Returns the hand that holds an egg: the finger tips are 1.5 px below the egg's top end, and
     * the hand points along the egg toward its base. The roll is 0 and the claw is closed on the
     * egg.
     */
    public static HandPose grip(EggSpot spot) {
        return gripFrame(spot).toHandPose();
    }

    /** Returns the grip pose with the wrist straight above it at the carry height. */
    public static HandPose carry(EggSpot spot) {
        ArmFrame hand = gripFrame(spot);
        hand.y = CARRY_Y;
        return hand.toHandPose();
    }

    private static ArmFrame gripFrame(EggSpot spot) {
        LyingEgg egg = new LyingEgg();
        egg.set(spot);
        ArmFrame hand = new ArmFrame();
        setGrip(egg, hand);
        return hand;
    }

    /** Sets the hand of the frame as {@link #grip} gives it, with no new object. */
    static void setGrip(LyingEgg egg, ArmFrame out) {
        setGrip(egg.x, egg.z, egg.dirX, egg.dirY, egg.dirZ, egg.shape, out);
    }

    private static void setGrip(
            float x, float z, float dirX, float dirY, float dirZ, int shape, ArmFrame out) {
        float along = EggShapes.lengthPx(shape) - GRIP_DEPTH_PX + HAND_PX;
        out.x = x + dirX * along;
        out.y = baseY(dirX, dirY, dirZ, shape) + dirY * along;
        out.z = z + dirZ * along;
        out.dirX = -dirX;
        out.dirY = -dirY;
        out.dirZ = -dirZ;
        out.roll = 0;
        out.claw = EggShapes.gripDegrees(shape);
    }

    // The way of an egg to another direction. Its side and its tilt go evenly, the side the short
    // way. Mixing the two directions as vectors can stand the egg upright.

    /** Returns the side to which an egg leans, in degrees about the upright. */
    static double sideDegrees(double dirX, double dirZ) {
        return Math.toDegrees(Math.atan2(-dirX, dirZ));
    }

    /** Returns the angle of an egg from the upright, in degrees. */
    static double tiltDegrees(double dirX, double dirY, double dirZ) {
        return Math.toDegrees(Math.atan2(Math.hypot(dirX, dirZ), dirY));
    }

    /** Returns the side of the egg in a grip less the one of another egg, the short way round. */
    static double sideDifference(HandPose from, EggSpot to) {
        double fromSide = sideDegrees(-from.dirX(), -from.dirZ());
        return ArmTimeline.shortWay(fromSide - sideDegrees(to.dirX(), to.dirZ()));
    }

    /** Returns the tilt of the egg in a grip less the one of another egg. */
    static double tiltDifference(HandPose from, EggSpot to) {
        double fromTilt = tiltDegrees(-from.dirX(), -from.dirY(), -from.dirZ());
        return fromTilt - tiltDegrees(to.dirX(), to.dirY(), to.dirZ());
    }

    /**
     * Sets the grip of an egg on its way to a new direction, with no new object. Its base centre
     * stays at the same x and z.
     *
     * @param from the grip in the old direction
     * @param to the egg in the new direction
     * @param share the share of the way, from 0 to 1
     */
    static void setGripBetween(HandPose from, EggSpot to, double share, ArmFrame out) {
        double left = 1 - share;
        double side = sideDegrees(to.dirX(), to.dirZ()) + sideDifference(from, to) * left;
        double tilt =
                tiltDegrees(to.dirX(), to.dirY(), to.dirZ()) + tiltDifference(from, to) * left;
        double level = Math.sin(Math.toRadians(tilt));
        setGrip(
                to.x(),
                to.z(),
                (float) (-Math.sin(Math.toRadians(side)) * level),
                (float) Math.cos(Math.toRadians(tilt)),
                (float) (Math.cos(Math.toRadians(side)) * level),
                to.shape(),
                out);
    }

    /**
     * Returns the egg whose grip {@link #setGripBetween} gives; at the end of the way {@code to}.
     */
    static EggSpot between(HandPose from, EggSpot to, double share) {
        if (share >= 1) {
            return to;
        }
        ArmFrame hand = new ArmFrame();
        setGripBetween(from, to, share, hand);
        return new EggSpot(to.x(), to.z(), -hand.dirX, -hand.dirY, -hand.dirZ, to.shape());
    }

    /** Returns the number of equal steps, of 15 degrees or less, on the way to a new direction. */
    static int stepsBetween(HandPose from, EggSpot to) {
        double degrees = Math.hypot(sideDifference(from, to), tiltDifference(from, to));
        return (int) Math.ceil(degrees / LONGEST_STEP_DEGREES);
    }

    /**
     * The numbers of an {@link EggSpot}, mutable and reused. The scan of the free places tries many
     * directions with one of these, so it makes no object for each.
     */
    static final class LyingEgg {
        float x;
        float z;
        float dirX;
        float dirY;
        float dirZ;
        int shape;

        /** Takes the three numbers of a new direction. */
        private final float[] direction = new float[3];

        void set(EggSpot spot) {
            x = spot.x();
            z = spot.z();
            dirX = spot.dirX();
            dirY = spot.dirY();
            dirZ = spot.dirZ();
            shape = spot.shape();
        }

        /** Sets the place and the shape. The direction stays. */
        void setPlace(float newX, float newZ, int newShape) {
            x = newX;
            z = newZ;
            shape = newShape;
        }

        /** Sets the direction to the one that {@link EggSpot#of} gives at this place. */
        void lean(float pitchDegrees, float yawOffsetDegrees) {
            EggSpot.writeDirection(x, z, pitchDegrees, yawOffsetDegrees, direction);
            dirX = direction[0];
            dirY = direction[1];
            dirZ = direction[2];
        }
    }

    /**
     * Writes the joints of a solved frame in model pixels.
     *
     * @param out12 gets the shoulder, the elbow, the wrist and the middle of the finger tips, each
     *     as x, y and z
     */
    public static void points(ArmFrame frame, float[] out12) {
        double yaw = Math.toRadians(frame.yaw);
        double levelX = Math.sin(yaw);
        double levelZ = -Math.cos(yaw);
        double upper = Math.toRadians(frame.upper);
        double fore = Math.toRadians(frame.fore);

        double elbowOut = SHOULDER_OUT + UPPER_PX * Math.cos(upper);
        double elbowY = SHOULDER_Y + UPPER_PX * Math.sin(upper);
        double wristOut = elbowOut + FORE_PX * Math.cos(fore);
        double wristY = elbowY + FORE_PX * Math.sin(fore);

        setPoint(out12, 0, levelX * SHOULDER_OUT, SHOULDER_Y, levelZ * SHOULDER_OUT);
        setPoint(out12, 3, levelX * elbowOut, elbowY, levelZ * elbowOut);
        setPoint(out12, 6, levelX * wristOut, wristY, levelZ * wristOut);
        setPoint(
                out12,
                9,
                levelX * wristOut + frame.dirX * HAND_PX,
                wristY + frame.dirY * HAND_PX,
                levelZ * wristOut + frame.dirZ * HAND_PX);
    }

    private static void setPoint(float[] out, int at, double outX, double y, double outZ) {
        out[at] = (float) (AXIS_X + outX);
        out[at + 1] = (float) y;
        out[at + 2] = (float) (AXIS_Z + outZ);
    }

    /**
     * Writes where the hand's own x, y and z axes point in the model, each as a unit vector of
     * three numbers. In the rest pose they are the axes of the model. At a roll of 0 the x axis,
     * across which the fingers open, is level. The z axis goes from the finger tips to the wrist,
     * which is the pickup direction of a held egg, and the roll turns x toward y about it.
     *
     * @param out9 gets the three axes in its first nine places
     */
    public static void handAxes(ArmFrame frame, double[] out9) {
        double level = Math.sqrt(frame.dirX * frame.dirX + frame.dirZ * frame.dirZ);
        double yaw = Math.toRadians(frame.yaw);
        double sideX = level < UPRIGHT ? Math.cos(yaw) : -frame.dirZ / level;
        double sideZ = level < UPRIGHT ? Math.sin(yaw) : frame.dirX / level;
        double overX = -sideZ * frame.dirY;
        double overY = sideZ * frame.dirX - sideX * frame.dirZ;
        double overZ = sideX * frame.dirY;

        double cos = Math.cos(Math.toRadians(frame.roll));
        double sin = Math.sin(Math.toRadians(frame.roll));
        out9[0] = sideX * cos + overX * sin;
        out9[1] = overY * sin;
        out9[2] = sideZ * cos + overZ * sin;
        out9[3] = overX * cos - sideX * sin;
        out9[4] = overY * cos;
        out9[5] = overZ * cos - sideZ * sin;
        out9[6] = -frame.dirX;
        out9[7] = -frame.dirY;
        out9[8] = -frame.dirZ;
    }
}
