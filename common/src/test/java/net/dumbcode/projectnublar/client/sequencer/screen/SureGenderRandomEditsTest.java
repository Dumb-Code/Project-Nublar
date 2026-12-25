package net.dumbcode.projectnublar.client.sequencer.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.UUID;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.BaseSpecies;
import net.dumbcode.projectnublar.api.dinosaur.DNAData;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.DriveData;
import net.dumbcode.projectnublar.api.dinosaur.EditContext;
import net.dumbcode.projectnublar.api.dinosaur.EditForm;
import net.dumbcode.projectnublar.api.dinosaur.EditRules;
import net.dumbcode.projectnublar.api.dinosaur.EditVerdict;
import net.dumbcode.projectnublar.api.dinosaur.Gender;
import net.dumbcode.projectnublar.api.dinosaur.GenderChoice;
import net.dumbcode.projectnublar.api.dinosaur.HornLook;
import net.dumbcode.projectnublar.api.dinosaur.LayerColour;
import net.dumbcode.projectnublar.api.dinosaur.LookChoice;
import net.dumbcode.projectnublar.api.dinosaur.Phenotype;
import net.dumbcode.projectnublar.api.dinosaur.PigmentCondition;
import net.dumbcode.projectnublar.api.dinosaur.VariantLayer;
import net.dumbcode.projectnublar.api.gene.GeneData;
import net.dumbcode.projectnublar.api.gene.GeneKind;
import net.dumbcode.projectnublar.api.gene.GeneTable;
import net.dumbcode.projectnublar.api.gene.Genes;
import net.dumbcode.projectnublar.config.EditGates;
import net.dumbcode.projectnublar.config.RiskCoefficients;
import net.dumbcode.projectnublar.gui.widget.ColourSwatch;
import net.minecraft.nbt.NbtOps;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.DyeColor;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * A gender pick is sure only when a player clicked for it (D906), at 80 % DNA and with an edit slot
 * of its own (D576), whatever the players and the drive do (F1.4d, the tester's "it is changed to
 * sure"). Seeded random sequences run the controls of the Edit page on its real {@link
 * EditCandidate} and {@link EditModel} against the server's check and store: every edit and donor
 * control, the "Make sure" button, colours, base picks, samples that take the drive from below 80 %
 * to above it, hatches, drives taken out, changed elsewhere and swapped, another tab, a reopened
 * screen, a second player, and packets that arrive late or while a control is held. The edits, the
 * sure pick too, belong to the drive that they were made on: another drive in the slot starts from
 * a clean dinosaur, its own one when it cannot make theirs, and changes nothing of them. After each
 * step the sure flag of the server and the sure mark of each screen must be what the rule gives,
 * followed and counted here apart from the mod's own code; a change that takes no slot is never
 * refused for the gender; and a screen with nothing on its way shows what synthesis prints. A unit
 * test has no dinosaur of the mod, so the horse and the donkey stand in.
 */
class SureGenderRandomEditsTest {
    private static final int SEQUENCES = 1000;
    private static final int STEPS = 120;
    private static final EditGates GATES = EditGates.DEFAULTS;
    private static final ColourSwatch DIM = new ColourSwatch(0xFF808080, 0xFF808080, 0xFF808080);

    /** The rule's numbers, written out: the defaults of the plan (D576, D577). */
    private static final int SURE_HUNDREDTHS = 8000;

    private static final int CLONE_HUNDREDTHS = 5000;

    /** Below the clone threshold, and the samples of a sequence seldom fill the gap. */
    private static final int TOO_LITTLE_DNA = 1000;

    private static final int STARTING_SLOTS = 2;
    private static final int CLONES_PER_SLOT = 3;

    private static final int FULL = 10_000;

    /** The base DNA of a new drive in hundredths of a percent, most of it close to 80 %. */
    private static final int[] BASE_DNA = {
        7000, 7499, 7500, 7900, 7949, 7950, 7999, 8000, 8001, 8950, 9000, FULL
    };

    private static final List<String> NUMBER_GENES =
            List.of("immunity", "size", "speed", "health", "strength", "intelligence");

    private static final List<LookChoice> SLOT_LOOKS =
            List.of(
                    LookChoice.HORN_SET,
                    LookChoice.HORN_COLOUR,
                    LookChoice.YELLOW_TIPS,
                    LookChoice.SPECIAL_GENE);

