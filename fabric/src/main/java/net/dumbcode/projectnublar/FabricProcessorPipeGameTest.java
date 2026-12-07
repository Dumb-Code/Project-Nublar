package net.dumbcode.projectnublar;

import java.util.List;
import net.dumbcode.projectnublar.gametest.machine.ProcessorFixtures;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.material.Fluids;

/** Checks real sided pipe transfers into Processor master and part cells on Fabric. */
final class FabricProcessorPipeGameTest {
    private FabricProcessorPipeGameTest() {
        throw new AssertionError();
    }

    static void checkPipeWater(GameTestHelper helper) {
        var master = new BlockPos(4, 1, 4);
        var machine = ProcessorFixtures.place(helper, master);
        var level = helper.getLevel();
        var water = FluidVariant.of(Fluids.WATER);
        var bottom = FluidStorage.SIDED.find(level, helper.absolutePos(master), Direction.UP);
        var top = FluidStorage.SIDED.find(level, helper.absolutePos(master.above()), Direction.UP);
        helper.assertTrue(bottom != null && top != null, "missing pipe storage at master or part");

        try (var tx = Transaction.openOuter()) {
            helper.assertValueEqual(bottom.insert(water, 81_000, tx), 81_000L, "bucket droplets");
            helper.assertValueEqual(machine.waterMb(), 1000, "bucket in tank before abort");
        }
        helper.assertValueEqual(machine.waterMb(), 0, "aborted bucket amount");
        helper.assertTrue(
                machine.getFluidTank().getFluid(0) == Fluids.EMPTY, "aborted bucket fluid");

        try (var outer = Transaction.openOuter()) {
            try (var inner = outer.openNested()) {
                helper.assertValueEqual(bottom.insert(water, 81, inner), 81L, "master insert");
                helper.assertValueEqual(top.insert(water, 81, inner), 81L, "part insert");
                inner.commit();
            }
            helper.assertValueEqual(machine.waterMb(), 2, "nested inserts before outer abort");
        }
        helper.assertValueEqual(machine.waterMb(), 0, "outer abort across both pipe connections");

        try (var tx = Transaction.openOuter()) {
            helper.assertValueEqual(bottom.insert(water, 80, tx), 0L, "sub-mB insert");
            helper.assertValueEqual(
                    top.insert(FluidVariant.of(Fluids.LAVA), 81_000, tx), 0L, "lava");
            tx.commit();
        }
        helper.assertValueEqual(machine.waterMb(), 0, "rejected inserts");
        try (var tx = Transaction.openOuter()) {
            helper.assertValueEqual(bottom.insert(water, 81_000, tx), 81_000L, "master bucket");
            tx.commit();
        }
        helper.assertValueEqual(machine.waterMb(), 1000, "master fill in mB");
        try (var tx = Transaction.openOuter()) {
            helper.assertValueEqual(top.insert(water, 161, tx), 81L, "one whole mB");
            helper.assertValueEqual(machine.waterMb(), 1001, "partial fill in mB");
        }
        helper.assertValueEqual(machine.waterMb(), 1000, "rollback to previous amount");
        helper.assertTrue(machine.getFluidTank().getFluid(0) == Fluids.WATER, "rollback to water");
        try (var tx = Transaction.openOuter()) {
            helper.assertValueEqual(top.insert(water, 81_000, tx), 81_000L, "part bucket");
            helper.assertValueEqual(bottom.insert(water, 81_000, tx), 0L, "full tank");
            helper.assertValueEqual(top.extract(water, 81_000, tx), 0L, "insert-only tank");
            tx.commit();
        }
        helper.assertValueEqual(machine.waterMb(), 2000, "both buckets in mB");
        var view = top.iterator().next();
        helper.assertValueEqual(view.getAmount(), 162_000L, "stored droplets");
        helper.assertValueEqual(view.getCapacity(), 162_000L, "capacity in droplets");

        checkHalfBuiltMachine(helper, master.east(4));
        helper.succeed();
    }

    private static void checkHalfBuiltMachine(GameTestHelper helper, BlockPos base) {
        var partial = ProcessorFixtures.placeParts(helper, base, 2);
        var water = FluidVariant.of(Fluids.WATER);
        for (var cell : List.of(base, base.above())) {
            var storage =
                    FluidStorage.SIDED.find(
                            helper.getLevel(), helper.absolutePos(cell), Direction.UP);
            try (var tx = Transaction.openOuter()) {
                helper.assertTrue(
                        storage == null || storage.insert(water, 81_000, tx) == 0,
                        "half-built machine accepted water at " + cell);
                tx.commit();
            }
        }
        helper.assertValueEqual(partial.waterMb(), 0, "half-built tank");
    }
}
