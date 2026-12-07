package net.dumbcode.projectnublar.processor.rule;

/** Brightness of the powered Processor's lights. */
public final class ProcessorGlow {
    private static final int PERIOD_TICKS = 40;
    private static final double MIDPOINT = 0.8;
    private static final double AMPLITUDE = 0.2;

    private ProcessorGlow() {
        throw new AssertionError("No instances");
    }

    /** Returns full brightness at idle or a two-second pulse between 60% and 100% during work. */
    public static float brightness(boolean working, long gameTime, float partialTick) {
        if (!working) {
            return 1.0F;
        }
        double ticks = (gameTime % PERIOD_TICKS) + (double) partialTick;
        return (float) (MIDPOINT + AMPLITUDE * Math.sin(Math.TAU * ticks / PERIOD_TICKS));
    }
}
