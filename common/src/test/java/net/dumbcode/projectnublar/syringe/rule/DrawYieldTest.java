package net.dumbcode.projectnublar.syringe.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Random;
import org.junit.jupiter.api.Test;

class DrawYieldTest {
    private static final double TOLERANCE = 1.0E-9;

    @Test
    void theYieldRangeIsZeroToOneHundredPercent() {
        assertEquals(0.00, DrawYield.fraction(0.0), TOLERANCE);
        assertEquals(0.00, DrawYield.fraction(0.004), TOLERANCE);
        assertEquals(0.01, DrawYield.fraction(0.005), TOLERANCE);
        assertEquals(0.50, DrawYield.fraction(0.5), TOLERANCE);
        assertEquals(0.99, DrawYield.fraction(0.994), TOLERANCE);
        assertEquals(1.00, DrawYield.fraction(0.995), TOLERANCE);
        assertEquals(1.00, DrawYield.fraction(Math.nextDown(1.0)), TOLERANCE);

        var random = new Random(0);
        for (int i = 0; i < 10_000; i++) {
            double fraction = DrawYield.fraction(random.nextDouble());
            assertTrue(fraction >= 0.0 && fraction <= 1.0);
            double percent = fraction * 100;
            assertEquals(Math.rint(percent), percent, TOLERANCE);
        }
    }
}
