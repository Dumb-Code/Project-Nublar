package net.dumbcode.projectnublar.client.sequencer.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.DNAData;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.DriveData;
import net.dumbcode.projectnublar.api.dinosaur.EditVerdict;
import net.dumbcode.projectnublar.api.dinosaur.LayerColour;
import net.dumbcode.projectnublar.api.dinosaur.VariantLayer;
import net.minecraft.world.entity.EntityTypes;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * The colour try's wait for its Apply (F1.5b Task 16, D927): the wait ends at the server's answer
 * to that very send, and the next synced genome after an {@code OK} is the saved one, also when the
 * server stored another colour than the one sent. A sync before the answer, such as another
 * player's edit, never ends the wait. And the drive of the try: it goes with the drive that it was
 * made on, and with its dinosaur.
 */
class ColourTryTest {
    private static final VariantLayer BASE = VariantLayer.ownSet("base");
    private static final VariantLayer BELLY = VariantLayer.ownSet("belly");
    private static final LayerColour RED = LayerColour.of(0xFF0000);

    /** The red that the server stored in place of the sent one, as a nudge does. */
    private static final LayerColour NUDGED_RED = LayerColour.of(0xE01010);

    private static final LayerColour GREEN = LayerColour.of(0x3A5F2B);
    private static final int VIEW_VERSION = 4;

    /** The ids of two drives. */
    private static final UUID FIRST = new UUID(0L, 1L);

    private static final UUID SECOND = new UUID(0L, 2L);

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

    /**
     * A try goes when another drive is in the slot, also after an empty slot. It stays for an empty
     * slot, for the same drive put back, and while that drive gets more DNA.
     */
    @Test
    void anotherDriveDropsTheTry() {
        DriveData first = horseDrive(0.8).withId(FIRST);
        DriveData second = horseDrive(0.8).withId(SECOND);
        followDrive(first);
        tryGreen();

        assertFalse(followDrive(DriveData.EMPTY));
        assertTrue(this.colourTry.isActive(), "an empty slot dropped the try");
        assertFalse(followDrive(horseDrive(0.9).withId(FIRST)));
        assertTrue(this.colourTry.isActive(), "the same drive with more DNA dropped the try");
        int version = this.colourTry.version();
        assertTrue(followDrive(second));
        assertFalse(this.colourTry.isActive(), "the try went over to the second drive");
        assertTrue(this.colourTry.version() != version, "the preview keeps the old colours");

        tryGreen();
        followDrive(DriveData.EMPTY);
        assertTrue(followDrive(first));
        assertFalse(this.colourTry.isActive(), "the try went over through an empty slot");
        tryGreen();
        assertTrue(followDrive(horseDrive(0.8)), "a drive with no id is another one");
        assertFalse(this.colourTry.isActive());

        followDrive(first);
        tryGreen();
        assertTrue(followDrive(EditModel.Sources.NEW_DRIVE), "a new drive is no empty slot");
        assertFalse(this.colourTry.isActive());
    }

    /**
     * A drive that went in after the screen opened has no id until the first Apply. It keeps the
     * try when it gets a preset or its id; another drive with an id drops the try.
     */
    @Test
    void aDriveThatGetsItsIdKeepsTheTry() {
        DriveData unnamed = horseDrive(0.8);
        followDrive(unnamed);
        tryGreen();

        DriveData withPreset = unnamed.withColourPreset(EntityTypes.HORSE, Map.of(BASE, RED));
        followDrive(withPreset);
        followDrive(withPreset.withId(FIRST));
        assertTrue(this.colourTry.isActive(), "a change of the same drive dropped the try");

        ColourTry named = new ColourTry();
        named.followDrive(unnamed, null);
        named.set(Map.of(BASE, GREEN), genome(Map.of()));
        named.followDrive(horseDrive(0.9).withId(SECOND), null);
        assertFalse(named.isActive(), "another drive with an id took the try");
    }

