package net.dumbcode.projectnublar.processor.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class ProcessorGlowTest {
    private static final float TOLERANCE = 1e-6F;

    @Test
    void workingGlowCompletesOneCycleInFortyTicks() {
        assertEquals(0.8F, ProcessorGlow.brightness(true, 0, 0), TOLERANCE);
        assertEquals(1.0F, ProcessorGlow.brightness(true, 10, 0), TOLERANCE);
        assertEquals(0.8F, ProcessorGlow.brightness(true, 20, 0), TOLERANCE);
        assertEquals(0.6F, ProcessorGlow.brightness(true, 30, 0), TOLERANCE);
        assertEquals(0.8F, ProcessorGlow.brightness(true, 40, 0), TOLERANCE);
    }

    @Test
    void partialTicksAdvanceThePulseEvenInAnOldWorld() {
        float expected = (float) (0.8 + 0.2 * Math.sin(Math.TAU * 0.5 / 40));
        long wholeCycles = 40L * Integer.MAX_VALUE;
        assertEquals(expected, ProcessorGlow.brightness(true, wholeCycles, 0.5F), TOLERANCE);
    }

    @Test
    void idleGlowStaysAtFullBrightness() {
        assertEquals(1.0F, ProcessorGlow.brightness(false, 30, 0.5F), TOLERANCE);
    }
}
