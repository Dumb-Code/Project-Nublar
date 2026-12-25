package net.dumbcode.projectnublar.gametest.gene;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.dumbcode.projectnublar.api.dinosaur.BaseSpecies;
import net.dumbcode.projectnublar.api.dinosaur.DNAData;
import net.dumbcode.projectnublar.api.dinosaur.DefaultBase;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.DriveData;
import net.dumbcode.projectnublar.api.dinosaur.EditRules;
import net.dumbcode.projectnublar.api.dinosaur.EditVerdict;
import net.dumbcode.projectnublar.api.dinosaur.Gender;
import net.dumbcode.projectnublar.api.dinosaur.GenderChoice;
import net.dumbcode.projectnublar.api.dinosaur.HatchLedger;
import net.dumbcode.projectnublar.api.dinosaur.LayerColour;
import net.dumbcode.projectnublar.api.dinosaur.LayerPicks;
import net.dumbcode.projectnublar.api.dinosaur.LookChoices;
import net.dumbcode.projectnublar.api.dinosaur.Phenotype;
import net.dumbcode.projectnublar.api.dinosaur.SkinSets;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesLayers;
import net.dumbcode.projectnublar.api.dinosaur.VariantLayer;
import net.dumbcode.projectnublar.api.gene.GeneKind;
import net.dumbcode.projectnublar.api.gene.GeneTable;
import net.dumbcode.projectnublar.api.gene.Genes;
import net.dumbcode.projectnublar.block.entity.SequencerBlockEntity;
import net.dumbcode.projectnublar.block.entity.SequencerMachine;
import net.dumbcode.projectnublar.block.entity.SequencerMenu;
import net.dumbcode.projectnublar.config.EditGates;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.data.SpeciesRegistry;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.gametest.GenomeGameTests;
import net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests;
import net.dumbcode.projectnublar.gametest.machine.SequencerGameTests;
import net.dumbcode.projectnublar.item.SyringeItem;
import net.dumbcode.projectnublar.network.c2s.BasePickPayload;
import net.dumbcode.projectnublar.network.c2s.UpdateEditInfoPacket;
import net.dumbcode.projectnublar.platform.Services;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.GeneInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.dumbcode.projectnublar.sequencer.rule.SynthesisBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.ModConfigSpec;
import org.jetbrains.annotations.Nullable;

/**
 * GameTests of the server's check of the edit packet (F1.5 Tasks 10 and 22): a mock server player
 * opens the Sequencer's screen and sends the packet's handler a wish for a Tyrannosaurus, as the
 * loader does on the server thread. The Sequencer's drive holds all the Tyrannosaurus DNA and a
 * known id. Run a test with {@code /test run projectnublar:<name>}, where the name is the method
 * name in lower case:
 *
 * <ul>
 *   <li>{@code aforgededitleavesthegenomeunchanged}
 *   <li>{@code anacceptededitisstoredwiththedrivesid}
 *   <li>{@code apacketwithnoopenmenuisignored}
 *   <li>{@code onlyaclickmakesagenderpicksure}
 *   <li>{@code asuregenderalwayshasaneditslotthroughrandomedits}
 *   <li>{@code arefusededitsyncsthegenomeagain}
 *   <li>{@code aneditedgenomereachesthehatchedanimal}
 *   <li>{@code everycontrolroundtripsthroughtheserver}
 *   <li>{@code arefusededitkeepsthelastacceptedgenome}
 *   <li>{@code thehatchcountopensaneditslot}
 *   <li>{@code aphenotypepickreachesthesavedhatchling}
 *   <li>{@code begingivesanuntouchedsequenceritsfirstdinosaur}
 *   <li>{@code beginrefusesagenomewithnodinosaurbase}
 *   <li>{@code abasepicktakestheselectiononlywhilethegenomehasnone}
 *   <li>{@code beginprintsthegenomeofthedriveintheslot}
 *   <li>{@code beginkeepsavalidlayerpick}
 *   <li>{@code aswatchofthedonorsownvariantisaccepted}
 *   <li>{@code aswatchonlyanothervarianthasisrefused}
 *   <li>{@code aforgedmixbelowthebasefloorisrefused}
 * </ul>
 */
public final class EditCheckGameTests {
    /** The Sequencer's master cell, as the other Sequencer tests place it in the herd arena. */
    private static final BlockPos MASTER = new BlockPos(6, 1, 6);

    private static final double FULL_PERCENT = 100D;
    private static final double WOLF_SHARE = 25D;
    private static final double SPEED_TOLERANCE = 1.0E-4D;

    /**
     * The movement attribute of a Tyrannosaurus hatchling: 0.223473 × √0.6, for 60 % of the ground
     * speed.
     */
    private static final double HATCHLING_SPEED = 0.173_101;

    private static final VariantLayer BASE = VariantLayer.ownSet("base");
    private static final LayerColour GREEN = new LayerColour(0x3A5F2B, 85, 70, 90);
    private static final LayerColour TAN = LayerColour.of(0xC3A175);
    private static final String SORNA = "sorna";
    private static final String NUBLAR = "nublar";

    /** A base share that leaves the mix 10 % short of 100. */
    private static final double SHORT_BASE_SHARE = 90D;

    /** Ticks for the syncs of a change to go out: more than the machine's sync delay. */
    private static final int SYNC_SETTLE_TICKS = 5;

    /** The DNA of a dinosaur below the clone threshold, as a fraction: 30 %. */
    private static final double LOW_DNA = 0.3D;

    private static final String BLACK_WOLF = "minecraft:black";
    private static final String PALE_WOLF = "minecraft:pale";

    /** Ticks for a synthesis run with the rig's chip (10 ticks) to end, with room. */
    private static final int SYNTHESIS_WAIT_TICKS = 40;

    /** The water of the rig, one bucket, in mB. */
    private static final int WATER_MB = 1_000;

    /** The save key of the genome that Begin gave a synthesis run. */
    private static final String RUN_GENOME_KEY = "synthesisGenome";

    /** The drives of the random edits, and the random steps on each of them. */
    private static final int RANDOM_DRIVES = 60;

    private static final int RANDOM_STEPS = 40;

    /** The DNA of a new drive in the random edits: below the gender sure threshold. */
    private static final double UNSURE_DNA = 0.78D;

    /** The most DNA that one sample of the random edits adds. */
    private static final double SAMPLE_DNA = 0.03D;

    /** A number gene edit inside the slider range at the edit threshold, 10 % by default. */
    private static final double SMALL_EDIT = 5D;

    private EditCheckGameTests() {
        throw new AssertionError("No EditCheckGameTests instances");
    }

    /**
     * A wish that the screen cannot make (shares that add up to 90, or a speed edit one past the
     * slider range) is refused: after each refusal the Sequencer's genome equals a copy of the one
     * it had. The drive holds all the DNA of each animal that gives speed, so the speed edit at the
     * end of the range is stored: the refusal was the range's.
     */
    public static void aForgedEditLeavesTheGenomeUnchanged(GameTestHelper helper) {
        Genes.Gene speed = GeneInit.SPEED.get();
        DriveData drive = withAllDonorsOf(rexDrive(UUID.randomUUID()), speed);
        SequencerBlockEntity sequencer = place(helper, drive);
        ServerPlayer player = openScreen(helper, sequencer);
        DinoData before = sequencer.getDinoData().copy();
        int range = fullDnaRange();

        DinoData shortMix = rexWish();
        shortMix.setBasePercentage(SHORT_BASE_SHARE);
        send(player, sequencer, shortMix);
        assertUnchanged(helper, sequencer, before, "a mix that adds up to 90");

        send(player, sequencer, speedEdit(range + 1));
        assertUnchanged(helper, sequencer, before, "a speed edit one past the slider range");

        send(player, sequencer, speedEdit(range));
        helper.assertValueEqual(
                sequencer.getDinoData().getAdvancedGenes().get(speed),
                (double) range,
                "the stored speed edit at the end of the slider range");
        assertGenderGate(helper, sequencer, player);
        helper.succeed();
    }

