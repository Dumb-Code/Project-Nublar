package net.dumbcode.projectnublar.client.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class LoopPitchTest {
    private static final float TOLERANCE = 1e-6F;

    @Test
    void noLoadIs0Point95HalfLoadIs1AndFullLoadIs1Point05() {
        assertEquals(0.95F, LoopPitch.target(-1, 80), TOLERANCE);
        assertEquals(0.95F, LoopPitch.target(0, 80), TOLERANCE);
        assertEquals(0.975F, LoopPitch.target(20, 80), TOLERANCE);
        assertEquals(1.0F, LoopPitch.target(40, 80), TOLERANCE);
        assertEquals(1.05F, LoopPitch.target(80, 80), TOLERANCE);
    }

    @Test
    void aLoadAboveTheSupplyIs1Point05() {
        assertEquals(1.05F, LoopPitch.target(120, 80), TOLERANCE);
    }

    @Test
    void noSupplyIs0Point95() {
        assertEquals(0.95F, LoopPitch.target(40, 0), TOLERANCE);
        assertEquals(0.95F, LoopPitch.target(0, 0), TOLERANCE);
    }

    @Test
    void theStepIsAtMost0Point01UpAndDown() {
        float rising = 0.95F;
        float falling = 1.05F;
        for (int tick = 1; tick <= 10; tick++) {
            float nextUp = LoopPitch.step(rising, 1.05F);
            float nextDown = LoopPitch.step(falling, 0.95F);
            assertTrue(nextUp - rising <= 0.01F);
            assertTrue(falling - nextDown <= 0.01F);
            rising = nextUp;
            falling = nextDown;
            assertEquals(0.95F + tick * 0.01F, rising, TOLERANCE);
            assertEquals(1.05F - tick * 0.01F, falling, TOLERANCE);
        }
        assertEquals(1.05F, LoopPitch.step(rising, 1.05F));
        assertEquals(0.95F, LoopPitch.step(falling, 0.95F));
        assertEquals(1.005F, LoopPitch.step(1.0F, 1.005F));
        assertEquals(0.995F, LoopPitch.step(1.0F, 0.995F));
        assertEquals(1.0F, LoopPitch.step(1.0F, 1.0F));
    }
}
