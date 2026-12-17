package net.dumbcode.projectnublar.api.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.TradeOffPairs.Direction;
import net.dumbcode.projectnublar.api.dinosaur.TradeOffPairs.TradeOff;
import net.dumbcode.projectnublar.api.dinosaur.TradeOffPairs.Weight;
import net.dumbcode.projectnublar.api.gene.Genes;
import net.dumbcode.projectnublar.config.RiskCoefficients;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * {@link TradeOffPairs}: the six gains of the backlog and what each costs, the weight of a cost,
 * and the rule that only a gain pays a cost.
 */
class TradeOffPairsTest {
    private static final RiskCoefficients DEFAULTS = RiskCoefficients.DEFAULTS;
    private static final double TOLERANCE = 1e-9;

    /** The trade-off strength of one edit and no donor: 20 % + 5 %. */
    private static final double ONE_EDIT = 0.25;

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @Test
    void theSixGainsHaveTheBacklogCosts() {
        List<TradeOff> expected =
                List.of(
                        row("speed", "energy", Direction.LOWERS),
                        row("strength", "stomach_capacity", Direction.RAISES),
                        row("size", "speed", Direction.LOWERS),
                        row("size", "stomach_capacity", Direction.RAISES),
                        row("defense", "speed", Direction.LOWERS),
                        row("health", "health_regen", Direction.LOWERS),
                        row("intelligence", "fertility", Direction.LOWERS),
                        new TradeOff(
                                Genes.byName("intelligence"),
                                Genes.byName("stress_tolerance"),
                                Direction.LOWERS,
                                Weight.INTELLIGENCE_STRESS));

        assertEquals(expected, TradeOffPairs.ALL);
        Set<Genes.Gene> gains = new LinkedHashSet<>();
        for (TradeOff tradeOff : TradeOffPairs.ALL) {
            gains.add(tradeOff.gain());
        }
        assertEquals(6, gains.size());
    }

    /** Speed costs the stamina maximum, and no gain costs health any more (D869). */
    @Test
    void speedCostsEnergy() {
        List<TradeOff> costs = costsOf("speed");

        assertEquals(1, costs.size(), costs::toString);
        assertEquals(Genes.byName("energy"), costs.getFirst().cost());
        assertEquals(-5.0, costs.getFirst().cost(20, ONE_EDIT, DEFAULTS), TOLERANCE);
        for (TradeOff tradeOff : TradeOffPairs.ALL) {
            assertNotEquals(Genes.byName("health"), tradeOff.cost(), tradeOff.toString());
        }
    }

    /** +20 % intelligence costs 5 % fertility and 2.5 % stress tolerance (D867). */
    @Test
    void intelligenceCostsStressToleranceByItsWeight() {
        List<TradeOff> costs = costsOf("intelligence");

        assertEquals(2, costs.size(), costs::toString);
        assertEquals(-5.0, costs.get(0).cost(20, ONE_EDIT, DEFAULTS), TOLERANCE);
        assertEquals(-2.5, costs.get(1).cost(20, ONE_EDIT, DEFAULTS), TOLERANCE);
        // The weight is the config value, and it changes no other cost.
        RiskCoefficients fifth = stressWeight(0.2);
        assertEquals(-5.0, costs.get(0).cost(20, ONE_EDIT, fifth), TOLERANCE);
        assertEquals(-1.0, costs.get(1).cost(20, ONE_EDIT, fifth), TOLERANCE);
    }

    @Test
    void theTableCannotBeChanged() {
        TradeOff extra = row("speed", "energy", Direction.LOWERS);

        assertThrows(UnsupportedOperationException.class, () -> TradeOffPairs.ALL.add(extra));
    }

    @Test
    void onlyAGainHasACost() {
        TradeOff lowers = row("speed", "energy", Direction.LOWERS);
        TradeOff raises = row("strength", "stomach_capacity", Direction.RAISES);

        assertEquals(-15.0, lowers.cost(30, 0.5, DEFAULTS), TOLERANCE);
        assertEquals(15.0, raises.cost(30, 0.5, DEFAULTS), TOLERANCE);
        assertEquals(0.0, lowers.cost(-30, 0.5, DEFAULTS), TOLERANCE);
        assertEquals(0.0, raises.cost(0, 0.5, DEFAULTS), TOLERANCE);
    }

    @Test
    void aNanOrInfiniteGainIsRefused() {
        TradeOff lowers = row("speed", "energy", Direction.LOWERS);

        assertThrows(IllegalArgumentException.class, () -> lowers.cost(Double.NaN, 0.5, DEFAULTS));
        assertThrows(
                IllegalArgumentException.class,
                () -> lowers.cost(Double.POSITIVE_INFINITY, 0.5, DEFAULTS));
        assertThrows(
                IllegalArgumentException.class,
                () -> lowers.cost(Double.NEGATIVE_INFINITY, 0.5, DEFAULTS));
    }

    @Test
    void aStrengthOutsideZeroToOneIsRefused() {
        TradeOff raises = row("strength", "stomach_capacity", Direction.RAISES);

        assertThrows(IllegalArgumentException.class, () -> raises.cost(30, -0.1, DEFAULTS));
        assertThrows(IllegalArgumentException.class, () -> raises.cost(30, 1.1, DEFAULTS));
        assertThrows(IllegalArgumentException.class, () -> raises.cost(30, Double.NaN, DEFAULTS));
    }

    private static TradeOff row(String gain, String cost, Direction direction) {
        return new TradeOff(Genes.byName(gain), Genes.byName(cost), direction, Weight.FULL);
    }

    /** The rows of one gain, in the order of the table. */
    private static List<TradeOff> costsOf(String gain) {
        return TradeOffPairs.ALL.stream()
                .filter(tradeOff -> tradeOff.gain().equals(Genes.byName(gain)))
                .toList();
    }

    /** The default risk numbers with another weight of the stress tolerance cost. */
    private static RiskCoefficients stressWeight(double weight) {
        RiskCoefficients d = DEFAULTS;
        return new RiskCoefficients(
                d.failurePerShareSquared(),
                d.failurePerEdit(),
                d.abnormalPerShareSquared(),
                d.abnormalPerEdit(),
                d.tradeOffBase(),
                d.tradeOffPerShareSquared(),
                d.tradeOffPerEdit(),
                d.stressThreshold(),
                d.lonerGroupMax(),
                d.aggressionPercent(),
                d.lowRiskShareFactor(),
                weight);
    }
}
