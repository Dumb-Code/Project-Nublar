package net.dumbcode.projectnublar.client.sequencer.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.BaseSpecies;
import net.dumbcode.projectnublar.api.dinosaur.CrestLook;
import net.dumbcode.projectnublar.api.dinosaur.DNAData;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.DriveData;
import net.dumbcode.projectnublar.api.dinosaur.EditContext;
import net.dumbcode.projectnublar.api.dinosaur.EditRules;
import net.dumbcode.projectnublar.api.dinosaur.EditVerdict;
import net.dumbcode.projectnublar.api.dinosaur.Gender;
import net.dumbcode.projectnublar.api.dinosaur.GenderChoice;
import net.dumbcode.projectnublar.api.dinosaur.HiddenColours;
import net.dumbcode.projectnublar.api.dinosaur.LayerColour;
import net.dumbcode.projectnublar.api.dinosaur.LayerPicks;
import net.dumbcode.projectnublar.api.dinosaur.LookChoice;
import net.dumbcode.projectnublar.api.dinosaur.LookRowsTest;
import net.dumbcode.projectnublar.api.dinosaur.NamedVariant;
import net.dumbcode.projectnublar.api.dinosaur.Phenotype;
import net.dumbcode.projectnublar.api.dinosaur.SkinData;
import net.dumbcode.projectnublar.api.dinosaur.SkinModel;
import net.dumbcode.projectnublar.api.dinosaur.SkinSet;
import net.dumbcode.projectnublar.api.dinosaur.SkinSets;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesLayers;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesProjection;
import net.dumbcode.projectnublar.api.dinosaur.VariantLayer;
import net.dumbcode.projectnublar.api.fossil.BiomeGroup;
import net.dumbcode.projectnublar.api.gene.GeneData;
import net.dumbcode.projectnublar.api.gene.GeneTable;
import net.dumbcode.projectnublar.api.gene.Genes;
import net.dumbcode.projectnublar.config.EditGates;
import net.dumbcode.projectnublar.config.RiskCoefficients;
import net.dumbcode.projectnublar.data.SpeciesRegistry;
import net.dumbcode.projectnublar.gui.widget.ColourSwatch;
import net.dumbcode.projectnublar.network.s2c.EditViewPayload;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.minecraft.client.InputType;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.DyeColor;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.lwjgl.glfw.GLFW;

/**
 * The Phenotype list. The Variant row: the base set and the variants, then the named variants
 * (D800) at 100 % DNA; the biome's variant with no pick, which the preview shows too (D811); and
 * the entry that the drive keeps closed. The layer rows: only layers with a file for the model that
 * the animal draws. The skin sets come from the species sync and the named variants from a view
 * that the screen takes ({@link EditView}), through the page's one way to build the facts ({@code
 * EditPage.baseSpecies}). A unit test has no dinosaur of the mod, so the horse stands in as the
 * base species, and a stand-in builds its facts in place of {@code BaseSpecies.of}.
 */
class ChoiceListTest {
    private static final EditGates GATES = EditGates.DEFAULTS;
    private static final UUID DRIVE_ID = UUID.fromString("00000000-0000-0000-0000-00000000e025");

    /** The two swatch colours of the turtle. */
    private static final int GREEN = 0x4E9E40;

    private static final int OLIVE = 0x8FA84A;
    private static final ColourSwatch DIM = new ColourSwatch(0xFF808080, 0xFF808080, 0xFF808080);

    /** The id of the open screen's menu. */
    private static final int MENU = 7;

    /** The Sorna variant of the test species, of the forest. */
    private static final SpeciesData.Variant SORNA =
            new SpeciesData.Variant("sorna", "forest", "sorna");

    /** The Nublar variant of the test species, of the plains. */
    private static final SpeciesData.Variant NUBLAR =
            new SpeciesData.Variant("nublar", "plains", "nublar");

    private static final List<SpeciesData.Variant> VARIANTS = List.of(SORNA, NUBLAR);

    private static EntityType<?> base;

    /** The candidate that the shown list last changed, as the page's host takes it. */
    private DinoData changed = new DinoData();

