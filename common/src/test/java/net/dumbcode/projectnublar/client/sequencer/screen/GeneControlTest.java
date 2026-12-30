package net.dumbcode.projectnublar.client.sequencer.screen;

import static net.dumbcode.projectnublar.client.sequencer.screen.GeneGridTest.genome;
import static net.dumbcode.projectnublar.client.sequencer.screen.GeneGridTest.layerModel;
import static net.dumbcode.projectnublar.client.sequencer.screen.GeneGridTest.model;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.EditVerdict;
import net.dumbcode.projectnublar.api.dinosaur.GenderChoice;
import net.dumbcode.projectnublar.api.dinosaur.LookChoice;
import net.dumbcode.projectnublar.api.dinosaur.VariantLayer;
import net.dumbcode.projectnublar.api.gene.Genes;
import net.dumbcode.projectnublar.gui.motion.ContrastLevel;
import net.dumbcode.projectnublar.gui.widget.CentredSlider;
import net.dumbcode.projectnublar.gui.widget.CycleChip;
import net.dumbcode.projectnublar.gui.widget.RaisedPanel;
import net.minecraft.client.gui.Font;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.util.FormattedCharSequence;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.lwjgl.glfw.GLFW;

/** The Advanced controls use the same facts, slot costs and gates as the server. */
class GeneControlTest {
    private static final String EN_US = "/assets/projectnublar/lang/en_us.json";

    private final GeneGridTest fixture = new GeneGridTest();

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @BeforeEach
    void setUp() {
        fixture.publishGenes();
    }

    @AfterEach
    void restore() {
        fixture.restoreGenes();
    }

    /**
     * GeneGrid only. The host supplies the close callback and stands in for the screen widgets.
     * This checks keyboard selection and callback ordering. EditPage.openGene needs a live screen.
     */
    @Test
    void keyboardPickReplacesTheNumberPanelWithOnlyThePhenotypeList() {
        var panel = new RaisedPanel(SequencerWidgetLooks.raisedPanel(ContrastLevel.STANDARD));
        var layers = new ChoiceList.Layers(ignored -> {}, () -> {});
        class Host {
            final GeneGrid grid = new GeneGrid(this::open);

            void open(GeneGridLayout.Bar next) {
                grid.closePrevious(next, this::close);
                if (next.look() == LookChoice.PHENOTYPE) {
                    layers.visible = true;
                } else {
                    panel.open(GeneGrid.name(next), -1, 0);
                }
            }

            void close() {
                panel.close();
                layers.close();
                grid.clearPick();
            }
        }
        GeneGrid grid = new Host().grid;
        grid.visible = true;
        grid.show(model(100, genome()));
        grid.pick(GeneGridTest.bar("immunity"));
        assertTrue(panel.isOpen());
        assertFalse(layers.visible);
        var right = new KeyEvent(GLFW.GLFW_KEY_RIGHT, 0, 0);
        var enter = new KeyEvent(GLFW.GLFW_KEY_ENTER, 0, 0);
        // Phenotype is the last populated bar until there are horn or special entries.
        while (grid.keyPressed(right)) {
            assertTrue(panel.isOpen());
        }
        assertTrue(grid.keyPressed(enter));
        assertEquals(LookChoice.PHENOTYPE, grid.picked().look());
        assertTrue(layers.visible);
        assertFalse(panel.isOpen());
    }

    @Test
    void numberSliderHasBothRangeEndsAndResetFreesTheFilledPip() {
        var gene = Genes.byName("immunity");
        EditModel edited = model(80, GeneControl.number(genome(), gene, 17));
        assertEquals(17, GeneControl.range(edited, gene));
        var slider =
                new CentredSlider(
                        SequencerWidgetLooks.centredSlider(ContrastLevel.STANDARD),
                        Component.empty(),
                        ignored -> {},
                        ignored -> {});
        slider.setRange(GeneControl.range(edited, gene));
        assertEquals("-17%", slider.lowRangeText().getString());
        assertEquals("+17%", slider.highRangeText().getString());
        assertEquals(2, edited.editSlots());
        assertTrue(GeneControl.filled(edited, 0));
        assertFalse(GeneControl.filled(edited, 1));
        EditModel reset = model(80, GeneControl.number(edited.candidate(), gene, 0));
        assertEquals(2, reset.editSlotsFree());
        assertEquals(0D, reset.geneValues().percent(gene), 1e-9);
        assertEquals(1, edited.editsUsed());
    }

