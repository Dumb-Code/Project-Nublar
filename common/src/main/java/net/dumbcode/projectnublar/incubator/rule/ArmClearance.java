package net.dumbcode.projectnublar.incubator.rule;

import static net.dumbcode.projectnublar.incubator.rule.ArmGeometry.CARRY_Y;
import static net.dumbcode.projectnublar.incubator.rule.ArmGeometry.CLEAR_PX;
import static net.dumbcode.projectnublar.incubator.rule.ArmGeometry.PITCH_MAX;
import static net.dumbcode.projectnublar.incubator.rule.ArmGeometry.PITCH_MIN;
import static net.dumbcode.projectnublar.incubator.rule.ArmGeometry.YAW_OFFSET_MAX;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.DoubleSupplier;
import net.dumbcode.projectnublar.incubator.rule.ArmSolver.LyingEgg;
import org.jetbrains.annotations.Nullable;

/**
 * Where an egg can lie and which poses of the arm are clear, by the real boxes of the model. Every
 * thread has its own work space, so the server and the screen can ask at the same time.
 *
 * <p>An array of eggs holds the eggs of the bed in its first {@code count} places, with no gap and
 * with {@link #MOST_EGGS} at most.
 */
public final class ArmClearance {
    /**
     * The random directions that the server tries for an egg that the player or the arm lays down.
     */
    public static final int RANDOM_TRIES = 24;

    /** The directions of the fixed scan. */
    public static final int SCAN_DIRECTIONS = 108;

    /** The steps of the longest way to a new direction: 120 degrees of yaw and 55 of pitch. */
    private static final int MOST_WAY_SPOTS = 9;

    /** The eggs of a full bed, with each spot on the way of the one that the arm turns. */
    public static final int MOST_EGGS = IncubatorRules.EGG_PLACES - 1 + MOST_WAY_SPOTS;

    /** The cosine of the smallest angle between the old and the new direction: 20 degrees. */
    private static final double LEAST_TURN_COSINE = Math.cos(Math.toRadians(20));

    /** The quarter turns after which the fingers open as the fit rule tests them. */
    private static final int HALF_TURN = 2;

    /** The cubes of the arm that {@link #placeArm} places. */
    static final int ARM_CUBES = 9;

    /** The first of the two finger cubes, which are the last cubes of the arm. */
    static final int FIRST_FINGER = 7;

    /** The places that are kept for the boxes of one egg. */
    static final int EGG_BOXES = mostEggBoxes();

    private static final int SCAN_YAWS = 9;
    private static final int SCAN_YAW_STEP = 15;
    private static final int SCAN_PITCH_STEP = 5;

    /** The result of a scan in which no direction fits. */
    private static final int NO_FIT = -1;

    /** An egg is tested at rest and turned about its long axis by 15 to 75 degrees. */
    private static final int EGG_TURNS = 6;

    private static final int EGG_TURN_DEGREES = 15;

    /** The poses of the arm at one egg: first the ones with open fingers. */
    private static final int FIT_POSES = 22;

    private static final int OPEN_POSES = 9;
    private static final float DOWN_ROLL_DEGREES = 22.5F;

    /** Room for the elbow between the fit poses, including a return from part way down. */
    private static final double SIDE_CLEAR_PX = 1;

    private static final int BLOCK_PX = 16;
    private static final int SIDE_SHIFT_X = -2 * BLOCK_PX;

    /** The places of the arm's bones in {@link ArmGeometry#ARM}. */
    private static final int UPPER_ARM = 0;

    private static final int FOREARM = 1;
    private static final int HAND = 2;
    private static final int LEFT_FINGER = 3;
    private static final int RIGHT_FINGER = 4;

    /** The first arm cube of each bone, and the end. */
    private static final int[] boneStarts = {0, 1, 5, FIRST_FINGER, 8, ARM_CUBES};

    /** Where the shift starts in a motion: nine numbers of the turned axes, then the shift. */
    private static final int SHIFT = 9;

    private static final int MOTION_NUMBERS = 12;

    /** Boxes that only touch are apart, also when their numbers are rounded. */
    private static final double SLACK = 1.0E-6;

    /** A vector that is shorter than this has no direction. */
    private static final double NO_LENGTH = 1.0E-6;

    private static final double SQRT_3 = Math.sqrt(3);
    private static final int NO_EGG = -1;

    /** The tray, the button and the arm base, which never move. */
    static final Boxes obstacles = Boxes.of(obstacleCubes());

    private static final Boxes armAtRest = Boxes.of(armCubes());
    private static final Boxes closedLid = Boxes.of(ArmGeometry.LID);
    private static final Boxes sideGlass = sideGlass();
    private static final Boxes[] uprightEggs = uprightEggs();

    private static final ThreadLocal<WorkSpace> WORK_SPACES =
            ThreadLocal.withInitial(WorkSpace::new);

    private ArmClearance() {
        throw new AssertionError("No instances");
    }

