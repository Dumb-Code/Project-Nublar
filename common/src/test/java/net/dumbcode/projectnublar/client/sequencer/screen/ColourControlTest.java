package net.dumbcode.projectnublar.client.sequencer.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.BaseSpecies;
import net.dumbcode.projectnublar.api.dinosaur.DNAData;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.DriveData;
import net.dumbcode.projectnublar.api.dinosaur.EditRules;
import net.dumbcode.projectnublar.api.dinosaur.EditVerdict;
import net.dumbcode.projectnublar.api.dinosaur.Gender;
import net.dumbcode.projectnublar.api.dinosaur.LayerColour;
import net.dumbcode.projectnublar.api.dinosaur.VariantLayer;
import net.dumbcode.projectnublar.api.gene.GeneData;
import net.dumbcode.projectnublar.api.gene.GeneKind;
import net.dumbcode.projectnublar.api.gene.GeneTable;
import net.dumbcode.projectnublar.api.gene.Genes;
import net.dumbcode.projectnublar.config.EditGates;
import net.dumbcode.projectnublar.config.RiskCoefficients;
import net.dumbcode.projectnublar.gui.motion.ContrastLevel;
import net.dumbcode.projectnublar.gui.widget.ColourSwatch;
import net.dumbcode.projectnublar.gui.widget.RaisedPanel;
import net.dumbcode.projectnublar.network.c2s.SaveColourPresetPacket;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.lwjgl.glfw.GLFW;

/**
 * The colour window of the Edit tab (F1.5 Task 20, picture C5 B, D583, D584, D811): its place, its
 * layer list, its tools, the colour try and Apply, the presets and the donor swatches. A horse
 * stands in for a dinosaur of its own set, with a turtle donor whose gene data has two colours.
 */
class ColourControlTest {
    private static final VariantLayer BASE = VariantLayer.ownSet("base");
    private static final VariantLayer BELLY = VariantLayer.ownSet("belly");
    private static final VariantLayer STRIPES = VariantLayer.ownSet("stripes");
    private static final int TURTLE_GREEN = 0x4E9E40;
    private static final int TURTLE_OLIVE = 0x8FA84A;
    private static final int RED = 0xFF0000;

    /** The species: Base and Belly for both sexes, Stripes for males, eyelids listed by mistake. */
    private static final BaseSpecies SPECIES =
            new BaseSpecies(
                    true,
                    false,
                    false,
                    List.of(VariantLayer.OWN_SET),
                    List.of(
                            new BaseSpecies.ColourLayer(BASE, null),
                            new BaseSpecies.ColourLayer(BELLY, null),
                            new BaseSpecies.ColourLayer(STRIPES, Gender.MALE),
                            new BaseSpecies.ColourLayer(VariantLayer.ownSet("eyelids"), null)));

    private Map<EntityType<?>, GeneData> before;

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @BeforeEach
    void publishGenes() {
        this.before = GeneTable.loaded().animals();
        GeneTable.publishLoaded(
                Map.of(
                        EntityTypes.TURTLE,
                        new GeneData(
                                Map.of(Genes.byName("immunity"), 50D, Genes.byName("speed"), 20D),
                                Map.of("base", List.of(TURTLE_GREEN, TURTLE_OLIVE)))));
    }

    @AfterEach
    void restoreGenes() {
        GeneTable.publishLoaded(this.before);
    }

    /** A horse genome with a turtle donor at 10 %, the colour gene locked on the drive. */
    private static DinoData genome() {
        DinoData genome = new DinoData();
        genome.setBaseDino(EntityTypes.HORSE);
        genome.setBasePercentage(90);
        genome.addEntity(new DinoData.EntityInfo(EntityTypes.TURTLE, null), 10);
        return genome;
    }

    private static EditModel model(DinoData wish, BaseSpecies species) {
        return model(wish, species, DriveData.EMPTY);
    }

    private static EditModel model(DinoData wish, BaseSpecies species, DriveData extra) {
        DNAData base = new DNAData();
        base.setEntityType(EntityTypes.HORSE);
        base.setDnaPercentage(0.8);
        DNAData donor = new DNAData();
        donor.setEntityType(EntityTypes.TURTLE);
        donor.setDnaPercentage(1D);
        DriveData drive = extra.withId(UUID.randomUUID()).withSample(base).withSample(donor);
        return EditModel.of(
                wish,
                new EditModel.Sources(
                        drive,
                        GeneTable.current(),
                        EditGates.DEFAULTS,
                        RiskCoefficients.DEFAULTS,
                        species,
                        type -> ColourSwatch.WHITE));
    }

