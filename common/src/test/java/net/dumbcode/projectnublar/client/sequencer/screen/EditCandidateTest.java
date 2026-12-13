package net.dumbcode.projectnublar.client.sequencer.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.BaseSpecies;
import net.dumbcode.projectnublar.api.dinosaur.DNAData;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.DriveData;
import net.dumbcode.projectnublar.api.dinosaur.EditVerdict;
import net.dumbcode.projectnublar.api.dinosaur.GenderChoice;
import net.dumbcode.projectnublar.api.dinosaur.LayerColour;
import net.dumbcode.projectnublar.api.dinosaur.VariantLayer;
import net.dumbcode.projectnublar.api.gene.GeneData;
import net.dumbcode.projectnublar.api.gene.GeneTable;
import net.dumbcode.projectnublar.api.gene.Genes;
import net.dumbcode.projectnublar.config.EditGates;
import net.dumbcode.projectnublar.config.RiskCoefficients;
import net.dumbcode.projectnublar.gui.widget.ColourSwatch;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * The candidate genome of the Edit page through one edit (F1.5 Task 15, fix round 1): a control
 * changes it and the model at once, the release of that control sends it, and the server's next
 * genome, or the same genome synced again after a refusal, takes its place. A unit test has no
 * dinosaur of the mod, so the horse stands in as the base species.
 */
class EditCandidateTest {
    private static final EditGates GATES = EditGates.DEFAULTS;
    private static final UUID DRIVE_ID = UUID.fromString("00000000-0000-0000-0000-00000000e151");
    private static final ColourSwatch DIM = new ColourSwatch(0xFF808080, 0xFF808080, 0xFF808080);

    private static final BaseSpecies DINOSAUR =
            new BaseSpecies(
                    true,
                    false,
                    false,
                    List.of(VariantLayer.OWN_SET),
                    List.of(new BaseSpecies.ColourLayer(VariantLayer.ownSet("base"), null)));

    private static EntityType<?> base;

    /** Two controls of the page, such as two donor sliders. */
    private final Object turtleSlider = new Object();

