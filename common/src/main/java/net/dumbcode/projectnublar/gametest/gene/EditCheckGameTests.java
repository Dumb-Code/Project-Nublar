package net.dumbcode.projectnublar.gametest.gene;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.dumbcode.projectnublar.api.dinosaur.BaseSpecies;
import net.dumbcode.projectnublar.api.dinosaur.DNAData;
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
import net.dumbcode.projectnublar.api.gene.GeneTable;
import net.dumbcode.projectnublar.api.gene.Genes;
import net.dumbcode.projectnublar.block.entity.SequencerBlockEntity;
import net.dumbcode.projectnublar.block.entity.SequencerMachine;
import net.dumbcode.projectnublar.block.entity.SequencerMenu;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.data.SpeciesRegistry;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.gametest.GenomeGameTests;
import net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests;
import net.dumbcode.projectnublar.gametest.machine.SequencerGameTests;
import net.dumbcode.projectnublar.network.c2s.UpdateEditInfoPacket;
import net.dumbcode.projectnublar.platform.Services;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.GeneInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;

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
 * </ul>
 */
public final class EditCheckGameTests {
    /** The Sequencer's master cell, as the other Sequencer tests place it in the herd arena. */
    private static final BlockPos MASTER = new BlockPos(6, 1, 6);

    private static final double FULL_PERCENT = 100D;
    private static final int SPEED_EDIT = 30;
    private static final double WOLF_SHARE = 25D;
    private static final double SPEED_TOLERANCE = 1.0E-4D;
    private static final int HATCHES_FOR_SLOT = 3;
    private static final VariantLayer BASE = VariantLayer.ownSet("base");
    private static final LayerColour GREEN = new LayerColour(0x3A5F2B, 85, 70, 90);
    private static final String SORNA = "sorna";
    private static final String NUBLAR = "nublar";

    /** A base share that leaves the mix 10 % short of 100. */
    private static final double SHORT_BASE_SHARE = 90D;