    /**
     * Below the edit threshold a stored Male stays, on its own drive only, and no other pick is
     * taken but Random.
     */
    private static void assertGenderGate(
            GameTestHelper helper, SequencerBlockEntity sequencer, ServerPlayer player) {
        UUID id =
                DriveData.fromStack(sequencer.getItem(SequencerMachine.SLOT_STORAGE))
                        .id()
                        .orElseThrow();
        DinoData male = rexWish().withGenderChoice(GenderChoice.MALE, false);
        send(player, sequencer, male);
        helper.assertValueEqual(
                sequencer.getDinoData().genderChoice(), GenderChoice.MALE, "Male at full DNA");
        DNAData sample = fullSample(EntityInit.TYRANNOSAURUS_REX.get());
        sample.setDnaPercentage(0.60);
        DriveData partial = DriveData.EMPTY.withSample(sample);
        DinoData first = sequencer.getDinoData();
        insertDrive(sequencer, partial.withId(UUID.randomUUID()));
        send(player, sequencer, male);
        helper.assertTrue(
                sequencer.getDinoData() == first, "another drive took the Male at 60% DNA");
        // The drive of the edit, now with less DNA.
        insertDrive(sequencer, partial.withId(id));
        send(player, sequencer, male);
        helper.assertTrue(sequencer.getDinoData() != first, "Male at 60% DNA was refused");
        helper.assertValueEqual(
                sequencer.getDinoData(), male.withSourceDrive(id), "retaining Male at 60% DNA");
        send(player, sequencer, rexWish());
        DinoData accepted = sequencer.getDinoData().copy();
        helper.assertValueEqual(accepted.genderChoice(), GenderChoice.RANDOM, "Random at 60% DNA");
        send(player, sequencer, rexWish().withGenderChoice(GenderChoice.FEMALE, false));
        assertUnchanged(helper, sequencer, accepted, "a Female pick at 60% DNA");
    }

    /**
     * A wish that the drive allows is stored as the server's own copy, which names the drive in the
     * slot as its source.
     */
    public static void anAcceptedEditIsStoredWithTheDrivesId(GameTestHelper helper) {
        UUID id = UUID.randomUUID();
        SequencerBlockEntity sequencer = place(helper, rexDrive(id));
        ServerPlayer player = openScreen(helper, sequencer);
        DinoData wish = rexWish();

        send(player, sequencer, wish);

        DinoData stored = sequencer.getDinoData();
        helper.assertTrue(stored != wish, "the Sequencer keeps the packet's own genome");
        helper.assertValueEqual(
                stored.getBaseDino(), EntityInit.TYRANNOSAURUS_REX.get(), "the stored base");
        helper.assertValueEqual(stored.getBasePercentage(), FULL_PERCENT, "the stored base share");
        helper.assertValueEqual(stored.sourceDrive(), Optional.of(id), "the stored source drive");
        assertSpeciesFacts(helper);
        helper.succeed();
    }

    /**
     * Compares the two edit check paths with real registered species and the loaded tags. Only the
     * server has the colour units: a client has no palettes, so it leaves those rules to it.
     */
    private static void assertSpeciesFacts(GameTestHelper helper) {
        var projections =
                SpeciesRegistry.syncPayloads().stream()
                        .flatMap(payload -> payload.species().stream())
                        .toList();
        helper.assertTrue(!SpeciesRegistry.records().isEmpty(), "No species loaded");
        for (EntityType<?> type : SpeciesRegistry.records().keySet()) {
            var id = EntityType.getKey(type);
            var projection =
                    projections.stream()
                            .filter(entry -> entry.entityType().equals(id))
                            .findFirst()
                            .orElseThrow();
            BaseSpecies client = BaseSpecies.of(type, projection);
            BaseSpecies server = BaseSpecies.of(type, SpeciesRegistry::get);
            helper.assertValueEqual(client, withoutUnits(server), "Edit facts of " + id);
            helper.assertTrue(client.colourUnits().isEmpty(), "a client has units of " + id);
            for (Gender sex : Gender.values()) {
                helper.assertFalse(
                        server.colourUnits().getOrDefault(sex, List.of()).isEmpty(),
                        "the server has no units of a " + sex + " " + id);
            }
        }
    }

    private static BaseSpecies withoutUnits(BaseSpecies species) {
        return new BaseSpecies(
                species.dinosaur(),
                species.noDonorJump(),
                species.hornLists(),
                species.variants(),
                species.colourLayers(),
                species.lookLists(),
                species.detailLayers(),
                Map.of(),
                List.of(),
                species.sets(),
                species.rows());
    }

    /** A player who has no Sequencer screen open changes nothing with the packet. */
    public static void aPacketWithNoOpenMenuIsIgnored(GameTestHelper helper) {
        SequencerBlockEntity sequencer = place(helper, rexDrive(UUID.randomUUID()));
        ServerPlayer player = playerAt(helper, sequencer);
        DinoData before = sequencer.getDinoData();

        send(player, sequencer, rexWish());

        helper.assertTrue(
                sequencer.getDinoData() == before,
                "a packet with no open menu changed the genome to " + sequencer.getDinoData());
        helper.succeed();
    }

    /**
     * Only the player's click makes a pick sure (D906), which is the sure flag of a wish: a Male
     * without it is not sure at 100 % DNA. The next edit, which carries no click, keeps the sure
     * Male, and a Random with the flag is not sure.
     */
    public static void onlyAClickMakesAGenderPickSure(GameTestHelper helper) {
        SequencerBlockEntity sequencer = place(helper, rexDrive(UUID.randomUUID()));
        ServerPlayer player = openScreen(helper, sequencer);

        send(player, sequencer, rexWish().withGenderChoice(GenderChoice.MALE, false));
        assertPick(helper, sequencer, GenderChoice.MALE, false, "a Male with no click");
        send(player, sequencer, rexWish().withGenderChoice(GenderChoice.MALE, true));
        assertPick(helper, sequencer, GenderChoice.MALE, true, "the clicked Male");
        send(player, sequencer, rexWish().withGenderChoice(GenderChoice.MALE, false));
        assertPick(helper, sequencer, GenderChoice.MALE, true, "the Male after the next edit");
        send(player, sequencer, rexWish().withGenderChoice(GenderChoice.RANDOM, true));
        assertPick(helper, sequencer, GenderChoice.RANDOM, false, "Random");
        helper.succeed();
    }

    private static void assertPick(
            GameTestHelper helper,
            SequencerBlockEntity sequencer,
            GenderChoice choice,
            boolean sure,
            String what) {
        DinoData stored = sequencer.getDinoData();
        helper.assertValueEqual(stored.genderChoice(), choice, what + ", the choice");
        helper.assertValueEqual(stored.genderSure(), sure, what + ", sure");
    }

    /**
     * A stored gender pick is sure only after a click, and only while the drive has the DNA for it
     * and an edit slot that no other edit uses (D576, D906; F1.4d, the tester's "it is changed to
     * sure"), whatever comes: seeded random wishes through the packet's handler, with clicks and
     * more edits than slots, samples that take the drive in the slot past the threshold, hatches of
     * the stored genome, the drive out and in again, and a poor drive in between, which has none of
     * the edits and leaves them alone. No wish is refused for a pick that is not sure. Each drive
     * starts below the threshold with a Male beside two edits, which fill its slots.
     */
    public static void aSureGenderAlwaysHasAnEditSlotThroughRandomEdits(GameTestHelper helper) {
        RandomSource random = RandomSource.create(RANDOM_DRIVES);
        SequencerBlockEntity sequencer = place(helper, drivePartWay());
        int sure = 0;
        int unsureAtThreshold = 0;
        for (int i = 0; i < RANDOM_DRIVES; i++) {
            insertDrive(sequencer, drivePartWay());
            ServerPlayer player = openScreen(helper, sequencer);
            send(player, sequencer, fullWish());
            if (random.nextBoolean()) {
                // The tester's step: past the threshold with both slots in use.
                addSample(sequencer, SAMPLE_DNA);
            }
            for (int step = 0; step < RANDOM_STEPS; step++) {
                Step done = randomStep(helper, sequencer, player, random);
                DinoData stored = sequencer.getDinoData();
                boolean accepted = done.wish() != null && stored != done.before();
                if (done.wish() != null && !accepted) {
                    assertRefusedForSlotsOnly(helper, sequencer, done);
                }
                assertSureByTheRule(
                        helper, sequencer, done.before(), accepted && done.wish().genderSure());
                sure += stored.genderSure() ? 1 : 0;
                boolean unsure = !stored.genderSure() && isMaleOrFemale(stored);
                unsureAtThreshold += unsure && isAtSureThreshold(sequencer) ? 1 : 0;
            }
            player.closeContainer();
        }
        helper.assertTrue(sure > RANDOM_DRIVES, "only " + sure + " steps had a sure pick");
        helper.assertTrue(
                unsureAtThreshold > RANDOM_DRIVES,
                "only " + unsureAtThreshold + " steps had an unsure pick at the threshold");
        helper.succeed();
    }

