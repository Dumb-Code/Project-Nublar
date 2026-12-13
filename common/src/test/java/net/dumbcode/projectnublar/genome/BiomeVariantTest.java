package net.dumbcode.projectnublar.genome;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.dumbcode.projectnublar.api.dinosaur.EditRules;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData;
import net.dumbcode.projectnublar.api.fossil.BiomeGroup;
import org.junit.jupiter.api.Test;

/** The read-only Variant row follows the drive until the player can choose. */
class BiomeVariantTest {
    private static final List<SpeciesData.Variant> VARIANTS =
            List.of(
                    new SpeciesData.Variant("sorna", "forest", "first"),
                    new SpeciesData.Variant("nublar", "plains", "second"));

    @Test
    void largestMatchingBiomeShareWinsAndFileOrderBreaksATie() {
        assertEquals(
                Optional.of("nublar"),
                EditRules.biomeVariant(
                        VARIANTS, Map.of(BiomeGroup.FOREST, 0.2, BiomeGroup.PLAINS, 0.8)));
        assertEquals(
                Optional.of("sorna"),
                EditRules.biomeVariant(
                        VARIANTS, Map.of(BiomeGroup.PLAINS, 0.5, BiomeGroup.FOREST, 0.5)));
    }

    @Test
    void noVariantOrNoMatchingSampleHasNoNamedSet() {
        assertEquals(
                Optional.empty(),
                EditRules.biomeVariant(List.of(), Map.of(BiomeGroup.PLAINS, 1.0)));
        assertEquals(Optional.empty(), EditRules.biomeVariant(VARIANTS, Map.of()));
    }
}
