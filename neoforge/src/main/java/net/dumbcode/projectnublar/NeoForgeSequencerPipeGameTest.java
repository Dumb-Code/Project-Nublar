package net.dumbcode.projectnublar;

import net.dumbcode.projectnublar.block.entity.SequencerBlockEntity;
import net.dumbcode.projectnublar.block.entity.SequencerMachine;
import net.dumbcode.projectnublar.gametest.machine.SequencerGameTests;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.ResourceHandlerUtil;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.fluid.FluidStacksResourceHandler;
import net.neoforged.neoforge.transfer.transaction.Transaction;

/**
 * Checks on NeoForge that a pipe fills a Sequencer with water through its master and through a part
 * cell. Each check reads both ends: the Sequencer's level and the tank that the water comes from.
 * The smallest amount of a NeoForge pipe is 1 mB, so there is no smaller one to test.
 */
final class NeoForgeSequencerPipeGameTest {
    /** The master cell of the finished Sequencer. */
    private static final BlockPos MASTER = new BlockPos(6, 1, 6);

    /** The master cell of the Sequencer with only its base. */
    private static final BlockPos HALF_BUILT = new BlockPos(12, 1, 6);

    private static final int BUCKET_MB = 1_000;

    /** The water of the source tank at the start: four buckets. */
    private static final int FOUR_BUCKETS_MB = 4_000;

    private NeoForgeSequencerPipeGameTest() {
        throw new AssertionError("No instances");
    }

    /** The pipe test of the Sequencer; {@code ProjectNublarNeoForge} registers it. */
    static void checkPipeWater(GameTestHelper helper) {
        SequencerBlockEntity sequencer = SequencerGameTests.placeAssembled(helper, MASTER);
        // A Diamond Tank Upgrade holds 2,500 mB.
        sequencer.setItem(
                SequencerMachine.SLOT_TANK, new ItemStack(ItemInit.DIAMOND_TANK_UPGRADE.get()));
        FluidStacksResourceHandler source = new FluidStacksResourceHandler(1, FOUR_BUCKETS_MB);
        source.set(0, FluidResource.of(Fluids.WATER), FOUR_BUCKETS_MB);
        ResourceHandler<FluidResource> master = pipeAt(helper, MASTER);
        ResourceHandler<FluidResource> part = pipeAt(helper, MASTER.above());
        helper.assertTrue(master != null && part != null, "no fluid handler at master or part");

        move(helper, source, master, false, BUCKET_MB);
        assertWater(helper, sequencer, 0, source, FOUR_BUCKETS_MB, "after an aborted transfer");

        move(helper, source, master, true, BUCKET_MB);
        assertWater(helper, sequencer, 1_000, source, 3_000, "after a bucket at the master");

        move(helper, source, part, true, BUCKET_MB);
        assertWater(helper, sequencer, 2_000, source, 2_000, "after a bucket at a part");

        move(helper, source, master, true, 500);
        assertWater(helper, sequencer, 2_500, source, 1_500, "after a bucket above the limit");

        move(helper, source, part, true, 0);
        move(helper, master, source, true, 0);
        move(helper, part, source, true, 0);
        assertWater(helper, sequencer, 2_500, source, 1_500, "after a pull at a full tank");

        SequencerBlockEntity halfBuilt = SequencerGameTests.placeBaseOnly(helper, HALF_BUILT);
        ResourceHandler<FluidResource> base = pipeAt(helper, HALF_BUILT);
        if (base != null) {
            move(helper, source, base, true, 0);
        }
        assertWater(helper, halfBuilt, 0, source, 1_500, "of an unfinished Sequencer");
        helper.succeed();
    }

    private static ResourceHandler<FluidResource> pipeAt(GameTestHelper helper, BlockPos cell) {
        return helper.getLevel()
                .getCapability(Capabilities.Fluid.BLOCK, helper.absolutePos(cell), Direction.UP);
    }

    /** Moves one bucket as a pipe does, and checks how many mB the move reports. */
    private static void move(
            GameTestHelper helper,
            ResourceHandler<FluidResource> from,
            ResourceHandler<FluidResource> to,
            boolean commit,
            int expectedMb) {
        try (Transaction transaction = Transaction.openRoot()) {
            int moved = ResourceHandlerUtil.move(from, to, fluid -> true, BUCKET_MB, transaction);
            helper.assertValueEqual(moved, expectedMb, "mB moved of a bucket");
            if (commit) {
                transaction.commit();
            }
        }
    }

    private static void assertWater(
            GameTestHelper helper,
            SequencerBlockEntity sequencer,
            int levelMb,
            FluidStacksResourceHandler source,
            int sourceMb,
            String when) {
        helper.assertValueEqual(
                sequencer.sequencerData().get(SequencerBlockEntity.DATA_WATER_LEVEL),
                levelMb,
                "mB in the Sequencer " + when);
        helper.assertValueEqual(source.getAmountAsInt(0), sourceMb, "mB in the source " + when);
    }
}
