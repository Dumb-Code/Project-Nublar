package net.dumbcode.projectnublar.client.sequencer.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.BaseSpecies;
import net.dumbcode.projectnublar.api.dinosaur.DNAData;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.DriveData;
import net.dumbcode.projectnublar.api.dinosaur.HiddenColours;
import net.dumbcode.projectnublar.api.dinosaur.LookChoice;
import net.dumbcode.projectnublar.api.dinosaur.NamedVariant;
import net.dumbcode.projectnublar.api.dinosaur.Phenotype;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesProjection;
import net.dumbcode.projectnublar.api.dinosaur.VariantLayer;
import net.dumbcode.projectnublar.api.fossil.BiomeGroup;
import net.dumbcode.projectnublar.api.gene.GeneData;
import net.dumbcode.projectnublar.api.gene.GeneTable;
import net.dumbcode.projectnublar.api.gene.Genes;
import net.dumbcode.projectnublar.config.EditGates;
import net.dumbcode.projectnublar.config.RiskCoefficients;
import net.dumbcode.projectnublar.gui.widget.ColourSwatch;
import net.dumbcode.projectnublar.network.s2c.EditViewPayload;
import net.minecraft.client.InputType;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.lwjgl.glfw.GLFW;

/**
 * The Variant row of the Phenotype list (F1.5b Task 25): the variants, then the named variants
 * (D800) at 100 % DNA; the biome's variant below it, which the preview shows too (D811); and the
 * entry that the drive keeps closed. The species facts come from a view that the screen takes
 * ({@link EditView}), through the page's one way to build them ({@code EditPage.baseSpecies}). A
 * unit test has no dinosaur of the mod, so the horse stands in as the base species, and a stand-in
 * builds its facts in place of {@code BaseSpecies.of}.
 */
class ChoiceListTest {
    private static final EditGates GATES = EditGates.DEFAULTS;
    private static final UUID DRIVE_ID = UUID.fromString("00000000-0000-0000-0000-00000000e025");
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
    }

    private ChoiceList.Layers focusedLayers() {
        ChoiceList.Layers layers = shownLayers(model(genome(), drive(100, Map.of()), VARIANTS));
        layers.setFocused(true);
        layers.updateKeyboardFocus(InputType.KEYBOARD_ARROW);
        layers.fitRows(text -> 100 * text.length());
        assertTrue(layers.keyPressed(new KeyEvent(GLFW.GLFW_KEY_DOWN, 0, 0)));
        return layers;
    }

    @Test
    void theKeyboardRowIsTheRowOfTheCursor() {
        ChoiceList.Layers layers = focusedLayers();
        // Down skips the heading and any alert between Variant and Base.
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

    /** Before the server's view the client knows no variant, so the row shows the own set. */
    @Test
    void withNoViewTheRowShowsTheOwnSet() {
        DriveData drive = drive(90, Map.of(BiomeGroup.PLAINS, 0.9));
        EditView.clear();
        EditModel model = modelOf(genome(), drive, EditView.current());

        assertEquals(List.of(VariantLayer.OWN_SET), model.sources().base().variants());
        assertEquals(
                VariantLayer.OWN_SET,
                VariantPicks.shownVariant(model.candidate(), model.sources()));
        assertEquals(label(VariantLayer.OWN_SET), tagOfRow(model));
    }

    /** At 100 % DNA the row cycles the variants, then the named variants, then round again. */
    @Test
    void namedVariantsFollowTheVariantsAtFullDna() {
        DinoData genome = genome();
        List<String> picks = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            EditModel model = model(genome, drive(100, Map.of()), VARIANTS, List.of(blue()));
            genome = clickVariantRow(model);
            Phenotype look = genome.lookChoices().phenotype();
            picks.add(look.namedVariant().orElse(look.modelVariant()));
        }

        assertEquals(List.of("sorna", "nublar", "blue", "sorna"), picks);
    }

    /**
     * A species that lists one variant starts on its own set: the row still goes to the variant,
     * and stops there, as it has no other entry.
     */
    @Test
    void aSingleListedVariantCanBePicked() {
        EditModel start = model(genome(), drive(100, Map.of()), List.of(SORNA));
        assertFalse(variantRow(shownLayers(start)).greyed(), "the row does not move");

        DinoData picked = clickVariantRow(start);

        assertEquals("sorna", picked.lookChoices().phenotype().modelVariant());
        EditModel on = model(picked, drive(100, Map.of()), List.of(SORNA));
        assertTrue(variantRow(shownLayers(on)).greyed(), "the row moves with nothing to go to");
    }

    /** The screen's own check knows the variants of the view, so a pick of one can be sent. */
    @Test
    void aListedVariantPickIsSendable() {
        DinoData server = genome();
        DriveData drive = drive(100, Map.of());
        DinoData picked =
                ChoiceList.pick(model(server, drive, VARIANTS), LookChoice.PHENOTYPE, "sorna");

        assertEquals("sorna", picked.lookChoices().phenotype().modelVariant());
        assertTrue(model(picked, drive, VARIANTS).isSendable(server));
        EditView.clear();
        assertFalse(
                modelOf(picked, drive, EditView.current()).isSendable(server),
                "a pick is sendable with the facts of no view");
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
        EditView.clear();
        assertFalse(
                modelOf(picked, drive, EditView.current()).isSendable(server),
                "a named variant is sendable with the facts of no view");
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

        // The two variants come before the entry, so two clicks stand between it and the start.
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

    /** The model of a candidate, with the variants of a view and no named variant. */
    private static EditModel model(
            DinoData candidate, DriveData drive, List<SpeciesData.Variant> variants) {
        return model(candidate, drive, variants, List.of());
    }

    /**
     * The model of a candidate after the screen took a view of the base species with these variants
     * and named variants.
     */
    private static EditModel model(
            DinoData candidate,
            DriveData drive,
            List<SpeciesData.Variant> variants,
            List<NamedVariant> named) {
        EditView.open(MENU, answer -> {});
        EditView.accept(
                new EditViewPayload(
                        MENU, 1, HiddenColours.NONE, Optional.empty(), Map.of(), variants, named));
        EditView.show();
        return modelOf(candidate, drive, EditView.current());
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

    /**
     * The facts that {@code BaseSpecies.of} gives a client for a dinosaur, the stand-in's: the ids
     * of the variants, else the own set, and a base and a belly layer of each.
     */
    private static BaseSpecies projectedFacts(
            @Nullable EntityType<?> species,
            @Nullable SpeciesProjection projection,
            List<SpeciesData.Variant> variants,
            List<NamedVariant> named) {
        assertEquals(base, species, "the page built the facts of another base");
        List<String> ids = new ArrayList<>();
        for (SpeciesData.Variant variant : variants) {
            ids.add(variant.id());
        }
        if (ids.isEmpty()) {
            ids.add(VariantLayer.OWN_SET);
        }
        List<BaseSpecies.ColourLayer> layers = new ArrayList<>();
        for (String id : ids) {
            layers.add(colourLayer(id, BaseSpecies.BASE_LAYER));
            layers.add(colourLayer(id, "belly"));
        }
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
                variants);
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
