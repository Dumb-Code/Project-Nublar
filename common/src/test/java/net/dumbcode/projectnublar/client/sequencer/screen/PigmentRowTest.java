package net.dumbcode.projectnublar.client.sequencer.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.ToIntFunction;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.BaseSpecies;
import net.dumbcode.projectnublar.api.dinosaur.DNAData;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.DriveData;
import net.dumbcode.projectnublar.api.dinosaur.EditRules;
import net.dumbcode.projectnublar.api.dinosaur.EditVerdict;
import net.dumbcode.projectnublar.api.dinosaur.GenderChoice;
import net.dumbcode.projectnublar.api.dinosaur.HornLook;
import net.dumbcode.projectnublar.api.dinosaur.LayerColour;
import net.dumbcode.projectnublar.api.dinosaur.LookChoice;
import net.dumbcode.projectnublar.api.dinosaur.LookChoices;
import net.dumbcode.projectnublar.api.dinosaur.LookRowsTest;
import net.dumbcode.projectnublar.api.dinosaur.NamedVariant;
import net.dumbcode.projectnublar.api.dinosaur.Phenotype;
import net.dumbcode.projectnublar.api.dinosaur.PiebaldPattern;
import net.dumbcode.projectnublar.api.dinosaur.PigmentCondition;
import net.dumbcode.projectnublar.api.dinosaur.PigmentGenes;
import net.dumbcode.projectnublar.api.dinosaur.PigmentLook;
import net.dumbcode.projectnublar.api.dinosaur.PigmentLook.HalfLook;
import net.dumbcode.projectnublar.api.dinosaur.PigmentLook.Piebald;
import net.dumbcode.projectnublar.api.dinosaur.SkinSet;
import net.dumbcode.projectnublar.api.dinosaur.VariantLayer;
import net.dumbcode.projectnublar.api.gene.GeneData;
import net.dumbcode.projectnublar.api.gene.GeneTable;
import net.dumbcode.projectnublar.api.gene.Genes;
import net.dumbcode.projectnublar.config.EditGates;
import net.dumbcode.projectnublar.config.RiskCoefficients;
import net.dumbcode.projectnublar.gui.widget.ColourSwatch;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.lwjgl.glfw.GLFW;

/**
 * The Pigment row of the Phenotype list and the Yellow tips list: what they offer, what a click
 * gives, and what the preview shows of a condition. The horse stands in for a dinosaur with the
 * skin sets and layers of the raptor of {@link LookRowsTest}, and with horn lists.
 */
class PigmentRowTest {
    private static final EditGates GATES = EditGates.DEFAULTS;
    private static final UUID DRIVE_ID = UUID.fromString("00000000-0000-0000-0000-00000000e023");
    private static final ColourSwatch DIM = new ColourSwatch(0xFF808080, 0xFF808080, 0xFF808080);
    private static final int GREEN = 0x4E9E40;

    private static final PigmentCondition ALBINO = PigmentCondition.ALBINO;
    private static final PigmentCondition CYAN = PigmentCondition.CYAN;
    private static final PigmentCondition PIEBALD = PigmentCondition.PIEBALD;

    private static final Component PIGMENT = Component.translatable(GeneGrid.KEY + "pigment");

    /** Every text fits: no cycle mark goes for want of room. */
    private static final ToIntFunction<String> NARROW = text -> 1;

    /** The advances of the vanilla font for the letters of the row. */
    private static final ToIntFunction<String> GAME_FONT =
            text ->
                    text.chars()
                            .map(letter ->
                                    switch (letter) {
                                        case 'i' -> 2;
                                        case 'l' -> 3;
                                        case ' ', 't', 'I', '‹', '›' -> 4;
                                        case '…' -> 8;
                                        default -> 6;
                                    })
                            .sum();

    private static EntityType<?> base;

    private Map<EntityType<?>, GeneData> loadedBefore = Map.of();