    @Test
    void noSlotLocksOnlyNewEditsAndStrengthNeedsNinety() {
        var speed = Genes.byName("speed");
        var strength = Genes.byName("strength");
        EditModel below = model(80, genome());
        assertEquals(0, GeneControl.range(below, strength));
        var bar = GeneGridTest.bar("strength");
        assertEquals(
                Component.translatable(GeneGrid.KEY + "needs", GeneGrid.name(bar), 90),
                GeneGrid.reason(bar, below));
        DinoData full =
                GeneControl.number(
                        GeneControl.number(genome(), speed, 10), Genes.byName("immunity"), 5);
        EditModel at = model(90, full);
        assertEquals(0, GeneControl.range(at, strength));
        assertTrue(GeneControl.range(at, speed) > 0);
        assertEquals(List.of(GenderChoice.RANDOM), GeneControl.genders(at));
    }

    @Test
    void genderCyclesInOrderWithSureAndChanceTextAndResetsToRandom() {
        assertEquals(Component.empty(), GeneControl.genderHint(model(80, genome())));
        assertEquals(
                List.of(GenderChoice.MALE, GenderChoice.FEMALE, GenderChoice.RANDOM),
                GeneControl.genders(model(80, genome())));
        DinoData unsure = GeneControl.gender(model(79, genome()), GenderChoice.MALE);
        assertEquals(0, model(79, unsure).editsUsed());
        assertEquals(
                Component.translatable(GeneGrid.KEY + "chance", 30),
                GeneControl.genderHint(model(79, unsure)));
        DinoData male = GeneControl.gender(model(80, genome()), GenderChoice.MALE);
        assertEquals(1, model(80, male).editsUsed());
        assertEquals(
                Component.translatable(GeneGrid.KEY + "sure", 80),
                GeneControl.genderHint(model(80, male)));
        DinoData reset = GeneControl.gender(model(80, male), GenderChoice.RANDOM);
        assertEquals(GenderChoice.RANDOM, reset.genderChoice());
        assertEquals(0, model(80, reset).editsUsed());
    }

    /**
     * A Male picked at 79 % stays at its chance at 80 % with a free slot, and "Make sure" shows:
     * its click makes the Male sure and takes the slot (D906).
     */
    @Test
    void anUnsurePickWithAFreeSlotTurnsSureOnlyByTheMakeSureButton() {
        DinoData unsure = GeneControl.gender(model(79, genome()), GenderChoice.MALE);
        EditModel at = model(80, unsure);
        assertFalse(at.isGenderSure(), "the DNA alone made the Male sure");
        assertEquals(Component.translatable(GeneGrid.KEY + "unsure", 30), GeneControl.sexLine(at));
        assertTrue(GeneControl.canMakeSure(at));

        EditModel clicked = model(80, GeneControl.sure(at));

        assertTrue(clicked.isGenderSure());
        assertEquals(GenderChoice.MALE, clicked.candidate().genderChoice());
        assertEquals(1, clicked.editsUsed());
        assertEquals(EditVerdict.OK, clicked.verdict());
        assertFalse(GeneControl.canMakeSure(clicked), "the button stays on a sure Male");
    }

    @Test
    void theMakeSureButtonHidesWithTooLittleDnaNoFreeSlotOrRandom() {
        DinoData male = genome().withGenderChoice(GenderChoice.MALE, false);
        assertFalse(GeneControl.canMakeSure(model(79, male)), "at 79 % DNA");
        assertFalse(GeneControl.canMakeSure(model(80, maleWithFullSlots())), "with full slots");
        assertFalse(GeneControl.canMakeSure(model(80, genome())), "for Random");
    }

    @Test
    void anUnsurePickWithNoFreeSlotStillShowsItsChanceAtEightyPercent() {
        EditModel unsure = model(80, maleWithFullSlots());
        assertEquals(0, unsure.editSlotsFree());
        assertFalse(unsure.isGenderSure());
        assertEquals(
                Component.translatable(GeneGrid.KEY + "chance", 30),
                GeneControl.genderHint(unsure));
        assertEquals(
                Component.translatable(GeneGrid.KEY + "unsure", 30), GeneControl.sexLine(unsure));
    }

    @Test
    void aRandomChoiceShowsNoChanceAtAnyDna() {
        for (int dna : new int[] {70, 79, 80, 100}) {
            EditModel random = model(dna, genome());
            assertEquals(Component.empty(), GeneControl.genderHint(random), dna + " % DNA");
            assertEquals(Component.empty(), GeneControl.sexLine(random), dna + " % DNA");
        }
    }