    /**
     * Returns whether an egg can lie here beside the other eggs: it stays under the closed lid and
     * cuts no egg, also while one of the two turns about its long axis.
     */
    public static boolean eggFits(EggSpot spot, EggSpot[] others, int count) {
        WorkSpace work = WORK_SPACES.get();
        work.placeBed(others, count, EGG_TURNS);
        work.asked.set(spot);
        return work.eggFits(others, count);
    }

    /**
     * Returns whether the arm can take and turn an egg here: it reaches the egg, and it has room
     * beside the machine and the other eggs.
     */
    public static boolean armFits(EggSpot spot, EggSpot[] others, int count) {
        WorkSpace work = WORK_SPACES.get();
        work.placeBed(others, count, EGG_TURNS);
        work.asked.set(spot);
        return work.armFits(others, count, CLEAR_PX);
    }

    /**
     * Returns whether an egg can lie here, and the arm can still turn each egg of the bed.
     *
     * <p>The arm is tested in 22 poses at each egg, and it moves between them. There the claw can
     * cut an egg. A test holds such a cut at 0.4 px: over 600 beds that were filled by hand the
     * deepest one is 0.365 px, and none lasts longer than 3.5 ticks. This is accepted, because a
     * wider room or more poses let fewer beds reach nine eggs, and so small a cut of a moving claw
     * is not seen.
     */
    public static boolean fits(EggSpot spot, EggSpot[] others, int count) {
        return fits(spot, others, count, CLEAR_PX);
    }

    /** As the public rule, with another room around the arm. */
    static boolean fits(EggSpot spot, EggSpot[] others, int count, double clearPx) {
        WorkSpace work = WORK_SPACES.get();
        work.placeBed(others, count, EGG_TURNS);
        work.asked.set(spot);
        return work.fits(others, count, clearPx);
    }

    /**
     * Returns an egg with one direction of the fixed scan: from the steepest pitch down, and for
     * each pitch from the line to the arm to both sides.
     *
     * @param index the place in the scan, 0 to 107
     * @throws IndexOutOfBoundsException if the scan has no such place
     */
    public static EggSpot scanSpot(float x, float z, int shape, int index) {
        Objects.checkIndex(index, SCAN_DIRECTIONS);
        return EggSpot.of(x, z, scanPitch(index), scanYawOffset(index), shape);
    }

    private static float scanPitch(int index) {
        return PITCH_MAX - SCAN_PITCH_STEP * (index / SCAN_YAWS);
    }

    private static float scanYawOffset(int index) {
        int side = index % SCAN_YAWS;
        int offset = (side + 1) / 2 * SCAN_YAW_STEP;
        return side % 2 == 0 ? -offset : offset;
    }

    /** Returns the egg with the first direction of the scan that fits, or null for no room. */
    public static @Nullable EggSpot firstFit(
            float x, float z, int shape, EggSpot[] others, int count) {
        int index = firstFitIndex(x, z, shape, others, count);
        return index == NO_FIT ? null : scanSpot(x, z, shape, index);
    }

    /** Returns whether any direction of the scan fits. The screen shows such a place as free. */
    public static boolean spotFits(float x, float z, int shape, EggSpot[] others, int count) {
        return firstFitIndex(x, z, shape, others, count) != NO_FIT;
    }

    /** Returns the place in the scan of the first direction that fits. It makes no object. */
    private static int firstFitIndex(float x, float z, int shape, EggSpot[] others, int count) {
        WorkSpace work = WORK_SPACES.get();
        work.placeBed(others, count, EGG_TURNS);
        work.asked.setPlace(x, z, shape);
        for (int index = 0; index < SCAN_DIRECTIONS; index++) {
            work.asked.lean(scanPitch(index), scanYawOffset(index));
            if (work.fits(others, count, CLEAR_PX)) {
                return index;
            }
        }
        return NO_FIT;
    }

    /**
     * Returns a turn with the end that random draws give it: a new direction of the egg, and one,
     * two or three quarter turns about its long axis. When no random try fits, the egg gets a
     * direction of the fixed scan, and only when none of those fits it turns in place. After an odd
     * number of quarter turns the fingers open level. Where that has no room, it gets half a turn.
     *
     * @param turn the turn of the egg
     * @param egg where the egg lies
     * @param others the other eggs of the bed
     * @param draws gives random numbers from 0 to 1: one for the pitch and one for the yaw of each
     *     try, then one for the quarter turns, then one for the start of the scan if it is needed
     */
    public static ArmEvent withDrawnEnd(
            ArmEvent turn, EggSpot egg, EggSpot[] others, int count, DoubleSupplier draws) {
        WorkSpace work = WORK_SPACES.get();
        work.placeBed(others, count, EGG_TURNS);
        EggSpot next = null;
        for (int i = 0; i < RANDOM_TRIES && next == null; i++) {
            EggSpot tried = drawDirection(egg, draws);
            next = work.turnFits(egg, tried, others, count) ? tried : null;
        }
        int quarterTurns = 1 + (int) (3 * draws.getAsDouble());
        if (next == null) {
            next = scanForTurn(work, egg, others, count, draws.getAsDouble());
        }
        work.asked.set(next == null ? egg : next);
        if (quarterTurns != HALF_TURN && !work.canOpenLevel(others, count)) {
            quarterTurns = HALF_TURN;
        }
        return turn.endingAt(next, quarterTurns);
    }

