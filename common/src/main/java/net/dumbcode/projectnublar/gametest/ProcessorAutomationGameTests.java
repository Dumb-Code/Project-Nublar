package net.dumbcode.projectnublar.gametest;

import static net.dumbcode.projectnublar.block.entity.ProcessorBlockEntity.OUTPUT_SLOT_COUNT;
import static net.dumbcode.projectnublar.block.entity.ProcessorBlockEntity.OUTPUT_SLOT_START;
import static net.dumbcode.projectnublar.block.entity.ProcessorBlockEntity.SLOT_CHIP_UPGRADE;
import static net.dumbcode.projectnublar.block.entity.ProcessorBlockEntity.SLOT_FILTER;
import static net.dumbcode.projectnublar.block.entity.ProcessorBlockEntity.SLOT_INPUT;
import static net.dumbcode.projectnublar.block.entity.ProcessorBlockEntity.SLOT_TANK_UPGRADE;
import static net.dumbcode.projectnublar.block.entity.ProcessorBlockEntity.SLOT_TEST_TUBE;
import static net.dumbcode.projectnublar.block.entity.ProcessorBlockEntity.SLOT_WATER;
import static net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests.placeHopper;

import net.blay09.mods.balm.Balm;
import net.blay09.mods.balm.platform.capabilities.CommonCapabilities;
import net.blay09.mods.balm.platform.fluid.FluidTank;
import net.dumbcode.projectnublar.api.fossil.FossilPiece;
import net.dumbcode.projectnublar.api.fossil.Quality;
import net.dumbcode.projectnublar.block.entity.ProcessorMachine;
import net.dumbcode.projectnublar.gametest.machine.ProcessorFixtures;
import net.dumbcode.projectnublar.item.FossilItem;
import net.dumbcode.projectnublar.registry.DataComponentInit;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;

/** Server tests for the Processor's outside inventory, tank, creative items and rig command. */
public final class ProcessorAutomationGameTests {
    private static final BlockPos MASTER = new BlockPos(4, 1, 4);
    private static final BlockPos FAR_CORNER = MASTER.west().south().above(2);
    private static final int RUNS = 10;
    private static final int HOPPER_REFUSAL_TICKS = 40;
    private static final int BUCKET_MB = 1000;

    private ProcessorAutomationGameTests() {
        throw new AssertionError("No instances");
    }

    /** Two feeding hoppers and one collecting hopper process ten fossils without player input. */
    public static void aHopperChainRunsTenRunsWithNoPlayer(GameTestHelper helper) {
        var machine = ProcessorFixtures.place(helper, MASTER);
        machine.setItem(SLOT_FILTER, new ItemStack(ItemInit.IRON_FILTER.get()));
        machine.setItem(SLOT_TANK_UPGRADE, new ItemStack(ItemInit.DIAMOND_TANK_UPGRADE.get()));
        machine.getFluidTank().fill(0, Fluids.WATER, 8000, false);
        ProcessorFixtures.power(helper, MASTER);
        placeHopper(helper, MASTER.north(), Direction.SOUTH).setItem(0, skull(RUNS));
        placeHopper(helper, MASTER.west().north(), Direction.SOUTH)
                .setItem(0, new ItemStack(ItemInit.TEST_TUBE_ITEM.get(), RUNS));
        placeHopper(helper, MASTER.west().below(), Direction.NORTH);
        BlockPos chestPos = MASTER.west().below().north();
        helper.setBlock(chestPos, Blocks.CHEST);
        var chest = helper.getBlockEntity(chestPos, ChestBlockEntity.class);
        helper.succeedWhen(() -> {
            int tubes = 0;
            for (int slot = 0; slot < chest.getContainerSize(); slot++) {
                var stack = chest.getItem(slot);
                if (stack.is(ItemInit.TEST_TUBE_ITEM.get())
                        && stack.has(DataComponentInit.DNA_DATA.get())) {
                    tubes += stack.getCount();
                }
            }
            helper.assertValueEqual(tubes, RUNS, "DNA tubes delivered to chest");
            for (int i = 0; i < OUTPUT_SLOT_COUNT; i++) {
                helper.assertTrue(
                        !machine.getItem(OUTPUT_SLOT_START + i).is(ItemInit.TEST_TUBE_ITEM.get()),
                        "tube left in output grid");
            }
        });
    }

