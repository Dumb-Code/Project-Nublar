package net.dumbcode.projectnublar.gui.motion;

import java.util.Objects;

/**
 * The Material Design 3 easing curves of the screen motion (D312), as pure functions of a progress
 * from 0 to 1, with the motion durations of the spec and the glow {@link #pulse}.
 *
 * <p>Each curve is a cubic Bézier curve from (0, 0) to (1, 1). Its output starts at 0, ends at 1,
 * never falls and never leaves 0 to 1. The {@link Tween} runs one curve over a time span. All of
 * them use the frame time in seconds, never game ticks. {@link #apply} makes no allocation.
 */
public enum Easing {
    /**
     * The M3 standard curve, {@code cubic-bezier(0.2, 0, 0, 1)}. The approved mock-up uses it for
     * the pop-up outline.
     */
    STANDARD(0.2, 0.0, 0.0, 1.0),
    /** The M3 emphasized decelerate curve, for what comes in: {@code (0.05, 0.7, 0.1, 1)}. */
    EMPHASIZED_DECELERATE(0.05, 0.7, 0.1, 1.0),
    /** The M3 emphasized accelerate curve, for what goes out: {@code (0.3, 0, 0.8, 0.15)}. */
    EMPHASIZED_ACCELERATE(0.3, 0.0, 0.8, 0.15);

    /** A tab change: the page slides about 10 px and cross-fades. */
    public static final double TAB_CHANGE_SECONDS = 0.24;

    /** A view change, such as Regular to Isolated: a cross-fade. */
    public static final double VIEW_CHANGE_SECONDS = 0.18;

    /** A value change: percentages, bars, sliders and tanks move to a new value. */
    public static final double VALUE_CHANGE_SECONDS = 0.15;

    /** The pop-up outline grows out of the clicked slot. */
    public static final double POPUP_OUTLINE_IN_SECONDS = 0.3;

    /** The pop-up outline goes back into the slot on close. */
    public static final double POPUP_OUTLINE_OUT_SECONDS = 0.2;

    /** A panel that opens on demand slides 8 to 12 px. */
    public static final double PANEL_SLIDE_SECONDS = 0.2;

    /** The narrow-window card slides 12 px in from the right. */
    public static final double NARROW_CARD_SECONDS = 0.22;

    /**
     * How long an event message stays between its motion in and its motion out. The approved
     * mock-ups show a message for 2.4 s in all.
     */
    public static final double MESSAGE_STAY_SECONDS = 1.9;

    /** One pulse of the glow on the input needed next (L3). */
    public static final double GLOW_PULSE_SECONDS = 2.0;

    /** One full turn of the ring arcs of the frame logo. */
    public static final double RING_TURN_SECONDS = 20.0;

    private static final int NEWTON_STEPS = 8;
    private static final int BISECTION_STEPS = 40;
    private static final double SOLVE_ERROR = 1.0e-7;
    private static final double FLAT_SLOPE = 1.0e-6;

    /** The polynomial coefficients of x(t) = ((ax t + bx) t + cx) t. */
    private final double ax;

    private final double bx;
    private final double cx;

    /** The polynomial coefficients of y(t). */
    private final double ay;

    private final double by;
    private final double cy;

    Easing(double x1, double y1, double x2, double y2) {
        this.cx = 3 * x1;
        this.bx = 3 * (x2 - x1) - this.cx;
        this.ax = 1 - this.cx - this.bx;
        this.cy = 3 * y1;
        this.by = 3 * (y2 - y1) - this.cy;
        this.ay = 1 - this.cy - this.by;
    }

    /**
     * Returns the eased value of a progress. A progress at or below 0, or not a number, gives 0; at
     * or above 1 gives 1.
     *
     * @param progress the linear progress, 0 to 1
     * @return the eased progress, 0 to 1
     */
    public double apply(double progress) {
        if (!(progress > 0)) {
            return 0;
        }
        if (progress >= 1) {
            return 1;
        }
        double t = solveCurveParameter(progress);
        double eased = ((this.ay * t + this.by) * t + this.cy) * t;
        return Math.clamp(eased, 0.0, 1.0);
    }