    /**
     * Returns the first direction of the scan to which the arm can turn an egg, or null for none.
     *
     * @param start where the scan begins, 0 to 1: else each egg would come to the steepest pitch
     */
    private static @Nullable EggSpot scanForTurn(
            WorkSpace work, EggSpot egg, EggSpot[] others, int count, double start) {
        int first = (int) (start * SCAN_DIRECTIONS);
        for (int i = 0; i < SCAN_DIRECTIONS; i++) {
            int index = (first + i) % SCAN_DIRECTIONS;
            EggSpot tried = scanSpot(egg.x(), egg.z(), egg.shape(), index);
            if (work.turnFits(egg, tried, others, count)) {
                return tried;
            }
        }
        return null;
    }

    private static EggSpot drawDirection(EggSpot egg, DoubleSupplier draws) {
        double pitch = PITCH_MIN + draws.getAsDouble() * (PITCH_MAX - PITCH_MIN);
        double yawOffset = (2 * draws.getAsDouble() - 1) * YAW_OFFSET_MAX;
        return EggSpot.of(egg.x(), egg.z(), (float) pitch, (float) yawOffset, egg.shape());
    }

    /**
     * Returns whether a solved pose of the arm cuts neither the machine nor an egg. A pose that
     * only comes closer than the room of the fit rule is clear.
     *
     * @param lidHeightPx how far the lid is up
     * @param skip the place of an egg that is not tested, or -1
     */
    public static boolean frameClear(
            ArmFrame frame, float lidHeightPx, EggSpot[] eggs, int count, int skip) {
        WorkSpace work = WORK_SPACES.get();
        work.placeBed(eggs, count, 1);
        placeLid(lidHeightPx, work.lid);
        placeArm(frame, work.arm, 0);
        return work.armClear(eggs, count, skip, 0);
    }

    private static boolean reaches(LyingEgg egg, ArmFrame scratch) {
        ArmSolver.setGrip(egg, scratch);
        if (!ArmSolver.solve(scratch)) {
            return false;
        }
        scratch.y = CARRY_Y;
        return ArmSolver.solve(scratch);
    }

    /**
     * Sets one of the 22 poses in which the arm is tested at an egg: at three heights of the way
     * down with the roll to both sides, open at both ends of the turn, above the egg, and closed at
     * each 15 degrees of the turn. The poses that refuse the most eggs come first.
     */
    private static void setFitPose(LyingEgg egg, int pose, ArmFrame out) {
        ArmSolver.setGrip(egg, out);
        out.claw = pose < OPEN_POSES ? ArmTimeline.CLAW_OPEN : EggShapes.fitDegrees(egg.shape);
        if (pose < 6) {
            int quarters = 3 - pose / 2;
            out.y = CARRY_Y + (out.y - CARRY_Y) * quarters / 4;
            out.roll = (pose % 2 == 0 ? DOWN_ROLL_DEGREES : -DOWN_ROLL_DEGREES) * quarters;
        } else if (pose < 8) {
            out.roll = pose == 6 ? 90 : 270;
        } else if (pose < OPEN_POSES) {
            out.y = CARRY_Y;
        } else {
            out.roll = 90 + EGG_TURN_DEGREES * (pose - OPEN_POSES);
        }
        ArmSolver.solve(out);
    }

    /** Places the lid at a height above its closed place. */
    static void placeLid(float heightPx, Boxes out) {
        for (int i = 0; i < closedLid.size(); i++) {
            out.setRaised(i, closedLid, i, heightPx);
        }
    }

    /**
     * Places the boxes of an egg in the nest.
     *
     * @param spinDegrees the turn about the long axis, in the sense of the claw's roll
     * @param first the place of the egg's first box
     */
    static void placeEgg(EggSpot spot, double spinDegrees, Boxes out, int first) {
        LyingEgg egg = WORK_SPACES.get().other;
        egg.set(spot);
        placeEgg(egg, spinDegrees, out, first);
    }

