package net.dumbcode.projectnublar.gametest;

import static net.dumbcode.projectnublar.block.entity.ProcessorBlockEntity.OUTPUT_SLOT_COUNT;
import static net.dumbcode.projectnublar.block.entity.ProcessorBlockEntity.OUTPUT_SLOT_START;
import static net.dumbcode.projectnublar.block.entity.ProcessorBlockEntity.SLOT_CHIP_UPGRADE;
import static net.dumbcode.projectnublar.block.entity.ProcessorBlockEntity.SLOT_FILTER;
import static net.dumbcode.projectnublar.block.entity.ProcessorBlockEntity.SLOT_INPUT;
import static net.dumbcode.projectnublar.block.entity.ProcessorBlockEntity.SLOT_TANK_UPGRADE;
import static net.dumbcode.projectnublar.block.entity.ProcessorBlockEntity.SLOT_TEST_TUBE;
import static net.dumbcode.projectnublar.block.entity.ProcessorBlockEntity.SLOT_WATER;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.fossil.BiomeGroup;
import net.dumbcode.projectnublar.api.fossil.FossilPiece;
import net.dumbcode.projectnublar.api.fossil.Quality;
import net.dumbcode.projectnublar.block.entity.ProcessorBlockEntity;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.gametest.machine.ProcessorFixtures;
import net.dumbcode.projectnublar.item.FossilItem;
import net.dumbcode.projectnublar.processor.rule.ByproductTable;
import net.dumbcode.projectnublar.registry.DataComponentInit;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.common.ModConfigSpec;

/** Checks Processor output capacity, stacking and survival break drops on both loaders. */
public final class ProcessorOutputGameTests {
    private static final BlockPos MASTER = new BlockPos(4, 1, 4);
    private static final List<Item> BYPRODUCTS =
            List.of(Items.SAND, Items.GRAVEL, Items.IRON_NUGGET, Items.GOLD_NUGGET, Items.DIAMOND);
    private static final List<Item> NON_DIAMOND_BYPRODUCTS =
            List.of(Items.SAND, Items.GRAVEL, Items.IRON_NUGGET, Items.GOLD_NUGGET);

    private ProcessorOutputGameTests() {
        throw new AssertionError();
    }

    /** One extraction leaves one filled tube followed by one by-product. */
    public static void aRunAddsOneByproduct(GameTestHelper helper) {
        var machine = ready(helper);
        ProcessorFixtures.runTurboCycle(helper.getLevel(), machine);
        assertTube(helper, machine.getItem(OUTPUT_SLOT_START));
        assertByproduct(helper, machine.getItem(OUTPUT_SLOT_START + 1));
        for (int i = 2; i < OUTPUT_SLOT_COUNT; i++) {
            helper.assertTrue(machine.getItem(OUTPUT_SLOT_START + i).isEmpty(), "extra output");
        }
        helper.succeed();
    }

    /** The rolled item joins its existing stack even when earlier slots are empty. */
    public static void byproductsStackInTheGrid(GameTestHelper helper) {
        var machine = ready(helper);
        int firstStack = OUTPUT_SLOT_START + OUTPUT_SLOT_COUNT - BYPRODUCTS.size();
        for (int i = 0; i < BYPRODUCTS.size(); i++) {
            machine.setItem(firstStack + i, new ItemStack(BYPRODUCTS.get(i)));
        }
        ProcessorFixtures.runTurboCycle(helper.getLevel(), machine);
        assertTube(helper, machine.getItem(OUTPUT_SLOT_START));
        for (int slot = OUTPUT_SLOT_START + 1; slot < firstStack; slot++) {
            helper.assertTrue(machine.getItem(slot).isEmpty(), "by-product used an empty slot");
            machine.setItem(slot, new ItemStack(Items.COBBLESTONE));
        }
        assertStackedCount(helper, machine, firstStack, BYPRODUCTS, 1);

        // No empty slot remains. The next identical tube and every possible roll can stack.
        loadRun(machine);
        ProcessorFixtures.runTurboCycle(helper.getLevel(), machine);
        helper.assertValueEqual(machine.getItem(OUTPUT_SLOT_START).getCount(), 2, "stacked tubes");
        assertStackedCount(helper, machine, firstStack, BYPRODUCTS, 2);
        helper.succeed();
    }

