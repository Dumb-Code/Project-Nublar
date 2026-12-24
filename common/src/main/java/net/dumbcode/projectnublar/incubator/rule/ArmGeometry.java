package net.dumbcode.projectnublar.incubator.rule;

import java.util.ArrayList;
import java.util.List;

/**
 * The arm of the Incubator and the parts around it, with the numbers of {@code incubator.geo.json}
 * in the rest pose. All sizes are in model pixels. The turntable of the arm is in no list, because
 * it touches the arm base by design. The leaf strips of the nest are left out too, because eggs
 * stand in them.
 */
public final class ArmGeometry {
    /** The model x of the upright axis about which the whole arm turns. */
    public static final float AXIS_X = -1.5F;

    /** The model z of the upright axis about which the whole arm turns. */
    public static final float AXIS_Z = 0.037_57F;

    /** The level distance from the upright axis to the shoulder. */
    public static final float SHOULDER_OUT = 2.037_57F;

    /** The model y of the shoulder. */
    public static final float SHOULDER_Y = 21.5F;

    /** The length of the upper arm, from the shoulder to the elbow. */
    public static final float UPPER_PX = 10.0F;

    /** The length of the forearm, from the elbow to the wrist. */
    public static final float FORE_PX = 10.0F;

    /** The length of the hand, from the wrist to the tips of the closed fingers. */
    public static final float HAND_PX = 4.975F;

    /** How far the finger tips reach below the top end of an egg. */
    public static final float GRIP_DEPTH_PX = 1.5F;

    /** The model y of the wrist while the claw goes over the eggs. */
    public static final float CARRY_Y = 31.0F;

    /** The room that a fitting egg leaves around the arm. */
    public static final float CLEAR_PX = 0.1F;

    /** The lowest pitch of a pickup direction, in degrees above the level. */
    public static final float PITCH_MIN = 25;

    /** The highest pitch of a pickup direction, in degrees above the level. */
    public static final float PITCH_MAX = 80;

    /** The largest yaw of a pickup direction to each side of the line to the arm, in degrees. */
    public static final float YAW_OFFSET_MAX = 60;

    /** The tray of the nest. */
    static final Cube TRAY = Cube.of(6, 17, -10, 20, 2, 20);

    /** The two cubes of the red button. */
    static final List<Cube> BUTTON =
            List.of(
                    Cube.of(21, 17.189_34, -12.560_66, 3, 1, 3)
                            .turnedX(72.5, 17.189_34, -11.060_66),
                    Cube.of(20.5, 16.189_34, -13.060_66, 4, 1, 4)
                            .turnedX(72.5, 17.189_34, -11.060_66));

    /** The cubes of the arm base, in file order. */
    static final List<Cube> ARM_BASE =
            List.of(
                    Cube.of(-4, 1, -2.5, 13, 3, 5),
                    Cube.of(-4, 4, -2.5, 5, 14, 5),
                    Cube.of(1, 13, -2.475, 15, 5, 4.95).turnedZ(70, 1, 18),
                    Cube.of(-5, 0, -3.5, 13, 1, 7),
                    Cube.of(-4, 10.885_82, -4.175_97, 5, 6, 1).turnedX(-17.5, 14.385_82, -3.675_97),
                    Cube.of(-3, 11, -4.5, 3, 1, 2),
                    Cube.of(-3, 18, -1.5, 3, 1, 3));

    /** The cubes of the closed lid: the lower dome, the upper dome, the lamp cap and the tabs. */
    static final List<Cube> LID =
            List.of(
                    Cube.of(6, 19, -10, 20, 6, 20),
                    Cube.of(7, 25, -9, 18, 4, 18),
                    Cube.of(11, 29.01, -5, 10, 2, 10),
                    Cube.of(26, 18.5, -8, 1, 1, 3.5),
                    Cube.of(26, 18.5, 4.5, 1, 1, 3.5));

    private static final List<Cube> UPPER_ARM =
            List.of(Cube.of(-3, 22.269_23, -3.5, 3, 9.230_77, 3));

    private static final List<Cube> FOREARM =
            List.of(
                    Cube.of(-3.775, 30.5, -3, 4.55, 2, 2).turnedX(45, 31.5, -2),
                    Cube.of(-3.525, 30, -3.5, 4.05, 3, 3).turnedX(45, 31.5, -2),
                    Cube.of(-3.25, 30.5, -10.449_93, 3.5, 2, 7.687_86),
                    Cube.of(-2.98, 30, -11.987_5, 2.96, 3, 9.225_43));

