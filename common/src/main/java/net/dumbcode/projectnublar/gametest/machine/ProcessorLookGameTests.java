package net.dumbcode.projectnublar.gametest.machine;

import java.util.List;
import net.dumbcode.projectnublar.block.entity.ProcessorBlockEntity;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.TagValueInput;

/** Both loaders' checks for the Processor's idle renderer, input picture and water meter. */
public final class ProcessorLookGameTests {
    private static final BlockPos MASTER = new BlockPos(4, 1, 4);
    private static final int SETTLE_TICKS = 5;
    private static final int IDLE_TICKS = 100;

    private ProcessorLookGameTests() {
        throw new AssertionError("No instances");
    }

    /** Checks a half tank and a capacity upgrade through the real update tag. */
    public static void theWaterLevelIsInTheUpdateTag(GameTestHelper helper) {
        var machine = ProcessorFixtures.place(helper, MASTER);
        fill(machine, machine.tankMb() / 2);
        assertSynced(helper, machine, 16);
        machine.setItem(
                ProcessorBlockEntity.SLOT_TANK_UPGRADE,
                new ItemStack(ItemInit.GOLD_TANK_UPGRADE.get()));
        assertSynced(helper, machine, 8);
        helper.succeed();
    }

    /** Checks one update across a level boundary and none within the same level. */
    public static void theWaterLevelSyncsOnlyWhenItChanges(GameTestHelper helper) {
        var machine = ProcessorFixtures.place(helper, MASTER);
        fill(machine, machine.tankMb() / 2);
        int[] before = {0};
        helper.startSequence()
                .thenIdle(SETTLE_TICKS)
                .thenExecute(() -> {
                    before[0] = machine.syncsSent();
                    fill(machine, 1);
                })
                .thenIdle(SETTLE_TICKS)
                .thenExecute(() -> {
                    helper.assertValueEqual(machine.syncsSent(), before[0], "same level");
                    assertSynced(helper, machine, 16);
                    fill(machine, machine.tankMb() / ProcessorBlockEntity.WATER_STEPS);
                })
                .thenIdle(SETTLE_TICKS)
                .thenExecute(() -> {
                    helper.assertValueEqual(machine.syncsSent(), before[0] + 1, "level edge");
                    assertSynced(helper, machine, 17);
                })
                .thenSucceed();
    }

    /** Watches a settled, powered machine with water but no job for a hundred ticks. */
    public static void aProcessorWithAStillTankSendsNoUpdatePerTick(GameTestHelper helper) {
        var machine = ProcessorFixtures.place(helper, MASTER);
        fill(machine, machine.tankMb() / 2);
        ProcessorFixtures.power(helper, MASTER);
        int[] before = {0};
        helper.startSequence()
                .thenIdle(SETTLE_TICKS)
                .thenExecute(() -> before[0] = machine.syncsSent())
                .thenIdle(IDLE_TICKS)
                .thenExecute(() -> {
                    helper.assertTrue(machine.isPowered(), "missing power");
                    helper.assertValueEqual(machine.syncsSent(), before[0], "still tank");
                })
                .thenSucceed();
    }

    /** Checks that one extraction consumes its last water and syncs an empty meter. */
    public static void aRunThatUsesWaterLowersTheSyncedLevel(GameTestHelper helper) {
        var machine = ProcessorFixtures.place(helper, MASTER);
        machine.setItem(ProcessorBlockEntity.SLOT_INPUT, new ItemStack(ItemInit.AMBER_ITEM.get()));
        machine.setItem(
                ProcessorBlockEntity.SLOT_TEST_TUBE, new ItemStack(ItemInit.TEST_TUBE_ITEM.get()));
        machine.setItem(
                ProcessorBlockEntity.SLOT_FILTER, new ItemStack(ItemInit.IRON_FILTER.get()));
        machine.getEnergyStorage().setEnergy(machine.getEnergyStorage().getCapacity());
        fill(machine, NublarConfig.processorWaterPerRunMb());
        helper.assertTrue(machine.waterLevel() > 0, "missing starting water");
        var copy = assertSynced(helper, machine, machine.waterLevel());
        ProcessorFixtures.runTurboCycle(helper.getLevel(), machine);
        helper.assertValueEqual(machine.waterMb(), 0, "water after extraction");
        roundTrip(helper, machine, copy);
        helper.assertValueEqual(copy.waterLevel(), 0, "client water after extraction");
        helper.succeed();
    }

