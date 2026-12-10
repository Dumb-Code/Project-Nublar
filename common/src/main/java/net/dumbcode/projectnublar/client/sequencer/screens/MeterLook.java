package net.dumbcode.projectnublar.client.sequencer.screens;

import net.dumbcode.projectnublar.gui.motion.Easing;

/** Pixel and transition rules for a meter, with its last visible fill held on a power cut. */
public final class MeterLook {
    /** Monitor bar length in texture pixels. */
    public static final int MONITOR_PIXELS = 13;

    /** D518 guess for the light period in seconds. */
    private static final double WAVE = 1;

    /** D518 guess for the full-meter hold in seconds. */
    private static final double DONE_HOLD = .4;

    /** D518 guess in seconds for a drain or monitor job change. */
    private static final double DRAIN = .5;

    /** Gaussian light centre path and width, in fractions of the meter (maker's shine formula). */
    private static final double WAVE_START = -.4;

    private static final double WAVE_TRAVEL = 1.8;
    private static final double WAVE_WIDTH = .16;

    private static final int GAP = 1;
    private static final int STOP = 1;
    private static final int MONITOR_LOW_PIXELS = 2;
    private static final int SMALL_LOW_PIXELS = 1;

    private double visibleFill;

    /** Returns the visible fraction of pixel i, counted from the base of the meter. */
    public static double fillCoverage(int i, int length, double value) {
        return coverage(i, 0, value * length);
    }

    static double coverage(int pixel, double start, double end) {
        return Math.max(0, Math.min(pixel + 1, end) - Math.max(pixel, start));
    }

    /** Returns the track coverage after the growing gap and before the final stop mark. */
    public static double monitorTrackCoverage(int pixel, double value) {
        double fill = value * MONITOR_PIXELS;
        return coverage(pixel, fill + Math.min(fill, GAP), MONITOR_PIXELS - STOP);
    }

    /** Returns the part of the final stop mark still visible above the fill. */
    public static double monitorStopCoverage(int pixel, double value) {
        return coverage(
                pixel, Math.max(MONITOR_PIXELS - STOP, value * MONITOR_PIXELS), MONITOR_PIXELS);
    }

    /** Returns the base ink of a monitor pixel counting from the left. */
    public static int monitorInk(int pixel) {
        return pixel < MONITOR_LOW_PIXELS ? ScreenColours.LOW : ScreenColours.HIGH;
    }

    /** Returns the base ink of a small meter pixel counting from the bottom. */
    public static int smallInk(int pixel) {
        return pixel < SMALL_LOW_PIXELS ? ScreenColours.LOW : ScreenColours.HIGH;
    }

    /** Returns the travelling light share at a fractional position along a running meter. */
    public static double shine(double position, double runShare, double seconds) {
        double centre = WAVE_START + WAVE_TRAVEL * ((seconds / WAVE) % 1);
        double offset = (position - centre) / WAVE_WIDTH;
        return runShare * Math.exp(-offset * offset);
    }

    /** Returns the fill still visible after a completed job's hold and drain. */
    public static double completedFill(double secondsSinceDone) {
        return 1 - Easing.STANDARD.apply((secondsSinceDone - DONE_HOLD) / DRAIN);
    }

    /** Returns the monitor fill while moving from the previous job to the current job's value. */
    public static double switchJob(double from, double target, double secondsSinceSwitch) {
        return from + (target - from) * Easing.STANDARD.apply(secondsSinceSwitch / DRAIN);
    }

    /**
     * Returns the fill for this frame, freezing the last visible value throughout turn-off. Use one
     * instance per meter on the render thread and a settled age for a loaded powered machine.
     */
    public double displayedFill(boolean powered, double secondsSinceFlip, double target) {
        if (powered) {
            visibleFill = target * ScreenSqueeze.meterShare(secondsSinceFlip);
        }
        return visibleFill;
    }
}
