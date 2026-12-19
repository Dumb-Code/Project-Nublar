package net.dumbcode.projectnublar.client.sequencer.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.EditVerdict;
import net.dumbcode.projectnublar.api.dinosaur.LayerColour;
import net.dumbcode.projectnublar.api.dinosaur.VariantLayer;
import net.dumbcode.projectnublar.api.gene.Genes;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * The colour try's wait for its Apply (F1.5b Task 16, D927): the wait ends at the server's answer
 * to that very send, and the next synced genome after an {@code OK} is the saved one, also when the
 * server stored another colour than the one sent. A sync before the answer, such as another
 * player's edit, never ends the wait.
 */
class ColourTryTest {
    private static final VariantLayer BASE = VariantLayer.ownSet("base");
    private static final VariantLayer BELLY = VariantLayer.ownSet("belly");
    private static final LayerColour RED = LayerColour.of(0xFF0000);

    /** The red that the server stored in place of the sent one, as a nudge does. */
    private static final LayerColour NUDGED_RED = LayerColour.of(0xE01010);

    private static final LayerColour GREEN = LayerColour.of(0x3A5F2B);
    private static final int VIEW_VERSION = 4;

    private final ColourTry colourTry = new ColourTry();

    /** The page's sends: the wishes and the view version of each, in order. */
    private final List<DinoData> wishes = new ArrayList<>();

    private final List<Integer> versions = new ArrayList<>();

    /** The page's send through the try, as the page gives its candidate. */
    private final EditCandidate.Send send = this.colourTry.sending(this::recordSend);

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @Test
    void aNudgedApplyEndsAtItsAnswerAndTakesTheSavedColour() {
        DinoData stored = genome(Map.of());
        int number = apply(Map.of(BASE, RED), stored);

        assertEquals(
                ColourTry.Answer.NONE, this.colourTry.answered(number, EditVerdict.OK, stored));
        assertTrue(this.colourTry.isAwaited(), "the wait ended before the saved genome came");
        DinoData saved = genome(Map.of(BASE, NUDGED_RED));

        assertEquals(ColourTry.Answer.ACCEPTED, this.colourTry.follow(saved));
        assertEquals(Map.of(BASE, NUDGED_RED), this.colourTry.colours(saved));
        assertFalse(this.colourTry.isActive(), "the try is not over");
        assertFalse(this.colourTry.isAwaited(), "Apply stays off");
    }

    /**
     * Another player's edit stores the same red before the server answers this Apply: that genome
     * holds the sent colours, and still the wait goes on until the answer to this very send.
     */
    @Test
    void aSyncBeforeTheAnswerKeepsTheWait() {
        DinoData stored = genome(Map.of());
        int number = apply(Map.of(BASE, RED), stored);
        DinoData otherPlayers = genome(Map.of(BASE, RED));

        assertEquals(ColourTry.Answer.NONE, this.colourTry.follow(otherPlayers));

        assertTrue(this.colourTry.isAwaited(), "a genome with the sent red ended the wait");
        assertTrue(this.colourTry.isActive());
        this.colourTry.answered(number, EditVerdict.OK, otherPlayers);
        assertEquals(ColourTry.Answer.NONE, this.colourTry.follow(otherPlayers));
        assertTrue(this.colourTry.isAwaited(), "the genome held at the answer ended the wait");
        DinoData saved = genome(Map.of(BASE, RED));
        assertEquals(ColourTry.Answer.ACCEPTED, this.colourTry.follow(saved));
        assertFalse(this.colourTry.isAwaited());
    }

    @Test
    void anAnswerOfAnotherNumberChangesNothing() {
        DinoData stored = genome(Map.of());
        int number = apply(Map.of(BASE, RED), stored);

        assertEquals(
                ColourTry.Answer.NONE, this.colourTry.answered(number + 1, EditVerdict.OK, stored));
        assertEquals(ColourTry.Answer.NONE, this.colourTry.follow(genome(Map.of(BASE, RED))));
        assertEquals(
                ColourTry.Answer.NONE,
                this.colourTry.answered(number + 1, EditVerdict.TOO_MANY_EDITS, stored));

        assertTrue(this.colourTry.isAwaited());
        assertEquals(Map.of(BASE, RED), this.colourTry.colours(stored));
    }

    @Test
    void aColourChangedAfterTheSendStaysInTheTry() {
        DinoData stored = genome(Map.of());
        int number = apply(Map.of(BASE, RED), stored);
        this.colourTry.set(Map.of(BASE, RED, BELLY, GREEN), stored);
        this.colourTry.answered(number, EditVerdict.OK, stored);
        DinoData saved = genome(Map.of(BASE, NUDGED_RED));

        assertEquals(ColourTry.Answer.ACCEPTED, this.colourTry.follow(saved));

        assertEquals(Map.of(BASE, NUDGED_RED, BELLY, GREEN), this.colourTry.colours(saved));
        assertTrue(this.colourTry.isActive(), "the newer change does not wait for Apply");
        assertFalse(this.colourTry.isAwaited());
    }

