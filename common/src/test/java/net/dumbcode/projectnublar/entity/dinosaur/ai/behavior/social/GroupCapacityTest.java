package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.CloneVariation;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.GeneFactors;
import net.dumbcode.projectnublar.api.dinosaur.Morph;
import net.dumbcode.projectnublar.api.dinosaur.RiskBehaviour;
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
 * The capacity of a group that {@code JoinGroup} starts ({@link GroupManager#capacity}): the
 * species {@code group_size_max} times the founder's herd or pack size factor, which takes the
 * rolled variation too. {@code JoinGroup} itself does not load in a unit test: SmartBrainLib's
 * behaviour base class needs the game's access transformer.
 */
class GroupCapacityTest {
    private static final Genes.Gene HERD_SIZE = gene("herd_size");
    private static final Genes.Gene PACK_SIZE = gene("pack_size");

    /** The Gallimimus {@code group_size_max}. */
    private static final int GALLIMIMUS_MAX = 20;

    /** The Tyrannosaurus {@code group_size_max}. */
    private static final int TYRANNOSAURUS_MAX = 2;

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
    void aHerdSizeEditAndItsRollSetTheCapacity() {
        // 20 × 1.5 × 1.08 = 32.4. The gene value alone (the reader before Task 7) gives 30.
        DinoData genome = new DinoData().withVariation(statFactors(Map.of(HERD_SIZE, 1.08)));
        genome.setGeneValue(HERD_SIZE, 50);

        assertEquals(32, capacity(GALLIMIMUS_MAX, factorsOf(genome), false));
    }

    @Test
    void aCarnivoreReadsThePackSizeAndAHerbivoreTheHerdSize() {
        DinoData genome = new DinoData();
        genome.setGeneValue(PACK_SIZE, -30);
        genome.setGeneValue(HERD_SIZE, 50);
        GeneFactors factors = factorsOf(genome);

        // 2 × 0.7 = 1.4: a capacity of 1, which starts no pack (the reader before Task 7 gave 2).
        assertEquals(1, capacity(TYRANNOSAURUS_MAX, factors, true));
        assertEquals(3, capacity(TYRANNOSAURUS_MAX, factors, false));
    }

    /** The capacity from the founder's factors, as {@code JoinGroup} reads them. */
    private static int capacity(int groupSizeMax, GeneFactors factors, boolean carnivore) {
        return GroupManager.capacity(
                groupSizeMax, factors.factor(HERD_SIZE), factors.factor(PACK_SIZE), carnivore);
    }

    private static Genes.Gene gene(String name) {
        return Objects.requireNonNull(Genes.byName(name), name);
    }

    private static CloneVariation statFactors(Map<Genes.Gene, Double> factors) {
        return new CloneVariation(
                factors, 1, Morph.NONE, Optional.empty(), RiskBehaviour.NONE, Map.of());
    }

    private static GeneFactors factorsOf(DinoData genome) {
        GeneTable.publishLoaded(Map.of());
        return GeneFactors.of(
                genome, GeneTable.loaded(), EditGates.DEFAULTS, RiskCoefficients.DEFAULTS);
    }
}
