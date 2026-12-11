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
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * {@link GeneValues}: a gene's percent is what the donors give plus the edit, then the trade-offs
 * of the five pairs, each cost taken from a gain before any cost applies.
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
    void aSpeedGainLowersHealthByTheTradeOffStrength() {
        DinoData genome = new DinoData();
        genome.setGeneValue(SPEED, 30);

        // One edit, no donor: trade-off strength 20 % + 5 % = 25 %.
        GeneValues values = valuesOf(genome);
        assertEquals(30, values.percent(SPEED), TOLERANCE);
        assertEquals(-7.5, values.percent(HEALTH), TOLERANCE);
    }

    @Test
    void aLossPaysNoTradeOff() {
        DinoData genome = new DinoData();
        genome.setGeneValue(SPEED, -30);

        GeneValues values = valuesOf(genome);
        assertEquals(-30, values.percent(SPEED), TOLERANCE);
        assertEquals(0, values.percent(HEALTH), TOLERANCE);
        assertTrue(values.parts(HEALTH).isEmpty());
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
        DinoData speedOnly = new DinoData();
        speedOnly.setGeneValue(SPEED, 30);
        GeneValues lowered = valuesOf(speedOnly);
        assertEquals(-7.5, lowered.percent(HEALTH), TOLERANCE);
        assertEquals(0, lowered.percent(HEALTH_REGEN), TOLERANCE);

        DinoData both = new DinoData();
        both.setGeneValue(SPEED, 30);
        both.setGeneValue(HEALTH, 10);
        // Two edits: trade-off strength 30 %. Regen pays for the health gain of 10, not of 1.
        GeneValues values = valuesOf(both);
        assertEquals(1, values.percent(HEALTH), TOLERANCE);
        assertEquals(-3, values.percent(HEALTH_REGEN), TOLERANCE);
    }

    @Test
    void thePartsNameEachDonorTheEditAndEachTradeOff() {
        DinoData genome = withDonor(EntityTypes.TURTLE, 50);
        genome.setGeneValue(HEALTH, 10);
        genome.setGeneValue(SPEED, 30);

        // Share 50 (s = 1) and two edits: trade-off strength 20 + 60 + 10 = 90 %.
        GeneValues values = valuesOf(genome);
        List<GeneValues.Part> parts = values.parts(HEALTH);
        assertEquals(3, parts.size(), parts::toString);
        GeneValues.DonorPart donor = assertInstanceOf(GeneValues.DonorPart.class, parts.get(0));
        assertEquals(EntityTypes.TURTLE, donor.donor());
        assertEquals(40, donor.percent(), TOLERANCE);
        assertEquals(
                10, assertInstanceOf(GeneValues.EditPart.class, parts.get(1)).percent(), TOLERANCE);
        GeneValues.TradeOffPart cost =
                assertInstanceOf(GeneValues.TradeOffPart.class, parts.get(2));
        assertEquals(SPEED, cost.gain());
        assertEquals(-27, cost.percent(), TOLERANCE);
        assertEquals(23, values.percent(HEALTH), TOLERANCE);
    }

    @Test
    void aRolledRandomGenePercentCountsAsADonorPart() {
        DinoData genome = new DinoData().withVariation(randomGenes(Map.of(SPEED, 12.0)));

        // No edit and no donor share: trade-off strength 20 %.
        GeneValues values = valuesOf(genome);
        assertEquals(List.of(new GeneValues.RandomPart(12)), values.parts(SPEED));
        assertEquals(12, values.percent(SPEED), TOLERANCE);
        assertEquals(-2.4, values.percent(HEALTH), TOLERANCE);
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
