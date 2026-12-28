package net.dumbcode.projectnublar.entity.vehicle.rule;

/**
 * How a car drives, for every vehicle: the {@link VehicleHandling} makes the difference. The
 * functions change the {@link CarState} that they get and nothing else, and they make no object.
 *
 * <p>A tick of a car goes in this order: {@link #step}, then the caller moves the vehicle by {@link
 * #wantedForward}, then {@link #afterMove} with the way that the vehicle really went.
 */
public final class CarModel {

    /** Driver bit: the gas is held. */
    public static final int GAS = 1;

    /** Driver bit: the brake or the handbrake slows the car. */
    public static final int BRAKING = 2;

    /** Driver bit: the brake marks the ground under every wheel. */
    public static final int HARD_BRAKE = 4;

    /** Driver bit: the car rolls backward. */
    public static final int REVERSE = 8;

    /** Driver bit: the driver steers to the left. */
    public static final int STEER_LEFT = 16;

    /** Driver bit: the driver steers to the right. */
    public static final int STEER_RIGHT = 32;

    /** Driver bit: the handbrake holds the rear wheels still. */
    public static final int WHEELS_LOCKED = 64;

    /** Driver bit: the car drifts through a left turn. */
    public static final int DRIFT_LEFT = 128;

    /** Driver bit: the car drifts through a right turn. */
    public static final int DRIFT_RIGHT = 256;

    /** Driver bit: the drift has charged the small boost. */
    public static final int CHARGE_SMALL = 512;

    /** Driver bit: the drift has charged the full boost. */
    public static final int CHARGE_FULL = 1024;

    /** Driver bit: the rear wheels spin while the car stands. */
    public static final int BURNOUT = 2048;

    /**
     * Driver bit: a boost runs that a drift or a burnout fired. The slipstream has its own bit. The
     * bit is off for one tick when a new boost replaces a running one, so that every boost turns it
     * on, and the exhaust pops and the sound plays each time.
     */
    public static final int BOOST = 4096;

    /** Driver bit: the car is behind a leader. */
    public static final int SLIPSTREAM = 8192;

    /** Driver bit: the car is in the air. */
    public static final int AIR = 16384;

    /**
     * Driver bit: the car in the air has gone over the side of a ramp. It falls, and it does not
     * jump. The bit is on only together with {@link #AIR}. The three bits between the two are the
     * server's own.
     */
    public static final int SIDE_FALL = 262_144;

    /** The way that the rear wheels turn in one tick of a burnout, in blocks. */
    public static final double BURNOUT_SPIN = 1.0;

    /** The length of one tick, in seconds. */
    private static final double DT = 0.05;

    /** At sharpness 1 the wheels go to full lock in this many ticks. */
    private static final double TICKS_TO_LOCK = 4.0;

    /** At sharpness 1 the wheels go from full lock to the middle in this many ticks. */
    private static final double TICKS_TO_MIDDLE = 3.0;

    /** Up to this share of its top speed the engine follows a curve that gets weaker. */
    private static final double CURVE_END = 0.95;

    /** The pull above {@link #CURVE_END}: the slope of the curve at that point. */
    private static final double PULL_ABOVE_CURVE = 0.0975;

    /** The rate at which the curve reaches its end in one second. */
    private static final double CURVE_RATE = atanh(CURVE_END);

    /** The speed that a car above its top speed loses, in blocks per second each second. */
    static final double BLEED = 8.0;

    /** A held brake lets a standing car stand for this many ticks, then it reverses. */
    private static final int REVERSE_DELAY_TICKS = 5;

    /** The pull in reverse, as a share of the braking. */
    private static final double REVERSE_PULL = 0.45;

    /** The strength of the handbrake, as a share of the braking. */
    private static final double HANDBRAKE_SHARE = 0.68;

    /** The share of the slide that a drift keeps with no steering held. */
    private static final double SLIDE_WITHOUT_STEERING = 0.6;

    /** The share of the wheel angle that a drift keeps with no steering held. */
    private static final double TURN_WITHOUT_STEERING = 0.14;

    /** A short car swings into its full slide in this many ticks. */
    private static final double SHORT_CAR_SLIDE_TICKS = 9.0;

    /** A long car swings into its full slide in this many ticks. */
    private static final double LONG_CAR_SLIDE_TICKS = 13.0;

    /** A car with a wheelbase above this is a long one, in blocks: the truck, not the Jeep. */
    private static final double LONG_WHEELBASE = 5.0;

    /** The slide of a full turn on ice, as a share of the slide of a drift. */
    static final double ICE_SLIDE_SHARE = 0.5;

