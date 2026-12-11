package net.dumbcode.projectnublar.processor.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class FilterBoostTest {
    private static final double TOLERANCE = 1e-9;

    @Test
    void aNewIronFilterGives1Point15() {
        assertEquals(1.15, FilterBoost.multiplier(0.15), TOLERANCE);
    }

    @Test
    void diamondOverIronIsAbout1Point09() {
        assertEquals(
                1.25 / 1.15,
                FilterBoost.multiplier(0.25) / FilterBoost.multiplier(0.15),
                TOLERANCE);
    }

    /**
     * D556: a pristine neck bone (30 %) on an iron filter gives 35 % on each of the filter's 150
     * runs, and the 150th run breaks the filter. Before D556 the second run gave 34 %.
     */
    @Test
    void everyRunOfAnIronFilterGivesTheSamePercentAndTheLastRunBreaksIt() {
        int durability = 150;
        int runsUsed = 0;
        boolean broken = false;
        while (!broken) {
            assertEquals(
                    0.35,
                    DnaRounding.WHOLE.apply(0.30 * FilterBoost.multiplier(0.15)),
                    TOLERANCE,
                    "run " + (runsUsed + 1));
            broken = FilterBoost.isLastRun(runsUsed, durability);
            runsUsed++;
        }
        assertEquals(durability, runsUsed);
    }

    /** A small amber yield rounds to 0 %; the tube still holds 1 %, in every rounding. */
    @Test
    void aTubeHoldsAtLeastOnePercent() {
        assertEquals(0.01, FilterBoost.tubeYield(0.001, 0.15, DnaRounding.WHOLE), TOLERANCE);
        assertEquals(0.01, FilterBoost.tubeYield(0.001, 0.15, DnaRounding.HALF), TOLERANCE);
        assertEquals(0.01, FilterBoost.tubeYield(0.001, 0.15, DnaRounding.NONE), TOLERANCE);
        assertEquals(0.01, FilterBoost.tubeYield(0.0, 0.15, DnaRounding.WHOLE), TOLERANCE);
    }

    @Test
    void aTubeHoldsTheRoundedBoostedYieldUpToTheWholeGenome() {
        assertEquals(0.35, FilterBoost.tubeYield(0.30, 0.15, DnaRounding.WHOLE), TOLERANCE);
        assertEquals(0.345, FilterBoost.tubeYield(0.30, 0.15, DnaRounding.NONE), TOLERANCE);
        assertEquals(1.0, FilterBoost.tubeYield(0.95, 0.25, DnaRounding.WHOLE), TOLERANCE);
    }

    @Test
    void aFilterAtOrPastALoweredLimitHasOneLastRun() {
        assertFalse(FilterBoost.isLastRun(148, 150));
        assertTrue(FilterBoost.isLastRun(149, 150));
        assertTrue(FilterBoost.isLastRun(151, 150));
        assertTrue(FilterBoost.isLastRun(0, 1));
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
        assertEquals(iron, base * FilterBoost.multiplier(0.15), TOLERANCE);
        assertEquals(gold, base * FilterBoost.multiplier(0.20), TOLERANCE);
        assertEquals(diamond, base * FilterBoost.multiplier(0.25), TOLERANCE);
    }
}