    /** Checks an amount between level boundaries through the chunk save path. */
    public static void theSavedWaterAmountIsUnchanged(GameTestHelper helper) {
        var machine = ProcessorFixtures.place(helper, MASTER);
        int amount = machine.tankMb() / 2 + 1;
        fill(machine, amount);
        var registries = helper.getLevel().registryAccess();
        var saved = machine.saveWithFullMetadata(registries);
        helper.assertTrue(!saved.contains("water_level"), "meter value leaked into save");
        var copy =
                BlockEntity.loadStatic(
                        machine.getBlockPos(), machine.getBlockState(), saved, registries);
        helper.assertTrue(
                copy instanceof ProcessorBlockEntity loaded && loaded.waterMb() == amount,
                "saved water lost precision");
        helper.succeed();
    }

    /** Keeps the renderer enabled at powered idle after the framework's handover window. */
    public static void theProcessorIsDrawnByItsRendererAtIdle(GameTestHelper helper) {
        var machine = ProcessorFixtures.place(helper, MASTER);
        ProcessorFixtures.power(helper, MASTER);
        helper.startSequence()
                .thenIdle(IDLE_TICKS)
                .thenExecute(() -> {
                    helper.assertTrue(machine.isPowered() && !machine.isActive(), "powered idle");
                    helper.assertTrue(ProcessorFixtures.animated(machine), "idle renderer");
                })
                .thenSucceed();
    }

