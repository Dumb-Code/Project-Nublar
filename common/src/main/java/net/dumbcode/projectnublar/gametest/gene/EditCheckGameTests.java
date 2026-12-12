package net.dumbcode.projectnublar.gametest.gene;

import java.util.Optional;
import java.util.UUID;
import net.dumbcode.projectnublar.api.dinosaur.DNAData;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.DriveData;
import net.dumbcode.projectnublar.api.dinosaur.GenderChoice;
import net.dumbcode.projectnublar.block.entity.SequencerBlockEntity;
import net.dumbcode.projectnublar.block.entity.SequencerMachine;
import net.dumbcode.projectnublar.block.entity.SequencerMenu;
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
 * </ul>
 */
public final class EditCheckGameTests {
    /** The Sequencer's master cell, as the other Sequencer tests place it in the herd arena. */
    private static final BlockPos MASTER = new BlockPos(6, 1, 6);

    private static final double FULL_PERCENT = 100D;

    /** A speed edit past the slider range at 100 % DNA (30 % each way by default). */
    private static final double FORGED_SPEED_EDIT = 50D;

    /** A base share that leaves the mix 10 % short of 100. */
    private static final double SHORT_BASE_SHARE = 90D;

    private EditCheckGameTests() {
        throw new AssertionError("No EditCheckGameTests instances");
    }

    /**
     * A wish that the screen cannot make (shares that add up to 90, or a speed edit past the slider
     * range) is refused: the Sequencer keeps the genome it had.
     */
    public static void aForgedEditLeavesTheGenomeUnchanged(GameTestHelper helper) {
        SequencerBlockEntity sequencer = placeWithRexDrive(helper, UUID.randomUUID());
        ServerPlayer player = openScreen(helper, sequencer);
        DinoData before = sequencer.getDinoData();

        DinoData shortMix = rexWish();
        shortMix.setBasePercentage(SHORT_BASE_SHARE);
        send(player, sequencer, shortMix);
        DinoData pastTheRange = rexWish();
        pastTheRange.setGeneValue(GeneInit.SPEED.get(), FORGED_SPEED_EDIT);
        send(player, sequencer, pastTheRange);

        helper.assertTrue(
                sequencer.getDinoData() == before,
                "a forged edit changed the genome to " + sequencer.getDinoData());
        helper.succeed();
    }

    /**
     * A wish that the drive allows is stored as the server's own copy, which names the drive in the
     * slot as its source.
     */
    public static void anAcceptedEditIsStoredWithTheDrivesId(GameTestHelper helper) {
        UUID id = UUID.randomUUID();
        SequencerBlockEntity sequencer = placeWithRexDrive(helper, id);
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
        SequencerBlockEntity sequencer = placeWithRexDrive(helper, UUID.randomUUID());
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
        SequencerBlockEntity sequencer = placeWithRexDrive(helper, UUID.randomUUID());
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

    /** Places a Sequencer with a Hard Drive that holds all the Tyrannosaurus DNA and {@code id}. */
    private static SequencerBlockEntity placeWithRexDrive(GameTestHelper helper, UUID id) {
        SequencerBlockEntity sequencer = SequencerGameTests.placeAssembled(helper, MASTER);
        DNAData rex = new DNAData();
        rex.setEntityType(EntityInit.TYRANNOSAURUS_REX.get());
        rex.setDnaPercentage(1D);
        ItemStack drive = new ItemStack(ItemInit.HARD_DRIVE.get());
        DriveData.EMPTY.withSample(rex).withId(id).saveTo(drive);
        sequencer.setItem(SequencerMachine.SLOT_STORAGE, drive);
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

    /** Runs the packet's server handler for {@code player}, as the loader does. */
    private static void send(ServerPlayer player, SequencerBlockEntity sequencer, DinoData wish) {
        new UpdateEditInfoPacket(wish, sequencer.getBlockPos())
                .handle(player, SpeciesRegistry::get);
    }
}