    @Test
    void theControlLineOfAnUnsureChoiceIsTheShortChanceText() {
        for (GenderChoice choice : List.of(GenderChoice.MALE, GenderChoice.FEMALE)) {
            DinoData pick = GeneControl.gender(model(79, genome()), choice);
            assertEquals(
                    Component.translatable(GeneGrid.KEY + "unsure", 30),
                    GeneControl.sexLine(model(79, pick)));
            DinoData sure = GeneControl.gender(model(80, genome()), choice);
            assertEquals(
                    Component.translatable(GeneGrid.KEY + "sure", 80),
                    GeneControl.sexLine(model(80, sure)));
        }
    }

    @Test
    void theTooltipOfALockedSexControlHasTheChanceAndTheReason() {
        Component chance = Component.translatable(GeneGrid.KEY + "chance", 30);
        Component reason = Component.translatable(GeneGrid.KEY + "full");
        DinoData male = maleWithFullSlots();
        assertEquals(
                CommonComponents.joinLines(chance, reason),
                GeneControl.genderTooltip(model(80, male)));
        // Below the sure threshold a pick takes no slot, so full slots do not lock the control.
        assertEquals(chance, GeneControl.genderTooltip(model(79, male)));
        DinoData random = male.withGenderChoice(GenderChoice.RANDOM, false);
        assertEquals(reason, GeneControl.genderTooltip(model(80, random)));
        assertNull(GeneControl.genderTooltip(model(80, genome())), "a free Random has no tooltip");
    }

    @Test
    void theChanceLineAndTheLockReasonFitTheirRowsUncutAndResetIsBelowThem() throws IOException {
        Language before = Language.getInstance();
        Font font = new GameWidths();
        try {
            Language.inject(shippedEnglish());
            FittedText line = GeneControl.fitSexLine(model(80, maleWithFullSlots()), font);
            assertEquals("30% random", line.shown().getString());
            FittedText lock =
                    GeneControl.fitLock(
                            Component.translatable(GeneGrid.KEY + "full"),
                            EditLayout.panelBox().width(),
                            font);
            assertEquals("No free edit slot", lock.shown().getString());
            // The chip draws its text 4 px from its left edge and needs its 3 px of edge right.
            assertEquals("Make sure (1 slot)", GeneControl.MAKE_SURE.getString());
            int textRight = 4 + font.width(GeneControl.MAKE_SURE);
            assertTrue(textRight + 3 <= GeneControl.MAKE_SURE_WIDTH, "the button is too narrow");
        } finally {
            Language.inject(before);
        }
        int lineBottom = GeneControl.SEX_LINE_TOP + font.lineHeight;
        assertTrue(lineBottom <= GeneControl.SEX_LOCK_TOP);
        assertTrue(lineBottom <= GeneControl.resetGenderTop(false));
        assertTrue(lineBottom <= GeneControl.MAKE_SURE_TOP);
        int buttonBottom = GeneControl.MAKE_SURE_TOP + CycleChip.HEIGHT;
        assertTrue(buttonBottom <= GeneControl.resetGenderTop(true));
        int lockBottom = GeneControl.SEX_LOCK_TOP + font.lineHeight;
        assertTrue(lockBottom <= GeneControl.resetGenderTop(true));
        // The last pixel row is the panel's edge.
        int resetBottom = GeneControl.resetGenderTop(true) + TextButton.HEIGHT;
        assertTrue(resetBottom < GeneControl.PANEL_HEIGHT);
    }

