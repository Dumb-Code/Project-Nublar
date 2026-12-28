package net.dumbcode.projectnublar.entity.vehicle.rule;

import java.util.Objects;

/**
 * How one kind of vehicle drives: every handling value of the server config, in the order of the
 * config. Immutable. A value outside its range is refused, and the message names the field.
 *
 * <p>Speeds are in blocks per second and shares are parts of 1, unless a component says otherwise.
 *
 * @param engine top speed, pull, brakes and reverse
 * @param steering the front wheels and the hold of the tyres to the side
 * @param drift the slide on the handbrake and the boosts that it and a burnout give
 * @param slipstream the pull behind another vehicle
 * @param air ramps, flight, landings and falls
 * @param ground the speed and the hold on each kind of ground, and in water
 * @param hits what a hit does to animals, leaves and other vehicles
 * @param extras the winch and the outside view
 */
public record VehicleHandling(
        Engine engine,
        Steering steering,
        Drift drift,
        Slipstream slipstream,
        Air air,
        GroundTable ground,
        Hits hits,
        Extras extras) {

    /** No vehicle drives faster than this, whatever the other values say, in blocks per second. */
    public static final double MAX_SPEED = 44.0;

    private static final double TICKS_PER_SECOND = 20.0;

    /** The start values of the Jeep (D1168). */
    public static final VehicleHandling JEEP_START =
            new VehicleHandling(
                    new Engine(28.0, 8.0, 1.012, 1.0 / 3.0, 20.0, 0.5, 3.0),
                    new Steering(1.0, 34.0, 20.0),
                    new Drift(38.0, 0.4, 0.045, 20, 40, 0.25, 20, 40, 20, true),
                    new Slipstream(6.0, 2.0, 30, 40, 0.15),
                    new Air(0.7, 20.0, 2.2, 1.26, 30.0, 0.5, 1.0, 10.0, 0.5),
                    startGround(),
                    new Hits(0.5, 4.0, 20.0, 4.0, 6.0, 2.0, 1.0, 0.25),
                    new Extras(24.0, 3.0, 1.0, 6.8));

    /** The start values of the FMTV truck (D1168). */
    public static final VehicleHandling TRUCK_START =
            new VehicleHandling(
                    new Engine(20.0, 10.0, 1.00001, 1.0 / 3.0, 13.0, 0.5, 3.0),
                    new Steering(1.0, 34.0, 11.0),
                    new Drift(38.0, 0.4, 0.055, 20, 40, 0.25, 20, 40, 20, true),
                    new Slipstream(6.0, 2.0, 30, 40, 0.15),
                    new Air(0.7, 20.0, 2.2, 1.26, 30.0, 0.5, 1.0, 10.0, 0.5),
                    startGround(),
                    new Hits(0.5, 4.0, 20.0, 4.0, 6.0, 1.0, 0.5, 0.0),
                    new Extras(0.0, 0.0, 0.0, 13.4));

    /**
     * Checks that every part is there.
     *
     * @throws NullPointerException if a part is {@code null}
     */
    public VehicleHandling {
        Objects.requireNonNull(engine, "engine");
        Objects.requireNonNull(steering, "steering");
        Objects.requireNonNull(drift, "drift");
        Objects.requireNonNull(slipstream, "slipstream");
        Objects.requireNonNull(air, "air");
        Objects.requireNonNull(ground, "ground");
        Objects.requireNonNull(hits, "hits");
        Objects.requireNonNull(extras, "extras");
    }

    /**
     * Returns the most that the heading of an honest car turns in one tick, over all speeds that it
     * can have, on the ground with the most hold.
     *
     * @param wheelbase the length from the front axle to the rear point, in blocks
     * @return the turn in degrees
     */
    public double largestHeadingTurnDegrees(double wheelbase) {
        double pull = steering.grip * ground.largestGrip();
        double lock = Math.tan(Math.toRadians(steering.maxWheelAngle));
        // Below this speed the wheel angle is the limit, above it the grip. The turn is largest
        // where the two meet, or at the highest speed when the car never gets that fast.
        double speed = Math.min(highestSpeed(), Math.sqrt(pull * wheelbase / lock));
        return Math.toDegrees(speed * lock / wheelbase / TICKS_PER_SECOND);
    }

    /**
     * Returns the highest speed that this vehicle reaches with its strongest boost on its fastest
     * ground, never above {@link #MAX_SPEED}.
     */
    double boostedTopSpeed() {
        return boosted(engine.topSpeed * ground.largestSpeed());
    }

    /**
     * Returns the highest speed that this vehicle reaches with its strongest boost on the bottom of
     * deep water. A server owner can make it faster there than on any ground.
     */
    double boostedDeepWaterSpeed() {
        return boosted(ground.deepWaterSpeed);
    }

    private double boosted(double speed) {
        double boost = Math.max(drift.driftBoost, slipstream.slipstreamBoost);
        return Math.min(MAX_SPEED, speed * (1.0 + boost));
    }

    /** Returns the highest speed of all: on the ground, in deep water or on the winch cable. */
    double highestSpeed() {
        return Math.max(extras.winchSpeed, Math.max(boostedTopSpeed(), boostedDeepWaterSpeed()));
    }

    /** Returns the highest speed in reverse, on the ground or in deep water, above 0. */
    double highestReverseSpeed() {
        double forward = Math.max(engine.topSpeed * ground.largestSpeed(), ground.deepWaterSpeed);
        return forward * engine.reverseShare;
    }

    private static GroundTable startGround() {
        return new GroundTable(
                new Surface(1.0, 1.0),
                new Surface(0.9, 0.85),
                new Surface(0.95, 0.8),
                new Surface(0.7, 0.65),
                new Surface(0.7, 0.65),
                new Surface(1.0, 0.25),
                0.5,
                4.3);
    }

    /** Refuses a value outside its range, and also a value that is no number. */
    private static void check(String field, double value, double min, double max) {
        if (!(value >= min && value <= max)) {
            throw new IllegalArgumentException(
                    field + " must be from " + min + " to " + max + ", but is " + value);
        }
    }

    /**
     * The engine and the brakes.
     *
     * @param topSpeed the speed on a road with no boost, in blocks per second
     * @param secondsToTopSpeed the time from rest to 95 % of the top speed
     * @param engineTrim a factor on the engine rate
     * @param reverseShare the top speed in reverse, as a share of the top speed
     * @param braking the speed that the brake takes away, in blocks per second each second
     * @param hardBrakeShare the share of the top speed above which a brake marks the ground under
     *     every wheel
     * @param coasting the speed that is lost with no key held, in blocks per second each second
     */
    public record Engine(
            double topSpeed,
            double secondsToTopSpeed,
            double engineTrim,
            double reverseShare,
            double braking,
            double hardBrakeShare,
            double coasting) {

        /**
         * Checks the ranges.
         *
         * @throws IllegalArgumentException if a value is outside its range
         */
        public Engine {
            check("topSpeed", topSpeed, 5.0, MAX_SPEED);
            check("secondsToTopSpeed", secondsToTopSpeed, 0.5, 30.0);
            check("engineTrim", engineTrim, 1.0, 1.1);
            check("reverseShare", reverseShare, 0.0, 1.0);
            check("braking", braking, 1.0, 60.0);
            check("hardBrakeShare", hardBrakeShare, 0.1, 1.0);
            check("coasting", coasting, 0.0, 20.0);
        }
    }

    /**
     * The front wheels.
     *
     * @param steeringSharpness how fast the wheels turn; 1 = full lock in 4 ticks
     * @param maxWheelAngle the largest angle of the front wheels, in degrees
     * @param grip the largest pull to the side in a turn, in blocks per second squared
     */
    public record Steering(double steeringSharpness, double maxWheelAngle, double grip) {

        /**
         * Checks the ranges.
         *
         * @throws IllegalArgumentException if a value is outside its range
         */
        public Steering {
            check("steeringSharpness", steeringSharpness, 0.5, 1.8);
            check("maxWheelAngle", maxWheelAngle, 10.0, 45.0);
            check("grip", grip, 2.0, 40.0);
        }
    }

    /**
     * The drift, its charge and the boosts that come from the car itself.
     *
     * @param driftSlide the angle between the body and the way it goes, in degrees
     * @param driftMinSpeed the share of the top speed that a drift needs
     * @param driftSpeedLoss the share of the speed that a drift takes away each second
     * @param driftSmallTicks the ticks of drift that charge the small boost
     * @param driftFullTicks the ticks of drift that charge the full boost
     * @param driftBoost the extra speed of a boost, as a share of the top speed
     * @param driftBoostSmallTicks the length of the small boost
     * @param driftBoostFullTicks the length of the full boost
     * @param burnoutBoostTicks the length of the boost after a burnout start
     * @param enabled whether the handbrake and a steering key start a drift
     */
    public record Drift(
            double driftSlide,
            double driftMinSpeed,
            double driftSpeedLoss,
            int driftSmallTicks,
            int driftFullTicks,
            double driftBoost,
            int driftBoostSmallTicks,
            int driftBoostFullTicks,
            int burnoutBoostTicks,
            boolean enabled) {

        /**
         * Checks the ranges.
         *
         * @throws IllegalArgumentException if a value is outside its range
         */
        public Drift {
            check("driftSlide", driftSlide, 10.0, 50.0);
            check("driftMinSpeed", driftMinSpeed, 0.1, 1.0);
            check("driftSpeedLoss", driftSpeedLoss, 0.0, 0.5);
            check("driftSmallTicks", driftSmallTicks, 1, 200);
            check("driftFullTicks", driftFullTicks, 1, 200);
            check("driftBoost", driftBoost, 0.05, 0.6);
            check("driftBoostSmallTicks", driftBoostSmallTicks, 1, 200);
            check("driftBoostFullTicks", driftBoostFullTicks, 1, 200);
            check("burnoutBoostTicks", burnoutBoostTicks, 1, 200);
        }
    }

    /**
     * The pull behind another vehicle.
     *
     * @param slipstreamRange the largest gap to the tail of the leader, in blocks
     * @param slipstreamHalfWidth the largest way to the side of the leader's line, in blocks
     * @param slipstreamTicks the ticks behind a leader until the boost comes
     * @param slipstreamKeepTicks the ticks that the boost lasts after leaving the leader
     * @param slipstreamBoost the extra speed, as a share of the top speed
     */
    public record Slipstream(
            double slipstreamRange,
            double slipstreamHalfWidth,
            int slipstreamTicks,
            int slipstreamKeepTicks,
            double slipstreamBoost) {

        /**
         * Checks the ranges.
         *
         * @throws IllegalArgumentException if a value is outside its range
         */
        public Slipstream {
            check("slipstreamRange", slipstreamRange, 0.0, 16.0);
            check("slipstreamHalfWidth", slipstreamHalfWidth, 0.0, 16.0);
            check("slipstreamTicks", slipstreamTicks, 1, 200);
            check("slipstreamKeepTicks", slipstreamKeepTicks, 1, 200);
            check("slipstreamBoost", slipstreamBoost, 0.0, 0.6);
        }
    }

    /**
     * Ramps, flight, landings and falls.
     *
     * @param airLaunchMax the largest upward speed at take-off, in blocks per tick
     * @param airTiltMax the most that gas and brake tilt the nose in the air, in degrees
     * @param airTiltRate how fast gas and brake tilt the nose, in degrees per tick
     * @param airNoseDrop how fast the nose drops by itself, in degrees per tick
     * @param badLandingDegrees the angle to the ground from which a landing is a bad one
     * @param badLandingSpeed the share of the speed that is left after a bad landing
     * @param downhillHold the height up to which the car stays on falling ground, in blocks
     * @param fallSafeBlocks the height that a car falls with no harm to its riders, in blocks
     * @param fallDamageShare the share of the fall damage that the riders take above that height
     */
    public record Air(
            double airLaunchMax,
            double airTiltMax,
            double airTiltRate,
            double airNoseDrop,
            double badLandingDegrees,
            double badLandingSpeed,
            double downhillHold,
            double fallSafeBlocks,
            double fallDamageShare) {

        /**
         * Checks the ranges.
         *
         * @throws IllegalArgumentException if a value is outside its range
         */
        public Air {
            check("airLaunchMax", airLaunchMax, 0.0, 1.4);
            check("airTiltMax", airTiltMax, 0.0, 45.0);
            check("airTiltRate", airTiltRate, 0.0, 10.0);
            check("airNoseDrop", airNoseDrop, 0.0, 5.0);
            check("badLandingDegrees", badLandingDegrees, 5.0, 90.0);
            check("badLandingSpeed", badLandingSpeed, 0.0, 1.0);
            check("downhillHold", downhillHold, 0.0, 2.0);
            check("fallSafeBlocks", fallSafeBlocks, 0.0, 64.0);
            check("fallDamageShare", fallDamageShare, 0.0, 1.0);
        }
    }

    /**
     * What one kind of ground does to a car.
     *
     * @param speed the factor on the top speed
     * @param grip the factor on the grip
     */
    public record Surface(double speed, double grip) {

        /**
         * Checks the ranges.
         *
         * @throws IllegalArgumentException if a value is outside its range
         */
        public Surface {
            check("speed", speed, 0.1, 1.5);
            check("grip", grip, 0.1, 1.5);
        }
    }

    /**
     * The kinds of ground, and water.
     *
     * @param road building blocks and paths
     * @param grass grass, and every block with no kind of its own
     * @param dirt dirt
     * @param sand sand
     * @param mud mud
     * @param ice ice
     * @param wadeSpeedShare the share of the speed that is left in shallow water
     * @param deepWaterSpeed the top speed on the bottom of deep water, in blocks per second
     */
    public record GroundTable(
            Surface road,
            Surface grass,
            Surface dirt,
            Surface sand,
            Surface mud,
            Surface ice,
            double wadeSpeedShare,
            double deepWaterSpeed) {

        /**
         * Checks the ranges.
         *
         * @throws IllegalArgumentException if a value is outside its range
         * @throws NullPointerException if a surface is {@code null}
         */
        public GroundTable {
            Objects.requireNonNull(road, "road");
            Objects.requireNonNull(grass, "grass");
            Objects.requireNonNull(dirt, "dirt");
            Objects.requireNonNull(sand, "sand");
            Objects.requireNonNull(mud, "mud");
            Objects.requireNonNull(ice, "ice");
            check("wadeSpeedShare", wadeSpeedShare, 0.0, 1.0);
            check("deepWaterSpeed", deepWaterSpeed, 0.0, 20.0);
        }

        /** Returns the speed factor of the fastest ground. */
        double largestSpeed() {
            double dry = Math.max(Math.max(road.speed, grass.speed), dirt.speed);
            return Math.max(dry, Math.max(Math.max(sand.speed, mud.speed), ice.speed));
        }

        /** Returns the grip factor of the ground with the most hold. */
        double largestGrip() {
            double dry = Math.max(Math.max(road.grip, grass.grip), dirt.grip);
            return Math.max(dry, Math.max(Math.max(sand.grip, mud.grip), ice.grip));
        }
    }

    /**
     * What a moving vehicle does to others, and they to it.
     *
     * @param hurtSpeed the share of the top speed from which a hit hurts
     * @param hurtDamageMin the damage at that speed, in half hearts
     * @param hurtDamageMax the damage at the top speed, in half hearts
     * @param foliageBreakSpeed the speed from which leaves and vines break, in blocks per second
     * @param foliageSlowdown the speed lost while leaves break, in blocks per second each second
     * @param pushSpeed the speed at which this vehicle moves when another vehicle pushes it
     * @param animalPushSpeed the speed at which it moves when a heavy animal pushes it
     * @param animalNudgeSpeed the speed at which it moves when a medium animal shoves it
     */
    public record Hits(
            double hurtSpeed,
            double hurtDamageMin,
            double hurtDamageMax,
            double foliageBreakSpeed,
            double foliageSlowdown,
            double pushSpeed,
            double animalPushSpeed,
            double animalNudgeSpeed) {

        /**
         * Checks the ranges.
         *
         * @throws IllegalArgumentException if a value is outside its range
         */
        public Hits {
            check("hurtSpeed", hurtSpeed, 0.1, 1.0);
            check("hurtDamageMin", hurtDamageMin, 0.0, 100.0);
            check("hurtDamageMax", hurtDamageMax, 0.0, 100.0);
            check("foliageBreakSpeed", foliageBreakSpeed, 0.0, 44.0);
            check("foliageSlowdown", foliageSlowdown, 0.0, 40.0);
            check("pushSpeed", pushSpeed, 0.0, 10.0);
            check("animalPushSpeed", animalPushSpeed, 0.0, 10.0);
            check("animalNudgeSpeed", animalNudgeSpeed, 0.0, 10.0);
        }
    }

    /**
     * The winch and the outside view.
     *
     * @param winchRange the length of the winch cable, in blocks; 0 = no winch
     * @param winchSpeed the speed of the pull, in blocks per second
     * @param winchLiftSpeed the speed of the lift, in blocks per second
     * @param cameraDistance the distance of the outside view, in blocks
     */
    public record Extras(
            double winchRange, double winchSpeed, double winchLiftSpeed, double cameraDistance) {

        /**
         * Checks the ranges.
         *
         * @throws IllegalArgumentException if a value is outside its range
         */
        public Extras {
            check("winchRange", winchRange, 0.0, 32.0);
            check("winchSpeed", winchSpeed, 0.0, 10.0);
            check("winchLiftSpeed", winchLiftSpeed, 0.0, 10.0);
            check("cameraDistance", cameraDistance, 1.0, 32.0);
        }
    }
}