    /** Ticks for the syncs of a change to go out: more than the machine's sync delay. */
    private static final int SYNC_SETTLE_TICKS = 5;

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
        int range = EditRules.sliderRangePercent(FULL_PERCENT, NublarConfig.editing().gates());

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
        helper.succeed();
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
        helper.succeed();
    }

    /** A player who has no Sequencer screen open changes nothing with the packet. */
    public static void aPacketWithNoOpenMenuIsIgnored(GameTestHelper helper) {
        SequencerBlockEntity sequencer = place(helper, rexDrive(UUID.randomUUID()));
        ServerPlayer player = MachineFrameworkGameTests.makeMenuPlayer(helper, MASTER);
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
        DriveData drive = threeCloneDrive();
        insertDrive(sequencer, drive);
        ServerPlayer player = openScreen(helper, sequencer);
        DinoData wish = threeEdits();
        send(player, sequencer, wish);
        assertAccepted(helper, sequencer, drive, wish);
        GenomeGameTests.synthesizeAndHatchRex(
                helper, sequencer, animal -> checkEdits(helper, animal));
    }

    private static void checkEdits(GameTestHelper helper, Dinosaur animal) {
        DinoData genome = animal.getDinoData();
        helper.assertTrue(animal.isMale(), "the sure Male choice hatched a female");
        helper.assertValueEqual(genome.layerColour(BASE), GREEN, "the hatchling's base colour");
        helper.assertValueEqual(genome.colourOf(BASE.layer()), GREEN, "the visible base colour");
        var factors = genome.variation().statFactors();
        helper.assertTrue(factors.containsKey(GeneInit.SPEED.get()), "no speed roll at hatch");
        double unedited = Dinosaur.BASE_MOVEMENT_SPEED * factors.get(GeneInit.SPEED.get());
        double expected = unedited * (1 + SPEED_EDIT / FULL_PERCENT);
        double actual = animal.getAttributeBaseValue(Attributes.MOVEMENT_SPEED);
        helper.assertTrue(
                Math.abs(actual - expected) <= SPEED_TOLERANCE,
                "movement speed with +30% was " + actual + ", expected " + expected);
    }

    /** A donor mix and three edits survive both a chunk save and the update the client reads. */
    public static void everyControlRoundTripsThroughTheServer(GameTestHelper helper) {
        DriveData drive = threeCloneDrive().withSample(fullSample(EntityTypes.WOLF));
        SequencerBlockEntity sequencer = place(helper, drive);
        DinoData wish =
                threeEdits()
                        .withLayerColours(
                                Map.of(
                                        BASE,
                                        GREEN,
                                        VariantLayer.ownSet("belly"),
                                        LayerColour.of(0xC3A175)));
        wish.addEntity(new DinoData.EntityInfo(EntityTypes.WOLF, null), WOLF_SHARE);
        wish.setBasePercentage(FULL_PERCENT - WOLF_SHARE);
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
        DriveData drive = threeCloneDrive();
        SequencerBlockEntity sequencer = place(helper, drive);
        ServerPlayer player = openScreen(helper, sequencer);
        DinoData accepted = threeEdits();
        send(player, sequencer, accepted);
        assertAccepted(helper, sequencer, drive, accepted);
        DinoData before = sequencer.getDinoData().copy();
        DinoData refused = speedEdit(SPEED_EDIT + 1);
        send(player, sequencer, refused);
        assertUnchanged(helper, sequencer, before, "an out-of-range replacement");
        helper.succeed();
    }

    /** Only the species hatched three times gains a third slot when its drive goes back in. */
    public static void theHatchCountOpensAnEditSlot(GameTestHelper helper) {
        EntityType<?> rex = EntityInit.TYRANNOSAURUS_REX.get();
        EntityType<?> raptor = EntityInit.VELOCIRAPTOR.get();
        DriveData drive = editingDrive().withSample(fullSample(raptor));
        SequencerBlockEntity sequencer = place(helper, drive);
        ServerPlayer player = openScreen(helper, sequencer);
        DinoData wish = threeEdits();
        DinoData two = wish.withLayerColours(Map.of());
        send(player, sequencer, two);
        assertAccepted(helper, sequencer, drive, two);
        DinoData parent = sequencer.getDinoData().copy();
        send(player, sequencer, wish);
        assertUnchanged(helper, sequencer, parent, "a third edit before the hatches");

        int slot = SequencerMachine.SLOT_STORAGE;
        ItemStack out = sequencer.removeItem(slot, 1);
        for (int i = 0; i < HATCHES_FOR_SLOT; i++) {
            GenomeGameTests.hatchRexEgg(helper, parent).discard();
        }
        sequencer.setItem(slot, out);
        DriveData returned = DriveData.fromStack(sequencer.getItem(slot));
        helper.assertValueEqual(returned.cloneCount(rex), HATCHES_FOR_SLOT, "Tyrannosaurus clones");
        helper.assertValueEqual(returned.cloneCount(raptor), 0, "Velociraptor clones");
        send(player, sequencer, wish);
        assertAccepted(helper, sequencer, drive, wish);

        DinoData other = wish.copy();
        other.setBaseDino(raptor);
        DinoData before = sequencer.getDinoData().copy();
        helper.assertValueEqual(
                sequencer.applyEdit(other, BaseSpecies.of(raptor, SpeciesRegistry::get)),
                EditVerdict.TOO_MANY_EDITS,
                "third edit of another species");
        assertUnchanged(helper, sequencer, before, "a third Velociraptor edit");
        helper.succeed();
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
                animal ->
                        helper.assertValueEqual(
                                GenomeGameTests.savedGenome(helper, animal).lookChoices(),
                                look,
                                "saved look"));
    }

    /** The server supplies the drive id and makes the Male choice sure at full DNA. */
    private static void assertAccepted(
            GameTestHelper helper, SequencerBlockEntity sequencer, DriveData drive, DinoData wish) {
        DinoData expected =
                wish.withGenderChoice(GenderChoice.MALE, true)
                        .withSourceDrive(drive.id().orElseThrow());
        helper.assertValueEqual(sequencer.getDinoData(), expected, "the accepted genome");
    }

    private static DinoData threeEdits() {
        return speedEdit(SPEED_EDIT)
                .withGenderChoice(GenderChoice.MALE, false)
                .withLayerColours(Map.of(BASE, GREEN));
    }

    private static DriveData threeCloneDrive() {
        DriveData drive = editingDrive();
        for (int i = 0; i < HATCHES_FOR_SLOT; i++) {
            drive = drive.withHatch(EntityInit.TYRANNOSAURUS_REX.get());
        }
        return drive;
    }

    /** Full Tyrannosaurus DNA, every speed donor and all sequenced fish colours. */
    private static DriveData editingDrive() {
        CompoundTag saved = new CompoundTag();
        saved.store("fish_colours", DyeColor.CODEC.listOf(), EditRules.colourNeeds());
        DriveData coloured = DriveData.CODEC.parse(NbtOps.INSTANCE, saved).getOrThrow();
        DriveData drive =
                coloured.withSample(fullSample(EntityInit.TYRANNOSAURUS_REX.get()))
                        .withId(UUID.randomUUID());
        return withAllDonorsOf(drive, GeneInit.SPEED.get());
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
        DNAData sample = new DNAData();
        sample.setEntityType(type);
        sample.setDnaPercentage(1D);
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

    /** A player opens the Sequencer's screen on the server, as a use on the machine does. */
    private static ServerPlayer openScreen(GameTestHelper helper, SequencerBlockEntity sequencer) {
        ServerPlayer player = MachineFrameworkGameTests.makeMenuPlayer(helper, MASTER);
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