    /** A side hopper supplies both items and a lower hopper collects the spent bucket. */
    public static void aHopperFeedsAFilterAndAWaterBucket(GameTestHelper helper) {
        var machine = ProcessorFixtures.place(helper, MASTER);
        var feed = placeHopper(helper, MASTER.north(), Direction.SOUTH);
        feed.setItem(0, new ItemStack(ItemInit.IRON_FILTER.get()));
        feed.setItem(1, new ItemStack(Items.WATER_BUCKET));
        var lower = placeHopper(helper, MASTER.below(), Direction.NORTH);
        helper.succeedWhen(() -> {
            helper.assertTrue(
                    machine.getItem(SLOT_FILTER).is(ItemInit.IRON_FILTER.get()), "missing filter");
            helper.assertValueEqual(machine.waterMb(), BUCKET_MB, "water from hopper");
            helper.assertValueEqual(lower.countItem(Items.BUCKET), 1, "empty bucket collected");
        });
    }

    /** A reverted slot write leaves the tank empty, and a retained bucket fills it next tick. */
    public static void bucketWaterTransfersOnlyOnTheNextTick(GameTestHelper helper) {
        var machine = ProcessorFixtures.place(helper, MASTER);
        machine.setItem(SLOT_WATER, new ItemStack(Items.WATER_BUCKET));
        helper.assertValueEqual(machine.waterMb(), 0, "water before the slot write is reverted");
        machine.setItem(SLOT_WATER, ItemStack.EMPTY);
        helper.runAfterDelay(
                1,
                () -> {
                    helper.assertValueEqual(
                            machine.waterMb(), 0, "water after a reverted slot write");
                    machine.setItem(SLOT_WATER, new ItemStack(Items.WATER_BUCKET));
                    helper.assertValueEqual(machine.waterMb(), 0, "water in the insertion tick");
                    helper.assertTrue(
                            machine.getItem(SLOT_WATER).is(Items.WATER_BUCKET),
                            "bucket consumed early");
                });
        helper.runAfterDelay(
                2,
                () -> {
                    helper.assertValueEqual(machine.waterMb(), BUCKET_MB, "water on the next tick");
                    helper.assertTrue(
                            machine.getItem(SLOT_WATER).is(Items.BUCKET), "missing empty bucket");
                    helper.succeed();
                });
    }

    /** A lower hopper that can collect a by-product leaves a waiting full bucket alone. */
    public static void aWaitingWaterBucketDoesNotLeave(GameTestHelper helper) {
        var machine = ProcessorFixtures.place(helper, MASTER);
        machine.getFluidTank().fill(0, Fluids.WATER, machine.tankMb(), false);
        machine.setItem(SLOT_WATER, new ItemStack(Items.WATER_BUCKET));
        machine.setItem(OUTPUT_SLOT_START, new ItemStack(Items.SAND));
        var lower = placeHopper(helper, MASTER.below(), Direction.NORTH);
        helper.runAfterDelay(
                HOPPER_REFUSAL_TICKS,
                () -> {
                    helper.assertValueEqual(lower.countItem(Items.SAND), 1, "by-product collected");
                    helper.assertTrue(
                            machine.getItem(SLOT_WATER).is(Items.WATER_BUCKET),
                            "waiting bucket removed");
                    helper.succeed();
                });
    }

    /** A collecting hopper can reach the grid but leaves both inputs in place. */
    public static void aHopperCannotTakeTheFossilOrTheEmptyTube(GameTestHelper helper) {
        var machine = ProcessorFixtures.place(helper, MASTER);
        machine.setItem(SLOT_INPUT, skull(1));
        machine.setItem(SLOT_TEST_TUBE, new ItemStack(ItemInit.TEST_TUBE_ITEM.get()));
        machine.setItem(OUTPUT_SLOT_START, new ItemStack(Items.GRAVEL));
        var lower = placeHopper(helper, MASTER.below(), Direction.NORTH);
        helper.runAfterDelay(
                HOPPER_REFUSAL_TICKS,
                () -> {
                    helper.assertValueEqual(
                            lower.countItem(Items.GRAVEL), 1, "by-product collected");
                    helper.assertTrue(
                            machine.getItem(SLOT_INPUT).is(ItemInit.FOSSIL_ITEM.get()),
                            "fossil removed");
                    helper.assertTrue(
                            machine.getItem(SLOT_TEST_TUBE).is(ItemInit.TEST_TUBE_ITEM.get()),
                            "tube removed");
                    helper.succeed();
                });
    }