    @Test
    void aRefusalOfItsNumberKeepsTheTry() {
        DinoData stored = genome(Map.of());
        int number = apply(Map.of(BASE, RED), stored);

        assertEquals(
                ColourTry.Answer.REFUSED,
                this.colourTry.answered(number, EditVerdict.COLOUR_LOCKED, stored));

        assertFalse(this.colourTry.isAwaited(), "Apply stays off after the refusal");
        assertTrue(this.colourTry.isActive());
        assertEquals(Map.of(BASE, RED), this.colourTry.colours(stored));
        assertEquals(ColourTry.Answer.NONE, this.colourTry.follow(genome(Map.of())));
        assertTrue(this.colourTry.isActive(), "the stored genome's sync dropped the try");
    }

    @Test
    void aLaterSendTakesOverTheWait() {
        DinoData stored = genome(Map.of());
        int applied = apply(Map.of(BASE, RED), stored);
        // A donor leaves before the answer: the page sends its candidate without the swatch.
        int later = this.send.send(genome(Map.of()), VIEW_VERSION);

        assertEquals(
                Map.of(),
                this.colourTry.colours(genome(Map.of(BASE, RED))),
                "the try kept the swatch that the send dropped");
        this.colourTry.answered(applied, EditVerdict.OK, stored);
        assertEquals(ColourTry.Answer.NONE, this.colourTry.follow(genome(Map.of(BASE, RED))));
        assertTrue(this.colourTry.isAwaited(), "the answer of the replaced send ended the wait");
        this.colourTry.answered(later, EditVerdict.OK, stored);
        assertEquals(ColourTry.Answer.ACCEPTED, this.colourTry.follow(genome(Map.of())));
        assertFalse(this.colourTry.isAwaited());
        assertFalse(this.colourTry.isActive(), "the try outlived the saved genome");
        assertEquals(List.of(VIEW_VERSION, VIEW_VERSION), this.versions);
    }

    /**
     * Apply red, then a gene change that keeps red goes out before either answer: the try stays.
     * Both sends come back stale. The first refusal is not the wait's, and after the second the try
     * still holds red, to apply again.
     */
    @Test
    void aLaterSendWithTheSameColoursKeepsTheTryThroughBothRefusals() {
        DinoData stored = genome(Map.of());
        int applied = apply(Map.of(BASE, RED), stored);
        DinoData geneChange = stored.withLayerColours(Map.of(BASE, RED));
        geneChange.setGeneValue(Genes.byName("speed"), 5);
        int later = this.send.send(geneChange, VIEW_VERSION);

        assertTrue(this.colourTry.isActive(), "the later send with the same red ended the try");
        assertEquals(
                ColourTry.Answer.NONE,
                this.colourTry.answered(applied, EditVerdict.STALE_VIEW, stored));
        assertTrue(this.colourTry.isAwaited());
        assertEquals(
                ColourTry.Answer.REFUSED,
                this.colourTry.answered(later, EditVerdict.STALE_VIEW, stored));

        assertFalse(this.colourTry.isAwaited());
        assertTrue(this.colourTry.isActive(), "the two refusals lost the red");
        DinoData resynced = genome(Map.of());
        assertEquals(ColourTry.Answer.NONE, this.colourTry.follow(resynced));
        assertEquals(Map.of(BASE, RED), this.colourTry.colours(resynced));
    }

    /** The player tries green and goes back to the sent red while it waits; a refusal keeps red. */
    @Test
    void settingTheSentColourBackKeepsTheTryThroughARefusal() {
        DinoData stored = genome(Map.of());
        int number = apply(Map.of(BASE, RED), stored);
        this.colourTry.set(Map.of(BASE, GREEN), stored);
        this.colourTry.set(Map.of(BASE, RED), stored);

        assertEquals(
                ColourTry.Answer.REFUSED,
                this.colourTry.answered(number, EditVerdict.STALE_VIEW, stored));

        assertTrue(this.colourTry.isActive(), "the refusal lost the red");
        assertEquals(Map.of(BASE, RED), this.colourTry.colours(stored));
    }

    /** Sets a try of {@code colours} and applies it, as Apply does; returns the send's number. */
    private int apply(Map<VariantLayer, LayerColour> colours, DinoData stored) {
        this.colourTry.set(colours, stored);
        int number = this.send.send(stored.withLayerColours(colours), VIEW_VERSION);
        this.colourTry.sent(colours);
        assertTrue(this.colourTry.isAwaited());
        return number;
    }

    private int recordSend(DinoData wish, int viewVersion) {
        this.wishes.add(wish);
        this.versions.add(viewVersion);
        return this.wishes.size();
    }

    /** A genome as the client gets it from a sync: a new object each time. */
    private static DinoData genome(Map<VariantLayer, LayerColour> colours) {
        return new DinoData().withLayerColours(colours);
    }
}