    /** Finds the curve parameter whose x is {@code x}: Newton's method, else bisection. */
    private double solveCurveParameter(double x) {
        double t = x;
        for (int i = 0; i < NEWTON_STEPS; i++) {
            double error = curveX(t) - x;
            if (Math.abs(error) < SOLVE_ERROR) {
                return t;
            }
            double slope = (3 * this.ax * t + 2 * this.bx) * t + this.cx;
            if (Math.abs(slope) < FLAT_SLOPE) {
                break;
            }
            t = Math.clamp(t - error / slope, 0.0, 1.0);
        }

        double low = 0;
        double high = 1;
        t = x;
        for (int i = 0; i < BISECTION_STEPS; i++) {
            double error = curveX(t) - x;
            if (Math.abs(error) < SOLVE_ERROR) {
                return t;
            }
            if (error < 0) {
                low = t;
            } else {
                high = t;
            }
            t = (low + high) / 2;
        }
        return t;
    }

    private double curveX(double t) {
        return ((this.ax * t + this.bx) * t + this.cx) * t;
    }

    /**
     * Returns the strength of a pulse at a time: 0 at the start of each period, 1 at its middle, on
     * a smooth cosine wave. With reduced motion it holds its full value, 1.
     *
     * @param nowSeconds the frame time in seconds
     * @param periodSeconds the length of one pulse, for example {@link #GLOW_PULSE_SECONDS}
     * @return the strength, 0 to 1
     * @throws IllegalArgumentException if {@code periodSeconds} is not above zero
     */
    public static double pulse(double nowSeconds, double periodSeconds) {
        if (!(periodSeconds > 0)) {
            throw new IllegalArgumentException("pulse period must be above 0: " + periodSeconds);
        }
        if (MotionSettings.reducedMotion()) {
            return 1;
        }
        return 0.5 - 0.5 * Math.cos(2 * Math.PI * nowSeconds / periodSeconds);
    }

    /**
     * One eased motion over a time span: it starts at {@code startSeconds} and ends {@code
     * durationSeconds} later. With reduced motion it is done at once.
     *
     * @param startSeconds the frame time in seconds when the motion starts
     * @param durationSeconds the length of the motion, 0 or more, for example {@link
     *     #TAB_CHANGE_SECONDS}
     * @param curve the easing curve
     */
    public record Tween(double startSeconds, double durationSeconds, Easing curve) {
        /**
         * Checks the values.
         *
         * @throws NullPointerException if {@code curve} is null
         * @throws IllegalArgumentException if {@code durationSeconds} is below zero or not a finite
         *     number
         */
        public Tween {
            Objects.requireNonNull(curve, "curve");
            if (!(durationSeconds >= 0) || !Double.isFinite(durationSeconds)) {
                throw new IllegalArgumentException(
                        "tween duration must be 0 or more: " + durationSeconds);
            }
        }

        /**
         * Returns the eased progress at a time: 0 up to the start, 1 from the end on. With reduced
         * motion, or a duration of 0, it is 1.
         *
         * @param nowSeconds the frame time in seconds
         * @return the eased progress, 0 to 1
         */
        public double progress(double nowSeconds) {
            if (MotionSettings.reducedMotion() || this.durationSeconds == 0) {
                return 1;
            }
            return this.curve.apply((nowSeconds - this.startSeconds) / this.durationSeconds);
        }

        /**
         * Returns true from the end of the motion on, and always with reduced motion.
         *
         * @param nowSeconds the frame time in seconds
         */
        public boolean isDone(double nowSeconds) {
            return MotionSettings.reducedMotion()
                    || nowSeconds >= this.startSeconds + this.durationSeconds;
        }
    }
}
