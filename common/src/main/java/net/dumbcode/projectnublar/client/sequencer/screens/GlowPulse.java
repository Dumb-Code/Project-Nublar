package net.dumbcode.projectnublar.client.sequencer.screens;

import net.dumbcode.projectnublar.gui.motion.Easing;

/** Brightness of the working Sequencer and the shared work fade for its pulse and run ring. */
public final class GlowPulse {
    /** D517 period in seconds. */
    private static final double PULSE = 2;

    /** D518 guess from the Fossil Processor's dimmest glow. */
    private static final double PULSE_LOW = .6;

    /** D518 mock-up guess in seconds for the pulse and ring to come or go. */
    private static final double VALUE = .3;

    private GlowPulse() {
        throw new AssertionError("No instances");
    }

    /**
     * Returns the glow brightness at the pulse clock's time, weighted by the visible work share.
     */
    public static double brightness(double seconds, double workShare) {
        double wave = (1 - Math.cos(Math.TAU * seconds / PULSE)) / 2;
        return 1 - workShare * (1 - PULSE_LOW) * wave;
    }

    /** Returns the pulse and ring share, starting from the share visible at the last work edge. */
    public static double workShare(double atEdge, boolean working, double secondsSinceEdge) {
        double target = working ? 1 : 0;
        return atEdge + (target - atEdge) * Easing.STANDARD.apply(secondsSinceEdge / VALUE);
    }
}
