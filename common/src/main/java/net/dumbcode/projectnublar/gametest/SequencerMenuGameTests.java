package net.dumbcode.projectnublar.gametest;

import static net.dumbcode.projectnublar.gametest.SequencingFixtures.FORTY_PERCENT;
import static net.dumbcode.projectnublar.gametest.SequencingFixtures.HARD_DRIVE_KEY;
import static net.dumbcode.projectnublar.gametest.SequencingFixtures.MASTER;
import static net.dumbcode.projectnublar.gametest.SequencingFixtures.RULES_TICKS;
import static net.dumbcode.projectnublar.gametest.SequencingFixtures.SECOND_MASTER;
import static net.dumbcode.projectnublar.gametest.SequencingFixtures.assertDna;
import static net.dumbcode.projectnublar.gametest.SequencingFixtures.configRunTicks;
import static net.dumbcode.projectnublar.gametest.SequencingFixtures.dna;
import static net.dumbcode.projectnublar.gametest.SequencingFixtures.loadedFrom;
import static net.dumbcode.projectnublar.gametest.SequencingFixtures.placePowered;
import static net.dumbcode.projectnublar.gametest.SequencingFixtures.progress;
import static net.dumbcode.projectnublar.gametest.SequencingFixtures.rexTube;
import static net.dumbcode.projectnublar.gametest.SequencingFixtures.sample;
import static net.dumbcode.projectnublar.gametest.SequencingFixtures.samples;
import static net.dumbcode.projectnublar.gametest.SequencingFixtures.saved;
import static net.dumbcode.projectnublar.gametest.SequencingFixtures.secondsLeft;
import static net.dumbcode.projectnublar.gametest.SequencingFixtures.storageName;
import static net.dumbcode.projectnublar.gametest.SequencingFixtures.tube;

import io.netty.buffer.Unpooled;
import net.dumbcode.projectnublar.api.dinosaur.DNAData;
import net.dumbcode.projectnublar.api.dinosaur.DnaSource;
import net.dumbcode.projectnublar.api.dinosaur.DnaState;
import net.dumbcode.projectnublar.api.dinosaur.DriveData;
import net.dumbcode.projectnublar.block.entity.SequencerBlockEntity;
import net.dumbcode.projectnublar.block.entity.SequencerMachine;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.game.ClientboundContainerSetDataPacket;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;

/**
 * GameTests of what the Sequencer's menu tells its screen (F1.4 final fixes): every value reaches
 * the client as it is, also with the longest drive time of the config, and one value says that the
 * drive has all the DNA of the sample in the input slot.
 *
 * <p>The class lives in {@code gametest} for the reason that {@link SequencingGameTests} gives.
 * {@code GameTestInit} registers the bodies, and {@code ModGameTestProvider} writes their test
 * instances; the one of the drive time sets {@code sequencer.drive_seconds.hard_drive} to 3,600.
 */
public final class SequencerMenuGameTests {
    /** The longest drive time that the config allows, in seconds and in ticks. */
    private static final int LONGEST_SECONDS = 3_600;

    private static final int LONGEST_TICKS = 72_000;

    private static final int HALF_PER_MILLE = 500;

    /** The save key of the progress ticks of the two jobs. */
    private static final String PROGRESS_TAG = "task_progress";

    /** The DNA that a 40 % sample fills up to 100 %. */
    private static final double NINETY_PERCENT = 0.9;

    private SequencerMenuGameTests() {
        throw new AssertionError("No instances");
    }

    /**
     * A run of one hour, 72,000 ticks: at its start and half way, the client gets the values that
     * the server has, with the right progress and time left.
     */
    public static void aDriveTimeOfOneHourReachesTheClient(GameTestHelper helper) {
        helper.assertValueEqual(configRunTicks(HARD_DRIVE_KEY), LONGEST_TICKS, "run time");
        SequencerBlockEntity sequencer =
                placePowered(helper, MASTER, new ItemStack(ItemInit.HARD_DRIVE.get()));
        sequencer.setItem(SequencerMachine.SLOT_DNA_INPUT, rexTube());
        // The original until the load replaces it: a step after a failed one still runs.
        SequencerBlockEntity[] halfWay = {sequencer};

        helper.startSequence()
                .thenExecuteAfter(
                        RULES_TICKS,
                        () -> {
                            assertReachesClient(helper, sequencer, 0, LONGEST_SECONDS);
                            CompoundTag save = saved(helper, sequencer);
                            save.putIntArray(PROGRESS_TAG, new int[] {LONGEST_TICKS / 2, 0});
                            halfWay[0] = loadedFrom(helper, sequencer, save);
                        })
                .thenExecuteAfter(
                        RULES_TICKS,
                        () ->
                                assertReachesClient(
                                        helper, halfWay[0], HALF_PER_MILLE, LONGEST_SECONDS / 2))
                .thenSucceed();
    }

