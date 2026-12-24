package net.dumbcode.projectnublar.api.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import java.util.Objects;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.gene.GeneData;
import net.dumbcode.projectnublar.api.gene.GeneTable;
import net.dumbcode.projectnublar.api.gene.Genes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * {@link EffectStamp}: what a stat rebuild read. An equal stamp means no rebuild; a new genome, a
 * reload of the data or of the config, a growth step or a size mode makes another stamp.
 */
class EffectStampTest {
    private static final Genes.Gene SPEED = Objects.requireNonNull(Genes.byName("speed"));
    private static final GeneData BEE = new GeneData(Map.of(SPEED, 30.0), Map.of());
    private static final int GENERATION = 3;
    private static final double ADULT = 1;
    private static final int RULE_LOADS = 5;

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
    void anEqualStampMeansNoRebuild() {
        GeneTable table = beeTable();
        DinoData genome = editedGenome();

        EffectStamp first = new EffectStamp(GENERATION, table, genome, ADULT, RULE_LOADS, true);
        EffectStamp second =
                new EffectStamp(GENERATION, table, genome.copy(), ADULT, RULE_LOADS, true);

        assertEquals(first, second);
        assertEquals(first.hashCode(), second.hashCode());
    }

    @Test
    void aNewGenomeAReloadOrAGrowthStepChangesTheStamp() {
        GeneTable table = beeTable();
        DinoData genome = editedGenome();
        EffectStamp stamp = new EffectStamp(GENERATION, table, genome, ADULT, RULE_LOADS, true);

        DinoData edited = genome.copy();
        edited.setGeneValue(SPEED, 20);
        assertNotEquals(stamp, new EffectStamp(GENERATION, table, edited, ADULT, RULE_LOADS, true));
        assertNotEquals(
                stamp, new EffectStamp(GENERATION + 1, table, genome, ADULT, RULE_LOADS, true));
        assertNotEquals(
                stamp, new EffectStamp(GENERATION, beeTable(), genome, ADULT, RULE_LOADS, true));
        assertNotEquals(stamp, new EffectStamp(GENERATION, table, genome, 0.999, RULE_LOADS, true));
        assertNotEquals(
                stamp, new EffectStamp(GENERATION, table, genome, ADULT, RULE_LOADS, false));
        assertNotEquals(
                stamp, new EffectStamp(GENERATION, table, genome, ADULT, RULE_LOADS + 1, true));
    }

    /** The test of each growth pass: it compares no genome, and only the rules count. */
    @Test
    void theRulesOfAStampAreItsReloadsItsGenesAndItsSizeMode() {
        GeneTable table = beeTable();
        EffectStamp stamp =
                new EffectStamp(GENERATION, table, editedGenome(), ADULT, RULE_LOADS, true);

        assertTrue(stamp.hasRules(GENERATION, RULE_LOADS, true));
        assertTrue(stamp.withGrowthFraction(0.5).hasRules(GENERATION, RULE_LOADS, true));
        assertFalse(stamp.hasRules(GENERATION + 1, RULE_LOADS, true));
        assertFalse(stamp.hasRules(GENERATION, RULE_LOADS + 1, true));
        assertFalse(stamp.hasRules(GENERATION, RULE_LOADS, false));
        beeTable();
        assertFalse(stamp.hasRules(GENERATION, RULE_LOADS, true));
    }

    @Test
    void aGrowthStepKeepsTheRestOfTheStamp() {
        GeneTable table = beeTable();
        EffectStamp stamp =
                new EffectStamp(GENERATION, table, editedGenome(), 0.25, RULE_LOADS, true);

        assertEquals(
                new EffectStamp(GENERATION, table, editedGenome(), 0.5, RULE_LOADS, true),
                stamp.withGrowthFraction(0.5));
    }

    @Test
    void theStampKeepsItsOwnCopyOfTheGenome() {
        GeneTable table = beeTable();
        DinoData genome = editedGenome();
        EffectStamp stamp = new EffectStamp(GENERATION, table, genome, ADULT, RULE_LOADS, true);

        genome.setGeneValue(SPEED, 5);
        stamp.genome().setGeneValue(SPEED, 5);

        assertEquals(
                new EffectStamp(GENERATION, table, editedGenome(), ADULT, RULE_LOADS, true), stamp);
    }

    @Test
    void anEmptyGeneTableIsNotLoaded() {
        GeneTable.publishLoaded(Map.of());
        assertFalse(
                EffectStamp.of(GENERATION, editedGenome(), ADULT, RULE_LOADS, true).genesLoaded());

        GeneTable.publishLoaded(Map.of(EntityTypes.BEE, BEE));
        EffectStamp stamp = EffectStamp.of(GENERATION, editedGenome(), ADULT, RULE_LOADS, true);
        assertTrue(stamp.genesLoaded());
        assertEquals(GeneTable.current(), stamp.genes());
    }

    @Test
    void aSyncedGeneTableOutdatesTheStamp() {
        GeneTable.publishLoaded(Map.of(EntityTypes.BEE, BEE));
        EffectStamp stamp = EffectStamp.of(GENERATION, editedGenome(), ADULT, RULE_LOADS, true);
        assertTrue(stamp.hasCurrentGenes());

        // A dedicated server sends its gene data again after a /reload.
        GeneTable.acceptSynced(Map.of(EntityTypes.BEE, BEE));
        assertFalse(stamp.hasCurrentGenes());
        assertTrue(EffectStamp.currentGenesLoaded());

        GeneTable.acceptSynced(Map.of());
        assertFalse(EffectStamp.currentGenesLoaded());
    }

    private static GeneTable beeTable() {
        GeneTable.publishLoaded(Map.of(EntityTypes.BEE, BEE));
        return GeneTable.loaded();
    }

    private static DinoData editedGenome() {
        DinoData genome = new DinoData();
        genome.setGeneValue(SPEED, 30);
        return genome;
    }
}
