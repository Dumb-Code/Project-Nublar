package net.dumbcode.projectnublar.gametest.machine;

import net.dumbcode.projectnublar.block.entity.SequencerBlockEntity;
import net.dumbcode.projectnublar.block.entity.SequencerMachine;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.Nullable;

/**
 * The GameTest of a pipe that only tests a transfer (F1.4 final fixes). Both loaders' item transfer
 * APIs write a proposed transfer into the slots and put the slots back when the transaction is
 * given up, so the Sequencer must act on slot contents only once they are there to stay.
 *
 * <p>The transfer APIs are loader classes. Each loader's entry point registers the test with its
 * own {@link Pipe}, under one id, so the test instance file works on both.
 */
public final class SequencerPipeGameTests {
    /** The test's id, which both loaders register. */
    public static final String TEST_ID = "apipethatonlytestschangesnothing";

    private static final BlockPos MASTER = new BlockPos(6, MachineFrameworkGameTests.FLOOR_Y, 6);

    /** The ticks after which the run has started and has made some progress. */
    private static final int MID_RUN_TICKS = 20;

    /** The ticks after a slot change by which the Sequencer has acted on it. */
    private static final int RULES_TICKS = 3;

    /** The bone meal, sugar and oak leaves that the pipe moves: fewer than a level's limit. */
    private static final int MATTER = 5;

    /** The water of one bucket, in mB. */
    private static final int BUCKET_MB = 1_000;

    private SequencerPipeGameTests() {
        throw new AssertionError("No instances");
    }

    /** What a pipe of another mod does, through the loader's item transfer API. */
    @FunctionalInterface
    public interface Pipe {
        /**
         * Takes one stack out and puts another in through the same lookup in one transaction.
         *
         * @param level the level
         * @param cell the cell of the machine, an absolute position
         * @param side the face of the cell, or null for a request without a face
         * @param take the stack to take out; empty for none
         * @param put the stack to put in; empty for none
         * @param commit true to keep the change, false to give it up
         * @return the number of items that moved, both ways together
         */
        int move(
                ServerLevel level,
                BlockPos cell,
                @Nullable Direction side,
                ItemStack take,
                ItemStack put,
                boolean commit);

        /** Requests the same transfer without specifying a face. */
        default int move(
                ServerLevel level, BlockPos cell, ItemStack take, ItemStack put, boolean commit) {
            return move(level, cell, null, take, put, commit);
        }
    }

    /**
     * A pipe at the master and at a part tests each ingredient during a run. The Sequencer refuses
     * a drive swap and a sample removal. The run continues and the four levels stay at zero until
     * the pipe commits the ingredients.
     *
     * @param helper the test's helper
     * @param pipe the loader's pipe
     */
    public static void aPipeThatOnlyTestsChangesNothing(GameTestHelper helper, Pipe pipe) {
        SequencerBlockEntity sequencer = SequencerGameTests.placeAssembled(helper, MASTER);
        MachineFrameworkGameTests.placeCreativeGenerator(helper, MASTER);
        ItemStack drive = new ItemStack(ItemInit.SSD.get());
        ItemStack sample = SequencerMachine.rigSample();
        sequencer.setItem(SequencerMachine.SLOT_STORAGE, drive.copy());
        sequencer.setItem(SequencerMachine.SLOT_DNA_INPUT, sample.copy());
        int[] before = new int[1];

        helper.startSequence()
                .thenExecuteAfter(
                        MID_RUN_TICKS,
                        () -> {
                            before[0] = progress(sequencer);
                            helper.assertTrue(before[0] > 0, "the run did not start");
                            for (BlockPos cell : new BlockPos[] {MASTER, MASTER.above()}) {
                                moveIngredients(helper, pipe, cell, false);
                                isRefused(helper, pipe, cell, drive, hardDrive());
                                isRefused(helper, pipe, cell, sample, ItemStack.EMPTY);
                                assertInputs(helper, sequencer, drive, sample);
                            }
                            assertLevels(helper, sequencer, 0, 0, "after the tests");
                            helper.assertValueEqual(
                                    progress(sequencer), before[0], "progress after the tests");
                        })
                .thenExecuteAfter(
                        RULES_TICKS,
                        () -> {
                            assertLevels(helper, sequencer, 0, 0, "some ticks after the tests");
                            helper.assertValueEqual(
                                    progress(sequencer),
                                    before[0] + RULES_TICKS,
                                    "progress some ticks after the tests");
                            moveIngredients(helper, pipe, MASTER, true);
                        })
                .thenExecuteAfter(
                        RULES_TICKS,
                        () ->
                                assertLevels(
                                        helper, sequencer, BUCKET_MB, MATTER, "after real moves"))
                .thenSucceed();
    }

    private static void moveIngredients(
            GameTestHelper helper, Pipe pipe, BlockPos cell, boolean commit) {
        moves(helper, pipe, cell, new ItemStack(Items.WATER_BUCKET), commit);
        moves(helper, pipe, cell, new ItemStack(Items.BONE_MEAL, MATTER), commit);
        moves(helper, pipe, cell, new ItemStack(Items.SUGAR, MATTER), commit);
        moves(helper, pipe, cell, new ItemStack(Items.OAK_LEAVES, MATTER), commit);
    }

    private static void moves(
            GameTestHelper helper, Pipe pipe, BlockPos cell, ItemStack put, boolean commit) {
        int moved =
                pipe.move(
                        helper.getLevel(), helper.absolutePos(cell), ItemStack.EMPTY, put, commit);
        helper.assertValueEqual(moved, put.getCount(), "insert " + put + " at " + cell);
    }

    private static void isRefused(
            GameTestHelper helper, Pipe pipe, BlockPos cell, ItemStack take, ItemStack put) {
        int moved = pipe.move(helper.getLevel(), helper.absolutePos(cell), take, put, false);
        helper.assertValueEqual(moved, 0, "pipe at " + cell + " took " + take + " or put " + put);
    }

    private static void assertInputs(
            GameTestHelper helper,
            SequencerBlockEntity sequencer,
            ItemStack drive,
            ItemStack sample) {
        helper.assertTrue(
                ItemStack.matches(sequencer.getItem(SequencerMachine.SLOT_STORAGE), drive),
                "the pipe changed the drive");
        helper.assertTrue(
                ItemStack.matches(sequencer.getItem(SequencerMachine.SLOT_DNA_INPUT), sample),
                "the pipe changed the sample");
    }

    private static ItemStack hardDrive() {
        return new ItemStack(ItemInit.HARD_DRIVE.get());
    }

    private static int progress(SequencerBlockEntity sequencer) {
        return sequencer.tasks().get(SequencerMachine.SEQUENCE_TASK).progressTicks();
    }

    private static void assertLevels(
            GameTestHelper helper,
            SequencerBlockEntity sequencer,
            int waterMb,
            int matter,
            String when) {
        ContainerData data = sequencer.sequencerData();
        helper.assertValueEqual(
                data.get(SequencerBlockEntity.DATA_WATER_LEVEL), waterMb, "water " + when);
        helper.assertValueEqual(
                data.get(SequencerBlockEntity.DATA_BONE_MATTER_LEVEL),
                matter,
                "bone matter " + when);
        helper.assertValueEqual(
                data.get(SequencerBlockEntity.DATA_SUGAR_LEVEL), matter, "sugar " + when);
        helper.assertValueEqual(
                data.get(SequencerBlockEntity.DATA_PLANT_MATTER_LEVEL),
                matter,
                "plant matter " + when);
    }
}