    @Test
    void theHornsHeaderIsWhole() throws IOException {
        Language before = Language.getInstance();
        try {
            Language.inject(shippedEnglish());
            Font font = new GameWidths();
            int editsWidth = font.width(Component.translatable(GeneGrid.KEY + "edits"));
            Component usage = Component.literal("2 / 6");
            for (boolean narrow : new boolean[] {false, true}) {
                var box = EditLayout.forFrame(narrow).genePanel;
                var panel =
                        new RaisedPanel(SequencerWidgetLooks.raisedPanel(ContrastLevel.STANDARD));
                panel.place(box);
                var number =
                        GeneControl.fitHeader(
                                GeneGridTest.bar("immunity"),
                                GeneGrid.name(GeneGridTest.bar("immunity")),
                                box.width(),
                                6,
                                editsWidth,
                                font);
                assertTrue(number.showsEdits());
                assertEquals(5, number.pipCount());
                assertEquals(usage, number.tooltip(90, usage));
                assertEquals(1, number.scrollLimit());

                Map<LookChoice, String> horns =
                        Map.of(
                                LookChoice.HORN_SET, "Horn set",
                                LookChoice.HORN_COLOUR, "Horn color",
                                LookChoice.YELLOW_TIPS, "Yellow tips");
                for (var horn : horns.entrySet()) {
                    var bar =
                            GeneGridLayout.BARS.stream()
                                    .filter(entry -> entry.look() == horn.getKey())
                                    .findFirst()
                                    .orElseThrow();
                    String expected = horn.getValue();
                    var header =
                            GeneControl.fitHeader(
                                    bar, GeneGrid.name(bar), box.width(), 5, editsWidth, font);
                    panel.open(header.title().shown(), -1, 0);
                    assertEquals(expected, panel.title().getString());
                    assertFalse(header.title().cut());
                    assertFalse(header.showsEdits());
                    assertEquals(0, header.pipCount());
                    assertEquals(header.title().full(), header.tooltip(6, usage));
                    assertNull(header.tooltip(90, usage));
                    int last = box.left() + 5 + header.title().width() - 1;
                    assertFalse(panel.isOnCloseMark(last, box.top() + 6, 1));
                    assertTrue(panel.isOnCloseMark(box.right() - 11, box.top() + 6, 1));
                    // A sixth slot would normally make the strip interactive.
                    var extra =
                            GeneControl.fitHeader(
                                    bar, GeneGrid.name(bar), box.width(), 6, editsWidth, font);
                    assertEquals(0, extra.scrollLimit());
                }
            }
        } finally {
            Language.inject(before);
        }
    }

    @Test
    void hornPicksNeedSeventyFiveAndCostOneWhileTheModelVariantCostsNone() {
        for (LookChoice horn : List.of(LookChoice.HORN_COLOUR, LookChoice.HORN_SET)) {
            assertEquals(genome(), ChoiceList.pick(model(74, genome()), horn, "one"));
            DinoData picked = ChoiceList.pick(model(75, genome()), horn, "one");
            assertEquals(1, picked.editCount());
            // The test species lists no horn id, so the check refuses this one (F7).
            assertEquals(EditVerdict.LOOK_CLOSED, model(75, picked).verdict());
            assertEquals(genome(), ChoiceList.pick(model(75, picked), horn, "one"));
        }
        DinoData set = ChoiceList.pick(model(100, genome()), LookChoice.PHENOTYPE, "sorna");
        assertEquals("sorna", set.lookChoices().phenotype().modelVariant());
        assertEquals(0, set.editCount());
        assertEquals(genome(), ChoiceList.pick(model(99, genome()), LookChoice.PHENOTYPE, "sorna"));
    }

    @Test
    void specialPicksStopAtTheSpecialAndEditLimitsButCanAlwaysBeRemoved() {
        var special = LookChoice.SPECIAL_GENE;
        DinoData one = ChoiceList.pick(model(70, genome()), special, "one");
        assertEquals(one, ChoiceList.pick(model(70, one), special, "two"));
        DinoData two = ChoiceList.pick(model(100, one), special, "two");
        assertEquals(2, two.editCount());
        assertEquals(two, ChoiceList.pick(model(100, two), special, "three"));
        assertEquals(one, ChoiceList.pick(model(100, two), special, "two"));
    }

    @Test
    void tabThenShiftDownMovesBellyAndTheGripCanMoveItBackBeforeRelease() {
        DinoData whole = ChoiceList.pick(layerModel(genome()), LookChoice.PHENOTYPE, "sorna");
        DinoData male = GeneControl.gender(layerModel(whole), GenderChoice.MALE);
        var changed = new AtomicReference<>(male);
        var sent = new AtomicReference<DinoData>();
        var layers = new ChoiceList.Layers(changed::set, () -> sent.set(changed.get()));
        layers.visible = true;
        layers.show(layerModel(male), String::length, -1);
        KeyEvent tab = new KeyEvent(GLFW.GLFW_KEY_TAB, 0, 0);
        assertTrue(layers.keyPressed(tab)); // Pigment
        assertTrue(layers.keyPressed(tab)); // Base
        assertTrue(layers.keyPressed(tab)); // Belly
        assertTrue(layers.keyPressed(new KeyEvent(GLFW.GLFW_KEY_DOWN, 0, GLFW.GLFW_MOD_SHIFT)));
        var belly = new VariantLayer("sorna", "belly");
        assertEquals(belly, ChoiceList.order(layerModel(sent.get())).get(1));
        layers.show(layerModel(sent.get()), String::length, -1);
        assertEquals(
                Component.translatable(GeneGrid.KEY + "place", layers.rows().get(5).name(), 2, 2),
                layers.getMessage());
        var button = new MouseButtonInfo(0, 0);
        layers.onClick(new MouseButtonEvent(3, 55, button), false);
        var up = new MouseButtonEvent(3, 45, button);
        layers.onDrag(up, 0, -10);
        assertEquals(belly, ChoiceList.order(layerModel(changed.get())).getFirst());
        assertEquals(belly, ChoiceList.order(layerModel(sent.get())).get(1));
        layers.onRelease(up);
        assertEquals(changed.get(), sent.get());
    }

