package net.dumbcode.projectnublar.api.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.gene.Genes;
import net.dumbcode.projectnublar.entity.dinosaur.NamedVariantLog;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * {@link NamedVariantPreview}: one log line for a named variant that names each gene that the
 * slider range cuts, with the effect of the applied value where the game has a reader for it.
 */
class NamedVariantPreviewTest {
    private static final int RANGE = 30;

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @Test
    void aggression40AtRange30LogsOneLine() {
        NamedVariant variant = variant(Map.of("aggression", 40D, "agility", 30D));

        assertEquals(
                Optional.of("velociraptor/blue: aggression 40 -> 30 (slider range ±30)"),
                line(variant));
    }

    @Test
    void twoCutGenesGiveOneLineThatNamesBoth() {
        NamedVariant variant =
                variant(Map.of("stress_tolerance", -45D, "aggression", 40D, "nocturnal", 10D));

        assertEquals(
                Optional.of(
                        "velociraptor/blue: aggression 40 -> 30 (slider range ±30);"
                                + " stress_tolerance -45 -> -30"),
                line(variant));
    }

    @Test
    void noCutGeneGivesNoLine() {
        NamedVariant variant = variant(Map.of("aggression", 30D, "stress_tolerance", -30D));

        assertEquals(Optional.empty(), line(variant));
    }

    /** The Velociraptor's groups have up to 6 animals: 6 × 1.3 is 7.8, and 6 × 1.6 is 9.6. */
    @Test
    void aCutSocialGeneShowsItsGroupSize() {
        SpeciesData velociraptor = SpeciesDataCodecTest.shipped("velociraptor");
        assertEquals(6, velociraptor.group().groupSizeMax());
        NamedVariant variant = variant(Map.of("social", 60D));

        Optional<String> line =
                NamedVariantPreview.logLine(
                        "velociraptor",
                        variant,
                        RANGE,
                        (gene, percent) -> NamedVariantLog.effectOf(velociraptor, gene, percent));

        assertEquals(
                Optional.of(
                        "velociraptor/blue: social 60 -> 30, group size up to 8"
                                + " (slider range ±30)"),
                line);
    }

    @Test
    void resolveListsEveryGeneInTheOrderOfTheGeneList() {
        NamedVariant variant = variant(Map.of("agility", 12.5, "aggression", 40D));

        assertEquals(
                List.of(
                        new NamedVariantPreview.PresetGene(Genes.byName("aggression"), 40, 30),
                        new NamedVariantPreview.PresetGene(Genes.byName("agility"), 12.5, 12.5)),
                NamedVariantPreview.resolve(variant, RANGE));
        assertEquals("12.5", NamedVariantPreview.percentText(12.5));
    }

    private static Optional<String> line(NamedVariant variant) {
        return NamedVariantPreview.logLine(
                "velociraptor", variant, RANGE, (gene, percent) -> Optional.empty());
    }

    private static NamedVariant variant(Map<String, Double> percents) {
        Map<Genes.Gene, Double> genes = new HashMap<>();
        percents.forEach((name, percent) -> genes.put(Genes.byName(name), percent));
        return new NamedVariant("blue", VariantLayer.OWN_SET, genes);
    }
}
