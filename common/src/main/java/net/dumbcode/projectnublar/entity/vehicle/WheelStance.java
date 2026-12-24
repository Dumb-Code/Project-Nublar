package net.dumbcode.projectnublar.entity.vehicle;

import java.util.Arrays;
import net.dumbcode.projectnublar.entity.vehicle.rule.BodySprings;
import net.dumbcode.projectnublar.entity.vehicle.rule.GroundPose;
import net.dumbcode.projectnublar.entity.vehicle.rule.WheelGround;

/**
 * How the body of a vehicle stands on the wheels that have ground under them. A client draws the
 * body with it, and the server puts the riders where that body is.
 *
 * <p>One per vehicle and side. {@link #read} fills it anew for each place of the vehicle.
 */
public final class WheelStance {
    /** The body turns by at most this many degrees in a tick, but see {@link #mostPitch}. */
    public static final double MAX_TURN = 4.9;

    /**
     * On the ground the last degrees go by this share per tick. Slabs and stairs under the wheels
     * then do not rattle the body.
     */
    private static final double SETTLE_SHARE = 0.7;

    /** A turn that is this near to its end, in degrees, is over. */
    public static final double SETTLED = 0.05;

    /** The share of the pitch of a ramp that a car takes on while it drives its wheelbase. */
    private static final double JEEP_PITCH_SHARE = 0.7;

    /** The middle axle of a truck lifts it in a shorter way than its whole wheelbase. */
    private static final double TRUCK_PITCH_SHARE = 1.25;

    /**
     * The tyres of a Jeep may be this much deeper in the ground than its springs lift them, in
     * blocks. So its body skips the small edges of a ramp, and its driver does not hop on them.
     */
    private static final double JEEP_SINKS = 0.15;

    /**
     * Blocks carry a car with no other ground when a wheel is this far in them, in blocks. The
     * corners of steps reach nearly as far into a wheel on their smooth slope.
     */
    private static final double CARRIED_FROM = 0.4;

    /** The part of the travel at which a wheel counts as hanging. */
    private static final double HANGING = 1.0 - 1.0E-6;

    /** An end of the car with no wheel on the ground rises by at most this per tick, in blocks. */
    private static final double FREE_RISE = 0.03;

    /** The sine of the steepest pitch of a car with a free end. */
    private static final double STEEPEST = 0.7;

    private final VehicleSpec spec;
    private final double travel;
    private final double pitchShare;

    /** How far a wheel may be in its ground before the springs lift it, in blocks. */
    private final double deepest;

    /** Per wheel: the height of its ground in the world, and whether it has one. */
    private final double[] ground;

    private final boolean[] touches;

    /** Per wheel: the real top of its block column above the vehicle's place, or NaN. */
    private final double[] tops;

    /** The middle of the axles, in blocks ahead of the vehicle's place. */
    private double pivot;

    /**
     * Creates the stance of one vehicle.
     *
     * @param kind its kind
     */
    public WheelStance(VehicleKind kind) {
        spec = kind.spec();
        boolean heavy = kind == VehicleKind.TRUCK;
        travel = BodySprings.Setting.STRONG.travel(heavy);
        pitchShare = heavy ? TRUCK_PITCH_SHARE : JEEP_PITCH_SHARE;
        deepest = heavy ? travel : travel + JEEP_SINKS;
        ground = new double[spec.wheelCount()];
        touches = new boolean[spec.wheelCount()];
        tops = new double[spec.wheelCount()];
        Arrays.fill(tops, Double.NaN);
    }

    /**
     * Notes the top of the block column under each wheel. The ground that a vehicle drives on is
     * smooth and cuts the corners of these blocks. This reads no block: {@link
     * VehicleTerrain#groundPose} must have looked at the ground of this place before.
     */
    public void readTops(VehicleEntity vehicle) {
        WheelGround wheels = VehicleTerrain.lastDrawnWheels(vehicle);
        for (int wheel = 0; wheel < tops.length; wheel++) {
            tops[wheel] = wheels.top(wheel);
        }
    }

