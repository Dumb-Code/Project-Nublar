package net.dumbcode.projectnublar.entity.vehicle.rule;

/**
 * The wipers of one car. One stroke is the way out over the glass and back: 1.1 seconds in rain,
 * slower in snow and faster in a thunderstorm. When the weather ends, the wipers finish their
 * stroke and rest; they never jump. Not thread-safe.
 */
public final class WiperStroke {

    private static final double TICKS_PER_SECOND = 20.0;

    /** A stroke this near to its end, before or after it, has ended; the rest is rounding. */
    private static final double ROUNDING = 1.0E-8;

    private static final double BLADE_TIP_DEGREES = 34.0;

    /** Puts the largest tip of the blade a little before the middle of the way over the glass. */
    private static final double BLADE_TIP_CURVE = 0.8;

    /** The stroke at the start of this tick, 0 to 1. */
    private double start;

    /** The part of a stroke that this tick moves; 0 at rest. */
    private double step;

    /** What falls on the car. */
    public enum Weather {
        /** Nothing: the car is dry or under a roof. */
        NONE(Double.POSITIVE_INFINITY),
        RAIN(1.1),
        SNOW(1.8),
        THUNDERSTORM(0.7);

        private final double strokePerTick;

        Weather(double secondsPerStroke) {
            strokePerTick = 1.0 / (secondsPerStroke * TICKS_PER_SECOND);
        }
    }

    /**
     * Moves the wipers by one tick.
     *
     * @param weather what falls on the car now; {@link Weather#NONE} also when nobody drives it
     */
    public void tick(Weather weather) {
        start = stroke(1.0);
        if (start >= 1.0 - ROUNDING || start < ROUNDING) {
            start = 0.0;
        }

        if (weather != Weather.NONE) {
            step = weather.strokePerTick;
        } else if (start == 0.0) {
            step = 0.0;
        } else {
            step = Math.min(step, 1.0 - start);
        }
    }

    /**
     * Returns the place in the stroke at a moment between two ticks. 0 and 1 are the wipers at
     * rest, 0.5 is the far end of their way.
     *
     * @param partialTick the fraction of the current tick that has passed, 0 to 1
     */
    public double stroke(double partialTick) {
        double stroke = start + step * partialTick;
        return stroke > 1.0 ? stroke - 1.0 : stroke;
    }

    /**
     * Returns the angle of a wiper arm.
     *
     * @param stroke the place in the stroke, 0 to 1
     * @param sweepDegrees the angle between the two ends of the way; its sign is the direction
     * @return degrees from the place at rest
     */
    public static double angle(double stroke, double sweepDegrees) {
        return sweepDegrees * wayOut(stroke);
    }

    /**
     * Returns the angle of the truck's blade on the joint at the end of its arm, so that the blade
     * stays on the glass. It is 0 at both ends of the way and largest near the middle, on the way
     * out and on the way back.
     *
     * @param stroke the place in the stroke, 0 to 1
     * @return degrees, 0 to 34; the blade tips to the side to which its arm swings
     */
    public static double bladeTip(double stroke) {
        double way = Math.pow(wayOut(stroke), BLADE_TIP_CURVE);
        return BLADE_TIP_DEGREES * Math.sin(Math.PI * way);
    }

    /** Returns the share of the way over the glass, 0 at rest and 1 at the far end. */
    private static double wayOut(double stroke) {
        return 0.5 - 0.5 * Math.cos(2.0 * Math.PI * stroke);
    }
}
