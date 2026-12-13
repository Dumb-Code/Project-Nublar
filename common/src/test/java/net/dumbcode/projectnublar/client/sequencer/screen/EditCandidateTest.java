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
    }

    // Fixtures.

    /** A candidate that follows {@code server}, with models of the test's drive. */
    private EditCandidate following(DinoData server) {
        EditCandidate candidate = new EditCandidate(this::model, this.sent::add);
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
