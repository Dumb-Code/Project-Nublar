package net.dumbcode.projectnublar.client.sequencer.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Function;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.AnimalCard;
import net.dumbcode.projectnublar.api.dinosaur.BaseSpecies;
import net.dumbcode.projectnublar.api.dinosaur.DNAData;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.DriveData;
import net.dumbcode.projectnublar.api.dinosaur.EditRules;
import net.dumbcode.projectnublar.api.dinosaur.EditVerdict;
import net.dumbcode.projectnublar.api.dinosaur.Gender;
import net.dumbcode.projectnublar.api.dinosaur.GenderChoice;
import net.dumbcode.projectnublar.api.dinosaur.HiddenColours;
import net.dumbcode.projectnublar.api.dinosaur.LayerColour;
import net.dumbcode.projectnublar.api.dinosaur.LayerPicks;
import net.dumbcode.projectnublar.api.dinosaur.LookRowsTest;
import net.dumbcode.projectnublar.api.dinosaur.Phenotype;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesProjection;
import net.dumbcode.projectnublar.api.dinosaur.VariantLayer;
import net.dumbcode.projectnublar.api.fossil.BiomeGroup;
import net.dumbcode.projectnublar.api.gene.GeneData;
import net.dumbcode.projectnublar.api.gene.GeneKind;
import net.dumbcode.projectnublar.api.gene.GeneTable;
import net.dumbcode.projectnublar.api.gene.Genes;
import net.dumbcode.projectnublar.config.EditGates;
import net.dumbcode.projectnublar.config.RiskCoefficients;
import net.dumbcode.projectnublar.data.SpeciesRegistry;
import net.dumbcode.projectnublar.gui.motion.ContrastLevel;
import net.dumbcode.projectnublar.gui.widget.ColourSwatch;
import net.dumbcode.projectnublar.gui.widget.EventMessage;
import net.dumbcode.projectnublar.gui.widget.RaisedPanel;
import net.dumbcode.projectnublar.gui.widget.ShareSlider;
import net.dumbcode.projectnublar.network.c2s.SaveColourPresetPacket;
import net.dumbcode.projectnublar.network.s2c.EditAnswerPayload;
import net.dumbcode.projectnublar.network.s2c.EditViewPayload;
import net.minecraft.client.InputType;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.util.ARGB;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import org.jetbrains.annotations.Nullable;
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
    private static final String EN_US = "/assets/projectnublar/lang/en_us.json";
    private static final VariantLayer BASE = VariantLayer.ownSet("base");
    private static final VariantLayer BELLY = VariantLayer.ownSet("belly");
    private static final VariantLayer STRIPES = VariantLayer.ownSet("stripes");
    private static final VariantLayer FEET = VariantLayer.ownSet("feet");
    private static final VariantLayer YELLOW = VariantLayer.ownSet("yellow");
    private static final int TURTLE_GREEN = 0x4E9E40;
    private static final int TURTLE_OLIVE = 0x8FA84A;
    private static final int RED = 0xFF0000;

    /** The colour that a layer is painted in. */
    private static final int PAINTED = 0x6D553C;

    /** The species: Base and Belly for both sexes, Stripes for males, eyelids listed by mistake. */
    static final BaseSpecies SPECIES =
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
    static DinoData genome() {
        DinoData genome = new DinoData();
        genome.setBaseDino(EntityTypes.HORSE);
        genome.setBasePercentage(90);
        genome.addEntity(new DinoData.EntityInfo(EntityTypes.TURTLE, null), 10);
        return genome;
    }

    static EditModel model(DinoData wish, BaseSpecies species) {
        return model(wish, species, DriveData.EMPTY);
    }

    private static EditModel model(DinoData wish, BaseSpecies species, DriveData extra) {
        return model(wish, species, extra, 0.8);
    }

    private static EditModel model(
            DinoData wish, BaseSpecies species, DriveData extra, double baseFraction) {
        DNAData base = new DNAData();
        base.setEntityType(EntityTypes.HORSE);
        base.setDnaPercentage(baseFraction);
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

    /** A model of a species with a Sorna and a Nublar look, on a drive with 80 % of the plains. */
    private static EditModel onThePlains(DinoData wish, DriveData extra) {
        List<String> variants = List.of(VariantLayer.OWN_SET, "sorna", "nublar");
        List<BaseSpecies.ColourLayer> layers = new ArrayList<>();
        for (String variant : variants) {
            for (String layer : List.of("base", "belly")) {
                layers.add(new BaseSpecies.ColourLayer(new VariantLayer(variant, layer), null));
            }
        }
        BaseSpecies twoLooks =
                new BaseSpecies(
                        true,
                        false,
                        false,
                        variants,
                        layers,
                        BaseSpecies.LookLists.NONE,
                        List.of(),
                        Map.of(),
                        List.of(),
                        LookRowsTest.setsOf(
                                new SpeciesData.Variant("sorna", "forest", "sorna"),
                                new SpeciesData.Variant("nublar", "plains", "nublar")),
                        null);
        DNAData plains = new DNAData();
        plains.setEntityType(EntityTypes.HORSE);
        plains.setDnaPercentage(0.3);
        plains.setBiomeGroup(BiomeGroup.PLAINS);
        return model(wish, twoLooks, extra.withSample(plains), 0.5);
    }

    /** A model of the species on a given drive, such as the drive that the server synced. */
    private static EditModel onDrive(DinoData wish, DriveData drive) {
        return EditModel.of(
                wish,
                new EditModel.Sources(
                        drive,
                        GeneTable.current(),
                        EditGates.DEFAULTS,
                        RiskCoefficients.DEFAULTS,
                        SPECIES,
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
        assertTrue(ColourRules.closesOnKey(true, colourBar()));
        assertFalse(ColourRules.closesOnKey(true, null));
        assertFalse(ColourRules.closesOnKey(false, colourBar()));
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
        ScreenRectangle wide = EditLayout.forFrame(false).preview;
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

    private static ColourRows.LayerList focusedLayers() {
        ColourRows.LayerList list = new ColourRows.LayerList(-1, key -> {});
        list.show(
                null,
                List.of(BASE, BELLY),
                Map.of(),
                BELLY,
                new ColourNotes(new TestFont(), -1),
                text -> 100 * text.length());
        list.visible = true;
        list.setFocused(true);
        list.updateKeyboardFocus(InputType.KEYBOARD_TAB);
        return list;
    }

    @Test
    void theKeyboardRowIsTheRowOfTheCursor() {
        ColourRows.LayerList list = focusedLayers();
        assertSame(list.rows().get(1), list.keyboardRow());
        assertNotNull(list.focusTip());
        assertEquals(ColourRules.layerName(null, BELLY), list.focusTip().text());
        assertEquals(new ScreenRectangle(0, 11, 81, 11), list.focusTip().row());
    }

    @Test
    void aRowThatIsNotCutGivesNoFocusTip() {
        ColourRows.LayerList list = focusedLayers();
        assertNotNull(list.focusTip());
        list.fitRows(text -> 1);
        assertNull(list.focusTip());
    }

    @Test
    void withTheMouseAsLastInputThereIsNoFocusTip() {
        ColourRows.LayerList list = focusedLayers();
        assertNotNull(list.focusTip());
        list.updateKeyboardFocus(InputType.MOUSE);
        assertNull(list.focusTip());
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
        ColourRows.LayerList list = new ColourRows.LayerList(-1, key -> {});
        ColourNotes notes = new ColourNotes(new TestFont(), -1);
        list.show(null, listed, Map.of(), BASE, notes, String::length);
        assertEquals(listed.size(), list.rows().size());
        assertTrue(list.scroll().canScroll());
        Component stripes = ColourRules.layerName(null, VariantLayer.ownSet("body-stripes"));
        assertEquals("Body stripes", stripes.getString());
    }

    /**
     * The row of a linked follower is greyed and names its lead under the pointer and for the
     * screen reader. While it is selected, the sliders say the same, and a lead's row stays plain.
     */
    @Test
    void aFollowerRowIsGreyedWithItsLead() {
        EditViewPayload view =
                new EditViewPayload(
                        3, 1, HiddenColours.NONE, Optional.empty(), Map.of(STRIPES, BELLY));
        Component linked =
                Component.translatable(
                        ColourControl.KEY + "linked_to", ColourRules.layerName(null, BELLY));
        ColourNotes notes = new ColourNotes(new TestFont(), -1);
        notes.follow(view, null, STRIPES, false);
        ColourRows.LayerList list = new ColourRows.LayerList(-1, key -> {});

        list.show(null, List.of(BASE, BELLY, STRIPES), Map.of(), STRIPES, notes, text -> 1);

        for (ColourRows.LayerRow row : list.rows()) {
            boolean follower = row.key().equals(STRIPES);
            assertEquals(follower, row.greyed(), row.key().toString());
            assertEquals(follower ? linked : null, row.cutText());
            assertEquals(
                    follower ? CommonComponents.joinForNarration(row.name(), linked) : row.name(),
                    row.narration());
        }
        // A name that is cut shows whole over the lead.
        list.show(null, List.of(STRIPES), Map.of(), STRIPES, notes, text -> text.length() * 100);
        assertEquals(
                CommonComponents.joinLines(ColourRules.layerName(null, STRIPES), linked),
                list.rows().getFirst().cutText());
        ColourControl.LayerTools tools = layerTools(1000, changes -> {});
        tools.follow(STRIPES, LayerColour.of(RED), PAINTED, notes.lock());
        Component tip = Component.translatable(ColourControl.KEY + "saturation.tip");
        assertEquals(CommonComponents.joinLines(tip, linked), tools.tooltip(0));
        notes.follow(view, null, BELLY, false);
        assertNull(notes.lock(), "the lead's tools are locked");
    }

    /**
     * A species with two links: each refusal names the lead that its answer names, never only the
     * lead of one link. An answer with no lead has a text of its own.
     */
    @Test
    void theLinkedRefusalNamesTheLeadOfTheAnswer() {
        VariantLayer crest = VariantLayer.ownSet("crest");
        EditView.open(3, answer -> {});
        try {
            EditView.accept(
                    new EditViewPayload(
                            3,
                            1,
                            HiddenColours.NONE,
                            Optional.empty(),
                            Map.of(STRIPES, BASE, crest, BELLY)));
            for (VariantLayer lead : List.of(BASE, BELLY)) {
                EditAnswerPayload refused =
                        new EditAnswerPayload(
                                3,
                                EditAnswerPayload.Request.EDIT,
                                1,
                                EditVerdict.COLOUR_LINKED_FOLLOWER,
                                lead.layer());

                Component reason =
                        ColourRules.serverAnswer(
                                refused, answer -> null, new ColourTry(), genome());

                assertEquals(ColourNotes.linkedTo(null, lead), reason);
            }
        } finally {
            EditView.clear();
        }
        assertEquals(
                Component.translatable(ColourControl.KEY + "refused.colour_linked_follower"),
                ColourRules.refusal(EditVerdict.COLOUR_LINKED_FOLLOWER));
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
        Map<VariantLayer, LayerColour> start =
                Map.of(BASE, LayerColour.of(RED), BELLY, LayerColour.of(TURTLE_OLIVE));
        List<Map<VariantLayer, LayerColour>> tries = new ArrayList<>();
        // The window puts each colour of the tools on the selected layer, Base here.
        ColourTools tools =
                new ColourTools(
                        ContrastLevel.STANDARD,
                        colour -> tries.add(ColourRules.withLayer(start, BASE, colour)));
        tools.place(0, 0, 90, 0, 100);
        tools.show(true, true);
        tools.follow(start.get(BASE), PAINTED);
        KeyEvent left = new KeyEvent(GLFW.GLFW_KEY_LEFT, 0, 0);

        for (int i = 0; i < ColourTools.SETTINGS.size(); i++) {
            assertTrue(tools.slider(i).keyPressed(left));
            LayerColour slid = tries.getLast().get(BASE);
            int[] percents = {
                slid.saturationPercent(), slid.opacityPercent(), slid.tintStrengthPercent()
            };
            for (int j = 0; j < percents.length; j++) {
                assertEquals(i == j ? 99 : 100, percents[j], "slider " + i + ", percent " + j);
            }
            assertEquals(RED, slid.rgb());
            assertEquals("99%", tools.value(i).getString());
            assertEquals(LayerColour.of(TURTLE_OLIVE), tries.getLast().get(BELLY));
        }
        tools.wheel().onClick(new MouseButtonEvent(41, 70, new MouseButtonInfo(0, 0)), false);
        LayerColour picked = tries.getLast().get(BASE);
        assertNotEquals(RED, picked.rgb());
        assertEquals(LayerColour.of(TURTLE_OLIVE), tries.getLast().get(BELLY));
        double hue = tools.wheel().hue();

        // The window follows the try: the wheel stays where the click put it, the fill follows.
        tools.follow(picked, PAINTED);

        assertEquals(hue, tools.wheel().hue(), 1e-9);
        assertEquals(ARGB.opaque(picked.rgb()), tools.fill().top());
        tools.reselect();
        tools.follow(LayerColour.of(TURTLE_OLIVE), PAINTED);
        assertEquals(ColourRules.hsv(TURTLE_OLIVE).hue(), tools.wheel().hue(), 1e-6);
        assertEquals(ARGB.opaque(TURTLE_OLIVE), tools.fill().top());
        assertEquals(LayerColour.of(RED), ColourRules.pick(LayerColour.UNSET, 0, 1, 1));
    }

    /** The layer turned white at the first move of a slider, as the tools started from white. */
    @Test
    void theFirstMoveOnALayerWithNoColourStartsFromItsPaintedColour() {
        List<LayerColour> changes = new ArrayList<>();
        ColourTools tools = new ColourTools(ContrastLevel.STANDARD, changes::add);
        tools.place(0, 0, 90, 0, 100);
        tools.show(true, true);
        KeyEvent left = new KeyEvent(GLFW.GLFW_KEY_LEFT, 0, 0);

        for (int i = 0; i < ColourTools.SETTINGS.size(); i++) {
            tools.follow(LayerColour.UNSET, PAINTED);
            assertEquals("100%", tools.value(i).getString());
            assertTrue(tools.slider(i).keyPressed(left));
            assertEquals(
                    ColourRules.withPercent(
                            LayerColour.of(PAINTED), ColourTools.SETTINGS.get(i), 99),
                    changes.getLast());
        }
        assertEquals(ColourRules.hsv(PAINTED).hue(), tools.wheel().hue(), 1e-6);
        assertEquals(ColourRules.hsv(PAINTED).value(), tools.strip().brightness(), 1e-6);
        assertEquals(ARGB.opaque(PAINTED), tools.fill().top());
    }

    /** The Tyrannosaurus layers on the stand-in animal. */
    private static EditModel tyrannosaurus() {
        BaseSpecies species =
                new BaseSpecies(
                        true,
                        false,
                        false,
                        List.of(VariantLayer.OWN_SET),
                        List.of(
                                new BaseSpecies.ColourLayer(BASE, null),
                                new BaseSpecies.ColourLayer(FEET, Gender.MALE),
                                new BaseSpecies.ColourLayer(YELLOW, Gender.MALE)));
        return model(horse(0), species);
    }

    @Test
    void aLayerOfOneSexShowsThatSexOnRandom() {
        EditModel random = tyrannosaurus();
        List<SpeciesProjection> before = List.copyOf(SpeciesRegistry.projections().values());
        var projection =
                new SpeciesProjection(
                        EntityType.getKey(EntityTypes.HORSE),
                        1.6F,
                        "",
                        List.of(
                                painted(FEET, Gender.MALE, PAINTED),
                                painted(FEET, Gender.FEMALE, RED),
                                painted(YELLOW, Gender.MALE, TURTLE_OLIVE),
                                painted(YELLOW, Gender.FEMALE, RED)));
        try {
            SpeciesRegistry.acceptProjections(List.of(projection));
            ColourControl.LayerTools tools = layerTools(100, changes -> {});
            for (VariantLayer key : List.of(FEET, YELLOW)) {
                assertTrue(ColourRules.layers(random).contains(key));
                tools.follow(random, key, LayerColour.UNSET, null);
                assertEquals(Gender.MALE, tools.previewGender(true));
                int expected = key.equals(FEET) ? PAINTED : TURTLE_OLIVE;
                assertEquals(expected, ColourRules.startRgb(random, key));
                assertEquals(ARGB.opaque(expected), tools.widgets.fill().top());
            }
        } finally {
            SpeciesRegistry.acceptProjections(before);
        }
    }

    @Test
    void aSharedLayerAndAClosedWindowShowThePreviewAsToday() {
        EditModel random = tyrannosaurus();
        ColourControl.LayerTools tools = layerTools(100, changes -> {});
        tools.follow(random, FEET, LayerColour.UNSET, null);
        assertEquals(Gender.MALE, tools.previewGender(true));
        assertNull(tools.previewGender(false));
        tools.follow(random, BASE, LayerColour.UNSET, null);
        assertNull(tools.previewGender(true));
        EditModel female =
                model(
                        horse(0).withGenderChoice(GenderChoice.FEMALE, true),
                        random.sources().base());
        assertNull(ColourRules.layerGender(female, FEET));
    }

    @Test
    void theGenderChoiceStaysRandom() {
        EditModel model = tyrannosaurus();
        DinoData candidate = model.candidate();
        Gender sex = ColourRules.layerGender(model, FEET);
        DinoData shown = PreviewSubject.shownGenome(candidate, model.sources(), sex);
        assertEquals(Gender.MALE, shown.gender());
        assertEquals(GenderChoice.RANDOM, shown.genderChoice());
        assertFalse(candidate.isGenderRolled());
        assertEquals(GenderChoice.RANDOM, candidate.genderChoice());
        assertEquals(candidate, model.candidate());
    }

    /** The sexes are painted differently, and the layers of both show while the sex is Random. */
    @Test
    void theWindowReadsThePaintedColourOfTheSexThatThePreviewShows() {
        List<SpeciesProjection> before = List.copyOf(SpeciesRegistry.projections().values());
        SpeciesProjection horse =
                new SpeciesProjection(
                        EntityType.getKey(EntityTypes.HORSE),
                        1.6F,
                        "",
                        List.of(
                                painted(BASE, Gender.FEMALE, TURTLE_GREEN),
                                painted(BASE, Gender.MALE, PAINTED),
                                painted(STRIPES, Gender.MALE, TURTLE_OLIVE)));
        DinoData noDonor = horse(0);
        EditModel random = model(noDonor, SPECIES);
        EditModel male = model(noDonor.withGenderChoice(GenderChoice.MALE, true), SPECIES);
        try {
            SpeciesRegistry.acceptProjections(List.of(horse));

            assertEquals(TURTLE_GREEN, ColourRules.startRgb(random, BASE));
            assertEquals(PAINTED, ColourRules.startRgb(male, BASE));
            assertEquals(TURTLE_OLIVE, ColourRules.startRgb(random, STRIPES));
            assertEquals(LayerColour.MAX_RGB, ColourRules.startRgb(random, null));
            SpeciesRegistry.clearProjections();
            assertEquals(LayerColour.MAX_RGB, ColourRules.startRgb(random, BASE));
        } finally {
            SpeciesRegistry.acceptProjections(before);
        }
    }

    /**
     * With a donor the preview shows its tint on a layer with no colour (D878), so the tools start
     * from the colour that the preview draws there: half a turtle tints the base with the turtle's
     * first swatch and the belly with its second, at a tint strength of 60 %, by the bake's maths
     * on the painted colour ({@code LayerTint}; with no median the texel keeps its own lightness).
     * The first move of a slider keeps that colour.
     */
    @Test
    void theFirstMoveOnALayerWithNoColourKeepsTheTintOfTheDonor() {
        List<SpeciesProjection> before = List.copyOf(SpeciesRegistry.projections().values());
        SpeciesProjection horse =
                new SpeciesProjection(
                        EntityType.getKey(EntityTypes.HORSE),
                        1.6F,
                        "",
                        List.of(painted(BASE, null, PAINTED), painted(BELLY, null, PAINTED)));
        EditModel half = model(horse(50), SPECIES);
        List<LayerColour> changes = new ArrayList<>();
        ColourTools tools = new ColourTools(ContrastLevel.STANDARD, changes::add);
        tools.place(0, 0, 90, 0, 100);
        tools.show(true, true);
        int tinted = 0x54633C;
        try {
            SpeciesRegistry.acceptProjections(List.of(horse));

            assertEquals(tinted, ColourRules.startRgb(half, BASE));
            assertEquals(0x65633C, ColourRules.startRgb(half, BELLY));
            tools.follow(LayerColour.UNSET, ColourRules.startRgb(half, BASE));
        } finally {
            SpeciesRegistry.acceptProjections(before);
        }

        assertEquals(ARGB.opaque(tinted), tools.fill().top());
        assertTrue(tools.slider(0).keyPressed(new KeyEvent(GLFW.GLFW_KEY_LEFT, 0, 0)));
        assertEquals(new LayerColour(tinted, 99, 100, 100), changes.getLast());
    }

    /** A horse genome with a turtle donor at a share, or with no donor at 0 %. */
    private static DinoData horse(int turtleShare) {
        DinoData genome = new DinoData();
        genome.setBaseDino(EntityTypes.HORSE);
        genome.setBasePercentage(100 - turtleShare);
        if (turtleShare > 0) {
            genome.addEntity(new DinoData.EntityInfo(EntityTypes.TURTLE, null), turtleShare);
        }
        return genome;
    }

    private static SpeciesProjection.LayerMedian painted(
            VariantLayer layer, @Nullable Gender sex, int rgb) {
        return new SpeciesProjection.LayerMedian(layer, sex, null, rgb);
    }

    @Test
    void aTryMarksUnappliedAndApplyClearsIt() {
        List<DinoData> sent = new ArrayList<>();
        ColourTry colourTry = new ColourTry();
        EditCandidate candidate =
                new EditCandidate(
                        wish -> model(wish, SPECIES),
                        colourTry.sending(recording(sent)),
                        refused -> {},
                        (stored, picks) -> stored.getBaseDino(),
                        base -> {});
        DinoData server = genome();
        candidate.follow(server, EditGates.DEFAULTS);
        assertFalse(colourTry.isActive());

        Map<VariantLayer, LayerColour> green = Map.of(BASE, LayerColour.of(TURTLE_GREEN));
        colourTry.set(green, candidate.model().candidate());
        assertTrue(colourTry.isActive());
        EditModel tried = model(colourTry.applyTo(candidate.model().candidate()), SPECIES);
        assertNull(ColourRules.apply(candidate, colourTry, new PresetSave(), tried));

        assertEquals(1, sent.size());
        assertEquals(LayerColour.of(TURTLE_GREEN), sent.getFirst().layerColour(BASE));
        assertTrue(colourTry.isAwaited());
        // One Apply at a time: a second one waits for the server's answer and sends nothing.
        assertEquals(
                ColourRules.WAITING,
                ColourRules.apply(candidate, colourTry, new PresetSave(), tried));
        assertEquals(1, sent.size());
        // A sync before the answer, as of another change, is neither an answer nor a refusal.
        DinoData other = server.copy();
        assertEquals(ColourTry.Answer.NONE, colourTry.follow(other));
        assertTrue(colourTry.isActive());
        assertTrue(colourTry.isAwaited());
        // The player goes on to try olive on the belly before the server accepts green.
        Map<VariantLayer, LayerColour> olive =
                Map.of(BASE, LayerColour.of(TURTLE_GREEN), BELLY, LayerColour.of(TURTLE_OLIVE));
        colourTry.set(olive, candidate.model().candidate());
        colourTry.answered(1, EditVerdict.OK, other);
        DinoData accepted = sent.getFirst().copy();
        candidate.follow(accepted, EditGates.DEFAULTS);

        assertEquals(ColourTry.Answer.ACCEPTED, colourTry.follow(accepted));
        assertFalse(colourTry.isAwaited());
        assertTrue(colourTry.isActive());
        assertEquals(olive, colourTry.colours(candidate.model().candidate()));
        // A try of the colours that the genome holds ends at once.
        colourTry.set(green, accepted);
        assertFalse(colourTry.isActive());
    }

    @Test
    void closingDropsATry() {
        ColourTry colourTry = new ColourTry();
        DinoData server = genome();
        colourTry.set(Map.of(BASE, LayerColour.of(RED)), server);

        // The page holds the try: syncs of the server keep it, and nothing sends it.
        assertEquals(ColourTry.Answer.NONE, colourTry.follow(server.copy()));
        assertEquals(
                ColourTry.Answer.NONE, colourTry.answered(1, EditVerdict.TOO_MANY_EDITS, server));
        assertTrue(colourTry.isActive());
        assertFalse(colourTry.isAwaited());
        assertTrue(server.layerColours().isEmpty());
        // Closing the screen drops the page and its try; WidgetSpritesClientGameTest#checkColour
        // closes and reopens the real screen with a try and finds the genome and no badge.
    }

    @Test
    void aRefusedApplyKeepsTheTryAndGivesItsReason() {
        List<DinoData> sent = new ArrayList<>();
        ColourTry colourTry = new ColourTry();
        EditCandidate candidate =
                new EditCandidate(
                        wish -> model(wish, SPECIES),
                        colourTry.sending(recording(sent)),
                        refused -> {},
                        (stored, picks) -> stored.getBaseDino(),
                        base -> {});
        DinoData server = genome();
        candidate.follow(server, EditGates.DEFAULTS);

        // The screen's check refuses red while the colour gene is locked: nothing is sent.
        colourTry.set(Map.of(BASE, LayerColour.of(RED)), candidate.model().candidate());
        EditModel red = model(colourTry.applyTo(candidate.model().candidate()), SPECIES);
        assertEquals(EditVerdict.COLOUR_LOCKED, red.verdict());
        assertEquals(
                Component.translatable(ColourControl.KEY + "refused.colour_locked"),
                ColourRules.apply(candidate, colourTry, new PresetSave(), red));
        assertTrue(sent.isEmpty());
        assertTrue(colourTry.isActive());

        // The server refuses a sent try: it sends why and syncs its old genome again.
        Map<VariantLayer, LayerColour> green = Map.of(BASE, LayerColour.of(TURTLE_GREEN));
        colourTry.set(green, candidate.model().candidate());
        EditModel tried = model(colourTry.applyTo(candidate.model().candidate()), SPECIES);
        assertNull(ColourRules.apply(candidate, colourTry, new PresetSave(), tried));
        assertEquals(1, sent.size());
        DinoData again = server.copy();
        candidate.follow(again, EditGates.DEFAULTS);

        assertEquals(ColourTry.Answer.NONE, colourTry.follow(again));
        assertEquals(
                ColourTry.Answer.REFUSED, colourTry.answered(1, EditVerdict.TOO_MANY_EDITS, again));
        assertEquals(ColourRules.NO_SLOT, ColourRules.refusal(EditVerdict.TOO_MANY_EDITS));
        assertTrue(colourTry.isActive());
        assertEquals(green, colourTry.colours(candidate.model().candidate()));
        // The sent colours stand for the server's genome until its answer; the next refresh goes
        // back.
        candidate.follow(again, EditGates.DEFAULTS);
        assertTrue(candidate.model().candidate().layerColours().isEmpty());
        // A refusal of another edit packet, with no colours sent, is not the try's.
        assertEquals(
                ColourTry.Answer.NONE, colourTry.answered(2, EditVerdict.TOO_MANY_EDITS, again));
        assertEquals(green, colourTry.colours(candidate.model().candidate()));
    }

    /**
     * Apply B over a stored A, then a try back to A while B waits: no sync of another submission
     * drops that try, and B's acceptance keeps it, as it differs from B.
     */
    @Test
    void aTryBackToTheStoredColoursSurvivesWhileApplyWaits() {
        List<DinoData> sent = new ArrayList<>();
        ColourTry colourTry = new ColourTry();
        EditCandidate candidate =
                new EditCandidate(
                        wish -> model(wish, SPECIES),
                        colourTry.sending(recording(sent)),
                        refused -> {},
                        (stored, picks) -> stored.getBaseDino(),
                        base -> {});
        Map<VariantLayer, LayerColour> stored = Map.of(BASE, LayerColour.of(TURTLE_GREEN));
        DinoData server = genome().withLayerColours(stored);
        candidate.follow(server, EditGates.DEFAULTS);
        Map<VariantLayer, LayerColour> olive = Map.of(BASE, LayerColour.of(TURTLE_OLIVE));
        colourTry.set(olive, candidate.model().candidate());
        EditModel tried = model(colourTry.applyTo(candidate.model().candidate()), SPECIES);
        assertNull(ColourRules.apply(candidate, colourTry, new PresetSave(), tried));
        assertTrue(colourTry.isAwaited());

        colourTry.set(stored, candidate.model().candidate());
        assertTrue(colourTry.isActive(), "a try of the stored colours ends while olive waits");
        DinoData again = server.copy();
        candidate.follow(again, EditGates.DEFAULTS);
        assertEquals(ColourTry.Answer.NONE, colourTry.follow(again));
        assertTrue(colourTry.isActive(), "a sync of another submission dropped the try");
        assertTrue(colourTry.isAwaited());
        colourTry.answered(1, EditVerdict.OK, again);
        DinoData accepted = sent.getFirst().copy();
        candidate.follow(accepted, EditGates.DEFAULTS);

        assertEquals(ColourTry.Answer.ACCEPTED, colourTry.follow(accepted));
        assertFalse(colourTry.isAwaited());
        assertEquals(stored, colourTry.colours(candidate.model().candidate()));
    }

    @Test
    void everyRefusalHasItsOwnText() throws IOException {
        Map<String, String> texts = new HashMap<>();
        try (InputStream stream = ColourControlTest.class.getResourceAsStream(EN_US)) {
            assertNotNull(stream, EN_US + " is missing from the test classpath");
            Language.loadFromJson(stream, texts::put);
        }
        assertNull(ColourRules.refusal(EditVerdict.OK));
        for (EditVerdict verdict : EditVerdict.values()) {
            if (verdict != EditVerdict.OK) {
                Component reason = ColourRules.refusal(verdict);
                assertNotNull(reason, verdict.name());
                String key = ((TranslatableContents) reason.getContents()).getKey();
                assertTrue(texts.containsKey(key), verdict + " has no text: " + key);
            }
        }
        for (String key : List.of("waiting", "hidden.none", "hidden.colour")) {
            assertTrue(texts.containsKey(ColourControl.KEY + key), key);
        }
        assertEquals("Linked to %s", texts.get(ColourControl.KEY + "linked_to"));
        assertEquals("Too close: %s and %s", texts.get(ColourControl.KEY + "too_close"));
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
                ColourRules.presetPacket(
                        7, EntityTypes.HORSE, model(colourTry.applyTo(genome), SPECIES), 12, 3);

        assertEquals(7, packet.containerId());
        assertSame(EntityTypes.HORSE, packet.base());
        assertEquals(colours, packet.colours());
        assertEquals(12, packet.viewVersion());
        assertEquals(3, packet.request());
    }

    @Test
    void aPresetClickLoadsItAsATry() {
        Map<VariantLayer, LayerColour> preset = Map.of(BELLY, LayerColour.of(TURTLE_GREEN));
        DriveData saved = DriveData.EMPTY.withColourPreset(EntityTypes.HORSE, preset);
        EditModel model = model(genome(), SPECIES, saved);
        ColourTry colourTry = new ColourTry();

        Map<VariantLayer, LayerColour> loaded = ColourRules.preset(model, false, 0);
        colourTry.set(loaded, model.candidate());

        assertEquals(preset, loaded);
        assertTrue(colourTry.isActive());
        assertEquals(preset, colourTry.colours(model.candidate()));
        assertTrue(model.candidate().layerColours().isEmpty());
        assertNull(ColourRules.preset(model, true, 0));
        assertNull(ColourRules.preset(model, false, 1));
    }

    /**
     * Below 100 % DNA the window and the preview show the variant of the drive's biomes, the
     * plains' Nublar here. Random gives each layer of the species a colour, and "Save preset" takes
     * those of the shown variant; with none there is nothing to save.
     */
    @Test
    void savePresetTakesTheColoursOfTheShownVariantOnly() {
        VariantLayer sornaBase = new VariantLayer("sorna", "base");
        VariantLayer nublarBase = new VariantLayer("nublar", "base");
        VariantLayer nublarBelly = new VariantLayer("nublar", "belly");
        LayerColour red = LayerColour.of(RED);
        LayerColour olive = LayerColour.of(TURTLE_OLIVE);
        DinoData random =
                genome().withLayerColours(
                                Map.of(sornaBase, olive, nublarBase, red, nublarBelly, olive));
        DinoData unseen = genome().withLayerColours(Map.of(sornaBase, olive));

        SaveColourPresetPacket packet =
                ColourRules.presetPacket(
                        7, EntityTypes.HORSE, onThePlains(random, DriveData.EMPTY), 12, 3);

        assertEquals(Map.of(nublarBase, red, nublarBelly, olive), packet.colours());
        assertTrue(PresetSave.isEmpty(onThePlains(unseen, DriveData.EMPTY)));
    }

    /**
     * A preset saved on the Sorna look loads on the layers of the shown Nublar look, by name. A
     * colour that the preset has for the shown layer itself goes first, and a preset with no layer
     * of the window loads nothing.
     */
    @Test
    void aPresetOfAnotherVariantLoadsOnTheShownOne() {
        VariantLayer sornaBase = new VariantLayer("sorna", "base");
        VariantLayer sornaBelly = new VariantLayer("sorna", "belly");
        VariantLayer nublarBase = new VariantLayer("nublar", "base");
        VariantLayer nublarBelly = new VariantLayer("nublar", "belly");
        LayerColour red = LayerColour.of(RED);
        LayerColour olive = LayerColour.of(TURTLE_OLIVE);
        LayerColour green = LayerColour.of(TURTLE_GREEN);
        DriveData saved =
                DriveData.EMPTY
                        .withColourPreset(
                                EntityTypes.HORSE, Map.of(sornaBase, red, sornaBelly, olive))
                        .withColourPreset(
                                EntityTypes.HORSE, Map.of(sornaBase, red, nublarBase, green))
                        .withColourPreset(
                                EntityTypes.HORSE, Map.of(new VariantLayer("sorna", "crest"), red));

        EditModel shown = onThePlains(genome(), saved);

        assertEquals(
                Map.of(nublarBase, red, nublarBelly, olive), ColourRules.preset(shown, false, 0));
        assertEquals(Map.of(nublarBase, green), ColourRules.preset(shown, false, 1));
        assertNull(ColourRules.preset(shown, false, 2));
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

        list.show(rows.subList(0, 2), String::length);
        assertFalse(list.scroll().canScroll());
        list.show(rows, String::length);
        assertTrue(list.scroll().canScroll());
    }

    @Test
    void eachDonorsSwatchesHaveTheirOwnPlace() {
        int pair = EffectPanel.swatchesWidth(2);
        int room = EffectPanel.swatchRoom(2);
        assertEquals(9, pair);
        // Two donor parts of 1 px each, 3 px apart, on a 60 px bar.
        int first = EffectPanel.swatchesLeft(0, 1, 2, -2, 60, room);
        int second = EffectPanel.swatchesLeft(3, 1, 2, first + pair, 60, 0);
        assertEquals(0, first);
        assertTrue(second >= first + pair + 1, "the second donor's swatches overlap the first");
        // A big turtle part and then a small mooshroom part at the bar's end: both pairs show.
        int turtle = EffectPanel.swatchesLeft(0, 55, 2, -2, 60, room);
        int mooshroom = EffectPanel.swatchesLeft(57, 3, 2, turtle + pair, 60, 0);
        assertTrue(turtle != EffectPanel.NO_ROOM && mooshroom != EffectPanel.NO_ROOM);
        assertTrue(mooshroom >= turtle + pair + 1, "the mooshroom's swatches overlap");
        assertTrue(mooshroom + pair <= 60, "the mooshroom's swatches pass the bar");
        // A wide part keeps its swatches at its end; a bar too short for all of them shows none.
        assertEquals(30 - pair, EffectPanel.swatchesLeft(10, 20, 2, -2, 60, 0));
        assertEquals(EffectPanel.NO_ROOM, EffectPanel.swatchesLeft(0, 5, 2, -2, 15, room));
    }

    @Test
    void theLayerListSkipsABaseThatTheSpeciesLacks() {
        BaseSpecies noBase =
                new BaseSpecies(
                        true,
                        false,
                        false,
                        List.of(VariantLayer.OWN_SET),
                        List.of(
                                new BaseSpecies.ColourLayer(BELLY, null),
                                new BaseSpecies.ColourLayer(STRIPES, null)));
        DinoData genome = genome();

        assertEquals(List.of(BELLY, STRIPES), ColourRules.layers(model(genome, noBase)));
        List<VariantLayer> targets = EditRules.donorSwatchLayers(genome, noBase);
        assertEquals(List.of(BELLY, STRIPES), targets);
        Map<VariantLayer, LayerColour> tried =
                ColourRules.swatchTry(Map.of(), targets, TURTLE_GREEN, true);
        assertEquals(EditVerdict.OK, model(genome.withLayerColours(tried), noBase).verdict());
    }

    @Test
    void noSliderHandleTouchesALabel() {
        ColourTools tools = new ColourTools(ContrastLevel.STANDARD, changes -> {});
        tools.place(0, 0, 90, 4, 101);
        tools.show(true, true);
        // Window rows of the three names and the "Hidden" note below the last track.
        int[] textTops = {101, 114, 127, 141};
        for (int index = 0; index < ColourTools.SETTINGS.size(); index++) {
            ShareSlider slider = tools.slider(index);
            for (int percent : List.of(0, 100)) {
                slider.setValue(percent);
                int left = ShareSlider.handleLeft(slider.getWidth(), percent);
                assertTrue(left >= 0 && left + 2 <= slider.getWidth());
                assertEquals(textTops[index] + 9, slider.getY());
                assertEquals(3, slider.handleHeight());
                int bottom = slider.getY() + slider.handleHeight();
                assertTrue(bottom < textTops[index + 1], "text below slider " + index);
                int grabEnd = bottom + 1;
                int x = slider.getX() + left;
                assertFalse(slider.isMouseOver(x, grabEnd - 8));
                for (int y = grabEnd - 7; y < grabEnd; y++) {
                    assertTrue(slider.isMouseOver(x, y), "grab row " + y);
                }
                assertFalse(slider.isMouseOver(x, grabEnd));
            }
        }
    }

    @Test
    void aSliderNameTakesNoRowOfASlider() {
        int names = 0;
        for (int y = -2; y < 3 * ColourTools.SLIDER_PITCH + 10; y++) {
            int name = ColourTools.nameAt(y);
            assertFalse(name >= 0 && ColourTools.isOnSliderRow(y), "row " + y);
            names += name >= 0 ? 1 : 0;
        }
        assertEquals(0, ColourTools.nameAt(0));
        assertEquals(1, ColourTools.nameAt(ColourTools.SLIDER_PITCH + 4));
        assertEquals(2, ColourTools.nameAt(2 * ColourTools.SLIDER_PITCH + 4));
        assertEquals(3 * 9, names, "each name has nine rows above its track");
        // A click on the second name, just under the first slider, does not move that slider.
        List<LayerColour> changes = new ArrayList<>();
        ColourTools tools = new ColourTools(ContrastLevel.STANDARD, changes::add);
        tools.place(0, 0, 90, 0, 100);
        tools.show(true, true);
        tools.follow(LayerColour.of(RED), PAINTED);
        for (int row = 0; row < 3; row++) {
            int y = 100 + ColourTools.SLIDER_PITCH + row;
            MouseButtonEvent onName = new MouseButtonEvent(20, y, new MouseButtonInfo(0, 0));
            assertFalse(tools.slider(0).isMouseOver(20, y), "row " + y);
            assertFalse(tools.slider(0).mouseClicked(onName, false), "row " + y);
            assertEquals(1, ColourTools.nameAt(y - 100));
        }
        assertTrue(changes.isEmpty());
        assertTrue(tools.slider(0).isMouseOver(20, 100 + ColourTools.SLIDER_PITCH - 1));
    }

    /**
     * A slider's name ends 1 px left of the handle at 100 %: a full share's handle covers no
     * letter, and a longer name is cut and shows whole on hover (playtest P9). The window is the
     * same in the wide and the 320 px layout.
     */
    @Test
    void aSliderNameEndsLeftOfTheHandleAtAFullShare() {
        ColourTools tools = new ColourTools(ContrastLevel.STANDARD, changes -> {});
        int nameLeft = 4;
        tools.place(0, 0, 90, nameLeft, 100);
        for (int i = 0; i < ColourTools.SETTINGS.size(); i++) {
            ShareSlider slider = tools.slider(i);
            int handle = slider.getX() + ShareSlider.handleLeft(slider.getWidth(), 100);
            assertEquals(handle - 1, nameLeft + ColourTools.NAME_ROOM, "slider " + i);
        }
    }

    /**
     * D920: each slider does one thing, and the hover text of its name and of its own room says
     * which, after the whole of a cut name and before the reason of a locked window.
     */
    @Test
    void eachSliderHasItsOwnTip() {
        ColourControl.LayerTools tools = layerTools(1000, changes -> {});
        tools.follow(BELLY, LayerColour.of(RED), PAINTED, null);
        List<String> keys = List.of("saturation.tip", "opacity.tip", "tint.tip");
        List<Component> tips = new ArrayList<>();
        for (int i = 0; i < keys.size(); i++) {
            tips.add(Component.translatable(ColourControl.KEY + keys.get(i)));
            assertRowsShow(tips.get(i), tools, i);
        }
        assertNull(tools.tooltip(-1));
        assertNull(tools.tooltip(keys.size() * ColourTools.SLIDER_PITCH));

        ColourControl.LayerTools narrow = layerTools(12, changes -> {});
        narrow.widgets.place(0, 0, 90, 4, 101);
        narrow.widgets.show(true, true);
        for (int i = 0; i < keys.size(); i++) {
            Component name = ColourTools.SETTINGS.get(i).label();
            Component fullTip = CommonComponents.joinLines(name, tips.get(i));
            assertTrue(narrow.names.get(i).cut());
            assertRowsShow(fullTip, narrow, i);
            ShareSlider slider = narrow.widgets.slider(i);
            for (int y = slider.getY() - 3; y < slider.getY(); y++) {
                assertTrue(slider.isMouseOver(5, y));
                assertEquals(fullTip, narrow.tooltip(y - 101), "name in grab margin at " + y);
            }
        }
        assertNull(narrow.tooltip(141 - 101), "the notes row has its own tooltip");
        tools.follow(BELLY, LayerColour.of(RED), PAINTED, ColourRules.NO_SLOT);
        for (int i = 0; i < keys.size(); i++) {
            Component locked = CommonComponents.joinLines(tips.get(i), ColourRules.NO_SLOT);
            assertRowsShow(locked, tools, i);
        }
        assertSame(tools.tooltip(0), tools.tooltip(0), "a new text in each frame is split again");
    }

    private static ColourControl.LayerTools layerTools(
            int nameRoom, Consumer<LayerColour> onChange) {
        return new ColourControl.LayerTools(
                ContrastLevel.STANDARD, new TestFont(), nameRoom, onChange);
    }

    private static void assertRowsShow(
            Component expected, ColourControl.LayerTools tools, int slider) {
        for (int row = 0; row < ColourTools.SLIDER_PITCH; row++) {
            int y = slider * ColourTools.SLIDER_PITCH + row;
            assertEquals(expected, tools.tooltip(y), "row " + y);
        }
    }

    /**
     * D920: nothing is under the base layer, so it is always solid. Its opacity slider takes no
     * input and shows 100 %, and the other tools keep the opacity that its colour holds.
     */
    @Test
    void theOpacitySliderIsLockedOnTheBase() {
        List<LayerColour> changes = new ArrayList<>();
        ColourControl.LayerTools layerTools = layerTools(1000, changes::add);
        ColourTools tools = layerTools.widgets;
        tools.place(0, 0, 90, 0, 100);
        tools.show(true, true);
        LayerColour faint = new LayerColour(RED, 80, 40, 60);
        int index = ColourTools.SETTINGS.indexOf(ColourRules.Setting.OPACITY);
        ShareSlider opacity = tools.slider(index);
        KeyEvent left = new KeyEvent(GLFW.GLFW_KEY_LEFT, 0, 0);

        layerTools.follow(BASE, faint, PAINTED, null);

        for (int i = 0; i < ColourTools.SETTINGS.size(); i++) {
            assertEquals(i != index, tools.slider(i).isActive(), "slider " + i);
        }
        assertFalse(opacity.keyPressed(left));
        assertFalse(
                opacity.mouseClicked(
                        new MouseButtonEvent(
                                opacity.getX() + 10, opacity.getY() + 2, new MouseButtonInfo(0, 0)),
                        false));
        assertTrue(changes.isEmpty());
        assertEquals(100, opacity.value());
        assertEquals("100%", tools.value(index).getString());
        assertEquals(
                Component.translatable(ColourControl.KEY + "opacity.base"),
                layerTools.tooltip(index * ColourTools.SLIDER_PITCH));
        assertTrue(tools.slider(0).keyPressed(left));
        assertEquals(new LayerColour(RED, 79, 40, 60), changes.getLast());
        tools.wheel().onClick(new MouseButtonEvent(41, 70, new MouseButtonInfo(0, 0)), false);
        assertEquals(40, changes.getLast().opacityPercent());

        // A base with no colour yet holds opacity 0: its first colour is solid, not see-through.
        layerTools.follow(BASE, LayerColour.UNSET, PAINTED, null);
        tools.wheel().onClick(new MouseButtonEvent(41, 70, new MouseButtonInfo(0, 0)), false);
        assertEquals(100, changes.getLast().opacityPercent());

        // The same colour on another layer: the slider is free and shows its own opacity.
        layerTools.follow(BELLY, faint, PAINTED, null);

        assertEquals(40, opacity.value());
        assertEquals("40%", tools.value(index).getString());
        assertTrue(opacity.keyPressed(left));
        assertEquals(39, changes.getLast().opacityPercent());
    }

    /**
     * Apply, then the donor of the applied swatch leaves before the server's sync: the release
     * waits for the Apply's genome, as the server can store other colours than the sent ones, and
     * Apply stays off until it went. It goes out in the refresh that takes that genome, without the
     * swatch, and Apply and Save preset come back on (F3, F4, final fix 4).
     */
    @Test
    void aReleaseWhileAnApplyWaitsGoesOutAfterItsGenomeLands() {
        List<DinoData> sent = new ArrayList<>();
        ColourTry colourTry = new ColourTry();
        EditCandidate candidate =
                new EditCandidate(
                        wish -> model(wish, SPECIES),
                        colourTry.sending(recording(sent)),
                        refused -> {},
                        (stored, picks) -> stored.getBaseDino(),
                        base -> {});
        DinoData server = genome();
        candidate.follow(server, EditGates.DEFAULTS);
        colourTry.set(Map.of(BASE, LayerColour.of(TURTLE_GREEN)), candidate.model().candidate());
        EditModel tried = model(colourTry.applyTo(candidate.model().candidate()), SPECIES);
        assertNull(ColourRules.apply(candidate, colourTry, new PresetSave(), tried));
        assertTrue(colourTry.isAwaited());

        Object slider = new Object();
        DinoData.EntityInfo turtle = new DinoData.EntityInfo(EntityTypes.TURTLE, null);
        DinoData atZero =
                EditModel.withDonorShare(
                        candidate.model().candidate(), turtle, 0, EditGates.DEFAULTS);
        candidate.change(slider, atZero);
        candidate.change(slider, candidate.model().withoutEmptyDonors());
        assertFalse(candidate.release(slider), "the release went out while the Apply waited");
        assertEquals(1, sent.size());
        DinoData saved = sent.getFirst().copy();
        colourTry.answered(1, EditVerdict.OK, server);
        assertEquals(ColourTry.Answer.ACCEPTED, colourTry.follow(saved));
        assertFalse(colourTry.isActive(), "the applied swatch stays as a try");
        assertTrue(candidate.waitsForApply(), "the release went before the candidate followed");
        assertEquals(
                ColourRules.WAITING,
                ColourRules.apply(candidate, colourTry, new PresetSave(), tried));

        candidate.follow(saved, EditGates.DEFAULTS);

        assertEquals(2, sent.size());
        assertTrue(sent.getLast().layerColours().isEmpty(), "the leaving donor kept its swatch");
        assertFalse(candidate.waitsForApply());
        assertFalse(ColourRules.isBusy(colourTry, new PresetSave()));
        assertFalse(colourTry.isActive());
    }

    /**
     * Apply, then a change of the player, then the donor of the applied swatch leaves before the
     * server's sync: the release waits for the Apply's genome, and as it goes out the try drops the
     * swatch that it dropped and keeps the player's newer change, which still waits for Apply.
     */
    @Test
    void theReleaseAfterAnApplyDropsTheAppliedSwatchFromTheTryAndKeepsANewerChange() {
        List<DinoData> sent = new ArrayList<>();
        ColourTry colourTry = new ColourTry();
        EditCandidate candidate =
                new EditCandidate(
                        wish -> model(wish, SPECIES),
                        colourTry.sending(recording(sent)),
                        refused -> {},
                        (stored, picks) -> stored.getBaseDino(),
                        base -> {});
        DinoData server = genome();
        candidate.follow(server, EditGates.DEFAULTS);
        colourTry.set(Map.of(BASE, LayerColour.of(TURTLE_GREEN)), candidate.model().candidate());
        EditModel tried = model(colourTry.applyTo(candidate.model().candidate()), SPECIES);
        assertNull(ColourRules.apply(candidate, colourTry, new PresetSave(), tried));
        Map<VariantLayer, LayerColour> newer =
                Map.of(BASE, LayerColour.of(TURTLE_GREEN), BELLY, LayerColour.of(RED));
        colourTry.set(newer, candidate.model().candidate());

        Object slider = new Object();
        DinoData.EntityInfo turtle = new DinoData.EntityInfo(EntityTypes.TURTLE, null);
        DinoData atZero =
                EditModel.withDonorShare(
                        candidate.model().candidate(), turtle, 0, EditGates.DEFAULTS);
        candidate.change(slider, atZero);
        candidate.change(slider, candidate.model().withoutEmptyDonors());
        assertFalse(candidate.release(slider));
        DinoData saved = sent.getFirst().copy();
        colourTry.answered(1, EditVerdict.OK, server);
        assertEquals(ColourTry.Answer.ACCEPTED, colourTry.follow(saved));
        assertEquals(newer, colourTry.colours(candidate.model().candidate()));
        int version = colourTry.version();

        candidate.follow(saved, EditGates.DEFAULTS);

        assertTrue(sent.getLast().layerColours().isEmpty(), "the leaving donor kept its swatch");
        assertEquals(
                Map.of(BELLY, LayerColour.of(RED)),
                colourTry.colours(candidate.model().candidate()));
        assertTrue(colourTry.version() > version, "the preview did not follow the try");
        DinoData landed = sent.getLast().copy();
        colourTry.answered(2, EditVerdict.OK, server);
        candidate.follow(landed, EditGates.DEFAULTS);
        colourTry.follow(landed);
        assertTrue(colourTry.isActive(), "the newer change waits for Apply");
        assertEquals(
                Map.of(BELLY, LayerColour.of(RED)),
                colourTry.colours(candidate.model().candidate()));
    }

    /**
     * After speed, a sure Male and an applied Base colour on a drive with three edit slots, the
     * accepted Apply shows "3 of 3 edits used" in place of the older "2 of 3" of the Male pick
     * (playtest P6). Other answers show nothing.
     */
    @Test
    void anAcceptedApplyShowsTheNewCountOfTheEditSlots() {
        DriveData clones =
                DriveData.EMPTY
                        .withHatch(EntityTypes.HORSE)
                        .withHatch(EntityTypes.HORSE)
                        .withHatch(EntityTypes.HORSE);
        EditCandidate candidate =
                new EditCandidate(
                        wish -> model(wish, SPECIES, clones),
                        (wish, viewVersion) -> 0,
                        reason -> {},
                        (stored, picks) -> stored.getBaseDino(),
                        base -> {});
        DinoData applied = genome().withGenderChoice(GenderChoice.MALE, true);
        applied.setGeneValue(Genes.byName("speed"), 5);
        applied = applied.withLayerColours(Map.of(BASE, LayerColour.of(TURTLE_GREEN)));
        candidate.follow(applied, EditGates.DEFAULTS);

        Component used = ColourRules.accepted(ColourTry.Answer.ACCEPTED, candidate);

        assertNotNull(used);
        TranslatableContents text = (TranslatableContents) used.getContents();
        assertEquals(GeneGrid.KEY + "used", text.getKey());
        assertEquals(List.of(3, 3), List.of(text.getArgs()));
        assertNull(ColourRules.accepted(ColourTry.Answer.NONE, candidate));
        assertNull(ColourRules.accepted(ColourTry.Answer.REFUSED, candidate));
    }

    /**
     * At 60 % DNA a Male that the Sequencer stored stays (the lead's rule: below 70 % the server
     * refuses a Male or Female only when it changes the stored choice), and a donor swatch goes on
     * with the colour gene locked. Apply checks the try as the release does, with the stored
     * choice, and sends it (F5, F8).
     */
    @Test
    void applyTakesADonorSwatchBesideAStoredMaleBelowTheEditThreshold() {
        List<DinoData> sent = new ArrayList<>();
        EditCandidate candidate =
                new EditCandidate(
                        wish -> model(wish, SPECIES, DriveData.EMPTY, 0.6),
                        recording(sent),
                        refused -> {},
                        (stored, picks) -> stored.getBaseDino(),
                        base -> {});
        candidate.follow(genome().withGenderChoice(GenderChoice.MALE, false), EditGates.DEFAULTS);
        ColourTry colourTry = new ColourTry();
        colourTry.set(Map.of(BASE, LayerColour.of(TURTLE_GREEN)), candidate.model().candidate());
        EditModel tried =
                model(
                        colourTry.applyTo(candidate.model().candidate()),
                        SPECIES,
                        DriveData.EMPTY,
                        0.6);
        assertEquals(EditVerdict.EDIT_BELOW_THRESHOLD, tried.verdict());

        assertNull(ColourRules.apply(candidate, colourTry, new PresetSave(), tried));

        assertEquals(1, sent.size());
        assertEquals(LayerColour.of(TURTLE_GREEN), sent.getFirst().layerColour(BASE));
    }

    /**
     * The server refuses an edit that the screen's check passed while no Apply waits: the reason
     * shows, as the release went back to the stored genome (F3), and the refusal of the waiting
     * Apply's send ends its wait. An accepted edit shows nothing. A save's answer shows "Preset
     * saved" or its reason only for the waiting save (F1.5b Task 16).
     */
    @Test
    void everyRefusedEditShowsItsReason() {
        ColourTry colourTry = new ColourTry();
        PresetSave presetSave = new PresetSave();
        Function<EditAnswerPayload, Component> presetAnswered =
                answer -> presetSave.answered(answer.number(), answer.verdict());
        EditAnswerPayload edit =
                answer(EditAnswerPayload.Request.EDIT, EditVerdict.TOO_MANY_DONORS);
        EditAnswerPayload save =
                answer(EditAnswerPayload.Request.PRESET, EditVerdict.COLOUR_LOCKED);
        Component donors = ColourRules.refusal(EditVerdict.TOO_MANY_DONORS);

        assertEquals(donors, ColourRules.serverAnswer(edit, presetAnswered, colourTry, genome()));
        colourTry.sending(recording(new ArrayList<>())).send(genome(), 0);
        colourTry.sent(Map.of(BASE, LayerColour.of(TURTLE_GREEN)));
        assertEquals(donors, ColourRules.serverAnswer(edit, presetAnswered, colourTry, genome()));
        assertFalse(colourTry.isAwaited(), "the refused edit left the Apply waiting");
        EditAnswerPayload accepted = answer(EditAnswerPayload.Request.EDIT, EditVerdict.OK);
        assertNull(ColourRules.serverAnswer(accepted, presetAnswered, colourTry, genome()));
        assertNull(ColourRules.serverAnswer(save, presetAnswered, colourTry, genome()));
        EditModel shown =
                model(
                        genome().withLayerColours(Map.of(BASE, LayerColour.of(TURTLE_GREEN))),
                        SPECIES);
        assertNotNull(presetSave.start(7, shown));
        assertEquals(
                ColourRules.refusal(EditVerdict.COLOUR_LOCKED),
                ColourRules.serverAnswer(save, presetAnswered, colourTry, genome()));
        assertFalse(presetSave.isWaiting());
    }

    /** The server's answer of number 1 to a packet of the menu 3. */
    private static EditAnswerPayload answer(
            EditAnswerPayload.Request request, EditVerdict verdict) {
        return new EditAnswerPayload(3, request, 1, verdict, "");
    }

    /** A send of the page that records each wish; returns the send's number, 1 for the first. */
    private static EditCandidate.Send recording(List<DinoData> sent) {
        return (wish, viewVersion) -> {
            sent.add(wish);
            return sent.size();
        };
    }

    /** A try with no colour is no preset: Save preset sends nothing and starts no wait (F14). */
    @Test
    void anEmptyTryIsNotSavedAsAPreset() {
        EditModel empty = model(genome(), SPECIES);
        EditModel coloured =
                model(
                        genome().withLayerColours(Map.of(BASE, LayerColour.of(TURTLE_GREEN))),
                        SPECIES);
        PresetSave save = new PresetSave();

        assertTrue(PresetSave.isEmpty(empty));
        assertFalse(PresetSave.isEmpty(coloured));
        assertNull(save.start(7, empty));
        assertFalse(save.isWaiting());
        assertNotNull(save.start(7, coloured));
    }

    @Test
    void aSecondSaveWaitsForTheFirst() {
        EditModel shown =
                model(
                        genome().withLayerColours(Map.of(BASE, LayerColour.of(TURTLE_GREEN))),
                        SPECIES);
        PresetSave save = new PresetSave();

        assertNotNull(save.start(7, shown));
        assertNull(save.start(7, shown), "a second save went out before the first landed");
        assertTrue(save.isWaiting());
        // The server's refusal ends the wait; a refusal with no save waiting changes nothing.
        assertNotNull(save.answered(1, EditVerdict.COLOUR_LOCKED));
        assertFalse(save.isWaiting());
        assertNull(save.answered(1, EditVerdict.COLOUR_LOCKED));
        assertNotNull(save.start(7, shown));
    }

    @Test
    void aWaitingSaveHoldsApplyAndAWaitingApplyHoldsSave() {
        List<DinoData> sent = new ArrayList<>();
        EditCandidate candidate =
                new EditCandidate(
                        wish -> model(wish, SPECIES),
                        recording(sent),
                        refused -> {},
                        (stored, picks) -> stored.getBaseDino(),
                        base -> {});
        DinoData server = genome();
        candidate.follow(server, EditGates.DEFAULTS);
        ColourTry colourTry = new ColourTry();
        PresetSave save = new PresetSave();
        colourTry.set(Map.of(BASE, LayerColour.of(TURTLE_GREEN)), candidate.model().candidate());
        EditModel tried = model(colourTry.applyTo(candidate.model().candidate()), SPECIES);
        assertNotNull(save.start(7, tried));

        assertTrue(ColourRules.isBusy(colourTry, save));
        assertEquals(ColourRules.WAITING, ColourRules.apply(candidate, colourTry, save, tried));
        assertTrue(sent.isEmpty());
        assertNotNull(save.answered(1, EditVerdict.COLOUR_LOCKED));
        assertFalse(ColourRules.isBusy(colourTry, save));
        assertNull(ColourRules.apply(candidate, colourTry, save, tried));

        assertTrue(ColourRules.isBusy(colourTry, save), "a waiting Apply leaves Save on");
    }

    /**
     * Apply, a refusal before the server's sync, Apply again: the candidate is still the sent
     * genome, so nothing goes out and no wait starts; after the sync Apply sends again.
     */
    @Test
    void aRetryBeforeTheResyncStartsNoWait() {
        List<DinoData> sent = new ArrayList<>();
        ColourTry colourTry = new ColourTry();
        EditCandidate candidate =
                new EditCandidate(
                        wish -> model(wish, SPECIES),
                        colourTry.sending(recording(sent)),
                        refused -> {},
                        (stored, picks) -> stored.getBaseDino(),
                        base -> {});
        DinoData server = genome();
        candidate.follow(server, EditGates.DEFAULTS);
        PresetSave save = new PresetSave();
        colourTry.set(Map.of(BASE, LayerColour.of(TURTLE_GREEN)), candidate.model().candidate());
        EditModel tried = model(colourTry.applyTo(candidate.model().candidate()), SPECIES);
        assertNull(ColourRules.apply(candidate, colourTry, save, tried));
        assertEquals(
                ColourTry.Answer.REFUSED,
                colourTry.answered(1, EditVerdict.TOO_MANY_EDITS, server));

        assertEquals(ColourRules.WAITING, ColourRules.apply(candidate, colourTry, save, tried));
        assertEquals(1, sent.size());
        assertFalse(colourTry.isAwaited(), "a wait started for a packet that never went out");
        assertTrue(colourTry.isActive());
        DinoData again = server.copy();
        candidate.follow(again, EditGates.DEFAULTS);
        colourTry.follow(again);
        EditModel retried = model(colourTry.applyTo(candidate.model().candidate()), SPECIES);
        assertNull(ColourRules.apply(candidate, colourTry, save, retried));
        assertEquals(2, sent.size());
        assertTrue(colourTry.isAwaited());
    }

    @Test
    void theEventMessageSitsBesideTheOpenColourWindow() {
        ScreenRectangle window = EditLayout.colourWindow();
        for (boolean narrow : new boolean[] {false, true}) {
            EditLayout layout = EditLayout.forFrame(narrow);
            assertEquals(layout.messageCentre, layout.messageCentreX(false, 80));
            // "Preset saved" is about 76 px; the narrow room beside the window is 104 px.
            for (int width : new int[] {40, 76, 100}) {
                int left = layout.messageCentreX(true, width) - width / 2;
                ScreenRectangle body =
                        new ScreenRectangle(
                                left, EditLayout.MESSAGE_TOP, width, EventMessage.HEIGHT);
                assertFalse(body.intersects(window), "narrow " + narrow + ", width " + width);
                assertTrue(body.right() <= layout.besideColour.right());
            }
        }
    }

    @Test
    void theDonorSwatchesFollowTheListOrderWithTheFixedBaseVariant() {
        VariantLayer sornaBase = new VariantLayer("sorna", "base");
        VariantLayer nublarSpots = new VariantLayer("nublar", "spots");
        BaseSpecies twoSets =
                new BaseSpecies(
                        true,
                        false,
                        false,
                        List.of("sorna", "nublar"),
                        List.of(
                                new BaseSpecies.ColourLayer(sornaBase, null),
                                new BaseSpecies.ColourLayer(
                                        new VariantLayer("nublar", "base"), null),
                                new BaseSpecies.ColourLayer(nublarSpots, null)));
        Phenotype look =
                new Phenotype(
                        Optional.of("nublar"),
                        Optional.empty(),
                        Optional.of(new LayerPicks(Map.of("base", "sorna"), List.of(nublarSpots))));
        EditModel model = model(ChoiceList.phenotype(genome(), look), twoSets);

        List<VariantLayer> listed = ColourRules.layers(model);

        assertEquals(List.of(sornaBase, nublarSpots), listed);
        assertEquals(listed, EditRules.donorSwatchLayers(model.candidate(), twoSets));
        assertEquals(
                ColourRules.layers(model(genome(), SPECIES)).subList(0, 2),
                EditRules.donorSwatchLayers(genome(), SPECIES));
    }

    @Test
    void aDonorSwatchPutsItsColourOnTheFirstListedLayer() {
        DinoData genome = genome();
        List<Integer> swatches =
                ColourRules.swatchColours(GeneTable.current().of(EntityTypes.TURTLE), null);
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

    /**
     * A swap stays while a donor has two swatches. It ends when the Turtle gives way to a Parrot
     * whose gene data has no colour: the swap mark hides, so the swap may not go on unseen.
     */
    @Test
    void theSwapEndsWhenNoDonorHasTwoSwatches() {
        GeneData turtle = GeneTable.current().of(EntityTypes.TURTLE);
        GeneData parrot = new GeneData(Map.of(), Map.of("green", List.of()));
        GeneTable.publishLoaded(Map.of(EntityTypes.TURTLE, turtle, EntityTypes.PARROT, parrot));
        DinoData parrotMix = new DinoData();
        parrotMix.setBaseDino(EntityTypes.HORSE);
        parrotMix.setBasePercentage(90);
        parrotMix.addEntity(new DinoData.EntityInfo(EntityTypes.PARROT, "green"), 10);
        ColourTry colourTry = new ColourTry();
        colourTry.swap();

        assertTrue(ColourRules.followSwap(colourTry, model(genome(), SPECIES)));
        assertTrue(colourTry.isSwapped(), "the swap ended while the Turtle has two swatches");
        assertFalse(ColourRules.followSwap(colourTry, model(parrotMix, SPECIES)));
        assertFalse(colourTry.isSwapped(), "the swap goes on with its mark hidden");
        assertTrue(ColourRules.followSwap(colourTry, model(genome(), SPECIES)));
        assertFalse(colourTry.isSwapped(), "the swap came back with the Turtle");
    }

    /** The Silverfish has no card, because it has no diet: its stone grey coat gives its set. */
    @Test
    void aDonorWithNoCardSetShowsTheSetOfItsGeneData() {
        int dim = 0xFF112233;
        GeneData silverfish = new GeneData(Map.of(), Map.of("base", List.of(0x7F7F7F)));
        AnimalCard plain = new AnimalCard(AnimalCard.Diet.OMNIVORE);
        ColourSwatch stone = new ColourSwatch(0xFF7F7F7F, 0xFF5F5F5F, 0xFF454545);

        assertEquals(stone, ColourRules.donorColours(null, silverfish, null, dim));
        assertEquals(stone, ColourRules.donorColours(null, silverfish, plain, dim));
        assertEquals(
                new ColourSwatch(dim, dim, dim),
                ColourRules.donorColours(null, new GeneData(Map.of(), Map.of()), null, dim));
    }

    /** Fixed advances, so a name fits or is cut without the game's glyphs. */
    static final class TestFont extends Font {
        TestFont() {
            super(null);
        }

        @Override
        public int width(FormattedText text) {
            return text.getString().length() * 6;
        }

        @Override
        public int width(String text) {
            return text.length() * 6;
        }
    }
}
