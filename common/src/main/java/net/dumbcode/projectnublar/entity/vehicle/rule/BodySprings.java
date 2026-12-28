package net.dumbcode.projectnublar.entity.vehicle.rule;

/**
 * The body of a car on its springs: it lifts its nose when it pulls away, dips when it brakes,
 * leans out of a turn and presses down on a landing. The wheels do not move with it. Looks only:
 * nothing of this changes how a car drives or what it hits.
 */
public final class BodySprings {

    private static final double TICKS_PER_SECOND = 20.0;
    private static final int STEPS_PER_TICK = 4;
    private static final double STEPS_PER_SECOND = 80.0;

    /** A heavy car swings slower than a light one by this factor. */
    private static final double HEAVY_STIFFNESS_SHARE = 0.69;

    /** A speed change of this many blocks per second squared is a kick of 1. */
    private static final double KICK_ACCEL = 20.0;

    private static final double MAX_KICK = 1.5;

    /** The share of a kick that counts while the body still swings from a landing. */
    private static final double LANDING_KICK_SHARE = 0.22;

    private static final double NOSE_PER_KICK = 0.054;
    private static final double NOSE_PER_KICK_HEAVY = 0.0775;
    private static final double MAX_NOSE = 0.059;
    private static final double MAX_NOSE_HEAVY = 0.09;
    private static final double LEAN_PER_SIDE = 0.0044;
    private static final double LEAN_PER_SIDE_HEAVY = 0.009;

    /** 6 degrees: a hard turn on a road leans a Jeep by 5.0 and a truck by 5.7. */
    private static final double MAX_LEAN = 0.105;

    private static final double SINK_PER_KICK = 0.023;
    private static final double LANDING_SPEED = 3.75;
    private static final double LANDING_SPEED_HEAVY = 2.85;
    private static final double ROUGH_SPEED = 0.85;

    /** A drift leans the body this much more than a turn with the same pull. */
    private static final double DRIFT_LEAN_FACTOR = 1.55;

    /** The largest bump that a change of the climb gives, in blocks per tick. */
    private static final double MAX_CLIMB_BUMP = 0.22;

    /** The bump of a wheel that rolls from one kind of ground onto another. */
    private static final double GROUND_CHANGE_BUMP = 0.23;

    private BodySprings() {
        throw new AssertionError("No instances");
    }

    /** How much the body moves: the player's setting "body_movement". */
    public enum Setting {
        /** The body never moves. */
        OFF(0.0, 0.0, 0.0, 0.0, 0.0),
        /** A small, quick movement. */
        LIGHT(17.0, 0.54, 0.38, 0.065, 0.09),
        /** The start value. */
        STRONG(13.0, 0.44, 1.0, 0.17, 0.223),
        /** A large, slow movement. */
        VERY_SOFT(9.0, 0.38, 1.68, 0.264, 0.321);

        /** How fast the springs swing, in radians per second. */
        private final double stiffness;

        private final double damping;
        private final double gain;
        private final double lightTravel;
        private final double heavyTravel;

        Setting(
                double stiffness,
                double damping,
                double gain,
                double lightTravel,
                double heavyTravel) {
            this.stiffness = stiffness;
            this.damping = damping;
            this.gain = gain;
            this.lightTravel = lightTravel;
            this.heavyTravel = heavyTravel;
        }

        /**
         * Returns how far the body, and a wheel under it, moves up or down at most.
         *
         * @param heavy {@code true} for the truck, {@code false} for the Jeep
         * @return the travel in blocks; 0 for {@link #OFF}
         */
        public double travel(boolean heavy) {
            return heavy ? heavyTravel : lightTravel;
        }
    }

    /**
     * The springs of one vehicle: each value now and one tick before, for a picture between two
     * ticks. Not thread-safe.
     */
    public static final class State {

        private final Spring nose = new Spring();
        private final Spring lean = new Spring();
        private final Spring lift = new Spring();

        /** From a landing until the lift comes back down through 0 after its first bounce. */
        private boolean landing;

        /** The body was below 0 since the landing, so the bounce has begun. */
        private boolean pressed;

        /** Returns the turn of the nose in radians; positive lifts it. */
        public double noseRadians() {
            return nose.value;
        }

        /** Returns {@link #noseRadians()} one tick before. */
        public double oldNoseRadians() {
            return nose.old;
        }

        /** Returns the turn to the side in radians; positive lifts the right side. */
        public double leanRadians() {
            return lean.value;
        }

        /** Returns {@link #leanRadians()} one tick before. */
        public double oldLeanRadians() {
            return lean.old;
        }

        /** Returns how many blocks the body stands above its place at rest; negative is pressed. */
        public double liftBlocks() {
            return lift.value;
        }

        /** Returns {@link #liftBlocks()} one tick before. */
        public double oldLiftBlocks() {
            return lift.old;
        }

        /** Sets the body back to rest at once, with no swing. */
        public void clear() {
            rest();
            startTick();
        }

        private void startTick() {
            nose.old = nose.value;
            lean.old = lean.value;
            lift.old = lift.value;
        }

        private void rest() {
            nose.stop(0.0);
            lean.stop(0.0);
            lift.stop(0.0);
            landing = false;
            pressed = false;
        }