    /** The picks of a player at the Pigment row; no drive has the last one unlocked. */
    private static final List<Optional<PigmentCondition>> PIGMENT_PICKS =
            List.of(
                    Optional.empty(),
                    Optional.of(PigmentCondition.ALBINO),
                    Optional.of(PigmentCondition.PIEBALD),
                    Optional.of(PigmentCondition.CYAN));

    /** A dinosaur with horn and special gene lists, so that a test edit can be of every kind. */
    private static final BaseSpecies DINOSAUR =
            new BaseSpecies(
                    true,
                    false,
                    true,
                    List.of(VariantLayer.OWN_SET),
                    List.of(
                            new BaseSpecies.ColourLayer(VariantLayer.ownSet("base"), null),
                            new BaseSpecies.ColourLayer(VariantLayer.ownSet("belly"), null),
                            new BaseSpecies.ColourLayer(VariantLayer.ownSet("crest"), Gender.MALE)),
                    new BaseSpecies.LookLists(
                            List.of("long", "short"),
                            List.of("pale", "dark"),
                            HornLook.TIPS,
                            List.of("one", "two", "three")));

    private Map<EntityType<?>, GeneData> loadedBefore = Map.of();

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @BeforeEach
    void publishTheTestTable() {
        this.loadedBefore = GeneTable.loaded().animals();
        GeneTable.publishLoaded(
                Map.of(
                        EntityTypes.TURTLE,
                        new GeneData(
                                Map.of(
                                        Genes.byName("immunity"),
                                        50.0,
                                        Genes.byName("strength"),
                                        10.0,
                                        Genes.byName("size"),
                                        10.0),
                                Map.of("base", List.of(0x112233, 0x445566))),
                        EntityTypes.WOLF,
                        new GeneData(
                                Map.of(Genes.byName("speed"), 25.0, Genes.byName("health"), 10.0),
                                Map.of("base", List.of(0x777777, 0x888888))),
                        EntityTypes.PARROT,
                        new GeneData(
                                Map.of(Genes.byName("intelligence"), 25.0),
                                Map.of(
                                        "blue", List.of(0x112DEC, 0xE8C100),
                                        "green", List.of(0x9CDA00)))));
    }

    @AfterEach
    void putTheLoadedAnimalsBack() {
        GeneTable.publishLoaded(this.loadedBefore);
    }

    @Test
    void aSureGenderWasClickedAndHasEightyPercentDnaAndAnEditSlotOfItsOwn() {
        int reachedSure = 0;
        int unsureAtEighty = 0;
        int madeSure = 0;
        int otherDrives = 0;
        int otherBases = 0;
        int withCondition = 0;
        for (int seed = 0; seed < SEQUENCES; seed++) {
            Sequence sequence = new Sequence(seed);
            sequence.play();
            reachedSure += sequence.sureSteps;
            unsureAtEighty += sequence.unsureAtEightySteps;
            madeSure += sequence.makeSureClicks;
            otherDrives += sequence.otherDriveSteps;
            otherBases += sequence.otherBaseSteps;
            withCondition += sequence.conditionSteps;
        }
        // The sequences reach both sides of the rule; else the checks above would say nothing.
        assertTrue(reachedSure > SEQUENCES, "steps with a sure pick: " + reachedSure);
        assertTrue(unsureAtEighty > SEQUENCES, "steps unsure at 80 %: " + unsureAtEighty);
        assertTrue(madeSure > SEQUENCES / 10, "clicks on Make sure: " + madeSure);
        assertTrue(otherDrives > SEQUENCES, "steps with another drive in: " + otherDrives);
        assertTrue(otherBases > SEQUENCES / 2, "steps with its own dinosaur: " + otherBases);
        assertTrue(withCondition > SEQUENCES / 5, "steps with a condition: " + withCondition);
    }

    /**
     * Whether a drive allows a sure pick of a genome, counted apart from {@link
     * EditRules#storedSure} and {@link DinoData#editCount}.
     */
    private static boolean allowsSure(DinoData genome, DriveData drive) {
        EntityType<?> base = genome.getBaseDino();
        return base != null
                && genome.genderChoice() != GenderChoice.RANDOM
                && drive.speciesHundredths(base) >= SURE_HUNDREDTHS
                && editsBesideGender(genome) < slots(drive, base);
    }