    /** A full slide is gone this many ticks after the end of the drift. */
    private static final double SLIDE_END_TICKS = 6.0;

    /** How fast the tyres pull a car back onto its heading after a hit, in radians per tick. */
    private static final double SKID_FADE = 0.063;

    /**
     * After the first touch of a fall over a side the rest of the car comes down by this much per
     * tick, in degrees.
     */
    private static final double COMES_LEVEL = 4.87;

    /** A car that a wall holds below this way in one tick stands, in blocks. */
    private static final double STOP_WAY = 0.0025;

    /** The speed that a fall gains in each tick, in blocks per tick. */
    private static final double GRAVITY = 0.04;

    /** The fastest fall, in blocks per tick. */
    private static final double MAX_FALL_SPEED = 1.0;

    /** The speed with which a car sinks in deep water, in blocks per tick. */
    private static final double SINK_SPEED = 0.1;

    /** The speed that deep water takes from a fall in each tick, in blocks per tick. */
    private static final double WATER_BRAKE = 0.1;

    /**
     * The speed that deep water takes from a car that is too fast for it, in blocks per second each
     * second, whatever key is held.
     */
    private static final double WATER_DRAG = 20.0;

    /**
     * A ramp that throws a car up by less than this, in blocks per tick, does not lift it off: the
     * car still touches the ground one tick later.
     */
    private static final double LEAST_LAUNCH = 0.1;

    /** A car that nothing holds for more than this many ticks is in the air. */
    private static final int UNHELD_TICKS = 2;

    /**
     * The most ticks that a slow car stays on an edge that is between two of its boxes. The
     * server's guard takes a car that does not come down for about 38 ticks.
     */
    private static final int MOST_EDGE_TICKS = 30;

    /**
     * The longest way that a car stays on such an edge, in blocks. From one box of a truck at a
     * slant to the next one it can be a little more than two.
     */
    private static final double MOST_EDGE_WAY = 3.0;

    /** The nose never points further down in the air than this, in degrees. */
    public static final double LOWEST_PITCH = -43.0;

    /** The nose never points further up in the air than this, in degrees. */
    public static final double HIGHEST_PITCH = 47.0;

    /** The roll that a car loses in each tick in the air, in degrees. */
    private static final double ROLL_FADE = 1.15;

    private static final int NO_CHARGE = 0;
    private static final int SMALL_CHARGE = 1;
    private static final int FULL_CHARGE = 2;

    private CarModel() {
        throw new AssertionError("No instances");
    }

    /**
     * Drives the car for one tick: boosts, steering, drift, engine, brakes, heading and fall. In
     * the air no key but gas and brake does anything, and these two only tilt it ({@link
     * #airStep}): it keeps its speed, its heading and its slide. A car that sinks in deep water
     * does the same, and so does one that slides off an edge ({@link EdgeSlide}).
     *
     * @param state the car; it is changed
     * @param input the held keys
     * @param handling the handling values of the vehicle
     * @param wheelbase the length from the front axle to the rear point, in blocks
     * @param groundSpeed the speed factor of the ground
     * @param groundGrip the grip factor of the ground
     * @param behindLeader whether {@link SlipstreamRule} finds a leader in this tick
     */
    public static void step(
            CarState state,
            CarInput input,
            VehicleHandling handling,
            double wheelbase,
            double groundSpeed,
            double groundGrip,
            boolean behindLeader) {
        boolean canDrift = handling.drift().enabled();
        if (!canDrift) {
            dropDrift(state);
            state.driftLatch = false;
        }
        state.oldSpeed = state.speed;
        state.oldHeading = state.heading;
        state.landingSpeed = 0.0;
        boolean boosted = state.boostTicks > 0;
        countBoosts(state, handling.slipstream(), behindLeader);
        turnLock(state, input, handling.steering());

        double grip = handling.steering().grip() * groundGrip;
        double limit =
                Math.min(VehicleHandling.MAX_SPEED, handling.engine().topSpeed() * groundSpeed);
        boolean sinks = state.deepWater && !state.standing;
        if (!state.slides) {
            EdgeSlide.runOut(state);
        }
        if (state.airTicks > 0 || sinks || state.slides) {
            letGoOfTheGround(state);
            state.steer = state.lock * wheelAngle(state, handling, wheelbase, grip);
            if (state.airTicks > 0 && !sinks) {
                airStep(state, input, handling);
            }
        } else {
            burnout(state, input, handling.drift());
            if (canDrift) {
                drift(state, input, handling);
            }
            // Also when the old boost ran out just now: its bit was on in the last tick.
            state.boostGap &= boosted;
            changeSpeed(state, input, handling, limit);

            steer(state, input, handling, wheelbase, grip);
            state.skid = toward(state.skid, 0.0, SKID_FADE);
        }
        if (state.deepWater) {
            slowDown(state, WATER_DRAG, limit);
        }
        rollWheels(state);
        fall(state);
        state.steerKey = input.steer();
        state.heldKeys = tiltKeys(input);
    }

