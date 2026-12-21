package net.dumbcode.projectnublar.api.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.gene.GeneData;
import net.dumbcode.projectnublar.api.gene.GeneTable;
import net.dumbcode.projectnublar.api.gene.Genes;
import net.dumbcode.projectnublar.config.EditGates;
import net.dumbcode.projectnublar.config.RiskCoefficients;
import net.dumbcode.projectnublar.registry.GeneInit;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * {@link GeneValues}: a gene's percent is what the donors give plus the edit, then the trade-offs
 * of {@link TradeOffPairs}, each cost taken from a gain before any cost applies. Only the genome's
 * own parts cost: a donor, a roll and an edit.
 */
class GeneValuesTest {
    private static final double TOLERANCE = 1e-9;

    private static final Genes.Gene HEALTH = gene("health");
    private static final Genes.Gene HEALTH_REGEN = gene("health_regen");
    private static final Genes.Gene SPEED = gene("speed");
    private static final Genes.Gene SIZE = gene("size");
    private static final Genes.Gene STOMACH = gene("stomach_capacity");
    private static final Genes.Gene IMMUNITY = gene("immunity");
    private static final Genes.Gene JUMP = gene("jump");
    private static final Genes.Gene ENERGY = gene("energy");
    private static final Genes.Gene DEFENSE = gene("defense");
    private static final Genes.Gene INTELLIGENCE = gene("intelligence");
    private static final Genes.Gene FERTILITY = gene("fertility");
    private static final Genes.Gene STRESS_TOLERANCE = gene("stress_tolerance");

    private static final GeneData TURTLE =
            new GeneData(Map.of(IMMUNITY, 50.0, HEALTH, 40.0), Map.of());
    private static final GeneData FROG = new GeneData(Map.of(JUMP, 43.0), Map.of());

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
    void anEditAddsToTheDonorValue() {
        DinoData genome = withDonor(EntityTypes.TURTLE, 50);
        genome.setGeneValue(IMMUNITY, 18);

        assertEquals(68, valuesOf(genome).percent(IMMUNITY), TOLERANCE);
    }

    @Test
    void aSpeedGainLowersEnergyByTheTradeOffStrengthAndKeepsHealth() {
        DinoData genome = new DinoData();
        genome.setGeneValue(SPEED, 20);

        // One edit, no donor: trade-off strength 20 % + 5 % = 25 %.
        GeneValues values = valuesOf(genome);
        assertEquals(20, values.percent(SPEED), TOLERANCE);
        assertEquals(-5, values.percent(ENERGY), TOLERANCE);
        assertEquals(0, values.percent(HEALTH), TOLERANCE);
        assertTrue(values.parts(HEALTH).isEmpty());
    }

    @Test
    void intelligenceCostsFertilityInFullAndComposureAtHalf() {
        DinoData genome = new DinoData();
        genome.setGeneValue(INTELLIGENCE, 20);

        // One edit, no donor: trade-off strength 25 %. Composure is the stress tolerance (D867).
        GeneValues values = valuesOf(genome);
        assertEquals(20, values.percent(INTELLIGENCE), TOLERANCE);
        assertEquals(-5, values.percent(FERTILITY), TOLERANCE);
        assertEquals(-2.5, values.percent(STRESS_TOLERANCE), TOLERANCE);
    }

    /**
     * The Velociraptor is clever by its species record, which is no part of its genome, so its
     * intelligence costs nothing. A unit test has no dinosaur of the mod: the horse stands in, with
     * an intelligence of its own in the gene data.
     */
    @Test
    void anUneditedVelociraptorHasNoEggOrStressCost() {
        DinoData unedited = new DinoData();
        unedited.setBaseDino(EntityTypes.HORSE);
        unedited.setBasePercentage(100);
        GeneData clever = new GeneData(Map.of(INTELLIGENCE, 75.0), Map.of());

        GeneValues values = valuesOf(unedited, tableOf(Map.of(EntityTypes.HORSE, clever)), false);

        assertTrue(values.parts(INTELLIGENCE).isEmpty());
        assertTrue(values.parts(FERTILITY).isEmpty());
        assertTrue(values.parts(STRESS_TOLERANCE).isEmpty());
        assertEquals(0, values.percent(FERTILITY), TOLERANCE);
        assertEquals(0, values.percent(STRESS_TOLERANCE), TOLERANCE);
    }