    private static void placeEgg(LyingEgg egg, double spinDegrees, Boxes out, int first) {
        double[] motion = WORK_SPACES.get().motion;
        // The egg's y axis is its long axis. Its x axis is level, as in a level claw that holds it.
        double level = Math.sqrt(egg.dirX * egg.dirX + egg.dirZ * egg.dirZ);
        double sideX = level < NO_LENGTH ? 1 : egg.dirZ / level;
        double sideZ = level < NO_LENGTH ? 0 : -egg.dirX / level;
        double underX = -sideZ * egg.dirY;
        double underY = sideZ * egg.dirX - sideX * egg.dirZ;
        double underZ = sideX * egg.dirY;

        double cos = Math.cos(Math.toRadians(spinDegrees));
        double sin = Math.sin(Math.toRadians(spinDegrees));
        motion[0] = sideX * cos - underX * sin;
        motion[1] = -underY * sin;
        motion[2] = sideZ * cos - underZ * sin;
        motion[3] = egg.dirX;
        motion[4] = egg.dirY;
        motion[5] = egg.dirZ;
        motion[6] = underX * cos + sideX * sin;
        motion[7] = underY * cos;
        motion[8] = underZ * cos + sideZ * sin;
        motion[SHIFT] = egg.x;
        motion[SHIFT + 1] = ArmSolver.baseY(egg.dirX, egg.dirY, egg.dirZ, egg.shape);
        motion[SHIFT + 2] = egg.z;

        Boxes upright = uprightEggs[egg.shape];
        for (int i = 0; i < upright.size(); i++) {
            out.setMoved(first + i, upright, i, motion);
        }
    }

    /**
     * Places the nine arm cubes of a solved frame: one of the upper arm, four of the forearm, two
     * of the hand and one of each finger.
     *
     * @param first the place of the first cube
     */
    static void placeArm(ArmFrame frame, Boxes out, int first) {
        WorkSpace work = WORK_SPACES.get();
        float[] points = work.points;
        double[] motion = work.motion;
        double[] hand = work.hand;
        ArmSolver.points(frame, points);

        setLink(frame.yaw, frame.upper - 90, motion);
        pin(motion, UPPER_ARM, points[0], points[1], points[2]);
        moveBone(UPPER_ARM, motion, out, first);

        setLink(frame.yaw, frame.fore, motion);
        pin(motion, FOREARM, points[3], points[4], points[5]);
        moveBone(FOREARM, motion, out, first);

        ArmSolver.handAxes(frame, hand);
        pin(hand, HAND, points[6], points[7], points[8]);
        moveBone(HAND, hand, out, first);

        setFinger(LEFT_FINGER, frame.claw, hand, motion);
        moveBone(LEFT_FINGER, motion, out, first);
        setFinger(RIGHT_FINGER, -frame.claw, hand, motion);
        moveBone(RIGHT_FINGER, motion, out, first);
    }

    /**
     * Writes the corners of the two finger cubes of a solved frame in model pixels.
     *
     * @param out48 gets the eight corners of {@code RoboticHand5}, then the ones of {@code
     *     RoboticHand6}, each as x, y and z; bit 0 of a corner's number is the far end on x of the
     *     cube in the model file, bit 1 on y and bit 2 on z
     */
    public static void fingerCorners(ArmFrame frame, float[] out48) {
        Boxes arm = WORK_SPACES.get().arm;
        placeArm(frame, arm, 0);
        int at = 0;
        for (int finger = FIRST_FINGER; finger < ARM_CUBES; finger++) {
            for (int corner = 0; corner < 8; corner++) {
                for (int axis = 0; axis < 3; axis++) {
                    out48[at] = (float) arm.corner(finger, corner, axis);
                    at++;
                }
            }
        }
    }

    /** Sets the axes of a link that turns with the arm and rises from its rest pose. */
    private static void setLink(double yawDegrees, double riseDegrees, double[] motion) {
        double yawCos = Math.cos(Math.toRadians(yawDegrees));
        double yawSin = Math.sin(Math.toRadians(yawDegrees));
        double cos = Math.cos(Math.toRadians(riseDegrees));
        double sin = Math.sin(Math.toRadians(riseDegrees));
        motion[0] = yawCos;
        motion[1] = 0;
        motion[2] = yawSin;
        motion[3] = -sin * yawSin;
        motion[4] = cos;
        motion[5] = sin * yawCos;
        motion[6] = -cos * yawSin;
        motion[7] = -sin;
        motion[8] = cos * yawCos;
    }

    /** Sets the motion of a finger that opens about the hand's y axis at its own joint. */
    private static void setFinger(int bone, double degrees, double[] hand, double[] motion) {
        double cos = Math.cos(Math.toRadians(degrees));
        double sin = Math.sin(Math.toRadians(degrees));
        for (int axis = 0; axis < 3; axis++) {
            motion[axis] = hand[axis] * cos - hand[6 + axis] * sin;
            motion[3 + axis] = hand[3 + axis];
            motion[6 + axis] = hand[axis] * sin + hand[6 + axis] * cos;
        }
        ArmGeometry.Bone joint = ArmGeometry.ARM.get(bone);
        double x = moved(hand, 0, joint.pivotX(), joint.pivotY(), joint.pivotZ());
        double y = moved(hand, 1, joint.pivotX(), joint.pivotY(), joint.pivotZ());
        double z = moved(hand, 2, joint.pivotX(), joint.pivotY(), joint.pivotZ());
        pin(motion, bone, x, y, z);
    }