    /** Returns whether nothing moves the car: it did not move in the last step either. */
    public static boolean isAtRest(CarState state) {
        return state.speed == 0.0
                && state.oldSpeed == 0.0
                && state.verticalSpeed == 0.0
                && state.slideX == 0.0
                && state.slideZ == 0.0;
    }

    /**
     * Returns the way that the rear point wants to go in this tick, in blocks: forward, or below 0
     * for backward. Read it after {@link #step} and before {@link #afterMove}. {@link CarState}
     * says in which direction it goes.
     *
     * @param state the car
     */
    public static double wantedForward(CarState state) {
        double speed = state.braking ? (state.oldSpeed + state.speed) / 2.0 : state.speed;
        return speed * DT;
    }

    /**
     * Takes over what the move did to the car. With a cut step the car keeps the share of its speed
     * that the step kept, and slides on along the wall. A step that is cut to nothing stops the car
     * and ends its drift, with no boost. An uncut step changes nothing. What is left of a slide off
     * an edge is no part of the speed.
     *
     * @param state the car; it is changed
     * @param wantedX the way in x that the rear point wanted to go, in blocks
     * @param wantedZ the way in z that the rear point wanted to go
     * @param realX the way in x that the rear point went
     * @param realZ the way in z that the rear point went
     * @param cut whether something stopped the step or a part of it
     */
    public static void afterMove(
            CarState state,
            double wantedX,
            double wantedZ,
            double realX,
            double realZ,
            boolean cut) {
        if (!cut) {
            return;
        }
        double slideX = partOf(state.slideX, realX);
        double slideZ = partOf(state.slideZ, realZ);
        double rolledX = realX - slideX;
        double rolledZ = realZ - slideZ;
        double way = Math.sqrt(rolledX * rolledX + rolledZ * rolledZ);
        double toRollX = wantedX - state.slideX;
        double toRollZ = wantedZ - state.slideZ;
        state.slideX = slideX;
        state.slideZ = slideZ;
        if (way < STOP_WAY) {
            stop(state);
            return;
        }

        // The share, and not the way over the time: in a braking tick the way comes from the mean
        // speed, so a wall would give a braking car speed back.
        double wanted = Math.sqrt(toRollX * toRollX + toRollZ * toRollZ);
        state.speed *= Math.min(1.0, way / wanted);
        double side = Math.signum(state.speed);
        state.skid =
                side == 0.0
                        ? 0.0
                        : wrap(state.heading - Math.atan2(rolledX * side, rolledZ * side));
    }

    /** Returns how much of a slide along one axis is in the way that the car went. */
    private static double partOf(double slide, double real) {
        return Math.clamp(slide, Math.min(real, 0.0), Math.max(real, 0.0));
    }

    /**
     * Takes speed from a car that something holds back, such as leaves or water.
     *
     * @param state the car; it is changed
     * @param loss the speed that it loses, in blocks per second each second
     * @param limit the car gets no slower than this by it, in blocks per second
     */
    public static void slowDown(CarState state, double loss, double limit) {
        double speed = Math.abs(state.speed);
        if (speed > limit) {
            state.speed = Math.copySign(Math.max(limit, speed - loss * DT), state.speed);
        }
    }

    /**
     * Returns the part of a turn of the car that its riders turn along with in this tick. No curve
     * is sharper, so they follow it at once. Only when a slide ends in a dead stop the heading
     * jumps to the nose, by up to the whole slide; their view then turns after it.
     *
     * @param owed the turn that they have not made yet; degrees or any sign
     * @param handling the handling values of the vehicle
     * @param wheelbase the length from the front axle to the rear point, in blocks
     * @return the turn of this tick; the caller keeps the rest for the next one
     */
    public static double riderTurn(double owed, VehicleHandling handling, double wheelbase) {
        double most = handling.largestHeadingTurnDegrees(wheelbase);
        return Math.clamp(owed, -most, most);
    }

    // ---- Ramps, flight and landing ----

