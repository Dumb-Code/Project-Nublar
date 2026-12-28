package net.dumbcode.projectnublar.entity.vehicle.rule;

import java.util.Arrays;

/**
 * How a car stands on uneven ground: the tilt of its body, its height, and how far each wheel hangs
 * down to its own ground. One object per vehicle holds the last answer; {@link #solve} writes a new
 * one into it.
 *
 * <p>The numbers belong to a model that is drawn in this way. Its wheels stand on height 0. The
 * model rises by {@link #chassisHeight()} and turns about the point at height 0 between its first
 * and its last axle, {@link #pivotForward()}: first by the roll about its length, then by the pitch
 * about its width. Last, each wheel moves by its {@link #wheelOffset}.
 *
 * <p>Not thread-safe: use one object on one side only.
 */
public final class GroundPose {

    private static final int ROUNDS = 5;
    private static final double MAX_PITCH_DEGREES = 37.0;
    private static final double MAX_ROLL_DEGREES = 32.0;

    /** Wheels that stand this near to the first or the last axle, in blocks, are on it. */
    private static final double SAME_AXLE_BLOCKS = 0.01;

    private final double[] wheelOffsets;
    private double pitchDegrees;
    private double rollDegrees;
    private double chassisHeight;
    private double pivotForward;

    /** The sines and cosines of the two angles, which every wheel place of a round needs. */
    private double sinPitch;

    private double cosPitch = 1.0;
    private double sinRoll;
    private double cosRoll = 1.0;

    /** The heights that a round reads: per corner wheel, NaN for a wheel with no ground. */
    private double frontLeft;

    private double frontRight;
    private double rearLeft;
    private double rearRight;

    /**
     * Creates the pose of a car that stands level.
     *
     * @param wheelCount the number of wheels of the vehicle
     */
    public GroundPose(int wheelCount) {
        wheelOffsets = new double[wheelCount];
    }

    /**
     * Makes this the pose of a car that stands level, as a new one is, so that it can be reused.
     */
    public void setLevel() {
        setTilt(0.0, 0.0);
        chassisHeight = 0.0;
    }

    /** The ground around a vehicle, in its own frame. */
    @FunctionalInterface
    public interface Heights {

        /**
         * Returns the height of the ground at a point, in blocks above the vehicle's place.
         *
         * @param forward blocks ahead of the vehicle's place
         * @param left blocks to the left of it
         * @return the height, or NaN where there is no ground
         */
        double at(double forward, double left);
    }

    /** Returns the tilt along the length in degrees; positive lifts the nose. */
    public double pitchDegrees() {
        return pitchDegrees;
    }

    /**
     * Returns the tilt to the side in degrees; positive lifts the right side, so the car leans to
     * the left. {@link BodySprings.State#leanRadians()} has the same sign.
     */
    public double rollDegrees() {
        return rollDegrees;
    }

    /**
     * Returns how many blocks the model stands above the vehicle's place, at {@link
     * #pivotForward()}. On a slope this can be negative.
     */
    public double chassisHeight() {
        return chassisHeight;
    }

    /**
     * Returns the point about which the model turns, in blocks ahead of the vehicle's place: the
     * middle between the first and the last axle.
     */
    public double pivotForward() {
        return pivotForward;
    }

    /**
     * Returns how many blocks a wheel moves from its place in the tilted model to its own ground,
     * straight up in the world. The highest wheel has 0; the others hang down, so their offsets are
     * below 0, by at most the travel.
     *
     * @param wheel the index of the wheel in the arrays of {@link #solve}
     */
    public double wheelOffset(int wheel) {
        return wheelOffsets[wheel];
    }

    /**
     * Sets a car on the ground under it. Only the wheels of the first and the last axle tilt the
     * car. A corner wheel with no ground is left out; with fewer than three on the ground the car
     * keeps the tilt that {@code out} holds. A wheel with no ground hangs down by the full travel,
     * and with no ground under any wheel the height stays as it was.
     *
     * @param out the pose of this vehicle, made for this number of wheels
     * @param ground the ground; asked 20 times for the tilt, then once per wheel
     * @param wheelForward the wheels, in blocks ahead of the vehicle's place, in any order
     * @param wheelLeft the wheels, in blocks to the left of it; same order
     * @param baseline blocks between the first and the last axle
     * @param track blocks between the left and the right wheels
     * @param travel the largest offset of a wheel, in blocks
     * @throws IllegalArgumentException if the number of wheels does not fit {@code out}
     */
    public static void solve(
            GroundPose out,
            Heights ground,
            double[] wheelForward,
            double[] wheelLeft,
            double baseline,
            double track,
            double travel) {
        int wheels = out.wheelOffsets.length;
        if (wheelForward.length != wheels || wheelLeft.length != wheels) {
            throw new IllegalArgumentException(
                    "A pose for "
                            + wheels
                            + " wheels got "
                            + wheelForward.length
                            + " and "
                            + wheelLeft.length
                            + " wheel places");
        }

        double first = Double.NEGATIVE_INFINITY;
        double last = Double.POSITIVE_INFINITY;
        for (double forward : wheelForward) {
            first = Math.max(first, forward);
            last = Math.min(last, forward);
        }
        out.pivotForward = (first + last) / 2.0;

        out.tilt(ground, wheelForward, wheelLeft, first, last, baseline, track);
        out.settle(ground, wheelForward, wheelLeft, travel);
    }

