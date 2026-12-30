package net.dumbcode.projectnublar.client.sequencer.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.BaseSpecies;
import net.dumbcode.projectnublar.api.dinosaur.DNAData;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.DriveData;
import net.dumbcode.projectnublar.api.dinosaur.LayerColour;
import net.dumbcode.projectnublar.api.dinosaur.LayerPicks;
import net.dumbcode.projectnublar.api.dinosaur.LookChoices;
import net.dumbcode.projectnublar.api.dinosaur.LookRowsTest;
import net.dumbcode.projectnublar.api.dinosaur.Palette;
import net.dumbcode.projectnublar.api.dinosaur.Phenotype;
import net.dumbcode.projectnublar.api.dinosaur.SkinData;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesProjection;
import net.dumbcode.projectnublar.api.dinosaur.VariantLayer;
import net.dumbcode.projectnublar.api.gene.GeneData;
import net.dumbcode.projectnublar.api.gene.GeneTable;
import net.dumbcode.projectnublar.config.EditGates;
import net.dumbcode.projectnublar.config.RiskCoefficients;
import net.dumbcode.projectnublar.data.SpeciesRegistry;
import net.dumbcode.projectnublar.gui.widget.ColourSwatch;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ARGB;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * {@link ColourRules} for a species with two skin sets. The rest of the colour window is in {@link
 * ColourControlTest}. The horse stands in for the raptor of {@link LookRowsTest}.
 */
class ColourRulesTest {
    private static final VariantLayer BASE = VariantLayer.ownSet("base");
    private static final VariantLayer BELLY = VariantLayer.ownSet("belly");
    private static final VariantLayer SORNA_CREST = new VariantLayer("sorna", "crest");
    private static final int TURTLE_GREEN = 0x4E9E40;

    /** A light brown of saturation 40 and lightness 50. */
    private static final int PAINTED = 0xB3804D;

    private Map<EntityType<?>, GeneData> genesBefore = Map.of();
    private List<SpeciesProjection> speciesBefore = List.of();

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @BeforeEach
    void publishATurtle() {
        this.genesBefore = GeneTable.loaded().animals();
        this.speciesBefore = List.copyOf(SpeciesRegistry.projections().values());
        GeneTable.publishLoaded(
                Map.of(
                        EntityTypes.TURTLE,
                        new GeneData(Map.of(), Map.of("base", List.of(TURTLE_GREEN)))));
    }

    @AfterEach
    void putTheLoadedDataBack() {
        GeneTable.publishLoaded(this.genesBefore);
        SpeciesRegistry.acceptProjections(this.speciesBefore);
    }

    /**
     * Half a turtle tints the crest of the Sorna set at 60 %. The crest is painted in one colour,
     * at the median of its own texture, so the window starts from 40 % of that colour and 60 % of
     * the turtle's green. The base set has a crest too, with a much darker texture.
     */
    @Test
    void theColourWindowPacksALayerOfAnotherSetWithThatSetsMedian() {
        VariantLayer nublarCrest = VariantLayer.ownSet("crest");
        SpeciesRegistry.acceptProjections(
                List.of(
                        new SpeciesProjection(
                                EntityType.getKey(EntityTypes.HORSE),
                                1.6F,
                                "",
                                List.of(layer(nublarCrest, 10, 15), layer(SORNA_CREST, 40, 50)))));

        // The second swatch of a coat with one colour is three quarters as light.
        int swatch = ARGB.scaleRGB(TURTLE_GREEN, 0.75F);
        int shown = ColourRules.startRgb(raptorWithTheSornaCrest(), SORNA_CREST);

        assertNear(mixed(ARGB.red(PAINTED), ARGB.red(swatch)), ARGB.red(shown));
        assertNear(mixed(ARGB.green(PAINTED), ARGB.green(swatch)), ARGB.green(shown));
        assertNear(mixed(ARGB.blue(PAINTED), ARGB.blue(swatch)), ARGB.blue(shown));
    }

