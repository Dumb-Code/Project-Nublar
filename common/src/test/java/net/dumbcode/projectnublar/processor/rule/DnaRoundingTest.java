package net.dumbcode.projectnublar.processor.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class DnaRoundingTest {
    private static final double TOLERANCE = 1e-9;

    @Test
    void noneKeepsTheValue() {
        assertEquals(0.345, DnaRounding.NONE.apply(0.345), TOLERANCE);
        assertEquals(0.5175, DnaRounding.NONE.apply(0.5175), TOLERANCE);
    }

    @Test
    void halfGoesToTheNearestHalfPercent() {
        assertEquals(0.085, DnaRounding.HALF.apply(0.0862), TOLERANCE);
        assertEquals(0.09, DnaRounding.HALF.apply(0.0875), TOLERANCE);
    }

    @Test
    void wholeGoesToTheNearestPercentHalfUp() {
        assertEquals(0.35, DnaRounding.WHOLE.apply(0.345), TOLERANCE);
        assertEquals(0.34, DnaRounding.WHOLE.apply(0.344), TOLERANCE);
    }
}
