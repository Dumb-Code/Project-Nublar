package net.dumbcode.projectnublar.entity.vehicle.rule;

/**
 * How a winch moves its car: the cable pulls the nose toward the hook, and the rest of the car
 * trails after it. At a bank that stops the car the cable lifts it until the way is free.
 *
 * <p>A tick of a car on a cable goes in this order: {@link #pulls}, {@link CarModel#step} with
 * {@link #keys}, {@link #pull}, then the caller moves the vehicle and calls {@link #moved}. The
 * functions change the {@link State} and the {@link CarState} that they get and nothing else, and
 * they make no object.
 */
public final class WinchRule {
    /** A car has come to its hook when it is no farther from it than this, in blocks. */
    public static final double SHORTEST = 2.0;

    /**
     * The hook comes loose when the cable is longer than its range by more than this, in blocks.
     */
    private static final double STRETCH = 4.0;

    /**
     * So high above the ground that it stood on a car on its cable can rise whatever the height of
     * its hook, in blocks. To a higher hook it rises until its wheels are as high ({@link
     * #highest}).
     */
    public static final double MOST_RISE = 3.0;

    /** Up to this height a bank lifts the car, also toward a hook that is lower than the winch. */
    public static final double LOW_BANK = 2.0;

    /** With late packets a vehicle on its cable can look faster than it is, by this factor. */
    private static final double SEEN_FASTER = 1.5;

    /** The length of one tick, in seconds. */
    private static final double DT = 0.05;

    /** The pull starts and grows by this speed per second, in blocks per second. */
    private static final double PULL = 8.0;

    /** The lift has its full speed after so many ticks. */
    private static final double TICKS_TO_LIFT = 4.0;

    /** The cable takes this much from the speed of a fall in each tick, in blocks per tick. */
    private static final double CATCH = 0.12;

    /** A step that keeps less than this part of its way is stopped, not turned aside. */
    private static final double STOPPED = 0.5;

    /**
     * A cable that is lost with less than this left of its way, in blocks, has done its work: the
     * engine does not start by itself when somebody takes the hook off there.
     */
    private static final double ALMOST_THERE = 0.5;

    /** The front and the back of a body, where a hook on it is in reach: so deep, in blocks. */
    private static final double END = 0.5;

    /** A hook that is this near on the flat, in blocks, is right above or below the winch. */
    private static final double ABOVE = 0.1;

    /**
     * A hook that is this near to straight behind, in radians to each side, is on neither side: the
     * nose turns to the left.
     */
    private static final double STRAIGHT_BEHIND = Math.toRadians(1.0);

    /** A car beside its hook rolls ahead by this share of the pull, so that it can turn to it. */
    private static final double LEAST_AHEAD = 0.2;

    /** The front wheels are on the bank when it is at most this far below the car, in blocks. */
    private static final double ON_THE_BANK = 0.3;

    /**
     * A car whose way is free lies on the bank after a few ticks. With nothing under it for longer
     * than this it is over a fence or a thin wall, and it comes down behind it.
     */
    private static final int MOST_FREE_TICKS = 5;

    /** So far ahead of the nose the top of a bank must be free, in blocks. */
    private static final double LOOK_AHEAD = 0.25;

    /** The steepest pose of a car that hangs on its cable, in degrees. */
    private static final double STEEPEST = 36.0;

    /** The pitch of a car on its cable changes by at most this in a tick, in degrees. */
    private static final double TILT = 2.0;

    /** A car with its nose no higher than this is level, in degrees. */
    private static final double LEVEL = 0.5;

    private static final double SINE_OF_STEEPEST = Math.sin(Math.toRadians(STEEPEST));

    private WinchRule() {
        throw new AssertionError("No instances");
    }

    /** What the winch of one car does. The side that runs the car keeps it from tick to tick. */
    public static final class State {
        /** Whether the cable pulls in this tick. */
        private boolean pulls;

        /** Whether the car has come to its hook. The engine then waits for a new press. */
        private boolean arrived;

        /** The way to the hook over the ground in the last tick, in blocks; NaN = no hook. */
        private double flat = Double.NaN;

        /** The speed of the cable, in blocks per second. */
        private double speed;

        /** Whether the cable only turns the car in this tick, because its hook is behind it. */
        private boolean turns;

        /** Whether something stopped the last pull. */
        private boolean blocked;

