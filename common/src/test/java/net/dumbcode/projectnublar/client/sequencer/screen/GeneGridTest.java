package net.dumbcode.projectnublar.client.sequencer.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.BaseSpecies;
import net.dumbcode.projectnublar.api.dinosaur.DNAData;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.DriveData;
import net.dumbcode.projectnublar.api.dinosaur.Gender;
import net.dumbcode.projectnublar.api.dinosaur.LookChoice;
import net.dumbcode.projectnublar.api.dinosaur.LookRowsTest;
import net.dumbcode.projectnublar.api.dinosaur.Phenotype;
import net.dumbcode.projectnublar.api.dinosaur.SkinSet;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesLayers;
import net.dumbcode.projectnublar.api.dinosaur.VariantLayer;
import net.dumbcode.projectnublar.api.gene.GeneData;
import net.dumbcode.projectnublar.api.gene.GeneTable;
import net.dumbcode.projectnublar.api.gene.Genes;
import net.dumbcode.projectnublar.config.EditGates;
import net.dumbcode.projectnublar.config.RiskCoefficients;
import net.dumbcode.projectnublar.gui.widget.ColourSwatch;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Real drive and gene table with the horse standing in for a dinosaur of three sets. */
class GeneGridTest {
    private Map<EntityType<?>, GeneData> before;

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @BeforeEach
    void publishGenes() {
        before = GeneTable.loaded().animals();
        GeneTable.publishLoaded(
                Map.of(
                        EntityTypes.TURTLE,
                        new GeneData(
                                Map.of(
                                        Genes.byName("immunity"),
                                        50D,
                                        Genes.byName("strength"),
                                        10D,
                                        Genes.byName("speed"),
                                        20D),
                                Map.of())));
    }

    @AfterEach
    void restoreGenes() {
        GeneTable.publishLoaded(before);
    }

    static DinoData genome() {
        DinoData result = new DinoData();
        result.setBaseDino(EntityTypes.HORSE);
        result.setBasePercentage(100);
        return result;
    }

    /** A model on a drive with this percent of the base, which has hatched the two variants. */
    static EditModel model(int dna, DinoData wish) {
        return model(dna, wish, DriveData.EMPTY);
    }

    /** A model at 100 % on a drive that has hatched the base set too, so the layer rows open. */
    static EditModel layerModel(DinoData wish) {
        return model(100, wish, DriveData.EMPTY.withHatch(EntityTypes.HORSE));
    }

    private static EditModel model(int dna, DinoData wish, DriveData start) {
        DNAData sample = new DNAData();
        sample.setEntityType(EntityTypes.HORSE);
        sample.setDnaPercentage(dna / 100D);
        DNAData donor = new DNAData();
        donor.setEntityType(EntityTypes.TURTLE);
        donor.setDnaPercentage(1D);
        DriveData drive =
                start.withId(UUID.randomUUID())
                        .withSample(sample)
                        .withSample(donor)
                        .withHatch(EntityTypes.HORSE, "sorna")
                        .withHatch(EntityTypes.HORSE, "nublar");
        BaseSpecies facts =
                new BaseSpecies(
                        true,
                        false,
                        true,
                        List.of(VariantLayer.OWN_SET, "sorna", "nublar"),
                        List.of(
                                layer("sorna", "base"),
                                layer("sorna", "belly"),
                                layer("sorna", "stripes"),
                                layer("nublar", "base"),
                                layer("nublar", "spots"),
                                new BaseSpecies.ColourLayer(
                                        new VariantLayer("nublar", "crest"), Gender.FEMALE)),
                        BaseSpecies.LookLists.NONE,
                        List.of(),
                        Map.of(),
                        List.of(),
                        LookRowsTest.setsOf(
                                new SpeciesData.Variant("sorna", "forest", "sorna"),
                                new SpeciesData.Variant("nublar", "plains", "nublar")),
                        GeneGridTest::rowsOf);
        return EditModel.of(
                wish,
                new EditModel.Sources(
                        drive,
                        GeneTable.current(),
                        EditGates.DEFAULTS,
                        RiskCoefficients.DEFAULTS,
                        facts,
                        type -> ColourSwatch.WHITE));
    }

    /** The rows of the test species: the layers with a colour, for the sex that has them. */
    private static List<SpeciesLayers.Layer> rowsOf(
            SkinSet set, @Nullable Identifier model, Gender sex) {
        List<String> names =
                switch (set.id()) {
                    case "sorna" -> List.of("base", "belly", "stripes");
                    case "nublar" ->
                            sex == Gender.FEMALE
                                    ? List.of("base", "spots", "crest")
                                    : List.of("base", "spots");
                    default -> List.of("base");
                };
        return names.stream().map(LookRowsTest::row).toList();
    }

    private static BaseSpecies.ColourLayer layer(String variant, String name) {
        return new BaseSpecies.ColourLayer(new VariantLayer(variant, name), null);
    }

    static GeneGridLayout.Bar bar(String name) {
        return GeneGridLayout.BARS.stream()
                .filter(b -> Genes.byName(name).equals(b.gene()))
                .findFirst()
                .orElseThrow();
    }

