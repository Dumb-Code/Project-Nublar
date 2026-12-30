package net.dumbcode.projectnublar.client.sequencer.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotSame;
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
import net.dumbcode.projectnublar.api.dinosaur.EditForm;
import net.dumbcode.projectnublar.api.dinosaur.EditVerdict;
import net.dumbcode.projectnublar.api.dinosaur.GenderChoice;
import net.dumbcode.projectnublar.api.dinosaur.HiddenColours;
import net.dumbcode.projectnublar.api.dinosaur.LayerColour;
import net.dumbcode.projectnublar.api.dinosaur.LayerPicks;
import net.dumbcode.projectnublar.api.dinosaur.LookChoices;
import net.dumbcode.projectnublar.api.dinosaur.LookRowsTest;
import net.dumbcode.projectnublar.api.dinosaur.NamedVariant;
import net.dumbcode.projectnublar.api.dinosaur.Phenotype;
import net.dumbcode.projectnublar.api.dinosaur.SkinData;
import net.dumbcode.projectnublar.api.dinosaur.SkinProfile;
import net.dumbcode.projectnublar.api.dinosaur.SkinSet;
import net.dumbcode.projectnublar.api.dinosaur.SkinSets;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesProjection;
import net.dumbcode.projectnublar.api.dinosaur.VariantLayer;
import net.dumbcode.projectnublar.api.fossil.BiomeGroup;
import net.dumbcode.projectnublar.api.gene.GeneData;
import net.dumbcode.projectnublar.api.gene.GeneTable;
import net.dumbcode.projectnublar.api.gene.Genes;
import net.dumbcode.projectnublar.config.EditGates;
import net.dumbcode.projectnublar.config.RiskCoefficients;
import net.dumbcode.projectnublar.data.SpeciesRegistry;
import net.dumbcode.projectnublar.gui.widget.ColourSwatch;
import net.dumbcode.projectnublar.network.s2c.EditViewPayload;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.nbt.NbtOps;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.DyeColor;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.lwjgl.glfw.GLFW;

/**
 * The candidate genome of the Edit page through one edit (F1.5 Task 15, fix round 1): a control
 * changes it and the model at once, the release of that control sends it, and the server's next
 * genome, or the same genome synced again after a refusal, takes its place. A unit test has no
 * dinosaur of the mod, so the horse and the donkey stand in as the dinosaurs.
 */
class EditCandidateTest {
    private static final EditGates GATES = EditGates.DEFAULTS;
    private static final double TOLERANCE = 1e-9;
    private static final UUID DRIVE_ID = UUID.fromString("00000000-0000-0000-0000-00000000e151");
    private static final UUID OTHER_DRIVE_ID =
            UUID.fromString("00000000-0000-0000-0000-00000000e152");

    /** The id of the open screen's menu. */
    private static final int MENU = 5;

    private static final ColourSwatch DIM = new ColourSwatch(0xFF808080, 0xFF808080, 0xFF808080);

    private static final BaseSpecies DINOSAUR =
            new BaseSpecies(
                    true,
                    false,
                    false,
                    List.of(VariantLayer.OWN_SET),
                    List.of(new BaseSpecies.ColourLayer(VariantLayer.ownSet("base"), null)));

    /** The two variants that a species sync can give the page beside the base set. */
    private static final List<SpeciesData.Variant> VARIANTS =
            List.of(
                    new SpeciesData.Variant("sorna", "forest", "sorna"),
                    new SpeciesData.Variant("nublar", "plains", "nublar"));

    /** A named variant of the test species: the Sorna skin and an aggression value. */
    private static final NamedVariant BLUE =
            new NamedVariant("blue", "sorna", Map.of(Genes.byName("aggression"), 30.0));

    /** The first colour of the Blue Parrot's coat, the first coat of the parrot's file. */
    private static final int PARROT_BLUE = 0x112DEC;

    private static final VariantLayer OWN_BASE = VariantLayer.ownSet(BaseSpecies.BASE_LAYER);
    private static final LayerColour RED = LayerColour.of(0xFF0000);

    /** The red that the server stored in place of the sent one, as a nudge does. */
    private static final LayerColour NUDGED = LayerColour.of(0xE01010);

    private static EntityType<?> base;
    private static DinoData.EntityInfo greenParrot;

    /** Two controls of the page, such as two donor sliders. */
    private final Object turtleSlider = new Object();

    private final Object wolfSlider = new Object();
    private final List<DinoData> sent = new ArrayList<>();

    /** The view version of each send, in the order of {@link #sent}. */
    private final List<Integer> sentVersions = new ArrayList<>();

    private final List<EditVerdict> refusals = new ArrayList<>();

    /** The bases that the candidate claimed in the base pick packet. */
    private final List<EntityType<?>> claims = new ArrayList<>();

    private DriveData drive = drive(100);

    /** The editing values of the models, which a reload of the rules can change. */
    private EditGates gates = GATES;

    /** The dinosaur that the Sequence tab selects, or null for none. */
    private @Nullable EntityType<?> selected;