    /**
     * A random step.
     *
     * @param before the stored genome before the last change of the step
     * @param wish the wish of a player's edit, or null for another step
     */
    private record Step(DinoData before, @Nullable DinoData wish) {}

    /** One random thing that a player, a run, a hatch or a hopper does to the Sequencer. */
    private static Step randomStep(
            GameTestHelper helper,
            SequencerBlockEntity sequencer,
            ServerPlayer player,
            RandomSource random) {
        int slot = SequencerMachine.SLOT_STORAGE;
        DinoData before = sequencer.getDinoData();
        switch (random.nextInt(17)) {
            case 0, 1, 2 -> addSample(sequencer, SAMPLE_DNA * random.nextDouble());
            case 3 -> {
                HatchLedger.recordHatch(helper.getLevel(), sequencer.getDinoData());
                sequencer.setChanged();
            }
            case 4 -> {
                ItemStack drive = sequencer.removeItem(slot, 1);
                HatchLedger.recordHatch(helper.getLevel(), sequencer.getDinoData());
                sequencer.setItem(slot, drive);
            }
            case 5 -> {
                // The edits belong to their drive: a poor one has none and takes nothing from them.
                ItemStack drive = sequencer.removeItem(slot, 1);
                DriveData poor = drivePartWay();
                insertDrive(sequencer, poor);
                helper.assertTrue(
                        sequencer.getDinoData() == before, "a poor drive changed the stored edits");
                helper.assertFalse(
                        EditRules.ownEdits(before, poor).genderSure(),
                        "a sure pick on a poor drive");
                sequencer.setItem(slot, drive);
            }
            default -> {
                DinoData wish = randomWish(before, random);
                send(player, sequencer, wish);
                return new Step(before, wish);
            }
        }
        return new Step(before, null);
    }

    /** Adds DNA as the end of a run does: the drive in the slot changes in place. */
    private static void addSample(SequencerBlockEntity sequencer, double fraction) {
        ItemStack drive = sequencer.getItem(SequencerMachine.SLOT_STORAGE);
        DriveData.fromStack(drive)
                .withSample(sample(EntityInit.TYRANNOSAURUS_REX.get(), fraction))
                .saveTo(drive);
        sequencer.setChanged();
    }

    /** A Male beside two edits, which fill the slots of a new drive. */
    private static DinoData fullWish() {
        DinoData wish = rexWish().withGenderChoice(GenderChoice.MALE, false);
        wish.setGeneValue(GeneInit.SPEED.get(), SMALL_EDIT);
        wish.setGeneValue(GeneInit.IMMUNITY.get(), SMALL_EDIT);
        return wish;
    }

    /**
     * The stored genome with one or two random changes: an edit more or less, or a gender with or
     * without the player's click. As from the screen, the wish has no sure flag of its own.
     */
    private static DinoData randomWish(DinoData stored, RandomSource random) {
        DinoData wish = stored.withGenderChoice(stored.genderChoice(), false);
        List<Genes.Gene> genes = slotGenes();
        int changes = 1 + random.nextInt(2);
        for (int i = 0; i < changes; i++) {
            switch (random.nextInt(4)) {
                case 0 -> {
                    GenderChoice choice =
                            List.of(GenderChoice.MALE, GenderChoice.FEMALE, GenderChoice.RANDOM)
                                    .get(random.nextInt(3));
                    wish = wish.withGenderChoice(choice, random.nextBoolean());
                }
                case 1 -> {
                    boolean coloured = !wish.layerColours().isEmpty();
                    wish = wish.withLayerColours(coloured ? Map.of() : Map.of(BASE, GREEN));
                }
                default -> {
                    Genes.Gene gene = genes.get(random.nextInt(genes.size()));
                    boolean edited = wish.getAdvancedGenes().getOrDefault(gene, 0D) != 0;
                    wish.setGeneValue(gene, edited ? 0 : SMALL_EDIT);
                }
            }
        }
        return wish;
    }

    /**
     * Fails unless the stored pick is sure exactly when the rule says so: it was sure before or the
     * player clicked for it, and the drive has the DNA and a slot that no other edit uses.
     */
    private static void assertSureByTheRule(
            GameTestHelper helper,
            SequencerBlockEntity sequencer,
            DinoData before,
            boolean clicked) {
        DinoData stored = sequencer.getDinoData();
        boolean wasSure = isSureBefore(before, stored);
        int others = editsBesideGender(stored);
        int slots = editSlots(sequencer);
        boolean expected =
                (wasSure || clicked)
                        && isMaleOrFemale(stored)
                        && isAtSureThreshold(sequencer)
                        && others < slots;
        helper.assertValueEqual(
                stored.genderSure(),
                expected,
                stored.genderChoice()
                        + (wasSure ? ", sure before," : clicked ? ", clicked," : "")
                        + " beside "
                        + others
                        + " edits in "
                        + slots
                        + " slots, sure");
    }

    /**
     * Fails when a wish was refused although its edits fit the slots beside the pick that was sure
     * before: a pick that is not sure, and a click, refuse nothing.
     */
    private static void assertRefusedForSlotsOnly(
            GameTestHelper helper, SequencerBlockEntity sequencer, Step refused) {
        int needed = editsBesideGender(refused.wish());
        needed += isSureBefore(refused.before(), refused.wish()) ? 1 : 0;
        int slots = editSlots(sequencer);
        helper.assertTrue(
                needed > slots, "a wish for " + needed + " slots was refused with " + slots);
    }

    private static boolean isSureBefore(DinoData before, DinoData after) {
        return before.genderSure() && before.genderChoice() == after.genderChoice();
    }

    private static boolean isMaleOrFemale(DinoData genome) {
        return genome.genderChoice() != GenderChoice.RANDOM;
    }

    /** The edits beside the gender pick, counted here and not by {@link DinoData#editCount}. */
    private static int editsBesideGender(DinoData genome) {
        int edits = genome.layerColours().isEmpty() ? 0 : 1;
        for (double value : genome.getAdvancedGenes().values()) {
            edits += value == 0 ? 0 : 1;
        }
        return edits;
    }

    private static int editSlots(SequencerBlockEntity sequencer) {
        DriveData drive = DriveData.fromStack(sequencer.getItem(SequencerMachine.SLOT_STORAGE));
        EditGates gates = NublarConfig.editing().gates();
        int clones = drive.cloneCount(EntityInit.TYRANNOSAURUS_REX.get());
        return gates.startingEditSlots() + clones / gates.clonesPerEditSlot();
    }

    private static boolean isAtSureThreshold(SequencerBlockEntity sequencer) {
        DriveData drive = DriveData.fromStack(sequencer.getItem(SequencerMachine.SLOT_STORAGE));
        double percent = drive.speciesHundredths(EntityInit.TYRANNOSAURUS_REX.get()) / FULL_PERCENT;
        return percent >= NublarConfig.editing().gates().genderSureThreshold();
    }

