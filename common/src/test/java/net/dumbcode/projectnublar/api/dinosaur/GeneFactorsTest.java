package net.dumbcode.projectnublar.api.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.gene.GeneData;
import net.dumbcode.projectnublar.api.gene.GeneTable;
import net.dumbcode.projectnublar.api.gene.Genes;
import net.dumbcode.projectnublar.config.EditGates;
import net.dumbcode.projectnublar.config.RiskCoefficients;
import net.minecraft.world.entity.EntityType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * {@link GeneFactors}: the cached factor of each gene, {@code (1 + gene % ÷ 100)} times the rolled
 * variation, which the animal's stats and readers take, and the two percents that its behaviour
 * takes.
 */
class GeneFactorsTest {
    private static final double TOLERANCE = 1e-9;

    private static final Genes.Gene HEALTH = gene("health");
    private static final Genes.Gene SPEED = gene("speed");
    private static final Genes.Gene SIZE = gene("size");
    private static final Genes.Gene COLOUR = gene("color");
    private static final Genes.Gene JUMP = gene("jump");
    private static final Genes.Gene ENERGY = gene("energy");
    private static final Genes.Gene AGGRESSION = gene("aggression");
    private static final Genes.Gene INTELLIGENCE = gene("intelligence");
    private static final Genes.Gene STRESS_TOLERANCE = gene("stress_tolerance");

    private Map<EntityType<?>, GeneData> loadedBefore = Map.of();

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @BeforeEach
    void keepTheLoadedAnimals() {
        this.loadedBefore = GeneTable.loaded().animals();
    }

    @AfterEach
    void putTheLoadedAnimalsBack() {
        GeneTable.publishLoaded(this.loadedBefore);
    }

    @Test
    void aFactorIsOnePlusThePercentTimesTheVariation() {
        DinoData genome = new DinoData().withVariation(statFactors(Map.of(SPEED, 1.05), 1));
        genome.setGeneValue(SPEED, 30);

        assertEquals(1.3 * 1.05, factorsOf(genome).factor(SPEED), TOLERANCE);
    }

    @Test
    void theSizeFactorTakesTheRolledSize() {
        // A size entry among the stat factors is not the size roll.
        DinoData genome = new DinoData().withVariation(statFactors(Map.of(SIZE, 2.0), 1.08));
        genome.setGeneValue(SIZE, 20);

        assertEquals(1.2 * 1.08, factorsOf(genome).factor(SIZE), TOLERANCE);
    }

    @Test
    void aTradeOffReachesThePairedFactor() {
        DinoData genome = new DinoData();
        genome.setGeneValue(SPEED, 30);

        GeneFactors factors = factorsOf(genome);
        assertEquals(0.925, factors.factor(ENERGY), TOLERANCE);
        assertEquals(1, factors.factor(HEALTH), TOLERANCE);
    }

    @Test
    void aGeneWithNoValueHasFactorOne() {
        GeneFactors factors = factorsOf(new DinoData());

        assertEquals(1, factors.factor(HEALTH), TOLERANCE);
        assertEquals(1, factors.factor(COLOUR), TOLERANCE);
        assertEquals(1, GeneFactors.NEUTRAL.factor(SPEED), TOLERANCE);
    }

    @Test
    void aBaseThatTakesNoDonorJumpHasAJumpFactorOfOne() {
        // A Tyrannosaurus with a +30 jump edit and a rolled jump factor: no jump (D575).
        DinoData genome = new DinoData().withVariation(statFactors(Map.of(JUMP, 1.05), 1));
        genome.setGeneValue(JUMP, 30);
        GeneTable.publishLoaded(Map.of());

        assertEquals(1.3 * 1.05, factorsOf(genome, false).factor(JUMP), TOLERANCE);
        assertEquals(1, factorsOf(genome, true).factor(JUMP), TOLERANCE);
    }

    @Test
    void aFactorNeverFallsBelowZero() {
        assertEquals(0, GeneFactors.factorOf(-150, 1), TOLERANCE);
        assertEquals(0.5 * 0.9, GeneFactors.factorOf(-50, 0.9), TOLERANCE);
    }

    @Test
    void theSizeFactorNeverFallsBelowAQuarter() {
        // A legal 40 % rabbit and 40 % cat mix gives -108 % size; a factor of 0 drew no animal.
        DinoData genome = new DinoData().withVariation(statFactors(Map.of(), 0.92));
        genome.setGeneValue(SIZE, -108);

        assertEquals(GeneFactors.MIN_SIZE_FACTOR, factorsOf(genome).factor(SIZE), TOLERANCE);
        assertEquals(0.25, GeneFactors.MIN_SIZE_FACTOR, TOLERANCE);
    }