    /**
     * Notes how the ground under a standing car lies, once per tick after the move. A ramp throws a
     * car by what this has noted, and a flight starts with this tilt.
     *
     * @param state the car; it is changed
     * @param height the height of the ground under the middle of the car in the world, or NaN when
     *     a wheel has none
     * @param pitch the pitch of the ground, in degrees
     * @param roll the roll of the ground, in degrees
     */
    public static void follow(CarState state, double height, double pitch, double roll) {
        state.climbBefore = state.lastClimb;
        double climb = height - state.groundHeight;
        state.lastClimb = Double.isNaN(climb) ? 0.0 : climb;
        state.groundHeight = height;
        boolean tips = state.slides && state.overSide;
        state.groundPitch = tips ? pitch - EdgeSlide.NOSE_SINKS * state.slideTicks : pitch;
        state.groundRoll = roll;
    }

    /**
     * Throws a car up whose leading wheels have just rolled over the end of a ramp. Its speed
     * upward is that of its climb in the last two ticks, never more than its own speed, and never
     * more than {@code air_launch_max}. A slow car that would come down on the ramp again, before
     * its other end is past the edge, does not hop: it just rolls on.
     *
     * @param state the car; it is changed
     * @param handling the handling values of the vehicle
     * @param behind the way from the leading axle to the other end of the car, in blocks
     * @return whether it flies now
     */
    public static boolean jump(CarState state, VehicleHandling handling, double behind) {
        double way = Math.abs(state.speed) * DT;
        double climb = Math.max(state.lastClimb, state.climbBefore);
        double launch = Math.min(Math.min(climb, way), handling.air().airLaunchMax());
        double ticksUntilLevel = 2.0 * launch / GRAVITY - 1.0;
        if (launch < LEAST_LAUNCH || ticksUntilLevel * way < behind) {
            return false;
        }
        state.overSide = false;
        startFlight(state);
        state.verticalSpeed = launch;
        return true;
    }

    /**
     * Counts a tick in which nothing held the car. It is in the air from the third such tick on, or
     * at once when the ground is far below it.
     *
     * @param state the car; it is changed
     * @param overADrop whether the ground is too far below for the wheels to follow it
     */
    public static void unheld(CarState state, boolean overADrop) {
        state.unheldTicks++;
        if (state.airTicks == 0 && (overADrop || state.unheldTicks > UNHELD_TICKS)) {
            startFlight(state);
        }
    }

    /**
     * Counts a tick in which a car had the edge of its ground between two boxes, and returns
     * whether it still rolls on that edge. The next box comes within three blocks of way. When none
     * has come by then, or after {@link #MOST_EDGE_TICKS}, the edge is gone.
     *
     * @param state the car; it is changed
     */
    public static boolean isOnEdge(CarState state) {
        double way = Math.abs(state.speed) * DT;
        state.edgeWay += Math.max(way / MOST_EDGE_WAY, 1.0 / MOST_EDGE_TICKS);
        return state.edgeWay <= 1.0;
    }

    /**
     * Notes after a move whether a car slides off an edge ({@link EdgeSlide}). It neither brakes
     * nor pulls nor steers then, so nobody can stop a car in the air. When the slide is over, its
     * speed to the side runs out in the next ticks.
     *
     * @param state the car; it is changed
     * @param slides whether it slides
     */
    public static void slide(CarState state, boolean slides) {
        state.slides = slides;
        state.slideTicks = slides ? state.slideTicks : 0;
    }

    private static void startFlight(CarState state) {
        state.airTicks = 1;
        state.airPitch = Math.clamp(state.groundPitch, LOWEST_PITCH, HIGHEST_PITCH);
        state.airRoll = state.groundRoll;
        state.trim = 0.0;
        state.touched = false;
        state.sideFall = state.overSide;
        state.muteKeys = state.sideFall ? state.heldKeys : 0;
        state.overLip = false;
        state.atEdge = false;
        state.edgeWay = 0.0;
        slide(state, false);
        forgetGround(state);
    }

    /**
     * Lets a car fly on that another side has run until now. It keeps its tilt, and a fall over the
     * side of a ramp stays one. The new driver holds his gas or brake key since before he took the
     * wheel, so in such a fall it does not tilt the car until he presses it anew.
     *
     * @param state the car; it is changed
     * @param pitch its pitch now, in degrees
     * @param roll its roll now, in degrees
     * @param sideFall whether the flight began over a side ({@link CarState#sideFall})
     */
    public static void flyOn(CarState state, double pitch, double roll, boolean sideFall) {
        state.airTicks = 1;
        state.airPitch = pitch;
        state.airRoll = roll;
        state.sideFall = sideFall;
        state.muteKeys = sideFall ? CarInput.GAS | CarInput.BRAKE : 0;
    }