    /** The number genes that the random edits use: more than a drive has slots for at first. */
    private static List<Genes.Gene> slotGenes() {
        return List.of(GeneInit.SPEED.get(), GeneInit.IMMUNITY.get(), GeneInit.SIZE.get());
    }

    /** A new drive with {@link #UNSURE_DNA}, the random edits' genes isolated and every colour. */
    private static DriveData drivePartWay() {
        DriveData drive =
                colouredDrive()
                        .withSample(sample(EntityInit.TYRANNOSAURUS_REX.get(), UNSURE_DNA))
                        .withId(UUID.randomUUID());
        for (Genes.Gene gene : slotGenes()) {
            drive = withAllDonorsOf(drive, gene);
        }
        return drive;
    }

    /**
     * A refused wish sends the Sequencer's genome to the clients again (F1.5 Task 15, fix round 1):
     * the screen that sent it takes the stored genome back. Once the syncs of the set-up have gone
     * out, a refused wish raises {@code syncsSent()}, and the genome stays as it was.
     */
    public static void aRefusedEditSyncsTheGenomeAgain(GameTestHelper helper) {
        SequencerBlockEntity sequencer = place(helper, rexDrive(UUID.randomUUID()));
        ServerPlayer player = openScreen(helper, sequencer);
        DinoData before = sequencer.getDinoData().copy();
        int[] syncsBefore = new int[1];

        helper.startSequence()
                .thenExecuteAfter(
                        SYNC_SETTLE_TICKS,
                        () -> {
                            syncsBefore[0] = sequencer.syncsSent();
                            DinoData shortMix = rexWish();
                            shortMix.setBasePercentage(SHORT_BASE_SHARE);
                            send(player, sequencer, shortMix);
                            assertUnchanged(helper, sequencer, before, "a mix that adds up to 90");
                        })
                .thenExecuteAfter(
                        SYNC_SETTLE_TICKS,
                        () ->
                                helper.assertTrue(
                                        sequencer.syncsSent() > syncsBefore[0],
                                        "a refused wish sent no sync of the genome"))
                .thenSucceed();
    }

    /**
     * A checked three-slot edit reaches the dinosaur-embryo syringe, then the live animal and its
     * movement speed.
     */
    public static void anEditedGenomeReachesTheHatchedAnimal(GameTestHelper helper) {
        SequencerBlockEntity sequencer = GenomeGameTests.rigForSynthesis(helper);
        DinoData wish = threeEdits();
        DriveData drive = driveForEdits(wish);
        insertDrive(sequencer, drive);
        ServerPlayer player = openScreen(helper, sequencer);
        send(player, sequencer, wish);
        assertAccepted(helper, sequencer, drive, wish);
        GenomeGameTests.synthesizeAndHatchRex(
                helper, sequencer, animal -> checkEdits(helper, animal));
    }

    private static void checkEdits(GameTestHelper helper, Dinosaur animal) {
        helper.assertValueEqual(animal.getGrowthStage(), 1, "edited hatchling stage");
        DinoData genome = animal.getDinoData();
        helper.assertTrue(animal.isMale(), "the sure Male choice hatched a female");
        helper.assertValueEqual(genome.layerColour(BASE), GREEN, "the hatchling's base colour");
        helper.assertValueEqual(genome.colourOf(BASE.layer()), GREEN, "the visible base colour");
        var factors = genome.variation().statFactors();
        helper.assertTrue(factors.containsKey(GeneInit.SPEED.get()), "no speed roll at hatch");
        double edit = 1 + speedPercent() / FULL_PERCENT;
        double roll = factors.get(GeneInit.SPEED.get());
        double expected = HATCHLING_SPEED * Math.sqrt(edit * roll);
        double actual = animal.getAttributeBaseValue(Attributes.MOVEMENT_SPEED);
        helper.assertTrue(
                Math.abs(actual - expected) <= SPEED_TOLERANCE,
                "edited movement speed was " + actual + ", expected " + expected);
    }

    /** A donor mix and three edits survive both a chunk save and the update the client reads. */
    public static void everyControlRoundTripsThroughTheServer(GameTestHelper helper) {
        DinoData wish =
                threeEdits()
                        .withLayerColours(Map.of(BASE, GREEN, VariantLayer.ownSet("belly"), TAN));
        wish.addEntity(new DinoData.EntityInfo(EntityTypes.WOLF, null), WOLF_SHARE);
        wish.setBasePercentage(FULL_PERCENT - WOLF_SHARE);
        DriveData drive = driveForEdits(wish).withSample(fullSample(EntityTypes.WOLF));
        SequencerBlockEntity sequencer = place(helper, drive);
        send(openScreen(helper, sequencer), sequencer, wish);
        assertAccepted(helper, sequencer, drive, wish);

        var registries = helper.getLevel().registryAccess();
        CompoundTag saved = sequencer.saveWithFullMetadata(registries);
        BlockEntity loaded =
                BlockEntity.loadStatic(
                        sequencer.getBlockPos(), sequencer.getBlockState(), saved, registries);
        helper.assertTrue(loaded instanceof SequencerBlockEntity, "the save loaded as " + loaded);
        helper.assertValueEqual(
                ((SequencerBlockEntity) loaded).getDinoData(),
                sequencer.getDinoData(),
                "saved genome");
        SequencerBlockEntity client =
                new SequencerBlockEntity(sequencer.getBlockPos(), sequencer.getBlockState());
        MachineFrameworkGameTests.assertUpdateTagRoundTrip(
                helper,
                sequencer,
                client,
                List.of(machine -> ((SequencerBlockEntity) machine).getDinoData()));
        helper.succeed();
    }

    /** A rejected change after a successful edit keeps the entire last accepted genome. */
    public static void aRefusedEditKeepsTheLastAcceptedGenome(GameTestHelper helper) {
        DinoData accepted = threeEdits();
        DriveData drive = driveForEdits(accepted);
        SequencerBlockEntity sequencer = place(helper, drive);
        ServerPlayer player = openScreen(helper, sequencer);
        send(player, sequencer, accepted);
        assertAccepted(helper, sequencer, drive, accepted);
        DinoData before = sequencer.getDinoData().copy();
        DinoData refused = speedEdit(fullDnaRange() + 1);
        send(player, sequencer, refused);
        assertUnchanged(helper, sequencer, before, "an out-of-range replacement");
        helper.succeed();
    }

    /** Only the species hatched enough times gains an extra slot when its drive goes back in. */
    public static void theHatchCountOpensAnEditSlot(GameTestHelper helper) {
        EntityType<?> rex = EntityInit.TYRANNOSAURUS_REX.get();
        EntityType<?> raptor = EntityInit.VELOCIRAPTOR.get();
        var gates = NublarConfig.editing().gates();
        int hatches = gates.clonesPerEditSlot();
        DinoData initial = startingEdits(helper, gates.startingEditSlots());
        DinoData wish = initial.withLayerColours(Map.of(BASE, GREEN));
        DriveData drive = editingDrive(initial).withSample(fullSample(raptor));
        SequencerBlockEntity sequencer = place(helper, drive);
        ServerPlayer player = openScreen(helper, sequencer);
        send(player, sequencer, initial);
        assertAccepted(helper, sequencer, drive, initial);
        DinoData parent = sequencer.getDinoData().copy();
        send(player, sequencer, wish);
        assertUnchanged(helper, sequencer, parent, "an extra edit before the hatches");

        int slot = SequencerMachine.SLOT_STORAGE;
        ItemStack out = sequencer.removeItem(slot, 1);
        for (int i = 0; i < hatches; i++) {
            Dinosaur baby = GenomeGameTests.hatchRexEgg(helper, parent);
            helper.assertValueEqual(baby.getGrowthStage(), 1, "counted hatchling stage");
            baby.discard();
        }
        sequencer.setItem(slot, out);
        DriveData returned = DriveData.fromStack(sequencer.getItem(slot));
        helper.assertValueEqual(returned.cloneCount(rex), hatches, "Tyrannosaurus clones");
        helper.assertValueEqual(returned.cloneCount(raptor), 0, "Velociraptor clones");
        send(player, sequencer, wish);
        assertAccepted(helper, sequencer, drive, wish);

        DinoData other = wish.copy();
        other.setBaseDino(raptor);
        DinoData before = sequencer.getDinoData().copy();
        helper.assertValueEqual(
                sequencer.applyEdit(other, BaseSpecies.of(raptor, SpeciesRegistry::get)),
                EditVerdict.TOO_MANY_EDITS,
                "extra edit of another species");
        assertUnchanged(helper, sequencer, before, "an extra Velociraptor edit");
        helper.succeed();
    }