    @Test
    void aDonorARollAndAnEditEachCost() {
        GeneData clever = new GeneData(Map.of(INTELLIGENCE, 20.0), Map.of());
        GeneTable table = tableOf(Map.of(EntityTypes.WOLF, clever));
        CloneVariation roll = randomGenes(Map.of(INTELLIGENCE, 10.0));
        DinoData donor = withDonor(EntityTypes.WOLF, 50);
        DinoData rolled = new DinoData().withVariation(roll);
        DinoData edited = new DinoData();
        edited.setGeneValue(INTELLIGENCE, 5);
        DinoData all = donor.withVariation(roll);
        all.setGeneValue(INTELLIGENCE, 5);

        // Trade-off strength: 80 % at s = 1, 20 % with nothing, 25 % with an edit, 85 % with all.
        assertIntelligenceCost(valuesOf(donor, table, false), 0.80 * 20);
        assertIntelligenceCost(valuesOf(rolled, table, false), 0.20 * 10);
        assertIntelligenceCost(valuesOf(edited, table, false), 0.25 * 5);
        assertIntelligenceCost(valuesOf(all, table, false), 0.85 * (20 + 10 + 5));
    }

    /**
     * A named variant's gene is a gain like an edit and pays its trade-off, but the pick is no
     * edit: with no edit and no donor the trade-off strength stays at 20 %, where an edit of the
     * same value makes it 25 % (D800).
     */
    @Test
    void aNamedVariantGeneIsNoEditForTheTradeOffStrength() {
        Phenotype pick =
                new Phenotype(
                        Optional.empty(),
                        Optional.of("alpha"),
                        Optional.empty(),
                        Map.of(INTELLIGENCE, 20.0));
        LookChoices look = new LookChoices(pick, Optional.empty(), Optional.empty(), List.of());
        DinoData picked = new DinoData().withLookChoices(look);
        DinoData edited = new DinoData();
        edited.setGeneValue(INTELLIGENCE, 20);

        GeneValues values = valuesOf(picked);
        assertEquals(0, picked.editCount());
        assertEquals(
                List.of(new GeneValues.NamedVariantPart("alpha", 20)), values.parts(INTELLIGENCE));
        assertEquals(20, values.percent(INTELLIGENCE), TOLERANCE);
        assertIntelligenceCost(values, 0.20 * 20);
        assertIntelligenceCost(valuesOf(edited), 0.25 * 20);
    }

    private static void assertIntelligenceCost(GeneValues values, double cost) {
        assertEquals(-cost, values.percent(FERTILITY), TOLERANCE);
        assertEquals(-cost / 2, values.percent(STRESS_TOLERANCE), TOLERANCE);
    }

    @Test
    void aGenomeWithNoGainKeepsItsValues() {
        GeneData chicken = new GeneData(Map.of(INTELLIGENCE, -50.0), Map.of());
        DinoData genome = withDonor(EntityTypes.CHICKEN, 50);
        genome.setGeneValue(SPEED, -30);

        GeneValues values = valuesOf(genome, tableOf(Map.of(EntityTypes.CHICKEN, chicken)), false);

        for (Genes.Gene gene : GeneInit.getList()) {
            if (gene.equals(INTELLIGENCE)) {
                assertEquals(-50, values.percent(gene), TOLERANCE);
            } else if (gene.equals(SPEED)) {
                assertEquals(-30, values.percent(gene), TOLERANCE);
            } else {
                assertTrue(values.parts(gene).isEmpty(), () -> gene.name() + " has a part");
            }
        }
    }

    /** Chicken DNA counts at half in the risk only: what it gives a gene reads its full share. */
    @Test
    void aChickenDonorGivesItsFullGeneEffect() {
        GeneData chicken = new GeneData(Map.of(INTELLIGENCE, -50.0), Map.of());
        DinoData genome = withDonor(EntityTypes.CHICKEN, 50);

        GeneValues values = valuesOf(genome, tableOf(Map.of(EntityTypes.CHICKEN, chicken)), false);

        assertEquals(
                25,
                GenomeRisk.riskSharePercent(genome, type -> type == EntityTypes.CHICKEN, 0.5),
                TOLERANCE);
        assertEquals(50, genome.donorSharePercent(), TOLERANCE);
        assertEquals(
                List.of(new GeneValues.DonorPart(EntityTypes.CHICKEN, -50)),
                values.parts(INTELLIGENCE));
    }

