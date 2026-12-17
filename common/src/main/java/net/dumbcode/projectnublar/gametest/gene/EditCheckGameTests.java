package net.dumbcode.projectnublar.gametest.gene;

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
import net.dumbcode.projectnublar.api.dinosaur.LayerColour;
import net.dumbcode.projectnublar.api.dinosaur.LayerPicks;
import net.dumbcode.projectnublar.api.dinosaur.LookChoices;
import net.dumbcode.projectnublar.api.dinosaur.Phenotype;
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
import net.dumbcode.projectnublar.network.c2s.BasePickPayload;
import net.dumbcode.projectnublar.network.c2s.UpdateEditInfoPacket;
import net.dumbcode.projectnublar.platform.Services;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.GeneInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.common.ModConfigSpec;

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
 *   <li>{@code theserversetsthesureflagitself}
 *   <li>{@code arefusededitsyncsthegenomeagain}
 *   <li>{@code aneditedgenomereachesthehatchedanimal}
 *   <li>{@code everycontrolroundtripsthroughtheserver}
 *   <li>{@code arefusededitkeepsthelastacceptedgenome}
 *   <li>{@code thehatchcountopensaneditslot}
 *   <li>{@code aphenotypepickreachesthesavedhatchling}
 *   <li>{@code begingivesanuntouchedsequenceritsfirstdinosaur}
 *   <li>{@code beginrefusesagenomewithnodinosaurbase}
 *   <li>{@code abasepicktakestheselectiononlywhilethegenomehasnone}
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

    private static void assertGenderGate(
            GameTestHelper helper, SequencerBlockEntity sequencer, ServerPlayer player) {
        DinoData male = rexWish().withGenderChoice(GenderChoice.MALE, false);
        send(player, sequencer, male);
        helper.assertValueEqual(
                sequencer.getDinoData().genderChoice(), GenderChoice.MALE, "Male at full DNA");
        DNAData sample = fullSample(EntityInit.TYRANNOSAURUS_REX.get());
        sample.setDnaPercentage(0.60);
        DriveData partial = DriveData.EMPTY.withSample(sample).withId(UUID.randomUUID());
        insertDrive(sequencer, partial);
        // A refusal would leave the full drive's id on the stored genome.
        send(player, sequencer, male);
        helper.assertValueEqual(
                sequencer.getDinoData(),
                male.withSourceDrive(partial.id().orElseThrow()),
                "retaining Male at 60% DNA");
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

    /** Compares the two edit check paths with real registered species and the loaded tags. */
    private static void assertSpeciesFacts(GameTestHelper helper) {
        var projections = SpeciesRegistry.syncPayload().species();
        helper.assertTrue(!SpeciesRegistry.records().isEmpty(), "No species loaded");
        for (EntityType<?> type : SpeciesRegistry.records().keySet()) {
            var id = EntityType.getKey(type);
            var projection =
                    projections.stream()
                            .filter(entry -> entry.entityType().equals(id))
                            .findFirst()
                            .orElseThrow();
            helper.assertValueEqual(
                    BaseSpecies.of(type, projection),
                    BaseSpecies.of(type, SpeciesRegistry::get),
                    "Edit facts of " + id);
        }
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
     * The server sets the sure flag from the drive (decision 10): a Male pick that the wish holds
     * as not sure is sure at 100 % DNA, and a Random pick that the wish holds as sure is not.
     */
    public static void theServerSetsTheSureFlagItself(GameTestHelper helper) {
        SequencerBlockEntity sequencer = place(helper, rexDrive(UUID.randomUUID()));
        ServerPlayer player = openScreen(helper, sequencer);

        send(player, sequencer, rexWish().withGenderChoice(GenderChoice.MALE, false));
        helper.assertValueEqual(
                sequencer.getDinoData().genderChoice(), GenderChoice.MALE, "the stored pick");
        helper.assertTrue(sequencer.getDinoData().genderSure(), "the Male pick is not sure");

        send(player, sequencer, rexWish().withGenderChoice(GenderChoice.RANDOM, true));
        helper.assertValueEqual(
                sequencer.getDinoData().genderChoice(), GenderChoice.RANDOM, "the stored pick");
        helper.assertTrue(!sequencer.getDinoData().genderSure(), "the Random pick is sure");
        helper.succeed();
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

    /** A checked three-slot edit reaches the tube, then the live animal and its movement speed. */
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
        double unedited = Dinosaur.BASE_MOVEMENT_SPEED * factors.get(GeneInit.SPEED.get());
        double expected = unedited * (1 + speedPercent() / FULL_PERCENT);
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
        if (wish.editCount() < slots) {
            wish = wish.withGenderChoice(GenderChoice.MALE, false);
        }
        for (Genes.Gene gene : GeneInit.getList()) {
            if (atFullDna(wish).editCount() == slots) {
                break;
            }
            if (gene.kind() == GeneKind.NUMBER
                    && !wish.getAdvancedGenes().containsKey(gene)
                    && !gene.equals(GeneInit.JUMP.get())
                    && !GeneTable.current().donors(gene).isEmpty()) {
                wish.setGeneValue(gene, 1D);
            }
        }
        helper.assertValueEqual(atFullDna(wish).editCount(), slots, "filled starting slots");
        return wish;
    }

    /** D811: the mixed variant, fixed layers and draw order survive a hatch and an entity save. */
    public static void aPhenotypePickReachesTheSavedHatchling(GameTestHelper helper) {
        EntityType<?> rex = EntityInit.TYRANNOSAURUS_REX.get();
        DriveData drive = rexDrive(UUID.randomUUID()).withHatch(rex, SORNA).withHatch(rex, NUBLAR);
        SequencerBlockEntity sequencer = GenomeGameTests.rigForSynthesis(helper);
        insertDrive(sequencer, drive);
        VariantLayer stripes = new VariantLayer(SORNA, "stripes");
        VariantLayer belly = new VariantLayer(NUBLAR, "belly");
        BaseSpecies fixture =
                new BaseSpecies(
                        true,
                        true,
                        false,
                        List.of(SORNA, NUBLAR),
                        List.of(
                                new BaseSpecies.ColourLayer(new VariantLayer(SORNA, "base"), null),
                                new BaseSpecies.ColourLayer(new VariantLayer(NUBLAR, "base"), null),
                                new BaseSpecies.ColourLayer(stripes, Gender.MALE),
                                new BaseSpecies.ColourLayer(belly, null)));
        LayerPicks picks =
                new LayerPicks(Map.of("base", NUBLAR, "eyes", SORNA), List.of(stripes, belly));
        Phenotype phenotype =
                new Phenotype(Optional.of(SORNA), Optional.empty(), Optional.of(picks));
        LookChoices look =
                new LookChoices(phenotype, Optional.empty(), Optional.empty(), List.of());
        DinoData wish = rexWish().withGenderChoice(GenderChoice.MALE, false).withLookChoices(look);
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
        int output = SequencerMachine.SLOT_DNA_TEST_TUBE_OUTPUT;
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(sequencer.canSynth(), "cannot synthesize"))
                .thenExecute(() -> {
                    sequencer.toggleSynth();
                    DinoData clean = DefaultBase.cleanGenome(brachiosaurus);
                    assertAccepted(helper, sequencer, drive, clean);
                })
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                sequencer.getItem(output).is(ItemInit.TEST_TUBE_ITEM.get()),
                                "synthesis produced no tube"))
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
     * off and the genome stays. A run that has such Edit data at its end, as one saved before the
     * check, with its drive taken out, stops with nothing printed.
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
        int output = SequencerMachine.SLOT_DNA_TEST_TUBE_OUTPUT;
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(sequencer.canSynth(), "cannot synthesize"))
                .thenExecute(() -> assertBeginRefused(helper, sequencer, untouched, "no drive"))
                .thenExecute(() -> {
                    insertDrive(sequencer, low);
                    assertBeginRefused(helper, sequencer, untouched, "a dinosaur at 30 %");
                    insertDrive(sequencer, full);
                    sequencer.toggleSynth();
                    helper.assertTrue(sequencer.isSynthesizing(), "Begin refused all the DNA");
                    sequencer.setDinoData(untouched);
                    sequencer.setItem(SequencerMachine.SLOT_STORAGE, ItemStack.EMPTY);
                })
                .thenExecuteAfter(
                        SYNTHESIS_WAIT_TICKS,
                        () -> {
                            helper.assertTrue(
                                    sequencer.getItem(output).isEmpty(),
                                    "synthesis printed " + sequencer.getItem(output));
                            helper.assertFalse(
                                    sequencer.isSynthesizing(), "the run with no base goes on");
                            helper.assertValueEqual(
                                    sequencer.getDinoData(), untouched, "the genome at the end");
                        })
                .thenSucceed();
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
     * Begin with the Sequence tab's Tyrannosaurus picked ({@link BasePickPayload}) stores a clean
     * Tyrannosaurus, not the first dinosaur by id, and starts synthesis. A late pick of the other
     * dinosaur, as a delayed claim of an Edit tab, leaves the stored genome as it is.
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
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(sequencer.canSynth(), "cannot synthesize"))
                .thenExecute(() -> {
                    new BasePickPayload(pos, Optional.of(rex), true).handle(player);
                    helper.assertTrue(
                            sequencer.isSynthesizing(), "Begin with a pick did not start");
                    assertAccepted(helper, sequencer, drive, DefaultBase.cleanGenome(rex));
                    new BasePickPayload(pos, Optional.of(brachiosaurus), false).handle(player);
                    assertAccepted(helper, sequencer, drive, DefaultBase.cleanGenome(rex));
                })
                .thenSucceed();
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

    /** The server supplies the drive id and makes a non-random choice sure at full DNA. */
    private static void assertAccepted(
            GameTestHelper helper, SequencerBlockEntity sequencer, DriveData drive, DinoData wish) {
        DinoData expected = atFullDna(wish).withSourceDrive(drive.id().orElseThrow());
        helper.assertValueEqual(sequencer.getDinoData(), expected, "the accepted genome");
    }

    private static DinoData atFullDna(DinoData wish) {
        return wish.withGenderChoice(
                wish.genderChoice(), wish.genderChoice() != GenderChoice.RANDOM);
    }

    private static int fullDnaRange() {
        return EditRules.sliderRangePercent(FULL_PERCENT, NublarConfig.editing().gates());
    }

    private static int speedPercent() {
        return Math.min(GenomeGameTests.SPEED_EDIT, fullDnaRange());
    }

    private static DinoData threeEdits() {
        return speedEdit(speedPercent())
                .withGenderChoice(GenderChoice.MALE, false)
                .withLayerColours(Map.of(BASE, GREEN));
    }

    private static DriveData driveForEdits(DinoData wish) {
        var gates = NublarConfig.editing().gates();
        int extraSlots = Math.max(0, atFullDna(wish).editCount() - gates.startingEditSlots());
        DriveData drive = editingDrive(wish);
        for (int i = 0; i < extraSlots * gates.clonesPerEditSlot(); i++) {
            drive = drive.withHatch(EntityInit.TYRANNOSAURUS_REX.get());
        }
        return drive;
    }

    /** Full Tyrannosaurus DNA, every donor of the edited genes and all sequenced fish colours. */
    private static DriveData editingDrive(DinoData wish) {
        CompoundTag saved = new CompoundTag();
        saved.store("fish_colours", DyeColor.CODEC.listOf(), EditRules.colourNeeds());
        DriveData coloured = DriveData.CODEC.parse(NbtOps.INSTANCE, saved).getOrThrow();
        DriveData drive =
                coloured.withSample(fullSample(EntityInit.TYRANNOSAURUS_REX.get()))
                        .withId(UUID.randomUUID());
        for (Genes.Gene gene : wish.getAdvancedGenes().keySet()) {
            drive = withAllDonorsOf(drive, gene);
        }
        return drive;
    }

    /** A drive that holds all the Tyrannosaurus DNA and {@code id}. */
    private static DriveData rexDrive(UUID id) {
        return DriveData.EMPTY
                .withSample(fullSample(EntityInit.TYRANNOSAURUS_REX.get()))
                .withId(id);
    }

    /** The drive with all the DNA of each animal that gives {@code gene}: the gene is isolated. */
    private static DriveData withAllDonorsOf(DriveData drive, Genes.Gene gene) {
        DriveData full = drive;
        for (EntityType<?> donor : GeneTable.current().donors(gene)) {
            full = full.withSample(fullSample(donor));
        }
        return full;
    }

    private static DNAData fullSample(EntityType<?> type) {
        return sample(type, 1D);
    }

    private static DNAData sample(EntityType<?> type, double fraction) {
        DNAData sample = new DNAData();
        sample.setEntityType(type);
        sample.setDnaPercentage(fraction);
        return sample;
    }

    /** Places a Sequencer with a Hard Drive that holds {@code drive}. */
    private static SequencerBlockEntity place(GameTestHelper helper, DriveData drive) {
        SequencerBlockEntity sequencer = SequencerGameTests.placeAssembled(helper, MASTER);
        insertDrive(sequencer, drive);
        return sequencer;
    }

    private static void insertDrive(SequencerBlockEntity sequencer, DriveData drive) {
        ItemStack stack = new ItemStack(ItemInit.HARD_DRIVE.get());
        drive.saveTo(stack);
        sequencer.setItem(SequencerMachine.SLOT_STORAGE, stack);
    }

    private static ServerPlayer playerAt(GameTestHelper helper, SequencerBlockEntity sequencer) {
        return MachineFrameworkGameTests.makeMenuPlayer(
                helper, helper.relativePos(sequencer.getBlockPos()));
    }

    /** A player opens the Sequencer's screen on the server, as a use on the machine does. */
    private static ServerPlayer openScreen(GameTestHelper helper, SequencerBlockEntity sequencer) {
        ServerPlayer player = playerAt(helper, sequencer);
        Services.PLATFORM.openMenu(player, sequencer, sequencer.getBlockPos());
        helper.assertTrue(
                player.containerMenu instanceof SequencerMenu,
                "the screen did not open: " + player.containerMenu);
        return player;
    }

    /** A Tyrannosaurus at 100 % share with no donor and no edit: what the screen sends first. */
    private static DinoData rexWish() {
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
    private static void assertUnchanged(
            GameTestHelper helper, SequencerBlockEntity sequencer, DinoData before, String wish) {
        helper.assertTrue(
                sequencer.getDinoData().equals(before),
                wish + " changed the genome to " + sequencer.getDinoData());
    }

    /** Runs the packet's server handler for {@code player}, as the loader does. */
    private static void send(ServerPlayer player, SequencerBlockEntity sequencer, DinoData wish) {
        new UpdateEditInfoPacket(wish, sequencer.getBlockPos())
                .handle(player, SpeciesRegistry::get);
    }
}