    /**
     * Returns the tops of {@link #readTops} above the vehicle's place, in the order of {@link
     * VehicleSpec#wheelForward}; NaN for a wheel with no block in reach. A test writes its own.
     */
    public double[] tops() {
        return tops;
    }

    /**
     * Works the height of each wheel's ground out of a pose, which holds them only together.
     *
     * @param pose the pose on the ground
     * @param placeY the height of the vehicle's place in the world
     */
    public void read(GroundPose pose, double placeY) {
        pivot = pose.pivotForward();
        for (int wheel = 0; wheel < ground.length; wheel++) {
            double offset = pose.wheelOffset(wheel);
            touches[wheel] = offset > -travel * HANGING;
            ground[wheel] =
                    placeY
                            + pose.chassisHeight()
                            + offset
                            + rise(wheel, pose.pitchDegrees(), pose.rollDegrees());
        }
    }

    /** Returns whether a wheel has ground that its springs can reach in the pose on the ground. */
    public boolean touches(int wheel) {
        return touches[wheel];
    }

    /** Returns the height of the ground of a wheel in the world; it counts while it touches. */
    public double ground(int wheel) {
        return ground[wheel];
    }

    /** Returns whether a wheel of the first or the last axle, which tilt the car, has no ground. */
    public boolean aCornerHangs() {
        int axles = touches.length / 2;
        return !touches[0] || !touches[axles - 1] || !touches[axles] || !touches[2 * axles - 1];
    }

    /**
     * Returns how much higher a tilt brings a wheel, in blocks from the point of the turn.
     *
     * @param wheel the index of the wheel in {@link VehicleSpec#wheelForward}
     * @param pitch in degrees; above 0 the nose is up
     * @param roll in degrees; above 0 the right side is up
     */
    public double rise(int wheel, double pitch, double roll) {
        double along = spec.wheelForward()[wheel] - pivot;
        double pitchRadians = Math.toRadians(pitch);
        return along * Math.sin(pitchRadians)
                - spec.wheelLeft()[wheel] * Math.sin(Math.toRadians(roll)) * Math.cos(pitchRadians);
    }

    /**
     * Returns the height in the world at which a tilted body has no wheel in the ground, or minus
     * infinity when no wheel has any.
     */
    public double highest(double pitch, double roll) {
        double highest = Double.NEGATIVE_INFINITY;
        for (int wheel = 0; wheel < ground.length; wheel++) {
            if (touches[wheel]) {
                highest = Math.max(highest, ground[wheel] - rise(wheel, pitch, roll));
            }
        }
        return highest;
    }

    /**
     * Returns the least height in the world of a tilted body: the lowest wheel is on its ground
     * there, and the others are in it by about as much as their springs can lift them.
     */
    public double lowest(double pitch, double roll) {
        double lowest = highest(pitch, roll) - deepest;
        double least = Double.POSITIVE_INFINITY;
        for (int wheel = 0; wheel < ground.length; wheel++) {
            if (touches[wheel]) {
                least = Math.min(least, ground[wheel] - rise(wheel, pitch, roll));
            }
        }
        return Math.max(lowest, least);
    }

    /**
     * Returns the height above the vehicle's place at which a tilted body has every wheel over the
     * real blocks, or minus infinity when none is in reach. The pose on the ground knows them only
     * when the vehicle is about to stand on them.
     */
    public double highestTop(double pitch, double roll) {
        double highest = Double.NEGATIVE_INFINITY;
        for (int wheel = 0; wheel < tops.length; wheel++) {
            if (!Double.isNaN(tops[wheel])) {
                highest = Math.max(highest, tops[wheel] - rise(wheel, pitch, roll));
            }
        }
        return highest;
    }

