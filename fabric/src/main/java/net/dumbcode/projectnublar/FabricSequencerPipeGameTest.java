package net.dumbcode.projectnublar;

import net.dumbcode.projectnublar.block.entity.SequencerBlockEntity;
import net.dumbcode.projectnublar.block.entity.SequencerMachine;
import net.dumbcode.projectnublar.gametest.machine.SequencerGameTests;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.fluid.base.SingleFluidStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageUtil;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluids;

/**
 * Checks on Fabric that a pipe fills a Sequencer with water through its master and through a part
 * cell. Each check reads both ends: the Sequencer's level and the tank that the water comes from.
 */
final class FabricSequencerPipeGameTest {
    /** The master cell of the finished Sequencer. */
    private static final BlockPos MASTER = new BlockPos(6, 1, 6);

    /** The master cell of the Sequencer with only its base. */
    private static final BlockPos HALF_BUILT = new BlockPos(12, 1, 6);

    /** One bucket, 1,000 mB, in droplets. */
    private static final long BUCKET = 81_000;

    /** The water of the source tank at the start: four buckets. */
    private static final long FOUR_BUCKETS = 324_000;

    private FabricSequencerPipeGameTest() {
        throw new AssertionError("No instances");
    }

    /** The pipe test of the Sequencer; {@code ProjectNublarFabric} registers it. */
    static void checkPipeWater(GameTestHelper helper) {
        SequencerBlockEntity sequencer = SequencerGameTests.placeAssembled(helper, MASTER);
        // A Diamond Tank Upgrade holds 2,500 mB.
        sequencer.setItem(
                SequencerMachine.SLOT_TANK, new ItemStack(ItemInit.DIAMOND_TANK_UPGRADE.get()));
        SingleFluidStorage source = SingleFluidStorage.withFixedCapacity(FOUR_BUCKETS, () -> {});
        source.variant = FluidVariant.of(Fluids.WATER);
        source.amount = FOUR_BUCKETS;
        Storage<FluidVariant> master = pipeAt(helper, MASTER);
        Storage<FluidVariant> part = pipeAt(helper, MASTER.above());
        helper.assertTrue(master != null && part != null, "no fluid storage at master or part");

        move(helper, source, master, BUCKET, false, BUCKET);
        assertWater(helper, sequencer, 0, source, FOUR_BUCKETS, "after an aborted transfer");

        move(helper, source, master, 80, true, 0);
        assertWater(helper, sequencer, 0, source, FOUR_BUCKETS, "after less than 1 mB");

        move(helper, source, master, BUCKET, true, BUCKET);
        assertWater(helper, sequencer, 1_000, source, 243_000, "after a bucket at the master");

        move(helper, source, part, BUCKET, true, BUCKET);
        assertWater(helper, sequencer, 2_000, source, 162_000, "after a bucket at a part");

        move(helper, source, master, BUCKET, true, 40_500);
        assertWater(helper, sequencer, 2_500, source, 121_500, "after a bucket above the limit");

        move(helper, source, part, BUCKET, true, 0);
        move(helper, master, source, BUCKET, true, 0);
        move(helper, part, source, BUCKET, true, 0);
        assertWater(helper, sequencer, 2_500, source, 121_500, "after a pull at a full tank");

        SequencerBlockEntity halfBuilt = SequencerGameTests.placeBaseOnly(helper, HALF_BUILT);
        Storage<FluidVariant> base = pipeAt(helper, HALF_BUILT);
        if (base != null) {
            move(helper, source, base, BUCKET, true, 0);
        }
        assertWater(helper, halfBuilt, 0, source, 121_500, "of an unfinished Sequencer");
        helper.succeed();
    }

    private static Storage<FluidVariant> pipeAt(GameTestHelper helper, BlockPos cell) {
        return FluidStorage.SIDED.find(helper.getLevel(), helper.absolutePos(cell), Direction.UP);
    }

    /** Moves water as a pipe does, and checks how many droplets the move reports. */
    private static void move(
            GameTestHelper helper,
            Storage<FluidVariant> from,
            Storage<FluidVariant> to,
            long droplets,
            boolean commit,
            long expected) {
        try (Transaction transaction = Transaction.openOuter()) {
            long moved = StorageUtil.move(from, to, fluid -> true, droplets, transaction);
            helper.assertValueEqual(moved, expected, "droplets moved of " + droplets);
            if (commit) {
                transaction.commit();
            }
        }
    }

    private static void assertWater(
            GameTestHelper helper,
            SequencerBlockEntity sequencer,
            int levelMb,
            SingleFluidStorage source,
            long sourceDroplets,
            String when) {
        helper.assertValueEqual(
                sequencer.sequencerData().get(SequencerBlockEntity.DATA_WATER_LEVEL),
                levelMb,
                "mB in the Sequencer " + when);
        helper.assertValueEqual(source.amount, sourceDroplets, "droplets in the source " + when);
    }
}