    /** Whether the edits of a genome are of this drive, or name none; counted apart too. */
    private static boolean isOfDrive(DinoData genome, DriveData drive) {
        UUID source = genome.sourceDrive().orElse(null);
        return source == null || source.equals(drive.id().orElse(null));
    }

    /**
     * The dinosaur that a drive gives the edits of another one: their own when it has the DNA, else
     * the other dinosaur, the donkey first; counted apart too.
     */
    private static EntityType<?> baseOn(DriveData drive, DinoData stored) {
        for (EntityType<?> type :
                List.of(stored.getBaseDino(), EntityTypes.DONKEY, EntityTypes.HORSE)) {
            if (drive.speciesHundredths(type) >= CLONE_HUNDREDTHS) {
                return type;
            }
        }
        return stored.getBaseDino();
    }

    private static boolean isSamePick(DinoData genome, DinoData other) {
        return genome.getBaseDino() == other.getBaseDino()
                && genome.genderChoice() == other.genderChoice();
    }

    private static int slots(DriveData drive, EntityType<?> base) {
        return STARTING_SLOTS + drive.cloneCount(base) / CLONES_PER_SLOT;
    }

    private static int editsBesideGender(DinoData genome) {
        int edits = genome.lookChoices().specialGenes().size();
        for (Map.Entry<Genes.Gene, Double> value : genome.getAdvancedGenes().entrySet()) {
            if (value.getKey().kind() == GeneKind.NUMBER && value.getValue() != 0) {
                edits++;
            }
        }
        edits += genome.layerColours().isEmpty() ? 0 : 1;
        edits += genome.lookChoices().hornSet().isPresent() ? 1 : 0;
        edits += genome.lookChoices().yellowTips().isPresent() ? 1 : 0;
        edits += genome.lookChoices().phenotype().pigment().isPresent() ? 1 : 0;
        return edits + (genome.lookChoices().hornColour().isPresent() ? 1 : 0);
    }

    private static boolean isDinosaur(@Nullable EntityType<?> type) {
        return type == EntityTypes.HORSE || type == EntityTypes.DONKEY;
    }

    private static DNAData dna(EntityType<?> type, @Nullable String variant, int hundredths) {
        DNAData dna = new DNAData();
        dna.setEntityType(type);
        dna.setVariant(variant);
        dna.setDnaPercentage((double) hundredths / FULL);
        return dna;
    }

    /** A genome as the Sequencer's sync, its save and the test tube carry it. */
    private static DinoData synced(DinoData genome) {
        var tag = DinoData.CODEC.encodeStart(NbtOps.INSTANCE, genome).getOrThrow();
        return DinoData.CODEC.parse(NbtOps.INSTANCE, tag).getOrThrow();
    }

    /** The genome and the drive of a Sequencer, changed as {@code SequencerBlockEntity} does. */
    private static final class Server {
        private DinoData genome = EditModel.cleanGenome(EntityTypes.HORSE);
        private @Nullable DriveData drive;

        /** What the rule says of the stored pick: clicked, and allowed by its own drive since. */
        private boolean sureByTheRule;

        /** {@code SequencerBlockEntity#applyEdit}; returns the verdict that the answer carries. */
        private EditVerdict applyEdit(DinoData wish) {
            DriveData inSlot = this.drive;
            if (inSlot == null) {
                return EditVerdict.NO_DRIVE;
            }
            EditVerdict verdict = check(wish, inSlot);
            boolean keepsSure =
                    this.sureByTheRule
                            && isOfDrive(this.genome, inSlot)
                            && isSamePick(this.genome, wish);
            if (verdict == EditVerdict.OK) {
                this.genome = EditRules.storedGenome(wish, context(inSlot), this.genome);
                // A screen sends the flag only for a click (Screen#send).
                this.sureByTheRule =
                        (keepsSure || wish.genderSure()) && allowsSure(this.genome, inSlot);
                assertEquals(
                        editsBesideGender(wish),
                        editsBesideGender(this.genome),
                        "the gender pick took the place of another edit");
            }
            assertNotEquals(EditVerdict.GENDER_SURE_BELOW_THRESHOLD, verdict);
            if (verdict == EditVerdict.TOO_MANY_EDITS) {
                int needed = editsBesideGender(wish) + (keepsSure ? 1 : 0);
                assertTrue(
                        needed > slots(inSlot, wish.getBaseDino()),
                        "an edit that takes no slot was refused for the gender");
            }
            return verdict;
        }

