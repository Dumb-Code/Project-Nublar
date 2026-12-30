package net.dumbcode.projectnublar.client.sequencer.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.HiddenColours;
import net.dumbcode.projectnublar.api.dinosaur.LayerColour;
import net.dumbcode.projectnublar.api.dinosaur.VariantLayer;
import net.dumbcode.projectnublar.api.gene.GeneData;
import net.dumbcode.projectnublar.api.gene.GeneTable;
import net.dumbcode.projectnublar.config.EditGates;
import net.dumbcode.projectnublar.gui.motion.ContrastLevel;
import net.dumbcode.projectnublar.gui.widget.ColourSwatch;
import net.dumbcode.projectnublar.network.s2c.EditViewPayload;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * The row of the colour window that shows what the server's view says (F1.5b Task 22): the hidden
 * colour of the selected layer (D799) and the pair that is too close (D796), as information only.
 */
class ColourNotesTest {
    private static final int MENU = 3;
    private static final int RED = 0xFF0000;
    private static final int GREEN = 0x4E9E40;
    private static final VariantLayer BASE = VariantLayer.ownSet("base");
    private static final VariantLayer BELLY = VariantLayer.ownSet("belly");

    /** Red is hidden on the belly, and Base and Belly are too close. */
    private static final EditViewPayload VIEW =
            new EditViewPayload(
                    MENU,
                    1,
                    new HiddenColours(Map.of(BELLY, RED)),
                    Optional.of(new EditViewPayload.ClosePair(BASE, BELLY)),
                    Map.of());

    /** The row in the window: its middle, and an x on each of its two lines. */
    private static final int ROW_Y = 145;

