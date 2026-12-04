package net.dumbcode.projectnublar.gui.motion;

/**
 * A damped spring that moves one screen value, such as an x position or a width, toward a target
 * (D312). Each {@link #step} uses the exact closed-form solution of the spring, so a step of any
 * length lands where many short steps land: a long frame never makes the spring jump past its
 * target or shake (D327).
 *
 * <p>The spring has a mass of 1, the stiffness and damping ratio of its {@link Tuning}, and works
 * for underdamped, critically damped and overdamped set-ups. Near its target it snaps onto the
 * target and stops. With reduced motion ({@link MotionSettings#reducedMotion()}) every change snaps
 * at once. {@code step} makes no allocation. Client thread only.
 */
public final class ExactSpring {
    /** The spring of the markers, such as the tab line and the view line: 380, 0.8 (D312). */
    public static final Tuning MARKER = new Tuning(380, 0.8);

    /** The fast spring of the selected row's fill and cut corners: 800, 0.6 (D312). */
    public static final Tuning SELECTED_ROW = new Tuning(800, 0.6);

    /** The distance to the target, in the value's own unit, under which the spring may rest. */
    private static final double REST_DISTANCE = 1.0e-3;

    /** The speed, in the value's unit per second, under which the spring may rest. */
    private static final double REST_SPEED = 1.0e-3;

    /** How close to 1 a damping ratio must be to use the critically damped formula. */
    private static final double CRITICAL_BAND = 1.0e-6;

    private final double naturalFrequency;
    private final double dampingRatio;

    /** The decay rate of an underdamped or critically damped spring: ratio × natural frequency. */
    private final double decay;

    /** The frequency of an underdamped spring's swing; unused otherwise. */
    private final double dampedFrequency;

    /** The slower decay rate of an overdamped spring, below zero; unused otherwise. */
    private final double slowRoot;

    /** The faster decay rate of an overdamped spring, below zero; unused otherwise. */
    private final double fastRoot;

    private double target;
    private double value;
    private double velocity;

    /**
     * Makes a spring that rests at {@code value}.
     *
     * @param tuning the stiffness and damping ratio, for example {@link #MARKER}
     * @param value the start value, which is also the first target
     * @throws NullPointerException if {@code tuning} is null
     */
    public ExactSpring(Tuning tuning, double value) {
        this.naturalFrequency = Math.sqrt(tuning.stiffness());
        this.dampingRatio = tuning.dampingRatio();
        this.decay = this.dampingRatio * this.naturalFrequency;
        double spread = Math.sqrt(Math.abs(this.dampingRatio * this.dampingRatio - 1));
        this.dampedFrequency = this.naturalFrequency * spread;
        this.slowRoot = -this.naturalFrequency * (this.dampingRatio - spread);
        this.fastRoot = -this.naturalFrequency * (this.dampingRatio + spread);
        snap(value);
    }

    /**
     * Sets a new target. The spring starts toward it at the next {@link #step}, from its current
     * value and speed. With reduced motion the spring snaps to the target at once.
     *
     * @param target the new target
     */
    public void set(double target) {
        this.target = target;
        if (MotionSettings.reducedMotion()) {
            snap(target);
        }
    }

    /**
     * Puts the spring at rest on {@code value}, which also becomes its target. Use it when the
     * screen places its parts on open and on resize.
     *
     * @param value the new value and target
     */
    public void snap(double value) {
        this.target = value;
        this.value = value;
        this.velocity = 0;
    }

    /**
     * Moves the spring on by one frame. A step of zero, below zero or not a number does nothing.
     * With reduced motion the spring snaps to its target.
     *
     * @param dtSeconds the frame time in seconds
     */
    public void step(double dtSeconds) {
        if (MotionSettings.reducedMotion() || dtSeconds == Double.POSITIVE_INFINITY) {
            snap(this.target);
            return;
        }
        if (!(dtSeconds > 0) || (this.value == this.target && this.velocity == 0)) {
            return;
        }

        double offset = this.value - this.target;
        if (this.dampingRatio < 1 - CRITICAL_BAND) {
            stepUnderdamped(offset, dtSeconds);
        } else if (this.dampingRatio > 1 + CRITICAL_BAND) {
            stepOverdamped(offset, dtSeconds);
        } else {
            stepCritical(offset, dtSeconds);
        }

        if (atRest()) {
            snap(this.target);
        }
    }

    private void stepUnderdamped(double offset, double dt) {
        double fade = Math.exp(-this.decay * dt);
        double cos = Math.cos(this.dampedFrequency * dt);
        double sin = Math.sin(this.dampedFrequency * dt);
        double stiffness = this.naturalFrequency * this.naturalFrequency;
        double nextOffset =
                fade
                        * (offset * cos
                                + (this.velocity + this.decay * offset)
                                        / this.dampedFrequency
                                        * sin);
        this.velocity =
                fade
                        * (this.velocity * cos
                                - (this.decay * this.velocity + stiffness * offset)
                                        / this.dampedFrequency
                                        * sin);
        this.value = this.target + nextOffset;
    }

    private void stepCritical(double offset, double dt) {
        double fade = Math.exp(-this.naturalFrequency * dt);
        double drift = this.velocity + this.naturalFrequency * offset;
        double nextOffset = (offset + drift * dt) * fade;
        this.velocity = (this.velocity - this.naturalFrequency * drift * dt) * fade;
        this.value = this.target + nextOffset;
    }

    private void stepOverdamped(double offset, double dt) {
        double fast = (this.velocity - this.slowRoot * offset) / (this.fastRoot - this.slowRoot);
        double slow = offset - fast;
        double slowFade = Math.exp(this.slowRoot * dt);
        double fastFade = Math.exp(this.fastRoot * dt);
        double nextOffset = slow * slowFade + fast * fastFade;
        this.velocity = slow * this.slowRoot * slowFade + fast * this.fastRoot * fastFade;
        this.value = this.target + nextOffset;
    }

    /** Returns the current value. */
    public double value() {
        return this.value;
    }

    /** Returns true when the spring is on its target and does not move. */
    public boolean atRest() {
        return Math.abs(this.value - this.target) < REST_DISTANCE
                && Math.abs(this.velocity) < REST_SPEED;
    }

    @Override
    public String toString() {
        return "ExactSpring[value="
                + this.value
                + ", target="
                + this.target
                + ", velocity="
                + this.velocity
                + "]";
    }

    /**
     * The fixed set-up of a spring.
     *
     * @param stiffness the stiffness, above zero; the spring's mass is 1
     * @param dampingRatio the damping ratio, above zero: below 1 the spring passes its target once
     *     or more and settles, 1 or more it never passes it
     */
    public record Tuning(double stiffness, double dampingRatio) {
        /**
         * Checks the values.
         *
         * @throws IllegalArgumentException if a value is not a finite number above zero
         */
        public Tuning {
            if (!(stiffness > 0) || !Double.isFinite(stiffness)) {
                throw new IllegalArgumentException("stiffness must be above 0: " + stiffness);
            }
            if (!(dampingRatio > 0) || !Double.isFinite(dampingRatio)) {
                throw new IllegalArgumentException(
                        "damping ratio must be above 0: " + dampingRatio);
            }
        }
    }
}