        /** The server's check of a genome against the stored one. */
        private EditVerdict check(DinoData wish, DriveData inSlot) {
            return EditRules.check(wish, context(inSlot), this.genome);
        }

        private static EditContext context(DriveData inSlot) {
            return new EditContext(inSlot, GeneTable.current(), GATES, DINOSAUR);
        }

        /** {@code SequencerBlockEntity#setChanged} after a change of the drive slot. */
        private void slotChanged(@Nullable DriveData next) {
            this.drive = next;
            // Another drive leaves the edits of the first one alone.
            if (next != null && isOfDrive(this.genome, next)) {
                this.genome = EditRules.withoutLostSure(this.genome, next, GATES);
                this.sureByTheRule &= allowsSure(this.genome, next);
            }
        }
    }

    /** An edit packet on its way to the server, with the number that its answer carries. */
    private record Sent(DinoData wish, int number) {}

    /** A packet from the server to one player; the player takes them in the order they went out. */
    private sealed interface FromServer permits GenomeSync, NumberedAnswer {}

    /** The Sequencer's genome, which the server syncs after each edit packet and slot change. */
    private record GenomeSync(DinoData genome) implements FromServer {}

    /** The answer to one edit packet: it goes to the sender before the genome sync. */
    private record NumberedAnswer(int number, EditVerdict verdict) implements FromServer {}

    /** One player's Edit page: its candidate, what the client knows and the packets on the way. */
    private static final class Screen {
        private final Deque<FromServer> fromServer = new ArrayDeque<>();
        private final Deque<DriveData> drivesOnTheWay = new ArrayDeque<>();
        private final Deque<Sent> wishesOnTheWay = new ArrayDeque<>();

        /** True while a click on the gender control holds the candidate, set by that click. */
        private boolean genderClick;

        /** True while the release of such a click waits for the end of an Apply's wait. */
        private boolean clickWaits;

        /** The candidate that the player's last control made. */
        private @Nullable DinoData attempted;

        private DinoData clientGenome;
        private DriveData clientDrive;
        private DriveData shownDrive = DriveData.EMPTY;
        private ColourTry colourTry;
        private EditCandidate candidate;

        /** The number of the screen's last edit packet. */
        private int sends;

        private Screen(Server server) {
            open(server);
        }

        /** Opens the screen: a new page on what the server holds now. A packet sent still goes. */
        private void open(Server server) {
            this.fromServer.clear();
            this.drivesOnTheWay.clear();
            this.clientGenome = synced(server.genome);
            this.clientDrive = server.drive == null ? DriveData.EMPTY : server.drive;
            this.shownDrive = DriveData.EMPTY;
            this.colourTry = new ColourTry();
            this.clickWaits = false;
            this.candidate =
                    new EditCandidate(
                            this::model,
                            this.colourTry.sending(this::send),
                            this::refused,
                            (stored, picks) -> AnimalPicker.baseOf(pool(), stored, null),
                            ignored -> {});
            this.candidate.pageShown(GATES);
            tick();
        }

        private void refused(EditVerdict verdict) {
            DinoData tried = this.attempted;
            if (verdict == EditVerdict.TOO_MANY_EDITS && tried != null) {
                int needed = editsBesideGender(tried) + (tried.genderSure() ? 1 : 0);
                assertTrue(
                        needed > slots(this.shownDrive, tried.getBaseDino()),
                        "the screen refused an edit that takes no slot");
            }
        }

        private int send(DinoData wish, int viewVersion) {
            assertTrue(
                    this.genderClick || this.clickWaits || !wish.genderSure(),
                    "an edit with no click asks for sure");
            this.clickWaits = false;
            this.sends++;
            this.wishesOnTheWay.add(new Sent(wish, this.sends));
            return this.sends;
        }

        /** Takes one packet from the server, as the client's handlers do. */
        private void receive(FromServer packet) {
            if (packet instanceof GenomeSync sync) {
                this.clientGenome = sync.genome();
            } else if (packet instanceof NumberedAnswer answer) {
                // EditPage#acceptEditAnswer: the try reads the genome that the client holds now.
                this.colourTry.answered(answer.number(), answer.verdict(), this.clientGenome);
            }
        }