    /** The special genes open with their first slot at 50 %, and the grid shows no empty list. */
    @Test
    void barsFollowTheDriveAndIsolationAtSixtySeventyAndNinety() {
        EditModel low = model(60, genome());
        for (var bar : GeneGridLayout.BARS) {
            assertEquals(bar.look() == LookChoice.SPECIAL_GENE, GeneGrid.editable(bar, low));
        }
        EditModel editing = model(70, genome());
        assertTrue(GeneGrid.editable(bar("speed"), editing));
        assertTrue(GeneGrid.editable(bar("gender"), editing));
        assertFalse(GeneGrid.editable(bar("health"), editing));
        assertFalse(GeneGrid.editable(bar("strength"), editing));
        assertTrue(GeneGrid.editable(bar("strength"), model(90, genome())));
    }

    @Test
    void pickingAGeneWritesNothingIntoTheGenome() {
        var chosen = new AtomicReference<GeneGridLayout.Bar>();
        GeneGrid grid = new GeneGrid(chosen::set);
        EditModel model = model(90, genome());
        DinoData beforePick = model.candidate();
        grid.show(model);
        grid.pick(bar("speed"));
        assertEquals(bar("speed"), chosen.get());
        assertEquals(beforePick, model.candidate());
        assertTrue(model.candidate().getAdvancedGenes().isEmpty());
        assertEquals(
                Constants.modLoc("sequencer/edit/gene_bar_selected"), grid.sprite(bar("speed")));
        assertEquals(Constants.modLoc("sequencer/edit/gene_bar_hover"), GeneGrid.HOVER);
    }

    @Test
    void aLockedBarDoesNotPickAnything() {
        var chosen = new AtomicReference<GeneGridLayout.Bar>();
        GeneGrid grid = new GeneGrid(chosen::set);
        grid.show(model(70, genome()));
        grid.pick(bar("strength"));
        assertNull(chosen.get());
        assertEquals(Constants.modLoc("sequencer/edit/gene_bar"), grid.sprite(bar("strength")));
    }

    /** The label says "Stomach" and the tip "Stomach capacity" ({@code GeneNamesTest}). */
    @Test
    void aGeneBarShowsTheShortNameAndItsTipTheFullName() {
        GeneTable.publishLoaded(
                Map.of(
                        EntityTypes.TURTLE,
                        new GeneData(Map.of(Genes.byName("stomach_capacity"), 30D), Map.of())));
        GeneGrid grid = shownGrid();
        GeneGridLayout.Bar stomach = bar("stomach_capacity");

        assertEquals(
                Component.translatable("gene.projectnublar.stomach_capacity"),
                GeneGrid.name(stomach));
        assertEquals(
                Component.translatable("gene.projectnublar.stomach_capacity.full"),
                grid.tooltip(stomach.x(), stomach.y()));
    }

    /**
     * The bar of a look has one name and the bar of a locked gene says why it is locked, while the
     * bar of an open gene beside them gives the full name.
     */
    @Test
    void aLookBarKeepsItsTip() {
        GeneGrid grid = shownGrid();
        GeneGridLayout.Bar phenotype =
                GeneGridLayout.BARS.stream()
                        .filter(b -> b.look() == LookChoice.PHENOTYPE)
                        .findFirst()
                        .orElseThrow();
        GeneGridLayout.Bar locked = bar("health");
        GeneGridLayout.Bar open = bar("speed");

        assertEquals(
                Component.translatable("gene.projectnublar.speed.full"),
                grid.tooltip(open.x(), open.y()));
        assertEquals(GeneGrid.name(phenotype), grid.tooltip(phenotype.x(), phenotype.y()));
        assertEquals(
                Component.translatable(GeneGrid.KEY + "locked", GeneGrid.name(locked)),
                grid.tooltip(locked.x(), locked.y()));
    }

    /**
     * A gene that the picked named variant sets (D800) has no open bar, and its tooltip and
     * narration say which variant set it.
     */
    @Test
    void aBarSetByANamedVariantIsLocked() {
        Genes.Gene aggression = Genes.byName("aggression");
        GeneTable.publishLoaded(
                Map.of(EntityTypes.TURTLE, new GeneData(Map.of(aggression, 50D), Map.of())));
        GeneGridLayout.Bar bar = bar("aggression");
        assertTrue(GeneGrid.editable(bar, model(100, genome())), "the bar of an isolated gene");

        DinoData picked =
                ChoiceList.phenotype(
                        genome(),
                        new Phenotype(
                                Optional.of("sorna"),
                                Optional.of("blue"),
                                Optional.empty(),
                                Map.of(aggression, 30D)));
        EditModel model = model(100, picked);

        assertFalse(GeneGrid.editable(bar, model), "the bar of a gene that the variant sets");
        assertEquals(
                Component.translatable(
                        GeneGrid.KEY + "named_variant.set_by",
                        VariantPicks.namedVariantName(EntityTypes.HORSE, "blue")),
                GeneGrid.reason(bar, model));
        assertEquals(0, GeneControl.range(model, aggression), "its slider still moves");
        GeneGrid grid = new GeneGrid(opened -> {});
        grid.show(model);
        assertFalse(grid.canOpen(bar), "the bar opens its control");
    }

    /** The grid at the top left corner, with a genome at 100 % DNA. */
    private static GeneGrid shownGrid() {
        GeneGrid grid = new GeneGrid(picked -> {});
        grid.visible = true;
        grid.show(model(100, genome()));
        return grid;
    }
}