    private static GeneGridLayout.Bar colourBar() {
        for (GeneGridLayout.Bar bar : GeneGridLayout.BARS) {
            if (bar.look() == null && bar.gene() != null && bar.gene().kind() == GeneKind.COLOUR) {
                return bar;
            }
        }
        throw new AssertionError("the grid has no colour bar");
    }

    @Test
    void theColourGeneOpensTheColourWindowOverTheGridSide() {
        assertTrue(ColourRules.opensWindow(colourBar()));
        assertFalse(ColourRules.opensWindow(GeneGridTest.bar("speed")));
        ScreenRectangle window = EditLayout.colourWindow();
        ScreenRectangle grid = EditLayout.rowColumn();
        assertTrue(window.left() <= grid.left() && window.right() >= grid.right());
        assertTrue(window.top() <= grid.top() + 1);
        assertEquals(198, window.width());
        assertEquals(173, window.height());
    }

    @Test
    void theWindowClosesByItsMarkByEscAndByAClickOutside() {
        RaisedPanel panel =
                new RaisedPanel(SequencerWidgetLooks.raisedPanel(ContrastLevel.STANDARD));
        ScreenRectangle window = EditLayout.colourWindow();
        panel.place(window);
        panel.open(Component.empty(), -1, 0);
        double rested = 10;
        assertFalse(ColourRules.closesAt(panel, window.left() + 40, window.top() + 40, rested));
        assertTrue(ColourRules.closesAt(panel, window.right() + 4, window.top() + 40, rested));
        assertTrue(ColourRules.closesAt(panel, window.right() - 9, window.top() + 6, rested));
        assertTrue(new KeyEvent(GLFW.GLFW_KEY_ESCAPE, 0, 0).isEscape());
    }

    @Test
    void whileTheWindowIsOpenTheEffectPanelAndTheRiskStripAreHidden() {
        assertFalse(ColourRules.showsBottomParts(true));
        assertTrue(ColourRules.showsBottomParts(false));
        ScreenRectangle preview = EditLayout.colourPreviewBox();
        assertTrue(preview.overlaps(EditLayout.effectPanel()));
        assertFalse(preview.overlaps(EditLayout.riskStrip()));
        assertTrue(preview.bottom() <= EditLayout.riskStrip().top());
    }

    @Test
    void thePreviewMovesRightAndStaysInsideItsBox() {
        ScreenRectangle colour = PreviewFit.COLOUR_BOX;
        ScreenRectangle wide = PreviewFit.WIDE_BOX;
        ScreenRectangle frame =
                new ScreenRectangle(
                        0, 0, SequencerFrameLayout.WIDE_WIDTH, SequencerFrameLayout.HEIGHT);
        assertEquals(EditLayout.colourPreviewBox(), colour);
        assertTrue(colour.left() > wide.left());
        assertTrue(colour.width() < wide.width());
        assertEquals(wide.right(), colour.right());
        assertTrue(frame.encompasses(colour));
        assertTrue(frame.encompasses(EditLayout.colourWindow()));
        assertFalse(colour.overlaps(EditLayout.colourWindow()));
        for (float part = 0; part <= 1; part += 0.125F) {
            int left = PreviewFit.edge(part, wide.left(), colour.left());
            int bottom = PreviewFit.edge(part, wide.bottom(), colour.bottom());
            ScreenRectangle box =
                    new ScreenRectangle(left, wide.top(), wide.right() - left, bottom - wide.top());
            assertTrue(PreviewFit.COLOUR_PICTURE.encompasses(box), "part " + part);
        }
        assertEquals(colour.left(), PreviewFit.edge(1, wide.left(), colour.left()));
        assertEquals(wide.left(), PreviewFit.edge(0, wide.left(), colour.left()));
    }