        /** {@code EditPage#refresh}, which runs in each tick of the screen. */
        private void tick() {
            boolean driveChanged = this.clientDrive != this.shownDrive;
            this.shownDrive = this.clientDrive;
            this.colourTry.follow(this.clientGenome);
            boolean followed = this.candidate.follow(this.clientGenome, GATES);
            if (!followed && (driveChanged || !this.candidate.hasModel())) {
                this.candidate.rebuild(GATES);
            }
        }

        private EditModel model(DinoData genome) {
            return EditModel.of(
                    genome,
                    new EditModel.Sources(
                            this.shownDrive,
                            GeneTable.current(),
                            GATES,
                            RiskCoefficients.DEFAULTS,
                            isDinosaur(genome.getBaseDino())
                                    ? DINOSAUR
                                    : BaseSpecies.NOT_A_DINOSAUR,
                            ignored -> DIM));
        }

        private AnimalPicker.Pool pool() {
            return new AnimalPicker.Pool(
                    this.shownDrive,
                    GeneTable.current(),
                    SureGenderRandomEditsTest::isDinosaur,
                    GATES,
                    ignored -> DIM);
        }

        private void release(Object control) {
            // The donor rows take a donor at 0 % out on the release, with its swatch colours.
            DinoData kept = this.candidate.model().withoutEmptyDonors();
            if (!kept.equals(this.candidate.model().candidate())) {
                this.candidate.change(control, kept);
            }
            boolean waits = this.candidate.waitsForApply();
            this.candidate.release(control);
            // A refused release went back, so the candidate has no sure pick of this click then.
            boolean isSure = this.candidate.model().candidate().genderSure();
            this.clickWaits |= waits && this.genderClick && isSure;
        }

        private boolean hasNothingOnTheWay() {
            return this.fromServer.isEmpty()
                    && this.drivesOnTheWay.isEmpty()
                    && this.wishesOnTheWay.isEmpty();
        }
    }

    /** One seeded sequence of steps on one Sequencer with one or two players. */
    private static final class Sequence {
        private final int seed;
        private final Random random;
        private final Server server = new Server();
        private final List<Screen> screens = new ArrayList<>();

        /** The drives outside the Sequencer. */
        private final List<DriveData> shelf = new ArrayList<>();

        private final List<String> log = new ArrayList<>();
        private int sureSteps;
        private int unsureAtEightySteps;
        private int makeSureClicks;
        private int otherDriveSteps;
        private int otherBaseSteps;
        private int conditionSteps;

        private Sequence(int seed) {
            this.seed = seed;
            this.random = new Random(seed);
            this.shelf.add(newDrive());
            this.shelf.add(newDrive());
            this.server.slotChanged(newDrive());
            this.screens.add(new Screen(this.server));
            if (chance(4)) {
                this.screens.add(new Screen(this.server));
            }
        }

        private void play() {
            for (int step = 0; step < STEPS; step++) {
                this.log.add(step());
                for (Screen screen : this.screens) {
                    screen.tick();
                }
                check();
            }
        }

        private void check() {
            DinoData stored = this.server.genome;
            DriveData drive = this.server.drive;
            boolean sure = this.server.sureByTheRule;
            assertEquals(sure, stored.genderSure(), () -> "the stored pick, " + this);
            assertEquals(sure, synced(stored).genderSure(), () -> "the saved pick, " + this);
            boolean ofAnotherDrive = drive != null && !isOfDrive(stored, drive);
            this.otherDriveSteps += ofAnotherDrive ? 1 : 0;
            // What the drive in the slot has: the stored edits, or none of another drive's.
            DinoData own = ofAnotherDrive ? EditModel.cleanGenome(baseOn(drive, stored)) : stored;
            this.conditionSteps += own.lookChoices().phenotype().pigment().isPresent() ? 1 : 0;
            this.otherBaseSteps += own.getBaseDino() == stored.getBaseDino() ? 0 : 1;
            if (drive != null && !ofAnotherDrive) {
                this.sureSteps += sure ? 1 : 0;
                boolean unsureAtEighty =
                        !sure
                                && stored.genderChoice() != GenderChoice.RANDOM
                                && drive.speciesHundredths(stored.getBaseDino()) >= SURE_HUNDREDTHS;
                this.unsureAtEightySteps += unsureAtEighty ? 1 : 0;
            }
            // The first genome names no drive, so its base stays also without the DNA for it.
            boolean canMake =
                    drive != null
                            && (stored.sourceDrive().isPresent()
                                    || drive.speciesHundredths(own.getBaseDino())
                                            >= CLONE_HUNDREDTHS);
            if (canMake) {
                // The drive of the edits allows them, and another drive starts clean.
                assertEquals(
                        EditVerdict.OK,
                        this.server.check(own, drive),
                        () -> "the drive refuses what the page starts from, " + this);
            }
            // With no drive in the slot the page keeps the edits in view, but the Phenotype gene is
            // closed, so it shows no pick of it, as with a skin set.
            DinoData inView = drive == null ? ChoiceList.phenotype(own, Phenotype.NONE) : own;
            for (Screen screen : this.screens) {
                EditModel shown = screen.candidate.model();
                checkTheScreensPick(shown, screen.shownDrive);
                if (screen.hasNothingOnTheWay()) {
                    // The page's form leaves out gene values of 0, which are no edits.
                    assertEquals(
                            EditForm.of(synced(inView), GATES),
                            shown.candidate(),
                            () -> "the screen against the Sequencer, " + this);
                    assertEquals(
                            sure && !ofAnotherDrive,
                            shown.isGenderSure(),
                            () -> "the screen's pick, " + this);
                    assertEquals(
                            inView.editCount(),
                            shown.editsUsed(),
                            () -> "the screen's count, " + this);
                }
            }
        }