    /** Sends each menu value through the game's own packet and checks the progress and the time. */
    private static void assertReachesClient(
            GameTestHelper helper, SequencerBlockEntity sequencer, int perMille, int seconds) {
        ContainerData data = sequencer.sequencerData();
        for (int index = 0; index < data.getCount(); index++) {
            FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
            ClientboundContainerSetDataPacket.STREAM_CODEC.encode(
                    buffer, new ClientboundContainerSetDataPacket(1, index, data.get(index)));
            helper.assertValueEqual(
                    ClientboundContainerSetDataPacket.STREAM_CODEC.decode(buffer).getValue(),
                    data.get(index),
                    "menu value " + index + " on the client");
        }
        helper.assertValueEqual(progress(sequencer), perMille, "progress of the long run");
        helper.assertValueEqual(secondsLeft(sequencer), seconds, "seconds left of the long run");
    }

    /**
     * With 100 % of the Tyrannosaurus on the drive, a Tyrannosaurus tube sets the value, uses
     * nothing and makes no progress; so does an Unidentified amber tube whose hidden species is the
     * Tyrannosaurus. A Velociraptor tube, and no tube, clear it.
     */
    public static void aSampleWhoseEntryIsFullSaysSo(GameTestHelper helper) {
        EntityType<?> rex = EntityInit.TYRANNOSAURUS_REX.get();
        SequencerBlockEntity sequencer = placePowered(helper, MASTER, driveWith(rex, 1.0));
        sequencer.setItem(SequencerMachine.SLOT_DNA_INPUT, rexTube());
        DNAData amber = dna(rex, FORTY_PERCENT);
        amber.setSource(DnaSource.AMBER);
        amber.setState(DnaState.UNIDENTIFIED);

        helper.startSequence()
                .thenExecuteAfter(
                        RULES_TICKS,
                        () -> {
                            assertFull(helper, sequencer, true, "with a tube of a full entry");
                            helper.assertValueEqual(progress(sequencer), 0, "progress");
                            helper.assertValueEqual(samples(sequencer), 1, "samples");
                            helper.assertValueEqual(sequencer.powerDraw(), 0, "draw");
                            sequencer.setItem(
                                    SequencerMachine.SLOT_DNA_INPUT,
                                    sample(ItemInit.TEST_TUBE_ITEM.get(), amber));
                        })
                .thenExecuteAfter(
                        RULES_TICKS,
                        () -> {
                            assertFull(helper, sequencer, true, "with an amber tube");
                            sequencer.setItem(
                                    SequencerMachine.SLOT_DNA_INPUT,
                                    tube(EntityInit.VELOCIRAPTOR.get(), FORTY_PERCENT));
                        })
                .thenExecuteAfter(
                        RULES_TICKS,
                        () -> {
                            assertFull(helper, sequencer, false, "with a Velociraptor tube");
                            helper.assertTrue(progress(sequencer) > 0, "the run did not start");
                            sequencer.setItem(SequencerMachine.SLOT_STORAGE, driveWith(rex, 1.0));
                            sequencer.setItem(SequencerMachine.SLOT_DNA_INPUT, ItemStack.EMPTY);
                            assertFull(helper, sequencer, false, "with no tube");
                        })
                .thenSucceed();
    }

    /**
     * Two 40 % tubes on a drive with 90 %: the first run fills the entry, and in the same tick the
     * value says so for the tube that is left, also after a save and a load.
     */
    public static void theRunThatFillsAnEntrySaysSoForTheNextTube(GameTestHelper helper) {
        EntityType<?> rex = EntityInit.TYRANNOSAURUS_REX.get();
        SequencerBlockEntity sequencer =
                placePowered(helper, SECOND_MASTER, driveWith(rex, NINETY_PERCENT));
        ItemStack tube = rexTube();
        sequencer.setItem(SequencerMachine.SLOT_DNA_INPUT, tube.copyWithCount(2));
        assertFull(helper, sequencer, false, "before the first run");

        helper.startSequence()
                .thenWaitUntil(() ->
                        assertDna(
                                helper,
                                sequencer,
                                storageName(tube),
                                DriveData.FULL_HUNDREDTHS,
                                "after the first run"))
                .thenExecute(() -> {
                    helper.assertValueEqual(samples(sequencer), 1, "samples after the first run");
                    assertFull(helper, sequencer, true, "after the first run");
                    assertFull(
                            helper,
                            loadedFrom(helper, sequencer, saved(helper, sequencer)),
                            true,
                            "after a load");
                })
                .thenSucceed();
    }

    private static ItemStack driveWith(EntityType<?> species, double fraction) {
        ItemStack drive = new ItemStack(ItemInit.SSD.get());
        DriveData.EMPTY.withSample(dna(species, fraction)).saveTo(drive);
        return drive;
    }

    private static void assertFull(
            GameTestHelper helper, SequencerBlockEntity sequencer, boolean full, String when) {
        helper.assertValueEqual(
                sequencer.sequencerData().get(SequencerBlockEntity.DATA_SAMPLE_FULL),
                full ? 1 : 0,
                "the value of a sample whose entry is full, " + when);
    }
}