    /**
     * Forgets the height of the ground: the next one that the car stands on is no climb.
     *
     * @param state the car; it is changed
     */
    public static void forgetGround(CarState state) {
        state.groundHeight = Double.NaN;
        state.lowestWheel = Double.NaN;
        state.lastClimb = 0.0;
        state.climbBefore = 0.0;
    }

    /**
     * Tilts a flying car for one tick: gas lowers the nose, brake lifts it, the nose drops by
     * itself, and a roll goes back to level. Once a wheel is on the ground the tilt stays as it is,
     * and the landing is judged by it. {@link #step} calls it.
     *
     * <p>A fall over the side of a ramp is no jump. A key that the driver has held since before the
     * edge does not tilt the car there, only one that he presses anew. And once a wheel is on the
     * ground, the rest of the car comes down at once.
     *
     * @param state the car; it is changed
     * @param input the held keys
     * @param handling the handling values of the vehicle
     */
    public static void airStep(CarState state, CarInput input, VehicleHandling handling) {
        state.airTicks++;
        if (state.touched) {
            if (state.sideFall) {
                state.airPitch = toward(state.airPitch, 0.0, COMES_LEVEL);
                state.airRoll = toward(state.airRoll, 0.0, COMES_LEVEL);
            }
            return;
        }
        VehicleHandling.Air air = handling.air();
        int keys = tiltKeys(input);
        state.muteKeys &= keys;
        keys &= ~state.muteKeys;
        int wanted = ((keys & CarInput.BRAKE) != 0 ? 1 : 0) - ((keys & CarInput.GAS) != 0 ? 1 : 0);
        double before = state.trim;
        state.trim = toward(before, wanted * air.airTiltMax(), air.airTiltRate());
        state.airPitch =
                Math.clamp(
                        state.airPitch + state.trim - before - air.airNoseDrop(),
                        LOWEST_PITCH,
                        HIGHEST_PITCH);
        state.airRoll = toward(state.airRoll, 0.0, ROLL_FADE);
        state.touchPitch = state.airPitch;
        state.touchRoll = state.airRoll;
    }

    /** Returns the bits of the two keys that tilt a car in the air. */
    private static int tiltKeys(CarInput input) {
        return (input.gas() ? CarInput.GAS : 0) | (input.brake() ? CarInput.BRAKE : 0);
    }

    /**
     * Ends a flight on the ground, whatever the tilt. The car drives again from now on. A bad
     * landing, nose first or on its side, costs speed and nothing else.
     *
     * @param state the car; it is changed
     * @param handling the handling values of the vehicle
     * @param groundPitch the pitch of the car on the ground under it, in degrees
     * @param groundRoll the roll of the car on the ground under it, in degrees
     * @return whether the landing was a bad one
     */
    public static boolean land(
            CarState state, VehicleHandling handling, double groundPitch, double groundRoll) {
        VehicleHandling.Air air = handling.air();
        double most = air.badLandingDegrees();
        // After a fall over a side the car is almost level by now: its first touch counts.
        boolean cameLevel = state.sideFall && state.touched;
        double pitch = cameLevel ? state.touchPitch : state.airPitch;
        double roll = cameLevel ? state.touchRoll : state.airRoll;
        boolean bad = Math.abs(pitch - groundPitch) > most || Math.abs(roll - groundRoll) > most;
        if (bad) {
            state.speed *= air.badLandingSpeed();
        }
        state.landingSpeed = Math.max(0.0, -state.verticalSpeed);
        state.verticalSpeed = 0.0;
        endFlight(state);
        return bad;
    }

    /**
     * Ends a flight with no landing: in deep water a car floats down level. A flight that starts
     * again behind a waterfall goes on with the tilt that this one has now.
     *
     * @param state the car; it is changed
     */
    public static void endFlight(CarState state) {
        if (state.airTicks > 0) {
            state.groundPitch = state.airPitch;
            state.groundRoll = state.airRoll;
        }
        state.airTicks = 0;
        state.unheldTicks = 0;
        state.airPitch = 0.0;
        state.airRoll = 0.0;
        state.trim = 0.0;
        state.touched = false;
        state.sideFall = false;
        state.muteKeys = 0;
    }

    /**
     * Returns a speed inside what the vehicle can have: on its fastest ground, on the bottom of
     * deep water or on its cable, forward with a boost and in reverse without one. It bounds a
     * speed that another side has told.
     *
     * @param speed the speed in blocks per second; below 0 in reverse
     * @param handling the handling values of the vehicle
     */
    public static double possibleSpeed(double speed, VehicleHandling handling) {
        return Math.clamp(speed, -handling.highestReverseSpeed(), handling.highestSpeed());
    }

    // ---- Boosts and bits ----