        /** The sure mark and the "Make sure" button of a screen follow the rule. */
        private void checkTheScreensPick(EditModel shown, DriveData drive) {
            DinoData genome = shown.candidate();
            boolean allowed = allowsSure(genome, drive);
            boolean noDrive = drive.equals(DriveData.EMPTY);
            assertEquals(
                    genome.genderSure() && (noDrive || allowed),
                    shown.isGenderSure(),
                    () -> "the pick on the screen, " + this);
            assertEquals(
                    allowed && !genome.genderSure(),
                    GeneControl.canMakeSure(shown),
                    () -> "the Make sure button, " + this);
        }

        private String step() {
            int roll = this.random.nextInt(100);
            if (roll < 30) {
                return deliver();
            }
            return roll < 45 ? changeTheDrive() : use(any(this.screens));
        }

        /** Some of the packets of one player arrive, in the order of their own kind. */
        private String deliver() {
            Screen screen = any(this.screens);
            boolean all = chance(4);
            int kind = this.random.nextInt(3);
            if (all || kind == 0) {
                int most = all ? Integer.MAX_VALUE : 1;
                for (int i = 0; i < most && !screen.wishesOnTheWay.isEmpty(); i++) {
                    Sent sent = screen.wishesOnTheWay.remove();
                    EditVerdict verdict = this.server.applyEdit(sent.wish());
                    screen.fromServer.add(new NumberedAnswer(sent.number(), verdict));
                    syncGenome();
                }
            }
            if (!screen.fromServer.isEmpty() && (all || kind == 1)) {
                int most = all ? Integer.MAX_VALUE : 1;
                for (int i = 0; i < most && !screen.fromServer.isEmpty(); i++) {
                    screen.receive(screen.fromServer.remove());
                }
                screen.tick();
            }
            if (!screen.drivesOnTheWay.isEmpty() && (all || kind == 2)) {
                screen.clientDrive =
                        all ? screen.drivesOnTheWay.getLast() : screen.drivesOnTheWay.getFirst();
                removeUpTo(screen.drivesOnTheWay, all);
                screen.tick();
            }
            return "packets";
        }

        private static void removeUpTo(Deque<?> queue, boolean all) {
            if (all) {
                queue.clear();
            } else {
                queue.remove();
            }
        }

        /** The server syncs the genome after an accepted and after a refused edit. */
        private void syncGenome() {
            for (Screen screen : this.screens) {
                screen.fromServer.add(new GenomeSync(synced(this.server.genome)));
            }
        }

        private void putInSlot(@Nullable DriveData next) {
            this.server.slotChanged(next);
            for (Screen screen : this.screens) {
                screen.drivesOnTheWay.add(next == null ? DriveData.EMPTY : next);
            }
            syncGenome();
        }