    private static void assertStackedCount(
            GameTestHelper helper,
            ProcessorBlockEntity machine,
            int firstStack,
            List<Item> kinds,
            int added) {
        int count = 0;
        for (int i = 0; i < kinds.size(); i++) {
            ItemStack stack = machine.getItem(firstStack + i);
            helper.assertTrue(stack.is(kinds.get(i)), "by-product stack replaced");
            count += stack.getCount();
        }
        helper.assertValueEqual(count, kinds.size() + added, "items in existing stacks");
    }

    /** A full grid raises the output fault without spending inputs or power. */
    public static void aFullGridStopsTheRun(GameTestHelper helper) {
        checkBlockedGrid(helper, OUTPUT_SLOT_COUNT);
    }

    /** One empty slot fits the tube alone and keeps the run idle. */
    public static void noRoomForAByproductStopsTheRun(GameTestHelper helper) {
        checkBlockedGrid(helper, OUTPUT_SLOT_COUNT - 1);
    }

    /** A matching tube in a full grid still needs room for every enabled by-product. */
    public static void aStackableTubeStillNeedsRoomForEveryByproduct(GameTestHelper helper) {
        var machine = ready(helper);
        ProcessorFixtures.runTurboCycle(helper.getLevel(), machine);
        ItemStack tube = machine.removeItem(OUTPUT_SLOT_START, 1);
        assertTube(helper, tube);
        loadRun(machine);
        fillGridWithoutDiamond(machine);
        int lastSlot = OUTPUT_SLOT_START + OUTPUT_SLOT_COUNT - 1;
        machine.setItem(lastSlot, tube);

        helper.assertTrue(
                NublarConfig.processorByproductWeight(ByproductTable.DIAMOND) > 0,
                "diamond is an enabled result");
        ProcessorFixtures.runTurboCycle(helper.getLevel(), machine);
        assertBlocked(helper, machine);
        assertTube(helper, machine.getItem(lastSlot));

        machine.setItem(OUTPUT_SLOT_START, new ItemStack(Items.DIAMOND));
        ProcessorFixtures.runTurboCycle(helper.getLevel(), machine);
        helper.assertValueEqual(machine.getItem(lastSlot).getCount(), 2, "matching tubes");
        helper.succeed();
    }

    /** The tube can take the last empty slot when only the disabled diamond lacks a stack. */
    public static void aZeroWeightByproductNeedsNoRoom(GameTestHelper helper) {
        var machine = ready(helper);
        var diamond = weight("diamond");
        int previous = diamond.getAsInt();
        try {
            diamond.set(0);
            fillGridWithoutDiamond(machine);
            ProcessorFixtures.runTurboCycle(helper.getLevel(), machine);
            assertTube(helper, machine.getItem(OUTPUT_SLOT_START + OUTPUT_SLOT_COUNT - 1));
            assertStackedCount(helper, machine, OUTPUT_SLOT_START + 1, NON_DIAMOND_BYPRODUCTS, 1);
        } finally {
            diamond.set(previous);
        }
        helper.succeed();
    }

    private static void fillGridWithoutDiamond(ProcessorBlockEntity machine) {
        fillGrid(machine, OUTPUT_SLOT_COUNT - 1);
        for (int i = 0; i < NON_DIAMOND_BYPRODUCTS.size(); i++) {
            machine.setItem(
                    OUTPUT_SLOT_START + 1 + i, new ItemStack(NON_DIAMOND_BYPRODUCTS.get(i)));
        }
    }