    /** Fills the starting slots, leaving the colour edit for the slot earned by hatching. */
    private static DinoData startingEdits(GameTestHelper helper, int slots) {
        DinoData wish = slots == 0 ? rexWish() : speedEdit(speedPercent());
        for (Genes.Gene gene : GeneInit.getList()) {
            if (wish.editCount() == slots) {
                break;
            }
            if (gene.kind() == GeneKind.NUMBER
                    && !wish.getAdvancedGenes().containsKey(gene)
                    && !gene.equals(GeneInit.JUMP.get())
                    && !GeneTable.current().donors(gene).isEmpty()) {
                wish.setGeneValue(gene, 1D);
            }
        }
        helper.assertValueEqual(wish.editCount(), slots, "filled starting slots");
        return wish;
    }

    /** D811: the mixed variant, fixed layers and draw order survive a hatch and an entity save. */
    public static void aPhenotypePickReachesTheSavedHatchling(GameTestHelper helper) {
        EntityType<?> rex = EntityInit.TYRANNOSAURUS_REX.get();
        DriveData drive =
                rexDrive(UUID.randomUUID())
                        .withHatch(rex)
                        .withHatch(rex, SORNA)
                        .withHatch(rex, NUBLAR);
        SequencerBlockEntity sequencer = GenomeGameTests.rigForSynthesis(helper);
        insertDrive(sequencer, drive);
        VariantLayer stripes = new VariantLayer(SORNA, "stripes");
        VariantLayer belly = new VariantLayer(NUBLAR, "belly");
        SpeciesData record = SpeciesRegistry.get(rex);
        SpeciesData.Look twoSets =
                record.look()
                        .withVariants(
                                List.of(
                                        new SpeciesData.Variant(SORNA, "forest", SORNA),
                                        new SpeciesData.Variant(NUBLAR, "plains", NUBLAR)));
        BaseSpecies fixture =
                new BaseSpecies(
                        true,
                        true,
                        false,
                        List.of(VariantLayer.OWN_SET, SORNA, NUBLAR),
                        List.of(
                                new BaseSpecies.ColourLayer(new VariantLayer(SORNA, "base"), null),
                                new BaseSpecies.ColourLayer(new VariantLayer(NUBLAR, "base"), null),
                                new BaseSpecies.ColourLayer(stripes, Gender.MALE),
                                new BaseSpecies.ColourLayer(belly, null)),
                        BaseSpecies.LookLists.NONE,
                        List.of(
                                new BaseSpecies.DetailLayer(
                                        new VariantLayer(SORNA, "eyes"), Gender.MALE)),
                        Map.of(),
                        List.of(),
                        SkinSets.of(record.withLook(twoSets)),
                        (set, model, sex) ->
                                List.of(
                                        row("belly", SpeciesLayers.Kind.BELLY),
                                        row("stripes", SpeciesLayers.Kind.PATTERN)));
        LayerPicks picks =
                new LayerPicks(Map.of("base", NUBLAR, "eyes", SORNA), List.of(stripes, belly));
        Phenotype phenotype =
                new Phenotype(Optional.of(SORNA), Optional.empty(), Optional.of(picks));
        LookChoices look =
                new LookChoices(phenotype, Optional.empty(), Optional.empty(), List.of());
        DinoData wish = rexWish().withGenderChoice(GenderChoice.MALE, true).withLookChoices(look);
        helper.assertValueEqual(
                sequencer.applyEdit(wish, fixture), EditVerdict.OK, "mixed Phenotype");
        assertAccepted(helper, sequencer, drive, wish);
        GenomeGameTests.synthesizeAndHatchRex(
                helper,
                sequencer,
                animal -> {
                    helper.assertValueEqual(animal.getGrowthStage(), 1, "saved hatchling stage");
                    helper.assertValueEqual(
                            GenomeGameTests.savedGenome(helper, animal).lookChoices(),
                            look,
                            "saved look");
                });
    }

    /** One colour row of the test species, drawn at its place. */
    private static SpeciesLayers.Layer row(String name, SpeciesLayers.Kind kind) {
        return new SpeciesLayers.Layer(name, kind, 1, null, false, null, List.of());
    }