    /**
     * Two drives with no id and no sample beside them: nothing tells which one is in the slot, so
     * the try goes when the DNA is not the same, or when the slot was empty in between.
     */
    @Test
    void anotherDriveWithNoIdDropsTheTry() {
        for (double share : new double[] {0.7, 0.9, 1.0}) {
            assertFalse(isKeptOn(horseDrive(share), false), "swapped at once, " + share);
        }
        assertFalse(isKeptOn(horseDrive(0.8), true), "swapped through an empty slot");
        assertFalse(isKeptOn(horseDrive(0.8).withId(SECOND), true), "with an id by then");
        assertTrue(isKeptOn(horseDrive(0.8), false), "the same data synced again");
    }

    /**
     * A run on a drive with no id puts the DNA of the sample on it: the player's try stays, also
     * when the drive has its id by then. Any other DNA is of another drive, with the same sample in
     * the slot too.
     */
    @Test
    void aSequencingRunOnADriveWithNoIdKeepsTheTry() {
        DriveData before = horseDrive(0.5);
        DriveData after = before.withSample(horse(0.3));
        for (DriveData next : List.of(after, after.withId(FIRST))) {
            assertTrue(isKeptAfterSample(before, next), "a run: " + next);
        }
        for (DriveData next : List.of(horseDrive(0.9), horseDrive(0.9).withId(SECOND))) {
            assertFalse(isKeptAfterSample(before, next), "another drive: " + next);
        }

        // The sample goes out of the slot before the client hears of the drive.
        followDrive(before);
        this.colourTry.noteSample(horse(0.3));
        tryGreen();
        this.colourTry.noteSample(null);
        assertFalse(followDrive(after), "the same drive counts as another one");
        this.colourTry.noteSample(horse(0.1));
        assertFalse(followDrive(after.withSample(horse(0.1))), "the second run");
        assertTrue(this.colourTry.isActive());
        assertTrue(followDrive(horseDrive(0.95)));
        assertFalse(this.colourTry.isActive(), "the try went over to another drive");
    }

    /** Whether a try is still there when the slot goes from one drive to another with a sample. */
    private static boolean isKeptAfterSample(DriveData before, DriveData next) {
        ColourTry fresh = new ColourTry();
        fresh.followDrive(before, null);
        fresh.noteSample(horse(0.3));
        fresh.set(Map.of(BASE, GREEN), genome(Map.of()));
        fresh.followDrive(next, null);
        return fresh.isActive();
    }

    /**
     * The Sequencer keeps the edits of the first drive with a green base. The same green, tried on
     * a second drive of the same species, is a try: that drive has none of those edits. On the
     * first drive the green is no try.
     */
    @Test
    void theColoursOfAnotherDriveDoNotEndAnEqualTry() {
        DriveData first = horseDrive(0.8).withId(FIRST);
        DriveData second = horseDrive(0.8).withId(SECOND);
        DinoData stored = horseGenome(Map.of(BASE, GREEN)).withSourceDrive(FIRST);
        DinoData clean = horseGenome(Map.of());
        this.colourTry.followDrive(first, stored);
        this.colourTry.followDrive(second, stored);
        this.colourTry.set(Map.of(BASE, GREEN), clean);

        assertEquals(ColourTry.Answer.NONE, this.colourTry.follow(stored));
        assertTrue(this.colourTry.isActive(), "a tick of the page ended the try");
        int number = this.send.send(clean.withLayerColours(Map.of(BASE, GREEN)), VIEW_VERSION);
        this.colourTry.sent(Map.of(BASE, GREEN));
        assertEquals(
                ColourTry.Answer.REFUSED,
                this.colourTry.answered(number, EditVerdict.TOO_MANY_EDITS, stored));
        assertTrue(this.colourTry.isActive(), "a refusal ended the try");

        this.colourTry.followDrive(first, stored);
        this.colourTry.set(Map.of(BASE, GREEN), clean);
        this.colourTry.follow(stored);
        assertFalse(this.colourTry.isActive(), "the first drive has the green already");
    }