    private static final List<Cube> HAND =
            List.of(Cube.of(-2, 31, -12.987_5, 1, 1, 1), Cube.of(-3, 30, -13.987_5, 3, 3, 1));

    private static final List<Cube> LEFT_FINGER = List.of(Cube.of(-3, 30, -16.987_5, 1.025, 3, 3));

    private static final List<Cube> RIGHT_FINGER =
            List.of(Cube.of(-1.025, 30, -16.987_5, 1.025, 3, 3));

    /** The bones of the arm: the upper arm, the forearm, the hand and the two fingers. */
    static final List<Bone> ARM =
            List.of(
                    new Bone("RoboticHand2", -1.5, 21.5, -2, UPPER_ARM),
                    new Bone("RoboticHand3", -1.5, 31.5, -2.012_5, FOREARM),
                    new Bone("RoboticHand4", -1.5, 31.5, -12.012_5, HAND),
                    new Bone("RoboticHand5", -2.987_5, 31.5, -13.987_5, LEFT_FINGER),
                    new Bone("RoboticHand6", -0.012_5, 31.5, -13.987_5, RIGHT_FINGER));

    /** The boxes of each egg model, by its index in {@link EggShapes}, in the egg's own space. */
    static final List<List<Cube>> EGGS = eggs();

    private ArmGeometry() {
        throw new AssertionError("No instances");
    }

    private static List<List<Cube>> eggs() {
        List<List<Cube>> eggs = new ArrayList<>(EggShapes.COUNT);
        float[] box = new float[6];
        for (int shape = 0; shape < EggShapes.COUNT; shape++) {
            List<Cube> cubes = new ArrayList<>(EggShapes.boxCount(shape));
            for (int i = 0; i < EggShapes.boxCount(shape); i++) {
                EggShapes.box(shape, i, box);
                cubes.add(new Cube(box[0], box[1], box[2], box[3], box[4], box[5], 0, 0));
            }
            eggs.add(List.copyOf(cubes));
        }
        return List.copyOf(eggs);
    }

    /**
     * A bone of the arm in the rest pose.
     *
     * @param name the name of the bone in the model file
     * @param pivotX the model x of the joint about which the bone turns
     * @param pivotY the model y of that joint
     * @param pivotZ the model z of that joint
     * @param cubes the cubes that move with this bone and not with a child of it
     */
    record Bone(String name, double pivotX, double pivotY, double pivotZ, List<Cube> cubes) {}

    /**
     * A box of the model. A cube of the file turns about x or about z, never about both.
     *
     * @param x the model x of the centre, after the turn
     * @param y the model y of the centre, after the turn
     * @param z the model z of the centre, after the turn
     * @param halfX half the size along the box's own x
     * @param halfY half the size along the box's own y
     * @param halfZ half the size along the box's own z
     * @param turnX the turn about x in degrees, with the sign of the model file
     * @param turnZ the turn about z in degrees, with the sign of the model file
     */
    record Cube(
            double x,
            double y,
            double z,
            double halfX,
            double halfY,
            double halfZ,
            double turnX,
            double turnZ) {
        /** Returns the upright cube with this lowest corner and this size, as the file has it. */
        static Cube of(
                double originX,
                double originY,
                double originZ,
                double sizeX,
                double sizeY,
                double sizeZ) {
            return new Cube(
                    originX + sizeX / 2,
                    originY + sizeY / 2,
                    originZ + sizeZ / 2,
                    sizeX / 2,
                    sizeY / 2,
                    sizeZ / 2,
                    0,
                    0);
        }

        /** Returns this upright cube turned about the line along x through the pivot. */
        Cube turnedX(double degrees, double pivotY, double pivotZ) {
            // The file's turns about x and z are left-handed in the space of the cubes.
            double cos = Math.cos(Math.toRadians(degrees));
            double sin = Math.sin(Math.toRadians(degrees));
            double up = y - pivotY;
            double back = z - pivotZ;
            double turnedY = pivotY + up * cos + back * sin;
            double turnedZ = pivotZ + back * cos - up * sin;
            return new Cube(x, turnedY, turnedZ, halfX, halfY, halfZ, degrees, 0);
        }

        /** Returns this upright cube turned about the line along z through the pivot. */
        Cube turnedZ(double degrees, double pivotX, double pivotY) {
            double cos = Math.cos(Math.toRadians(degrees));
            double sin = Math.sin(Math.toRadians(degrees));
            double side = x - pivotX;
            double up = y - pivotY;
            double turnedX = pivotX + side * cos + up * sin;
            double turnedY = pivotY + up * cos - side * sin;
            return new Cube(turnedX, turnedY, z, halfX, halfY, halfZ, 0, degrees);
        }
    }
}