    private Map<EntityType<?>, GeneData> loadedBefore = Map.of();

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
        base = EntityTypes.HORSE;
    }

    /** The turtle gives aggression, the wolf social: a drive with both has them isolated. */
    @BeforeEach
    void publishTheTestTable() {
        this.loadedBefore = GeneTable.loaded().animals();
        GeneTable.publishLoaded(
                Map.of(
                        EntityTypes.TURTLE,
                        new GeneData(Map.of(gene("aggression"), 50.0), Map.of()),
                        EntityTypes.WOLF,
                        new GeneData(Map.of(gene("social"), 40.0), Map.of())));
    }

    @AfterEach
    void putTheLoadedAnimalsBack() {
        GeneTable.publishLoaded(this.loadedBefore);
        EditView.clear();
        SpeciesRegistry.clearProjections();
    }

    private ChoiceList.Layers focusedLayers() {
        ChoiceList.Layers layers = shownLayers(model(genome(), drive(100, Map.of()), VARIANTS));
        layers.setFocused(true);
        layers.updateKeyboardFocus(InputType.KEYBOARD_ARROW);
        layers.fitRows(text -> 100 * text.length());
        // The Pigment row stands between Variant and Base and has a tip of its own.
        int base = rowNames(layers).indexOf(label(BaseSpecies.BASE_LAYER));
        for (int i = 0; i < base && layers.keyboardRow() != layers.rows().get(base); i++) {
            assertTrue(layers.keyPressed(new KeyEvent(GLFW.GLFW_KEY_DOWN, 0, 0)));
        }
        return layers;
    }

    @Test
    void theKeyboardRowIsTheRowOfTheCursor() {
        ChoiceList.Layers layers = focusedLayers();
        int baseIndex = rowNames(layers).indexOf(label(BaseSpecies.BASE_LAYER));
        assertTrue(baseIndex > 0);
        assertSame(layers.rows().get(baseIndex), layers.keyboardRow());
        assertNotNull(layers.focusTip());
        assertSame(layers.rows().get(baseIndex).cutText(), layers.focusTip().text());
    }

    @Test
    void aRowThatIsNotCutGivesNoFocusTip() {
        ChoiceList.Layers layers = focusedLayers();
        assertNotNull(layers.focusTip());
        layers.fitRows(text -> 1);
        assertNull(layers.focusTip());
    }

    @Test
    void withTheMouseAsLastInputThereIsNoFocusTip() {
        ChoiceList.Layers layers = focusedLayers();
        assertNotNull(layers.focusTip());
        layers.updateKeyboardFocus(InputType.MOUSE);
        assertNull(layers.focusTip());
    }

    /**
     * Below 100 % DNA the row shows the variant of the largest biome share of the drive's DNA, not
     * a pick: the one that synthesis prints ({@code EditRules.biomeVariant}).
     */
    @Test
    void theVariantRowShowsTheBiomeVariantBelowFullDna() {
        EditModel model = model(genome(), drive(90, Map.of(BiomeGroup.PLAINS, 0.9)), VARIANTS);

        assertEquals("nublar", VariantPicks.shownVariant(model.candidate(), model.sources()));
        assertEquals(cycled(label("nublar")), tagOfRow(model));
        assertTrue(variantRow(shownLayers(model)).greyed(), "the row moves below 100 % DNA");

        EditModel forest = model(genome(), drive(90, Map.of(BiomeGroup.FOREST, 0.9)), VARIANTS);
        assertEquals("sorna", VariantPicks.shownVariant(forest.candidate(), forest.sources()));
    }

    /** The preview and the row read one function, so they never show two variants. */
    @Test
    void thePreviewShowsTheRowsVariant() {
        EditModel model = model(genome(), drive(90, Map.of(BiomeGroup.PLAINS, 0.9)), VARIANTS);

        DinoData shown = PreviewSubject.shownGenome(model.candidate(), model.sources());

        assertEquals(
                VariantPicks.shownVariant(model.candidate(), model.sources()),
                shown.lookChoices().phenotype().modelVariant());
        assertEquals("nublar", shown.lookChoices().phenotype().modelVariant());
        assertTrue(model.candidate().lookChoices().phenotype().variant().isEmpty(), "the wish");

        Map<BiomeGroup, Double> tie = Map.of(BiomeGroup.PLAINS, 0.5, BiomeGroup.FOREST, 0.5);
        EditModel equal = model(genome(), drive(90, tie), VARIANTS);
        DinoData both = PreviewSubject.shownGenome(equal.candidate(), equal.sources());
        assertEquals(
                VariantLayer.OWN_SET,
                VariantPicks.shownVariant(equal.candidate(), equal.sources()));
        assertEquals(VariantLayer.OWN_SET, both.lookChoices().phenotype().modelVariant());
    }

    /** Before the species sync the client knows no variant, so the row shows the base set. */
    @Test
    void withNoViewTheRowShowsTheOwnSet() {
        DriveData drive = drive(90, Map.of(BiomeGroup.PLAINS, 0.9));
        SpeciesRegistry.clearProjections();
        EditModel model = modelOf(genome(), drive, EditView.current());

        assertEquals(List.of(VariantLayer.OWN_SET), model.sources().base().variants());
        assertEquals(
                VariantLayer.OWN_SET,
                VariantPicks.shownVariant(model.candidate(), model.sources()));
        assertEquals(label(VariantLayer.OWN_SET), tagOfRow(model));
    }

    /**
     * At 100 % DNA the row starts on the base set and cycles the variants, then the named variants,
     * then the base set again.
     */
    @Test
    void namedVariantsFollowTheVariantsAtFullDna() {
        DinoData genome = genome();
        List<String> picks = new ArrayList<>();
        for (int i = 0; i < 5; i++) {
            EditModel model = model(genome, drive(100, Map.of()), VARIANTS, List.of(blue()));
            genome = clickVariantRow(model);
            Phenotype look = genome.lookChoices().phenotype();
            picks.add(look.namedVariant().orElse(look.modelVariant()));
        }

        assertEquals(List.of("sorna", "nublar", "blue", "", "sorna"), picks);
    }

    /**
     * A species that lists one variant has two sets: the row goes to the variant and back to the
     * base set, which is a pick then, so the biome does not decide any more.
     */
    @Test
    void fromAListedVariantTheRowGoesBackToTheBaseSet() {
        DriveData forest = drive(100, Map.of(BiomeGroup.FOREST, 1.0));
        DinoData sorna =
                ChoiceList.pick(
                        model(genome(), forest, List.of(SORNA)), LookChoice.PHENOTYPE, "sorna");
        EditModel on = model(sorna, forest, List.of(SORNA));
        assertFalse(variantRow(shownLayers(on)).greyed(), "the row does not move");

        DinoData back = clickVariantRow(on);

        assertEquals(Optional.of(""), back.lookChoices().phenotype().variant());
        EditModel shown = model(back, forest, List.of(SORNA));
        assertEquals("", VariantPicks.shownVariant(shown.candidate(), shown.sources()));
        assertEquals(cycled(label("")), tagOfRow(shown));
        assertEquals("sorna", clickVariantRow(shown).lookChoices().phenotype().modelVariant());
    }

    /** With no pick the biome decides at 100 % DNA too, and the row shows its set. */
    @Test
    void theVariantRowShowsTheBiomeVariantAtFullDnaWithNoPick() {
        DriveData plains = drive(100, Map.of(BiomeGroup.PLAINS, 1.0));
        EditModel model = model(genome(), plains, VARIANTS);

        assertEquals("nublar", VariantPicks.shownVariant(model.candidate(), model.sources()));
        assertEquals(
                "nublar",
                PreviewSubject.shownGenome(model.candidate(), model.sources())
                        .lookChoices()
                        .phenotype()
                        .modelVariant());
        DinoData picked = ChoiceList.pick(model, LookChoice.PHENOTYPE, "");
        EditModel basePicked = model(picked, plains, VARIANTS);
        assertEquals("", VariantPicks.shownVariant(picked, basePicked.sources()));
    }

    /**
     * Every combination of body, crest and head quills of a male raptor can be made by the Variant
     * row and the layer rows, and the server takes it: a Nublar body with the Sorna crest, a bald
     * Sorna male and the others.
     */
    @Test
    void eachOfTheEightMaleLooksOfBodyCrestAndQuillsCanBePickedAndPassesTheServerCheck() {
        VariantLayer quills = new VariantLayer("sorna", "quills");
        DriveData drive = drive(100, Map.of()).withHatch(base).withHatch(base, "sorna");
        List<SpeciesData.Variant> raptor = List.of(LookRowsTest.SORNA);
        EditContext server =
                new EditContext(
                        drive,
                        GeneTable.current(),
                        GATES,
                        facts(LookRowsTest.setsOf(LookRowsTest.SORNA), List.of()));
        Set<List<Object>> looks = new HashSet<>();
        for (String body : List.of("", "sorna")) {
            VariantLayer otherCrest = new VariantLayer(body.isEmpty() ? "sorna" : "", "crest");
            for (boolean hasOtherCrest : new boolean[] {false, true}) {
                for (boolean hasQuills : new boolean[] {false, true}) {
                    DinoData look =
                            ChoiceList.pick(
                                    model(male(), drive, raptor), LookChoice.PHENOTYPE, body);
                    if (hasOtherCrest) {
                        look = ChoiceList.toggle(model(look, drive, raptor), otherCrest);
                    }
                    if (hasQuills
                            != ChoiceList.order(model(look, drive, raptor)).contains(quills)) {
                        look = ChoiceList.toggle(model(look, drive, raptor), quills);
                    }

                    EditModel made = model(look, drive, raptor);
                    List<VariantLayer> order = ChoiceList.order(made);
                    assertEquals(hasOtherCrest, order.contains(otherCrest), order.toString());
                    assertEquals(hasQuills, order.contains(quills), order.toString());
                    assertTrue(order.contains(new VariantLayer(body, "stripes")), "the body");
                    assertEquals(
                            EditVerdict.OK,
                            EditRules.check(look, server, male()),
                            order.toString());
                    assertTrue(made.isSendable(genome()), "the screen refuses " + order);
                    looks.add(List.of(body, Set.copyOf(order)));
                }
            }
        }
        assertEquals(8, looks.size(), looks.toString());
    }

    /**
     * The first layer pick starts from the whole set as the animal draws it, with its own crest in
     * the body. It also picks the shown set, here the one of the badlands, whose model it fits.
     */
    @Test
    void turningOnAMixedLookAddsNoSecondCrest() {
        DriveData badlands =
                drive(100, Map.of(BiomeGroup.BADLANDS, 1.0))
                        .withHatch(base)
                        .withHatch(base, "sorna");
        EditModel whole = model(male(), badlands, List.of(LookRowsTest.SORNA));

        DinoData bald = ChoiceList.toggle(whole, new VariantLayer("sorna", "quills"));

        Phenotype look = bald.lookChoices().phenotype();
        assertEquals(
                List.of(new VariantLayer("sorna", "belly"), new VariantLayer("sorna", "stripes")),
                look.layers().orElseThrow().order());
        assertEquals(Optional.of("sorna"), look.variant(), "the picks name no model");
    }

    /**
     * On the Nublar model lie the fitted crests of two sets: the second takes the first's place.
     */
    @Test
    void pickingTheOtherCrestReplacesTheFirst() {
        List<SpeciesData.Variant> threeSets = List.of(LookRowsTest.SORNA, LookRowsTest.ISLA);
        DriveData drive =
                drive(100, Map.of())
                        .withHatch(base)
                        .withHatch(base, "sorna")
                        .withHatch(base, "isla");
        VariantLayer sornaCrest = new VariantLayer("sorna", "crest");
        VariantLayer islaCrest = new VariantLayer("isla", "crest");
        VariantLayer quills = new VariantLayer("sorna", "quills");
        DinoData first = ChoiceList.toggle(model(male(), drive, threeSets), sornaCrest);
        first = ChoiceList.toggle(model(first, drive, threeSets), quills);

        DinoData second = ChoiceList.toggle(model(first, drive, threeSets), islaCrest);

        assertEquals(
                List.of(
                        VariantLayer.ownSet("belly"),
                        VariantLayer.ownSet("stripes"),
                        islaCrest,
                        quills),
                ChoiceList.order(model(second, drive, threeSets)));
        assertEquals(EditVerdict.OK, model(second, drive, threeSets).verdict());
    }

    /**
     * The stripes of both raptors are two rows. A click on one never turns the other off, and the
     * server takes the look with both (D811).
     */
    @Test
    void theStripesOfBothRaptorsCanBeOnTogether() {
        BaseSpecies facts = LookRowsTest.shippedFacts("velociraptor");
        DriveData drive = hatchedDrive(facts);
        DinoData whole = wearing("", GenderChoice.MALE);
        VariantLayer own = VariantLayer.ownSet("stripes");
        VariantLayer sorna = new VariantLayer("sorna", "stripes");
        List<VariantLayer> before = ChoiceList.order(modelOf(whole, drive, facts));
        assertTrue(before.contains(own), before.toString());

        DinoData both = ChoiceList.toggle(modelOf(whole, drive, facts), sorna);

        List<VariantLayer> expected = new ArrayList<>(before);
        expected.add(sorna);
        EditModel after = modelOf(both, drive, facts);
        assertEquals(expected, ChoiceList.order(after));
        assertEquals(EditVerdict.OK, after.verdictAgainst(whole));
        expected.remove(own);
        DinoData one = ChoiceList.toggle(after, own);
        assertEquals(expected, ChoiceList.order(modelOf(one, drive, facts)));
    }

    /**
     * The Base row goes to another variant only when that one has a base for the shown model: it
     * stands still for the raptor, whose sets have a model each, and moves where all sets share
     * one.
     */
    @Test
    void theBaseRowGoesOnlyToAVariantWithABaseForTheModel() {
        DriveData drive =
                drive(100, Map.of())
                        .withHatch(base)
                        .withHatch(base, "sorna")
                        .withHatch(base, "nublar");
        Component name = label(BaseSpecies.BASE_LAYER);

        EditModel ownModels = model(male(), drive, List.of(LookRowsTest.SORNA));
        assertTrue(rowNamed(shownLayers(ownModels), name).greyed(), "the raptor's base moves");

        ChoiceList.Layers oneModel = shownLayers(model(male(), drive, VARIANTS));
        assertFalse(rowNamed(oneModel, name).greyed(), "the base does not move");
        assertTrue(oneModel.keyPressed(new KeyEvent(GLFW.GLFW_KEY_TAB, 0, 0))); // Pigment
        assertTrue(oneModel.keyPressed(new KeyEvent(GLFW.GLFW_KEY_TAB, 0, 0))); // Base
        assertTrue(oneModel.keyPressed(new KeyEvent(GLFW.GLFW_KEY_ENTER, 0, 0)));
        LayerPicks picks = this.changed.lookChoices().phenotype().layers().orElseThrow();
        assertEquals(Map.of("base", "sorna"), picks.fixedLayers());
    }

    /**
     * With the colour gene locked a donor swatch lies on the base and on the belly. The first layer
     * pick takes the artist's order, where another layer lies under the belly of these animals, so
     * the belly is no swatch layer any more and its colour goes. The click itself stands: the
     * server takes the genome. With the colour gene isolated the belly keeps its colour.
     */
    @Test
    void aPatternClickWithADonorSwatchOnTheBellyTurnsTheLayerOff() {
        giveTheTurtleSwatches();
        VariantLayer body = VariantLayer.ownSet(BaseSpecies.BASE_LAYER);
        VariantLayer belly = VariantLayer.ownSet("belly");
        Map<VariantLayer, LayerColour> swatches =
                Map.of(body, LayerColour.of(GREEN), belly, LayerColour.of(OLIVE));
        for (String species : List.of("gallimimus", "dilophosaurus")) {
            BaseSpecies facts = LookRowsTest.shippedFacts(species);
            for (GenderChoice sex : List.of(GenderChoice.MALE, GenderChoice.FEMALE)) {
                String where = species + " " + sex;
                DinoData painted =
                        withTurtle(genome().withGenderChoice(sex, true)).withLayerColours(swatches);
                DriveData locked = hatchedDrive(facts);
                EditModel before = modelOf(painted, locked, facts);
                assertEquals(EditVerdict.OK, before.verdict(), where + " before the click");
                assertNotEquals(
                        belly,
                        ChoiceList.order(before).getFirst(),
                        where + ": the belly lies lowest");
                VariantLayer pattern = patternsOf(before).getLast();

                DinoData off = ChoiceList.toggle(before, pattern);

                EditModel after = modelOf(off, locked, facts);
                assertEquals(EditVerdict.OK, after.verdictAgainst(painted), where);
                assertFalse(ChoiceList.order(after).contains(pattern), where + ": it is on");
                assertEquals(Map.of(body, LayerColour.of(GREEN)), off.layerColours(), where);

                DriveData free = locked.withSample(allFishColours());
                DinoData kept = ChoiceList.toggle(modelOf(painted, free, facts), pattern);
                assertEquals(swatches, kept.layerColours(), where + ", the colour gene isolated");
                assertEquals(
                        EditVerdict.OK, modelOf(kept, free, facts).verdictAgainst(painted), where);
            }
        }
    }

    /**
     * With the colour gene locked a donor swatch lies on the base and the belly of the shown set. A
     * click on the Variant row goes to the next set, also the one of a named variant: the swatch
     * colours of the old set go and the server takes the genome.
     */
    @Test
    void aVariantClickWithADonorSwatchOnTheShownSetGoesToTheNextOne() {
        giveTheTurtleSwatches();
        DriveData drive = drive(100, Map.of());
        List<NamedVariant> named = List.of(blue());
        DinoData genome = withTurtle(genome());
        List<String> picks = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            String set =
                    VariantPicks.shownVariant(
                            genome, model(genome, drive, VARIANTS, named).sources());
            DinoData painted =
                    genome.withLayerColours(
                            Map.of(
                                    new VariantLayer(set, BaseSpecies.BASE_LAYER),
                                    LayerColour.of(GREEN),
                                    new VariantLayer(set, "belly"),
                                    LayerColour.of(OLIVE)));
            EditModel before = model(painted, drive, VARIANTS, named);
            assertEquals(EditVerdict.OK, before.verdict(), "before the click on " + set);

            genome = clickVariantRow(before);

            Phenotype look = genome.lookChoices().phenotype();
            picks.add(look.namedVariant().orElse(look.modelVariant()));
            assertEquals(
                    EditVerdict.OK,
                    model(genome, drive, VARIANTS, named).verdictAgainst(painted),
                    "the click from " + set);
            assertEquals(Map.of(), genome.layerColours(), "colours of the set " + set);
        }
        assertEquals(List.of("sorna", "nublar", "blue", ""), picks);
    }

    /**
     * With the colour gene locked a donor swatch lies on the base and on the second layer of a
     * picked look, or on the second layer of the sex. A click on another sex gives other swatch
     * layers. The colour that has no place there goes, and the server takes the click. The male
     * Triceratops has no belly, so its second swatch layer is one that the female does not have.
     */
    @Test
    void aSexClickWithADonorSwatchOnALayerThatChangesIsTakenByTheServer() {
        giveTheTurtleSwatches();
        VariantLayer body = VariantLayer.ownSet(BaseSpecies.BASE_LAYER);
        for (String species : List.of("gallimimus", "dilophosaurus", "triceratops")) {
            BaseSpecies facts = LookRowsTest.shippedFacts(species);
            DriveData drive = hatchedDrive(facts);
            for (GenderChoice from : List.of(GenderChoice.MALE, GenderChoice.FEMALE)) {
                DinoData whole = withTurtle(genome().withGenderChoice(from, true));
                VariantLayer pattern = patternsOf(modelOf(whole, drive, facts)).getLast();
                DinoData picked = ChoiceList.toggle(modelOf(whole, drive, facts), pattern);
                for (DinoData look : List.of(whole, picked)) {
                    List<VariantLayer> swatches =
                            ColourRules.swatchLayers(look, modelOf(look, drive, facts));
                    DinoData painted =
                            look.withLayerColours(
                                    Map.of(
                                            body,
                                            LayerColour.of(GREEN),
                                            swatches.getLast(),
                                            LayerColour.of(OLIVE)));
                    EditModel before = modelOf(painted, drive, facts);
                    assertEquals(EditVerdict.OK, before.verdict(), species + " " + from);
                    for (GenderChoice to : GenderChoice.values()) {
                        DinoData clicked = GeneControl.gender(before, to);

                        String where = species + " " + from + " to " + to + " " + swatches;
                        assertEquals(to, clicked.genderChoice(), where);
                        assertEquals(LayerColour.of(GREEN), clicked.layerColour(body), where);
                        assertEquals(
                                EditVerdict.OK,
                                modelOf(clicked, drive, facts).verdictAgainst(painted),
                                where);
                    }
                }
            }
        }
    }

    /**
     * The detail rows are those of the set that the animal wears. Of the Dilophosaurus a JPTG
     * animal has the green frills and no white ones, and a JP male has neither.
     */
    @Test
    void theDetailRowsAreThoseOfTheWornSet() {
        String shared = "mouth nostrils teeth eyes frills ";
        assertDetailRows("", GenderChoice.MALE, shared + "frillsred claws eyelids");
        assertDetailRows(
                "",
                GenderChoice.FEMALE,
                shared + "frillsgreen frillswhite frillsred claws eyelids");
        String jptg = shared + "frillsgreen frillsred claws eyelids";
        assertDetailRows("jptg", GenderChoice.MALE, jptg);
        assertDetailRows("jptg", GenderChoice.FEMALE, jptg);
    }

    private void assertDetailRows(String set, GenderChoice sex, String names) {
        BaseSpecies facts = LookRowsTest.shippedFacts("dilophosaurus");
        EditModel model = modelOf(wearing(set, sex), hatchedDrive(facts), facts);
        assertEquals(
                Stream.of(names.split(" ")).map(ChoiceListTest::label).toList(),
                detailRowsOf(shownLayers(model)).stream().map(ChoiceList.Line::name).toList(),
                sex + " with the set " + set);
    }

    /**
     * For each species, set and sex the page has a row for each detail that the skin is laid with,
     * but the horns, which have lists of their own. The server takes a click on each row, and the
     * skin of the set that the row goes to has the layer.
     */
    @Test
    void eachDetailRowIsALayerOfTheSkinAndItsClickPassesTheServerCheck() {
        int clicks = 0;
        for (var dinosaur : EntityInit.DINOSAURS) {
            String species = dinosaur.getId().getPath();
            BaseSpecies facts = LookRowsTest.shippedFacts(species);
            for (SkinSet set : facts.sets()) {
                for (GenderChoice choice : List.of(GenderChoice.MALE, GenderChoice.FEMALE)) {
                    String where = species + " " + set.id() + " " + choice;
                    Gender sex = choice == GenderChoice.MALE ? Gender.MALE : Gender.FEMALE;
                    DinoData whole = wearing(set.id(), choice);
                    EditModel model = modelOf(whole, hatchedDrive(facts), facts);
                    ChoiceList.Layers layers = shownLayers(model);
                    List<ChoiceList.Line> rows = detailRowsOf(layers);

                    List<String> drawn = detailsOfTheSkin(facts, set, sex);
                    assertEquals(
                            drawn.stream().map(ChoiceListTest::label).toList(),
                            rows.stream().map(ChoiceList.Line::name).toList(),
                            where);
                    for (int i = 0; i < rows.size(); i++) {
                        this.changed = whole;
                        layers.clickRow(rows.get(i));
                        assertEquals(rows.get(i).greyed(), this.changed.equals(whole), where);
                        if (rows.get(i).greyed()) {
                            continue;
                        }
                        clicks++;
                        String name = drawn.get(i);
                        Phenotype look = this.changed.lookChoices().phenotype();
                        Map<String, String> fixed = look.layers().orElseThrow().fixedLayers();
                        assertEquals(Set.of(name), fixed.keySet(), where);
                        SkinSet from = SkinSets.resolve(facts.sets(), fixed.get(name));
                        assertNotEquals(set, from, where + " " + name);
                        assertTrue(detailsOfTheSkin(facts, from, sex).contains(name), where);
                        assertEquals(
                                EditVerdict.OK,
                                modelOf(this.changed, hatchedDrive(facts), facts)
                                        .verdictAgainst(whole),
                                where + " " + name);
                    }
                }
            }
        }
        assertTrue(clicks > 50, clicks + " rows took a click");
    }

    /**
     * A JPTG female has the eyes and the green frills of the JP set. A JP male has no green frills,
     * so with a click on Male that colour goes, and the other picks stay.
     */
    @Test
    void aSexClickDropsTheDetailColourThatTheOtherSexDoesNotHave() {
        BaseSpecies facts = LookRowsTest.shippedFacts("dilophosaurus");
        DriveData drive = hatchedDrive(facts);
        DinoData female = wearing("jptg", GenderChoice.FEMALE);
        List<VariantLayer> order = ChoiceList.order(modelOf(female, drive, facts));
        Phenotype whole = female.lookChoices().phenotype();
        LayerPicks picks = new LayerPicks(Map.of("eyes", "", "frillsgreen", ""), order);
        DinoData mixed = ChoiceList.phenotype(female, whole.withLayers(picks));
        EditModel model = modelOf(mixed, drive, facts);
        assertEquals(EditVerdict.OK, model.verdict(), "the female");

        DinoData male = GeneControl.gender(model, GenderChoice.MALE);

        assertEquals(
                Optional.of(new LayerPicks(Map.of("eyes", ""), order)),
                male.lookChoices().phenotype().layers());
        assertEquals(EditVerdict.OK, modelOf(male, drive, facts).verdictAgainst(mixed));
        DinoData random = GeneControl.gender(model, GenderChoice.RANDOM);
        assertEquals(Optional.empty(), random.lookChoices().phenotype().layers());
    }

    /**
     * The belly of the male JW Gallimimus is called white. Its row is the Belly row: a click puts
     * the JP belly in its place, the next one brings the white back, and the same from a JP male.
     * No animal wears both, and the server takes each click.
     */
    @Test
    void theBellyRowOfAMaleGallimimusGoesBetweenTheBelliesOfBothSets() {
        BaseSpecies facts = LookRowsTest.shippedFacts("gallimimus");
        DriveData drive = hatchedDrive(facts);
        VariantLayer white = new VariantLayer("jw", "white");
        VariantLayer belly = VariantLayer.ownSet("belly");
        for (String set : List.of("jw", "")) {
            VariantLayer own = set.isEmpty() ? belly : white;
            VariantLayer other = set.isEmpty() ? white : belly;
            DinoData whole = wearing(set, GenderChoice.MALE);
            EditModel model = modelOf(whole, drive, facts);
            List<VariantLayer> order = ChoiceList.order(model);
            assertTrue(order.contains(own), "the set \"" + set + "\" has another belly");
            assertFalse(rowNames(shownLayers(model)).contains(label("white")), "a second belly");
            assertEquals(whole, ChoiceList.toggle(model, other), "a belly is no pattern");

            DinoData mixed = clickBelly(model);

            List<VariantLayer> expected = new ArrayList<>(order);
            expected.set(order.indexOf(own), other);
            EditModel after = modelOf(mixed, drive, facts);
            assertEquals(expected, ChoiceList.order(after));
            assertEquals(EditVerdict.OK, after.verdictAgainst(whole));
            DinoData back = clickBelly(after);
            assertEquals(order, ChoiceList.order(modelOf(back, drive, facts)));
            assertEquals(EditVerdict.OK, modelOf(back, drive, facts).verdictAgainst(mixed));
        }
    }

    /**
     * The male Nublar Triceratops has no belly of his own, and the Sorna one fits him: the Belly
     * row says None, a click puts it on, under his patterns, and the next one takes it off.
     */
    @Test
    void aSetWithNoBellyIsOfferedTheOneThatFits() {
        BaseSpecies facts = LookRowsTest.shippedFacts("triceratops");
        DriveData drive = hatchedDrive(facts);
        DinoData whole = wearing("", GenderChoice.MALE);
        EditModel model = modelOf(whole, drive, facts);
        List<VariantLayer> patterns = ChoiceList.order(model);
        assertEquals(patterns, patternsOf(model), "he has a belly: the test proves nothing");
        ChoiceList.Layers layers = shownLayers(model);

        layers.clickRow(rowNamed(layers, label("belly")));

        Component none = Component.translatable(GeneGrid.KEY + "pigment.none");
        assertEquals(
                Component.translatable(GeneGrid.KEY + "row", label("belly"), cycled(none)),
                layers.getMessage());
        DinoData withBelly = this.changed;
        EditModel after = modelOf(withBelly, drive, facts);
        List<VariantLayer> expected = new ArrayList<>(patterns);
        expected.addFirst(new VariantLayer("sorna", "belly"));
        assertEquals(expected, ChoiceList.order(after));
        assertEquals(EditVerdict.OK, after.verdictAgainst(whole));
        DinoData bare = clickBelly(after);
        assertEquals(patterns, ChoiceList.order(modelOf(bare, drive, facts)));
        assertEquals(EditVerdict.OK, modelOf(bare, drive, facts).verdictAgainst(withBelly));
    }

    /** An animal with a belly of its own never loses it: the only one that fits stays on. */
    @Test
    void theOnlyBellyOfASetStaysOn() {
        BaseSpecies facts = LookRowsTest.shippedFacts("triceratops");
        DinoData sorna = wearing("sorna", GenderChoice.MALE);

        assertEquals(sorna, clickBelly(modelOf(sorna, hatchedDrive(facts), facts)));
    }

    /** Clicks the Belly row of the list of a model, and returns the candidate that it makes. */
    private DinoData clickBelly(EditModel model) {
        ChoiceList.Layers layers = shownLayers(model);
        layers.clickRow(rowNamed(layers, label("belly")));
        return this.changed;
    }

    /** A whole animal of a set, with a sure sex. */
    private static DinoData wearing(String set, GenderChoice sex) {
        return ChoiceList.phenotype(
                genome().withGenderChoice(sex, true),
                new Phenotype(Optional.of(set), Optional.empty(), Optional.empty()));
    }

    /** The names of the detail layers that the skin of a set is laid with, but the horns. */
    private static List<String> detailsOfTheSkin(BaseSpecies facts, SkinSet set, Gender sex) {
        Identifier model = set.model().map(SkinModel::files).orElse(null);
        return facts.rows().rows(set, model, sex).stream()
                .filter(row -> row.kind() == SpeciesLayers.Kind.DETAIL)
                .map(SpeciesLayers.Layer::name)
                .filter(name -> !name.startsWith("horn") && !CrestLook.isRow(name))
                .toList();
    }

    /** The rows under the heading of the details: the last ones of the list. */
    private static List<ChoiceList.Line> detailRowsOf(ChoiceList.Layers layers) {
        Component heading = Component.translatable(GeneGrid.KEY + "details");
        int place = rowNames(layers).indexOf(heading);
        assertTrue(place >= 0, "no heading");
        return layers.rows().subList(place + 1, layers.rows().size());
    }

    /** The screen's own check knows the variants of the sync, so a pick of one can be sent. */
    @Test
    void aListedVariantPickIsSendable() {
        DinoData server = genome();
        DriveData drive = drive(100, Map.of());
        DinoData picked =
                ChoiceList.pick(model(server, drive, VARIANTS), LookChoice.PHENOTYPE, "sorna");

        assertEquals("sorna", picked.lookChoices().phenotype().modelVariant());
        assertTrue(model(picked, drive, VARIANTS).isSendable(server));
        SpeciesRegistry.clearProjections();
        assertFalse(
                modelOf(picked, drive, EditView.current()).isSendable(server),
                "a pick is sendable with the facts of no projection");
    }

    /** A named variant with the skin of a listed variant passes the screen's check too. */
    @Test
    void aNamedVariantWithAListedSkinIsSendable() {
        DinoData server = genome();
        DriveData drive = drive(100, Map.of());
        List<NamedVariant> named = List.of(blue());
        DinoData picked =
                VariantPicks.pickNamed(model(server, drive, VARIANTS, named), blue(), server);

        assertEquals(Optional.of("blue"), picked.lookChoices().phenotype().namedVariant());
        assertEquals("sorna", picked.lookChoices().phenotype().modelVariant());
        assertTrue(model(picked, drive, VARIANTS, named).isSendable(server));
        SpeciesRegistry.clearProjections();
        assertFalse(
                modelOf(picked, drive, EditView.current()).isSendable(server),
                "a named variant is sendable with the facts of no projection");
    }

    /**
     * An entry whose genes the drive has not isolated cannot be picked: the row shows it greyed
     * with the counts of the Isolated view, and the candidate keeps its look.
     */
    @Test
    void anEntryWithAGeneNotIsolatedIsGreyedWithItsCounts() {
        // The drive has all of the turtle's aggression, and none of the wolf's social.
        DriveData drive = driveWithout(EntityTypes.WOLF);
        NamedVariant social =
                new NamedVariant(
                        "social_one",
                        "sorna",
                        Map.of(gene("aggression"), 40.0, gene("social"), 20.0));
        List<NamedVariant> named = List.of(social);
        EditModel model = model(genome(), drive, VARIANTS, named);

        Component missing = VariantPicks.blockedReason(model, social, null);

        assertNotNull(missing, "an entry with a gene that is not isolated can be picked");
        assertIsolateFirst(missing, "0/1");
        assertEquals(
                model.candidate(),
                VariantPicks.pickNamed(model, social, null),
                "a blocked entry changed the candidate");
        assertNull(
                VariantPicks.blockedReason(model, blue(), null),
                "an entry whose one gene is isolated is blocked");

        // The base set shows first and two variants come before the entry: two clicks.
        EditModel shown = model;
        for (int i = 0; i < 2; i++) {
            shown = model(clickVariantRow(shown), drive, VARIANTS, named);
        }
        ChoiceList.Layers layers = shownLayers(shown);
        assertFalse(rowNames(layers).contains(missing), "the reason shows before the click");
        assertFalse(variantRow(layers).greyed(), "the row is grey before the click");

        layers.keyPressed(new KeyEvent(GLFW.GLFW_KEY_ENTER, 0, 0));

        assertTrue(variantRow(layers).greyed(), "the blocked entry is not grey");
        assertTrue(rowNames(layers).contains(missing), "no reason shows for the blocked entry");
        assertEquals(shown.candidate(), this.changed, "the blocked entry changed the candidate");
    }

    /**
     * The Sequencer keeps Blue with the aggression that it had at the pick, and a data reload made
     * Blue a social variant. The server tests a pick of the same id with its stored genes, so the
     * screen does too: with aggression not isolated the entry stays blocked, also though its new
     * gene is. Once the Sequencer holds no Blue, the id is a new pick of the new genes (D928).
     */
    @Test
    void aLostPickIsBlockedUntilTheServerDropsIt() {
        DriveData drive = driveWithout(EntityTypes.TURTLE);
        NamedVariant reloaded = new NamedVariant("blue", "sorna", Map.of(gene("social"), 20.0));
        List<NamedVariant> named = List.of(reloaded);
        DinoData server = withPick(genome(), Map.of(gene("aggression"), 30.0));
        EditModel model = model(genome(), drive, VARIANTS, named);

        Component kept = VariantPicks.blockedReason(model, reloaded, server);

        assertNotNull(kept, "the screen takes the kept pick as new");
        assertIsolateFirst(kept, "0/1");
        assertEquals(model.candidate(), VariantPicks.pickNamed(model, reloaded, server));
        DinoData dropped = genome();
        DinoData picked = VariantPicks.pickNamed(model, reloaded, dropped);
        assertEquals(
                Map.of(gene("social"), 20.0),
                picked.lookChoices().phenotype().namedVariantGenes(),
                "a new pick takes the genes of the view");
    }

    /** A pick that the Sequencer keeps comes back with the genes that the server stored. */
    @Test
    void aKeptPickComesBackWithItsStoredGenes() {
        NamedVariant reloaded = new NamedVariant("blue", "sorna", Map.of(gene("social"), 20.0));
        DinoData server = withPick(genome(), Map.of(gene("aggression"), 30.0));
        EditModel model = model(genome(), drive(100, Map.of()), VARIANTS, List.of(reloaded));

        DinoData picked = VariantPicks.pickNamed(model, reloaded, server);

        assertEquals(server.lookChoices().phenotype(), picked.lookChoices().phenotype());
        assertNull(VariantPicks.blockedReason(model, reloaded, server), "the kept pick is blocked");
    }

    /** The slider range at 100 % DNA cuts the written values, as the server's pick does. */
    @Test
    void aPickCarriesTheAppliedGenes() {
        assertEquals(30, GATES.sliderRangeAtFull(), "the range that the test values use");
        NamedVariant loud =
                new NamedVariant("loud", VariantLayer.OWN_SET, Map.of(gene("aggression"), 40.0));
        EditModel model = model(genome(), drive(100, Map.of()), VARIANTS, List.of(loud));

        DinoData picked = VariantPicks.pickNamed(model, loud, genome());

        assertEquals(
                Map.of(gene("aggression"), 30.0),
                picked.lookChoices().phenotype().namedVariantGenes());
        assertEquals(VariantLayer.OWN_SET, picked.lookChoices().phenotype().modelVariant());
    }

    /** A pick of a plain variant after a named one drops the name and its genes. */
    @Test
    void aVariantPickClearsTheNamedVariant() {
        DriveData drive = drive(100, Map.of());
        List<NamedVariant> named = List.of(blue());
        DinoData picked =
                VariantPicks.pickNamed(model(genome(), drive, VARIANTS, named), blue(), genome());

        DinoData plain =
                ChoiceList.pick(
                        model(picked, drive, VARIANTS, named), LookChoice.PHENOTYPE, "nublar");

        Phenotype look = plain.lookChoices().phenotype();
        assertEquals("nublar", look.modelVariant());
        assertTrue(look.namedVariant().isEmpty(), "the name stayed");
        assertTrue(look.namedVariantGenes().isEmpty(), "the genes stayed");
    }

    // Fixtures.

    /** The named variant "Blue" of the test species: the Sorna skin and aggression. */
    private static NamedVariant blue() {
        return new NamedVariant("blue", "sorna", Map.of(gene("aggression"), 40.0));
    }

    /** A genome with the pick "blue" as the server stored it: the Sorna skin and these genes. */
    private static DinoData withPick(DinoData genome, Map<Genes.Gene, Double> genes) {
        return ChoiceList.phenotype(
                genome,
                new Phenotype(Optional.of("sorna"), Optional.of("blue"), Optional.empty(), genes));
    }

    /** The pattern layers that are on, from the bottom to the top: all but the belly. */
    private static List<VariantLayer> patternsOf(EditModel model) {
        return ChoiceList.order(model).stream()
                .filter(layer -> !layer.layer().equals("belly"))
                .toList();
    }

    /** Gives the turtle of the test table two swatch colours beside its aggression. */
    private static void giveTheTurtleSwatches() {
        GeneTable.publishLoaded(
                Map.of(
                        EntityTypes.TURTLE,
                        new GeneData(
                                Map.of(gene("aggression"), 50.0),
                                Map.of("base", List.of(GREEN, OLIVE)))));
    }

    /** The genome with a turtle at 10 % in the mix. */
    private static DinoData withTurtle(DinoData genome) {
        genome.setBasePercentage(90);
        genome.addEntity(new DinoData.EntityInfo(EntityTypes.TURTLE, null), 10);
        return genome;
    }

    /** Checks the reason "Isolate first" with one missing gene and its count. */
    private static void assertIsolateFirst(Component reason, String count) {
        TranslatableContents text = (TranslatableContents) reason.getContents();
        assertEquals(GeneGrid.KEY + "named_variant.isolate_first", text.getKey());
        // One gene is missing, so the list of the reason is that gene's line.
        TranslatableContents line =
                (TranslatableContents) ((Component) text.getArgs()[0]).getContents();
        assertEquals(GeneGrid.KEY + "row", line.getKey());
        assertEquals(count, line.getArgs()[1], "the count of the gene that the drive misses");
    }

    /** The names of the rows that a list shows. */
    private static List<Component> rowNames(ChoiceList.Layers layers) {
        List<Component> names = new ArrayList<>();
        for (ChoiceList.Line line : layers.rows()) {
            names.add(line.name());
        }
        return names;
    }

    /** The row with this name. */
    private static ChoiceList.Line rowNamed(ChoiceList.Layers layers, Component name) {
        for (ChoiceList.Line line : layers.rows()) {
            if (line.name().equals(name)) {
                return line;
            }
        }
        throw new AssertionError("the list has no row " + name.getString());
    }

    /** The Variant row: the first row of the list. */
    private static ChoiceList.Line variantRow(ChoiceList.Layers layers) {
        return layers.rows().getFirst();
    }

    /** Clicks the Variant row of the list of a model, and returns the candidate it makes. */
    private DinoData clickVariantRow(EditModel model) {
        ChoiceList.Layers layers = shownLayers(model);
        // The Variant row is the first row, so the list opens with it under the cursor.
        assertTrue(layers.keyPressed(new KeyEvent(GLFW.GLFW_KEY_ENTER, 0, 0)), "the row took none");
        return this.changed;
    }

    private ChoiceList.Layers shownLayers(EditModel model) {
        this.changed = model.candidate();
        var layers = new ChoiceList.Layers(next -> this.changed = next, () -> {});
        layers.visible = true;
        layers.show(model, String::length, -1);
        return layers;
    }

    /** The tag of the Variant row, which the list narrates with the row's name. */
    private Component tagOfRow(EditModel model) {
        ChoiceList.Layers layers = shownLayers(model);
        TranslatableContents row = (TranslatableContents) layers.getMessage().getContents();
        return (Component) row.getArgs()[1];
    }

    private static Component cycled(Component name) {
        return Component.translatable(GeneGrid.KEY + "cycle", name);
    }

    private static Component label(String id) {
        if (id.isEmpty()) {
            return Component.translatable(GeneGrid.KEY + "own");
        }
        return Component.translatableWithFallback(
                GeneGrid.KEY + "id." + id, Character.toUpperCase(id.charAt(0)) + id.substring(1));
    }

    private static Genes.Gene gene(String name) {
        return Genes.byName(name);
    }

    /** A genome of the base species at 100 % with no donor and no pick. */
    private static DinoData genome() {
        DinoData genome = new DinoData();
        genome.setBaseDino(base);
        genome.setBasePercentage(100);
        return genome;
    }

    /** The genome of a male, which the player made sure. */
    private static DinoData male() {
        return genome().withGenderChoice(GenderChoice.MALE, true);
    }

    /** The model of a candidate, with the variants of a species sync and no named variant. */
    private static EditModel model(
            DinoData candidate, DriveData drive, List<SpeciesData.Variant> variants) {
        return model(candidate, drive, variants, List.of());
    }

    /**
     * The model of a candidate after a species sync with these variants, and after the screen took
     * a view of the base species with these named variants.
     */
    private static EditModel model(
            DinoData candidate,
            DriveData drive,
            List<SpeciesData.Variant> variants,
            List<NamedVariant> named) {
        syncVariants(variants);
        EditView.open(MENU, answer -> {});
        EditView.accept(
                new EditViewPayload(
                        MENU, 1, HiddenColours.NONE, Optional.empty(), Map.of(), named));
        EditView.show();
        return modelOf(candidate, drive, EditView.current());
    }

    /** The species sync reaches the client: the base species has these variants in its file. */
    private static void syncVariants(List<SpeciesData.Variant> variants) {
        SpeciesData.Look look = SpeciesData.Look.NONE.withVariants(variants);
        SpeciesRegistry.acceptProjections(
                List.of(
                        new SpeciesProjection(
                                EntityType.getKey(base),
                                1,
                                "cretaceous",
                                List.of(),
                                Optional.empty(),
                                0xFFFFFF,
                                1,
                                1,
                                1,
                                1,
                                1,
                                SkinData.of(SpeciesData.FALLBACK.withLook(look)))));
    }

    /** The model of a candidate with the facts that the page builds from a view, or none. */
    private static EditModel modelOf(
            DinoData candidate, DriveData drive, @Nullable EditViewPayload view) {
        BaseSpecies facts =
                EditPage.baseSpecies(candidate.getBaseDino(), view, ChoiceListTest::projectedFacts);
        return EditModel.of(
                candidate,
                new EditModel.Sources(
                        drive,
                        GeneTable.current(),
                        GATES,
                        RiskCoefficients.DEFAULTS,
                        facts,
                        donor -> DIM));
    }

    /** The model of a candidate with the facts of a shipped species, with no named variant. */
    private static EditModel modelOf(DinoData candidate, DriveData drive, BaseSpecies facts) {
        return EditModel.of(
                candidate,
                new EditModel.Sources(
                        drive,
                        GeneTable.current(),
                        GATES,
                        RiskCoefficients.DEFAULTS,
                        facts,
                        donor -> DIM));
    }

    /** The facts that {@code BaseSpecies.of} gives a client for a dinosaur, the stand-in's. */
    private static BaseSpecies projectedFacts(
            @Nullable EntityType<?> species,
            @Nullable SpeciesProjection projection,
            List<NamedVariant> named) {
        assertEquals(base, species, "the page built the facts of another base");
        return facts(projection == null ? List.of() : SkinSets.of(projection.skins()), named);
    }

    /**
     * The facts of the test raptor ({@link LookRowsTest}) with these skin sets, else the base set
     * alone, and with a colour entry for each of its layers.
     */
    private static BaseSpecies facts(List<SkinSet> sets, List<NamedVariant> named) {
        List<String> ids =
                sets.isEmpty()
                        ? List.of(VariantLayer.OWN_SET)
                        : sets.stream().map(SkinSet::id).toList();
        List<BaseSpecies.ColourLayer> layers = new ArrayList<>();
        for (String id : ids) {
            for (String name : List.of(BaseSpecies.BASE_LAYER, "belly", "stripes", "crest")) {
                layers.add(colourLayer(id, name));
            }
        }
        layers.add(colourLayer("sorna", "quills"));
        return new BaseSpecies(
                true,
                false,
                false,
                ids,
                layers,
                BaseSpecies.LookLists.NONE,
                List.of(),
                Map.of(),
                named,
                sets,
                LookRowsTest.RAPTOR_ROWS);
    }

    private static BaseSpecies.ColourLayer colourLayer(String variant, String name) {
        return new BaseSpecies.ColourLayer(new VariantLayer(variant, name), null);
    }

    /** A drive with an id, the base at {@code basePercent} in its biomes, and the two donors. */
    private static DriveData drive(double basePercent, Map<BiomeGroup, Double> biomes) {
        DriveData drive = DriveData.EMPTY.withId(DRIVE_ID);
        if (biomes.isEmpty()) {
            drive = drive.withSample(dna(base, basePercent / 100, null));
        } else {
            for (Map.Entry<BiomeGroup, Double> biome : biomes.entrySet()) {
                drive =
                        drive.withSample(
                                dna(base, basePercent / 100 * biome.getValue(), biome.getKey()));
            }
        }
        return drive.withSample(dna(EntityTypes.TURTLE, 1.0, null))
                .withSample(dna(EntityTypes.WOLF, 1.0, null));
    }

    /** A drive with all of the base, which has hatched each set of the species. */
    private static DriveData hatchedDrive(BaseSpecies facts) {
        DriveData drive = drive(100, Map.of());
        for (String set : facts.variants()) {
            drive = drive.withHatch(base, set);
        }
        return drive;
    }

    /** The fish of each colour, which isolate the colour gene. */
    private static DNAData allFishColours() {
        DNAData fish = dna(EntityTypes.TROPICAL_FISH, 1.0, null);
        fish.setAllVariants(DriveData.GENE_COLOURS.stream().map(DyeColor::getName).toList());
        return fish;
    }

    /** A drive with an id, all of the base, and of the two donors only the other one. */
    private static DriveData driveWithout(EntityType<?> donor) {
        EntityType<?> other = donor == EntityTypes.WOLF ? EntityTypes.TURTLE : EntityTypes.WOLF;
        return DriveData.EMPTY
                .withSample(dna(base, 1.0, null))
                .withSample(dna(other, 1.0, null))
                .withId(DRIVE_ID);
    }

    private static DNAData dna(EntityType<?> type, double fraction, @Nullable BiomeGroup biome) {
        DNAData sample = new DNAData();
        sample.setEntityType(type);
        sample.setDnaPercentage(fraction);
        sample.setBiomeGroup(biome);
        return sample;
    }
}
