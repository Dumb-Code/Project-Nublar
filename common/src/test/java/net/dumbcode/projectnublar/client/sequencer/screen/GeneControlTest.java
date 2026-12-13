package net.dumbcode.projectnublar.client.sequencer.screen;

import static net.dumbcode.projectnublar.client.sequencer.screen.GeneGridTest.genome;
import static net.dumbcode.projectnublar.client.sequencer.screen.GeneGridTest.model;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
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
import net.dumbcode.projectnublar.gui.widget.RaisedPanel;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.network.chat.Component;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.lwjgl.glfw.GLFW;

/** The Advanced controls use the same facts, slot costs and gates as the server. */
class GeneControlTest {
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
        DinoData male = GeneControl.gender(model(79, genome()), GenderChoice.MALE);
        assertEquals(0, model(79, male).editsUsed());
        assertEquals(
                Component.translatable(GeneGrid.KEY + "chance", 30),
                GeneControl.genderHint(model(79, male)));
        assertEquals(1, model(80, male).editsUsed());
        assertEquals(
                Component.translatable(GeneGrid.KEY + "sure", 80),
                GeneControl.genderHint(model(80, male)));
        DinoData reset = GeneControl.gender(model(80, male), GenderChoice.RANDOM);
        assertEquals(GenderChoice.RANDOM, reset.genderChoice());
        assertEquals(0, model(80, reset).editsUsed());
    }

    @Test
    void hornPicksNeedSeventyFiveAndCostOneWhileTheModelVariantCostsNone() {
        for (LookChoice horn : List.of(LookChoice.HORN_COLOUR, LookChoice.HORN_SET)) {
            assertEquals(genome(), ChoiceList.pick(model(74, genome()), horn, "one"));
            DinoData picked = ChoiceList.pick(model(75, genome()), horn, "one");
            assertEquals(1, picked.editCount());
            // The species lists no horn id until F2.2, so the check refuses this one (F7).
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
        DinoData whole = ChoiceList.pick(model(100, genome()), LookChoice.PHENOTYPE, "sorna");
        DinoData male = GeneControl.gender(model(100, whole), GenderChoice.MALE);
        var changed = new AtomicReference<>(male);
        var sent = new AtomicReference<DinoData>();
        var layers = new ChoiceList.Layers(changed::set, () -> sent.set(changed.get()));
        layers.visible = true;
        layers.show(model(100, male), String::length, -1, List.of());
        KeyEvent tab = new KeyEvent(GLFW.GLFW_KEY_TAB, 0, 0);
        assertTrue(layers.keyPressed(tab)); // Base
        assertTrue(layers.keyPressed(tab)); // Belly
        assertTrue(layers.keyPressed(new KeyEvent(GLFW.GLFW_KEY_DOWN, 0, GLFW.GLFW_MOD_SHIFT)));
        var belly = new VariantLayer("sorna", "belly");
        assertEquals(belly, ChoiceList.order(model(100, sent.get())).get(1));
        layers.show(model(100, sent.get()), String::length, -1, List.of());
        assertEquals(
                Component.translatable(GeneGrid.KEY + "place", layers.rows().get(4).name(), 2, 2),
                layers.getMessage());
        var button = new MouseButtonInfo(0, 0);
        layers.onClick(new MouseButtonEvent(3, 45, button), false);
        var up = new MouseButtonEvent(3, 35, button);
        layers.onDrag(up, 0, -10);
        assertEquals(belly, ChoiceList.order(model(100, changed.get())).getFirst());
        assertEquals(belly, ChoiceList.order(model(100, sent.get())).get(1));
        layers.onRelease(up);
        assertEquals(changed.get(), sent.get());
    }

    @Test
    void mixedLayersFollowSexAndMoveOnlyInsideTheOrder() {
        DinoData whole = ChoiceList.pick(model(100, genome()), LookChoice.PHENOTYPE, "sorna");
        assertFalse(ChoiceList.layersOpen(model(100, whole)));
        DinoData male = GeneControl.gender(model(100, whole), GenderChoice.MALE);
        assertTrue(ChoiceList.layersOpen(model(100, male)));
        VariantLayer belly = new VariantLayer("sorna", "belly");
        VariantLayer stripes = new VariantLayer("sorna", "stripes");
        VariantLayer spots = new VariantLayer("nublar", "spots");
        assertEquals(List.of(belly, stripes), ChoiceList.order(model(100, male)));
        DinoData mixed = ChoiceList.toggle(model(100, male), spots);
        assertEquals(List.of(belly, stripes, spots), ChoiceList.order(model(100, mixed)));
        DinoData moved = ChoiceList.move(model(100, mixed), spots, 1);
        assertEquals(List.of(belly, spots, stripes), ChoiceList.order(model(100, moved)));
        assertEquals(EditVerdict.OK, model(100, moved).verdict());
        assertEquals(male.editCount(), moved.editCount());
        assertEquals(
                moved, ChoiceList.toggle(model(100, moved), new VariantLayer("nublar", "crest")));
        assertEquals(moved, ChoiceList.move(model(100, moved), belly, -1));
        assertEquals(
                List.of(belly, stripes),
                ChoiceList.order(model(100, ChoiceList.toggle(model(100, moved), spots))));
        DinoData reset = GeneControl.gender(model(100, moved), GenderChoice.RANDOM);
        assertTrue(reset.lookChoices().phenotype().layers().isEmpty());
        assertEquals(EditVerdict.OK, model(100, reset).verdict());
    }
}
