package net.dumbcode.projectnublar.entity.vehicle.rule;

/**
 * The limits that the server holds against a changed client: the most that an honest car drives,
 * turns and climbs. They are gross on purpose, so that no honest driver ever meets one.
 */
public final class MoveGuard {
    /**
     * How deep a box of a car may stand in something solid, in blocks. It is the number by which a
     * car stands on an edge or passes it, and it must stay that number: with a larger one a changed
     * client could stand on the side of a wall and climb it.
     */
    public static final double MARGIN = CarSpace.EDGE;

    /** What the server allows above the most that the car model can do. */
    private static final double SLACK = 1.1;

    /** What the server allows above the speed of a cable to a vehicle that hangs on it. */
    private static final double CABLE_SLACK = 1.5;

    /** A full slide comes or goes in no fewer ticks than this. */
    private static final double FASTEST_SLIDE_TICKS = 6.0;

    private static final double TICKS_PER_SECOND = 20.0;

    /** The server saves up the turn of at most so many ticks. */
    private static final int MOST_TURN_PARTS = 10;

    /** The speed that a fall gains in each tick, in blocks per tick. */
    private static final double GRAVITY = 0.04;

    /** The fastest fall, in blocks per tick. */
    private static final double MAX_FALL_SPEED = 1.0;

    /** The speed with which a car sinks in water, in blocks per tick. */
    private static final double SINK_SPEED = 0.1;

    /** The speed that water takes from a fall in each tick, in blocks per tick. */
    private static final double WATER_BRAKE = 0.1;

    /** For so many ticks the engine of a car that starts in the air still pulls, and one more. */
    private static final double STARTING_TICKS = 4.0;

    /** The pull of an engine at rest, as a factor on its mean pull up to 95 % of its top speed. */
    private static final double PULL_AT_REST = 2.0;

    /** Two sides of a sum that rounding makes unequal. */
    private static final double ROUNDING = 1.0E-6;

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
     * Returns the highest speed that the server takes from a car in deep water. The bottom has a
     * top speed of its own, which can be above that of every ground.
     *
     * @param handling the handling values of the vehicle
     * @return the speed of the rear point, in blocks per second
     */
    public static double guardSpeedInDeepWater(VehicleHandling handling) {
        return SLACK * handling.boostedDeepWaterSpeed();
    }

    /**
     * Returns the highest speed that the server takes from a car that its winch cable pulls. The
     * cable needs no engine, so it can be faster than that.
     *
     * @param handling the handling values of the vehicle
     * @return the speed of the rear point, in blocks per second
     */
    public static double guardSpeedOnTheCable(VehicleHandling handling) {
        return SLACK * handling.extras().winchSpeed();
    }

    /**
     * Returns the highest speed that the server takes from a car that another vehicle can drag. It
     * comes from that one: a truck has no cable of its own.
     *
     * @param puller the handling values of the vehicle that drags
     * @return the speed of the rear point, in blocks per second
     */
    public static double guardSpeedOnTheTow(VehicleHandling puller) {
        return SLACK * WinchRule.towSpeed(puller);
    }

    /**
     * Returns the highest speed that the server takes from a car that nothing but a cable moves.
     *
     * @param cableSpeed the speed of the cable in blocks per second: that of its own winch, or the
     *     tow speed of the vehicle that drags it
     * @return the speed of the rear point, in blocks per second
     */
    public static double guardSpeedOfACable(double cableSpeed) {
        return SLACK * cableSpeed;
    }

    /**
     * Returns the way over the ground that the server takes for one tick from a car that hangs or
     * falls on a cable.
     *
     * @param cableSpeed the speed of the cable in blocks per second: that of its own winch, or the
     *     tow speed of the vehicle that drags it; 0 = no cable
     * @return the way in blocks
     */
    public static double cableWayPerTick(double cableSpeed) {
        return CABLE_SLACK * cableSpeed / TICKS_PER_SECOND;
    }

    /**
     * Returns the highest speed that the server takes from a car that slides off an edge. It needs
     * no engine for that ({@link EdgeSlide}).
     *
     * @return the speed of the rear point, in blocks per second
     */
    public static double guardSpeedOffAnEdge() {
        return SLACK * EdgeSlide.FASTEST * TICKS_PER_SECOND;
    }

    /**
     * Returns the highest speed that the server takes one tick later from a car whose engine deep
     * water has stopped. The water takes its speed, on the ground and above it, so the limit comes
     * down as fast. It goes up at once.
     *
     * @param before the highest speed now, in blocks per second
     * @param limit the highest speed at which something else than the engine moves the car
     */
    public static double nextGuardSpeedInAStall(double before, double limit) {
        return Math.max(limit, before - CarModel.WATER_DRAG / TICKS_PER_SECOND);
    }