    /** The candidate that the shown list last changed. */
    private DinoData changed = new DinoData();

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
        base = EntityTypes.HORSE;
    }

    /** The turtle gives aggression and one swatch colour. */
    @BeforeEach
    void publishTheTestTable() {
        this.loadedBefore = GeneTable.loaded().animals();
        GeneTable.publishLoaded(
                Map.of(
                        EntityTypes.TURTLE,
                        new GeneData(
                                Map.of(Genes.byName("aggression"), 50.0),
                                Map.of("base", List.of(GREEN)))));
    }

    @AfterEach
    void putTheLoadedAnimalsBack() {
        GeneTable.publishLoaded(this.loadedBefore);
    }

    // The Pigment row

    /** The clicks go over "none" and the unlocked conditions in the order of the genes. */
    @Test
    void thePigmentRowListsNoneAndTheConditionsThatTheDriveUnlocked() {
        DriveData drive = unlocked(PIEBALD, ALBINO, CYAN);
        DinoData genome = genome();
        List<Component> tags = new ArrayList<>();
        List<Optional<PigmentCondition>> picks = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            EditModel model = model(genome, drive);
            tags.add(tagOf(model, NARROW));
            genome = click(model);
            picks.add(genome.lookChoices().phenotype().pigment());
            assertEquals(EditVerdict.OK, model(genome, drive).verdict(), "click " + i);
        }

        assertEquals(
                List.of(
                        Optional.of(ALBINO),
                        Optional.of(CYAN),
                        Optional.of(PIEBALD),
                        Optional.empty()),
                picks);
        assertEquals(
                List.of(
                        cycled(Component.translatable(GeneGrid.KEY + "pigment.none")),
                        cycled(name("albino")),
                        cycled(name("cyan")),
                        cycled(name("piebald"))),
                tags);
    }

    /** The closed row says in its tooltip and to the narrator why it takes no click. */
    @Test
    void theClosedPigmentRowSaysWhatOpensIt() {
        DinoData twoEdits = genome();
        twoEdits.setGeneValue(Genes.byName("aggression"), 5);
        twoEdits = ChoiceList.pick(model(twoEdits, unlocked(ALBINO)), LookChoice.HORN_SET, "horn1");

        assertClosed(
                Component.translatable(GeneGrid.KEY + "needs", PIGMENT, 100),
                model(genome(), drive(99).withUnlockedPigment(base, ALBINO)));
        assertClosed(
                Component.translatable(GeneGrid.KEY + "pigment.hatch"),
                model(genome(), drive(100)));
        assertClosed(
                Component.translatable(GeneGrid.KEY + "full"), model(twoEdits, unlocked(ALBINO)));

        assertEquals(
                twoEdits,
                PigmentPicks.pick(model(twoEdits, unlocked(ALBINO)), ALBINO),
                "a pick with no free slot");

        // A picked condition can go, and give way to another, with no free slot.
        DinoData picked =
                withPigment(
                        ChoiceList.pick(
                                model(genome(), unlocked(ALBINO)), LookChoice.HORN_SET, "horn1"),
                        ALBINO);
        EditModel full = model(picked, unlocked(ALBINO, CYAN));
        assertEquals(0, full.editSlotsFree());
        assertFalse(row(shown(full, NARROW)).greyed());
        assertEquals(Optional.of(CYAN), click(full).lookChoices().phenotype().pigment());
        assertNull(row(shown(full, NARROW)).cutText(), "an open row that fits has a tooltip");
    }

    /**
     * A condition that the drive does not have is no entry, and a click on such a pick drops it.
     */
    @Test
    void aPickThatTheRowDoesNotListCannotBeMade() {
        EditModel model = model(genome(), unlocked(ALBINO));

        assertEquals(genome(), PigmentPicks.pick(model, CYAN));
        EditModel weak = model(genome(), drive(99).withUnlockedPigment(base, ALBINO));
        assertEquals(genome(), PigmentPicks.pick(weak, ALBINO));
        EditModel lost = model(withPigment(genome(), CYAN), unlocked(ALBINO));
        assertEquals(Optional.empty(), click(lost).lookChoices().phenotype().pigment());
    }

    /** The marks of the cycle go when the name needs their room; the tooltip has the whole name. */
    @Test
    void aLongConditionNameKeepsItsRoom() {
        EditModel model = model(withPigment(genome(), PIEBALD), unlocked(PIEBALD));

        ToIntFunction<String> wide = text -> 6 * text.length();

        assertEquals(name("piebald"), tagOf(model, wide));
        assertEquals(
                Component.translatable(GeneGrid.KEY + "row", PIGMENT, name("piebald")),
                row(shown(model, wide)).cutText());
    }

    /**
     * In the game's font "None" and the short names keep their marks, and Axanthic shows whole
     * without them. No text of these rows is cut. A longer name is, and the tooltip has it.
     */
    @Test
    void noneAndTheShortNamesKeepTheirCycleMarksInTheGamesFont() {
        Language before = Language.getInstance();
        try {
            Language.inject(new RowTexts());
            Component none = Component.translatable(GeneGrid.KEY + "pigment.none");
            assertWhole(cycled(none), genome());
            assertWhole(cycled(name("cyan")), withPigment(genome(), CYAN));
            assertWhole(cycled(name("ino")), withPigment(genome(), PigmentCondition.INO));
            assertWhole(name("axanthic"), withPigment(genome(), PigmentCondition.AXANTHIC));

            DinoData melanistic = withPigment(genome(), PigmentCondition.MELANISTIC);
            ChoiceList.Layers cut = shown(model(melanistic, unlocked(ALBINO)), GAME_FONT);
            assertEquals(
                    Component.translatable(GeneGrid.KEY + "row", PIGMENT, name("melanistic")),
                    row(cut).cutText());
        } finally {
            Language.inject(before);
        }
    }

    private void assertWhole(Component tag, DinoData genome) {
        EditModel model = model(genome, unlocked(ALBINO));
        assertEquals(tag, tagOf(model, GAME_FONT));
        assertNull(row(shown(model, GAME_FONT)).cutText(), "cut: " + tag.getString());
    }

    /** Beside a donor swatch on a layer the click is taken, and the allowed colour stays. */
    @Test
    void aPigmentClickWithADonorSwatchIsTakenByTheServer() {
        DriveData drive = unlocked(ALBINO).withSample(dna(EntityTypes.TURTLE, 1)).withHatch(base);
        DinoData mix = genome();
        mix.setBasePercentage(90);
        mix.addEntity(new DinoData.EntityInfo(EntityTypes.TURTLE, null), 10);
        VariantLayer body = VariantLayer.ownSet(BaseSpecies.BASE_LAYER);
        VariantLayer quills = new VariantLayer("sorna", "quills");
        DinoData allowed = mix.withLayerColours(Map.of(body, LayerColour.of(GREEN)));
        // The quills are no swatch layer: the drive locks this colour.
        DinoData locked =
                mix.withLayerColours(
                        Map.of(body, LayerColour.of(GREEN), quills, LayerColour.of(GREEN)));

        for (DinoData painted : List.of(allowed, locked)) {
            for (DinoData clicked :
                    List.of(
                            PigmentPicks.pick(model(painted, drive), ALBINO),
                            ChoiceList.pick(model(painted, drive), LookChoice.YELLOW_TIPS, "on"))) {
                assertEquals(2, clicked.editCount(), "the colour and the pick");
                assertEquals(allowed.layerColours(), clicked.layerColours());
                assertEquals(EditVerdict.OK, model(clicked, drive).verdictAgainst(painted));
            }
        }
    }

    // The Yellow tips list

    @Test
    void theYellowTipsListHasOnAndOffFromSeventyFivePercent() {
        LookChoice tips = LookChoice.YELLOW_TIPS;
        EditModel open = model(genome(), drive(75));

        assertEquals(List.of("on", "off"), ChoiceList.entries(tips, open));
        assertTrue(ChoiceList.hasEntries(tips, open));
        assertTrue(open.isLookOpen(tips));
        DinoData on = ChoiceList.pick(open, tips, "on");
        assertEquals(Optional.of(true), on.lookChoices().yellowTips());
        DinoData off = ChoiceList.pick(model(on, drive(75)), tips, "off");
        assertEquals(Optional.of(false), off.lookChoices().yellowTips());
        assertEquals(1, off.editCount());
        assertEquals(EditVerdict.OK, model(off, drive(75)).verdict());
        DinoData none = ChoiceList.pick(model(off, drive(75)), tips, "off");
        assertEquals(LookChoices.NONE, none.lookChoices(), "a second click takes the pick off");

        EditModel below = model(genome(), drive(74));
        assertEquals(genome(), ChoiceList.pick(below, tips, "on"));
        GeneGridLayout.Bar bar = bar(tips);
        assertEquals(
                Component.translatable(GeneGrid.KEY + "needs", GeneGrid.name(bar), 75),
                GeneGrid.reason(bar, below));
        assertEquals(Component.translatable(GeneGrid.KEY + "yellow_tips"), GeneGrid.name(bar));
    }

    /**
     * A server file can open the horn lists below the edit threshold or above it. In both orders
     * the bar and a click on the list follow the DNA share at which the server takes the pick.
     */
    @Test
    void theYellowTipsOpenWhereTheServerTakesThem() {
        for (int editThreshold : new int[] {70, 90}) {
            EditGates gates = withEditThreshold(editThreshold);
            for (int dna : new int[] {60, 72, 74, 75, 80, 89, 90, 100}) {
                String where = "the edit threshold " + editThreshold + ", " + dna + " % DNA";
                EditModel model = model(genome(), drive(dna), gates);
                DinoData forged = withYellowTips();
                boolean taken =
                        EditRules.check(forged, model.context(), genome()) == EditVerdict.OK;
                assertEquals(dna >= gates.hornListThreshold(), taken, where + ": the server");

                GeneGrid grid = new GeneGrid(opened -> {});
                grid.show(model);
                assertEquals(taken, grid.canOpen(bar(LookChoice.YELLOW_TIPS)), where + ": the bar");
                assertEquals(
                        taken ? forged : genome(),
                        ChoiceList.pick(model, LookChoice.YELLOW_TIPS, "on"),
                        where + ": a click");
                if (!taken) {
                    GeneGridLayout.Bar tips = bar(LookChoice.YELLOW_TIPS);
                    assertEquals(
                            GeneGrid.needs(GeneGrid.name(tips), gates.hornListThreshold()),
                            GeneGrid.reason(tips, model),
                            where + ": the reason");
                }
            }
        }
    }

    private static DinoData withYellowTips() {
        return genome().withLookChoices(
                        new LookChoices(
                                Phenotype.NONE,
                                Optional.empty(),
                                Optional.empty(),
                                Optional.of(true),
                                List.of()));
    }

    private static GeneGridLayout.Bar bar(LookChoice look) {
        return GeneGridLayout.BARS.stream()
                .filter(entry -> entry.look() == look)
                .findFirst()
                .orElseThrow();
    }

    /** The default values with another edit threshold; the horn lists open at 75 %. */
    private static EditGates withEditThreshold(int editThreshold) {
        return new EditGates(
                GATES.cloneThreshold(),
                editThreshold,
                GATES.genderSureThreshold(),
                GATES.genderRandomChance(),
                GATES.donorSlotThresholds(),
                GATES.donorMaxShare(),
                GATES.attackDefenseThreshold(),
                GATES.clonesPerEditSlot(),
                GATES.startingEditSlots(),
                GATES.specialSlotThresholds(),
                GATES.variationPercent(),
                GATES.sliderRangeAtEditThreshold(),
                GATES.sliderRangeAtFull(),
                GATES.previewCensorBelow(),
                GATES.hornListThreshold(),
                GATES.randomGeneRange(),
                GATES.rabbitAlbinoChance());
    }

    // What keeps the picks on the page

    /** Each click of the page that makes a new look out of the old one. */
    @Test
    void bothPicksStayWhenThePageChangesAnotherLook() {
        DriveData drive = unlocked(ALBINO).withHatch(base).withHatch(base, "sorna");
        DinoData start = genome().withGenderChoice(GenderChoice.MALE, false);
        DinoData picked = PigmentPicks.pick(model(start, drive), ALBINO);
        picked = ChoiceList.pick(model(picked, drive), LookChoice.YELLOW_TIPS, "off");
        NamedVariant blue = blue();

        DinoData sorna = ChoiceList.pick(model(picked, drive), LookChoice.PHENOTYPE, "sorna");
        assertEquals("sorna", sorna.lookChoices().phenotype().modelVariant());
        assertBoth(sorna, "another variant");
        DinoData named = VariantPicks.pickNamed(model(picked, drive), blue, null);
        assertEquals(Optional.of("blue"), named.lookChoices().phenotype().namedVariant());
        assertBoth(named, "a new named variant");
        DinoData kept =
                VariantPicks.pickNamed(model(picked, drive), blue, withPigment(named, null));
        assertEquals(Optional.of("blue"), kept.lookChoices().phenotype().namedVariant());
        assertBoth(kept, "a named variant that the Sequencer keeps");
        DinoData bald = ChoiceList.toggle(model(sorna, drive), new VariantLayer("sorna", "quills"));
        assertTrue(bald.lookChoices().phenotype().layers().isPresent());
        assertBoth(bald, "a layer turned off");
        assertBoth(
                GeneControl.gender(model(bald, drive), GenderChoice.RANDOM), "a click on the sex");
        DinoData horns =
                ChoiceList.pick(model(sorna, hatchedMore(drive)), LookChoice.HORN_SET, "horn2");
        assertEquals(Optional.of("horn2"), horns.lookChoices().hornSet());
        assertBoth(horns, "a horn set");
    }

    // The preview

    /**
     * The preview's animal has both copies of the condition and a fixed look, with the donor tints
     * too. The genome that the page sends has the pick alone.
     */
    @Test
    void thePreviewShowsThePickedConditionAndTheWishHoldsNoCopies() {
        PigmentLook fixed =
                new PigmentLook(
                        new HalfLook(
                                0.8,
                                1,
                                Optional.of(new Piebald(PiebaldPattern.EXTREMITIES, 5, 0.625)),
                                1),
                        Optional.empty(),
                        Optional.empty());
        DriveData drive = unlocked(ALBINO, PIEBALD).withSample(dna(EntityTypes.TURTLE, 1));
        DinoData mix = genome().withGenderChoice(GenderChoice.FEMALE, false);
        mix.setBasePercentage(90);
        mix.addEntity(new DinoData.EntityInfo(EntityTypes.TURTLE, null), 10);
        for (DinoData start : List.of(genome(), mix)) {
            for (PigmentCondition condition : List.of(ALBINO, PIEBALD)) {
                EditModel model = model(PigmentPicks.pick(model(start, drive), condition), drive);

                DinoData shown = PreviewSubject.shownGenome(model.candidate(), model.sources());

                assertEquals(
                        PigmentGenes.NORMAL.with(condition.gene(), condition, condition),
                        shown.pigment());
                assertEquals(fixed, shown.variation().pigmentLook());
                assertEquals(PigmentGenes.NORMAL, model.candidate().pigment(), "the wish");
                assertTrue(model.candidate().variation().isEmpty(), "the wish");
                assertEquals(EditVerdict.OK, model.verdictAgainst(start));
                assertTrue(model.isSendable(start));
            }
        }
        EditModel none = model(genome(), drive);
        DinoData plain = PreviewSubject.shownGenome(none.candidate(), none.sources());
        assertEquals(PigmentGenes.NORMAL, plain.pigment());
        assertEquals(PigmentLook.NONE, plain.variation().pigmentLook());
    }

    // Helpers

    private void assertClosed(Component reason, EditModel model) {
        ChoiceList.Layers layers = shown(model, NARROW);
        ChoiceList.Line row = row(layers);
        assertTrue(row.greyed(), "the row takes a click: " + reason);
        assertEquals(reason, row.cutText());
        assertEquals(model.candidate(), click(model), "a click on the closed row");
        assertEquals(
                CommonComponents.joinForNarration(
                        Component.translatable(
                                GeneGrid.KEY + "row",
                                PIGMENT,
                                Component.translatable(GeneGrid.KEY + "pigment.none")),
                        reason),
                focused(layers).getMessage());
    }

    private static void assertBoth(DinoData genome, String what) {
        LookChoices look = genome.lookChoices();
        assertEquals(Optional.of(ALBINO), look.phenotype().pigment(), what + ": the condition");
        assertEquals(Optional.of(false), look.yellowTips(), what + ": the tips");
    }

    /** The row: it stands over the Layers heading, below the Variant row and its alert. */
    private static ChoiceList.Line row(ChoiceList.Layers layers) {
        List<Component> names = new ArrayList<>();
        for (ChoiceList.Line line : layers.rows()) {
            names.add(line.name());
        }
        int place = names.indexOf(Component.translatable(GeneGrid.KEY + "layers")) - 1;
        assertEquals(PIGMENT, names.get(place), names.toString());
        return layers.rows().get(place);
    }

    /** The tag of the row, which the list narrates with the row's name. */
    private Component tagOf(EditModel model, ToIntFunction<String> width) {
        ChoiceList.Layers layers = shown(model, width);
        row(layers);
        var text = (TranslatableContents) focused(layers).getMessage().getContents();
        return (Component) text.getArgs()[1];
    }

    /** Clicks the row by the keyboard, and returns the candidate that the list has then. */
    private DinoData click(EditModel model) {
        ChoiceList.Layers layers = focused(shown(model, NARROW));
        assertTrue(layers.keyPressed(new KeyEvent(GLFW.GLFW_KEY_ENTER, 0, 0)), "no key taken");
        return this.changed;
    }

    /** The list with the keyboard on the Pigment row: Tab goes on from the Variant row. */
    private static ChoiceList.Layers focused(ChoiceList.Layers layers) {
        assertTrue(layers.keyPressed(new KeyEvent(GLFW.GLFW_KEY_TAB, 0, 0)));
        return layers;
    }

    private ChoiceList.Layers shown(EditModel model, ToIntFunction<String> width) {
        this.changed = model.candidate();
        var layers = new ChoiceList.Layers(next -> this.changed = next, () -> {});
        layers.visible = true;
        layers.show(model, width, -1);
        return layers;
    }

    private static Component name(String condition) {
        return Component.translatable("pigment_condition.projectnublar." + condition);
    }

    private static Component cycled(Component name) {
        return Component.translatable(GeneGrid.KEY + "cycle", name);
    }

    private static NamedVariant blue() {
        return new NamedVariant("blue", "sorna", Map.of(Genes.byName("aggression"), 20.0));
    }

    private static DinoData genome() {
        return EditModel.cleanGenome(base);
    }

    private static DinoData withPigment(DinoData genome, @Nullable PigmentCondition condition) {
        Phenotype look = genome.lookChoices().phenotype().withPigment(condition);
        return ChoiceList.phenotype(genome, look);
    }

    private static EditModel model(DinoData candidate, DriveData drive) {
        return model(candidate, drive, GATES);
    }

    private static EditModel model(DinoData candidate, DriveData drive, EditGates gates) {
        List<SkinSet> sets = LookRowsTest.setsOf(LookRowsTest.SORNA);
        List<BaseSpecies.ColourLayer> layers = new ArrayList<>();
        for (SkinSet set : sets) {
            for (String layer : List.of(BaseSpecies.BASE_LAYER, "belly", "stripes")) {
                layers.add(new BaseSpecies.ColourLayer(new VariantLayer(set.id(), layer), null));
            }
        }
        layers.add(new BaseSpecies.ColourLayer(new VariantLayer("sorna", "quills"), null));
        BaseSpecies facts =
                new BaseSpecies(
                        true,
                        false,
                        true,
                        sets.stream().map(SkinSet::id).toList(),
                        layers,
                        HornLook.lookLists(),
                        List.of(),
                        Map.of(),
                        List.of(blue()),
                        sets,
                        LookRowsTest.RAPTOR_ROWS);
        return EditModel.of(
                candidate,
                new EditModel.Sources(
                        drive,
                        GeneTable.current(),
                        gates,
                        RiskCoefficients.DEFAULTS,
                        facts,
                        donor -> DIM));
    }

    /** A drive with two edit slots and nothing unlocked. */
    private static DriveData drive(int basePercent) {
        return DriveData.EMPTY
                .withId(DRIVE_ID)
                .withSample(dna(base, basePercent / 100.0))
                .withSample(dna(EntityTypes.TURTLE, 1));
    }

    private static DriveData unlocked(PigmentCondition... conditions) {
        DriveData drive = drive(100);
        for (PigmentCondition condition : conditions) {
            drive = drive.withUnlockedPigment(base, condition);
        }
        return drive;
    }

    /** The drive with the clones for one more edit slot. */
    private static DriveData hatchedMore(DriveData drive) {
        return drive.withHatch(base).withHatch(base).withHatch(base);
    }

    private static DNAData dna(EntityType<?> type, double fraction) {
        DNAData sample = new DNAData();
        sample.setEntityType(type);
        sample.setDnaPercentage(fraction);
        return sample;
    }

    /** The English texts of the row; any other text is its key. */
    private static final class RowTexts extends Language {
        private final Map<String, String> texts =
                Map.of(
                        GeneGrid.KEY + "cycle",
                        "‹ %s ›",
                        GeneGrid.KEY + "pigment",
                        "Pigment",
                        GeneGrid.KEY + "pigment.none",
                        "None",
                        "pigment_condition.projectnublar.cyan",
                        "Cyan",
                        "pigment_condition.projectnublar.ino",
                        "Ino",
                        "pigment_condition.projectnublar.axanthic",
                        "Axanthic",
                        "pigment_condition.projectnublar.melanistic",
                        "Melanistic");

        @Override
        public String getOrDefault(String key, String defaultValue) {
            return this.texts.getOrDefault(key, defaultValue);
        }

        @Override
        public boolean has(String key) {
            return this.texts.containsKey(key);
        }

        @Override
        public boolean isDefaultRightToLeft() {
            return false;
        }

        @Override
        public FormattedCharSequence getVisualOrder(FormattedText text) {
            return sink -> true;
        }
    }
}
