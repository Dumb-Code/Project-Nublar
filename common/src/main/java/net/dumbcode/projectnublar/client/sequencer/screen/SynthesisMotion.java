package net.dumbcode.projectnublar.client.sequencer.screen;

import net.dumbcode.projectnublar.gui.motion.Easing;
import net.minecraft.util.ARGB;

/** The Synthesis start and float (D930). Times are in seconds and distances are in GUI pixels. */
final class SynthesisMotion {
    static final int RING_COUNT = 5;
    static final double IDLE_SPEED = Math.TAU / Easing.RING_TURN_SECONDS;
    static final double OPEN_AT = 1.0;
    static final double RUN_CYAN = 0.55;
    static final double RUN_GLOW = 0.75;

    /** Start value for the share of ring light visible behind a number. */
    private static final float RING_LIGHT_BEHIND_NUMBER = 0.35F;

    private static final double CLOSE_SECONDS = 0.94;
    private static final double OPEN_RAMP_FRACTION = 0.12;
    private static final double TAIL_RAMP_SECONDS = 0.15;

    private static final int OUTER_RING_TURN_SECONDS = 31;
    private static final int SECOND_RING_TURN_SECONDS = 24;
    private static final int MIDDLE_RING_TURN_SECONDS = 20;
    private static final int FOURTH_RING_TURN_SECONDS = 16;
    private static final int INNER_RING_TURN_SECONDS = 13;
    private static final double RING_DELAY = 0.05;
    private static final double RING_BOOST = 7.5;
    private static final double RING_SLOWDOWN_RATE = 1.7;
    private static final double CLOSED_RING_SCALE = 0.10;
    private static final double RING_SCALE_CHANGE = 1 - CLOSED_RING_SCALE;
    private static final double RING_OPEN_SECONDS = 1.5;
    private static final double RING_COLOUR_DECAY = 1.6;
    private static final double PEAK_PALE = 0.35;

    private static final double CLOSED_EMBRYO_SCALE = 0.38;
    private static final double EMBRYO_SCALE_CHANGE = 1 - CLOSED_EMBRYO_SCALE;
    private static final double EMBRYO_OPEN_SECONDS = 1.35;
    private static final double INITIAL_LIGHT_FRONT = 1.02;
    private static final double SETTLE_AT = 2.0;
    private static final double GLOW_BASE = 0.40;
    private static final double GATHER_GLOW_GAIN = 0.55;
    private static final double OPEN_GLOW_GAIN = 0.20;
    private static final double GLOW_DECAY = 2.0;

    private static final double PEAK_DIM = 0.42;
    private static final double DIM_DECAY = 1.5;
    private static final double LOGO_FADE_OUT_SECONDS = 0.5;
    private static final double LOGO_RETURN_AT = 1.8;
    private static final double LOGO_FADE_IN_SECONDS = 0.9;
    private static final double LIGHT_FADE_IN_SECONDS = 0.1;
    private static final double SHOCK_SECONDS = 1.3;
    private static final double SHOCK_START_RADIUS = 10;
    private static final double SHOCK_GROWTH = 190;
    private static final double SHOCK_ALPHA = 0.6;
    private static final double BURST_SECONDS = 0.9;
    private static final double BURST_START_RADIUS = 40;
    private static final double BURST_GROWTH = 90;
    private static final double BURST_ALPHA = 0.38;

    private static final double FLOAT_SECONDS = 4.5;
    private static final double DRIFT_SECONDS = 7.65;
    private static final double FLOAT_AMPLITUDE = 1.25;
    private static final double DRIFT_AMPLITUDE = 0.5;

    private SynthesisMotion() {
        throw new AssertionError("No instances");
    }

    /** Restore the frame behind each number, with the same dimming as the start motion. */
    static int numberShade(double dim) {
        return ARGB.color(1 - RING_LIGHT_BEHIND_NUMBER, ARGB.gray((float) (1 - dim)));
    }

    private static double smooth(double fraction) {
        double x = Math.clamp(fraction, 0, 1);
        return x * x * x * (x * (6 * x - 15) + 10);
    }

    private static double out4(double fraction) {
        double left = 1 - Math.clamp(fraction, 0, 1);
        return 1 - left * left * left * left;
    }

    private static double open(double fraction) {
        return out4(fraction) * smooth(fraction / OPEN_RAMP_FRACTION);
    }

    private static double tail(double elapsed, double rate) {
        return Math.exp(-rate * elapsed * elapsed / (elapsed + TAIL_RAMP_SECONDS));
    }

    private static double delay(int ring) {
        return (RING_COUNT - 1 - ring) * RING_DELAY;
    }