    /**
     * Returns the highest speed that the server takes one tick later. A car that comes out of the
     * water, or whose top speed a server owner has just lowered, keeps its speed for a while: it
     * rolls out, or loses a little more with the gas held, and in the air it loses nothing. So the
     * limit comes down no faster than that. It goes up at once.
     *
     * @param before the highest speed now, in blocks per second
     * @param limit the highest speed that a car can drive where this one is
     * @param handling the handling values of the vehicle
     * @param stands whether the car stands
     */
    public static double nextGuardSpeed(
            double before, double limit, VehicleHandling handling, boolean stands) {
        double loss = stands ? Math.min(CarModel.BLEED, handling.engine().coasting()) : 0.0;
        return Math.max(limit, before - loss / TICKS_PER_SECOND);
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
     * Returns in how many parts the server looks at a turn that one move of a car makes. No car
     * turns faster than {@link #turnPerTick}, so a larger turn took some ticks, and the body has
     * been at the headings between.
     *
     * @param degrees the turn, of any sign
     * @param turnPerTick the most that the car turns in one tick, in degrees
     * @return 1 for the turn of one tick, and never more than {@link #MOST_TURN_PARTS}
     */
    public static int turnParts(double degrees, double turnPerTick) {
        double parts = Math.ceil(Math.abs(degrees) / turnPerTick - ROUNDING);
        return (int) Math.clamp(parts, 1.0, MOST_TURN_PARTS);
    }

    /**
     * Returns the speed that the server takes for the first move of a new driver. His game starts
     * from where he sees the car, some ticks behind the place of the server, and the move needs
     * time to come. So the first move of a car that rolls is too short or goes back, but the car is
     * no slower.
     *
     * @param before the speed that the car had when he took the wheel, below 0 in reverse
     * @param measured the speed of his first move
     */
    public static double firstSpeed(double before, double measured) {
        double sameWay = before < 0.0 ? -measured : measured;
        return before != 0.0 && sameWay < Math.abs(before) ? before : measured;
    }

    /**
     * Returns the way that a car makes in one tick in the air when it was at rest there: the server
     * has set it back, and its engine pulls for a moment before the flight begins.
     *
     * @param handling the handling values of the vehicle
     * @return the way in blocks
     */
    public static double wayFromRest(VehicleHandling handling) {
        VehicleHandling.Engine engine = handling.engine();
        double pull =
                Math.max(
                        PULL_AT_REST
                                * engine.engineTrim()
                                * engine.topSpeed()
                                / engine.secondsToTopSpeed(),
                        engine.braking());
        return Math.min(
                SLACK * STARTING_TICKS * pull / (TICKS_PER_SECOND * TICKS_PER_SECOND),
                wayPerTick(handling));
    }

    /**
     * Returns how many ticks of driving the server gives for one of its own ticks: 1, and more
     * while it cannot keep up. A client keeps its pace then, and sends more than one move per tick
     * of the server.
     *
     * @param tickMillis how long the server needs for a tick, in milliseconds
     * @param plannedMillis how long a tick should take
     */
    public static double ticksOfDriving(double tickMillis, double plannedMillis) {
        return plannedMillis > 0.0 ? Math.max(1.0, tickMillis / plannedMillis) : 1.0;
    }

    /**
     * Returns the vertical speed of a falling car one tick later.
     *
     * @param verticalSpeed the vertical speed now, in blocks per tick; above 0 = up
     * @param inWater whether the car touches water, in which it sinks slowly
     */
    public static double fall(double verticalSpeed, boolean inWater) {
        if (!inWater) {
            return Math.max(-MAX_FALL_SPEED, verticalSpeed - GRAVITY);
        }
        return verticalSpeed > -SINK_SPEED
                ? Math.max(-SINK_SPEED, verticalSpeed - WATER_BRAKE)
                : Math.min(-SINK_SPEED, verticalSpeed + WATER_BRAKE);
    }

    /**
     * How high an honest car can be by now: a body that has left the ground upward at full launch
     * speed, or that was let go in the air. It comes down with each move of the car, and with time:
     * a client that sends few moves does not fly longer. Not thread-safe.
     */
    public static final class Flight {
        /** A ledge that a falling car brushes can cost it the fall of one tick. */
        private static final int BRUSHED_LEDGES = 3;

        /** The height that the body has now, and the way that it makes in the next step. */
        private double height;

        private double verticalSpeed;

        private int steps;
        private int moves;
        private int ticks;
        private boolean fallsFromRest;
        private boolean changedDriver;

        /**
         * Starts anew for a car that stands. It can jump from here.
         *
         * @param at the height of the car, in the coordinates of the world
         * @param launchMax the largest upward speed at take-off, in blocks per tick
         */
        public void stand(double at, double launchMax) {
            startAt(at, launchMax);
            fallsFromRest = false;
        }

        /**
         * Starts anew for a car that was put in the air or set back there: from here it falls.
         *
         * @param at the height of the car, in the coordinates of the world
         */
        public void fallFrom(double at) {
            startAt(at, 0.0);
            fallsFromRest = true;
        }

        private void startAt(double at, double speed) {
            height = at;
            verticalSpeed = speed;
            steps = 0;
            moves = 0;
            ticks = 0;
            changedDriver = false;
        }

        /**
         * Lets a new driver take over in this flight. His client lets the car fall from rest, and
         * his first move needs time to arrive. So a flight that comes down already begins to come
         * down anew from here, and a few moves later, for ledges that hold it up on its way. Each
         * flight has only one such change, and one that began with {@link #fallFrom} has none: else
         * two friends who change seats would glide.
         *
         * @param at the height of the car, in the coordinates of the world
         * @param time the ticks that his first move may take
         * @return whether this was the one change of this flight
         */
        public boolean changeDriver(double at, int time) {
            if (fallsFromRest || changedDriver) {
                return false;
            }
            if (verticalSpeed < 0.0) {
                startAt(at, 0.0);
                moves = -BRUSHED_LEDGES;
            }
            changedDriver = true;
            ticks -= time;
            return true;
        }

        /**
         * Lets a car fall from rest after a refused move, as its client does then. Each fall has
         * only one such start: else a changed client would hang in the air from one to the next.
         * The server lets the car of anybody else fall by itself after that. It does not do so for
         * the owner of a single-player world, so he starts anew each time.
         *
         * @param at the height of the car, in the coordinates of the world
         * @param ownsTheWorld whether the driver is the owner of a single-player world
         */
        public void setBack(double at, boolean ownsTheWorld) {
            if (ownsTheWorld || !fallsFromRest) {
                fallFrom(at);
            }
        }

        /** Returns whether the car has been in the air since it stood. */
        public boolean isInTheAir() {
            return fallsFromRest || changedDriver || moves > 0 || ticks > 0;
        }

        /** Returns whether {@link #fallFrom} was called since the car stood. */
        public boolean fallsFromRest() {
            return fallsFromRest;
        }

        /**
         * Returns whether the next move can end at a height.
         *
         * @param at the height, in the coordinates of the world
         * @param climb the highest ledge that the car climbs, in blocks
         */
        public boolean allows(double at, double climb) {
            double next = moves >= steps ? height + verticalSpeed : height;
            return at <= next + climb + ROUNDING;
        }

        /**
         * Counts a move that did not end on the ground.
         *
         * @param inWater whether the car touches water
         */
        public void move(boolean inWater) {
            moves++;
            comeDown(moves, inWater);
        }

        /**
         * Counts a tick of the server in which the car was in the air.
         *
         * @param spare the ticks by which the moves of a slow connection may be late
         * @param inWater whether the car touches water
         */
        public void tick(int spare, boolean inWater) {
            ticks++;
            comeDown(ticks - spare, inWater);
        }

        private void comeDown(int wanted, boolean inWater) {
            if (wanted > steps) {
                steps++;
                height += verticalSpeed;
                verticalSpeed = fall(verticalSpeed, inWater);
            }
        }
    }

    /**
     * Returns whether a car could have come to where it is now by a way without a turn. It asks for
     * the ways that {@link CarSpace#move} takes, and no other one: up or down, along one flat axis,
     * along the other, and up or down again. The flat part is at the height of the end or of the
     * start, or as high as the top of something that the car can climb.
     *
     * @param space the solid things, with the car at the end of its way
     * @param boxes the boxes of the car on its way
     * @param down the boxes with which it comes down at the end; another yaw when it has turned
     *     there
     * @param wayX the way to the east from the start to the end, in blocks
     * @param wayY the way upward
     * @param wayZ the way to the south
     * @param climb the highest ledge that the car climbs, in blocks
     */
    public static boolean couldArrive(
            CarSpace space,
            CarSpace.Boxes boxes,
            CarSpace.Boxes down,
            double wayX,
            double wayY,
            double wayZ,
            double climb) {
        if (arrivesAt(space, boxes, down, wayX, wayY, wayZ, 0.0)
                || (wayY != 0.0 && arrivesAt(space, boxes, down, wayX, wayY, wayZ, -wayY))) {
            return true;
        }
        double end = space.y();
        double start = end - wayY;
        double top = space.nextTop(Math.min(start, end));
        while (top <= start + climb + ROUNDING) {
            if (arrivesAt(space, boxes, down, wayX, wayY, wayZ, top - end)) {
                return true;
            }
            top = space.nextTop(top);
        }
        return false;
    }

    /** Tests one way, whose flat part is so far above the end. The car is at the end again then. */
    private static boolean arrivesAt(
            CarSpace space,
            CarSpace.Boxes boxes,
            CarSpace.Boxes down,
            double wayX,
            double wayY,
            double wayZ,
            double above) {
        double x = space.x();
        double y = space.y();
        double z = space.z();
        double height = y + above;
        boolean free =
                space.isWayFree(down, 0.0, above, 0.0, MARGIN)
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