        private String changeTheDrive() {
            DriveData drive = this.server.drive;
            if (drive == null || chance(6)) {
                DriveData next = this.shelf.remove(this.random.nextInt(this.shelf.size()));
                this.shelf.add(drive == null ? newDrive() : drive);
                // Another Sequencer or the world's hatch ledger changed the drive meanwhile.
                putInSlot(chance(3) ? hatched(sampled(next)) : next);
                return "another drive";
            }
            switch (this.random.nextInt(5)) {
                case 0 -> {
                    this.shelf.add(drive);
                    putInSlot(null);
                    return "drive out";
                }
                case 1 -> {
                    putInSlot(hatched(drive));
                    return "hatch";
                }
                default -> {
                    putInSlot(sampled(drive));
                    return "sample";
                }
            }
        }

        private DriveData sampled(DriveData drive) {
            return drive.withSample(dna(EntityTypes.HORSE, null, 1 + this.random.nextInt(600)));
        }

        private DriveData hatched(DriveData drive) {
            DriveData changed = drive;
            for (int i = this.random.nextInt(CLONES_PER_SLOT); i >= 0; i--) {
                changed =
                        chance(4)
                                ? changed.withFailedEgg(EntityTypes.HORSE)
                                : changed.withHatch(EntityTypes.HORSE);
            }
            return changed;
        }

        /** A new drive. One in five can make only one of the two dinosaurs. */
        private DriveData newDrive() {
            int only = this.random.nextInt(10);
            int first = only == 0 ? TOO_LITTLE_DNA : baseDna();
            int second = only == 1 ? TOO_LITTLE_DNA : baseDna();
            DriveData drive =
                    DriveData.EMPTY
                            .withId(new UUID(this.random.nextLong(), this.random.nextLong()))
                            .withSample(dna(EntityTypes.HORSE, null, first))
                            .withSample(dna(EntityTypes.DONKEY, null, second))
                            .withSample(dna(EntityTypes.WOLF, null, FULL))
                            .withSample(dna(EntityTypes.PARROT, "blue", FULL / 2))
                            .withSample(dna(EntityTypes.PARROT, "green", FULL / 2))
                            .withSample(dna(EntityTypes.TURTLE, null, chance(4) ? FULL / 2 : FULL))
                            .withUnlockedPigment(EntityTypes.HORSE, PigmentCondition.ALBINO)
                            .withUnlockedPigment(EntityTypes.HORSE, PigmentCondition.PIEBALD);
            if (!chance(4)) {
                return drive;
            }
            DNAData fish = dna(EntityTypes.TROPICAL_FISH, null, FULL);
            fish.setAllVariants(DriveData.GENE_COLOURS.stream().map(DyeColor::getName).toList());
            return drive.withSample(fish);
        }

        private int baseDna() {
            return BASE_DNA[this.random.nextInt(BASE_DNA.length)];
        }

        /** One player does one thing on the Edit tab. */
        private String use(Screen screen) {
            if (chance(30)) {
                screen.candidate.pageHidden();
                screen.candidate.pageShown(GATES);
                return "another tab and back";
            }
            if (chance(30)) {
                // SequencerScreen#onClose
                screen.candidate.sendWaiting();
                screen.open(this.server);
                return "reopen";
            }
            EditModel model = screen.candidate.model();
            if (chance(12)) {
                return applyColours(screen, model);
            }
            DinoData next = change(screen, model);
            if (next.equals(model.candidate())) {
                screen.genderClick = false;
                return "nothing";
            }
            Object control = new Object();
            screen.attempted = next;
            screen.candidate.change(control, next);
            String during = "";
            if (chance(5)) {
                during = " held during " + (chance(2) ? deliver() : changeTheDrive());
                screen.tick();
                if (chance(3)) {
                    screen.candidate.discard(control);
                    screen.genderClick = false;
                    return "dropped" + during;
                }
            }
            screen.release(control);
            screen.genderClick = false;
            return "edits beside gender "
                    + editsBesideGender(model.candidate())
                    + " to "
                    + editsBesideGender(next)
                    + ", "
                    + next.genderChoice()
                    + during;
        }