        /** Whether a block stopped it, and not an animal or another vehicle. */
        private boolean atBank;

        /** Whether the car hangs on its cable. */
        private boolean lifted;

        /** The speed of the lift, in blocks per tick. */
        private double rise;

        /** The ticks for which the car hangs with nothing before it and nothing under it. */
        private int freeTicks;

        /** The height on which the car stood last, in the world; NaN = it is not known. */
        private double ground = Double.NaN;

        /** Returns whether the cable pulls in this tick. */
        public boolean isPulling() {
            return pulls;
        }

        /** Returns whether the car has come to its hook, and what reels it in is still on. */
        public boolean hasArrived() {
            return arrived;
        }

        /** Returns whether the cable turns the car about its rear point, and it does not roll. */
        public boolean isTurning() {
            return turns;
        }

        /** Returns whether the car hangs on its cable, with its rear wheels still low. */
        public boolean isLifted() {
            return lifted;
        }

        /**
         * Copies every value of another state into this one.
         *
         * @param other the state to copy
         */
        public void copyFrom(State other) {
            pulls = other.pulls;
            arrived = other.arrived;
            flat = other.flat;
            speed = other.speed;
            turns = other.turns;
            blocked = other.blocked;
            atBank = other.atBank;
            lifted = other.lifted;
            rise = other.rise;
            freeTicks = other.freeTicks;
            ground = other.ground;
        }
    }

    /**
     * Where a cable pulls.
     *
     * @param wayX the way from the winch to the hook, in blocks to the east
     * @param wayZ the way from the winch to the hook, in blocks to the south
     * @param hookY the height of the hook, in the coordinates of the world
     * @param lever the way from the rear point of the car to its winch, in blocks
     */
    public record Cable(double wayX, double wayZ, double hookY, double lever) {}

    // ---- The hook ----

    /** What a cable says about the place at its end. */
    public enum Reach {
        /** The cable is long enough. */
        OK,

        /** The cable is too short. */
        TOO_FAR
    }

    /**
     * Returns whether a cable reaches a place. The server asks this for each click and for each
     * step of who carries the hook, and the screen asks it for its text.
     *
     * @param length the way from the winch to the place, in blocks
     * @param range the longest cable, in blocks; 0 = no winch
     */
    public static Reach reach(double length, double range) {
        return range > 0.0 && length <= range ? Reach.OK : Reach.TOO_FAR;
    }

    /**
     * Returns the length of a cable as a player reads it: in whole blocks and rounded up, so that a
     * cable that is a little too long never reads as one that is long enough.
     *
     * @param length the length, in blocks
     */
    public static int shownBlocks(double length) {
        return (int) Math.ceil(length);
    }

    /**
     * Returns whether a cable is so long that its hook comes loose.
     *
     * @param length the length of the cable now, in blocks
     * @param range the longest cable, in blocks; 0 = no winch, and no hook holds
     */
    public static boolean isTooLong(double length, double range) {
        return range <= 0.0 || length > range + STRETCH;
    }

    /**
     * Returns whether a vehicle in the air is slow enough for one that hangs on its cable. One that
     * jumps from a ramp with a loose cable is faster.
     *
     * @param speed the speed over the ground, in blocks per second; any sign
     * @param values the speeds of the pull and of the lift
     */
    public static boolean isAsSlowAsACable(double speed, VehicleHandling.Extras values) {
        return Math.abs(speed) <= SEEN_FASTER * values.winchSpeed();
    }

    // ---- The pull ----

    /**
     * Returns whether a clicked place is on that end of a body at which a hook is. The boxes that a
     * player clicks do not tilt with the body, so on a slope the place can lie well beyond the end.
     *
     * @param forward how far the place is ahead of the vehicle's place, along the body, in blocks
     * @param end the end with the hook, measured in the same way: above 0 the nose, below 0 the
     *     tail
     */
    public static boolean isAtEnd(double forward, double end) {
        return end > 0.0 ? forward >= end - END : forward <= end + END;
    }