    @Test
    void theLayerListShowsEveryEditableLayerAndScrolls() {
        List<String> male =
                List.of("base", "speckle", "green", "belly", "tail", "pattern", "body-stripes");
        List<String> female =
                List.of(
                        "base",
                        "body-darkness",
                        "peach",
                        "tail-darkness",
                        "brown",
                        "body-stripes",
                        "belly",
                        "tail-stripes");
        List<BaseSpecies.ColourLayer> layers = new ArrayList<>();
        for (String name : male) {
            layers.add(new BaseSpecies.ColourLayer(VariantLayer.ownSet(name), Gender.MALE));
        }
        for (String name : female) {
            layers.add(new BaseSpecies.ColourLayer(VariantLayer.ownSet(name), Gender.FEMALE));
        }
        BaseSpecies gallimimus =
                new BaseSpecies(true, false, false, List.of(VariantLayer.OWN_SET), layers);

        List<VariantLayer> listed = ColourRules.layers(model(genome(), gallimimus));

        assertEquals(12, listed.size());
        assertEquals(BASE, listed.getFirst());
        assertEquals(BELLY, listed.get(1));
        List<ColourRows.LayerRow> rows = new ArrayList<>();
        for (VariantLayer key : listed) {
            rows.add(new ColourRows.LayerRow(key, ColourRules.layerName(key), -1, false));
        }
        ColourRows.LayerList list = new ColourRows.LayerList(key -> {});
        list.show(rows, String::length);
        assertTrue(list.scroll().canScroll());
        Component stripes = ColourRules.layerName(VariantLayer.ownSet("body-stripes"));
        assertEquals("Body stripes", stripes.getString());
    }

    @Test
    void theFixedLayersAreNotListed() {
        List<VariantLayer> listed = ColourRules.layers(model(genome(), SPECIES));

        assertEquals(List.of(BASE, BELLY, STRIPES), listed);
        for (String fixed : List.of("claws", "teeth", "nostrils", "eyes", "eyelids", "mouth")) {
            assertTrue(ColourRules.FIXED_LAYERS.contains(fixed), fixed);
        }
    }

    @Test
    void theWheelAndTheSlidersActOnTheSelectedLayerOnly() {
        Map<VariantLayer, LayerColour> start = Map.of(BELLY, LayerColour.of(TURTLE_OLIVE));

        LayerColour red = ColourRules.pick(LayerColour.UNSET, 0, 1, 1);
        Map<VariantLayer, LayerColour> picked = ColourRules.withLayer(start, BASE, red);
        LayerColour faded = ColourRules.withPercent(red, ColourRules.Setting.OPACITY, 40);
        Map<VariantLayer, LayerColour> slid = ColourRules.withLayer(picked, BASE, faded);

        assertEquals(LayerColour.of(RED), red);
        assertEquals(LayerColour.of(TURTLE_OLIVE), slid.get(BELLY));
        assertEquals(new LayerColour(RED, 100, 40, 100), slid.get(BASE));
        LayerColour darker = ColourRules.pick(faded, 0, 1, 0.5);
        assertEquals(40, darker.opacityPercent());
        assertNotEquals(RED, darker.rgb());
        ColourRules.Hsv hsv = ColourRules.hsv(RED);
        assertEquals(0, hsv.hue(), 1e-9);
        assertEquals(1, hsv.saturation(), 1e-9);
        assertEquals(1, hsv.value(), 1e-9);
        assertEquals(1 / 3.0, ColourRules.hsv(0x00FF00).hue(), 1e-9);
    }

    @Test
    void aTryMarksUnappliedAndApplyClearsIt() {
        ColourTry colourTry = new ColourTry();
        DinoData genome = genome();
        assertFalse(colourTry.isActive());

        colourTry.set(Map.of(BASE, LayerColour.of(RED)), genome);

        assertTrue(colourTry.isActive());
        assertTrue(genome.layerColours().isEmpty());
        DinoData applied = colourTry.applyTo(genome);
        assertEquals(LayerColour.of(RED), applied.layerColour(BASE));
        colourTry.follow(applied);
        assertFalse(colourTry.isActive());
        colourTry.set(Map.of(BASE, LayerColour.of(RED)), applied);
        assertFalse(colourTry.isActive());
    }

    @Test
    void closingDropsATry() {
        ColourTry colourTry = new ColourTry();
        DinoData genome = genome();
        colourTry.set(Map.of(BASE, LayerColour.of(RED)), genome);
        int version = colourTry.version();

        colourTry.drop();

        assertFalse(colourTry.isActive());
        assertNotEquals(version, colourTry.version());
        assertTrue(genome.layerColours().isEmpty());
        assertFalse(new ColourTry().isActive());
    }

    @Test
    void aRefusedApplyKeepsTheTryAndGivesItsReason() {
        ColourTry colourTry = new ColourTry();
        DinoData genome = genome();
        colourTry.set(Map.of(BASE, LayerColour.of(RED)), genome);

        EditModel tried = model(colourTry.applyTo(genome), SPECIES);

        assertEquals(EditVerdict.COLOUR_LOCKED, tried.verdict());
        assertEquals(
                Component.translatable(ColourControl.KEY + "refused.locked"),
                ColourRules.refusal(tried.verdict()));
        assertTrue(colourTry.isActive());
        assertEquals(ColourRules.NO_SLOT, ColourRules.refusal(EditVerdict.TOO_MANY_EDITS));
        assertNull(ColourRules.refusal(EditVerdict.OK));
    }

