package net.dumbcode.projectnublar.api.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.gene.Genes;
import net.dumbcode.projectnublar.config.RiskCoefficients;
import net.minecraft.world.entity.EntityTypes;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * {@link GenomeRisk}: the failure chance, the abnormal behaviour chance and the trade-off strength
 * from the donor share and the edit count, with the default risk numbers.
 */
class GenomeRiskTest {
    private static final RiskCoefficients DEFAULTS = RiskCoefficients.DEFAULTS;
    private static final double TOLERANCE = 1e-9;
    private static final int MAX_SHARE = 100;
    private static final int MAX_EDITS = 10;

    /** The genome case names an entity type, which needs vanilla's registries. */
    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @Test
    void aFortyPercentBeeDonorWithNoEditsGivesSixteenSixAndFiftyEight() {
        Risk risk = GenomeRisk.evaluate(40, 0, DEFAULTS);

        assertEquals(0.16, risk.failureChance(), TOLERANCE);
        assertEquals(0.064, risk.abnormalChance(), TOLERANCE);
        assertEquals(0.584, risk.tradeOffStrength(), TOLERANCE);
        assertEquals(16, Math.round(risk.failureChance() * 100));
        assertEquals(6, Math.round(risk.abnormalChance() * 100));
        assertEquals(58, Math.round(risk.tradeOffStrength() * 100));
    }

    @Test
    void riskRisesAndNeverFalls() {
        for (int share = 0; share <= MAX_SHARE; share++) {
            for (int edits = 0; edits <= MAX_EDITS; edits++) {
                Risk here = GenomeRisk.evaluate(share, edits, DEFAULTS);
                if (share < MAX_SHARE) {
                    assertNoValueFalls(here, GenomeRisk.evaluate(share + 1, edits, DEFAULTS));
                }
                if (edits < MAX_EDITS) {
                    assertNoValueFalls(here, GenomeRisk.evaluate(share, edits + 1, DEFAULTS));
                }
            }
        }
    }

    private static void assertNoValueFalls(Risk before, Risk after) {
        assertTrue(after.failureChance() >= before.failureChance(), () -> before + " to " + after);
        assertTrue(
                after.abnormalChance() >= before.abnormalChance(), () -> before + " to " + after);
        assertTrue(
                after.tradeOffStrength() >= before.tradeOffStrength(),
                () -> before + " to " + after);
    }

    @Test
    void eachEditAddsTwoOneAndFivePoints() {
        Risk three = GenomeRisk.evaluate(20, 3, DEFAULTS);
        Risk four = GenomeRisk.evaluate(20, 4, DEFAULTS);

        assertEquals(0.02, four.failureChance() - three.failureChance(), TOLERANCE);
        assertEquals(0.01, four.abnormalChance() - three.abnormalChance(), TOLERANCE);
        assertEquals(0.05, four.tradeOffStrength() - three.tradeOffStrength(), TOLERANCE);
    }

    @Test
    void everyValueStopsAtOneHundredPercent() {
        Risk risk = GenomeRisk.evaluate(MAX_SHARE, 60, DEFAULTS);

        assertEquals(1.0, risk.failureChance(), TOLERANCE);
        assertEquals(1.0, risk.abnormalChance(), TOLERANCE);
        assertEquals(1.0, risk.tradeOffStrength(), TOLERANCE);
        assertEquals(1.0, GenomeRisk.evaluate(50, 6, DEFAULTS).tradeOffStrength(), TOLERANCE);
    }

    @Test
    void noDonorAndNoEditGivesNoFailureChance() {
        Risk risk = GenomeRisk.evaluate(0, 0, DEFAULTS);

        assertEquals(0.0, risk.failureChance(), TOLERANCE);
        assertEquals(0.0, risk.abnormalChance(), TOLERANCE);
        assertEquals(0.20, risk.tradeOffStrength(), TOLERANCE);
    }

    @Test
    void theNumbersComeFromTheCoefficients() {
        RiskCoefficients custom = new RiskCoefficients(50, 4, 20, 2, 10, 30, 7, -20, 1, 30);

        Risk risk = GenomeRisk.evaluate(25, 2, custom);

        assertEquals(0.205, risk.failureChance(), TOLERANCE);
        assertEquals(0.09, risk.abnormalChance(), TOLERANCE);
        assertEquals(0.315, risk.tradeOffStrength(), TOLERANCE);
    }

    @Test
    void aNegativeOrNonFiniteShareOrANegativeEditCountIsRefused() {
        assertThrows(IllegalArgumentException.class, () -> GenomeRisk.evaluate(-1, 0, DEFAULTS));
        assertThrows(
                IllegalArgumentException.class, () -> GenomeRisk.evaluate(Double.NaN, 0, DEFAULTS));
        assertThrows(
                IllegalArgumentException.class,
                () -> GenomeRisk.evaluate(Double.POSITIVE_INFINITY, 0, DEFAULTS));
        assertThrows(IllegalArgumentException.class, () -> GenomeRisk.evaluate(10, -1, DEFAULTS));
        assertThrows(NullPointerException.class, () -> GenomeRisk.evaluate(10, 0, null));
    }

    @Test
    void aRiskValueOutsideZeroToOneIsRefused() {
        assertThrows(IllegalArgumentException.class, () -> new Risk(1.5, 0, 0));
        assertThrows(IllegalArgumentException.class, () -> new Risk(0, -0.1, 0));
        assertThrows(IllegalArgumentException.class, () -> new Risk(0, 0, Double.NaN));
    }

    @Test
    void aGenomeGivesTheRiskOfItsDonorShareAndEditCount() {
        DinoData genome = new DinoData();
        genome.setBaseDino(EntityTypes.PIG);
        genome.setBasePercentage(60);
        genome.addEntity(new DinoData.EntityInfo(EntityTypes.BEE, null), 40);
        genome.setGeneValue(Genes.byName("speed"), 10);
        genome.setGeneValue(Genes.byName("health"), 5);

        assertEquals(GenomeRisk.evaluate(40, 2, DEFAULTS), GenomeRisk.evaluate(genome, DEFAULTS));
    }
}