    /**
     * Returns the height above the vehicle's place to which the blocks under its wheels carry a
     * body that has no wheel on the ground of its pose, or minus infinity when there are none. On a
     * steep ramp the ground of the lowest wheel can be out of reach, and then the pose has none for
     * the others either. A car that lies on an edge has no such blocks.
     */
    public double carried(GroundPose pose, double pitch, double roll) {
        return Math.min(pose.chassisHeight(), highestTop(pitch, roll) - CARRIED_FROM);
    }

    /**
     * Returns the most by which the pitch turns in a tick, in degrees. A fast car pitches as fast
     * as the ramp under it lifts its axles, or its tyres would sink into the ramp.
     *
     * @param way how far the car has gone in the tick, in blocks
     */
    public double mostPitch(double way) {
        return Math.max(MAX_TURN, pitchShare * Math.toDegrees(way / spec.wheelbase()));
    }

    /**
     * Returns the size of the turn of one tick on the ground, in degrees.
     *
     * @param rest what is left to the wanted angle
     * @param most the largest turn
     */
    public static double turnOnGround(double rest, double most) {
        double size = Math.min(Math.abs(rest), most);
        return size < MAX_TURN && size > SETTLED ? size * SETTLE_SHARE : size;
    }

    /**
     * Returns the pitch of a car that turns about the wheels which carry it. An end with no wheel
     * on the ground stays down while the wheels behind or ahead of it climb. Else the whole body
     * would go up with the rear wheels of a truck whose front ones are over the side of a ramp, and
     * its driver would hop and fall back.
     *
     * @param pose the pose on the ground
     * @param placeY the height of the vehicle's place in the world
     * @param pitch the pitch of the body one tick ago, in degrees
     * @param roll the roll of the body now, in degrees
     * @param height the height of the body in the world one tick ago
     * @return the pitch in degrees; that of the pose while both ends stand, or none does
     */
    public double pitchAboutTheWheels(
            GroundPose pose, double placeY, double pitch, double roll, double height) {
        double[] forward = spec.wheelForward();
        double front = groundOfAxle(0, roll);
        double rear = groundOfAxle(forward.length / 2 - 1, roll);
        // The second axle: the middle one of a truck, and the rear one of a Jeep once more.
        double second = groundOfAxle(1, roll);
        boolean frontIsFree = front == Double.NEGATIVE_INFINITY;
        boolean rearIsFree = rear == Double.NEGATIVE_INFINITY;
        boolean secondIsFree = second == Double.NEGATIVE_INFINITY;
        if (frontIsFree == rearIsFree && (secondIsFree || !frontIsFree)) {
            return pose.pitchDegrees();
        }

        double end = forward[0] - pivot;
        double lift = end * Math.sin(Math.toRadians(pitch));
        double wantedLift = end * Math.sin(Math.toRadians(pose.pitchDegrees()));
        double wantedHeight = placeY + pose.chassisHeight();
        if (frontIsFree) {
            front = Math.min(height + lift + FREE_RISE, wantedHeight + wantedLift);
        }
        if (rearIsFree) {
            rear = Math.min(height - lift + FREE_RISE, wantedHeight - wantedLift);
        }
        // The middle axle of a truck lifts the rear: the front is where its driver sits.
        double share = (forward[0] - forward[1]) / (2.0 * end);
        rear += Math.max(0.0, second - front - (rear - front) * share) / share;
        double sine = (front - rear) / (2.0 * end);
        return Math.toDegrees(Math.asin(Math.clamp(sine, -STEEPEST, STEEPEST)));
    }

    /**
     * Returns the height in the world of the middle of an axle whose wheels stand on their ground,
     * or minus infinity when it has none.
     */
    private double groundOfAxle(int axle, double roll) {
        double highest = Double.NEGATIVE_INFINITY;
        for (int wheel = axle; wheel < touches.length; wheel += touches.length / 2) {
            if (touches[wheel]) {
                highest = Math.max(highest, ground[wheel] - rise(wheel, 0.0, roll));
            }
        }
        return highest;
    }
}