    /**
     * Decides whether the cable pulls in this tick. A car that has come to its hook stands and does
     * not drive on into the tree: the gas does nothing until the driver lets it go.
     *
     * @param winch the winch; it is changed
     * @param reels whether the driver holds the gas or the motor of the winch is on
     * @param flat the way from the winch to the hook over the ground, in blocks; NaN = no block
     *     holds the hook
     * @param isBelow whether the car stands below the bank on which its hook is
     */
    public static boolean pulls(State winch, boolean reels, double flat, boolean isBelow) {
        boolean lost = Double.isNaN(flat);
        boolean near = flat <= SHORTEST || (lost && winch.flat <= SHORTEST + ALMOST_THERE);
        boolean there = near && !winch.lifted && !isBelow;
        winch.flat = flat;
        winch.arrived = reels && (winch.arrived || there);
        winch.pulls = reels && !winch.arrived && !lost;
        winch.turns = false;
        if (!winch.pulls) {
            winch.speed = 0.0;
            winch.rise = 0.0;
            winch.blocked = false;
            winch.atBank = false;
        }
        return winch.pulls;
    }

    /**
     * Returns the keys that the car model gets in this tick. The cable is there in place of the
     * engine, and while it is tight it steers the car. A car that rolls faster than its cable has a
     * loose one, so its driver steers.
     *
     * @param winch the winch, after {@link #pulls}
     * @param car the car
     * @param held the keys that the driver holds
     */
    public static CarInput keys(State winch, CarState car, CarInput held) {
        if (!winch.pulls && !winch.arrived) {
            return held;
        }
        // At rest the brake would put the car into reverse.
        int keys = held.brake() && car.speed > 0.0 ? CarInput.BRAKE : 0;
        if (held.handbrake()) {
            keys |= CarInput.HANDBRAKE;
        }
        if (winch.arrived || car.speed > winch.speed) {
            keys |= held.steer() > 0 ? CarInput.LEFT : 0;
            keys |= held.steer() < 0 ? CarInput.RIGHT : 0;
        }
        return CarInput.ofBits(keys);
    }

    /**
     * Pulls the car for one tick, after its own step. The nose goes straight toward the hook, and
     * the rear point follows along the heading, as a trailer does. A car that is faster than the
     * cable only rolls out. The brakes hold a car against the pull.
     *
     * <p>A car whose hook is behind it does not roll: its nose first turns toward the hook until
     * that is beside it. Near its hook the cable gets slower, so that the car stands before the
     * thing that holds it.
     *
     * @param winch the winch; it is changed
     * @param car the car; it is changed
     * @param held the keys that the driver holds
     * @param cable where it pulls
     * @param height the height of the car, in the coordinates of the world
     * @param values the speeds of the pull and of the lift
     */
    public static void pull(
            State winch,
            CarState car,
            CarInput held,
            Cable cable,
            double height,
            VehicleHandling.Extras values) {
        double wayX = cable.wayX();
        double wayZ = cable.wayZ();
        boolean holds = held.brake() || held.handbrake();
        double flat = Math.sqrt(wayX * wayX + wayZ * wayZ);
        // In a second it never goes farther than the way that is left.
        double most = holds || flat < ABOVE ? 0.0 : Math.min(values.winchSpeed(), flat);
        double before = car.speed;
        winch.speed = Math.min(most, Math.max(winch.speed, before) + PULL * DT);

        if (before < 0.0) {
            // It rolls backward: the cable first stops it.
            car.speed = holds ? before : Math.min(0.0, before + PULL * DT);
        } else {
            double aside = most == 0.0 ? 0.0 : wrap(Math.atan2(wayX, wayZ) - car.heading);
            boolean isBehind = Math.abs(aside) > Math.PI / 2.0;
            double ahead = isBehind ? 0.0 : winch.speed * Math.max(LEAST_AHEAD, Math.cos(aside));
            if (before <= ahead) {
                double turn = winch.speed / cable.lever() * DT;
                car.speed = ahead;
                // The slide after a glancing hit would go on for as long as the cable pulls.
                car.skid = 0.0;
                if (isBehind) {
                    boolean isRight = aside < 0.0 && aside > STRAIGHT_BEHIND - Math.PI;
                    car.heading += isRight ? -turn : turn;
                    winch.turns = true;
                } else {
                    car.heading +=
                            Math.clamp(turn * Math.sin(aside), -Math.abs(aside), Math.abs(aside));
                }
            }
        }
        // The wheels have rolled by the speed that the car had before the pull.
        double more = (car.speed - before) * DT;
        car.wheelTravel += more;
        car.rearWheelTravel += more;

        if (winch.lifted) {
            double room = highest(winch.ground, cable.hookY()) - height;
            lift(winch, car, holds, room, values.winchLiftSpeed() * DT);
        }
    }