    /** Sets the shift of a motion so that the joint of the bone comes to this point. */
    private static void pin(double[] motion, int bone, double x, double y, double z) {
        ArmGeometry.Bone joint = ArmGeometry.ARM.get(bone);
        motion[SHIFT] = 0;
        motion[SHIFT + 1] = 0;
        motion[SHIFT + 2] = 0;
        double jointX = moved(motion, 0, joint.pivotX(), joint.pivotY(), joint.pivotZ());
        double jointY = moved(motion, 1, joint.pivotX(), joint.pivotY(), joint.pivotZ());
        double jointZ = moved(motion, 2, joint.pivotX(), joint.pivotY(), joint.pivotZ());
        motion[SHIFT] = x - jointX;
        motion[SHIFT + 1] = y - jointY;
        motion[SHIFT + 2] = z - jointZ;
    }

    private static void moveBone(int bone, double[] motion, Boxes out, int first) {
        for (int cube = boneStarts[bone]; cube < boneStarts[bone + 1]; cube++) {
            out.setMoved(first + cube, armAtRest, cube, motion);
        }
    }

    /** Returns the x, y or z (axis 0 to 2) of a point after a motion. */
    private static double moved(double[] motion, int axis, double x, double y, double z) {
        return turned(motion, axis, x, y, z) + motion[SHIFT + axis];
    }

    private static double turned(double[] motion, int axis, double x, double y, double z) {
        return motion[axis] * x + motion[3 + axis] * y + motion[6 + axis] * z;
    }

    private static boolean allApart(
            Boxes a, int firstA, int countA, Boxes b, int firstB, int countB, double clearPx) {
        for (int i = firstA; i < firstA + countA; i++) {
            for (int j = firstB; j < firstB + countB; j++) {
                if (!apart(a, i, b, j, clearPx)) {
                    return false;
                }
            }
        }
        return true;
    }

    /** Returns whether a gap of this size or more is between two boxes. */
    static boolean apart(Boxes a, int i, Boxes b, int j, double clearPx) {
        return spheresApart(a, i, b, j, clearPx) || gap(a, i, b, j, clearPx) >= clearPx - SLACK;
    }

    /**
     * Returns whether the spheres around two boxes are so far apart that the boxes need no exact
     * test. When the spheres around the boxes, each grown by half the gap, do not meet, an axis of
     * {@link #gap} parts the boxes by the gap or more.
     */
    static boolean spheresApart(Boxes a, int i, Boxes b, int j, double clearPx) {
        double x = a.centre(i, 0) - b.centre(j, 0);
        double y = a.centre(i, 1) - b.centre(j, 1);
        double z = a.centre(i, 2) - b.centre(j, 2);
        double reach = a.radius(i) + b.radius(j) + SQRT_3 * clearPx;
        return x * x + y * y + z * z >= reach * reach;
    }

    /**
     * Returns the widest gap between two boxes along the 15 axes of the separating-axis test: the
     * three axes of each box and the nine directions across an edge of each. A value below 0 says
     * how deep the boxes cut each other. The real distance is this gap or more.
     *
     * @param enough the search ends at the first gap that is this wide
     */
    static double gap(Boxes a, int i, Boxes b, int j, double enough) {
        double widest = Double.NEGATIVE_INFINITY;
        for (int axis = 0; axis < 3 && widest < enough; axis++) {
            widest = Math.max(widest, gapOnAxis(a, i, b, j, a, i, axis));
        }
        for (int axis = 0; axis < 3 && widest < enough; axis++) {
            widest = Math.max(widest, gapOnAxis(a, i, b, j, b, j, axis));
        }
        for (int pair = 0; pair < 9 && widest < enough; pair++) {
            widest = Math.max(widest, gapAcross(a, i, pair / 3, b, j, pair % 3));
        }
        return widest;
    }

    private static double gapOnAxis(
            Boxes a, int i, Boxes b, int j, Boxes owner, int box, int axis) {
        double x = owner.axis(box, axis, 0);
        double y = owner.axis(box, axis, 1);
        double z = owner.axis(box, axis, 2);
        return gapAlong(a, i, b, j, x, y, z);
    }

    private static double gapAcross(Boxes a, int i, int axisA, Boxes b, int j, int axisB) {
        double ax = a.axis(i, axisA, 0);
        double ay = a.axis(i, axisA, 1);
        double az = a.axis(i, axisA, 2);
        double bx = b.axis(j, axisB, 0);
        double by = b.axis(j, axisB, 1);
        double bz = b.axis(j, axisB, 2);
        double x = ay * bz - az * by;
        double y = az * bx - ax * bz;
        double z = ax * by - ay * bx;
        double length = Math.sqrt(x * x + y * y + z * z);
        if (length < NO_LENGTH) {
            // The axes of the boxes test two parallel edges already.
            return Double.NEGATIVE_INFINITY;
        }
        return gapAlong(a, i, b, j, x / length, y / length, z / length);
    }

