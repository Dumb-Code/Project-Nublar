package net.dumbcode.projectnublar.genome;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.dumbcode.projectnublar.api.dinosaur.EditRules;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData;
import net.dumbcode.projectnublar.api.fossil.BiomeGroup;
import org.junit.jupiter.api.Test;

/**
 * The variant of the biome below 100 % DNA: the row, the preview and the clone share it. The ties
 * of the largest share (D180) are the rule's change, so each test also has such a tie.
 */
class BiomeVariantTest {
    private static final List<SpeciesData.Variant> VARIANTS =
            List.of(
                    new SpeciesData.Variant("sorna", "forest", "first"),
                    new SpeciesData.Variant("nublar", "plains", "second"));

    /** The largest share wins; the same two shares made equal give no winner. */
    @Test
    void theLargestMatchingBiomeShareWins() {
        assertEquals(
                Optional.of("nublar"),
                EditRules.biomeVariant(
                        VARIANTS, Map.of(BiomeGroup.FOREST, 0.2, BiomeGroup.PLAINS, 0.8)));
        assertEquals(
                Optional.of("sorna"),
                EditRules.biomeVariant(
                        VARIANTS, Map.of(BiomeGroup.FOREST, 0.6, BiomeGroup.PLAINS, 0.4)));
        assertEquals(
                Optional.empty(),
                EditRules.biomeVariant(
                        VARIANTS, Map.of(BiomeGroup.FOREST, 0.6, BiomeGroup.PLAINS, 0.6)));
    }

    /** D180: no variant wins a tie of the largest share, whatever the order of the file. */
    @Test
    void aTieGivesTheBaseSet() {
        Map<BiomeGroup, Double> equal = Map.of(BiomeGroup.PLAINS, 0.5, BiomeGroup.FOREST, 0.5);

        assertEquals(Optional.empty(), EditRules.biomeVariant(VARIANTS, equal));
        assertEquals(Optional.empty(), EditRules.biomeVariant(VARIANTS.reversed(), equal));
    }

    /** A tie at the largest share after a smaller one also gives the base set. */
    @Test
    void aTieAfterASmallerShareGivesTheBaseSet() {
        List<SpeciesData.Variant> three =
                List.of(
                        VARIANTS.get(0),
                        VARIANTS.get(1),
                        new SpeciesData.Variant("tacano", "swamp", "third"));
        Map<BiomeGroup, Double> shares =
                Map.of(BiomeGroup.FOREST, 0.2, BiomeGroup.PLAINS, 0.4, BiomeGroup.SWAMP, 0.4);

        assertEquals(Optional.empty(), EditRules.biomeVariant(three, shares));
        assertEquals(Optional.empty(), EditRules.biomeVariant(three.reversed(), shares));
    }

    /**
     * A tie of two smaller shares changes nothing: the largest share still wins. Once the swamp's
     * share falls to that of the tie, no variant wins.
     */
    @Test
    void aTieBelowTheLargestShareIsNoTie() {
        List<SpeciesData.Variant> three =
                List.of(
                        VARIANTS.get(0),
                        VARIANTS.get(1),
                        new SpeciesData.Variant("tacano", "swamp", "third"));
        Map<BiomeGroup, Double> shares =
                Map.of(BiomeGroup.FOREST, 0.2, BiomeGroup.PLAINS, 0.2, BiomeGroup.SWAMP, 0.6);
        Map<BiomeGroup, Double> allEqual =
                Map.of(BiomeGroup.FOREST, 0.2, BiomeGroup.PLAINS, 0.2, BiomeGroup.SWAMP, 0.2);

        assertEquals(Optional.of("tacano"), EditRules.biomeVariant(three, shares));
        assertEquals(Optional.of("tacano"), EditRules.biomeVariant(three.reversed(), shares));
        assertEquals(Optional.empty(), EditRules.biomeVariant(three, allEqual));
    }

    /**
     * No matching sample gives the base set; a larger sample of a biome with no variant gives it
     * too when the matching samples tie.
     */
    @Test
    void noMatchingSampleGivesTheBaseSet() {
        assertEquals(
                Optional.empty(),
                EditRules.biomeVariant(List.of(), Map.of(BiomeGroup.PLAINS, 1.0)));
        assertEquals(Optional.empty(), EditRules.biomeVariant(VARIANTS, Map.of()));
        assertEquals(
                Optional.empty(), EditRules.biomeVariant(VARIANTS, Map.of(BiomeGroup.CAVES, 1.0)));
        Map<BiomeGroup, Double> caves =
                Map.of(BiomeGroup.CAVES, 0.6, BiomeGroup.FOREST, 0.2, BiomeGroup.PLAINS, 0.2);
        assertEquals(Optional.empty(), EditRules.biomeVariant(VARIANTS, caves));
    }
}