    /** Forces each table index in turn and checks the actual item produced by a run. */
    public static void eachByproductIndexProducesItsItem(GameTestHelper helper) {
        var machine = ProcessorFixtures.place(helper, MASTER);
        var weights =
                List.of(
                        weight("sand"),
                        weight("gravel"),
                        weight("iron_nugget"),
                        weight("gold_nugget"),
                        weight("diamond"));
        int[] indices = {
            ByproductTable.SAND,
            ByproductTable.GRAVEL,
            ByproductTable.IRON_NUGGET,
            ByproductTable.GOLD_NUGGET,
            ByproductTable.DIAMOND
        };
        int[] previous = weights.stream().mapToInt(ModConfigSpec.IntValue::getAsInt).toArray();
        try {
            for (var setting : weights) {
                setting.set(0);
            }
            for (int i = 0; i < weights.size(); i++) {
                weights.get(i).set(1);
                helper.assertValueEqual(
                        NublarConfig.processorByproductWeight(indices[i]),
                        1,
                        "enabled table index for " + BYPRODUCTS.get(i));
                loadRun(machine);
                ProcessorFixtures.runTurboCycle(helper.getLevel(), machine);
                assertTube(helper, machine.removeItem(OUTPUT_SLOT_START, 1));
                var product = machine.removeItem(OUTPUT_SLOT_START + 1, 1);
                helper.assertTrue(
                        product.is(BYPRODUCTS.get(i)),
                        "table index "
                                + indices[i]
                                + " should produce "
                                + BYPRODUCTS.get(i)
                                + ", got "
                                + product);
                weights.get(i).set(0);
            }
        } finally {
            for (int i = 0; i < weights.size(); i++) {
                weights.get(i).set(previous[i]);
            }
        }
        helper.succeed();
    }

    private static ModConfigSpec.IntValue weight(String name) {
        return NublarConfig.SERVER_SPEC.getValues().get("processor.byproduct_weight." + name);
    }

    private static void checkBlockedGrid(GameTestHelper helper, int occupied) {
        var machine = ready(helper);
        fillGrid(machine, occupied);
        var before = contents(machine);
        int water = machine.waterMb();
        int energy = machine.getEnergyStorage().getEnergy();
        helper.startSequence()
                .thenIdle(2)
                .thenExecute(() -> {
                    assertBlocked(helper, machine);
                    for (int slot = 0; slot < before.size(); slot++) {
                        helper.assertTrue(
                                ItemStack.matches(machine.getItem(slot), before.get(slot)),
                                "changed stack in slot " + slot);
                    }
                    helper.assertValueEqual(machine.waterMb(), water, "water while blocked");
                    helper.assertValueEqual(
                            machine.getEnergyStorage().getEnergy(), energy, "idle energy");
                })
                .thenSucceed();
    }

    /** Removing one stack makes room for both outputs and clears the output fault. */
    public static void takingAnItemOutStartsTheRunAgain(GameTestHelper helper) {
        var machine = ready(helper);
        fillGrid(machine, OUTPUT_SLOT_COUNT - 1);
        helper.startSequence()
                .thenIdle(2)
                .thenExecute(() -> {
                    assertBlocked(helper, machine);
                    machine.removeItem(
                            OUTPUT_SLOT_START, machine.getItem(OUTPUT_SLOT_START).getCount());
                    ProcessorFixtures.runTurboCycle(helper.getLevel(), machine);
                    assertTube(helper, machine.getItem(OUTPUT_SLOT_START));
                    assertByproduct(
                            helper, machine.getItem(OUTPUT_SLOT_START + OUTPUT_SLOT_COUNT - 1));
                })
                .thenSucceed();
    }

    /** Breaking any footprint cell in survival returns every slot and placed part exactly once. */
    public static void breakingAnyPartDropsEverySlotOnceAndTheParts(GameTestHelper helper) {
        var player = (ServerPlayer) helper.makeMockServerPlayer(GameType.SURVIVAL);
        var brokenCells = new HashSet<BlockPos>();
        // The north-facing fixture is two columns westward, three rows tall and two cells deep.
        for (var cell : BlockPos.betweenClosed(MASTER, MASTER.offset(-1, 2, 1))) {
            breakFilledMachine(helper, player, cell);
            brokenCells.add(cell.immutable());
        }
        helper.assertValueEqual(brokenCells.size(), 12, "distinct cells broken in survival");
        helper.succeed();
    }