    private static double gapAlong(Boxes a, int i, Boxes b, int j, double x, double y, double z) {
        double between =
                (a.centre(i, 0) - b.centre(j, 0)) * x
                        + (a.centre(i, 1) - b.centre(j, 1)) * y
                        + (a.centre(i, 2) - b.centre(j, 2)) * z;
        return Math.abs(between) - a.reach(i, x, y, z) - b.reach(j, x, y, z);
    }

    private static int mostEggBoxes() {
        int most = 0;
        for (List<ArmGeometry.Cube> egg : ArmGeometry.EGGS) {
            most = Math.max(most, egg.size());
        }
        return most;
    }

    private static List<ArmGeometry.Cube> obstacleCubes() {
        List<ArmGeometry.Cube> cubes = new ArrayList<>();
        cubes.add(ArmGeometry.TRAY);
        cubes.addAll(ArmGeometry.BUTTON);
        cubes.addAll(ArmGeometry.ARM_BASE);
        return cubes;
    }

    /** The elbow can reach the glass on the tower side, also one block forward or back. */
    private static Boxes sideGlass() {
        List<ArmGeometry.Cube> domes = ArmGeometry.LID.subList(0, 2);
        List<ArmGeometry.Cube> glass = new ArrayList<>(3 * domes.size());
        for (int z = -BLOCK_PX; z <= BLOCK_PX; z += BLOCK_PX) {
            for (ArmGeometry.Cube dome : domes) {
                glass.add(
                        new ArmGeometry.Cube(
                                dome.x() + SIDE_SHIFT_X,
                                dome.y(),
                                dome.z() + z,
                                dome.halfX(),
                                dome.halfY(),
                                dome.halfZ(),
                                dome.turnX(),
                                dome.turnZ()));
            }
        }
        return Boxes.of(glass);
    }

    private static List<ArmGeometry.Cube> armCubes() {
        List<ArmGeometry.Cube> cubes = new ArrayList<>(ARM_CUBES);
        for (ArmGeometry.Bone bone : ArmGeometry.ARM) {
            cubes.addAll(bone.cubes());
        }
        return cubes;
    }

    private static Boxes[] uprightEggs() {
        Boxes[] eggs = new Boxes[EggShapes.COUNT];
        for (int shape = 0; shape < eggs.length; shape++) {
            eggs[shape] = Boxes.of(ArmGeometry.EGGS.get(shape));
        }
        return eggs;
    }

    /** A fixed number of turned boxes in one array. Each can be set again with no new object. */
    static final class Boxes {
        // The centre, the half sizes, the box's own x, y and z axes, and the radius around it.
        private static final int STRIDE = 16;
        private static final int HALF = 3;
        private static final int AXES = 6;
        private static final int RADIUS = 15;

        private final double[] values;

        Boxes(int size) {
            values = new double[size * STRIDE];
        }

        /** Returns the boxes of the model in the rest pose. */
        static Boxes of(List<ArmGeometry.Cube> cubes) {
            Boxes boxes = new Boxes(cubes.size());
            for (int i = 0; i < cubes.size(); i++) {
                boxes.set(i, cubes.get(i));
            }
            return boxes;
        }

        int size() {
            return values.length / STRIDE;
        }

        private void set(int box, ArmGeometry.Cube cube) {
            int at = box * STRIDE;
            values[at] = cube.x();
            values[at + 1] = cube.y();
            values[at + 2] = cube.z();
            values[at + HALF] = cube.halfX();
            values[at + HALF + 1] = cube.halfY();
            values[at + HALF + 2] = cube.halfZ();
            values[at + RADIUS] =
                    Math.sqrt(
                            cube.halfX() * cube.halfX()
                                    + cube.halfY() * cube.halfY()
                                    + cube.halfZ() * cube.halfZ());

            // A cube turns about x or about z only, so one of the two turns is none.
            double cosX = Math.cos(Math.toRadians(cube.turnX()));
            double sinX = Math.sin(Math.toRadians(cube.turnX()));
            double cosZ = Math.cos(Math.toRadians(cube.turnZ()));
            double sinZ = Math.sin(Math.toRadians(cube.turnZ()));
            int axes = at + AXES;
            values[axes] = cosZ;
            values[axes + 1] = -sinZ;
            values[axes + 2] = 0;
            values[axes + 3] = sinZ;
            values[axes + 4] = cosZ * cosX;
            values[axes + 5] = -sinX;
            values[axes + 6] = 0;
            values[axes + 7] = sinX;
            values[axes + 8] = cosX;
        }

        private void setMoved(int box, Boxes rest, int restBox, double[] motion) {
            int at = box * STRIDE;
            int from = restBox * STRIDE;
            copySize(at, rest, from);
            double[] old = rest.values;
            for (int axis = 0; axis < 3; axis++) {
                values[at + axis] = moved(motion, axis, old[from], old[from + 1], old[from + 2]);
                for (int own = from + AXES; own < from + RADIUS; own += 3) {
                    values[at + own - from + axis] =
                            turned(motion, axis, old[own], old[own + 1], old[own + 2]);
                }
            }
        }