    /**
     * Returns the greatest height of a car on its cable, in the coordinates of the world. The car
     * model and the guard of the server both ask it.
     *
     * @param ground the height of the ground that it stood on last
     * @param hookY the height of its hook: a hook on the ground of a bank brings the car over the
     *     edge
     */
    public static double highest(double ground, double hookY) {
        return Math.max(ground + MOST_RISE, hookY);
    }

    /**
     * A car on its cable rises while the bank stops it, and does not fall.
     *
     * @param room how much higher it can get, in blocks
     */
    private static void lift(
            State winch, CarState car, boolean holds, double room, double liftSpeed) {
        if (car.verticalSpeed < -CATCH) {
            // The gas is back while the car falls. The cable catches it, but not in one blow.
            car.verticalSpeed += CATCH;
            winch.rise = 0.0;
            return;
        }
        boolean rises = winch.atBank && !holds && room > 0.0;
        winch.rise =
                rises
                        ? Math.min(
                                room, Math.min(liftSpeed, winch.rise + liftSpeed / TICKS_TO_LIFT))
                        : 0.0;
        car.verticalSpeed = winch.rise;
    }

    /**
     * Returns how much of a step leads a car beyond the end of its cable, in blocks over the
     * ground. The caller takes that much out of the step, straight toward the hook. A car that is
     * beyond the end already gets no farther.
     *
     * @param before the way from the winch to the hook over the ground before the step, in blocks
     * @param after the same way after the step
     * @param up how much higher the hook is after the step than the winch, in blocks; any sign
     * @param range the longest cable, in blocks
     */
    public static double beyondTheEnd(double before, double after, double up, double range) {
        double longest = Math.sqrt(Math.max(0.0, range * range - up * up));
        return Math.max(0.0, after - Math.max(before, longest));
    }

    // ---- After the move ----

    /**
     * Notes what became of a pull, or of any other move of a car with a winch.
     *
     * @param winch the winch; it is changed
     * @param car the car, with {@link CarState#standing} after the move
     * @param height the height of the car now, in the coordinates of the world
     * @param wanted the way over the ground that the pull should have given, in blocks
     * @param real the way that the car went
     */
    public static void moved(State winch, CarState car, double height, double wanted, double real) {
        if (car.standing && !winch.lifted) {
            winch.ground = height;
        }
        // A car that only turns wants no way: what is left of it is rounding.
        winch.blocked = winch.pulls && !winch.turns && wanted > 0.0 && real < STOPPED * wanted;
        winch.atBank = false;
        if (winch.blocked) {
            // When the way is free it starts softly again.
            winch.speed = 0.0;
        }
    }

    /** Returns whether something has stopped the last pull, after {@link #moved}. */
    public static boolean isBlocked(State winch) {
        return winch.blocked;
    }

    /**
     * Notes that a block has stopped the pull. A car rises on its cable over blocks only: at an
     * animal or another vehicle it waits.
     *
     * @param winch the winch; {@link #isBlocked} is true for it, and it is changed
     */
    public static void stoppedByBlocks(State winch) {
        winch.atBank = true;
    }

    /**
     * Returns whether the cable may begin to lift the car: a bank has just stopped it, and the car
     * does not hang already.
     *
     * @param winch the winch, after {@link #stoppedByBlocks}
     */
    public static boolean mayLift(State winch) {
        return winch.atBank && !winch.lifted && !Double.isNaN(winch.ground);
    }

    /**
     * Returns whether a bank is low enough for the cable to lift the car over it whatever the
     * height of the hook: from {@link #LOW_BANK} above its last ground on the car could go ahead.
     *
     * @param winch the winch
     * @param space the solid things around the car
     * @param boxes the boxes of the car
     * @param x the place of the car
     * @param z the place of the car
     * @param wayX the way that the pull wanted to go, in blocks to the east
     * @param wayZ the way that the pull wanted to go, in blocks to the south
     */
    public static boolean isBankLow(
            State winch,
            CarSpace space,
            CarSpace.Boxes boxes,
            double x,
            double z,
            double wayX,
            double wayZ) {
        return isWayFree(space.at(x, winch.ground + LOW_BANK, z), boxes, wayX, wayZ);
    }