    /**
     * Fires a boost. A weaker one than the car has now does nothing: boosts do not add up.
     *
     * @param state the car; it is changed
     * @param share the extra speed, as a share of the top speed
     * @param ticks the length of the boost
     */
    public static void boost(CarState state, double share, int ticks) {
        if (share >= state.boostShare) {
            state.boostShare = share;
            state.boostTicks = ticks;
            state.boostGap = true;
        }
    }

    /**
     * Returns the driver bits: what the other players see and hear of the car. They see the
     * steering that counted in the step: on a tight winch cable the wheels stay straight.
     *
     * @param state the car after its step
     * @param input the held keys
     */
    public static int bits(CarState state, CarInput input) {
        return bit(input.gas(), GAS)
                | bit(state.braking, BRAKING)
                | bit(state.hardBrake, HARD_BRAKE)
                | bit(state.speed < 0.0, REVERSE)
                | bit(state.steerKey > 0, STEER_LEFT)
                | bit(state.steerKey < 0, STEER_RIGHT)
                | bit(state.wheelsLocked, WHEELS_LOCKED)
                | bit(state.drift > 0, DRIFT_LEFT)
                | bit(state.drift < 0, DRIFT_RIGHT)
                | bit(state.chargeLevel >= SMALL_CHARGE, CHARGE_SMALL)
                | bit(state.chargeLevel >= FULL_CHARGE, CHARGE_FULL)
                | bit(state.burnTicks > 0, BURNOUT)
                | bit(state.boostTicks > 0 && !state.boostGap, BOOST)
                | bit(state.slipstreamTicks > 0, SLIPSTREAM)
                | bit(state.airTicks > 0, AIR)
                | bit(state.airTicks > 0 && state.sideFall, SIDE_FALL);
    }

    /**
     * Returns the place of the steering wheel after one more tick: toward the held key, or back to
     * the middle. A client that only watches a car asks this too, so it shows the same steering.
     *
     * @param lock the place now, −1 (full right) to +1 (full left)
     * @param steer the held key: +1 left, −1 right, 0 none
     * @param steering how the wheels of the vehicle steer
     */
    public static double nextLock(double lock, int steer, VehicleHandling.Steering steering) {
        double ticks = steer != 0 ? TICKS_TO_LOCK : TICKS_TO_MIDDLE;
        return toward(lock, steer, steering.steeringSharpness() / ticks);
    }

    /**
     * Returns the angle of the front wheels at full lock, in radians. It shrinks with the speed, so
     * that the pull to the side never passes the grip.
     *
     * @param steering how the wheels of the vehicle steer
     * @param grip the grip on this ground, in blocks per second squared
     * @param wheelbase the length from the front axle to the rear point, in blocks
     * @param speed the speed in blocks per second; forward and backward count the same
     */
    public static double largestWheelAngle(
            VehicleHandling.Steering steering, double grip, double wheelbase, double speed) {
        return Math.min(
                Math.toRadians(steering.maxWheelAngle()),
                Math.atan2(grip * wheelbase, speed * speed));
    }

    private static int bit(boolean on, int bit) {
        return on ? bit : 0;
    }

    /** Counts the fired boost and the slipstream; the stronger of the two pulls. */
    private static void countBoosts(
            CarState state, VehicleHandling.Slipstream slipstream, boolean behindLeader) {
        state.boostGap = false;
        if (state.boostTicks > 0) {
            state.boostTicks--;
        }
        state.slipstreamTicks = behindLeader ? state.slipstreamTicks + 1 : 0;
        boolean full = state.slipstreamTicks >= slipstream.slipstreamTicks();
        if (full) {
            state.slipstreamKeep = slipstream.slipstreamKeepTicks();
        }
        double pull = state.slipstreamKeep > 0 ? slipstream.slipstreamBoost() : 0.0;
        if (!full && state.slipstreamKeep > 0) {
            state.slipstreamKeep--;
        }
        if (state.boostTicks == 0 || pull > state.boostShare) {
            state.boostTicks = 0;
            state.boostShare = pull;
        }
    }

    /** In the air no wheel brakes, spins or reverses the car. A drift goes on after the landing. */
    private static void letGoOfTheGround(CarState state) {
        state.burnTicks = 0;
        state.reverseHold = 0;
        state.braking = false;
        state.hardBrake = false;
        state.wheelsLocked = false;
    }

    /** Turns the front wheels toward the held key, also while the car stands. */
    private static void turnLock(
            CarState state, CarInput input, VehicleHandling.Steering steering) {
        state.lock = nextLock(state.lock, input.steer(), steering);
    }