    private static final int HIDDEN_X = 8;
    private static final int TOO_CLOSE_X = 180;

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
                        new GeneData(Map.of(), Map.of("base", List.of(GREEN, RED)))));
    }

    @AfterEach
    void restore() {
        GeneTable.publishLoaded(this.before);
        EditView.clear();
    }

    @Test
    void theHiddenLineShowsNoneOrTheColour() {
        ColourNotes.HiddenLine none = ColourNotes.hiddenLine(VIEW, BASE);
        ColourNotes.HiddenLine red = ColourNotes.hiddenLine(VIEW, BELLY);

        assertEquals(Component.translatable(ColourControl.KEY + "hidden.none"), none.text());
        assertNull(none.swatch());
        assertEquals(Component.translatable(ColourControl.KEY + "hidden.colour"), red.text());
        assertEquals(new ColourSwatch(0xFFFF0000, 0xFFFF0000, 0xFFFF0000), red.swatch());
    }

    @Test
    void withNoViewTheLineShowsNone() {
        ColourNotes notes = new ColourNotes(new WideFont(1), -1);

        notes.follow(null, null, BELLY, false);

        assertEquals(ColourNotes.HIDDEN_NONE, ColourNotes.hiddenLine(null, BELLY).text());
        assertNull(ColourNotes.hiddenLine(null, BELLY).swatch());
        assertEquals(ColourNotes.HIDDEN_NONE, ColourNotes.hiddenLine(VIEW, null).text());
        assertNull(ColourNotes.tooCloseLine(null, null));
        assertNull(notes.lock());
        assertEquals(ColourNotes.HIDDEN_NONE, notes.narration());
    }

    /** The view names a close pair; the colours of that pair still go out with Apply. */
    @Test
    void tooCloseIsInformationOnly() {
        List<DinoData> sent = new ArrayList<>();
        EditCandidate candidate =
                new EditCandidate(
                        wish -> ColourControlTest.model(wish, ColourControlTest.SPECIES),
                        (wish, viewVersion) -> {
                            sent.add(wish);
                            return sent.size();
                        },
                        refused -> {},
                        (stored, picks) -> stored.getBaseDino(),
                        base -> {});
        candidate.follow(ColourControlTest.genome(), EditGates.DEFAULTS);
        EditView.open(MENU, answer -> {});
        EditView.accept(VIEW);
        ColourNotes notes = new ColourNotes(new WideFont(1), -1);
        notes.follow(EditView.current(), null, BELLY, false);
        ColourTry colourTry = new ColourTry();
        colourTry.set(Map.of(BASE, LayerColour.of(GREEN)), candidate.model().candidate());
        EditModel tried =
                ColourControlTest.model(
                        colourTry.applyTo(candidate.model().candidate()),
                        ColourControlTest.SPECIES);

        Component line = ColourNotes.tooCloseLine(EditView.current(), null);

        assertEquals(
                Component.translatable(
                        ColourControl.KEY + "too_close",
                        ColourRules.layerName(null, BASE),
                        ColourRules.layerName(null, BELLY)),
                line);
        assertNull(notes.lock(), "a close pair locked the tools");
        assertFalse(ColourRules.isBusy(colourTry, new PresetSave()), "a close pair holds Apply");
        assertNull(ColourRules.apply(candidate, colourTry, new PresetSave(), tried));
        assertEquals(1, sent.size());
    }

    /**
     * A linked follower locks the tools and says so on the wheel and its strip only; the full edit
     * list locks the window and says so everywhere. The lock is that of the layer followed last.
     */
    @Test
    void theLockNamesItsReason() {
        EditViewPayload view =
                new EditViewPayload(
                        MENU, 1, HiddenColours.NONE, Optional.empty(), Map.of(BELLY, BASE));
        ColourTools tools = new ColourTools(ContrastLevel.STANDARD, changed -> {});
        tools.place(0, 0, 90, 0, 100);
        ColourNotes notes = new ColourNotes(new WideFont(1), -1);

        notes.follow(view, null, BASE, false);
        assertNull(notes.lock(), "the lead's tools are locked");
        assertNull(notes.lockTooltip(tools, 40, 40));
        notes.follow(view, null, BELLY, false);
        assertEquals(ColourNotes.linkedTo(null, BASE), notes.lock());
        assertEquals(ColourNotes.linkedTo(null, BASE), notes.lockTooltip(tools, 40, 40));
        assertEquals(ColourNotes.linkedTo(null, BASE), notes.lockTooltip(tools, 91, 40));
        assertNull(notes.lockTooltip(tools, 150, 40), "another row names the selected one's lead");
        notes.follow(view, null, BELLY, true);
        assertEquals(ColourRules.NO_SLOT, notes.lock());
        assertEquals(ColourRules.NO_SLOT, notes.lockTooltip(tools, 150, 40));
    }

    /** A wide font cuts both lines, which show whole under the pointer; a narrow one cuts none. */
    @Test
    void aCutLineShowsWholeUnderThePointerAndForTheReader() {
        ColourNotes wide = new ColourNotes(new WideFont(6), -1);
        wide.follow(VIEW, null, BELLY, false);
        Component close = ColourNotes.tooCloseLine(VIEW, null);
        assertNotNull(close);

        assertEquals(ColourNotes.HIDDEN, wide.tooltip(HIDDEN_X, ROW_Y));
        assertEquals(close, wide.tooltip(TOO_CLOSE_X, ROW_Y));
        assertNull(wide.tooltip(TOO_CLOSE_X, ROW_Y + 9), "the row takes the buttons' room");
        assertEquals(
                CommonComponents.joinForNarration(ColourNotes.HIDDEN, close), wide.narration());

        ColourNotes narrow = new ColourNotes(new WideFont(1), -1);
        narrow.follow(VIEW, null, BELLY, false);
        for (int x = 0; x < 198; x++) {
            assertNull(narrow.tooltip(x, ROW_Y), "x " + x);
        }
        assertTrue(close.getString().length() < 80, "the short font must fit the line");
    }

    /** A font with one advance for every letter. */
    private static final class WideFont extends Font {
        private final int advance;

        WideFont(int advance) {
            super(null);
            this.advance = advance;
        }

        @Override
        public int width(FormattedText text) {
            return text.getString().length() * this.advance;
        }

        @Override
        public int width(String text) {
            return text.length() * this.advance;
        }
    }
}