        private void setRaised(int box, Boxes rest, int restBox, double heightPx) {
            System.arraycopy(rest.values, restBox * STRIDE, values, box * STRIDE, STRIDE);
            values[box * STRIDE + 1] += heightPx;
        }

        private void copySize(int at, Boxes rest, int from) {
            values[at + HALF] = rest.values[from + HALF];
            values[at + HALF + 1] = rest.values[from + HALF + 1];
            values[at + HALF + 2] = rest.values[from + HALF + 2];
            values[at + RADIUS] = rest.values[from + RADIUS];
        }

        private double centre(int box, int axis) {
            return values[box * STRIDE + axis];
        }

        private double radius(int box) {
            return values[box * STRIDE + RADIUS];
        }

        /** Returns the model x, y or z (part 0 to 2) of one of the box's own axes. */
        private double axis(int box, int axis, int part) {
            return values[box * STRIDE + AXES + 3 * axis + part];
        }

        /** Returns how far the box reaches from its centre along a direction of the model. */
        private double reach(int box, double x, double y, double z) {
            double sum = 0;
            for (int axis = 0; axis < 3; axis++) {
                double along = axis(box, axis, 0) * x + axis(box, axis, 1) * y;
                along += axis(box, axis, 2) * z;
                sum += Math.abs(along) * values[box * STRIDE + HALF + axis];
            }
            return sum;
        }

        /**
         * Returns the model x, y or z (axis 0 to 2) of a corner.
         *
         * @param corner 0 to 7: bit 0 is the far end on the box's own x, bit 1 on y, bit 2 on z
         */
        double corner(int box, int corner, int axis) {
            double place = centre(box, axis);
            for (int own = 0; own < 3; own++) {
                double half = values[box * STRIDE + HALF + own];
                boolean far = ((corner >> own) & 1) == 1;
                place += axis(box, own, axis) * (far ? half : -half);
            }
            return place;
        }
    }

    /** The arrays that one thread fills again for each question. */
    private static final class WorkSpace {
        private final ArmFrame frame = new ArmFrame();
        private final float[] points = new float[12];
        private final double[] hand = new double[MOTION_NUMBERS];
        private final double[] motion = new double[MOTION_NUMBERS];
        private final Boxes arm = new Boxes(ARM_CUBES);
        private final Boxes lid = new Boxes(ArmGeometry.LID.size());

        /** The egg that a question is about. */
        private final LyingEgg asked = new LyingEgg();

        /** Any other egg, while its boxes or its arm are placed. */
        private final LyingEgg other = new LyingEgg();

        /** The boxes of the asked egg, at rest and at each turn. */
        private final Boxes egg = new Boxes(EGG_TURNS * EGG_BOXES);

        /** The eggs of the bed, each at rest and at each turn. */
        private final Boxes bed = new Boxes(MOST_EGGS * EGG_TURNS * EGG_BOXES);

        /** The arm at each egg of the bed, placed when the first question needs it. */
        private final Boxes bedArms = new Boxes(MOST_EGGS * FIT_POSES * ARM_CUBES);

        private boolean bedArmsPlaced;

        private void placeBed(EggSpot[] eggs, int count, int turns) {
            for (int i = 0; i < count; i++) {
                for (int turn = 0; turn < turns; turn++) {
                    placeEgg(eggs[i], turn * EGG_TURN_DEGREES, bed, bedBox(i, turn));
                }
            }
            bedArmsPlaced = false;
        }

        private static int bedBox(int place, int turn) {
            return (place * EGG_TURNS + turn) * EGG_BOXES;
        }

        private boolean fits(EggSpot[] others, int count, double clearPx) {
            return eggFits(others, count)
                    && armFits(others, count, clearPx)
                    && clearOfBedArms(others, count, clearPx);
        }

        /**
         * Returns whether the arm can swing an egg to a new direction beside the placed bed: the
         * new one fits, it is no small turn, and the egg and the arm are clear on the whole way.
         */
        private boolean turnFits(EggSpot from, EggSpot to, EggSpot[] others, int count) {
            double cosine =
                    from.dirX() * to.dirX() + from.dirY() * to.dirY() + from.dirZ() * to.dirZ();
            asked.set(to);
            if (cosine > LEAST_TURN_COSINE || !fits(others, count, CLEAR_PX)) {
                return false;
            }
            HandPose grip = ArmSolver.grip(from);
            int steps = ArmSolver.stepsBetween(grip, to);
            for (int step = 1; step < steps; step++) {
                asked.set(ArmSolver.between(grip, to, (double) step / steps));
                if (!eggFits(others, count) || !armFits(others, count, CLEAR_PX)) {
                    return false;
                }
            }
            return true;
        }

