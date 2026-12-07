package net.dumbcode.projectnublar.gametest.machine;

import net.dumbcode.projectnublar.block.entity.SequencerBlockEntity;
import net.dumbcode.projectnublar.block.entity.SequencerMachine;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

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
         * Takes one stack out of the machine at a cell and puts another one in, in one transaction,
         * with no block face.
         *
         * @param level the level
         * @param cell the cell of the machine, an absolute position
         * @param take the stack to take out; empty for none
         * @param put the stack to put in; empty for none
         * @param commit true to keep the change, false to give it up
         * @return the number of items that moved, both ways together
         */
        int move(ServerLevel level, BlockPos cell, ItemStack take, ItemStack put, boolean commit);
    }

    /**
     * A pipe at the master cell, then one at a part cell, tests a transfer of each ingredient, a
     * swap of the drive and a take-out of the sample, and gives each up, in the middle of a run:
     * the four levels stay 0, also after the next ticks, and the run goes on from where it was. The
     * same ingredients, moved for good, then fill the levels.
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
                                move(helper, pipe, cell, drive, hardDrive(), false);
                                move(helper, pipe, cell, sample, ItemStack.EMPTY, false);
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
        move(helper, pipe, cell, ItemStack.EMPTY, new ItemStack(Items.WATER_BUCKET), commit);
        move(helper, pipe, cell, ItemStack.EMPTY, new ItemStack(Items.BONE_MEAL, MATTER), commit);
        move(helper, pipe, cell, ItemStack.EMPTY, new ItemStack(Items.SUGAR, MATTER), commit);
        move(helper, pipe, cell, ItemStack.EMPTY, new ItemStack(Items.OAK_LEAVES, MATTER), commit);
    }

    /** Moves the two stacks through the pipe and checks that the Sequencer took part in full. */
    private static void move(
            GameTestHelper helper,
            Pipe pipe,
            BlockPos cell,
            ItemStack take,
            ItemStack put,
            boolean commit) {
        int moved = pipe.move(helper.getLevel(), helper.absolutePos(cell), take, put, commit);
        helper.assertValueEqual(
                moved,
                take.getCount() + put.getCount(),
                "items that the pipe at " + cell + " moved: out " + take + ", in " + put);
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