    /** A feeding hopper keeps both upgrades even while it successfully inserts a tube. */
    public static void aHopperCannotFeedAnUpgradeSlot(GameTestHelper helper) {
        var machine = ProcessorFixtures.place(helper, MASTER);
        var feed = placeHopper(helper, MASTER.north(), Direction.SOUTH);
        feed.setItem(0, new ItemStack(ItemInit.DIAMOND_TANK_UPGRADE.get()));
        feed.setItem(1, new ItemStack(ItemInit.DIAMOND_COMPUTER_CHIP.get()));
        feed.setItem(2, new ItemStack(ItemInit.TEST_TUBE_ITEM.get()));
        helper.runAfterDelay(
                HOPPER_REFUSAL_TICKS,
                () -> {
                    helper.assertTrue(
                            machine.getItem(SLOT_TEST_TUBE).is(ItemInit.TEST_TUBE_ITEM.get()),
                            "tube not inserted");
                    helper.assertTrue(
                            machine.getItem(SLOT_TANK_UPGRADE).isEmpty()
                                    && machine.getItem(SLOT_CHIP_UPGRADE).isEmpty(),
                            "hopper installed an upgrade");
                    helper.assertValueEqual(
                            feed.countItem(ItemInit.DIAMOND_TANK_UPGRADE.get()),
                            1,
                            "tank retained");
                    helper.assertValueEqual(
                            feed.countItem(ItemInit.DIAMOND_COMPUTER_CHIP.get()),
                            1,
                            "chip retained");
                    helper.succeed();
                });
    }

    /** A pipe lookup on the far corner fills the master and stops at capacity. */
    public static void waterEntersThroughAnyCell(GameTestHelper helper) {
        var machine = ProcessorFixtures.place(helper, MASTER);
        FluidTank pipe = pipeAt(helper, FAR_CORNER);
        int capacity = machine.tankMb();
        helper.assertValueEqual(
                pipe.fill(0, Fluids.WATER, capacity + BUCKET_MB, false),
                capacity,
                "water accepted through far corner");
        helper.assertValueEqual(
                pipe.fill(0, Fluids.WATER, BUCKET_MB, false), 0, "water accepted when full");
        helper.assertValueEqual(machine.waterMb(), capacity, "water in master");
        helper.succeed();
    }

    /** A working pipe cannot fill the tank with lava. */
    public static void onlyWaterEnters(GameTestHelper helper) {
        var machine = ProcessorFixtures.place(helper, MASTER);
        var pipe = pipeAt(helper, MASTER);
        helper.assertValueEqual(pipe.fill(0, Fluids.LAVA, BUCKET_MB, false), 0, "lava accepted");
        helper.assertValueEqual(machine.waterMb(), 0, "tank after lava offer");
        helper.assertValueEqual(
                pipe.fill(0, Fluids.WATER, BUCKET_MB, false), BUCKET_MB, "water accepted");
        helper.succeed();
    }

    /** A base rejects a hopper, a pipe and an adjacent generator. */
    public static void anUnfinishedProcessorTakesNothing(GameTestHelper helper) {
        var machine = ProcessorFixtures.placeParts(helper, MASTER, 1);
        var feed = placeHopper(helper, MASTER.north(), Direction.SOUTH);
        feed.setItem(0, skull(1));
        ProcessorFixtures.power(helper, MASTER);
        helper.assertValueEqual(
                pipeAt(helper, FAR_CORNER).fill(0, Fluids.WATER, BUCKET_MB, false),
                0,
                "water accepted by base");
        helper.runAfterDelay(
                HOPPER_REFUSAL_TICKS,
                () -> {
                    helper.assertValueEqual(machine.waterMb(), 0, "water in base");
                    helper.assertValueEqual(
                            machine.getEnergyStorage().getEnergy(), 0, "energy in base");
                    helper.assertTrue(
                            machine.getItem(SLOT_INPUT).isEmpty(), "base accepted fossil");
                    helper.assertValueEqual(
                            feed.countItem(ItemInit.FOSSIL_ITEM.get()), 1, "fossil retained");
                    helper.succeed();
                });
    }