    /** Checks that the same client sees one fossil, then amber, then an empty screen slot. */
    public static void theFossilSlotIsSyncedForTheScreen(GameTestHelper helper) {
        var machine = withThreeFossils(helper);
        var copy = new ProcessorBlockEntity(machine.getBlockPos(), machine.getBlockState());
        ItemStack fossil = machine.getItem(ProcessorBlockEntity.SLOT_INPUT).copyWithCount(1);
        roundTrip(helper, machine, copy);
        helper.assertTrue(ItemStack.matches(copy.shownInput(), fossil), "one pristine skull");
        int version = copy.shownInputVersion();
        roundTrip(helper, machine, copy);
        helper.assertValueEqual(copy.shownInputVersion(), version, "unchanged screen version");

        var registries = helper.getLevel().registryAccess();
        var tag = machine.getUpdateTag(registries);
        var shown = tag.getCompoundOrEmpty("sync").getCompoundOrEmpty("shown_input");
        helper.assertValueEqual(shown.getIntOr("count", 1), 1, "fossil count on the wire");
        shown.putString("id", "invalid item");
        copy.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, registries, tag));
        helper.assertTrue(copy.shownInput().isEmpty(), "bad input kept the old picture");

        ItemStack amber = new ItemStack(ItemInit.AMBER_ITEM.get());
        machine.setItem(ProcessorBlockEntity.SLOT_INPUT, amber);
        roundTrip(helper, machine, copy);
        helper.assertTrue(ItemStack.matches(copy.shownInput(), amber), "amber replaced the skull");
        machine.setItem(ProcessorBlockEntity.SLOT_INPUT, ItemStack.EMPTY);
        roundTrip(helper, machine, copy);
        helper.assertTrue(copy.shownInput().isEmpty(), "the previous item is still shown");
        helper.succeed();
    }

    /** Waits past the sync delay after taking one fossil and compares both updates and tags. */
    public static void aCountChangeMarksNoSync(GameTestHelper helper) {
        var machine = withThreeFossils(helper);
        helper.runAfterDelay(SETTLE_TICKS, () -> takeOneFossil(helper, machine));
    }

    private static void takeOneFossil(GameTestHelper helper, ProcessorBlockEntity machine) {
        var registries = helper.getLevel().registryAccess();
        var before = machine.getUpdateTag(registries);
        int sent = machine.syncsSent();
        machine.removeItem(ProcessorBlockEntity.SLOT_INPUT, 1);
        helper.assertValueEqual(
                machine.getItem(ProcessorBlockEntity.SLOT_INPUT).getCount(),
                2,
                "remaining fossils");
        // Same item and count as the remaining skulls, without their DNA component.
        ItemStack plain = new ItemStack(ItemInit.FOSSIL_ITEM.get());
        helper.startSequence()
                .thenIdle(SETTLE_TICKS)
                .thenExecute(() -> {
                    helper.assertValueEqual(machine.syncsSent(), sent, "count-only update");
                    helper.assertValueEqual(
                            machine.getUpdateTag(registries), before, "count-only tag");
                    machine.setItem(ProcessorBlockEntity.SLOT_INPUT, plain.copyWithCount(2));
                })
                .thenIdle(SETTLE_TICKS)
                .thenExecute(() -> {
                    helper.assertValueEqual(machine.syncsSent(), sent + 1, "changed components");
                    var copy =
                            new ProcessorBlockEntity(
                                    machine.getBlockPos(), machine.getBlockState());
                    roundTrip(helper, machine, copy);
                    helper.assertTrue(
                            ItemStack.matches(copy.shownInput(), plain),
                            "plain fossil replaced skull");
                })
                .thenSucceed();
    }

    /** Checks the first client update after loading a save, before any slot changes. */
    public static void aLoadedProcessorShowsItsFossil(GameTestHelper helper) {
        var machine = withThreeFossils(helper);
        ItemStack fossil = machine.getItem(ProcessorBlockEntity.SLOT_INPUT).copyWithCount(1);
        var registries = helper.getLevel().registryAccess();
        var saved = machine.saveWithFullMetadata(registries);
        var loaded =
                (ProcessorBlockEntity)
                        BlockEntity.loadStatic(
                                machine.getBlockPos(), machine.getBlockState(), saved, registries);
        helper.assertTrue(loaded != null, "Processor did not load");
        helper.assertValueEqual(
                loaded.getItem(ProcessorBlockEntity.SLOT_INPUT).getCount(), 3, "saved stack size");
        var copy = new ProcessorBlockEntity(machine.getBlockPos(), machine.getBlockState());
        roundTrip(helper, loaded, copy);
        helper.assertTrue(ItemStack.matches(copy.shownInput(), fossil), "loaded screen fossil");
        helper.succeed();
    }

    private static ProcessorBlockEntity withThreeFossils(GameTestHelper helper) {
        var machine = ProcessorFixtures.place(helper, MASTER);
        machine.definition().rig().accept(machine);
        // Keep the rig's pristine skulls but prevent a run from changing the clock or tank.
        machine.setItem(ProcessorBlockEntity.SLOT_TEST_TUBE, ItemStack.EMPTY);
        ItemStack skulls = machine.getItem(ProcessorBlockEntity.SLOT_INPUT);
        helper.assertTrue(skulls.is(ItemInit.FOSSIL_ITEM.get()), "missing rig fossils");
        machine.setItem(ProcessorBlockEntity.SLOT_INPUT, skulls.copyWithCount(3));
        return machine;
    }

    private static void fill(ProcessorBlockEntity machine, int amount) {
        machine.getFluidTank().fill(0, Fluids.WATER, amount, false);
    }

    private static ProcessorBlockEntity assertSynced(
            GameTestHelper helper, ProcessorBlockEntity machine, int expected) {
        var copy = new ProcessorBlockEntity(machine.getBlockPos(), machine.getBlockState());
        roundTrip(helper, machine, copy);
        helper.assertValueEqual(copy.waterLevel(), expected, "synced water level");
        helper.assertValueEqual(copy.waterMb(), 0, "update tag copied the tank");
        return copy;
    }

    private static void roundTrip(
            GameTestHelper helper, ProcessorBlockEntity machine, ProcessorBlockEntity copy) {
        MachineFrameworkGameTests.assertUpdateTagRoundTrip(
                helper, machine, copy, List.of(m -> ((ProcessorBlockEntity) m).waterLevel()));
    }
}
