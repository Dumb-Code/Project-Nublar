package net.dumbcode.projectnublar.gametest.gene;

import java.util.Optional;
import java.util.UUID;
import net.dumbcode.projectnublar.api.dinosaur.DNAData;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.DriveData;
import net.dumbcode.projectnublar.api.dinosaur.EditRules;
import net.dumbcode.projectnublar.api.dinosaur.GenderChoice;
import net.dumbcode.projectnublar.api.gene.GeneTable;
import net.dumbcode.projectnublar.api.gene.Genes;
import net.dumbcode.projectnublar.block.entity.SequencerBlockEntity;
import net.dumbcode.projectnublar.block.entity.SequencerMachine;
import net.dumbcode.projectnublar.block.entity.SequencerMenu;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.data.SpeciesRegistry;
import net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests;
import net.dumbcode.projectnublar.gametest.machine.SequencerGameTests;
import net.dumbcode.projectnublar.network.c2s.UpdateEditInfoPacket;
import net.dumbcode.projectnublar.platform.Services;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.GeneInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;

/**
 * GameTests of the server's check of the edit packet (F1.5 Task 10): a mock server player opens the
 * Sequencer's screen and sends the packet's handler a wish for a Tyrannosaurus, as the loader does
 * on the server thread. The Sequencer's drive holds all the Tyrannosaurus DNA and a known id. Run a
 * test with {@code /test run projectnublar:<name>}, where the name is the method name in lower
 * case:
 *
 * <ul>
 *   <li>{@code aforgededitleavesthegenomeunchanged}
 *   <li>{@code anacceptededitisstoredwiththedrivesid}
 *   <li>{@code apacketwithnoopenmenuisignored}
 *   <li>{@code theserversetsthesureflagitself}
 *   <li>{@code arefusededitsyncsthegenomeagain}
 * </ul>
 */
public final class EditCheckGameTests {
    /** The Sequencer's master cell, as the other Sequencer tests place it in the herd arena. */
    private static final BlockPos MASTER = new BlockPos(6, 1, 6);

    private static final double FULL_PERCENT = 100D;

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
        ItemStack stack = new ItemStack(ItemInit.HARD_DRIVE.get());
        drive.saveTo(stack);
        sequencer.setItem(SequencerMachine.SLOT_STORAGE, stack);
        return sequencer;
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
