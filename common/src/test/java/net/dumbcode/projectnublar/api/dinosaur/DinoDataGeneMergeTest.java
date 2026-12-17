package net.dumbcode.projectnublar.api.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Map;
import java.util.Objects;
import java.util.Set;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.gene.Genes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * A genome saved by 0.0.33 with the gene names that D889 merged: the edits under {@code genes} and
 * the rolled factors under {@code variation.statFactors} load under the genes of today. Each of the
 * two maps has its own load code, so each test checks both.
 */
class DinoDataGeneMergeTest {
    private static final double TOLERANCE = 1e-9;
    private static final String GENES = "genes";
    private static final String VARIATION = "variation";
    private static final String STAT_FACTORS = "statFactors";

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    /** The saved order of the two old names does not matter: the value farther from 0 stays. */
    @Test
    void aGenomeSavedWithHerdAndPackSizeLoadsAsSocialInBothMaps() {
        assertBothMaps(Map.of("social", 20.0), load(Map.of("herd_size", 20.0, "pack_size", 5.0)));
        assertBothMaps(Map.of("social", 20.0), load(Map.of("herd_size", 5.0, "pack_size", 20.0)));
    }

    @Test
    void equalAndOppositeOldValuesGiveTheLargerOne() {
        assertBothMaps(Map.of("social", 25.0), load(Map.of("herd_size", 25.0, "pack_size", -25.0)));
        assertBothMaps(Map.of("social", 25.0), load(Map.of("herd_size", -25.0, "pack_size", 25.0)));
    }

    @Test
    void aGenomeSavedWithEggClutchLoadsAsFertilityInBothMaps() {
        assertBothMaps(Map.of("fertility", 12.0), load(Map.of("egg_clutch", 12.0)));
        assertBothMaps(
                Map.of("fertility", 30.0), load(Map.of("egg_clutch", 12.0, "fertility", 30.0)));
        assertBothMaps(
                Map.of("fertility", -30.0), load(Map.of("egg_clutch", -30.0, "fertility", 12.0)));
    }

    /** Also beside a gene that has a new name, whose value goes to that gene only. */
    @Test
    void aGeneWithNoRedirectKeepsItsValue() {
        assertBothMaps(
                Map.of("speed", 15.0, "stress_tolerance", -10.0, "social", 20.0),
                load(Map.of("speed", 15.0, "stress_tolerance", -10.0, "pack_size", 20.0)));
    }

    @Test
    void aSavedGenomeWritesOnlyTheNewNamesInBothMaps() {
        DinoData genome =
                load(Map.of("herd_size", 20.0, "pack_size", 5.0, "egg_clutch", 12.0, "speed", 7.0));

        CompoundTag saved =
                (CompoundTag) DinoData.CODEC.encodeStart(NbtOps.INSTANCE, genome).getOrThrow();

        Set<String> names = Set.of("social", "fertility", "speed");
        assertEquals(names, saved.getCompoundOrEmpty(GENES).keySet(), "the genes");
        assertEquals(
                names,
                saved.getCompoundOrEmpty(VARIATION).getCompoundOrEmpty(STAT_FACTORS).keySet(),
                "the rolled factors");
    }

    /** Loads a saved genome that has {@code values}, by saved gene name, in both maps. */
    private static DinoData load(Map<String, Double> values) {
        CompoundTag variation = new CompoundTag();
        variation.put(STAT_FACTORS, tag(values));
        CompoundTag genome = new CompoundTag();
        genome.put(GENES, tag(values));
        genome.put(VARIATION, variation);
        return DinoData.CODEC.parse(NbtOps.INSTANCE, genome).getOrThrow();
    }

    private static CompoundTag tag(Map<String, Double> values) {
        CompoundTag tag = new CompoundTag();
        values.forEach(tag::putDouble);
        return tag;
    }

    private static void assertBothMaps(Map<String, Double> expected, DinoData genome) {
        assertEquals(expected.size(), genome.getAdvancedGenes().size(), "the number of genes");
        assertEquals(
                expected.size(), genome.variation().statFactors().size(), "the number of factors");
        expected.forEach((name, value) -> {
            Genes.Gene gene = Objects.requireNonNull(Genes.byName(name), name);
            assertEquals(
                    value,
                    genome.getAdvancedGenes().getOrDefault(gene, Double.NaN),
                    TOLERANCE,
                    name + " in the genes");
            assertEquals(
                    value,
                    genome.variation().statFactors().getOrDefault(gene, Double.NaN),
                    TOLERANCE,
                    name + " in the rolled factors");
        });
    }
}