    static double ringScale(int ring, double t) {
        if (t < OPEN_AT) {
            return 1 - RING_SCALE_CHANGE * smooth(t / CLOSE_SECONDS);
        }
        return CLOSED_RING_SCALE
                + RING_SCALE_CHANGE * open((t - OPEN_AT - delay(ring)) / RING_OPEN_SECONDS);
    }

    /** Speed in radians per second. The frame reverses every second ring. */
    static double ringSpeed(int ring, double t) {
        int period =
                switch (ring) {
                    case 0 -> OUTER_RING_TURN_SECONDS;
                    case 1 -> SECOND_RING_TURN_SECONDS;
                    case 2 -> MIDDLE_RING_TURN_SECONDS;
                    case 3 -> FOURTH_RING_TURN_SECONDS;
                    case 4 -> INNER_RING_TURN_SECONDS;
                    default -> throw new IndexOutOfBoundsException(ring);
                };
        double run = Math.TAU / period;
        if (t < OPEN_AT) {
            return IDLE_SPEED + (run - IDLE_SPEED + RING_BOOST) * smooth(t / CLOSE_SECONDS);
        }
        return run + RING_BOOST * tail(Math.max(0, t - OPEN_AT - delay(ring)), RING_SLOWDOWN_RATE);
    }

    static double embryoScale(double t) {
        return t < OPEN_AT
                ? 1 - EMBRYO_SCALE_CHANGE * smooth(t / CLOSE_SECONDS)
                : CLOSED_EMBRYO_SCALE
                        + EMBRYO_SCALE_CHANGE * open((t - OPEN_AT) / EMBRYO_OPEN_SECONDS);
    }

    static double lightFront(double t) {
        return INITIAL_LIGHT_FRONT * (1 - smooth(t / OPEN_AT));
    }

    /** After the two ends meet, the light falls to the current progress. */
    static double litShare(double t, double progress) {
        return t >= SETTLE_AT + SHOCK_SECONDS
                ? progress
                : 1 - smooth((t - SETTLE_AT) / SHOCK_SECONDS) * (1 - progress);
    }

    static double dim(double t) {
        return PEAK_DIM * (t < OPEN_AT ? smooth(t / CLOSE_SECONDS) : tail(t - OPEN_AT, DIM_DECAY));
    }

    static double logoAlpha(double t) {
        return t < OPEN_AT
                ? 1 - smooth(t / LOGO_FADE_OUT_SECONDS)
                : smooth((t - LOGO_RETURN_AT) / LOGO_FADE_IN_SECONDS);
    }

    static double shockProgress(double t) {
        return Math.clamp((t - OPEN_AT) / SHOCK_SECONDS, 0, 1);
    }

    static double shockRadius(double t) {
        return SHOCK_START_RADIUS + SHOCK_GROWTH * out4(shockProgress(t));
    }

    static double shockAlpha(double t) {
        return SHOCK_ALPHA * (1 - shockProgress(t)) * smooth((t - OPEN_AT) / LIGHT_FADE_IN_SECONDS);
    }

    static double burstRadius(double t) {
        return BURST_START_RADIUS + BURST_GROWTH * out4((t - OPEN_AT) / BURST_SECONDS);
    }

    static double burstAlpha(double t) {
        double elapsed = t - OPEN_AT;
        return BURST_ALPHA
                * (1 - smooth(elapsed / BURST_SECONDS))
                * smooth(elapsed / LIGHT_FADE_IN_SECONDS);
    }

    static double ringCyan(double t) {
        return t < OPEN_AT
                ? smooth(t / CLOSE_SECONDS)
                : RUN_CYAN + (1 - RUN_CYAN) * tail(t - OPEN_AT, RING_COLOUR_DECAY);
    }

    static double ringPale(double t) {
        return PEAK_PALE
                * (t < OPEN_AT ? smooth(t / CLOSE_SECONDS) : tail(t - OPEN_AT, RING_COLOUR_DECAY));
    }

    static double glow(double t) {
        return t < OPEN_AT
                ? (GLOW_BASE + GATHER_GLOW_GAIN * smooth(t / CLOSE_SECONDS)) * smooth(t / OPEN_AT)
                : RUN_GLOW + OPEN_GLOW_GAIN * tail(t - OPEN_AT, GLOW_DECAY);
    }

    static double floatX(double phase, double ramp) {
        return smooth(ramp) * DRIFT_AMPLITUDE * Math.sin(Math.TAU * phase / DRIFT_SECONDS);
    }

    static double floatY(double phase, double ramp) {
        return -smooth(ramp) * FLOAT_AMPLITUDE * Math.sin(Math.TAU * phase / FLOAT_SECONDS);
    }
}