    private final Object wolfSlider = new Object();
    private final List<DinoData> sent = new ArrayList<>();
    private final List<EditVerdict> refusals = new ArrayList<>();
    private DriveData drive = drive(100);
    private Map<EntityType<?>, GeneData> loadedBefore = Map.of();

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
        base = EntityTypes.HORSE;
    }

    @BeforeEach
    void publishTheTestTable() {
        this.loadedBefore = GeneTable.loaded().animals();
        GeneTable.publishLoaded(
                Map.of(
                        EntityTypes.TURTLE,
                        new GeneData(Map.of(Genes.byName("immunity"), 50.0), Map.of()),
                        EntityTypes.WOLF,
                        new GeneData(Map.of(Genes.byName("speed"), 25.0), Map.of())));
    }

    @AfterEach
    void putTheLoadedAnimalsBack() {
        GeneTable.publishLoaded(this.loadedBefore);
    }

    @Test
    void aChangeShowsInTheModelAtOnceAndItsControlsReleaseSendsIt() {
        EditCandidate candidate = following(baseOnly());
        DinoData turtle = withShare(baseOnly(), EntityTypes.TURTLE, 10);

        candidate.change(this.turtleSlider, turtle);

        assertEquals(2, candidate.model().mixRows().size(), "the model did not take the change");
        assertTrue(this.sent.isEmpty(), "a change sent before the release");

        candidate.release(this.turtleSlider);

        assertEquals(List.of(turtle), this.sent);
    }

    @Test
    void theReleaseOfAnotherControlSendsNothing() {
        EditCandidate candidate = following(baseOnly());
        candidate.change(this.turtleSlider, withShare(baseOnly(), EntityTypes.TURTLE, 10));

        candidate.release(this.wolfSlider);

        assertTrue(this.sent.isEmpty(), "another control's release sent the candidate");
        assertTrue(candidate.isHeld(), "another control's release let go of the held one");
        candidate.release(this.turtleSlider);
        assertEquals(1, this.sent.size());
    }

    @Test
    void aDiscardedCandidateGoesBackAndIsNeverSentEvenWhenTheCheckWouldPassIt() {
        EditCandidate candidate = following(baseOnly());
        candidate.change(this.turtleSlider, withShare(baseOnly(), EntityTypes.TURTLE, 10));
        assertTrue(candidate.model().isSendable(baseOnly()), "the check refuses the candidate");

        candidate.discard(this.wolfSlider);
        assertTrue(candidate.isHeld(), "another control's discard let go of the held one");
        candidate.discard(this.turtleSlider);
        candidate.release(this.turtleSlider);

        assertTrue(this.sent.isEmpty(), "a discarded candidate was sent");
        assertFalse(candidate.isHeld());
        assertEquals(EditModel.toNewForm(baseOnly(), GATES), candidate.model().candidate());
    }

    @Test
    void aDiscardAfterASendGoesBackToTheSentCandidateWhileItsAnswerIsAwaited() {
        EditCandidate candidate = following(baseOnly());
        DinoData turtle = withShare(baseOnly(), EntityTypes.TURTLE, 10);
        candidate.change(this.turtleSlider, turtle);
        candidate.release(this.turtleSlider);
        assertEquals(List.of(turtle), this.sent);

        candidate.change(this.wolfSlider, withShare(turtle, EntityTypes.WOLF, 10));
        candidate.discard(this.wolfSlider);

        assertEquals(List.of(turtle), this.sent, "the discarded candidate was sent");
        assertFalse(candidate.isHeld());
        assertEquals(turtle, candidate.model().candidate(), "not the candidate that was sent");
    }

    @Test
    void theCandidateDoesNotFollowTheServerWhileAControlIsHeld() {
        EditCandidate candidate = following(baseOnly());
        DinoData turtle = withShare(baseOnly(), EntityTypes.TURTLE, 10);
        candidate.change(this.turtleSlider, turtle);

        candidate.follow(withShare(baseOnly(), EntityTypes.WOLF, 20), GATES);

        assertEquals(turtle, candidate.model().candidate());
    }

    @Test
    void aRefusalThatLeavesTheServersGenomeAsItWasBringsItBack() {
        DinoData server = baseOnly();
        EditCandidate candidate = following(server);
        candidate.change(this.turtleSlider, withShare(baseOnly(), EntityTypes.TURTLE, 10));
        candidate.release(this.turtleSlider);

        // The server refuses and syncs the genome that it kept: a new object, the same content.
        boolean changed = candidate.follow(server.copy(), GATES);

        assertTrue(changed, "the sync after the refusal changed nothing");
        assertEquals(server, candidate.model().candidate());
        assertEquals(1, candidate.model().mixRows().size());
    }

    @Test
    void anAcceptedEditFollowsTheStoredGenome() {
        EditCandidate candidate = following(baseOnly());
        DinoData turtle = withShare(baseOnly(), EntityTypes.TURTLE, 10);
        candidate.change(this.turtleSlider, turtle);
        candidate.release(this.turtleSlider);

        assertTrue(candidate.follow(turtle.copy(), GATES));

        assertEquals(turtle, candidate.model().candidate());
    }

    @Test
    void aQuickReversalBeforeTheServersAnswerIsSentToo() {
        DinoData server = withShare(baseOnly(), EntityTypes.TURTLE, 10);
        EditCandidate candidate = following(server);
        DinoData fifteen = withShare(server, EntityTypes.TURTLE, 15);
        candidate.change(this.turtleSlider, fifteen);
        candidate.release(this.turtleSlider);

        // Back to 10 % before the server syncs its answer to the first send.
        DinoData ten = withShare(fifteen, EntityTypes.TURTLE, 10);
        candidate.change(this.turtleSlider, ten);
        candidate.release(this.turtleSlider);

        assertEquals(List.of(fifteen, ten), this.sent, "the reversal was not sent");
        assertEquals(ten, candidate.model().candidate());
    }

    @Test
    void withNoSentCandidateTheSameGenomeSyncedAgainChangesNothing() {
        DinoData server = baseOnly();
        EditCandidate candidate = following(server);

        assertFalse(candidate.follow(server.copy(), GATES));
    }

    @Test
    void aCandidateThatTheServerWouldRefuseGoesBackOnRelease() {
        this.drive = drive(40);
        DinoData server = baseOnly();
        EditCandidate candidate = following(server);
        candidate.change(this.turtleSlider, withShare(baseOnly(), EntityTypes.TURTLE, 10));

        candidate.release(this.turtleSlider);

        assertTrue(this.sent.isEmpty(), "a refused candidate was sent");
        assertEquals(server, candidate.model().candidate());
        // The page shows why, not a silent step back (F3).
        assertEquals(List.of(EditVerdict.BASE_BELOW_CLONE_THRESHOLD), this.refusals);
    }

    @Test
    void aReleaseThatChangedNothingGivesNoReason() {
        EditCandidate candidate = following(baseOnly());
        candidate.change(this.turtleSlider, baseOnly());

        assertFalse(candidate.release(this.turtleSlider));

        assertTrue(this.sent.isEmpty());
        assertTrue(this.refusals.isEmpty(), "an unchanged release gave a reason");
    }

    /** A drive put in while the screen is open has no id; the server names it as it stores (F1). */
    @Test
    void aDriveWithNoIdDoesNotStopTheSend() {
        this.drive =
                DriveData.EMPTY.withSample(dna(base, 1.0)).withSample(dna(EntityTypes.TURTLE, 1.0));
        EditCandidate candidate = following(baseOnly());
        DinoData turtle = withShare(baseOnly(), EntityTypes.TURTLE, 10);
        candidate.change(this.turtleSlider, turtle);

        candidate.release(this.turtleSlider);

        assertEquals(List.of(turtle), this.sent);
    }

    /**
     * A Sequencer saved by the legacy page holds 0 for each gene bar that the player clicked, the
     * colour bar too, beside its real edits and the old gender gene. The page shows the number edit
     * and the old Male as the gender pick, and both go with the next send (F2).
     */
    @Test
    void aGenomeOfTheLegacyGeneButtonKeepsItsEditsThroughTheNextSend() {
        Genes.Gene immunity = Genes.byName("immunity");
        DinoData server = baseOnly();
        server.setGeneValue(Genes.byName("color"), 0);
        server.setGeneValue(Genes.byName("speed"), 0);
        server.setGeneValue(immunity, 5);
        server.setGeneValue(Genes.byName("gender"), 2.0);
        EditCandidate candidate = following(server);
        DinoData shown = candidate.model().candidate();
        assertEquals(Map.of(immunity, 5.0), shown.getAdvancedGenes());
        assertEquals(GenderChoice.MALE, shown.genderChoice());
        DinoData turtle = withShare(shown, EntityTypes.TURTLE, 10);
        candidate.change(this.turtleSlider, turtle);

        candidate.release(this.turtleSlider);

        assertEquals(List.of(turtle), this.sent);
        assertEquals(Map.of(immunity, 5.0), this.sent.get(0).getAdvancedGenes());
        assertEquals(GenderChoice.MALE, this.sent.get(0).genderChoice());
    }

    /**
     * A drive swapped for one that allows less leaves a genome that no single step makes valid: two
     * donors with one donor slot. The page starts from a clean genome of the base, whose edits are
     * sent; a drive swapped back gives the stored genome back (F2).
     */
    @Test
    void aGenomeThatTheDriveInTheSlotRefusesStartsFromACleanGenome() {
        DinoData server =
                withShare(withShare(baseOnly(), EntityTypes.TURTLE, 10), EntityTypes.WOLF, 10);
        EditCandidate candidate = following(server);
        assertEquals(server, candidate.model().candidate());

        this.drive = drive(60);
        candidate.rebuild(GATES);

        assertEquals(baseOnly(), candidate.model().candidate());
        DinoData turtle = withShare(baseOnly(), EntityTypes.TURTLE, 10);
        candidate.change(this.turtleSlider, turtle);
        candidate.release(this.turtleSlider);
        assertEquals(List.of(turtle), this.sent);

        this.drive = drive(100);
        candidate.follow(server.copy(), GATES);
        assertEquals(server, candidate.model().candidate());
    }

    /**
     * A Male stored beside two edits turns sure at 80 % DNA in the check, and a sure pick uses an
     * edit slot (D576): only the pick takes the genome over the drive's two slots. The page keeps
     * the genome in view and shows the slot reason; a send that keeps all three goes back with the
     * reason, and Random is sent (F8).
     */
    @Test
    void aGenomeThatOnlyItsSurePickTakesOverTheSlotsStaysInViewWithTheReason() {
        this.drive = drive(80);
        DinoData server = twoEdits().withGenderChoice(GenderChoice.MALE, false);

        EditCandidate candidate = following(server);

        assertEquals(server, candidate.model().candidate());
        assertEquals(List.of(EditVerdict.TOO_MANY_EDITS), this.refusals);
        candidate.change(this.turtleSlider, withShare(server, EntityTypes.TURTLE, 10));
        candidate.release(this.turtleSlider);
        assertTrue(this.sent.isEmpty(), "a genome over the slots was sent");
        assertEquals(
                List.of(EditVerdict.TOO_MANY_EDITS, EditVerdict.TOO_MANY_EDITS), this.refusals);
        DinoData random = server.withGenderChoice(GenderChoice.RANDOM, false);
        candidate.change(this.turtleSlider, random);
        candidate.release(this.turtleSlider);
        assertEquals(List.of(random), this.sent);
    }

    /**
     * The slot reason of a genome that only its sure pick takes over the slots shows again when the
     * page shows, as one given while another tab showed has gone; a genome in the slots gives none
     * (F8).
     */
    @Test
    void theSlotReasonShowsAgainWhenThePageShows() {
        this.drive = drive(80);
        EditCandidate over = following(twoEdits().withGenderChoice(GenderChoice.MALE, false));
        over.pageShown();
        assertEquals(
                List.of(EditVerdict.TOO_MANY_EDITS, EditVerdict.TOO_MANY_EDITS), this.refusals);

        this.refusals.clear();
        EditCandidate inSlots = following(twoEdits());
        inSlots.pageShown();
        assertTrue(this.refusals.isEmpty(), "a genome in its slots gave the slot reason");
    }

    /**
     * A drive swapped during a held edit for one that allows less: the release is refused, and the
     * page does not go back to the stored genome, which the new drive refuses too (two donors, one
     * donor slot). The start is checked again: a clean genome of the base (F2).
     */
    @Test
    void aDriveSwapDuringAHoldChecksTheStartAgainWhenTheHoldEnds() {
        DinoData server =
                withShare(withShare(baseOnly(), EntityTypes.TURTLE, 10), EntityTypes.WOLF, 10);
        EditCandidate candidate = following(server);
        candidate.change(this.turtleSlider, withShare(server, EntityTypes.TURTLE, 15));
        this.drive = drive(60);
        candidate.rebuild(GATES);

        candidate.release(this.turtleSlider);

        assertTrue(this.sent.isEmpty(), "a candidate that the new drive refuses was sent");
        assertEquals(baseOnly(), candidate.model().candidate());
        assertEquals(List.of(EditVerdict.TOO_MANY_DONORS), this.refusals);
    }

    /**
     * A genome that is over the edit slots with Random too, a coloured layer beside two edits and
     * the sure Male, starts from a clean genome with no reason (F2, F8).
     */
    @Test
    void aGenomeOverTheSlotsForAnotherReasonStartsFromACleanGenome() {
        this.drive = drive(80);
        DinoData server =
                twoEdits()
                        .withGenderChoice(GenderChoice.MALE, false)
                        .withLayerColours(
                                Map.of(VariantLayer.ownSet("base"), LayerColour.of(0x123456)));

        EditCandidate candidate = following(server);

        assertEquals(baseOnly(), candidate.model().candidate());
        assertTrue(this.refusals.isEmpty(), "a clean start gave a reason");
    }

    /**
     * With too little DNA for the base itself a clean genome is refused too: the page keeps the
     * stored genome in view (F2).
     */
    @Test
    void aGenomeWithTooLittleDnaForItsBaseStaysInView() {
        DinoData server = withShare(baseOnly(), EntityTypes.TURTLE, 10);
        this.drive = drive(40);

        EditCandidate candidate = following(server);

        assertEquals(server, candidate.model().candidate());
    }

    // Fixtures.

    /** A candidate that follows {@code server}, with models of the test's drive. */
    private EditCandidate following(DinoData server) {
        EditCandidate candidate =
                new EditCandidate(this::model, this.sent::add, this.refusals::add);
        candidate.follow(server, GATES);
        return candidate;
    }

    private EditModel model(DinoData candidate) {
        return EditModel.of(
                candidate,
                new EditModel.Sources(
                        this.drive,
                        GeneTable.current(),
                        GATES,
                        RiskCoefficients.DEFAULTS,
                        DINOSAUR,
                        type -> DIM));
    }

    private static DinoData withShare(DinoData candidate, EntityType<?> donor, int share) {
        return EditModel.withDonorShare(
                candidate, new DinoData.EntityInfo(donor, null), share, GATES);
    }

    /** The base at 100 % with a +5 % immunity edit and a +5 % speed edit: two edit slots. */
    private static DinoData twoEdits() {
        DinoData genome = baseOnly();
        genome.setGeneValue(Genes.byName("immunity"), 5);
        genome.setGeneValue(Genes.byName("speed"), 5);
        return genome;
    }

    /** A genome of the base species at 100 % with no donor: the new form. */
    private static DinoData baseOnly() {
        DinoData genome = new DinoData();
        genome.setBaseDino(base);
        genome.setBasePercentage(100);
        return genome;
    }

    /** A drive with an id, {@code basePercent} of the base, and all of the turtle and wolf. */
    private static DriveData drive(double basePercent) {
        return DriveData.EMPTY
                .withSample(dna(base, basePercent / 100))
                .withSample(dna(EntityTypes.TURTLE, 1.0))
                .withSample(dna(EntityTypes.WOLF, 1.0))
                .withId(DRIVE_ID);
    }

    private static DNAData dna(EntityType<?> type, double fraction) {
        DNAData dna = new DNAData();
        dna.setEntityType(type);
        dna.setDnaPercentage(fraction);
        return dna;
    }
}