    @Test
    void aSizeAboveTheFloorKeepsItsFactor() {
        DinoData genome = new DinoData();
        genome.setGeneValue(SIZE, -70);

        assertEquals(0.3, factorsOf(genome).factor(SIZE), TOLERANCE);
    }

    @Test
    void onlyTheSizeHasTheFloor() {
        DinoData genome = new DinoData();
        genome.setGeneValue(SPEED, -108);

        assertEquals(0, factorsOf(genome).factor(SPEED), TOLERANCE);
    }

    @Test
    void thePercentHasNoVariation() {
        DinoData genome =
                new DinoData().withVariation(statFactors(Map.of(AGGRESSION, 1.08, JUMP, 0.92), 1));
        genome.setGeneValue(AGGRESSION, 30);
        genome.setGeneValue(JUMP, 20);

        GeneFactors factors = factorsOf(genome);
        assertEquals(1.3 * 1.08, factors.factor(AGGRESSION), TOLERANCE);
        assertEquals(30, factors.percent(AGGRESSION), TOLERANCE);
        assertEquals(30, factors.huntPercent(AGGRESSION), TOLERANCE);
        assertEquals(20, factors.percent(JUMP), TOLERANCE);
        assertEquals(20, factors.jumpPercent(), TOLERANCE);
    }

    @Test
    void neutralHasThePercentZero() {
        assertEquals(0, GeneFactors.NEUTRAL.percent(AGGRESSION), TOLERANCE);
        assertEquals(0, GeneFactors.NEUTRAL.huntPercent(AGGRESSION), TOLERANCE);
    }

    @Test
    void aRandomPartOf20WithNoEditGivesAPercentOf20AndAHuntPercentOfZero() {
        GeneFactors factors =
                factorsOf(new DinoData().withVariation(randomGenes(Map.of(AGGRESSION, 20.0))));

        assertEquals(20, factors.percent(AGGRESSION), TOLERANCE);
        assertEquals(0, factors.huntPercent(AGGRESSION), TOLERANCE);
    }

    /**
     * No trade-off costs aggression or intelligence today, so this looks at the stress tolerance in
     * the values that the hunt percents come from.
     */
    @Test
    void aTradeOffThatARandomGainCausedIsNotInTheHuntPercent() {
        DinoData genome = new DinoData().withVariation(randomGenes(Map.of(INTELLIGENCE, 20.0)));
        assertEquals(-2, factorsOf(genome).percent(STRESS_TOLERANCE), TOLERANCE);
        assertEquals(0, withoutRandomParts(genome).percent(STRESS_TOLERANCE), TOLERANCE);

        // With an edit, only the cost of the edit stays: 30 of the 50 points that cost.
        genome.setGeneValue(INTELLIGENCE, 30);
        double cost = factorsOf(genome).percent(STRESS_TOLERANCE);
        assertEquals(
                cost * 30 / 50, withoutRandomParts(genome).percent(STRESS_TOLERANCE), TOLERANCE);
    }

    @Test
    void anEditOf30IsInBoth() {
        DinoData genome = new DinoData().withVariation(randomGenes(Map.of(INTELLIGENCE, 20.0)));
        genome.setGeneValue(INTELLIGENCE, 30);

        GeneFactors factors = factorsOf(genome);
        assertEquals(50, factors.percent(INTELLIGENCE), TOLERANCE);
        assertEquals(30, factors.huntPercent(INTELLIGENCE), TOLERANCE);
    }

    private static Genes.Gene gene(String name) {
        return Objects.requireNonNull(Genes.byName(name), name);
    }

    private static CloneVariation statFactors(Map<Genes.Gene, Double> factors, double size) {
        return new CloneVariation(
                factors, size, Optional.empty(), RiskBehaviour.NONE, Map.of(), Map.of());
    }

    private static CloneVariation randomGenes(Map<Genes.Gene, Double> percents) {
        return new CloneVariation(
                Map.of(), 1, Optional.empty(), RiskBehaviour.NONE, percents, Map.of());
    }

    private static GeneValues withoutRandomParts(DinoData genome) {
        return GeneFactors.withoutRandomParts(
                genome, GeneTable.loaded(), false, EditGates.DEFAULTS, RiskCoefficients.DEFAULTS);
    }

    private static GeneFactors factorsOf(DinoData genome) {
        GeneTable.publishLoaded(Map.of());
        return GeneFactors.of(
                genome, GeneTable.loaded(), EditGates.DEFAULTS, RiskCoefficients.DEFAULTS);
    }

    private static GeneFactors factorsOf(DinoData genome, boolean noDonorJump) {
        return GeneFactors.of(
                genome,
                GeneTable.loaded(),
                noDonorJump,
                EditGates.DEFAULTS,
                RiskCoefficients.DEFAULTS);
    }
}
