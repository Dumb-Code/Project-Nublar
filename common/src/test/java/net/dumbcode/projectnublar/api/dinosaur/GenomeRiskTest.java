package net.dumbcode.projectnublar.api.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.function.Predicate;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.gene.Genes;
import net.dumbcode.projectnublar.config.RiskCoefficients;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * {@link GenomeRisk}: the failure chance, the abnormal behaviour chance and the trade-off strength
 * from the donor share and the edit count, with the default risk numbers. Chicken and parrot DNA
 * counts at half its share (D868). A unit test has no bound entity tags, so a test of that names
 * the two animals; {@code GenomeGameTests} reads the tag.
 */
class GenomeRiskTest {
    private static final RiskCoefficients DEFAULTS = RiskCoefficients.DEFAULTS;
    private static final double TOLERANCE = 1e-9;
    private static final int MAX_SHARE = 100;
    private static final int MAX_EDITS = 10;

    /** Names the animals only when it runs: the bootstrap comes after this class loads. */
    private static final Predicate<EntityType<?>> LOW_RISK =
            type -> type == EntityTypes.CHICKEN || type == EntityTypes.PARROT;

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

    @Test
    void halfAChickenCountsAsAQuarter() {
        Risk risk = GenomeRisk.evaluate(mix(EntityTypes.CHICKEN, 50), DEFAULTS, LOW_RISK);

        // s = 0.5.
        assertEquals(0.0625, risk.failureChance(), TOLERANCE);
        assertEquals(0.025, risk.abnormalChance(), TOLERANCE);
        assertEquals(0.35, risk.tradeOffStrength(), TOLERANCE);
        assertEquals(risk, GenomeRisk.evaluate(mix(EntityTypes.PARROT, 50), DEFAULTS, LOW_RISK));
    }

    @Test
    void halfAWolfCountsInFull() {
        Risk risk = GenomeRisk.evaluate(mix(EntityTypes.WOLF, 50), DEFAULTS, LOW_RISK);

        // s = 1.
        assertEquals(0.25, risk.failureChance(), TOLERANCE);
        assertEquals(0.10, risk.abnormalChance(), TOLERANCE);
        assertEquals(0.80, risk.tradeOffStrength(), TOLERANCE);
    }

    @Test
    void aChickenBesideAWolfCountsAtHalfAndTheWolfInFull() {
        DinoData genome = mix(EntityTypes.WOLF, 25);
        genome.addEntity(new DinoData.EntityInfo(EntityTypes.CHICKEN, null), 25);

        // s = 0.75.
        assertEquals(37.5, GenomeRisk.riskSharePercent(genome, LOW_RISK, 0.5), TOLERANCE);
        assertEquals(
                GenomeRisk.evaluate(37.5, 0, DEFAULTS),
                GenomeRisk.evaluate(genome, DEFAULTS, LOW_RISK));
    }

    /** A genome of the legacy Edit page holds its base species among the donors (decision 8). */
    @Test
    void theBaseSpeciesInTheDonorMapCountsNothing() {
        DinoData genome = mix(EntityTypes.CHICKEN, 25);
        genome.addEntity(new DinoData.EntityInfo(EntityTypes.PIG, null), 50);

        // s = 0.25.
        assertEquals(12.5, GenomeRisk.riskSharePercent(genome, LOW_RISK, 0.5), TOLERANCE);
        assertEquals(
                GenomeRisk.evaluate(12.5, 0, DEFAULTS),
                GenomeRisk.evaluate(genome, DEFAULTS, LOW_RISK));
        genome.setBaseDino(EntityTypes.CHICKEN);
        assertEquals(50, GenomeRisk.riskSharePercent(genome, LOW_RISK, 0.5), TOLERANCE);
    }

    @Test
    void theLowRiskFactorComesFromTheCoefficients() {
        DinoData genome = mix(EntityTypes.CHICKEN, 50);

        assertEquals(
                GenomeRisk.evaluate(50, 0, DEFAULTS),
                GenomeRisk.evaluate(genome, lowRiskFactor(1), LOW_RISK));
        assertEquals(
                GenomeRisk.evaluate(0, 0, DEFAULTS),
                GenomeRisk.evaluate(genome, lowRiskFactor(0), LOW_RISK));
    }

    /** A pig with one donor, and no edit. */
    private static DinoData mix(EntityType<?> donor, double share) {
        DinoData genome = new DinoData();
        genome.setBaseDino(EntityTypes.PIG);
        genome.setBasePercentage(100 - share);
        genome.addEntity(new DinoData.EntityInfo(donor, null), share);
        return genome;
    }

    /** The default risk numbers with another factor of a low-risk donor. */
    private static RiskCoefficients lowRiskFactor(double factor) {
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
                factor,
                d.intelligenceStressWeight());
    }
}
