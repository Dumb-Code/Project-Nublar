package net.dumbcode.projectnublar;

import java.util.List;
import net.dumbcode.projectnublar.gametest.machine.ProcessorFixtures;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;

/** Checks real sided pipe transfers into Processor master and part cells on NeoForge. */
final class NeoForgeProcessorPipeGameTest {
    private NeoForgeProcessorPipeGameTest() {
        throw new AssertionError();
    }

    static void checkPipeWater(GameTestHelper helper) {
        var master = new BlockPos(4, 1, 4);
        var machine = ProcessorFixtures.place(helper, master);
        var level = helper.getLevel();
        var water = FluidResource.of(Fluids.WATER);
        var bottom =
                level.getCapability(
                        Capabilities.Fluid.BLOCK, helper.absolutePos(master), Direction.UP);
        var top =
                level.getCapability(
                        Capabilities.Fluid.BLOCK, helper.absolutePos(master.above()), Direction.UP);
        helper.assertTrue(bottom != null && top != null, "missing pipe storage at master or part");

        try (var tx = Transaction.openRoot()) {
            helper.assertValueEqual(bottom.insert(water, 1000, tx), 1000, "bucket in mB");
            helper.assertValueEqual(machine.waterMb(), 1000, "bucket in tank before abort");
        }
        helper.assertValueEqual(machine.waterMb(), 0, "aborted bucket amount");
        helper.assertTrue(
                machine.getFluidTank().getFluid(0) == Fluids.EMPTY, "aborted bucket fluid");
        try (var tx = Transaction.openRoot()) {
            helper.assertValueEqual(top.insert(FluidResource.of(Fluids.LAVA), 1000, tx), 0, "lava");
            helper.assertValueEqual(bottom.insert(water, 1000, tx), 1000, "master bucket");
            tx.commit();
        }
        helper.assertValueEqual(machine.waterMb(), 1000, "master fill in mB");
        try (var tx = Transaction.openRoot()) {
            helper.assertValueEqual(top.insert(water, 1000, tx), 1000, "part bucket");
            helper.assertValueEqual(bottom.insert(water, 1000, tx), 0, "full tank");
            helper.assertValueEqual(top.extract(water, 1000, tx), 0, "insert-only tank");
            tx.commit();
        }
        helper.assertValueEqual(machine.waterMb(), 2000, "both buckets in mB");

        var base = master.east(4);
        var partial = ProcessorFixtures.placeParts(helper, base, 2);
        for (var cell : List.of(base, base.above())) {
            var storage =
                    level.getCapability(
                            Capabilities.Fluid.BLOCK, helper.absolutePos(cell), Direction.UP);
            try (var tx = Transaction.openRoot()) {
                helper.assertTrue(
                        storage == null || storage.insert(water, 1000, tx) == 0,
                        "half-built machine accepted water at " + cell);
                tx.commit();
            }
        }
        helper.assertValueEqual(partial.waterMb(), 0, "half-built tank");
        helper.succeed();
    }
}