        /** What one control of the page makes of the candidate. */
        private DinoData change(Screen screen, EditModel model) {
            DinoData genome = model.candidate();
            return switch (this.random.nextInt(10)) {
                case 0, 1 -> {
                    screen.genderClick = true;
                    yield clickedGender(model);
                }
                case 2, 3, 4, 5 -> {
                    Genes.Gene gene = Genes.byName(any(NUMBER_GENES));
                    int range = GeneControl.range(model, gene);
                    int value = chance(4) ? 0 : this.random.nextInt(2 * range + 1) - range;
                    yield GeneControl.number(genome, gene, value);
                }
                case 6 -> EditModel.withBaseShare(genome, this.random.nextInt(101), GATES);
                case 7 -> {
                    List<DinoData.EntityInfo> donors = donorsOf(genome);
                    int share = chance(3) ? 0 : this.random.nextInt(51);
                    yield donors.isEmpty()
                            ? genome
                            : EditModel.withDonorShare(genome, any(donors), share, GATES);
                }
                case 8 -> picked(screen, model);
                default -> {
                    if (model.isLookOpen(LookChoice.PHENOTYPE) && chance(2)) {
                        yield PigmentPicks.pick(model, any(PIGMENT_PICKS).orElse(null));
                    }
                    LookChoice look = any(SLOT_LOOKS);
                    yield ChoiceList.pick(model, look, any(EditRules.lookEntries(look, DINOSAUR)));
                }
            };
        }

        /** "Make sure" when it shows, half of the time, else a click on the gender chip. */
        private DinoData clickedGender(EditModel model) {
            if (!model.isGeneOpen(Genes.byName("gender"))) {
                return model.candidate();
            }
            if (GeneControl.canMakeSure(model) && chance(2)) {
                this.makeSureClicks++;
                return GeneControl.sure(model);
            }
            return GeneControl.gender(model, any(GeneControl.genders(model)));
        }

        /** A donor added or swapped, or now and then another base. */
        private DinoData picked(Screen screen, EditModel model) {
            DinoData genome = model.candidate();
            List<DinoData.EntityInfo> donors = donorsOf(genome);
            AnimalPicker.Target target;
            if (chance(8)) {
                target = new AnimalPicker.ForBase(genome.getBaseDino());
            } else if (!donors.isEmpty() && (chance(2) || !model.hasOpenRow())) {
                target = new AnimalPicker.ForSwap(any(donors));
            } else if (model.hasOpenRow()) {
                target = new AnimalPicker.ForNewDonor();
            } else {
                return genome;
            }
            List<AnimalPicker.Choice> choices =
                    AnimalPicker.choices(target, genome, screen.pool()).stream()
                            .filter(choice -> choice.state() == AnimalPicker.State.PICKABLE)
                            .filter(choice -> !choice.needsDna())
                            .toList();
            return choices.isEmpty()
                    ? genome
                    : AnimalPicker.pick(target, genome, any(choices), GATES);
        }

        /** A swatch of a donor, a free colour where the drive allows one, or no colour; Apply. */
        private String applyColours(Screen screen, EditModel model) {
            DinoData genome = model.candidate();
            List<LayerColour> colours = new ArrayList<>();
            for (DinoData.EntityInfo donor : donorsOf(genome)) {
                GeneData data = GeneTable.current().of(donor.type());
                for (int rgb : EditRules.donorSwatchColours(data, donor.variant())) {
                    colours.add(LayerColour.of(rgb));
                }
            }
            if (EditRules.canColourFreely(screen.shownDrive, model.baseDnaPercent(), GATES)) {
                colours.add(LayerColour.of(this.random.nextInt(LayerColour.MAX_RGB)));
            }
            List<VariantLayer> layers = EditRules.donorSwatchLayers(genome, DINOSAUR);
            boolean none = chance(3) || colours.isEmpty() || layers.isEmpty();
            Map<VariantLayer, LayerColour> tried =
                    none
                            ? Map.of()
                            : ColourRules.withLayer(
                                    screen.colourTry.colours(genome), any(layers), any(colours));
            screen.colourTry.set(screen.candidate.withoutLocked(tried), genome);
            EditModel shown = screen.model(screen.colourTry.applyTo(genome));
            ColourRules.apply(screen.candidate, screen.colourTry, new PresetSave(), shown);
            return none ? "no colours" : "colours";
        }

        private static List<DinoData.EntityInfo> donorsOf(DinoData genome) {
            return List.copyOf(genome.getEntityPercentages().keySet());
        }

        /** True once in {@code of} times on average. */
        private boolean chance(int of) {
            return this.random.nextInt(of) == 0;
        }

        private <T> T any(List<T> list) {
            return list.get(this.random.nextInt(list.size()));
        }

        @Override
        public String toString() {
            return "seed " + this.seed + " after " + this.log;
        }
    }
}