    @Test
    void aLossPaysNoTradeOff() {
        DinoData genome = new DinoData();
        genome.setGeneValue(SPEED, -30);

        GeneValues values = valuesOf(genome);
        assertEquals(-30, values.percent(SPEED), TOLERANCE);
        assertEquals(0, values.percent(ENERGY), TOLERANCE);
        assertTrue(values.parts(ENERGY).isEmpty());
    }

    @Test
    void sizeUpLowersSpeedAndRaisesHunger() {
        DinoData genome = new DinoData();
        genome.setGeneValue(SIZE, 20);

        GeneValues values = valuesOf(genome);
        assertEquals(-5, values.percent(SPEED), TOLERANCE);
        assertEquals(5, values.percent(STOMACH), TOLERANCE);
    }

    @Test
    void aCostNeverFeedsAnotherCost() {
        DinoData defenseOnly = new DinoData();
        defenseOnly.setGeneValue(DEFENSE, 30);
        GeneValues lowered = valuesOf(defenseOnly);
        assertEquals(-7.5, lowered.percent(SPEED), TOLERANCE);
        assertEquals(0, lowered.percent(ENERGY), TOLERANCE);

        DinoData both = new DinoData();
        both.setGeneValue(DEFENSE, 30);
        both.setGeneValue(SPEED, 10);
        // Two edits: trade-off strength 30 %. Energy pays for the speed gain of 10, not of 1.
        GeneValues values = valuesOf(both);
        assertEquals(1, values.percent(SPEED), TOLERANCE);
        assertEquals(-3, values.percent(ENERGY), TOLERANCE);
    }

    @Test
    void aHealthGainLowersHealthRegen() {
        DinoData genome = new DinoData();
        genome.setGeneValue(HEALTH, 20);

        assertEquals(-5, valuesOf(genome).percent(HEALTH_REGEN), TOLERANCE);
    }

    @Test
    void thePartsNameEachDonorTheEditAndEachTradeOff() {
        GeneData fast = new GeneData(Map.of(SPEED, 40.0), Map.of());
        DinoData genome = withDonor(EntityTypes.HORSE, 50);
        genome.setGeneValue(SPEED, 10);
        genome.setGeneValue(DEFENSE, 30);

        // Share 50 (s = 1) and two edits: trade-off strength 20 + 60 + 10 = 90 %.
        GeneValues values = valuesOf(genome, tableOf(Map.of(EntityTypes.HORSE, fast)), false);
        List<GeneValues.Part> parts = values.parts(SPEED);
        assertEquals(3, parts.size(), parts::toString);
        GeneValues.DonorPart donor = assertInstanceOf(GeneValues.DonorPart.class, parts.get(0));
        assertEquals(EntityTypes.HORSE, donor.donor());
        assertEquals(40, donor.percent(), TOLERANCE);
        assertEquals(
                10, assertInstanceOf(GeneValues.EditPart.class, parts.get(1)).percent(), TOLERANCE);
        GeneValues.TradeOffPart cost =
                assertInstanceOf(GeneValues.TradeOffPart.class, parts.get(2));
        assertEquals(DEFENSE, cost.gain());
        assertEquals(-27, cost.percent(), TOLERANCE);
        assertEquals(23, values.percent(SPEED), TOLERANCE);
    }

    @Test
    void aRolledRandomGenePercentCountsAsADonorPart() {
        DinoData genome = new DinoData().withVariation(randomGenes(Map.of(SPEED, 12.0)));

        // No edit and no donor share: trade-off strength 20 %.
        GeneValues values = valuesOf(genome);
        assertEquals(List.of(new GeneValues.RandomPart(12)), values.parts(SPEED));
        assertEquals(12, values.percent(SPEED), TOLERANCE);
        assertEquals(-2.4, values.percent(ENERGY), TOLERANCE);
    }

    @Test
    void aBaseThatTakesNoDonorJumpTakesNoJumpFromADonorOrARoll() {
        DinoData genome =
                withDonor(EntityTypes.FROG, 50).withVariation(randomGenes(Map.of(JUMP, 10.0)));
        GeneTable table = tableOf(Map.of(EntityTypes.FROG, FROG));

        assertEquals(53, valuesOf(genome, table, false).percent(JUMP), TOLERANCE);
        assertEquals(0, valuesOf(genome, table, true).percent(JUMP), TOLERANCE);
    }

