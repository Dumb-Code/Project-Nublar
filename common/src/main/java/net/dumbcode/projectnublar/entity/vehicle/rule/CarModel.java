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
    private static final double BLEED = 8.0;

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

    /** A full slide is gone this many ticks after the end of the drift. */
    private static final double SLIDE_END_TICKS = 6.0;

    /** How fast the tyres pull a car back onto its heading after a hit, in radians per tick. */
    private static final double SKID_FADE = 0.063;

    /** A car that a wall holds below this way in one tick stands, in blocks. */
    private static final double STOP_WAY = 0.0025;

    /** The speed that a fall gains in each tick, in blocks per tick. */
    private static final double GRAVITY = 0.04;

    /** The fastest fall, in blocks per tick. */
    private static final double MAX_FALL_SPEED = 1.0;

    private static final int NO_CHARGE = 0;
    private static final int SMALL_CHARGE = 1;
    private static final int FULL_CHARGE = 2;

    private CarModel() {
        throw new AssertionError("No instances");
    }

    /**
     * Drives the car for one tick: boosts, steering, drift, engine, brakes, heading and fall.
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
        state.oldSpeed = state.speed;
        state.oldHeading = state.heading;
        boolean boosted = state.boostTicks > 0;
        countBoosts(state, handling.slipstream(), behindLeader);
        turnLock(state, input, handling.steering());

        burnout(state, input, handling.drift());
        drift(state, input, handling);
        // Also when the old boost ran out just now: its bit was on in the last tick.
        state.boostGap &= boosted;
        double limit =
                Math.min(VehicleHandling.MAX_SPEED, handling.engine().topSpeed() * groundSpeed);
        changeSpeed(state, input, handling, limit);

        steer(state, input, handling, wheelbase, handling.steering().grip() * groundGrip);
        state.skid = toward(state.skid, 0.0, SKID_FADE);
        rollWheels(state);
        fall(state);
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
     * and ends its drift, with no boost. An uncut step changes nothing.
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
        double way = Math.sqrt(realX * realX + realZ * realZ);
        if (way < STOP_WAY) {
            stop(state);
            return;
        }

        // The share, and not the way over the time: in a braking tick the way comes from the mean
        // speed, so a wall would give a braking car speed back.
        double wanted = Math.sqrt(wantedX * wantedX + wantedZ * wantedZ);
        state.speed *= Math.min(1.0, way / wanted);
        double side = Math.signum(state.speed);
        state.skid =
                side == 0.0 ? 0.0 : wrap(state.heading - Math.atan2(realX * side, realZ * side));
    }

    /**
     * Flies the car for one tick. It changes nothing yet: Task 10 of F4.3 fills it.
     *
     * @param state the car
     * @param input the held keys
     * @param handling the handling values of the vehicle
     */
    public static void airStep(CarState state, CarInput input, VehicleHandling handling) {
        // The flight comes with Task 10 of F4.3.
    }

    /**
     * Ends a flight. It changes nothing yet: Task 10 of F4.3 fills it.
     *
     * @param state the car
     * @param handling the handling values of the vehicle
     * @param groundPitch the pitch of the car on the ground under it, in degrees
     * @param groundRoll the roll of the car on the ground under it, in degrees
     * @return whether the landing was a bad one
     */
    public static boolean land(
            CarState state, VehicleHandling handling, double groundPitch, double groundRoll) {
        return false;
    }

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
     * Returns the driver bits: what the other players see and hear of the car.
     *
     * @param state the car after its step
     * @param input the held keys
     */
    public static int bits(CarState state, CarInput input) {
        return bit(input.gas(), GAS)
                | bit(state.braking, BRAKING)
                | bit(state.hardBrake, HARD_BRAKE)
                | bit(state.speed < 0.0, REVERSE)
                | bit(input.steer() > 0, STEER_LEFT)
                | bit(input.steer() < 0, STEER_RIGHT)
                | bit(state.wheelsLocked, WHEELS_LOCKED)
                | bit(state.drift > 0, DRIFT_LEFT)
                | bit(state.drift < 0, DRIFT_RIGHT)
                | bit(state.chargeLevel >= SMALL_CHARGE, CHARGE_SMALL)
                | bit(state.chargeLevel >= FULL_CHARGE, CHARGE_FULL)
                | bit(state.burnTicks > 0, BURNOUT)
                | bit(state.boostTicks > 0 && !state.boostGap, BOOST)
                | bit(state.slipstreamTicks > 0, SLIPSTREAM)
                | bit(state.airTicks > 0, AIR);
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

    /** Turns the front wheels toward the held key, also while the car stands. */
    private static void turnLock(
            CarState state, CarInput input, VehicleHandling.Steering steering) {
        state.lock = nextLock(state.lock, input.steer(), steering);
    }

    /** Counts the burnout, and fires its boost when the brake goes off and the gas stays on. */
    private static void burnout(CarState state, CarInput input, VehicleHandling.Drift values) {
        if (state.burnTicks > 0 && input.gas() && !input.brake()) {
            boost(state, values.driftBoost(), values.burnoutBoostTicks());
        }
        boolean burning = input.gas() && input.brake() && state.speed == 0.0;
        state.burnTicks = burning ? state.burnTicks + 1 : 0;
    }

    /** Starts, charges and ends the drift, and fires the boost of a handbrake that is let go. */
    private static void drift(CarState state, CarInput input, VehicleHandling handling) {
        VehicleHandling.Drift values = handling.drift();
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
        state.wheelsLocked =
                input.handbrake() && state.drift == 0 && input.steer() == 0 && !burning;
        state.braking =
                state.wheelsLocked || (input.brake() && old > 0.0) || (input.gas() && old < 0.0);
        if (!input.brake() || old > 0.0) {
            state.reverseHold = 0;
        }

        if (state.braking) {
            double strength = state.wheelsLocked ? HANDBRAKE_SHARE : 1.0;
            state.speed = toward(old, 0.0, strength * engine.braking() * DT);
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
        double cap = largestWheelAngle(handling.steering(), grip, wheelbase, state.speed);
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
        double slide = state.drift * fullSlide * (steering ? 1.0 : SLIDE_WITHOUT_STEERING);
        state.slip = toward(state.slip, slide, fullSlide / slideTicks(state.drift, wheelbase));
    }

    private static double slideTicks(int drift, double wheelbase) {
        if (drift == 0) {
            return SLIDE_END_TICKS;
        }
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
        state.verticalSpeed =
                state.standing ? 0.0 : Math.max(-MAX_FALL_SPEED, state.verticalSpeed - GRAVITY);
    }

    private static void stop(CarState state) {
        state.speed = 0.0;
        state.skid = 0.0;
        state.drift = 0;
        state.charge = 0;
        state.chargeLevel = NO_CHARGE;
        state.hardBrake = false;
        straighten(state);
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