    private static DinoData horseGenome(Map<VariantLayer, LayerColour> colours) {
        return EditModel.cleanGenome(EntityTypes.HORSE).withLayerColours(colours);
    }

    /** Whether a try on a drive with no id and 80 % DNA is still there on {@code next}. */
    private static boolean isKeptOn(DriveData next, boolean throughEmptySlot) {
        ColourTry fresh = new ColourTry();
        fresh.followDrive(horseDrive(0.8), null);
        fresh.set(Map.of(BASE, GREEN), genome(Map.of()));
        if (throughEmptySlot) {
            fresh.followDrive(DriveData.EMPTY, null);
        }
        fresh.followDrive(next, null);
        return fresh.isActive();
    }

    /**
     * The screen opens with an empty slot and shows the stored edits, on which a donor swatch can
     * start a try. The drive of those edits keeps it and any other drops it. Edits of an old save
     * name no drive, so each drive keeps it.
     */
    @Test
    void aTryInAnEmptySlotIsOfTheDriveOfTheStoredEdits() {
        DinoData edits = genome(Map.of()).withSourceDrive(FIRST);
        for (boolean own : new boolean[] {true, false}) {
            ColourTry fresh = new ColourTry();
            fresh.followDrive(DriveData.EMPTY, edits);
            fresh.set(Map.of(BASE, GREEN), edits);
            fresh.followDrive(horseDrive(0.8).withId(own ? FIRST : SECOND), edits);
            assertEquals(own, fresh.isActive(), "own drive: " + own);
        }
        ColourTry old = new ColourTry();
        old.set(Map.of(BASE, GREEN), genome(Map.of()));
        old.followDrive(horseDrive(0.8).withId(SECOND), genome(Map.of()));
        assertTrue(old.isActive(), "edits of no drive");
    }

    /** Apply waits for its answer while the drive is swapped: the answer ends the wait. */
    @Test
    void aSwapWhileApplyWaitsLeavesNoTryAndTheAnswerEndsTheWait() {
        DinoData stored = genome(Map.of());
        followDrive(horseDrive(0.8).withId(FIRST));
        int number = apply(Map.of(BASE, RED), stored);

        followDrive(horseDrive(0.8).withId(SECOND));
        assertTrue(this.colourTry.isAwaited(), "the send has no answer yet");
        assertEquals(
                ColourTry.Answer.REFUSED,
                this.colourTry.answered(number, EditVerdict.STALE_VIEW, stored));

        assertFalse(this.colourTry.isActive(), "the refusal brought the try back");
        assertFalse(this.colourTry.isAwaited());
    }

    /** The page goes over to another dinosaur: a try is of the dinosaur that it was made on. */
    @Test
    void anotherDinosaurDropsTheTry() {
        DinoData horse = EditModel.cleanGenome(EntityTypes.HORSE);
        this.colourTry.set(Map.of(BASE, GREEN), horse);

        this.colourTry.followBase(horse.copy());
        assertTrue(this.colourTry.isActive());
        this.colourTry.followBase(EditModel.cleanGenome(EntityTypes.DONKEY));
        assertFalse(this.colourTry.isActive(), "the donkey got the colours of the horse");
    }

    private boolean followDrive(DriveData drive) {
        return this.colourTry.followDrive(drive, null);
    }

    private void tryGreen() {
        this.colourTry.set(Map.of(BASE, GREEN), genome(Map.of()));
        assertTrue(this.colourTry.isActive());
    }

    /** A drive with no id and a share of the horse's DNA, from 0 to 1. */
    private static DriveData horseDrive(double share) {
        return DriveData.EMPTY.withSample(horse(share));
    }

    private static DNAData horse(double share) {
        DNAData dna = new DNAData();
        dna.setEntityType(EntityTypes.HORSE);
        dna.setDnaPercentage(share);
        return dna;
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