    /**
     * Returns whether nothing solid is close ahead of the car. The way of one tick can be shorter
     * than the depth by which a car may stand in a wall, so it looks further.
     *
     * @param space the solid things, with the car at the place that it asks about
     * @param boxes the boxes of the car
     * @param wayX the way that the pull wanted to go, in blocks to the east; its length is free
     * @param wayZ the way that the pull wanted to go, in blocks to the south
     */
    public static boolean isWayFree(
            CarSpace space, CarSpace.Boxes boxes, double wayX, double wayZ) {
        double longer = LOOK_AHEAD / Math.sqrt(wayX * wayX + wayZ * wayZ);
        return space.isWayFree(boxes, longer * wayX, 0.0, longer * wayZ, CarSpace.SKIN);
    }

    /** Returns the height on which the car stood last, in the coordinates of the world. */
    public static double lastGround(State winch) {
        return winch.ground;
    }

    /**
     * Lets the car hang on its cable from now on. For everybody else it is in the air then, but it
     * does not tilt or fall.
     *
     * @param winch the winch; it is changed
     * @param car the car; it is changed
     */
    public static void lift(State winch, CarState car) {
        winch.lifted = true;
        winch.rise = 0.0;
        winch.freeTicks = 0;
        car.airTicks = 1;
        car.touched = true;
        car.airRoll = car.groundRoll;
        car.verticalSpeed = 0.0;
        car.unheldTicks = 0;
        car.atEdge = false;
        CarModel.slide(car, false);
    }

    /**
     * Holds a car that hangs on its cable, after its move: the nose is up and the rear wheels stand
     * on the old ground. When the way ahead is free the cable pulls the rear end up too, and it
     * ends with the front wheels on the bank. When the pull ends, the nose comes down again with
     * the car, and the car lands as after a jump.
     *
     * @param winch the winch; it is changed
     * @param car the car; it is changed
     * @param height the height of the car now, in the coordinates of the world
     * @param underFront the height of the ground under the front wheels, above the car; NaN = none
     * @param baseline the way from the first to the last axle, in blocks
     */
    public static void hang(
            State winch, CarState car, double height, double underFront, double baseline) {
        boolean isOver = winch.pulls && !winch.blocked && !car.standing;
        winch.freeTicks = isOver ? winch.freeTicks + 1 : 0;
        boolean goesOn = winch.pulls && !winch.blocked && winch.speed > 0.0;
        double wanted = goesOn ? 0.0 : pitchDegrees(height - winch.ground, baseline);
        double most = winch.pulls ? TILT : STEEPEST;
        car.airPitch += Math.clamp(wanted - car.airPitch, -most, most);
        boolean onTheBank =
                underFront >= -ON_THE_BANK && height + underFront > winch.ground + ON_THE_BANK;
        // While the way goes on, the rear end comes up first. The next bank begins a new lift.
        if (onTheBank && (!goesOn || car.airPitch < LEVEL)) {
            winch.lifted = false;
            CarModel.endFlight(car);
            CarModel.forgetGround(car);
        } else if (!winch.pulls && car.standing) {
            // It is back on its old ground, and the caller lets it land.
            winch.lifted = false;
        } else if (winch.freeTicks > MOST_FREE_TICKS || height < winch.ground - ON_THE_BANK) {
            // From here the car falls as from a ledge.
            winch.lifted = false;
            car.touched = false;
        }
    }

    /**
     * Returns the pitch of a car whose nose the cable has lifted, while its rear wheels are on the
     * ground, in degrees.
     *
     * @param risen how far the car has risen, in blocks
     * @param baseline the way from the first to the last axle, in blocks
     */
    public static double pitchDegrees(double risen, double baseline) {
        return Math.toDegrees(Math.asin(Math.clamp(risen / baseline, 0.0, SINE_OF_STEEPEST)));
    }

    /**
     * Returns how far the middle between the axles of such a car is below its front wheels, in
     * blocks.
     *
     * @param pitch the pitch, as {@link #pitchDegrees} gives it
     * @param baseline the way from the first to the last axle, in blocks
     */
    public static double middleBelowFront(double pitch, double baseline) {
        return Math.sin(Math.toRadians(pitch)) * baseline / 2.0;
    }

    /** Returns an angle inside half a turn to each side, in radians. */
    private static double wrap(double angle) {
        return Math.IEEEremainder(angle, 2.0 * Math.PI);
    }
}