    /** Each pattern has the tag of its variant, also one of the base set (D811). */
    @Test
    void aPatternOfTheBaseSetHasItsTagWhenTheSpeciesHasMoreThanOneVariant() {
        VariantLayer stripes = VariantLayer.ownSet("stripes");
        SpeciesData.Look look = SpeciesData.Look.NONE.withVariants(List.of(LookRowsTest.SORNA));
        SpeciesRegistry.acceptProjections(
                List.of(
                        projection(EntityTypes.HORSE, look),
                        projection(EntityTypes.COW, SpeciesData.Look.NONE)));

        assertEquals(
                Component.translatable(
                        ColourControl.KEY + "tagged",
                        ColourRules.layerName(EntityTypes.COW, stripes),
                        VariantNames.of(EntityTypes.HORSE, VariantLayer.OWN_SET)),
                ColourRules.layerName(EntityTypes.HORSE, stripes));
        for (VariantLayer plain : List.of(BASE, BELLY)) {
            assertEquals(
                    ColourRules.layerName(null, plain),
                    ColourRules.layerName(EntityTypes.HORSE, plain));
        }
        assertEquals(
                ColourRules.layerName(null, stripes),
                ColourRules.layerName(EntityTypes.COW, stripes),
                "a species with one look");
    }

    private static SpeciesProjection projection(EntityType<?> type, SpeciesData.Look look) {
        return new SpeciesProjection(
                EntityType.getKey(type),
                1,
                "",
                List.of(),
                Optional.empty(),
                LayerColour.MAX_RGB,
                1,
                1,
                1,
                1,
                1,
                SkinData.of(SpeciesData.FALLBACK.withLook(look)));
    }

    private static double mixed(int painted, int swatch) {
        return 0.4 * painted + 0.6 * swatch;
    }

    /** The bytes of the packed colour take a few steps of a channel. */
    private static void assertNear(double expected, int channel) {
        assertEquals(expected, channel, 4);
    }

    private static SpeciesProjection.LayerMedian layer(
            VariantLayer key, float saturation, float lightness) {
        return new SpeciesProjection.LayerMedian(
                key, null, new Palette.Median(saturation, lightness), PAINTED);
    }

    /** The Edit tab with a Nublar raptor that has the Sorna crest and half a turtle. */
    private static EditModel raptorWithTheSornaCrest() {
        Phenotype look =
                new Phenotype(
                        Optional.of(""),
                        Optional.empty(),
                        Optional.of(new LayerPicks(Map.of(), List.of(BELLY, SORNA_CREST))));
        DinoData genome = new DinoData();
        genome.setBaseDino(EntityTypes.HORSE);
        genome.setBasePercentage(50);
        genome.addEntity(new DinoData.EntityInfo(EntityTypes.TURTLE, null), 50);
        genome =
                genome.withLookChoices(
                        new LookChoices(look, Optional.empty(), Optional.empty(), List.of()));

        BaseSpecies raptor =
                new BaseSpecies(
                        true,
                        false,
                        false,
                        List.of("", "sorna"),
                        List.of(
                                new BaseSpecies.ColourLayer(BASE, null),
                                new BaseSpecies.ColourLayer(BELLY, null),
                                new BaseSpecies.ColourLayer(SORNA_CREST, null)),
                        BaseSpecies.LookLists.NONE,
                        List.of(),
                        Map.of(),
                        List.of(),
                        LookRowsTest.setsOf(LookRowsTest.SORNA),
                        LookRowsTest.RAPTOR_ROWS);
        DriveData drive =
                DriveData.EMPTY
                        .withId(UUID.randomUUID())
                        .withSample(full(EntityTypes.HORSE))
                        .withSample(full(EntityTypes.TURTLE));
        EditModel model =
                EditModel.of(
                        genome,
                        new EditModel.Sources(
                                drive,
                                GeneTable.current(),
                                EditGates.DEFAULTS,
                                RiskCoefficients.DEFAULTS,
                                raptor,
                                type -> ColourSwatch.WHITE));
        assertTrue(ColourRules.layers(model).contains(SORNA_CREST), "the window has no crest");
        return model;
    }

    private static DNAData full(EntityType<?> type) {
        DNAData sample = new DNAData();
        sample.setEntityType(type);
        sample.setDnaPercentage(1);
        return sample;
    }
}