    /**
     * Returns whether the handbrake holds a standing car. No other key does anything then: the car
     * neither pulls away nor reverses, and it stores no burnout.
     */
    private static boolean isHeld(CarState state, CarInput input) {
        return input.handbrake() && state.speed == 0.0;
    }

    /** Counts the burnout, and fires its boost when the brake goes off and the gas stays on. */
    private static void burnout(CarState state, CarInput input, VehicleHandling.Drift values) {
        if (isHeld(state, input)) {
            state.burnTicks = 0;
            return;
        }
        if (state.burnTicks > 0 && input.gas() && !input.brake()) {
            boost(state, values.driftBoost(), values.burnoutBoostTicks());
        }
        boolean burning = input.gas() && input.brake() && state.speed == 0.0;
        state.burnTicks = burning ? state.burnTicks + 1 : 0;
    }

    /** Starts, charges and ends the drift, and fires the boost of a handbrake that is let go. */
    private static void drift(CarState state, CarInput input, VehicleHandling handling) {
        VehicleHandling.Drift values = handling.drift();
        if (state.speed == 0.0) {
            // After a counter-steer the charge lives on while Space is held. It must not launch a
            // car that has come to a stop.
            dropDrift(state);
        }
        boolean fast = state.speed > values.driftMinSpeed() * handling.engine().topSpeed();
        if (state.drift != 0 && !fast) {
            state.drift = 0;
            state.charge = 0;
        }

        if (!input.handbrake()) {
            fireCharge(state, values);
            state.drift = 0;
            state.driftLatch = false;
        } else if (state.drift != 0 && input.steer() == -state.drift) {
            state.drift = 0;
            state.driftLatch = true;
        } else if (state.drift == 0 && fast && !state.driftLatch) {
            state.drift = input.steer();
        }

        if (state.drift != 0) {
            state.charge++;
        }
        state.chargeLevel = chargeLevel(state.charge, values);
    }

    private static void fireCharge(CarState state, VehicleHandling.Drift values) {
        int level = chargeLevel(state.charge, values);
        if (level == FULL_CHARGE) {
            boost(state, values.driftBoost(), values.driftBoostFullTicks());
        } else if (level == SMALL_CHARGE) {
            boost(state, values.driftBoost(), values.driftBoostSmallTicks());
        }
        state.charge = 0;
    }

    private static int chargeLevel(int charge, VehicleHandling.Drift values) {
        if (charge >= values.driftFullTicks()) {
            return FULL_CHARGE;
        }
        return charge >= values.driftSmallTicks() ? SMALL_CHARGE : NO_CHARGE;
    }

    /** Brakes, reverses, pulls or coasts, and says which brake marks the ground. */
    private static void changeSpeed(
            CarState state, CarInput input, VehicleHandling handling, double limit) {
        VehicleHandling.Engine engine = handling.engine();
        double old = state.speed;
        boolean burning = state.burnTicks > 0;
        boolean held = isHeld(state, input);
        // With the drift on, a steering key frees the wheels of a rolling car for it.
        boolean freeToDrift = handling.drift().enabled() && input.steer() != 0 && !held;
        state.wheelsLocked = input.handbrake() && state.drift == 0 && !freeToDrift;
        state.braking =
                state.wheelsLocked || (input.brake() && old > 0.0) || (input.gas() && old < 0.0);
        if (!input.brake() || old > 0.0 || held) {
            state.reverseHold = 0;
        }

        if (state.braking) {
            double strength = state.wheelsLocked ? HANDBRAKE_SHARE : 1.0;
            double loss = strength * engine.braking() * state.brakeGrip;
            // The car rolls out too, so a weak brake on ice never makes its way longer.
            state.speed = toward(old, 0.0, Math.max(loss, engine.coasting()) * DT);
        } else if (input.brake() && !burning) {
            state.reverseHold++;
            if (state.reverseHold > REVERSE_DELAY_TICKS) {
                double pull = REVERSE_PULL * engine.braking() * DT;
                state.speed = toward(old, -limit * engine.reverseShare(), pull);
            }
        } else if (input.gas() && !burning) {
            state.speed = pull(old, limit * (1.0 + state.boostShare), engine);
            if (state.drift != 0) {
                state.speed *= 1.0 - handling.drift().driftSpeedLoss() * DT;
            }
        } else if (!burning) {
            state.speed = toward(old, 0.0, engine.coasting() * DT);
        }

        boolean fast = Math.abs(old) > engine.hardBrakeShare() * engine.topSpeed();
        state.hardBrake =
                state.braking
                        && !state.wheelsLocked
                        && state.speed != 0.0
                        && (state.hardBrake || fast);
    }