    @Test
    void aBaseThatTakesNoDonorJumpTakesNoJumpFromAnEdit() {
        // A Tyrannosaurus with a +30 jump edit shows 0 % jump and no part (D575).
        DinoData genome = new DinoData();
        genome.setGeneValue(JUMP, 30);
        GeneTable table = tableOf(Map.of());

        assertEquals(30, valuesOf(genome, table, false).percent(JUMP), TOLERANCE);
        GeneValues values = valuesOf(genome, table, true);
        assertEquals(0, values.percent(JUMP), TOLERANCE);
        assertTrue(values.parts(JUMP).isEmpty());
    }

    @Test
    void theBaseSpeciesInTheDonorMapIsNoDonor() {
        // A genome of the legacy Edit page holds its base species among the donors (decision 8).
        DinoData genome = withDonor(EntityTypes.TURTLE, 50);
        genome.setBaseDino(EntityTypes.TURTLE);

        assertEquals(0, valuesOf(genome).percent(IMMUNITY), TOLERANCE);
    }

    @Test
    void theDonorPartsComeByShareThenById() {
        // Six donors, so that the hash order of the genome's map cannot pass by chance.
        DinoData genome = new DinoData();
        genome.addEntity(new DinoData.EntityInfo(EntityTypes.TURTLE, null), 10);
        genome.addEntity(new DinoData.EntityInfo(EntityTypes.SHEEP, null), 20);
        genome.addEntity(new DinoData.EntityInfo(EntityTypes.CHICKEN, null), 5);
        genome.addEntity(new DinoData.EntityInfo(EntityTypes.COW, null), 20);
        genome.addEntity(new DinoData.EntityInfo(EntityTypes.PIG, null), 30);
        genome.addEntity(new DinoData.EntityInfo(EntityTypes.BEE, null), 10);
        GeneData health = new GeneData(Map.of(HEALTH, 10.0), Map.of());
        GeneTable table =
                tableOf(
                        Map.of(
                                EntityTypes.TURTLE,
                                health,
                                EntityTypes.SHEEP,
                                health,
                                EntityTypes.CHICKEN,
                                health,
                                EntityTypes.COW,
                                health,
                                EntityTypes.PIG,
                                health,
                                EntityTypes.BEE,
                                health));

        // The largest share first; at an equal share, by entity id: cow before sheep, bee before
        // turtle.
        List<EntityType<?>> order = new ArrayList<>();
        for (GeneValues.Part part : valuesOf(genome, table, false).parts(HEALTH)) {
            order.add(assertInstanceOf(GeneValues.DonorPart.class, part).donor());
        }
        assertEquals(
                List.of(
                        EntityTypes.PIG,
                        EntityTypes.COW,
                        EntityTypes.SHEEP,
                        EntityTypes.BEE,
                        EntityTypes.TURTLE,
                        EntityTypes.CHICKEN),
                order);
    }

    private static Genes.Gene gene(String name) {
        return Objects.requireNonNull(Genes.byName(name), name);
    }

    private static DinoData withDonor(EntityType<?> donor, double share) {
        DinoData genome = new DinoData();
        genome.setBasePercentage(100 - share);
        genome.addEntity(new DinoData.EntityInfo(donor, null), share);
        return genome;
    }

    private static CloneVariation randomGenes(Map<Genes.Gene, Double> percents) {
        return new CloneVariation(
                Map.of(), 1, Morph.NONE, Optional.empty(), RiskBehaviour.NONE, percents, Map.of());
    }

    private static GeneTable tableOf(Map<EntityType<?>, GeneData> animals) {
        GeneTable.publishLoaded(animals);
        return GeneTable.loaded();
    }

    private static GeneValues valuesOf(DinoData genome) {
        return valuesOf(genome, tableOf(Map.of(EntityTypes.TURTLE, TURTLE)), false);
    }

    private static GeneValues valuesOf(DinoData genome, GeneTable table, boolean noDonorJump) {
        return GeneValues.of(
                genome, table, noDonorJump, EditGates.DEFAULTS, RiskCoefficients.DEFAULTS);
    }
}