    @Test
    void mixedLayersFollowSexAndMoveOnlyInsideTheOrder() {
        DinoData whole = ChoiceList.pick(layerModel(genome()), LookChoice.PHENOTYPE, "sorna");
        assertFalse(ChoiceList.layersOpen(layerModel(whole)));
        DinoData male = GeneControl.gender(layerModel(whole), GenderChoice.MALE);
        assertTrue(ChoiceList.layersOpen(layerModel(male)));
        VariantLayer belly = new VariantLayer("sorna", "belly");
        VariantLayer stripes = new VariantLayer("sorna", "stripes");
        VariantLayer spots = new VariantLayer("nublar", "spots");
        assertEquals(List.of(belly, stripes), ChoiceList.order(layerModel(male)));
        DinoData mixed = ChoiceList.toggle(layerModel(male), spots);
        assertEquals(List.of(belly, stripes, spots), ChoiceList.order(layerModel(mixed)));
        DinoData moved = ChoiceList.move(layerModel(mixed), spots, 1);
        assertEquals(List.of(belly, spots, stripes), ChoiceList.order(layerModel(moved)));
        assertEquals(EditVerdict.OK, layerModel(moved).verdict());
        assertEquals(male.editCount(), moved.editCount());
        assertEquals(
                moved, ChoiceList.toggle(layerModel(moved), new VariantLayer("nublar", "crest")));
        assertEquals(moved, ChoiceList.move(layerModel(moved), belly, -1));
        assertEquals(
                List.of(belly, stripes),
                ChoiceList.order(layerModel(ChoiceList.toggle(layerModel(moved), spots))));
        DinoData reset = GeneControl.gender(layerModel(moved), GenderChoice.RANDOM);
        assertTrue(reset.lookChoices().phenotype().layers().isEmpty());
        assertEquals(EditVerdict.OK, layerModel(reset).verdict());
    }

    /** A Male pick that no slot makes sure: two gene edits fill the slots of a new drive. */
    private static DinoData maleWithFullSlots() {
        DinoData full = GeneControl.number(genome(), Genes.byName("speed"), 10);
        return GeneControl.number(full, Genes.byName("immunity"), 5)
                .withGenderChoice(GenderChoice.MALE, false);
    }

    /** A language that reads the shipped texts. */
    private static Language shippedEnglish() throws IOException {
        Map<String, String> texts = new HashMap<>();
        try (InputStream stream = GeneControlTest.class.getResourceAsStream(EN_US)) {
            assertNotNull(stream, EN_US + " is missing from the test classpath");
            Language.loadFromJson(stream, texts::put);
        }
        return new Language() {
            @Override
            public String getOrDefault(String key, String defaultValue) {
                return texts.getOrDefault(key, defaultValue);
            }

            @Override
            public boolean has(String key) {
                return texts.containsKey(key);
            }

            @Override
            public boolean isDefaultRightToLeft() {
                return false;
            }

            @Override
            public FormattedCharSequence getVisualOrder(FormattedText text) {
                return sink -> true;
            }
        };
    }

    /** The advances of the game's Latin letters (its {@code ascii.png}), without its glyphs. */
    private static final class GameWidths extends Font {
        GameWidths() {
            super(null);
        }

        @Override
        public int width(FormattedText text) {
            return width(text.getString());
        }

        @Override
        public int width(String text) {
            return text.chars()
                    .map(letter ->
                            switch (letter) {
                                case 'i' -> 2;
                                case 'l' -> 3;
                                case ' ', 't', '(', ')' -> 4;
                                case 'f', 'k' -> 5;
                                default -> 6;
                            })
                    .sum();
        }
    }
}