    /** Finds pitch and roll: five rounds, each from the wheel places at the tilt before. */
    private void tilt(
            Heights ground,
            double[] wheelForward,
            double[] wheelLeft,
            double first,
            double last,
            double baseline,
            double track) {
        double lastPitch = pitchDegrees;
        double lastRoll = rollDegrees;
        setTilt(0.0, 0.0);

        for (int round = 0; round < ROUNDS; round++) {
            if (readCorners(ground, wheelForward, wheelLeft, first, last) < 3) {
                setTilt(lastPitch, lastRoll);
                return;
            }

            // Each side with both of its corner wheels on the ground gives a climb, each axle a
            // bank. With all four this is the mean front height minus the mean rear height.
            double climb = meanOfPresent(frontLeft - rearLeft, frontRight - rearRight);
            double bank = meanOfPresent(frontRight - frontLeft, rearRight - rearLeft);
            setTilt(
                    angleDegrees(climb / baseline, MAX_PITCH_DEGREES),
                    angleDegrees(bank / track, MAX_ROLL_DEGREES));
        }
    }

    /** Reads the ground under the four corner wheels and returns how many of them have ground. */
    private int readCorners(
            Heights ground, double[] wheelForward, double[] wheelLeft, double first, double last) {
        int found = 0;
        for (int i = 0; i < wheelForward.length; i++) {
            boolean front = first - wheelForward[i] < SAME_AXLE_BLOCKS;
            boolean rear = wheelForward[i] - last < SAME_AXLE_BLOCKS;
            if (!front && !rear) {
                continue;
            }

            double height = heightUnder(ground, wheelForward[i], wheelLeft[i]);
            if (!Double.isNaN(height)) {
                found++;
            }
            setCorner(front, wheelLeft[i] > 0.0, height);
        }
        return found;
    }

    private void setTilt(double pitch, double roll) {
        pitchDegrees = pitch;
        rollDegrees = roll;
        sinPitch = Math.sin(Math.toRadians(pitch));
        cosPitch = Math.cos(Math.toRadians(pitch));
        sinRoll = Math.sin(Math.toRadians(roll));
        cosRoll = Math.cos(Math.toRadians(roll));
    }

    /** Returns the ground under a wheel, at the place to which the tilt moves that wheel. */
    private double heightUnder(Heights ground, double forward, double left) {
        double along = forward - pivotForward;
        return ground.at(
                pivotForward + along * cosPitch + left * sinRoll * sinPitch, left * cosRoll);
    }

    private void setCorner(boolean front, boolean left, double height) {
        if (front && left) {
            frontLeft = height;
        } else if (front) {
            frontRight = height;
        } else if (left) {
            rearLeft = height;
        } else {
            rearRight = height;
        }
    }

    /** Finds the height at which no wheel is in the ground, then each wheel's way to its own. */
    private void settle(Heights ground, double[] wheelForward, double[] wheelLeft, double travel) {
        double highest = Double.NEGATIVE_INFINITY;
        for (int i = 0; i < wheelOffsets.length; i++) {
            double height = heightUnder(ground, wheelForward[i], wheelLeft[i]);
            double rise =
                    (wheelForward[i] - pivotForward) * sinPitch - wheelLeft[i] * sinRoll * cosPitch;

            // The height that the model must have for this wheel to stand on its ground.
            double needed = height - rise;
            wheelOffsets[i] = needed;
            if (needed > highest) {
                highest = needed;
            }
        }

        if (highest == Double.NEGATIVE_INFINITY) {
            Arrays.fill(wheelOffsets, -travel);
            return;
        }
        chassisHeight = highest;
        for (int i = 0; i < wheelOffsets.length; i++) {
            double offset = wheelOffsets[i] - highest;
            wheelOffsets[i] = Double.isNaN(offset) ? -travel : Math.max(-travel, offset);
        }
    }

    /** Returns the mean of two values, or the one that is not NaN. */
    private static double meanOfPresent(double a, double b) {
        if (Double.isNaN(a)) {
            return b;
        }
        return Double.isNaN(b) ? a : (a + b) / 2.0;
    }

    private static double angleDegrees(double sine, double maxDegrees) {
        double degrees = Math.toDegrees(Math.asin(Math.clamp(sine, -1.0, 1.0)));
        return Math.clamp(degrees, -maxDegrees, maxDegrees);
    }
}
