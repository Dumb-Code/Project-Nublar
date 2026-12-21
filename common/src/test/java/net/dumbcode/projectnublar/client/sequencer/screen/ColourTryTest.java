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

    /**
     * While the colours of an Apply wait, the page's send holds its later releases, as the server
     * can store other colours than the sent ones: from the send until the saved genome after the
     * {@code OK}, or until a refusal (final fix 4).
     */
    @Test
    void theSendHoldsTheReleasesUntilTheWaitEnds() {
        DinoData stored = genome(Map.of());
        assertFalse(this.send.holds(), "a send with no Apply held");
        int number = apply(Map.of(BASE, RED), stored);

        assertTrue(this.send.holds());
        this.colourTry.answered(number, EditVerdict.OK, stored);
        assertTrue(this.send.holds(), "the answer ended the hold before the saved genome came");
        this.colourTry.follow(genome(Map.of(BASE, NUDGED_RED)));
        assertFalse(this.send.holds(), "the saved genome kept the hold");
        int refused = apply(Map.of(BASE, GREEN), stored);
        this.colourTry.answered(refused, EditVerdict.STALE_VIEW, stored);
        assertFalse(this.send.holds(), "the refusal kept the hold");
    }

    /**
     * Apply red and try green on the belly; a donor leaves while red waits. The release waits for
     * the saved genome and goes out just after it without the donor's swatch: the try drops that
     * swatch and keeps green, which still waits for Apply. A later send is no such release.
     */
    @Test
    void theReleaseThatWaitedForTheSavedGenomeTakesTheTryAlong() {
        DinoData stored = genome(Map.of());
        int number = apply(Map.of(BASE, RED), stored);
        this.colourTry.set(Map.of(BASE, RED, BELLY, GREEN), stored);
        this.colourTry.answered(number, EditVerdict.OK, stored);
        DinoData saved = genome(Map.of(BASE, NUDGED_RED));
        assertEquals(ColourTry.Answer.ACCEPTED, this.colourTry.follow(saved));
        assertEquals(Map.of(BASE, NUDGED_RED, BELLY, GREEN), this.colourTry.colours(saved));
        int version = this.colourTry.version();

        this.send.send(genome(Map.of()), VIEW_VERSION);

        assertEquals(Map.of(BELLY, GREEN), this.colourTry.colours(saved));
        assertTrue(this.colourTry.version() > version, "the preview did not follow the try");
        assertTrue(this.colourTry.isActive());
        assertEquals(ColourTry.Answer.NONE, this.colourTry.follow(saved));
        this.send.send(genome(Map.of(BELLY, RED)), VIEW_VERSION);
        assertEquals(Map.of(BELLY, GREEN), this.colourTry.colours(saved));
    }

    /**
     * The one rule of the try and of the page's candidate after an Apply: a layer that still holds
     * the sent colour takes the stored one, or none, and a layer changed since stays; a layer that
     * the server coloured on its own, such as a moved link follower, takes its colour.
     */
    @Test
    void rebasedTakesTheStoredColourOnlyWhereTheSentOneStayed() {
        Map<VariantLayer, LayerColour> sent = Map.of(BASE, RED, BELLY, RED);

        assertEquals(
                Map.of(BASE, NUDGED_RED, BELLY, GREEN),
                ColourTry.rebased(Map.of(BASE, RED, BELLY, GREEN), sent, Map.of(BASE, NUDGED_RED)));
        assertEquals(Map.of(), ColourTry.rebased(Map.of(BASE, RED), Map.of(BASE, RED), Map.of()));
        assertEquals(
                Map.of(BASE, RED, BELLY, GREEN),
                ColourTry.rebased(
                        Map.of(BASE, RED), Map.of(BASE, RED), Map.of(BASE, RED, BELLY, GREEN)));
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