    private static void breakFilledMachine(
            GameTestHelper helper, ServerPlayer player, BlockPos cell) {
        var machine = ready(helper);
        machine.setItem(SLOT_WATER, new ItemStack(Items.BUCKET));
        machine.setItem(SLOT_TANK_UPGRADE, new ItemStack(ItemInit.GOLD_TANK_UPGRADE.get()));
        machine.setItem(SLOT_CHIP_UPGRADE, new ItemStack(ItemInit.IRON_COMPUTER_CHIP.get()));
        var items =
                List.of(
                        Items.SAND,
                        Items.GRAVEL,
                        Items.IRON_NUGGET,
                        Items.GOLD_NUGGET,
                        Items.DIAMOND,
                        Items.COBBLESTONE,
                        Items.DIRT,
                        Items.FLINT,
                        Items.STONE);
        for (int i = 0; i < OUTPUT_SLOT_COUNT; i++) {
            machine.setItem(OUTPUT_SLOT_START + i, new ItemStack(items.get(i), i + 1));
        }
        var expected = contents(machine);
        for (String part :
                List.of("processor_base", "processor_body", "processor_lid", "processor_tanks")) {
            expected.add(new ItemStack(BuiltInRegistries.ITEM.getValue(Constants.modLoc(part))));
        }

        helper.assertTrue(player.gameMode.destroyBlock(helper.absolutePos(cell)), "break " + cell);
        var drops = helper.getEntities(EntityTypes.ITEM);
        int total = 0;
        for (ItemStack stack : expected) {
            helper.assertTrue(!stack.isEmpty(), "missing expected slot or part");
            int count =
                    drops.stream()
                            .map(entity -> entity.getItem())
                            .filter(drop -> ItemStack.isSameItemSameComponents(stack, drop))
                            .mapToInt(ItemStack::getCount)
                            .sum();
            helper.assertValueEqual(count, stack.getCount(), "drops of " + stack + " at " + cell);
            total += stack.getCount();
        }
        helper.assertValueEqual(
                drops.stream().mapToInt(entity -> entity.getItem().getCount()).sum(),
                total,
                "total drops including unexpected items at " + cell);
        drops.forEach(entity -> entity.discard());
    }

    private static ProcessorBlockEntity ready(GameTestHelper helper) {
        var machine = ProcessorFixtures.place(helper, MASTER);
        loadRun(machine);
        return machine;
    }

    private static void loadRun(ProcessorBlockEntity machine) {
        machine.setItem(
                SLOT_INPUT,
                FossilItem.create(
                        EntityInit.TYRANNOSAURUS_REX.getId(),
                        FossilPiece.NECK,
                        Quality.PRISTINE,
                        BiomeGroup.DESERT));
        machine.setItem(SLOT_TEST_TUBE, new ItemStack(ItemInit.TEST_TUBE_ITEM.get()));
        machine.setItem(SLOT_FILTER, new ItemStack(ItemInit.IRON_FILTER.get()));
        machine.getFluidTank().fill(0, Fluids.WATER, NublarConfig.processorWaterPerRunMb(), false);
        machine.getEnergyStorage().setEnergy(machine.getEnergyStorage().getCapacity());
    }

    private static List<ItemStack> contents(ProcessorBlockEntity machine) {
        var stacks = new ArrayList<ItemStack>(machine.getContainerSize());
        for (int slot = 0; slot < machine.getContainerSize(); slot++) {
            stacks.add(machine.getItem(slot).copy());
        }
        return stacks;
    }

    private static void fillGrid(ProcessorBlockEntity machine, int occupied) {
        var stack = new ItemStack(Items.COBBLESTONE);
        for (int i = 0; i < occupied; i++) {
            machine.setItem(OUTPUT_SLOT_START + i, stack.copyWithCount(stack.getMaxStackSize()));
        }
    }

    private static void assertBlocked(GameTestHelper helper, ProcessorBlockEntity machine) {
        helper.assertTrue(ProcessorFixtures.outputFull(machine), "missing OUTPUT_FULL fault");
        helper.assertValueEqual(ProcessorFixtures.progress(machine), 0, "blocked progress");
    }

    private static void assertTube(GameTestHelper helper, ItemStack stack) {
        helper.assertTrue(
                stack.is(ItemInit.TEST_TUBE_ITEM.get())
                        && stack.has(DataComponentInit.DNA_DATA.get()),
                "expected filled tube");
        helper.assertValueEqual(stack.getCount(), 1, "filled tubes");
    }

    private static void assertByproduct(GameTestHelper helper, ItemStack stack) {
        helper.assertTrue(BYPRODUCTS.contains(stack.getItem()), "expected a by-product: " + stack);
        helper.assertValueEqual(stack.getCount(), 1, "by-product count");
    }
}
