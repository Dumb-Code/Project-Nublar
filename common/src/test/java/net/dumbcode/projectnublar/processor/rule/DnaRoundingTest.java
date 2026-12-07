package net.dumbcode.projectnublar.processor.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.dumbcode.projectnublar.api.fossil.FossilYield;
import net.dumbcode.projectnublar.config.NublarConfig;
import org.junit.jupiter.api.Test;

class DnaRoundingTest {
    private static final double TOLERANCE = 1e-9;

    @Test
    void commonFossilWithFreshIronFilterRoundsToTwelvePercent() {
        double yield = freshIronYield("common");
        assertEquals(yield, DnaRounding.NONE.apply(yield));
        assertEquals(0.12, DnaRounding.WHOLE.apply(yield));
    }

    @Test
    void fragmentedFossilWithFreshIronFilterRoundsToSixPercent() {
        double yield = freshIronYield("fragmented");
        assertEquals(yield, DnaRounding.NONE.apply(yield));
        assertEquals(0.06, DnaRounding.HALF.apply(yield));
    }

    private static double freshIronYield(String quality) {
        double base =
                FossilYield.fraction(
                        NublarConfig.getQuality(quality).yieldPercent(),
                        false,
                        NublarConfig.specialPieceYieldMultiplier());
        return base
                * FilterBoost.multiplier(
                        NublarConfig.processorFilterBoost(1),
                        FilterBoost.remainingFraction(
                                0, NublarConfig.processorFilterDurability(1)));
    }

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
