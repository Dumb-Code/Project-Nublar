package net.dumbcode.projectnublar.processor.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class FilterBoostTest {
    private static final double TOLERANCE = 1e-9;

    @Test
    void aNewIronFilterGives1Point15() {
        assertEquals(
                1.15,
                FilterBoost.multiplier(0.15, FilterBoost.remainingFraction(0, 150)),
                TOLERANCE);
    }

    @Test
    void aWornIronFilterGives1Point0375() {
        assertEquals(
                1.0375,
                FilterBoost.multiplier(0.15, FilterBoost.remainingFraction(150, 150)),
                TOLERANCE);
    }

    @Test
    void aWornDiamondFilterGives1Point0625() {
        assertEquals(
                1.0625,
                FilterBoost.multiplier(0.25, FilterBoost.remainingFraction(500, 500)),
                TOLERANCE);
    }

    @Test
    void diamondOverIronIsAbout1Point09() {
        assertEquals(
                1.25 / 1.15,
                FilterBoost.multiplier(0.25, 1.0) / FilterBoost.multiplier(0.15, 1.0),
                TOLERANCE);
    }

    @Test
    void aFilterWithNoDurabilityNeverWears() {
        assertEquals(1.0, FilterBoost.remainingFraction(150, 0), TOLERANCE);
        assertEquals(1.0, FilterBoost.remainingFraction(150, -1), TOLERANCE);
    }

    @Test
    void wearScalesWithRunsUsed() {
        assertEquals(0.5, FilterBoost.remainingFraction(75, 150), TOLERANCE);
        assertEquals(1.0 + 0.15 * 0.625, FilterBoost.multiplier(0.15, 0.5), TOLERANCE);
    }

    @Test
    void theSpecTableHolds() {
        assertYields(0.05, 0.0575, 0.06, 0.0625);
        // The spec displays 8.6% and 9.4%. Extraction keeps the exact formula yields.
        assertYields(0.075, 0.08625, 0.09, 0.09375);
        assertYields(0.10, 0.115, 0.12, 0.125);
        assertYields(0.30, 0.345, 0.36, 0.375);
    }

    private static void assertYields(double base, double iron, double gold, double diamond) {
        assertEquals(iron, base * FilterBoost.multiplier(0.15, 1.0), TOLERANCE);
        assertEquals(gold, base * FilterBoost.multiplier(0.20, 1.0), TOLERANCE);
        assertEquals(diamond, base * FilterBoost.multiplier(0.25, 1.0), TOLERANCE);
    }
}