        /**
         * Returns whether the claw has room to let go of the asked egg with its fingers level. The
         * fit rule tests an open claw at an egg only with one finger above the other.
         */
        private boolean canOpenLevel(EggSpot[] others, int count) {
            ArmSolver.setGrip(asked, frame);
            frame.claw = ArmTimeline.CLAW_OPEN;
            ArmSolver.solve(frame);
            placeArm(frame, arm, 0);
            placeLid(LidLift.LIFT_PX, lid);
            return armClear(others, count, NO_EGG, CLEAR_PX);
        }

        private boolean eggFits(EggSpot[] others, int count) {
            int boxes = uprightEggs[asked.shape].size();
            for (int turn = 0; turn < EGG_TURNS; turn++) {
                int first = turn * EGG_BOXES;
                placeEgg(asked, turn * EGG_TURN_DEGREES, egg, first);
                if (!insideLid(first, boxes) || !apartFromBed(first, boxes, others, count, 0)) {
                    return false;
                }
            }
            for (int turn = 1; turn < EGG_TURNS; turn++) {
                if (!apartFromBed(0, boxes, others, count, turn)) {
                    return false;
                }
            }
            return true;
        }

        private boolean apartFromBed(
                int first, int boxes, EggSpot[] others, int count, int bedTurn) {
            for (int i = 0; i < count; i++) {
                int otherBoxes = uprightEggs[others[i].shape()].size();
                if (!allApart(egg, first, boxes, bed, bedBox(i, bedTurn), otherBoxes, 0)) {
                    return false;
                }
            }
            return true;
        }

        private boolean insideLid(int first, int boxes) {
            for (int box = first; box < first + boxes; box++) {
                for (int corner = 0; corner < 8; corner++) {
                    double x = egg.corner(box, corner, 0);
                    double y = egg.corner(box, corner, 1);
                    double z = egg.corner(box, corner, 2);
                    if (!underDome(0, x, y, z) && !underDome(1, x, y, z)) {
                        return false;
                    }
                }
            }
            return true;
        }

        /** Returns whether a point above the tray is under the lower (0) or the upper dome (1). */
        private static boolean underDome(int dome, double x, double y, double z) {
            ArmGeometry.Cube glass = ArmGeometry.LID.get(dome);
            return Math.abs(x - glass.x()) <= glass.halfX() + SLACK
                    && Math.abs(z - glass.z()) <= glass.halfZ() + SLACK
                    && y <= glass.y() + glass.halfY() + SLACK;
        }

        private boolean armFits(EggSpot[] others, int count, double clearPx) {
            if (!reaches(asked, frame)) {
                return false;
            }
            int boxes = uprightEggs[asked.shape].size();
            int fingers = ARM_CUBES - FIRST_FINGER;
            placeEgg(asked, 0, egg, 0);
            placeLid(LidLift.LIFT_PX, lid);
            for (int pose = 0; pose < FIT_POSES; pose++) {
                setFitPose(asked, pose, frame);
                placeArm(frame, arm, 0);
                if (!armClear(others, count, NO_EGG, clearPx)
                        || !allApart(
                                sideGlass, 0, sideGlass.size(), arm, 0, ARM_CUBES, SIDE_CLEAR_PX)) {
                    return false;
                }
                boolean open = pose < OPEN_POSES;
                if (open && !allApart(arm, FIRST_FINGER, fingers, egg, 0, boxes, clearPx)) {
                    return false;
                }
            }
            return true;
        }

        /** Returns whether the placed arm is clear of the machine and of the eggs at rest. */
        private boolean armClear(EggSpot[] eggs, int count, int skip, double clearPx) {
            if (!allApart(obstacles, 0, obstacles.size(), arm, 0, ARM_CUBES, clearPx)
                    || !allApart(lid, 0, lid.size(), arm, 0, ARM_CUBES, clearPx)) {
                return false;
            }
            for (int i = 0; i < count; i++) {
                int boxes = uprightEggs[eggs[i].shape()].size();
                boolean tested = i != skip;
                if (tested && !allApart(bed, bedBox(i, 0), boxes, arm, 0, ARM_CUBES, clearPx)) {
                    return false;
                }
            }
            return true;
        }

        /** Returns whether the asked egg leaves room for the arm at each egg of the bed. */
        private boolean clearOfBedArms(EggSpot[] others, int count, double clearPx) {
            if (!bedArmsPlaced) {
                placeBedArms(others, count);
            }
            int boxes = uprightEggs[asked.shape].size();
            int cubes = count * FIT_POSES * ARM_CUBES;
            return allApart(bedArms, 0, cubes, egg, 0, boxes, clearPx);
        }

        private void placeBedArms(EggSpot[] eggs, int count) {
            for (int i = 0; i < count; i++) {
                other.set(eggs[i]);
                for (int pose = 0; pose < FIT_POSES; pose++) {
                    setFitPose(other, pose, frame);
                    placeArm(frame, bedArms, (i * FIT_POSES + pose) * ARM_CUBES);
                }
            }
            bedArmsPlaced = true;
        }
    }
}
