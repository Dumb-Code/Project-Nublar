package net.dumbcode.projectnublar.entity.vehicle.rule;

/**
 * The limits that the server holds against a changed client: the most that an honest car drives,
 * turns and climbs. They are gross on purpose, so that no honest driver ever meets one.
 */
public final class MoveGuard {
    /**
     * How deep a box of a car may stand in something solid, in blocks. It is more than the {@link
     * CarSpace#SKIN} that the car itself keeps, so rounding never sets a driver back.
     */
    public static final double MARGIN = 0.05;

    /** What the server allows above the most that the car model can do. */
    private static final double SLACK = 1.1;

    /** A full slide comes or goes in no fewer ticks than this. */
    private static final double FASTEST_SLIDE_TICKS = 6.0;

    private static final double TICKS_PER_SECOND = 20.0;

    /** The speed that a fall gains in each tick, in blocks per tick. */
    private static final double GRAVITY = 0.04;

    /** The fastest fall, in blocks per tick. */
    private static final double MAX_FALL_SPEED = 1.0;

    /** A car that was set back in the air may hang there for this many moves before it falls. */
    private static final int HANGING_MOVES = 5;

    private MoveGuard() {
        throw new AssertionError("No instances");
    }

    /**
     * Returns the highest speed that the server takes, whatever boost the client claims.
     *
     * @param handling the handling values of the vehicle
     * @return the speed of the rear point, in blocks per second
     */
    public static double guardSpeed(VehicleHandling handling) {
        return SLACK * handling.boostedTopSpeed();
    }

    /**
     * Returns the way of the rear point that the server takes for one tick, in blocks.
     *
     * @param handling the handling values of the vehicle
     */
    public static double wayPerTick(VehicleHandling handling) {
        return guardSpeed(handling) / TICKS_PER_SECOND;
    }

    /**
     * Returns the turn of the body that the server takes for one tick: that of the sharpest curve
     * and of a slide that comes or goes.
     *
     * @param handling the handling values of the vehicle
     * @param wheelbase the length from the front axle to the rear point, in blocks
     * @return the turn in degrees
     */
    public static double turnPerTick(VehicleHandling handling, double wheelbase) {
        double slide = handling.drift().driftSlide() / FASTEST_SLIDE_TICKS;
        return SLACK * (handling.largestHeadingTurnDegrees(wheelbase) + slide);
    }

    /**
     * Returns how high a car can be after a jump, above the place where it last stood. It is the
     * flight of a body that leaves the ground upward at full launch speed. Long after the jump it
     * is far below 0.
     *
     * @param moves the moves since the car stood; 0 = it stands
     * @param launchMax the largest upward speed at take-off, in blocks per tick
     * @return the height in blocks
     */
    public static double ceiling(int moves, double launchMax) {
        // From this move on the body falls at its fastest.
        int curve = (int) Math.ceil((launchMax + MAX_FALL_SPEED) / GRAVITY);
        double flying = Math.min(moves, curve);
        double height = launchMax * flying - GRAVITY * flying * (flying - 1.0) / 2.0;
        return height - MAX_FALL_SPEED * (moves - flying);
    }

    /**
     * Returns how high a car can be after the server has set it back in the air. Its client starts
     * the fall anew, from rest, and it can be set back again in the same fall. So the limit sinks
     * evenly, and slower than any fall.
     *
     * @param moves the moves since the car was first set back
     * @return the height above the place where that was, in blocks; 0 or less
     */
    public static double sink(int moves) {
        return -GRAVITY * Math.max(0, moves - HANGING_MOVES);
    }

    /**
     * Returns whether a car could have come to where it is now by a way without a turn. It asks for
     * the ways that {@link CarSpace#move} takes, and no other one: up or down, along one flat axis,
     * along the other, and up or down again. The flat part is at the height of the end or of the
     * start, or as high above the start as the car could climb there.
     *
     * @param space the solid things, with the car at the end of its way
     * @param boxes the boxes of the car
     * @param wayX the way to the east from the start to the end, in blocks
     * @param wayY the way upward
     * @param wayZ the way to the south
     * @param climb the highest ledge that the car climbs, in blocks
     */
    public static boolean couldArrive(
            CarSpace space,
            CarSpace.Boxes boxes,
            double wayX,
            double wayY,
            double wayZ,
            double climb) {
        if (arrivesAt(space, boxes, wayX, wayY, wayZ, 0.0)
                || (wayY != 0.0 && arrivesAt(space, boxes, wayX, wayY, wayZ, -wayY))) {
            return true;
        }
        double x = space.x();
        double y = space.y();
        double z = space.z();
        double rise = space.at(x - wayX, y - wayY, z - wayZ).roomAbove(boxes, climb);
        space.at(x, y, z);
        return arrivesAt(space, boxes, wayX, wayY, wayZ, rise - wayY);
    }

    /** Tests one way, whose flat part is so far above the end. The car is at the end again then. */
    private static boolean arrivesAt(
            CarSpace space,
            CarSpace.Boxes boxes,
            double wayX,
            double wayY,
            double wayZ,
            double above) {
        double x = space.x();
        double y = space.y();
        double z = space.z();
        double height = y + above;
        boolean free =
                space.isWayFree(boxes, 0.0, above, 0.0, MARGIN)
                        && space.at(x - wayX, y - wayY, z - wayZ)
                                .isWayFree(boxes, 0.0, wayY + above, 0.0, MARGIN)
                        && (isCornerFree(space.at(x, height, z - wayZ), boxes, -wayX, wayZ)
                                || isCornerFree(space.at(x - wayX, height, z), boxes, wayX, -wayZ));
        space.at(x, y, z);
        return free;
    }

    /** Returns whether both flat parts of a way are free, seen from the corner between them. */
    private static boolean isCornerFree(
            CarSpace space, CarSpace.Boxes boxes, double wayX, double wayZ) {
        return space.isWayFree(boxes, wayX, 0.0, 0.0, MARGIN)
                && space.isWayFree(boxes, 0.0, 0.0, wayZ, MARGIN);
    }
}