    /** The assembled item places all four parts with full energy and an empty tank. */
    public static void theCreativeItemPlacesAFullProcessor(GameTestHelper helper) {
        var machine = ProcessorFixtures.place(helper, MASTER);
        helper.assertValueEqual(ProcessorFixtures.parts(machine), 0b1111, "four parts");
        helper.assertValueEqual(
                machine.getEnergyStorage().getEnergy(),
                machine.getEnergyStorage().getCapacity(),
                "energy");
        helper.assertValueEqual(machine.waterMb(), 0, "water");
        helper.succeed();
    }

    /** Checks that the max-upgraded item fills the Netherite Tank and installs a Diamond chip. */
    public static void theMaxUpgradedItemHasADiamondTankAChipAndFullWater(GameTestHelper helper) {
        var machine = ProcessorFixtures.placeMaxUpgraded(helper, MASTER);
        helper.assertValueEqual(
                machine.tier(ProcessorMachine.TANK_UPGRADE), 4, "netherite tank tier");
        helper.assertValueEqual(
                machine.tier(ProcessorMachine.CHIP_UPGRADE), 3, "diamond chip tier");
        helper.assertValueEqual(machine.waterMb(), 12_000, "full upgraded tank");
        helper.succeed();
    }

    /** The real rig command stocks four extractions and starts the task on its own charge. */
    public static void rigFillsTheProcessor(GameTestHelper helper) {
        var machine = ProcessorFixtures.place(helper, MASTER);
        machine.getEnergyStorage().setEnergy(0);
        var level = helper.getLevel();
        var server = level.getServer();
        var source =
                server.createCommandSourceStack()
                        .withLevel(level)
                        .withPosition(Vec3.atCenterOf(helper.absolutePos(MASTER)))
                        .withSuppressedOutput();
        server.getCommands().performPrefixedCommand(source, "projectnublar machine rig processor");
        var fossils = machine.getItem(SLOT_INPUT);
        helper.assertValueEqual(fossils.getCount(), 4, "rig fossils");
        helper.assertTrue(
                FossilItem.species(fossils) == EntityInit.TYRANNOSAURUS_REX.get()
                        && FossilItem.piece(fossils) == FossilPiece.TYRANNOSAURUS_SKULL
                        && FossilItem.quality(fossils) == Quality.PRISTINE,
                "rig fossil sample");
        var tubes = machine.getItem(SLOT_TEST_TUBE);
        helper.assertTrue(
                ItemStack.isSameItemSameComponents(
                        tubes, new ItemStack(ItemInit.TEST_TUBE_ITEM.get())),
                "rig tubes are not empty test tubes");
        helper.assertValueEqual(tubes.getCount(), 4, "rig tubes");
        helper.assertTrue(
                machine.getItem(SLOT_FILTER).is(ItemInit.IRON_FILTER.get()), "rig filter");
        helper.assertValueEqual(machine.waterMb(), machine.tankMb(), "rig water");
        helper.assertValueEqual(
                machine.getEnergyStorage().getEnergy(),
                machine.getEnergyStorage().getCapacity(),
                "rig energy");
        helper.succeedWhen(() ->
                helper.assertTrue(
                        ProcessorFixtures.progress(machine) > 0, "rig did not start the task"));
    }

    private static FluidTank pipeAt(GameTestHelper helper, BlockPos pos) {
        var cell = helper.getBlockEntity(pos, BlockEntity.class);
        var tank =
                Balm.capabilities()
                        .getCapability(cell, Direction.UP, CommonCapabilities.FLUID_TANK);
        helper.assertTrue(tank != null, "no fluid capability at " + pos);
        return tank;
    }

    private static ItemStack skull(int count) {
        return FossilItem.pristineRexSkull().copyWithCount(count);
    }
}