    /** One tick of gas: a pull that gets weaker with the speed, or the loss above top speed. */
    private static double pull(double speed, double boostedLimit, VehicleHandling.Engine engine) {
        double max = Math.min(VehicleHandling.MAX_SPEED, boostedLimit);
        if (speed > max) {
            return toward(speed, max, BLEED * DT);
        }
        double rate = engine.engineTrim() * CURVE_RATE / engine.secondsToTopSpeed();
        if (speed >= CURVE_END * max) {
            return Math.min(max, speed + PULL_ABOVE_CURVE * max * rate * DT);
        }
        return max * Math.tanh(atanh(speed / max) + rate * DT);
    }

    /** Turns the heading by the way that the car rolls, and swings the body into a slide. */
    private static void steer(
            CarState state,
            CarInput input,
            VehicleHandling handling,
            double wheelbase,
            double grip) {
        double cap = wheelAngle(state, handling, wheelbase, grip);
        state.steer = state.lock * cap;
        if (state.speed == 0.0) {
            straighten(state);
            return;
        }

        boolean steering = input.steer() != 0;
        double wheel =
                state.drift == 0
                        ? state.steer
                        : state.drift * cap * (steering ? 1.0 : TURN_WITHOUT_STEERING);
        state.heading += state.speed * Math.tan(wheel) / wheelbase * DT;

        double fullSlide = Math.toRadians(handling.drift().driftSlide());
        double share =
                state.drift == 0
                        ? slideOnIce(state, input, handling)
                        : state.drift * (steering ? 1.0 : SLIDE_WITHOUT_STEERING);
        double ticks = share == 0.0 ? SLIDE_END_TICKS : slideTicks(wheelbase);
        state.slip = toward(state.slip, share * fullSlide, fullSlide / ticks);
    }

    /**
     * Returns the slide of a car that turns on ice with no drift, as a share of the slide of a
     * drift: its tail comes out to the side of a drift on the same key. It grows with the speed up
     * to the one at which a drift can start. It charges no boost and is no drift for anybody.
     */
    private static double slideOnIce(CarState state, CarInput input, VehicleHandling handling) {
        if (state.brakeGrip >= 1.0 || state.speed <= 0.0) {
            return 0.0;
        }
        double driftSpeed = handling.drift().driftMinSpeed() * handling.engine().topSpeed();
        return input.steer() * ICE_SLIDE_SHARE * Math.min(1.0, state.speed / driftSpeed);
    }

    private static double wheelAngle(
            CarState state, VehicleHandling handling, double wheelbase, double grip) {
        return largestWheelAngle(handling.steering(), grip, wheelbase, state.speed);
    }

    private static double slideTicks(double wheelbase) {
        return wheelbase > LONG_WHEELBASE ? LONG_CAR_SLIDE_TICKS : SHORT_CAR_SLIDE_TICKS;
    }

    private static void rollWheels(CarState state) {
        double way = state.speed * DT;
        state.wheelTravel += way;
        if (state.burnTicks > 0) {
            state.rearWheelTravel += BURNOUT_SPIN;
        } else if (!state.wheelsLocked) {
            state.rearWheelTravel += way;
        }
    }

    private static void fall(CarState state) {
        if ((state.standing || state.atEdge) && state.airTicks == 0) {
            state.verticalSpeed = 0.0;
        } else if (state.deepWater) {
            state.verticalSpeed = toward(state.verticalSpeed, -SINK_SPEED, WATER_BRAKE);
        } else {
            state.verticalSpeed = Math.max(-MAX_FALL_SPEED, state.verticalSpeed - GRAVITY);
        }
    }

    private static void stop(CarState state) {
        state.speed = 0.0;
        state.skid = 0.0;
        dropDrift(state);
        state.hardBrake = false;
        straighten(state);
    }

    /** Ends a drift with no boost. */
    private static void dropDrift(CarState state) {
        state.drift = 0;
        state.charge = 0;
        state.chargeLevel = NO_CHARGE;
    }

    /** Lets a standing car roll off along its nose; the nose does not move. */
    private static void straighten(CarState state) {
        state.heading += state.slip;
        state.slip = 0.0;
    }

    private static double toward(double value, double goal, double most) {
        return value + Math.clamp(goal - value, -most, most);
    }

    /** Returns the same angle inside half a turn to each side. */
    private static double wrap(double radians) {
        return Math.IEEEremainder(radians, 2.0 * Math.PI);
    }

    private static double atanh(double value) {
        return 0.5 * Math.log((1.0 + value) / (1.0 - value));
    }
}