        /** Catches the body when it comes back down after the first bounce, so it bounces once. */
        private void endLanding() {
            if (!landing) {
                return;
            }
            if (!pressed) {
                pressed = lift.value < 0.0;
            } else if (lift.old > 0.0 && lift.value <= 0.0) {
                lift.stop(0.0);
                landing = false;
            }
        }
    }

    /** One spring: a value, its speed per second, and the value one tick before. */
    private static final class Spring {

        private double value;
        private double speed;
        private double old;

        private void stop(double place) {
            value = place;
            speed = 0.0;
        }

        /** Swings toward the target for one tick and stops at the limit. */
        private void swing(double target, double limit, double stiffness, double damping) {
            for (int i = 0; i < STEPS_PER_TICK; i++) {
                double change =
                        (target - value) * stiffness * stiffness
                                - 2.0 * damping * stiffness * speed;
                speed += change / STEPS_PER_SECOND;
                value += speed / STEPS_PER_SECOND;
                if (Math.abs(value) > limit) {
                    stop(Math.copySign(limit, value));
                }
            }
        }
    }

    /**
     * Moves the springs by one tick.
     *
     * @param springs the springs of the vehicle
     * @param setting the player's setting
     * @param heavy {@code true} for the truck, {@code false} for the Jeep
     * @param accel the change of the speed, from {@link #accel}
     * @param side the pull of a turn, from {@link #side}
     * @param inAir whether the car flies; the springs then go to rest
     * @param braking whether the driver brakes; the nose then dips in full also after a landing
     * @param landing the strength of a landing in this tick; 0 for none
     * @param rough the bump of the ground in this tick, from {@link #rough}; it does not count in
     *     the air or at a landing
     */
    public static void step(
            State springs,
            Setting setting,
            boolean heavy,
            double accel,
            double side,
            boolean inAir,
            boolean braking,
            double landing,
            double rough) {
        springs.startTick();
        if (setting == Setting.OFF) {
            springs.rest();
            return;
        }

        boolean lands = landing > 0.0;
        if (lands) {
            springs.landing = true;
            springs.pressed = false;
        }
        double kick = Math.clamp(accel / KICK_ACCEL, -MAX_KICK, MAX_KICK);
        if (springs.landing && !braking) {
            kick *= LANDING_KICK_SHARE;
        }

        double gain = setting.gain;
        double force = inAir ? 0.0 : gain;
        double stiffness = setting.stiffness * (heavy ? HEAVY_STIFFNESS_SHARE : 1.0);
        springs.nose.swing(
                force * kick * (heavy ? NOSE_PER_KICK_HEAVY : NOSE_PER_KICK),
                gain * (heavy ? MAX_NOSE_HEAVY : MAX_NOSE),
                stiffness,
                setting.damping);
        springs.lean.swing(
                -force * side * (heavy ? LEAN_PER_SIDE_HEAVY : LEAN_PER_SIDE),
                gain * MAX_LEAN,
                stiffness,
                setting.damping);

        springs.lift.speed -= gain * landing * (heavy ? LANDING_SPEED_HEAVY : LANDING_SPEED);
        if (!inAir && !lands) {
            springs.lift.speed += gain * rough * ROUGH_SPEED;
        }
        springs.lift.swing(
                springs.landing ? 0.0 : -force * Math.abs(kick) * SINK_PER_KICK,
                setting.travel(heavy),
                stiffness,
                setting.damping);
        springs.endLanding();
    }

    /**
     * Returns the change of the speed along the road.
     *
     * @param speed the speed now, in blocks per second; negative in reverse
     * @param oldSpeed the speed one tick before
     * @return blocks per second squared; positive when the car pulls away
     */
    public static double accel(double speed, double oldSpeed) {
        return TICKS_PER_SECOND * (speed - oldSpeed);
    }

    /**
     * Returns the pull to the side that leans the body.
     *
     * @param speed the speed, in blocks per second; negative in reverse
     * @param heading the heading now, in radians; it grows when the car turns to the left, as
     *     {@link CarState#heading} does and an entity's yaw does not
     * @param oldHeading the heading one tick before; the turn is taken the short way round
     * @param drifting whether the car drifts
     * @return blocks per second squared; positive in a turn to the left
     */
    public static double side(double speed, double heading, double oldHeading, boolean drifting) {
        double turn = Math.IEEEremainder(heading - oldHeading, 2.0 * Math.PI);
        double pull = TICKS_PER_SECOND * speed * turn;
        return drifting ? pull * DRIFT_LEAN_FACTOR : pull;
    }

    /**
     * Returns the bump that the ground gives the body in one tick.
     *
     * @param climb how far the car on its ground rose in the world in this tick, in blocks: the
     *     change of the vehicle's own height plus {@link GroundPose#chassisHeight()}, never of the
     *     chassis height alone
     * @param oldClimb the rise in the tick before
     * @param groundChanged whether the kind of ground under the car changed in this tick
     * @return the bump; positive throws the body up
     */
    public static double rough(double climb, double oldClimb, boolean groundChanged) {
        double bump = Math.clamp(climb - oldClimb, -MAX_CLIMB_BUMP, MAX_CLIMB_BUMP);
        return groundChanged ? bump + GROUND_CHANGE_BUMP : bump;
    }
}