    @Test
    void withNoFreeEditSlotTheColourControlIsLocked() {
        DinoData full = genome();
        full.setGeneValue(Genes.byName("speed"), 5);
        full.setGeneValue(Genes.byName("immunity"), 5);

        EditModel noSlot = model(full, SPECIES);

        assertEquals(0, noSlot.editSlotsFree());
        assertTrue(ColourRules.isLocked(noSlot));
        DinoData coloured = full.withLayerColours(Map.of(BASE, LayerColour.of(TURTLE_GREEN)));
        assertFalse(ColourRules.isLocked(model(coloured, SPECIES)));
        assertFalse(ColourRules.isLocked(model(genome(), SPECIES)));
    }

    @Test
    void savePresetSendsTheCurrentLayerColours() {
        ColourTry colourTry = new ColourTry();
        DinoData genome = genome();
        Map<VariantLayer, LayerColour> colours =
                Map.of(BASE, LayerColour.of(RED), BELLY, LayerColour.of(TURTLE_OLIVE));
        colourTry.set(colours, genome);

        SaveColourPresetPacket packet =
                ColourRules.presetPacket(7, model(colourTry.applyTo(genome), SPECIES));

        assertEquals(7, packet.containerId());
        assertEquals(colours, packet.colours());
    }

    @Test
    void aPresetClickLoadsItAsATry() {
        Map<VariantLayer, LayerColour> preset = Map.of(BELLY, LayerColour.of(TURTLE_GREEN));
        DriveData saved = DriveData.EMPTY.withColourPreset(EntityTypes.HORSE, preset);
        EditModel model = model(genome(), SPECIES, saved);
        ColourTry colourTry = new ColourTry();

        List<Map<VariantLayer, LayerColour>> presets =
                model.sources().drive().colourPresets(EntityTypes.HORSE);
        colourTry.set(presets.getFirst(), model.candidate());

        assertTrue(colourTry.isActive());
        assertEquals(preset, colourTry.colours(model.candidate()));
        assertTrue(model.candidate().layerColours().isEmpty());
    }

    @Test
    void thePresetListScrolls() {
        List<ColourRows.PresetRow> rows = new ArrayList<>();
        for (int i = 0; i < 5; i++) {
            rows.add(
                    new ColourRows.PresetRow(
                            i, Component.literal("Preset " + (i + 1)), ColourSwatch.WHITE, false));
        }
        ColourRows.PresetList list = new ColourRows.PresetList(index -> {});

        list.show(rows.subList(0, 2));
        assertFalse(list.scroll().canScroll());
        list.show(rows);
        assertTrue(list.scroll().canScroll());
    }

    @Test
    void aDonorSwatchPutsItsColourOnTheFirstListedLayer() {
        DinoData genome = genome();
        List<Integer> swatches =
                ColourRules.swatchColours(GeneTable.current().of(EntityTypes.TURTLE));
        assertEquals(List.of(TURTLE_GREEN, TURTLE_OLIVE), swatches);
        List<VariantLayer> targets = EditRules.donorSwatchLayers(genome, SPECIES);
        assertEquals(List.of(BASE, BELLY), targets);

        Map<VariantLayer, LayerColour> tried =
                ColourRules.swatchTry(Map.of(), targets, swatches.getFirst(), true);

        assertEquals(Map.of(BASE, LayerColour.of(TURTLE_GREEN)), tried);
        EditModel model = model(genome.withLayerColours(tried), SPECIES);
        assertEquals(EditVerdict.OK, model.verdict());
    }

    @Test
    void theSwapChangesTheFirstAndTheSecondLayer() {
        DinoData genome = genome();
        List<VariantLayer> targets = EditRules.donorSwatchLayers(genome, SPECIES);
        ColourTry colourTry = new ColourTry();
        assertFalse(colourTry.isSwapped());

        colourTry.swap();
        // The first swatch, swapped: it goes to the second layer.
        boolean toFirst = !colourTry.isSwapped();
        Map<VariantLayer, LayerColour> tried =
                ColourRules.swatchTry(Map.of(), targets, TURTLE_GREEN, toFirst);

        assertEquals(Map.of(BELLY, LayerColour.of(TURTLE_GREEN)), tried);
        assertEquals(EditVerdict.OK, model(genome.withLayerColours(tried), SPECIES).verdict());
        colourTry.swap();
        assertFalse(colourTry.isSwapped());
    }
}