    private Map<EntityType<?>, GeneData> loadedBefore = Map.of();

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
        base = EntityTypes.HORSE;
        greenParrot = new DinoData.EntityInfo(EntityTypes.PARROT, "green");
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
        EditView.clear();
        SpeciesRegistry.clearProjections();
    }

    /**
     * A drag holds the candidate while the drive in the slot changes and the server sends a new
     * view: the release sends the version of the hold's start, so the server refuses the old
     * candidate (F1.5b Task 16, D927).
     */
    @Test
    void aHeldEditSendsTheVersionOfItsStart() {
        EditView.open(MENU, answer -> {});
        showView(3);
        EditCandidate candidate = following(baseOnly());
        candidate.change(this.turtleSlider, withShare(baseOnly(), EntityTypes.TURTLE, 5));

        showView(4);
        candidate.change(this.turtleSlider, withShare(baseOnly(), EntityTypes.TURTLE, 10));
        candidate.release(this.turtleSlider);

        assertEquals(List.of(3), this.sentVersions);
    }

    /** Apply and the × of a donor have no hold: each takes the version of its send. */
    @Test
    void anEditWithNoHoldSendsTheCurrentVersion() {
        EditView.open(MENU, answer -> {});
        showView(3);
        EditCandidate candidate = following(baseOnly());
        showView(4);
        Object apply = new Object();

        candidate.change(apply, withShare(baseOnly(), EntityTypes.TURTLE, 10));
        candidate.release(apply);
        showView(6);
        candidate.change(apply, withShare(baseOnly(), EntityTypes.TURTLE, 15));
        candidate.release(apply);

        assertEquals(List.of(4, 6), this.sentVersions);
    }

    /**
     * The gene slider is pressed, and a new view and the genome of another edit come before its
     * first step: the hold takes that genome and that view together, and each later step works from
     * them. So a wish never carries a newer version than the genome that it was built on, and never
     * brings the older genome back (final fix 2, round 3).
     */
    @Test
    void aHoldTakesItsStartAndItsVersionAtItsFirstChange() {
        EditView.open(MENU, answer -> {});
        showView(3);
        EditCandidate candidate = following(baseOnly());
        assertEquals(baseOnly(), candidate.startOf(this.turtleSlider), "the start at the press");

        DinoData other = baseOnly();
        other.setGeneValue(Genes.byName("speed"), 5);
        candidate.follow(other, GATES);
        showView(4);
        for (int share : new int[] {5, 10}) {
            DinoData start = candidate.startOf(this.turtleSlider);
            assertEquals(other, start, "the start of the step to " + share);
            candidate.change(this.turtleSlider, withShare(start, EntityTypes.TURTLE, share));
            showView(5);
        }
        candidate.release(this.turtleSlider);

        assertEquals(List.of(withShare(other, EntityTypes.TURTLE, 10)), this.sent);
        assertEquals(List.of(4), this.sentVersions);
    }

    /**
     * The server refuses a stale edit and syncs its genome again: the candidate that waited for its
     * answer lets go at the new genome object, and the same edit on the new view goes out again.
     */
    @Test
    void afterAStaleRefusalAndItsSyncASecondSendGoesOut() {
        EditView.open(MENU, answer -> {});
        showView(3);
        DinoData server = baseOnly();
        EditCandidate candidate = following(server);
        DinoData turtle = withShare(baseOnly(), EntityTypes.TURTLE, 10);
        candidate.change(this.turtleSlider, turtle);
        candidate.release(this.turtleSlider);
        // The answer STALE_VIEW comes, then the new view; the sent candidate still waits.
        showView(4);
        candidate.change(this.turtleSlider, turtle);
        assertFalse(candidate.release(this.turtleSlider), "the waiting candidate went again");

        assertTrue(candidate.follow(server.copy(), GATES), "the stale refusal's sync was lost");
        candidate.change(this.turtleSlider, turtle);

        assertTrue(candidate.release(this.turtleSlider));
        assertEquals(List.of(turtle, turtle), this.sent);
        assertEquals(List.of(3, 4), this.sentVersions);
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
        assertEquals(EditForm.of(baseOnly(), GATES), candidate.model().candidate());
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
     * Edits of an old save name no drive, so they count on each one. A drive swapped for one that
     * allows less leaves a genome that no single step makes valid: two donors with one donor slot.
     * The page starts from a clean genome of the base, whose edits are sent; a drive swapped back
     * gives the stored genome back (F2).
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
     * The edits belong to the drive that they were made on: another drive of the same dinosaur
     * starts from a clean one, though it allows each of them. The page sends nothing by itself, so
     * the Sequencer keeps the edits, and the first drive put back shows them again. An edit on the
     * other drive goes out alone.
     */
    @Test
    void aSecondDriveStartsFromACleanGenomeAndTheFirstOneShowsItsEditsAgain() {
        DriveData first = this.drive;
        DinoData server =
                withShare(baseOnly(), EntityTypes.TURTLE, 10)
                        .withGenderChoice(GenderChoice.MALE, true)
                        .withSourceDrive(DRIVE_ID);
        EditCandidate candidate = following(server);
        candidate.pageShown(GATES);
        assertEquals(server, candidate.model().candidate());

        this.drive = first.withId(OTHER_DRIVE_ID);
        assertEquals(EditVerdict.OK, model(server).verdict(), "the other drive refuses the edits");
        candidate.rebuild(GATES);

        assertEquals(baseOnly(), candidate.model().candidate());
        assertEquals(baseOnly(), candidate.storedGenome(), "what a pick is tested against");
        assertEquals(List.of(), this.sent, "the page sent the clean start");

        this.drive = first;
        candidate.rebuild(GATES);
        assertEquals(server, candidate.model().candidate());

        this.drive = first.withId(OTHER_DRIVE_ID);
        candidate.follow(synced(server), GATES);
        candidate.rebuild(GATES);
        DinoData wolf = withShare(baseOnly(), EntityTypes.WOLF, 10);
        candidate.change(this.wolfSlider, wolf);
        candidate.release(this.wolfSlider);
        assertEquals(List.of(wolf), this.sent);
        assertEquals(List.of(), this.refusals);
    }

    /**
     * A second drive that cannot make the base of the stored edits: the page starts from that
     * drive's own dinosaur, the one that the Sequence tab selects when the page shows. It claims
     * nothing, unlike for a Sequencer with no base, so the first drive's edits stay in the
     * Sequencer and come back with it. An edit of the new dinosaur goes out.
     */
    @Test
    void aSecondDriveWithoutTheBaseStartsFromItsOwnDinosaurAndClaimsNothing() {
        DriveData first = this.drive;
        DinoData server = withShare(baseOnly(), EntityTypes.TURTLE, 10).withSourceDrive(DRIVE_ID);
        EditCandidate candidate = following(server);
        candidate.pageShown(GATES);

        this.drive =
                DriveData.EMPTY
                        .withSample(dna(EntityTypes.DONKEY, 1.0))
                        .withSample(dna(EntityTypes.MULE, 1.0))
                        .withSample(dna(base, 0.49))
                        .withSample(dna(EntityTypes.TURTLE, 1.0))
                        .withId(OTHER_DRIVE_ID);
        candidate.rebuild(GATES);
        DinoData donkey = EditModel.cleanGenome(EntityTypes.DONKEY);
        assertEquals(donkey, candidate.model().candidate());

        candidate.pageHidden();
        this.selected = EntityTypes.MULE;
        candidate.pageShown(GATES);
        DinoData mule = EditModel.cleanGenome(EntityTypes.MULE);
        assertEquals(mule, candidate.model().candidate(), "the selected dinosaur");
        assertEquals(List.of(), this.claims, "a claim would take the first drive's edits");
        assertEquals(List.of(), this.sent);

        this.drive = first;
        candidate.rebuild(GATES);
        assertEquals(server, candidate.model().candidate());

        this.drive = first.withId(OTHER_DRIVE_ID);
        candidate.rebuild(GATES);
        assertEquals(baseOnly(), candidate.model().candidate(), "a drive that can make the base");
    }

    /**
     * The player changes a colour of an edited animal, does not press Apply, and swaps the drive.
     * The page shows the second drive's clean animal with no colour of the first drive, neither the
     * stored one nor the tried one, and Apply has nothing to send. The first drive put back shows
     * the stored colour.
     */
    @Test
    void aColourTryDoesNotGoOverToTheNextDrive() {
        DriveData first = freeColourDrive();
        this.drive = first;
        ColourTry colourTry = new ColourTry();
        DinoData server =
                baseOnly().withLayerColours(Map.of(OWN_BASE, NUDGED)).withSourceDrive(DRIVE_ID);
        EditCandidate candidate = following(server, colourTry.sending(this::recordSend));
        refresh(candidate, colourTry, server);
        colourTry.set(Map.of(OWN_BASE, RED), candidate.model().candidate());
        assertEquals(server, candidate.model().candidate());
        assertTrue(colourTry.isActive());

        this.drive = first.withId(OTHER_DRIVE_ID);
        refresh(candidate, colourTry, server);

        assertFalse(colourTry.isActive(), "Apply can send the colours of the first drive");
        DinoData shown = colourTry.applyTo(candidate.model().candidate());
        assertEquals(baseOnly(), shown);
        this.drive = first;
        refresh(candidate, colourTry, server);
        assertEquals(server, colourTry.applyTo(candidate.model().candidate()));
        assertEquals(List.of(), this.sent);
    }

    /**
     * Before the first edit on a drive that cannot make the stored dinosaur, the row of the
     * Sequence tab gives the page its dinosaur. A try of one goes when the player selects another.
     */
    @Test
    void aColourTryDoesNotGoOverToTheNextSelectedDinosaur() {
        this.drive =
                DriveData.EMPTY
                        .withSample(dna(EntityTypes.DONKEY, 1.0))
                        .withSample(dna(EntityTypes.MULE, 1.0))
                        .withId(OTHER_DRIVE_ID);
        ColourTry colourTry = new ColourTry();
        DinoData server = baseOnly().withSourceDrive(DRIVE_ID);
        EditCandidate candidate = following(server);
        refresh(candidate, colourTry, server);
        colourTry.set(Map.of(OWN_BASE, RED), candidate.model().candidate());
        refresh(candidate, colourTry, server);
        assertTrue(colourTry.isActive(), "the try of the donkey");

        this.selected = EntityTypes.MULE;
        candidate.pageShown(GATES);
        refresh(candidate, colourTry, server);

        assertSame(EntityTypes.MULE, candidate.model().candidate().getBaseDino());
        assertFalse(colourTry.isActive(), "the mule has the donkey's colours");
    }

    /**
     * The player tries a colour and then only looks at a dinosaur with too little DNA in the base
     * picker. The try is still there when the look ends, and it is again of the first dinosaur.
     */
    @Test
    void aLookAtADinosaurWithTooLittleDnaKeepsTheColourTry() {
        this.drive = freeColourDrive().withSample(dna(EntityTypes.DONKEY, 0.3));
        ColourTry colourTry = new ColourTry();
        DinoData server = baseOnly().withSourceDrive(DRIVE_ID);
        EditCandidate candidate = following(server, colourTry.sending(this::recordSend));
        refresh(candidate, colourTry, server);
        colourTry.set(Map.of(OWN_BASE, RED), candidate.model().candidate());

        Object picker = new Object();
        candidate.change(picker, EditModel.cleanGenome(EntityTypes.DONKEY));
        refresh(candidate, colourTry, server);
        assertSame(EntityTypes.DONKEY, candidate.model().candidate().getBaseDino());
        assertTrue(colourTry.isActive(), "a tick of the look dropped the try");
        candidate.discard(picker);
        refresh(candidate, colourTry, server);

        assertTrue(colourTry.isActive(), "the end of the look dropped the try");
        assertEquals(
                server.withLayerColours(Map.of(OWN_BASE, RED)),
                colourTry.applyTo(candidate.model().candidate()));
    }

    /**
     * The colour window tells what the server knows of the dinosaur that the page shows. Here the
     * server's view is of the donkey, whose belly follows its base. The player selected the mule,
     * so its belly is linked to nothing and its tools take input.
     */
    @Test
    void theColourWindowTakesNoLinkOfAnotherDinosaur() {
        VariantLayer belly = VariantLayer.ownSet("belly");
        EditView.open(MENU, answer -> {});
        EditView.accept(
                new EditViewPayload(
                        MENU,
                        3,
                        HiddenColours.NONE,
                        Optional.empty(),
                        Map.of(belly, OWN_BASE),
                        List.of()));
        this.drive =
                DriveData.EMPTY
                        .withSample(dna(EntityTypes.DONKEY, 1.0))
                        .withSample(dna(EntityTypes.MULE, 1.0))
                        .withId(OTHER_DRIVE_ID);
        EditCandidate candidate = following(baseOnly().withSourceDrive(DRIVE_ID));
        candidate.pageShown(GATES);
        assertEquals(
                ColourNotes.linkedTo(null, OWN_BASE),
                ColourNotes.linkedLine(candidate.viewOf(candidate.model()), null, belly));

        this.selected = EntityTypes.MULE;
        candidate.pageShown(GATES);

        assertSame(EntityTypes.MULE, candidate.model().candidate().getBaseDino());
        assertNull(ColourNotes.linkedLine(candidate.viewOf(candidate.model()), null, belly));
    }

    /**
     * The drive in the slot cannot make the stored dinosaur, and it has a donkey and a mule with
     * other named variants and links. The server sends the view of the donkey with the one of the
     * mule in it. The page shows what the server says of the dinosaur that the Sequence tab
     * selects.
     */
    @Test
    void theSelectedDinosaurHasItsOwnNamedVariantsAndLinks() {
        VariantLayer belly = VariantLayer.ownSet("belly");
        NamedVariant grey =
                new NamedVariant(
                        "grey", VariantLayer.OWN_SET, Map.of(Genes.byName("social"), 20.0));
        EditViewPayload mule =
                new EditViewPayload(
                        MENU,
                        3,
                        HiddenColours.NONE,
                        Optional.empty(),
                        Map.of(belly, OWN_BASE),
                        List.of(grey));
        EditView.open(MENU, answer -> {});
        EditView.accept(
                new EditViewPayload(
                                MENU,
                                3,
                                HiddenColours.NONE,
                                Optional.empty(),
                                Map.of(),
                                List.of(BLUE))
                        .withOthers(Map.of(EntityTypes.MULE, mule)));
        this.drive =
                DriveData.EMPTY
                        .withSample(dna(EntityTypes.DONKEY, 1.0))
                        .withSample(dna(EntityTypes.MULE, 1.0))
                        .withId(OTHER_DRIVE_ID);
        EditCandidate candidate = following(baseOnly().withSourceDrive(DRIVE_ID));
        candidate.pageShown(GATES);
        EditViewPayload ofDonkey = candidate.viewOf(candidate.model());
        assertSame(EntityTypes.DONKEY, candidate.model().candidate().getBaseDino());
        assertEquals(List.of(BLUE), ofDonkey.namedVariants());
        assertNull(ColourNotes.linkedLine(ofDonkey, null, belly));

        this.selected = EntityTypes.MULE;
        candidate.pageShown(GATES);

        assertSame(EntityTypes.MULE, candidate.model().candidate().getBaseDino());
        EditViewPayload ofMule = candidate.viewOf(candidate.model());
        assertEquals(List.of(grey), ofMule.namedVariants());
        assertEquals(
                ColourNotes.linkedTo(null, OWN_BASE), ColourNotes.linkedLine(ofMule, null, belly));
    }

    /**
     * A new drive with no data goes into the slot: the page shows a clean animal, as for any other
     * drive. An empty slot leaves the edits in view.
     */
    @Test
    void aNewDriveStartsFromACleanGenomeAndAnEmptySlotKeepsTheEdits() {
        DinoData server =
                baseOnly().withGenderChoice(GenderChoice.MALE, true).withSourceDrive(DRIVE_ID);
        EditCandidate candidate = following(server);
        assertTrue(candidate.model().isGenderSure());

        this.drive = DriveData.EMPTY;
        candidate.rebuild(GATES);
        assertEquals(server, candidate.model().candidate(), "an empty slot");
        this.drive = EditModel.Sources.NEW_DRIVE;
        candidate.rebuild(GATES);

        assertEquals(baseOnly(), candidate.model().candidate(), "a new drive");
        assertEquals(baseOnly(), candidate.storedGenome());
        assertEquals(List.of(), this.sent);
    }

    /**
     * Begin names the dinosaur that the page shows, and the server refuses it for another one. Just
     * after the player's own pick of a base, before the server's next genome, it names that pick;
     * for edits of another drive it names the row of the Sequence tab.
     */
    @Test
    void beginNamesTheDinosaurThatThePageShows() {
        this.drive = this.drive.withSample(dna(EntityTypes.DONKEY, 1.0));
        EditCandidate candidate = following(baseOnly().withSourceDrive(DRIVE_ID));
        this.selected = EntityTypes.DONKEY;
        assertSame(base, candidate.baseOfBegin(), "the stored dinosaur");

        Object picker = new Object();
        candidate.change(picker, EditModel.cleanGenome(EntityTypes.DONKEY));
        assertTrue(candidate.release(picker), "the pick of a base was not sent");
        assertSame(EntityTypes.DONKEY, candidate.baseOfBegin(), "the pick on its way");
        candidate.follow(baseOnly().withSourceDrive(DRIVE_ID), GATES);
        assertSame(base, candidate.baseOfBegin(), "the server refused the pick");

        this.drive =
                DriveData.EMPTY
                        .withSample(dna(EntityTypes.DONKEY, 1.0))
                        .withSample(dna(EntityTypes.MULE, 1.0))
                        .withId(OTHER_DRIVE_ID);
        this.selected = EntityTypes.MULE;
        candidate.rebuild(GATES);
        assertSame(EntityTypes.MULE, candidate.baseOfBegin(), "the selected dinosaur");
    }

    /**
     * The view of a second drive is of the dinosaur that the server gives with no selection. With
     * no view of its own a dinosaur that the player selected has none: its Variant row must not
     * show the named variants of another one.
     */
    @Test
    void theViewOfASecondDriveCountsForTheServersDinosaurOnly() {
        EditView.open(MENU, answer -> {});
        showView(3);
        DinoData server = baseOnly().withSourceDrive(DRIVE_ID);
        this.drive =
                DriveData.EMPTY
                        .withSample(dna(EntityTypes.DONKEY, 1.0))
                        .withSample(dna(EntityTypes.MULE, 1.0))
                        .withId(OTHER_DRIVE_ID);
        this.selected = EntityTypes.MULE;
        EditCandidate candidate = following(server);

        assertSame(EntityTypes.MULE, candidate.model().candidate().getBaseDino());
        assertNull(candidate.viewOf(candidate.model().candidate(), this.drive));
        assertNull(candidate.viewOf(baseOnly(), this.drive), "the base of the first drive");
        assertSame(
                EditView.current(),
                candidate.viewOf(EditModel.cleanGenome(EntityTypes.DONKEY), this.drive));
        assertSame(
                EditView.current(),
                candidate.viewOf(baseOnly(), this.drive.withId(DRIVE_ID)),
                "the drive of the edits");
    }

    /**
     * A Male that is not sure stands beside two edits, which fill the slots at 80 % DNA. It uses no
     * slot, so the page shows the genome with no reason, and a donor slider's change is sent with
     * the Male as it is (D906; before, the check refused every change but Random).
     */
    @Test
    void anUnsurePickBesideFullSlotsRefusesNoDonorChange() {
        this.drive = drive(80);
        DinoData server = twoEdits().withGenderChoice(GenderChoice.MALE, false);

        EditCandidate candidate = following(server);
        candidate.pageShown(GATES);

        assertEquals(server, candidate.model().candidate());
        DinoData turtle = withShare(server, EntityTypes.TURTLE, 10);
        candidate.change(this.turtleSlider, turtle);
        candidate.release(this.turtleSlider);
        assertEquals(List.of(turtle), this.sent);
        assertTrue(this.refusals.isEmpty(), "the unsure Male gave a reason: " + this.refusals);
    }

    /**
     * The server keeps its own sure flag, so only the edit with the player's click carries one: the
     * change of a donor after it does not. An edit on its way while the drive loses and regains its
     * DNA then never makes the pick sure again (D906).
     */
    @Test
    void onlyTheEditWithThePlayersClickCarriesTheSureFlag() {
        this.drive = drive(80);
        EditCandidate candidate = following(baseOnly().withGenderChoice(GenderChoice.MALE, false));
        DinoData sure = GeneControl.sure(candidate.model());
        candidate.change(this.wolfSlider, sure);
        candidate.release(this.wolfSlider);
        assertTrue(this.sent.getFirst().genderSure(), "the click was not sent");

        DinoData turtle = withShare(sure, EntityTypes.TURTLE, 10);
        candidate.change(this.turtleSlider, turtle);
        candidate.release(this.turtleSlider);

        assertFalse(this.sent.get(1).genderSure(), "a donor change carries a click");
        assertTrue(candidate.model().isGenderSure(), "the page lost the sure Male");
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
     * A genome that is over the edit slots without its Male too, a coloured layer beside two edits,
     * starts from a clean genome with no reason (F2, F8).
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

    /** The page starts from the genome that Begin prints: a mix below the floor, cut to it. */
    @Test
    void aMixBelowTheFloorStartsAsBeginPrintsIt() {
        DinoData server = baseOnly();
        server.setBasePercentage(40);
        server.addEntity(new DinoData.EntityInfo(EntityTypes.TURTLE, null), 60);

        EditModel shown = following(server).model();

        assertEquals(50, shown.candidate().getBasePercentage(), TOLERANCE);
        assertEquals(shown.genomeToPrint(server), shown.candidate());
    }

    /**
     * In 0.0.33 a Green Parrot gave the blue of the first parrot coat; now it gives only its own
     * green. A genome saved with that blue shows and counts it, as synthesis prints it. The
     * player's next change drops the blue alone: the mix and the gene edit go with it (F1.4d A9d,
     * A14).
     */
    @Test
    void aSavedColourThatTheDriveLocksShowsUntilTheNextChangeDropsItAlone() {
        DinoData server = savedParrotGenome(drive(100));

        EditCandidate candidate = following(server);

        assertEquals(EditVerdict.COLOUR_LOCKED, model(server).verdict());
        assertEquals(server, candidate.model().candidate());
        assertEquals(2, candidate.model().editsUsed(), "the locked blue is not counted");
        assertTrue(this.refusals.isEmpty(), "the start gave a reason: " + this.refusals);

        DinoData turtle = withShare(server, EntityTypes.TURTLE, 10);
        candidate.change(this.turtleSlider, turtle);
        assertEquals(1, candidate.model().editsUsed(), "the change still counts the blue");
        candidate.release(this.turtleSlider);
        DinoData kept = turtle.withLayerColours(Map.of());
        assertEquals(List.of(kept), this.sent);
        assertEquals(Map.of(Genes.byName("immunity"), 5.0), kept.getAdvancedGenes());
        assertEquals(20, kept.getEntityPercentage(greenParrot), TOLERANCE, "the parrot's share");
    }

    /** A colour try starts without the locked colours, so Apply never sends one of them. */
    @Test
    void aColourTryTakesNoLockedColourOfTheStart() {
        EditCandidate candidate = following(savedParrotGenome(drive(100)));
        VariantLayer layer = VariantLayer.ownSet("base");
        Map<VariantLayer, LayerColour> swatch = Map.of(layer, LayerColour.of(0x9CDA00));

        assertEquals(Map.of(), candidate.withoutLocked(Map.of(layer, LayerColour.of(PARROT_BLUE))));
        assertEquals(swatch, candidate.withoutLocked(swatch));
    }

    /** A control back at its start, or a click that moves nothing, keeps the locked colours. */
    @Test
    void aControlThatChangesNothingKeepsTheLockedColours() {
        DinoData server = savedParrotGenome(drive(100));
        EditCandidate candidate = following(server);
        candidate.change(this.turtleSlider, withShare(server, EntityTypes.TURTLE, 10));
        candidate.change(this.turtleSlider, server);
        assertEquals(server, candidate.model().withoutEmptyDonors(), "a click drops the blue");

        assertFalse(candidate.release(this.turtleSlider));

        assertTrue(this.sent.isEmpty(), "an unchanged genome was sent: " + this.sent);
        assertEquals(server, candidate.model().candidate());
    }

    /**
     * The same save with a sure Male, one edit over the two slots at 80 % DNA: the Male turns not
     * sure, as on the server, and the blue and the gene edit stay in view (F1.4d A9d, A14).
     */
    @Test
    void aLockedColourBesideASurePickThatLostItsSlotKeepsThePick() {
        DinoData server = savedParrotGenome(drive(80)).withGenderChoice(GenderChoice.MALE, true);

        EditCandidate candidate = following(server);

        assertEquals(server, candidate.model().candidate());
        assertFalse(candidate.model().isGenderSure());
        assertEquals(2, candidate.model().editsUsed());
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

    // The lead's bug of 2026-12-13: a Sequencer that no edit has touched.

    /**
     * The lead's state: two dinosaurs sequenced to 100 % by the Sequence run ({@code
     * DriveData#withSample}), no sample in the slot, and the genome of a Sequencer that no edit
     * touched as its sync gives it to the client: base Pig at 0 % DNA, with the donor row locked at
     * 50 %. The page starts from the first dinosaur by id at 100 % with "+ Add donor", and sends
     * nothing while it is hidden.
     */
    @Test
    void anUntouchedSequencerStartsFromTheFirstDinosaurOnTheDrive() {
        this.drive = leadsDrive();
        DinoData synced = synced(new DinoData());
        assertSame(EntityTypes.PIG, synced.getBaseDino(), "the lead's state has a Pig base");

        EditCandidate candidate = following(synced);

        EditModel model = candidate.model();
        assertEquals(EditModel.cleanGenome(EntityTypes.DONKEY), model.candidate());
        assertTrue(model.slidersMove(), "the base at 100 % DNA moves no slider");
        List<DonorRows.Line> lines = DonorRows.linesOf(model, 0, GATES);
        assertEquals(2, lines.size(), "a locked row shows at 100 %: " + lines);
        DonorRows.BaseLine base = assertInstanceOf(DonorRows.BaseLine.class, lines.get(0));
        assertSame(EntityTypes.DONKEY, base.row().animal());
        assertTrue(assertInstanceOf(DonorRows.AddLine.class, lines.get(1)).canAdd());
        assertTrue(this.sent.isEmpty(), "the start was sent");
    }

    /** From the lead's state a donor pick sends the first dinosaur with the donor at 10 %. */
    @Test
    void fromTheLeadsStateADonorPickReachesTheServer() {
        this.drive = leadsDrive().withSample(dna(EntityTypes.TURTLE, 1.0));
        EditCandidate candidate = following(synced(new DinoData()));

        DinoData picked = pick(candidate, new AnimalPicker.ForNewDonor(), EntityTypes.TURTLE);

        DinoData expected =
                withShare(EditModel.cleanGenome(EntityTypes.DONKEY), EntityTypes.TURTLE, 10);
        assertEquals(expected, picked);
        assertEquals(List.of(expected), this.sent);
    }

    /**
     * From the lead's state a pick of the other dinosaur on the base row sends a clean genome of it
     * (D840): the donor of the first base does not carry over.
     */
    @Test
    void fromTheLeadsStateABasePickSendsACleanGenomeOfTheOtherDinosaur() {
        this.drive = leadsDrive().withSample(dna(EntityTypes.TURTLE, 1.0));
        EditCandidate candidate = following(synced(new DinoData()));
        assertSame(EntityTypes.DONKEY, candidate.model().candidate().getBaseDino());
        DinoData withTurtle = pick(candidate, new AnimalPicker.ForNewDonor(), EntityTypes.TURTLE);
        candidate.follow(withTurtle.copy(), GATES);

        DinoData horse =
                pick(candidate, new AnimalPicker.ForBase(EntityTypes.DONKEY), EntityTypes.HORSE);

        assertEquals(EditModel.cleanGenome(EntityTypes.HORSE), horse);
        assertEquals(List.of(withTurtle, horse), this.sent);
    }

    /**
     * A dinosaur at 30 % beside pig DNA: the dinosaur is the base, too short of DNA to move a
     * slider, with the first donor row locked at 50 %; the pig is never the base.
     */
    @Test
    void aDinosaurAtThirtyPercentBesidePigDnaIsTheBase() {
        this.drive =
                DriveData.EMPTY
                        .withSample(dna(EntityTypes.HORSE, 0.3))
                        .withSample(dna(EntityTypes.PIG, 1.0));

        EditCandidate candidate = following(synced(new DinoData()));

        EditModel model = candidate.model();
        assertSame(EntityTypes.HORSE, model.candidate().getBaseDino());
        assertFalse(model.slidersMove());
        List<DonorRows.Line> lines = DonorRows.linesOf(model, 0, GATES);
        assertFalse(assertInstanceOf(DonorRows.BaseLine.class, lines.get(0)).moves());
        assertEquals(
                50, assertInstanceOf(DonorRows.LockedLine.class, lines.get(1)).opensAtPercent());
    }

    /** A drive with no dinosaur DNA gives no base and the row that says to sequence one. */
    @Test
    void aDriveWithNoDinosaurDnaShowsNoBaseAndNeverThePig() {
        this.drive =
                DriveData.EMPTY
                        .withSample(dna(EntityTypes.PIG, 1.0))
                        .withSample(dna(EntityTypes.TURTLE, 1.0));

        EditCandidate candidate = following(synced(new DinoData()));

        EditModel model = candidate.model();
        assertNull(model.candidate().getBaseDino());
        assertTrue(model.mixRows().isEmpty(), "a row shows with no base: " + model.mixRows());
        assertInstanceOf(DonorRows.NoBaseLine.class, DonorRows.linesOf(model, 1, GATES).getFirst());
    }

    /**
     * The lead's flow: the Edit page started while the Sequence tab selected its first row, then
     * the player selected the other dinosaur and opened the Edit tab. The page starts again from
     * the selected dinosaur and claims it in the base pick packet, never as an edit, so the server
     * stores it only while its genome has no dinosaur base; nothing goes while the page is hidden.
     */
    @Test
    void theSequenceTabsDinosaurIsTheBaseAndGoesToTheServerWhenThePageShows() {
        this.drive = leadsDrive();
        this.selected = EntityTypes.DONKEY;
        EditCandidate candidate = following(synced(new DinoData()));
        assertSame(EntityTypes.DONKEY, candidate.model().candidate().getBaseDino());
        assertTrue(this.claims.isEmpty(), "a hidden page claimed its start");

        this.selected = EntityTypes.HORSE;
        candidate.pageShown(GATES);

        assertEquals(EditModel.cleanGenome(EntityTypes.HORSE), candidate.model().candidate());
        assertEquals(List.of(EntityTypes.HORSE), this.claims);
        assertTrue(this.sent.isEmpty(), "the claim went as an edit: " + this.sent);
    }

    /**
     * A selected dinosaur below the clone threshold leaves the base to the rule by id: the Donkey
     * at 100 % is claimed, not the selected Horse at 40 %.
     */
    @Test
    void aSelectedDinosaurBelowTheThresholdLeavesTheBaseToTheFirstById() {
        this.drive =
                DriveData.EMPTY
                        .withSample(dna(EntityTypes.DONKEY, 1.0))
                        .withSample(dna(EntityTypes.HORSE, 0.4));
        this.selected = EntityTypes.HORSE;
        EditCandidate candidate = following(synced(new DinoData()));

        candidate.pageShown(GATES);

        assertEquals(List.of(EntityTypes.DONKEY), this.claims);
    }

    /** A start below the clone threshold shows, but never goes: the server refuses it as a base. */
    @Test
    void aBaseStartBelowTheThresholdIsNeverSent() {
        this.drive =
                DriveData.EMPTY
                        .withSample(dna(EntityTypes.HORSE, 0.3))
                        .withSample(dna(EntityTypes.PIG, 1.0));
        EditCandidate candidate = following(synced(new DinoData()));

        candidate.pageShown(GATES);

        assertSame(EntityTypes.HORSE, candidate.model().candidate().getBaseDino());
        assertTrue(this.claims.isEmpty(), "a base below the threshold was claimed: " + this.claims);
    }

    /**
     * The server refused the claim and synced its genome again: the page shows the start again but
     * does not claim it again, so no loop of sends starts.
     */
    @Test
    void aRefusedBaseStartIsNotSentAgain() {
        this.drive = leadsDrive();
        DinoData untouched = synced(new DinoData());
        EditCandidate candidate = following(untouched);
        candidate.pageShown(GATES);
        assertEquals(1, this.claims.size());

        candidate.follow(untouched.copy(), GATES);
        candidate.pageShown(GATES);

        assertEquals(EditModel.cleanGenome(EntityTypes.DONKEY), candidate.model().candidate());
        assertEquals(1, this.claims.size(), "the refused claim went again: " + this.claims);
    }

    /**
     * A refused claim goes again after the drive was taken out and put back: the drive change opens
     * the claim, while the same drive synced again keeps it closed.
     */
    @Test
    void aRefusedClaimGoesAgainAfterTheDriveCameBack() {
        this.drive = leadsDrive();
        DinoData untouched = synced(new DinoData());
        EditCandidate candidate = following(untouched);
        candidate.pageShown(GATES);
        candidate.follow(untouched.copy(), GATES);
        candidate.rebuild(GATES);
        assertEquals(1, this.claims.size(), "the same drive claimed again: " + this.claims);

        this.drive = DriveData.EMPTY;
        candidate.rebuild(GATES);
        this.drive = leadsDrive();
        candidate.rebuild(GATES);

        assertEquals(List.of(EntityTypes.DONKEY, EntityTypes.DONKEY), this.claims);
    }

    /**
     * A page that another tab hid again claims no start when the first dinosaur reaches the drive;
     * it claims the start when it shows.
     */
    @Test
    void aHiddenPageSendsItsStartOnlyWhenItShows() {
        this.drive = DriveData.EMPTY.withSample(dna(EntityTypes.PIG, 1.0));
        EditCandidate candidate = following(synced(new DinoData()));
        candidate.pageShown(GATES);
        candidate.pageHidden();

        this.drive = leadsDrive();
        candidate.rebuild(GATES);
        assertTrue(this.claims.isEmpty(), "a hidden page claimed its start: " + this.claims);

        candidate.pageShown(GATES);
        assertEquals(List.of(EntityTypes.DONKEY), this.claims);
    }

    /**
     * A view of another version or with other named variants builds the model again, so the Variant
     * row and the screen's own check know them, and the variants that the species sync brought
     * before it. The same view builds nothing again.
     */
    @Test
    void aViewWithOtherVariantsMakesTheModelAgain() {
        EditView.open(MENU, answer -> {});
        showView(3);
        EditCandidate candidate = following(baseOnly());
        candidate.followView(EditView.current(), GATES);
        EditModel before = candidate.model();

        candidate.followView(EditView.current(), GATES);
        assertSame(before, candidate.model(), "the same view built the model again");

        showSpeciesView(4, VARIANTS, List.of(BLUE));
        candidate.followView(EditView.current(), GATES);

        EditModel after = candidate.model();
        assertNotSame(before, after, "the new view built no model");
        assertEquals(List.of("", "sorna", "nublar"), after.sources().base().variants());
        assertEquals(List.of(BLUE), after.sources().base().namedVariants());
    }

    /**
     * A client of a dedicated server knows the skin sets from the species sync alone: the page
     * lists the same sets as the server, each with all its biome groups and its model.
     */
    @Test
    void theEditPageOfAClientListsTheSetsOfTheProjection() {
        SpeciesData.Variant sorna =
                new SpeciesData.Variant(
                        "sorna",
                        "sorna",
                        List.of("badlands", "hills", "caves"),
                        Optional.empty(),
                        SkinSet.FULL_COLOUR_STRENGTH,
                        SkinProfile.Overrides.NONE);
        EditView.open(MENU, answer -> {});
        showSpeciesView(3, List.of(sorna, LookRowsTest.ISLA), List.of());

        List<SkinSet> sets = following(baseOnly()).model().sources().base().sets();

        assertEquals(List.of("", "sorna", "isla"), sets.stream().map(SkinSet::id).toList());
        assertEquals(
                List.of(BiomeGroup.BADLANDS, BiomeGroup.HILLS, BiomeGroup.CAVES),
                sets.get(1).biomeGroups());
        assertEquals(Optional.empty(), sets.get(1).model());
        assertEquals(List.of(BiomeGroup.SWAMP), sets.get(2).biomeGroups());
        assertEquals(LookRowsTest.ISLA.model(), sets.get(2).model());
        assertEquals(LookRowsTest.setsOf(sorna, LookRowsTest.ISLA), sets, "the server's sets");
    }

    /**
     * At 100 % DNA with no pick Begin prints the variant of the drive's biomes, the plains' Nublar
     * here. The start and the next gene edit hold no pick of it, so a drive of another biome still
     * gives its own variant. A pick of the player stays.
     */
    @Test
    void aStartAtFullDnaHoldsNoPickOfTheBiomesVariant() {
        EditView.open(MENU, answer -> {});
        showSpeciesView(3, VARIANTS, List.of());
        DNAData plains = dna(base, 1.0);
        plains.setBiomeGroup(BiomeGroup.PLAINS);
        this.drive =
                DriveData.EMPTY
                        .withSample(plains)
                        .withSample(dna(EntityTypes.TURTLE, 1.0))
                        .withId(DRIVE_ID);
        DinoData server = baseOnly();
        EditCandidate candidate = following(server);
        assertEquals(
                "nublar",
                candidate.model().genomeToPrint(server).lookChoices().phenotype().modelVariant(),
                "Begin prints no biome variant: the test proves nothing");
        assertEquals(server, candidate.model().candidate(), "the start holds the biome's variant");

        Object slider = new Object();
        DinoData edited = candidate.model().candidate();
        edited.setGeneValue(Genes.byName("immunity"), 5);
        candidate.change(slider, edited);
        assertTrue(candidate.release(slider), "the edit was not sent");
        assertEquals(Phenotype.NONE, this.sent.getLast().lookChoices().phenotype());

        Phenotype sorna = VariantPicks.whole(Phenotype.NONE, "sorna");
        DinoData picked = ChoiceList.phenotype(baseOnly(), sorna);
        assertEquals(sorna, lookOf(following(picked)), "the start lost the player's pick");
    }

    /**
     * A drive that does not allow the stored named variant any more, 99 % DNA, drops the pick, its
     * genes and its layer picks at the start; every other edit stays, so one step leads out of the
     * genome (D928). The drive's DNA is of the forest, so Begin would print the Sorna variant: the
     * start does not take it over, as the check refuses each wish with a closed look.
     */
    @Test
    void aStartAt99PercentDropsThePickAndKeepsTheHealthEdit() {
        Genes.Gene health = Genes.byName("health");
        GeneTable.publishLoaded(
                Map.of(
                        EntityTypes.TURTLE,
                        new GeneData(
                                Map.of(health, 50.0, Genes.byName("aggression"), 50.0), Map.of())));
        EditView.open(MENU, answer -> {});
        showSpeciesView(3, VARIANTS, List.of(BLUE));
        DNAData forest = dna(base, 0.99);
        forest.setBiomeGroup(BiomeGroup.FOREST);
        this.drive =
                DriveData.EMPTY
                        .withSample(forest)
                        .withSample(dna(EntityTypes.TURTLE, 1.0))
                        .withSample(dna(EntityTypes.WOLF, 1.0))
                        .withId(DRIVE_ID);
        DinoData server = baseOnly();
        server.setGeneValue(health, 5);
        server = withNamedVariant(server);

        EditCandidate candidate = following(server);

        DinoData start = candidate.model().candidate();
        assertEquals(Phenotype.NONE, start.lookChoices().phenotype(), "a closed look stayed");
        assertEquals(Map.of(health, 5.0), start.getAdvancedGenes(), "the health edit went");
        assertEquals(EditVerdict.OK, candidate.model().verdict());
        assertEquals(
                "sorna",
                candidate.model().genomeToPrint(server).lookChoices().phenotype().modelVariant(),
                "Begin prints no biome variant: the test proves nothing");
    }

    /**
     * The Sequencer keeps Blue with aggression, and a data reload made Blue a social variant. The
     * player clears the pick and picks Blue again before the server answers: the Variant row checks
     * the pick against the genome that the server will hold, the last one sent, so Blue is a new
     * pick of the view's genes, not the kept pick of the last sync (F1.5b Task 25).
     */
    @Test
    void aRepickBeforeTheAnswerToAClearTakesTheViewsGenes() {
        Genes.Gene social = Genes.byName("social");
        Map<Genes.Gene, Double> both = Map.of(Genes.byName("aggression"), 50.0, social, 50.0);
        GeneTable.publishLoaded(Map.of(EntityTypes.TURTLE, new GeneData(both, Map.of())));
        NamedVariant reloaded = new NamedVariant(BLUE.id(), BLUE.skin(), Map.of(social, 20.0));
        EditView.open(MENU, answer -> {});
        showSpeciesView(3, VARIANTS, List.of(reloaded));
        // No layer picks: the check refuses them beside the random sex of the base genome.
        DinoData server = withNamedVariant(baseOnly(), null);
        EditCandidate candidate = following(server);
        candidate.followView(EditView.current(), GATES);
        assertEquals(BLUE.genes(), lookOf(candidate).namedVariantGenes(), "the start lost Blue");
        Object list = new Object();
        var layers =
                new ChoiceList.Layers(
                        next -> {
                            // A key press completes one step, as the gene panel does.
                            candidate.change(list, next);
                            candidate.release(list);
                        },
                        () -> {},
                        candidate::storedGenome);
        layers.visible = true;

        // Blue goes on to the base set, which clears it, then to Sorna, Nublar and Blue again.
        clickVariantRow(layers, candidate);
        assertEquals(Optional.empty(), lookOf(candidate).namedVariant(), "the clear kept Blue");
        assertEquals(Optional.of(""), lookOf(candidate).variant(), "the base set is no pick");
        clickVariantRow(layers, candidate);
        assertEquals("sorna", lookOf(candidate).modelVariant());
        clickVariantRow(layers, candidate);
        assertEquals("nublar", lookOf(candidate).modelVariant());
        clickVariantRow(layers, candidate);

        assertEquals(4, this.sent.size(), "a click was not sent: " + this.sent);
        assertEquals(Optional.of(BLUE.id()), lookOf(candidate).namedVariant());
        assertEquals(
                Map.of(social, 20.0),
                lookOf(candidate).namedVariantGenes(),
                "the re-pick took the genes of the last sync");
        assertEquals(this.sent.getLast(), candidate.model().candidate());
    }

    /**
     * A reload of the rules raises the view version alone, with the same variants: the model takes
     * the new editing values at once, so the page checks the next edit with the values of the
     * version that it sends (final fix 1).
     */
    @Test
    void aNewViewVersionWithTheSameVariantsMakesTheModelAgain() {
        EditView.open(MENU, answer -> {});
        showView(3);
        EditCandidate candidate = following(baseOnly());
        candidate.followView(EditView.current(), GATES);
        EditModel before = candidate.model();
        this.gates = withStartingEditSlots(GATES.startingEditSlots() + 1);

        showView(4);
        candidate.followView(EditView.current(), GATES);

        assertNotSame(before, candidate.model(), "the reload's view built no model");
        assertEquals(this.gates, candidate.model().sources().gates());
    }

    /**
     * Below 100 % DNA Begin prints the variant of the drive's biomes, the plains' Nublar here: the
     * colour window and the donor swatches list its layers, as the server's colour check reads
     * them, and the candidate holds no pick of it, which the check refuses (final fix 3).
     */
    @Test
    void belowFullDnaTheColourWindowListsTheLayersOfTheBiomesVariant() {
        EditView.open(MENU, answer -> {});
        showSpeciesView(3, VARIANTS, List.of());
        DNAData plains = dna(base, 0.99);
        plains.setBiomeGroup(BiomeGroup.PLAINS);
        this.drive =
                DriveData.EMPTY
                        .withSample(plains)
                        .withSample(dna(EntityTypes.TURTLE, 1.0))
                        .withId(DRIVE_ID);

        EditCandidate candidate = following(baseOnly());

        EditModel model = candidate.model();
        List<VariantLayer> nublar =
                List.of(
                        new VariantLayer("nublar", BaseSpecies.BASE_LAYER),
                        new VariantLayer("nublar", "belly"));
        assertEquals(Phenotype.NONE, lookOf(candidate), "the start holds the biome's variant");
        assertEquals(nublar, ColourRules.layers(model));
        assertEquals(nublar, ColourRules.swatchLayers(model.candidate(), model));
    }

    /**
     * Apply sets the base, and the server stores another colour, as a nudge or a moved link
     * follower does. A donor slider let go while the Apply waits sends nothing until the saved
     * genome came, and then sends the stored colour, not the sent one, which the server would
     * refuse as a follower edited alone (final fix 4).
     */
    @Test
    void aReleaseWhileAnApplyWaitsGoesOutAfterItWithTheStoredColours() {
        this.drive = freeColourDrive();
        ColourTry colourTry = new ColourTry();
        DinoData server = baseOnly();
        EditCandidate candidate = following(server, colourTry.sending(this::recordSend));
        applyRed(candidate, colourTry);
        DinoData turtle = withShare(candidate.model().candidate(), EntityTypes.TURTLE, 10);

        candidate.change(this.turtleSlider, turtle);
        assertFalse(candidate.release(this.turtleSlider), "the release went while Apply waited");
        assertFalse(candidate.isHeld());
        refresh(candidate, colourTry, server);
        assertEquals(1, this.sent.size());
        colourTry.answered(1, EditVerdict.OK, server);
        refresh(candidate, colourTry, savedWithNudge());

        assertEquals(2, this.sent.size());
        assertEquals(Map.of(OWN_BASE, NUDGED), this.sent.getLast().layerColours());
        assertEquals(turtleShares(), this.sent.getLast().getEntityPercentages());
        assertEquals(this.sent.getLast(), candidate.model().candidate());
        assertFalse(colourTry.isActive(), "the stored colour stays as a try");
    }

    /**
     * A donor slider held while the server answers an Apply and let go after the saved genome came:
     * its release sends the stored colour, as the start of its hold had the sent one.
     */
    @Test
    void aControlHeldThroughTheApplysAnswerSendsTheStoredColours() {
        this.drive = freeColourDrive();
        ColourTry colourTry = new ColourTry();
        DinoData server = baseOnly();
        EditCandidate candidate = following(server, colourTry.sending(this::recordSend));
        applyRed(candidate, colourTry);
        DinoData start = candidate.model().candidate();
        candidate.change(this.turtleSlider, withShare(start, EntityTypes.TURTLE, 5));
        colourTry.answered(1, EditVerdict.OK, server);
        refresh(candidate, colourTry, savedWithNudge());

        candidate.change(this.turtleSlider, withShare(start, EntityTypes.TURTLE, 10));
        assertTrue(candidate.release(this.turtleSlider));

        assertEquals(Map.of(OWN_BASE, NUDGED), this.sent.getLast().layerColours());
        assertEquals(turtleShares(), this.sent.getLast().getEntityPercentages());
    }

    /**
     * A slider is pressed while an Apply waits, and the saved genome comes before its first step:
     * that step starts from the stored colours, not from the sent ones of the press (final fix 4,
     * round 3).
     */
    @Test
    void aSliderPressedBeforeTheSavedGenomeStartsFromTheStoredColours() {
        this.drive = freeColourDrive();
        ColourTry colourTry = new ColourTry();
        DinoData server = baseOnly();
        EditCandidate candidate = following(server, colourTry.sending(this::recordSend));
        applyRed(candidate, colourTry);
        DinoData pressed = candidate.startOf(this.turtleSlider);
        assertEquals(Map.of(OWN_BASE, RED), pressed.layerColours());

        colourTry.answered(1, EditVerdict.OK, server);
        refresh(candidate, colourTry, savedWithNudge());
        DinoData start = candidate.startOf(this.turtleSlider);
        candidate.change(this.turtleSlider, withShare(start, EntityTypes.TURTLE, 10));

        assertTrue(candidate.release(this.turtleSlider));
        assertEquals(Map.of(OWN_BASE, NUDGED), this.sent.getLast().layerColours());
        assertEquals(turtleShares(), this.sent.getLast().getEntityPercentages());
    }

    /**
     * An Apply takes the red off, and the player picks another base while it waits. The server
     * refuses the Apply, so the horse keeps its red: the clean donkey that waited goes out with no
     * colour of the horse (final fix pass, round 3).
     */
    @Test
    void aRefusedApplyPutsNoColourOnAnotherBase() {
        this.drive = freeColourDrive().withSample(dna(EntityTypes.DONKEY, 1.0));
        ColourTry colourTry = new ColourTry();
        DinoData server = baseOnly().withLayerColours(Map.of(OWN_BASE, RED));
        EditCandidate candidate = following(server, colourTry.sending(this::recordSend));
        colourTry.set(Map.of(), candidate.model().candidate());
        EditModel tried = model(colourTry.applyTo(candidate.model().candidate()));
        assertNull(ColourRules.apply(candidate, colourTry, new PresetSave(), tried));
        DinoData donkey = EditModel.cleanGenome(EntityTypes.DONKEY);
        candidate.change(this.turtleSlider, donkey);
        candidate.release(this.turtleSlider);

        colourTry.answered(1, EditVerdict.COLOUR_LINKED_FOLLOWER, server);
        refresh(candidate, colourTry, synced(server));

        assertEquals(2, this.sent.size());
        assertEquals(donkey, this.sent.getLast(), "the horse's red went on the donkey");
    }

    /**
     * The screen closes while a release waits for an Apply: the release goes out at once, one time,
     * with the version of its hold. With nothing that waits, a close sends nothing (round 3).
     */
    @Test
    void aCloseSendsTheReleaseThatWaits() {
        EditView.open(MENU, answer -> {});
        showView(3);
        this.drive = freeColourDrive();
        ColourTry colourTry = new ColourTry();
        EditCandidate candidate = following(baseOnly(), colourTry.sending(this::recordSend));
        applyRed(candidate, colourTry);
        candidate.sendWaiting();
        assertEquals(1, this.sent.size(), "a close with nothing that waits sent something");
        DinoData turtle = withShare(candidate.model().candidate(), EntityTypes.TURTLE, 10);
        candidate.change(this.turtleSlider, turtle);
        candidate.release(this.turtleSlider);
        showView(4);

        candidate.sendWaiting();
        candidate.sendWaiting();

        assertEquals(List.of(this.sent.getFirst(), turtle), this.sent);
        assertEquals(List.of(3, 3), this.sentVersions);
    }

    /**
     * The server refuses an Apply and syncs its old genome again: a release that waited for the
     * answer goes out without the refused colour.
     */
    @Test
    void aReleaseThatWaitedForARefusedApplyLeavesItsColourOut() {
        this.drive = freeColourDrive();
        ColourTry colourTry = new ColourTry();
        DinoData server = baseOnly();
        EditCandidate candidate = following(server, colourTry.sending(this::recordSend));
        applyRed(candidate, colourTry);
        candidate.change(
                this.turtleSlider,
                withShare(candidate.model().candidate(), EntityTypes.TURTLE, 10));
        assertFalse(candidate.release(this.turtleSlider));

        colourTry.answered(1, EditVerdict.STALE_VIEW, server);
        refresh(candidate, colourTry, synced(server));

        assertEquals(2, this.sent.size());
        assertEquals(Map.of(), this.sent.getLast().layerColours());
        assertEquals(turtleShares(), this.sent.getLast().getEntityPercentages());
    }

    /**
     * Another player's edit, or a sample on the drive, syncs the old genome while an Apply waits:
     * the page keeps the sent colour and the edit slot that it takes. So an edit in the last slot
     * waits, one more is refused at once with its reason, and the one that waits still goes out
     * (final fix pass, round 2: the page counted without the colour, took both edits and lost them
     * when the Apply landed).
     */
    @Test
    void aSyncBeforeTheAnswerKeepsTheSlotOfTheSentColour() {
        this.drive = freeColourDrive();
        ColourTry colourTry = new ColourTry();
        DinoData server = baseOnly();
        EditCandidate candidate = following(server, colourTry.sending(this::recordSend));
        applyRed(candidate, colourTry);

        DinoData between = synced(server);
        refresh(candidate, colourTry, between);
        assertEquals(1, candidate.model().editsUsed(), "the sync took the sent colour away");
        DinoData speed = candidate.model().candidate().copy();
        speed.setGeneValue(Genes.byName("speed"), 5);
        candidate.change(this.wolfSlider, speed);
        candidate.release(this.wolfSlider);
        DinoData third = candidate.model().candidate().copy();
        third.setGeneValue(Genes.byName("immunity"), 5);
        candidate.change(this.turtleSlider, third);
        candidate.release(this.turtleSlider);

        assertEquals(List.of(EditVerdict.TOO_MANY_EDITS), this.refusals);
        assertEquals(speed, candidate.model().candidate(), "the refusal took the waiting edit");
        colourTry.answered(1, EditVerdict.OK, between);
        refresh(candidate, colourTry, savedWithNudge());
        assertEquals(1, this.refusals.size(), "the edit that waited was refused");
        assertEquals(2, this.sent.size());
        assertEquals(speed.withLayerColours(Map.of(OWN_BASE, NUDGED)), this.sent.getLast());
    }

    /** A pick that is only looked at while an Apply waits goes back to the edit that waits. */
    @Test
    void aDiscardWhileAnApplyWaitsKeepsTheReleaseThatWaits() {
        this.drive = freeColourDrive();
        ColourTry colourTry = new ColourTry();
        DinoData server = baseOnly();
        EditCandidate candidate = following(server, colourTry.sending(this::recordSend));
        applyRed(candidate, colourTry);
        DinoData turtle = withShare(candidate.model().candidate(), EntityTypes.TURTLE, 10);
        candidate.change(this.turtleSlider, turtle);
        candidate.release(this.turtleSlider);

        candidate.change(this.wolfSlider, withShare(turtle, EntityTypes.WOLF, 10));
        candidate.discard(this.wolfSlider);

        assertEquals(turtle, candidate.model().candidate());
        colourTry.answered(1, EditVerdict.OK, server);
        refresh(candidate, colourTry, savedWithNudge());
        assertEquals(turtleShares(), this.sent.getLast().getEntityPercentages());
    }

    /**
     * The drive is swapped for one that allows less while a release waits for an Apply: the edit
     * passed the check when the player let go, so the screen gives no reason of the new drive. It
     * goes out with the version of its hold, and the server refuses it as stale, as any late edit.
     */
    @Test
    void aReleaseThatWaitedThroughADriveSwapEndsAsAStaleEdit() {
        EditView.open(MENU, answer -> {});
        showView(3);
        this.drive = freeColourDrive();
        ColourTry colourTry = new ColourTry();
        DinoData server = baseOnly();
        EditCandidate candidate = following(server, colourTry.sending(this::recordSend));
        applyRed(candidate, colourTry);
        DinoData speed = candidate.model().candidate().copy();
        speed.setGeneValue(Genes.byName("speed"), 5);
        candidate.change(this.wolfSlider, speed);
        candidate.release(this.wolfSlider);

        this.drive = DriveData.EMPTY;
        showView(4);
        candidate.rebuild(GATES);
        colourTry.answered(1, EditVerdict.OK, server);
        refresh(candidate, colourTry, savedWithNudge());

        assertEquals(List.of(), this.refusals, "the screen refused an edit that it had passed");
        assertEquals(List.of(3, 3), this.sentVersions);
    }

    // Fixtures.

    /** The Phenotype pick of a candidate. */
    private static Phenotype lookOf(EditCandidate candidate) {
        return candidate.model().candidate().lookChoices().phenotype();
    }

    /** Shows the list of a candidate's model, as the gene panel does, and presses Enter on it. */
    private static void clickVariantRow(ChoiceList.Layers layers, EditCandidate candidate) {
        layers.show(candidate.model(), String::length, -1);
        // The Variant row is the first row, so the list opens with it under the cursor.
        assertTrue(layers.keyPressed(new KeyEvent(GLFW.GLFW_KEY_ENTER, 0, 0)), "the row took none");
    }

    /** A candidate that follows {@code server}, with models of the test's drive. */
    private EditCandidate following(DinoData server) {
        return following(server, this::recordSend);
    }

    /** A candidate that follows {@code server} and sends through {@code send}. */
    private EditCandidate following(DinoData server, EditCandidate.Send send) {
        EditCandidate candidate =
                new EditCandidate(
                        this::model,
                        send,
                        this.refusals::add,
                        (stored, picks) ->
                                AnimalPicker.baseOf(pool(), stored, picks ? this.selected : null),
                        this.claims::add);
        candidate.follow(server, GATES);
        return candidate;
    }

    /**
     * One refresh of the page: the try sees the drive in the slot and the client's genome first,
     * then the candidate, whose dinosaur the try sees last.
     */
    private void refresh(EditCandidate candidate, ColourTry colourTry, DinoData client) {
        colourTry.followDrive(this.drive, client);
        colourTry.follow(client);
        if (!candidate.follow(client, GATES) && this.drive != candidate.model().sources().drive()) {
            candidate.rebuild(GATES);
        }
        colourTry.followBase(candidate);
    }

    /** The genome that the server saved for the first send, with a nudged red. */
    private DinoData savedWithNudge() {
        return synced(this.sent.getFirst().withLayerColours(Map.of(OWN_BASE, NUDGED)));
    }

    /** The donors of the base with the turtle at 10 %, which the tests' donor slider sets. */
    private static Map<DinoData.EntityInfo, Double> turtleShares() {
        return withShare(baseOnly(), EntityTypes.TURTLE, 10).getEntityPercentages();
    }

    /** Tries red on the own base and applies it, as the colour window's Apply does. */
    private void applyRed(EditCandidate candidate, ColourTry colourTry) {
        colourTry.set(Map.of(OWN_BASE, RED), candidate.model().candidate());
        EditModel tried = model(colourTry.applyTo(candidate.model().candidate()));
        assertEquals(EditVerdict.OK, tried.verdict(), "the drive refuses red");
        assertNull(ColourRules.apply(candidate, colourTry, new PresetSave(), tried));
        assertTrue(colourTry.isAwaited());
    }

    /** The editing values with another count of starting edit slots, as a reload can give. */
    private static EditGates withStartingEditSlots(int slots) {
        EditGates d = GATES;
        return new EditGates(
                d.cloneThreshold(),
                d.editThreshold(),
                d.genderSureThreshold(),
                d.genderRandomChance(),
                d.donorSlotThresholds(),
                d.donorMaxShare(),
                d.attackDefenseThreshold(),
                d.clonesPerEditSlot(),
                slots,
                d.specialSlotThresholds(),
                d.variationPercent(),
                d.sliderRangeAtEditThreshold(),
                d.sliderRangeAtFull(),
                d.previewCensorBelow(),
                d.hornListThreshold(),
                d.randomGeneRange(),
                d.rabbitAlbinoChance(),
                d.baseMinShare());
    }

    /**
     * A species sync with these variants of the base species reaches the client, then a view with
     * these named variants of it reaches the screen.
     */
    private static void showSpeciesView(
            int version, List<SpeciesData.Variant> variants, List<NamedVariant> named) {
        SpeciesData.Look look = SpeciesData.Look.NONE.withVariants(variants);
        SpeciesRegistry.acceptProjections(
                List.of(
                        new SpeciesProjection(
                                EntityType.getKey(base),
                                1,
                                "cretaceous",
                                List.of(),
                                Optional.empty(),
                                0xFFFFFF,
                                1,
                                1,
                                1,
                                1,
                                1,
                                SkinData.of(SpeciesData.FALLBACK.withLook(look)))));
        EditView.accept(
                new EditViewPayload(
                        MENU, version, HiddenColours.NONE, Optional.empty(), Map.of(), named));
        EditView.show();
    }

    /**
     * The genome with the named variant {@link #BLUE} as the server stores a pick of it, with the
     * Sorna belly as a layer pick.
     */
    private static DinoData withNamedVariant(DinoData genome) {
        LayerPicks belly = new LayerPicks(Map.of(), List.of(new VariantLayer("sorna", "belly")));
        return withNamedVariant(genome, belly);
    }

    /**
     * The genome with the named variant {@link #BLUE} as the server stores a pick of it, with these
     * layer picks or none. The check refuses layer picks beside a random sex.
     */
    private static DinoData withNamedVariant(DinoData genome, @Nullable LayerPicks layers) {
        return genome.withLookChoices(
                new LookChoices(
                        new Phenotype(
                                Optional.of(BLUE.skin()),
                                Optional.of(BLUE.id()),
                                Optional.ofNullable(layers),
                                BLUE.genes()),
                        Optional.empty(),
                        Optional.empty(),
                        List.of()));
    }

    /** The server's view {@code version} reaches the open screen, and the page shows it. */
    private static void showView(int version) {
        EditView.accept(new EditViewPayload(MENU, version));
        EditView.show();
    }

    /** The send of the page: records the wish and its view version; returns the send's number. */
    private int recordSend(DinoData wish, int viewVersion) {
        this.sent.add(wish);
        this.sentVersions.add(viewVersion);
        return this.sent.size();
    }

    /** The models of the test's drive, where the horse and the donkey stand in for dinosaurs. */
    private EditModel model(DinoData candidate) {
        EntityType<?> species = candidate.getBaseDino();
        return EditModel.of(
                candidate,
                new EditModel.Sources(
                        this.drive,
                        GeneTable.current(),
                        this.gates,
                        RiskCoefficients.DEFAULTS,
                        isDinosaur(species) ? dinosaurFacts(species) : BaseSpecies.NOT_A_DINOSAUR,
                        type -> DIM));
    }

    /**
     * The facts of a dinosaur of the test, with the variants of the species sync, through the Edit
     * page's one way to build them; a stand-in builds them in place of {@code BaseSpecies.of}.
     */
    private static BaseSpecies dinosaurFacts(EntityType<?> species) {
        return EditPage.baseSpecies(species, EditView.current(), EditCandidateTest::viewFacts);
    }

    /** The facts that a client has of the test's dinosaur with this projection of the sync. */
    private static BaseSpecies viewFacts(
            @Nullable EntityType<?> species,
            @Nullable SpeciesProjection projection,
            List<NamedVariant> named) {
        if (projection == null) {
            return DINOSAUR;
        }
        List<SkinSet> sets = SkinSets.of(projection.skins());
        List<String> ids = new ArrayList<>();
        List<BaseSpecies.ColourLayer> layers = new ArrayList<>();
        for (SkinSet set : sets) {
            ids.add(set.id());
            for (String layer : List.of(BaseSpecies.BASE_LAYER, "belly")) {
                layers.add(new BaseSpecies.ColourLayer(new VariantLayer(set.id(), layer), null));
            }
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
                sets,
                LookRowsTest.RAPTOR_ROWS);
    }

    private static boolean isDinosaur(@Nullable EntityType<?> type) {
        return type == EntityTypes.HORSE || type == EntityTypes.DONKEY || type == EntityTypes.MULE;
    }

    /** The picker's pool of the test's drive. */
    private AnimalPicker.Pool pool() {
        return new AnimalPicker.Pool(
                this.drive, GeneTable.current(), EditCandidateTest::isDinosaur, GATES, type -> DIM);
    }

    /**
     * Picks an animal in the picker of a row, as the page does: the pick changes the candidate, and
     * the let-go of the mouse releases it. Returns the picked candidate.
     */
    private DinoData pick(EditCandidate candidate, AnimalPicker.Target target, EntityType<?> type) {
        DinoData current = candidate.model().candidate();
        for (AnimalPicker.Choice choice : AnimalPicker.choices(target, current, pool())) {
            if (choice.animal().type() == type) {
                Object picker = new Object();
                DinoData next = AnimalPicker.pick(target, current, choice, GATES);
                candidate.change(picker, next);
                candidate.release(picker);
                return next;
            }
        }
        throw new AssertionError("the picker lists no " + type);
    }

    /**
     * A genome as the client gets it from the Sequencer's sync ({@code DinoData.CODEC}, which
     * {@code SequencerBlockEntity#writeSync} and {@code #readSync} use).
     */
    private static DinoData synced(DinoData genome) {
        var tag = DinoData.CODEC.encodeStart(NbtOps.INSTANCE, genome).getOrThrow();
        return DinoData.CODEC.parse(NbtOps.INSTANCE, tag).getOrThrow();
    }

    /**
     * Puts the parrot and its two coats in the gene table and a Green Parrot beside {@code samples}
     * on the test's drive, and returns a genome as a Sequencer of 0.0.33 saved it: 20 % Green
     * Parrot, a +5 % immunity edit and the Blue Parrot's blue on the base layer.
     */
    private DinoData savedParrotGenome(DriveData samples) {
        Map<String, List<Integer>> coats =
                Map.of(
                        "blue", List.of(PARROT_BLUE, 0xE8C100),
                        "green", List.of(0x9CDA00));
        GeneTable.publishLoaded(
                Map.of(
                        EntityTypes.TURTLE,
                        new GeneData(Map.of(Genes.byName("immunity"), 50.0), Map.of()),
                        EntityTypes.PARROT,
                        new GeneData(Map.of(Genes.byName("intelligence"), 25.0), coats)));
        DNAData parrot = dna(EntityTypes.PARROT, 1.0);
        parrot.setVariant(greenParrot.variant());
        this.drive = samples.withSample(parrot);
        DinoData genome = EditModel.withDonorShare(baseOnly(), greenParrot, 20, GATES);
        genome.setGeneValue(Genes.byName("immunity"), 5);
        return synced(
                genome.withLayerColours(
                        Map.of(VariantLayer.ownSet("base"), LayerColour.of(PARROT_BLUE))));
    }

    /** The lead's drive: two dinosaurs at 100 %, as two Sequence runs of full samples leave it. */
    private static DriveData leadsDrive() {
        return DriveData.EMPTY
                .withSample(dna(EntityTypes.HORSE, 1.0))
                .withSample(dna(EntityTypes.DONKEY, 1.0));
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

    /** The test's full drive with a sample of each fish colour: it allows free colours. */
    private static DriveData freeColourDrive() {
        DNAData fish = dna(EntityTypes.TROPICAL_FISH, 1.0);
        fish.setAllVariants(DriveData.GENE_COLOURS.stream().map(DyeColor::getName).toList());
        return drive(100).withSample(fish);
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
