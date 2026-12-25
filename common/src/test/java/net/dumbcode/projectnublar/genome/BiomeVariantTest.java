package net.dumbcode.projectnublar.genome;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Map;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.EditRules;
import net.dumbcode.projectnublar.api.dinosaur.LookRowsTest;
import net.dumbcode.projectnublar.api.dinosaur.SkinSet;
import net.dumbcode.projectnublar.api.dinosaur.SkinSets;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData;
import net.dumbcode.projectnublar.api.fossil.BiomeGroup;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * The skin set that the biome gives: the row, the preview and the clone share it. The ties of the
 * largest share (D180) are the rule's change, so each test also has such a tie. {@code
 * BiomeSetTest} has the rules of the base set and of sets with more than one biome group.
 */
class BiomeVariantTest {
    private static final SpeciesData.Variant SORNA =
            new SpeciesData.Variant("sorna", "forest", "first");
    private static final SpeciesData.Variant NUBLAR =
            new SpeciesData.Variant("nublar", "plains", "second");
    private static final SpeciesData.Variant TACANO =
            new SpeciesData.Variant("tacano", "swamp", "third");

    private static List<SkinSet> sets;

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
        sets = LookRowsTest.setsOf(SORNA, NUBLAR);
    }

    /** The largest share wins; the same two shares made equal give no winner. */
    @Test
    void theLargestMatchingBiomeShareWins() {
        assertEquals(
                "nublar",
                EditRules.biomeVariant(
                        sets, Map.of(BiomeGroup.FOREST, 0.2, BiomeGroup.PLAINS, 0.8)));
        assertEquals(
                "sorna",
                EditRules.biomeVariant(
                        sets, Map.of(BiomeGroup.FOREST, 0.6, BiomeGroup.PLAINS, 0.4)));
        assertEquals(
                SkinSets.BASE,
                EditRules.biomeVariant(
                        sets, Map.of(BiomeGroup.FOREST, 0.6, BiomeGroup.PLAINS, 0.6)));
    }

    /** D180: no variant wins a tie of the largest share, whatever the order of the file. */
    @Test
    void aTieGivesTheBaseSet() {
        Map<BiomeGroup, Double> equal = Map.of(BiomeGroup.PLAINS, 0.5, BiomeGroup.FOREST, 0.5);

        assertEquals(SkinSets.BASE, EditRules.biomeVariant(sets, equal));
        assertEquals(
                SkinSets.BASE, EditRules.biomeVariant(LookRowsTest.setsOf(NUBLAR, SORNA), equal));
    }

    /** A tie at the largest share after a smaller one also gives the base set. */
    @Test
    void aTieAfterASmallerShareGivesTheBaseSet() {
        List<SkinSet> three = LookRowsTest.setsOf(SORNA, NUBLAR, TACANO);
        List<SkinSet> reversed = LookRowsTest.setsOf(TACANO, NUBLAR, SORNA);
        Map<BiomeGroup, Double> shares =
                Map.of(BiomeGroup.FOREST, 0.2, BiomeGroup.PLAINS, 0.4, BiomeGroup.SWAMP, 0.4);

        assertEquals(SkinSets.BASE, EditRules.biomeVariant(three, shares));
        assertEquals(SkinSets.BASE, EditRules.biomeVariant(reversed, shares));
    }

    /**
     * A tie of two smaller shares changes nothing: the largest share still wins. Once the swamp's
     * share falls to that of the tie, no variant wins.
     */
    @Test
    void aTieBelowTheLargestShareIsNoTie() {
        List<SkinSet> three = LookRowsTest.setsOf(SORNA, NUBLAR, TACANO);
        List<SkinSet> reversed = LookRowsTest.setsOf(TACANO, NUBLAR, SORNA);
        Map<BiomeGroup, Double> shares =
                Map.of(BiomeGroup.FOREST, 0.2, BiomeGroup.PLAINS, 0.2, BiomeGroup.SWAMP, 0.6);
        Map<BiomeGroup, Double> allEqual =
                Map.of(BiomeGroup.FOREST, 0.2, BiomeGroup.PLAINS, 0.2, BiomeGroup.SWAMP, 0.2);

        assertEquals("tacano", EditRules.biomeVariant(three, shares));
        assertEquals("tacano", EditRules.biomeVariant(reversed, shares));
        assertEquals(SkinSets.BASE, EditRules.biomeVariant(three, allEqual));
    }

    /**
     * No matching sample gives the base set, and so does a sample of a biome that no listed variant
     * names.
     */
    @Test
    void noMatchingSampleGivesTheBaseSet() {
        assertEquals(
                SkinSets.BASE, EditRules.biomeVariant(List.of(), Map.of(BiomeGroup.PLAINS, 1.0)));
        assertEquals(SkinSets.BASE, EditRules.biomeVariant(sets, Map.of()));
        assertEquals(SkinSets.BASE, EditRules.biomeVariant(sets, Map.of(BiomeGroup.CAVES, 1.0)));
        Map<BiomeGroup, Double> caves =
                Map.of(BiomeGroup.CAVES, 0.6, BiomeGroup.FOREST, 0.2, BiomeGroup.PLAINS, 0.2);
        assertEquals(SkinSets.BASE, EditRules.biomeVariant(sets, caves));
    }
}
