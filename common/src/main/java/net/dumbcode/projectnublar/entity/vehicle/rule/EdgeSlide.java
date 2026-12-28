package net.dumbcode.projectnublar.entity.vehicle.rule;

/**
 * The way of a car that lies on an edge with its body and has no wheel on the ground. It slides off
 * to the side, away from the blocks that carry it, faster in each tick as in a fall. So no car
 * hangs in the air beside a ramp, whatever its speed is. It keeps its heading, and its nose begins
 * to sink.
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

    /**
     * After so many ticks the body of a car rubs on the blocks. Of a car that rolls back, away from
     * its free side, it does so at once.
     */
    private static final int TICKS_WITHOUT_RUB = 12;

    /** The speed of the longest slide in its last tick, in blocks per tick. */
    static final double FASTEST = START + (TICKS_WITHOUT_RUB - 1) * GAIN;

    /** A car that rubs on the blocks keeps this share of its own speed in each tick. */
    private static final double RUB = 0.8;

    /**
     * The nose of a car that slides off over its side sinks by this much per tick, in degrees: half
     * as fast as in the fall that follows. So the car does not stand still in the air.
     */
    public static final double NOSE_SINKS = 0.63;

    /** Below this speed it stands, in blocks per second. */
    private static final double STANDS = 0.05;

    private static final int SIDES = 4;

    /** The four ways along the blocks, then the four ahead, back and to the sides of the car. */
    private static final int WAYS = 2 * SIDES;

    private EdgeSlide() {
        throw new AssertionError("No instances");
    }

    /**
     * Lets a car slide on for one tick toward the side where it is free after the shortest way. It
     * keeps to that side for as long as it can get free there, also when it rolls back and another
     * side is nearer by then. Its own speed fades then, else it would shake to and fro.
     *
     * @param car the car, which has no wheel on the ground; its slide changes, and its speed can
     * @param space the solid things around the car, with the car at its place. They must reach
     *     {@link #MOST_WAY} to each side and {@code down} below it
     * @param boxes the boxes of the car
     * @param yawDegrees its yaw
     * @param down how far the car must come down at the side, in blocks: onto the ground that is
     *     under its wheels. With no such side any lower place will do.
     * @return whether there is a free side; without one the slide has ended
     */
    public static boolean push(
            CarState car, CarSpace space, CarSpace.Boxes boxes, float yawDegrees, double down) {
        double wayLeft = car.slideLeft;
        boolean goesOn = car.slides && isStillFree(car, space, boxes, yawDegrees);
        if (!goesOn && !findWayOut(car, space, boxes, yawDegrees, down)) {
            car.slideX = 0.0;
            car.slideZ = 0.0;
            return false;
        }

        boolean rollsBack = car.slides && car.slideLeft > wayLeft;
        double eastward = wayX(car.slideWay, yawDegrees);
        double southward = wayZ(car.slideWay, yawDegrees);
        double before = car.slideX * eastward + car.slideZ * southward;
        double speed = before > 0.0 ? before + GAIN : START;
        if (speed > car.slideLeft
                && !isFree(space, boxes, car.slideWay, yawDegrees, speed, LEAST_DOWN)) {
            // Between two walls the free place is a narrow one.
            speed = car.slideLeft;
        }
        car.slideX = speed * eastward;
        car.slideZ = speed * southward;
        car.slideLeft = Math.max(0.0, car.slideLeft - speed);
        car.slideTicks++;
        if (rollsBack || car.slideTicks > TICKS_WITHOUT_RUB) {
            car.speed = Math.abs(car.speed) < STANDS ? 0.0 : RUB * car.speed;
        }
        return true;
    }

    /**
     * Returns whether a sliding car can still get free at the side that it has chosen, and notes
     * how far that is. It is farther in each tick for a car that rolls back to the high ground.
     */
    private static boolean isStillFree(
            CarState car, CarSpace space, CarSpace.Boxes boxes, float yawDegrees) {
        int way = car.slideWay;
        if (isFree(space, boxes, way, yawDegrees, car.slideLeft, LEAST_DOWN)) {
            return true;
        }
        for (double far = ROUND; far <= MOST_WAY; far += ROUND) {
            if (isFree(space, boxes, way, yawDegrees, far, LEAST_DOWN)) {
                car.slideLeft = far;
                return true;
            }
        }
        return false;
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

    /** Notes the shortest way out in the car, and returns whether there is one. */
    private static boolean findWayOut(
            CarState car, CarSpace space, CarSpace.Boxes boxes, float yawDegrees, double down) {
        boolean finds = false;
        for (double far = ROUND; far <= MOST_WAY; far += ROUND) {
            for (int way = 0; way < WAYS; way++) {
                if (!isFree(space, boxes, way, yawDegrees, far, LEAST_DOWN)) {
                    continue;
                }
                boolean reachesTheGround = isFree(space, boxes, way, yawDegrees, far, down);
                if (!finds || reachesTheGround) {
                    car.slideWay = way;
                    car.slideLeft = far;
                    finds = true;
                }
                if (reachesTheGround) {
                    return true;
                }
            }
        }
        return finds;
    }

    /**
     * Returns whether a car gets so far to one side, has nothing under it there that carries it,
     * and can come down.
     */
    private static boolean isFree(
            CarSpace space,
            CarSpace.Boxes boxes,
            int way,
            float yawDegrees,
            double far,
            double down) {
        double x = space.x();
        double y = space.y();
        double z = space.z();
        double stepX = far * wayX(way, yawDegrees);
        double stepZ = far * wayZ(way, yawDegrees);
        boolean free =
                space.isWayFree(boxes, stepX, 0.0, stepZ, CarSpace.EDGE)
                        && !space.at(x + stepX, y, z + stepZ).isAtEdge(boxes)
                        && space.isWayFree(boxes, 0.0, -down, 0.0, CarSpace.EDGE);
        space.at(x, y, z);
        return free;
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
