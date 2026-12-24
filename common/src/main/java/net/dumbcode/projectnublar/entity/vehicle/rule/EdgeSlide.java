package net.dumbcode.projectnublar.entity.vehicle.rule;

/**
 * The way of a car that lies on an edge with its body and has no wheel on the ground. It slides off
 * to the side, away from the blocks that carry it, faster in each tick as in a fall. So no car
 * hangs in the air beside a ramp, whatever its speed is. Its nose does not turn.
 */
public final class EdgeSlide {
    /**
     * The longest way to a free side, in blocks. It is the way of a slide of 12 ticks, the longest
     * time for which a car may hang on an edge.
     */
    public static final double MOST_WAY = 3.25;

    /** The speed of a slide in its first tick, in blocks per tick. */
    private static final double START = 0.05;

    /** The speed that a slide gains in each tick, in blocks per tick: that of a fall. */
    private static final double GAIN = 0.04;

    /** A slide that is over keeps this share of its speed in each tick. */
    private static final double FADE = 0.7;

    /** A slide slower than this has ended, in blocks per tick. */
    private static final double ENDED = 0.01;

    /** So much farther away it looks for a free place in each round, in blocks. */
    private static final double ROUND = 0.25;

    /** A car that can come down by this much is no longer on the thing that carried it. */
    private static final double LEAST_DOWN = 0.3;

    private static final int SIDES = 4;

    /** The four ways along the blocks, then the four ahead, back and to the sides of the car. */
    private static final int WAYS = 2 * SIDES;

    private EdgeSlide() {
        throw new AssertionError("No instances");
    }

    /**
     * Lets a car slide on for one tick toward the side where it is free after the shortest way.
     *
     * @param car the car, which has no wheel on the ground; its slide changes
     * @param space the solid things around the car, with the car at its place. They must reach
     *     {@link #MOST_WAY} to each side and {@code down} below it
     * @param boxes the boxes of the car
     * @param yawDegrees its yaw
     * @param down how deep the ground under the wheels is, in blocks. It takes the side where it
     *     comes down onto it. With no such side any lower place will do.
     * @return whether there is a free side; without one the slide has ended
     */
    public static boolean push(
            CarState car, CarSpace space, CarSpace.Boxes boxes, float yawDegrees, double down) {
        double x = space.x();
        double y = space.y();
        double z = space.z();
        int way = nearestWayOut(space, boxes, yawDegrees, down);
        space.at(x, y, z);
        if (way < 0) {
            car.slideX = 0.0;
            car.slideZ = 0.0;
            return false;
        }
        double speed = Math.sqrt(car.slideX * car.slideX + car.slideZ * car.slideZ);
        speed = speed == 0.0 ? START : speed + GAIN;
        car.slideX = speed * wayX(way, yawDegrees);
        car.slideZ = speed * wayZ(way, yawDegrees);
        return true;
    }

    /**
     * Lets a slide run out in some ticks, in the air or on the ground.
     *
     * @param car the car; its slide changes
     */
    public static void runOut(CarState car) {
        car.slideX = slower(car.slideX);
        car.slideZ = slower(car.slideZ);
    }

    private static double slower(double speed) {
        double slower = speed * FADE;
        return Math.abs(slower) < ENDED ? 0.0 : slower;
    }

    /** Returns the shortest way out, or -1 when no side is free. */
    private static int nearestWayOut(
            CarSpace space, CarSpace.Boxes boxes, float yawDegrees, double down) {
        double x = space.x();
        double y = space.y();
        double z = space.z();
        int blocked = 0;
        int lower = -1;
        for (double far = ROUND; far <= MOST_WAY; far += ROUND) {
            for (int way = 0; way < WAYS; way++) {
                double stepX = far * wayX(way, yawDegrees);
                double stepZ = far * wayZ(way, yawDegrees);
                space.at(x, y, z);
                if ((blocked & 1 << way) != 0
                        || !space.isWayFree(boxes, stepX, 0.0, stepZ, CarSpace.EDGE)) {
                    blocked |= 1 << way;
                    continue;
                }
                space.at(x + stepX, y, z + stepZ);
                if (!comesDown(space, boxes, LEAST_DOWN)) {
                    continue;
                }
                if (comesDown(space, boxes, down)) {
                    return way;
                }
                lower = lower < 0 ? way : lower;
            }
        }
        return lower;
    }

    private static boolean comesDown(CarSpace space, CarSpace.Boxes boxes, double down) {
        return space.isWayFree(boxes, 0.0, -down, 0.0, CarSpace.EDGE);
    }

    /** Returns how far a way of one block goes to the east. */
    private static double wayX(int way, float yawDegrees) {
        double yaw = yawOf(way, yawDegrees);
        return switch (way % SIDES) {
            case 0 -> -Math.sin(yaw);
            case 1 -> -Math.cos(yaw);
            case 2 -> Math.sin(yaw);
            default -> Math.cos(yaw);
        };
    }

    /** Returns how far a way of one block goes to the south. */
    private static double wayZ(int way, float yawDegrees) {
        double yaw = yawOf(way, yawDegrees);
        return switch (way % SIDES) {
            case 0 -> Math.cos(yaw);
            case 1 -> -Math.sin(yaw);
            case 2 -> -Math.cos(yaw);
            default -> Math.sin(yaw);
        };
    }

    private static double yawOf(int way, float yawDegrees) {
        return way < SIDES ? 0.0 : Math.toRadians(yawDegrees);
    }
}