    /**
     * The lead's bug of 2026-12-13 on the server: a Sequencer that no edit has touched holds Edit
     * data with no base, which its save gives the Pig. The drive holds all the DNA of Brachiosaurus
     * and Tyrannosaurus, and no Edit tab sent a pick: Begin stores a clean genome of the first
     * dinosaur by id, the Brachiosaurus, as an accepted edit, and synthesis prints that genome.
     */
    public static void beginGivesAnUntouchedSequencerItsFirstDinosaur(GameTestHelper helper) {
        EntityType<?> brachiosaurus = EntityInit.BRACHIOSAURUS.get();
        DriveData drive =
                DriveData.EMPTY
                        .withSample(fullSample(EntityInit.TYRANNOSAURUS_REX.get()))
                        .withSample(fullSample(brachiosaurus))
                        .withId(UUID.randomUUID());
        SequencerBlockEntity sequencer = GenomeGameTests.rigForSynthesis(helper);
        sequencer.setItem(SequencerMachine.SLOT_DNA_INPUT, ItemStack.EMPTY);
        insertDrive(sequencer, drive);
        sequencer.setDinoData(untouchedGenome());
        helper.assertFalse(
                DefaultBase.isDinosaur(sequencer.getDinoData().getBaseDino()),
                "the untouched genome has a dinosaur base");
        int output = SequencerMachine.SLOT_SYNTHESIS_OUTPUT;
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(sequencer.canSynth(), "cannot synthesize"))
                .thenExecute(() -> {
                    sequencer.toggleSynth();
                    DinoData clean = DefaultBase.cleanGenome(brachiosaurus);
                    assertAccepted(helper, sequencer, drive, clean);
                })
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                SyringeItem.isDinoEmbryo(sequencer.getItem(output)),
                                "synthesis produced no dinosaur-embryo syringe"))
                .thenExecute(() ->
                        helper.assertValueEqual(
                                DinoData.fromStack(sequencer.getItem(output)),
                                sequencer.getDinoData(),
                                "the printed genome"))
                .thenSucceed();
    }

    /**
     * Begin refuses Edit data with no dinosaur base when the drive gives none at the clone
     * threshold: with no drive, and with a drive whose only dinosaur has 30 % DNA, synthesis stays
     * off and the genome stays. A run of a save from before F1.6, which has no genome of its own,
     * takes the Edit data at its end: with such Edit data and no drive it stops with nothing made
     * and nothing taken.
     */
    public static void beginRefusesAGenomeWithNoDinosaurBase(GameTestHelper helper) {
        EntityType<?> brachiosaurus = EntityInit.BRACHIOSAURUS.get();
        DriveData low =
                DriveData.EMPTY
                        .withSample(sample(brachiosaurus, LOW_DNA))
                        .withId(UUID.randomUUID());
        DriveData full =
                DriveData.EMPTY.withSample(fullSample(brachiosaurus)).withId(UUID.randomUUID());
        SequencerBlockEntity sequencer = GenomeGameTests.rigForSynthesis(helper);
        sequencer.setItem(SequencerMachine.SLOT_DNA_INPUT, ItemStack.EMPTY);
        sequencer.setItem(SequencerMachine.SLOT_STORAGE, ItemStack.EMPTY);
        DinoData untouched = untouchedGenome();
        sequencer.setDinoData(untouched);
        int output = SequencerMachine.SLOT_SYNTHESIS_OUTPUT;
        helper.startSequence()
                .thenWaitUntil(() ->
                        helper.assertValueEqual(
                                sequencer.synthesisBlock(),
                                SynthesisBlock.DRIVE,
                                "the reason with no drive"))
                .thenExecute(() -> assertBeginRefused(helper, sequencer, untouched, "no drive"))
                .thenExecute(() -> {
                    insertDrive(sequencer, low);
                    assertBeginRefused(helper, sequencer, untouched, "a dinosaur at 30 %");
                    insertDrive(sequencer, full);
                    sequencer.toggleSynth();
                    helper.assertTrue(sequencer.isSynthesizing(), "Begin refused all the DNA");
                    dropTheRunGenome(helper, sequencer);
                    sequencer.setDinoData(untouched);
                    sequencer.setItem(SequencerMachine.SLOT_STORAGE, ItemStack.EMPTY);
                })
                .thenExecuteAfter(
                        SYNTHESIS_WAIT_TICKS,
                        () -> {
                            helper.assertTrue(
                                    sequencer.getItem(output).isEmpty(),
                                    "synthesis made " + sequencer.getItem(output));
                            helper.assertTrue(
                                    SyringeItem.isBirdEmbryo(
                                            sequencer.getItem(SequencerMachine.SLOT_EMBRYO_INPUT)),
                                    "the run with no base took the bird Embryo Syringe");
                            helper.assertValueEqual(
                                    sequencer
                                            .sequencerData()
                                            .get(SequencerBlockEntity.DATA_WATER_LEVEL),
                                    WATER_MB,
                                    "water after the run with no base");
                            helper.assertFalse(
                                    sequencer.isSynthesizing(), "the run with no base goes on");
                            helper.assertValueEqual(
                                    sequencer.getDinoData(), untouched, "the genome at the end");
                        })
                .thenSucceed();
    }

    /** Gives the Sequencer its own save again, without the genome of its run. */
    private static void dropTheRunGenome(GameTestHelper helper, SequencerBlockEntity sequencer) {
        RegistryAccess registries = helper.getLevel().registryAccess();
        CompoundTag save = sequencer.saveWithFullMetadata(registries);
        helper.assertTrue(save.contains(RUN_GENOME_KEY), "the save of a run has no genome");
        save.remove(RUN_GENOME_KEY);
        sequencer.loadWithComponents(
                TagValueInput.create(ProblemReporter.DISCARDING, registries, save));
    }

    private static void assertBeginRefused(
            GameTestHelper helper,
            SequencerBlockEntity sequencer,
            DinoData untouched,
            String with) {
        sequencer.toggleSynth();
        helper.assertFalse(sequencer.isSynthesizing(), "Begin started synthesis with " + with);
        helper.assertValueEqual(sequencer.getDinoData(), untouched, "the genome with " + with);
    }

    /**
     * Begin with the Sequence tab's Tyrannosaurus picked ({@link BasePickPayload}) stores and
     * prints a clean Tyrannosaurus. A late pick of the first dinosaur by id, Brachiosaurus, leaves
     * the stored genome as it is.
     */
    public static void aBasePickTakesTheSelectionOnlyWhileTheGenomeHasNone(GameTestHelper helper) {
        EntityType<?> rex = EntityInit.TYRANNOSAURUS_REX.get();
        EntityType<?> brachiosaurus = EntityInit.BRACHIOSAURUS.get();
        DriveData drive =
                DriveData.EMPTY
                        .withSample(fullSample(rex))
                        .withSample(fullSample(brachiosaurus))
                        .withId(UUID.randomUUID());
        SequencerBlockEntity sequencer = GenomeGameTests.rigForSynthesis(helper);
        sequencer.setItem(SequencerMachine.SLOT_DNA_INPUT, ItemStack.EMPTY);
        insertDrive(sequencer, drive);
        sequencer.setDinoData(untouchedGenome());
        ServerPlayer player = openScreen(helper, sequencer);
        BlockPos pos = sequencer.getBlockPos();
        DinoData expected = rexWish().withSourceDrive(drive.id().orElseThrow());
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(sequencer.canSynth(), "cannot synthesize"))
                .thenExecute(() -> {
                    new BasePickPayload(pos, Optional.of(rex), true, sequencer.viewVersion())
                            .handle(player, SpeciesRegistry::get);
                    helper.assertTrue(
                            sequencer.isSynthesizing(), "Begin with a pick did not start");
                    helper.assertValueEqual(sequencer.getDinoData(), expected, "picked genome");
                    int version = sequencer.viewVersion();
                    new BasePickPayload(pos, Optional.of(brachiosaurus), false, version)
                            .handle(player, SpeciesRegistry::get);
                    assertUnchanged(helper, sequencer, expected, "the late pick");
                })
                .thenWaitUntil(() -> assertSyringe(helper, sequencer, expected))
                .thenSucceed();
    }

    /**
     * The clean syringe names the bare drive. Putting the first drive back restores the edits. A
     * Begin that was sent before the swap is refused, though both drives make a Tyrannosaurus: the
     * page showed the edited one.
     */
    public static void beginPrintsTheGenomeOfTheDriveInTheSlot(GameTestHelper helper) {
        SequencerBlockEntity sequencer = GenomeGameTests.rigForSynthesis(helper);
        DinoData wish = speedEdit(speedPercent());
        DriveData drive = driveForEdits(wish);
        insertDrive(sequencer, drive);
        ServerPlayer player = openScreen(helper, sequencer);
        send(player, sequencer, wish);
        assertAccepted(helper, sequencer, drive, wish);
        DinoData stored = sequencer.getDinoData().copy();
        int seen = sequencer.viewVersion();

        int slot = SequencerMachine.SLOT_STORAGE;
        ItemStack first = sequencer.removeItem(slot, 1);
        EntityType<?> rex = EntityInit.TYRANNOSAURUS_REX.get();
        double threshold = NublarConfig.editing().gates().cloneThreshold() / FULL_PERCENT;
        DriveData bare = DriveData.EMPTY.withSample(sample(rex, threshold));
        insertDrive(sequencer, bare);
        assertUnchanged(helper, sequencer, stored, "the drive swap");
        int input = SequencerMachine.SLOT_EMBRYO_INPUT;
        ItemStack nextEmbryo = sequencer.getItem(input).copy();
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(sequencer.canSynth(), "cannot synthesize"))
                .thenExecute(() -> {
                    assertBeginStartsNothing(helper, player, sequencer, Optional.of(rex), seen);
                    helper.assertFalse(
                            DriveData.fromStack(sequencer.getItem(slot)).hasId(),
                            "the bare drive already had an id");
                    pressBegin(helper, player, sequencer);
                    helper.assertTrue(
                            DriveData.fromStack(sequencer.getItem(slot)).hasId(),
                            "Begin left the bare drive without an id");
                })
                .thenWaitUntil(() ->
                        helper.assertFalse(sequencer.isSynthesizing(), "synthesis did not finish"))
                .thenExecute(() -> {
                    DriveData named = DriveData.fromStack(sequencer.getItem(slot));
                    DinoData clean = rexWish().withSourceDrive(named.id().orElseThrow());
                    assertSyringe(helper, sequencer, clean);
                    assertUnchanged(helper, sequencer, stored, "Begin with the bare drive");
                    sequencer.removeItem(SequencerMachine.SLOT_SYNTHESIS_OUTPUT, 1);
                    sequencer.setItem(input, nextEmbryo);
                    sequencer.setItem(slot, first);
                })
                .thenWaitUntil(() -> helper.assertTrue(sequencer.canSynth(), "cannot start again"))
                .thenExecute(() -> pressBegin(helper, player, sequencer))
                .thenWaitUntil(() -> assertSyringe(helper, sequencer, stored))
                .thenSucceed();
    }

    /** The real Tyrannosaurus belly layer needs the species palettes at Begin. */
    public static void beginKeepsAValidLayerPick(GameTestHelper helper) {
        SequencerBlockEntity sequencer = GenomeGameTests.rigForSynthesis(helper);
        DriveData drive = rexDrive(UUID.randomUUID()).withHatch(EntityInit.TYRANNOSAURUS_REX.get());
        insertDrive(sequencer, drive);
        ServerPlayer player = openScreen(helper, sequencer);
        LayerPicks picks = new LayerPicks(Map.of(), List.of(VariantLayer.ownSet("belly")));
        Phenotype phenotype = new Phenotype(Optional.empty(), Optional.empty(), Optional.of(picks));
        LookChoices look =
                new LookChoices(phenotype, Optional.empty(), Optional.empty(), List.of());
        DinoData wish = rexWish().withGenderChoice(GenderChoice.MALE, true).withLookChoices(look);
        send(player, sequencer, wish);
        assertAccepted(helper, sequencer, drive, wish);
        DinoData stored = sequencer.getDinoData().copy();
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(sequencer.canSynth(), "cannot synthesize"))
                .thenExecute(() -> pressBegin(helper, player, sequencer))
                .thenWaitUntil(() -> assertSyringe(helper, sequencer, stored))
                .thenSucceed();
    }

    private static void pressBegin(
            GameTestHelper helper, ServerPlayer player, SequencerBlockEntity sequencer) {
        new BasePickPayload(
                        sequencer.getBlockPos(), Optional.empty(), true, sequencer.viewVersion())
                .handle(player, SpeciesRegistry::get);
        helper.assertTrue(sequencer.isSynthesizing(), "Begin did not start synthesis");
    }

    /**
     * Sends a Begin on a Sequencer that can start a run, and fails when it starts one, takes an
     * ingredient, changes the edits or gives the drive in the slot an id.
     *
     * @param shown the dinosaur that the sender's screen shows
     * @param viewVersion the version of the view that the sender's screen shows
     */
    static void assertBeginStartsNothing(
            GameTestHelper helper,
            ServerPlayer player,
            SequencerBlockEntity sequencer,
            Optional<EntityType<?>> shown,
            int viewVersion) {
        DinoData edits = sequencer.getDinoData().copy();
        int water = sequencer.sequencerData().get(SequencerBlockEntity.DATA_WATER_LEVEL);
        List<ItemStack> before = new ArrayList<>();
        for (int slot = 0; slot < sequencer.getContainerSize(); slot++) {
            before.add(sequencer.getItem(slot).copy());
        }

        new BasePickPayload(sequencer.getBlockPos(), shown, true, viewVersion)
                .handle(player, SpeciesRegistry::get);

        helper.assertFalse(
                sequencer.isSynthesizing(), "Begin started on another view than " + viewVersion);
        assertUnchanged(helper, sequencer, edits, "the refused Begin");
        helper.assertValueEqual(
                sequencer.sequencerData().get(SequencerBlockEntity.DATA_WATER_LEVEL),
                water,
                "the water after the refused Begin");
        for (int slot = 0; slot < before.size(); slot++) {
            helper.assertTrue(
                    ItemStack.matches(before.get(slot), sequencer.getItem(slot)),
                    "the refused Begin changed slot " + slot);
        }
    }

    private static void assertSyringe(
            GameTestHelper helper, SequencerBlockEntity sequencer, DinoData expected) {
        ItemStack output = sequencer.getItem(SequencerMachine.SLOT_SYNTHESIS_OUTPUT);
        helper.assertTrue(SyringeItem.isDinoEmbryo(output), "no dinosaur-embryo syringe");
        helper.assertValueEqual(DinoData.fromStack(output), expected, "the syringe's genome");
    }

    /**
     * With a Black Wolf as the donor and no Colour gene on the drive, the server stores the first
     * colour of the Black Wolf's coat on the base layer (F1.4d A9d).
     */
    public static void aSwatchOfTheDonorsOwnVariantIsAccepted(GameTestHelper helper) {
        DriveData drive = twoWolfDrive(helper);
        SequencerBlockEntity sequencer = place(helper, drive);
        DinoData wish = blackWolfMix(wolfColour(helper, "black"));
        send(openScreen(helper, sequencer), sequencer, wish);
        assertAccepted(helper, sequencer, drive, wish);
        helper.succeed();
    }

    /**
     * The same mix with a colour that only the Pale Wolf has is refused, though the Pale Wolf is on
     * the drive too: the genome keeps the Black Wolf's colour (F1.4d A9d).
     */
    public static void aSwatchOnlyAnotherVariantHasIsRefused(GameTestHelper helper) {
        DriveData drive = twoWolfDrive(helper);
        SequencerBlockEntity sequencer = place(helper, drive);
        ServerPlayer player = openScreen(helper, sequencer);
        DinoData accepted = blackWolfMix(wolfColour(helper, "black"));
        send(player, sequencer, accepted);
        assertAccepted(helper, sequencer, drive, accepted);
        DinoData before = sequencer.getDinoData().copy();
        send(player, sequencer, blackWolfMix(wolfColour(helper, "pale")));
        assertUnchanged(helper, sequencer, before, "a colour of the Pale Wolf");
        helper.succeed();
    }

    /**
     * A forged wish whose base has less than its least share ({@code editing.base_min_share}, D919)
     * is refused with that reason and changes nothing. The two share settings of the server file
     * have their defaults for this test only, so it holds on a server with other values.
     */
    public static void aForgedMixBelowTheBaseFloorIsRefused(GameTestHelper helper) {
        ModConfigSpec.IntValue floor = shareSetting("base_min_share");
        ModConfigSpec.IntValue most = shareSetting("donor_max_share");
        int floorBefore = floor.getAsInt();
        int mostBefore = most.getAsInt();
        try {
            floor.set(EditGates.DEFAULTS.baseMinShare());
            most.set(EditGates.DEFAULTS.donorMaxShare());
            assertBaseFloor(helper, EditGates.DEFAULTS.baseMinShare());
        } finally {
            floor.set(floorBefore);
            most.set(mostBefore);
        }
        helper.succeed();
    }

    private static ModConfigSpec.IntValue shareSetting(String name) {
        return NublarConfig.SERVER_SPEC.getValues().get("editing." + name);
    }

    /**
     * Fails unless two donors are stored with the base at {@code floor} and refused with the base
     * one below it, so only the floor refuses the wish.
     */
    private static void assertBaseFloor(GameTestHelper helper, int floor) {
        DriveData drive =
                rexDrive(UUID.randomUUID())
                        .withSample(fullSample(EntityTypes.WOLF))
                        .withSample(fullSample(EntityTypes.PIG));
        SequencerBlockEntity sequencer = place(helper, drive);
        BaseSpecies rex = BaseSpecies.of(EntityInit.TYRANNOSAURUS_REX.get(), SpeciesRegistry::get);
        DinoData atFloor = wolfAndPigMix(floor);
        helper.assertValueEqual(
                sequencer.applyEdit(atFloor, rex), EditVerdict.OK, "the base at its floor");
        assertAccepted(helper, sequencer, drive, atFloor);
        DinoData before = sequencer.getDinoData().copy();

        helper.assertValueEqual(
                sequencer.applyEdit(wolfAndPigMix(floor - 1), rex),
                EditVerdict.BASE_BELOW_MIN_SHARE,
                "the base one below its floor");

        assertUnchanged(helper, sequencer, before, "a mix below the base floor");
    }

    /** A Tyrannosaurus at {@code baseShare} with a wolf and a pig that share the rest. */
    private static DinoData wolfAndPigMix(int baseShare) {
        DinoData wish = rexWish();
        wish.setBasePercentage(baseShare);
        wish.addEntity(new DinoData.EntityInfo(EntityTypes.WOLF, null), WOLF_SHARE);
        wish.addEntity(
                new DinoData.EntityInfo(EntityTypes.PIG, null),
                FULL_PERCENT - WOLF_SHARE - baseShare);
        return wish;
    }

    /** All the Tyrannosaurus, Black Wolf and Pale Wolf DNA, and no Colour gene. */
    private static DriveData twoWolfDrive(GameTestHelper helper) {
        DriveData drive = rexDrive(UUID.randomUUID());
        for (String variant : List.of(BLACK_WOLF, PALE_WOLF)) {
            DNAData wolf = fullSample(EntityTypes.WOLF);
            wolf.setVariant(variant);
            drive = drive.withSample(wolf);
        }
        helper.assertFalse(
                EditRules.canColourFreely(drive, FULL_PERCENT, NublarConfig.editing().gates()),
                "the drive allows every colour");
        return drive;
    }

    /** The first colour of a wolf coat, read from the loaded gene data itself. */
    private static int wolfColour(GameTestHelper helper, String coat) {
        List<Integer> colours = GeneTable.current().of(EntityTypes.WOLF).colors().get(coat);
        helper.assertTrue(
                colours != null && !colours.isEmpty(), "the wolf has no coat named " + coat);
        return colours.getFirst();
    }

    /** A Tyrannosaurus with a Black Wolf as its one donor and {@code rgb} on its base layer. */
    private static DinoData blackWolfMix(int rgb) {
        DinoData wish = rexWish().withLayerColours(Map.of(BASE, LayerColour.of(rgb)));
        wish.addEntity(new DinoData.EntityInfo(EntityTypes.WOLF, BLACK_WOLF), WOLF_SHARE);
        wish.setBasePercentage(FULL_PERCENT - WOLF_SHARE);
        return wish;
    }

    /** The Edit data of a Sequencer that no edit has touched, as its save and load give it. */
    private static DinoData untouchedGenome() {
        Tag saved = DinoData.CODEC.encodeStart(NbtOps.INSTANCE, new DinoData()).getOrThrow();
        return DinoData.CODEC.parse(NbtOps.INSTANCE, saved).getOrThrow();
    }

    /** The server supplies the drive id and keeps the click of the wish. */
    private static void assertAccepted(
            GameTestHelper helper, SequencerBlockEntity sequencer, DriveData drive, DinoData wish) {
        DinoData expected = wish.withSourceDrive(drive.id().orElseThrow());
        helper.assertValueEqual(sequencer.getDinoData(), expected, "the accepted genome");
    }

    private static int fullDnaRange() {
        return EditRules.sliderRangePercent(FULL_PERCENT, NublarConfig.editing().gates());
    }

    private static int speedPercent() {
        return Math.min(GenomeGameTests.SPEED_EDIT, fullDnaRange());
    }

    private static DinoData threeEdits() {
        return speedEdit(speedPercent())
                .withGenderChoice(GenderChoice.MALE, true)
                .withLayerColours(Map.of(BASE, GREEN));
    }

    private static DriveData driveForEdits(DinoData wish) {
        var gates = NublarConfig.editing().gates();
        int extraSlots = Math.max(0, wish.editCount() - gates.startingEditSlots());
        DriveData drive = editingDrive(wish);
        for (int i = 0; i < extraSlots * gates.clonesPerEditSlot(); i++) {
            drive = drive.withHatch(EntityInit.TYRANNOSAURUS_REX.get());
        }
        return drive;
    }

    /** Full Tyrannosaurus DNA, every donor of the edited genes and all sequenced fish colours. */
    private static DriveData editingDrive(DinoData wish) {
        DriveData drive =
                colouredDrive()
                        .withSample(fullSample(EntityInit.TYRANNOSAURUS_REX.get()))
                        .withId(UUID.randomUUID());
        for (Genes.Gene gene : wish.getAdvancedGenes().keySet()) {
            drive = withAllDonorsOf(drive, gene);
        }
        return drive;
    }

    /** A drive with all the sequenced fish colours, which isolate the colour gene, and no DNA. */
    static DriveData colouredDrive() {
        CompoundTag saved = new CompoundTag();
        saved.store("fish_colours", DyeColor.CODEC.listOf(), EditRules.colourNeeds());
        return DriveData.CODEC.parse(NbtOps.INSTANCE, saved).getOrThrow();
    }

    /** A drive that holds all the Tyrannosaurus DNA and {@code id}. */
    static DriveData rexDrive(UUID id) {
        return DriveData.EMPTY
                .withSample(fullSample(EntityInit.TYRANNOSAURUS_REX.get()))
                .withId(id);
    }

    /** The drive with all the DNA of each animal that gives {@code gene}: the gene is isolated. */
    static DriveData withAllDonorsOf(DriveData drive, Genes.Gene gene) {
        DriveData full = drive;
        for (EntityType<?> donor : GeneTable.current().donors(gene)) {
            full = full.withSample(fullSample(donor));
        }
        return full;
    }

    static DNAData fullSample(EntityType<?> type) {
        return sample(type, 1D);
    }

    static DNAData sample(EntityType<?> type, double fraction) {
        DNAData sample = new DNAData();
        sample.setEntityType(type);
        sample.setDnaPercentage(fraction);
        return sample;
    }

    /** Places a Sequencer with a Hard Drive that holds {@code drive}. */
    static SequencerBlockEntity place(GameTestHelper helper, DriveData drive) {
        SequencerBlockEntity sequencer = SequencerGameTests.placeAssembled(helper, MASTER);
        insertDrive(sequencer, drive);
        return sequencer;
    }

    static void insertDrive(SequencerBlockEntity sequencer, DriveData drive) {
        ItemStack stack = new ItemStack(ItemInit.HARD_DRIVE.get());
        drive.saveTo(stack);
        sequencer.setItem(SequencerMachine.SLOT_STORAGE, stack);
    }

    /**
     * A player in reach of the Sequencer. {@code GameTestHelper.relativePos} cannot give the cell:
     * in an unturned test it returns the position turned by 180 degrees.
     */
    private static ServerPlayer playerAt(GameTestHelper helper, SequencerBlockEntity sequencer) {
        ServerPlayer player = MachineFrameworkGameTests.makeMenuPlayer(helper, MASTER);
        Vec3 spot = Vec3.atBottomCenterOf(sequencer.getBlockPos().south(2));
        player.snapTo(spot.x, spot.y, spot.z);
        return player;
    }

    /** A player opens the Sequencer's screen on the server, as a use on the machine does. */
    static ServerPlayer openScreen(GameTestHelper helper, SequencerBlockEntity sequencer) {
        ServerPlayer player = playerAt(helper, sequencer);
        Services.PLATFORM.openMenu(player, sequencer, sequencer.getBlockPos());
        helper.assertTrue(
                player.containerMenu instanceof SequencerMenu,
                "the screen did not open: " + player.containerMenu);
        return player;
    }

    /** A Tyrannosaurus at 100 % share with no donor and no edit: what the screen sends first. */
    static DinoData rexWish() {
        EntityType<?> rex = EntityInit.TYRANNOSAURUS_REX.get();
        DinoData wish = new DinoData();
        wish.setBaseDino(rex);
        wish.setBasePercentage(FULL_PERCENT);
        return wish;
    }

    /** A Tyrannosaurus wish with a speed edit of {@code percent}. */
    private static DinoData speedEdit(int percent) {
        DinoData wish = rexWish();
        wish.setGeneValue(GeneInit.SPEED.get(), percent);
        return wish;
    }

    /**
     * Fails unless the Sequencer's genome equals {@code before}, a copy taken before the refused
     * wish: a check that changed the stored genome in place fails here too.
     */
    static void assertUnchanged(
            GameTestHelper helper, SequencerBlockEntity sequencer, DinoData before, String wish) {
        helper.assertTrue(
                sequencer.getDinoData().equals(before),
                wish + " changed the genome to " + sequencer.getDinoData());
    }

    /**
     * Runs the packet's server handler for {@code player}, as the loader does, with the Sequencer's
     * view version now (F1.5b Task 16).
     */
    private static void send(ServerPlayer player, SequencerBlockEntity sequencer, DinoData wish) {
        new UpdateEditInfoPacket(wish, sequencer.getBlockPos(), sequencer.viewVersion(), 1)
                .handle(player, SpeciesRegistry::get);
    }
}
