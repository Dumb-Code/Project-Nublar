package net.dumbcode.projectnublar.client.sequencer.screens;

import net.dumbcode.projectnublar.gui.motion.Easing;
import net.dumbcode.projectnublar.sequencer.rule.ScreenTimes;

/** Geometry, light and meter load of a Sequencer power edge, sampled in seconds since the flip. */
public final class ScreenSqueeze {
    /** D518 guess in seconds for the picture to close to a line. */
    private static final double CLOSE = .35;

    /** D518 guess for the age at which narrowing begins, in seconds. */
    private static final double NARROW_AT = .25;

    /** D518 guess for the time from line to dot, in seconds. */
    private static final double NARROW = .35;

    /** D518 guess for the age at which the dot starts to fade, in seconds. */
    private static final double DOT_AT = .5;

    /** D518 guess in seconds for the dot to fade to black. */
    private static final double DOT = seconds(ScreenTimes.TURN_OFF) - DOT_AT;

    /** D518 guess in seconds for the dot to widen to a line. */
    private static final double WIDEN = .35;

    /** D518 guess for the age at which the line starts to open, in seconds. */
    private static final double OPEN_AT = .25;

    /** D518 mock-up guess for the dot to reach full brightness, in seconds. */
    private static final double DOT_LIGHT = .1;

    /** D518 guess in seconds for the entire power-up. */
    private static final double TURN_ON = seconds(ScreenTimes.POWER_UP);

    /** D518 guess in seconds for the line to open to the whole picture. */
    private static final double OPEN = TURN_ON - OPEN_AT;

    /** D518 guess in seconds for the meters to load their held progress. */
    private static final double LOAD = seconds(ScreenTimes.METER_LOAD);

    private ScreenSqueeze() {
        throw new AssertionError("No instances");
    }

    private static double seconds(int ticks) {
        return (double) ticks / ScreenTimes.TICKS_PER_SECOND;
    }

    /** Returns the height share, zero at a single pixel high and one at the whole picture. */
    public static double height(boolean powered, double age) {
        return powered
                ? Easing.STANDARD.apply((age - OPEN_AT) / OPEN)
                : 1 - Easing.STANDARD.apply(age / CLOSE);
    }

    /** Returns the width share, zero at a single pixel wide and one at the whole line. */
    public static double width(boolean powered, double age) {
        return powered
                ? Easing.STANDARD.apply(age / WIDEN)
                : 1 - Easing.STANDARD.apply((age - NARROW_AT) / NARROW);
    }

    /** Returns the dot brightness as it fades to black or lights up again. */
    public static double light(boolean powered, double age) {
        return powered
                ? Easing.STANDARD.apply(age / DOT_LIGHT)
                : 1 - Easing.STANDARD.apply((age - DOT_AT) / DOT);
    }

    /**
     * Returns the meter share after power returns, starting empty until the picture is fully open.
     */
    public static double meterShare(double secondsSincePowerUp) {
        return Easing.STANDARD.apply((secondsSincePowerUp - TURN_ON) / LOAD);
    }
}
