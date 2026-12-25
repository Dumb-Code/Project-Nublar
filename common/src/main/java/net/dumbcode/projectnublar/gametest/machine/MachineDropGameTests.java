package net.dumbcode.projectnublar.gametest.machine;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.BiFunction;
import net.dumbcode.projectnublar.machine.MachineBlock;
import net.dumbcode.projectnublar.machine.MachineBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.Container;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.SimpleExplosionDamageCalculator;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;

/** Checks the parts and inventory of a fresh, finished machine at every cell. */
public final class MachineDropGameTests {
    private static final BlockPos MASTER = new BlockPos(10, 1, 10);
    private static final float BLAST_POWER = 6.0F;

    // Each slot has a different item so a duplicate cannot hide a missing stack.
    private static final List<Item> SLOT_ITEMS =
            List.of(
                    Items.IRON_INGOT,
                    Items.GOLD_INGOT,
                    Items.COPPER_INGOT,
                    Items.DIAMOND,
                    Items.EMERALD,
                    Items.QUARTZ,
                    Items.LAPIS_LAZULI,
                    Items.REDSTONE,
                    Items.AMETHYST_SHARD,
                    Items.FLINT,
                    Items.CLAY_BALL,
                    Items.BRICK,
                    Items.STRING,
                    Items.FEATHER,
                    Items.PAPER);

    private MachineDropGameTests() {
        throw new AssertionError("No instances");
    }

    /** Each action starts with a new machine or Advanced Generator. */
    public enum Action {
        SURVIVAL,
        EXPLOSION,
        QUERY_AND_REMOVE,
        BREAK_HOOK_AND_QUERY,
        QUERY_ONLY
    }

    /** Mining any cell puts the parts at that cell and spills the inventory once. */
    public static void aSurvivalBreakOfEachCellGivesEveryPartAndEverySlotOnce(
            GameTestHelper helper) {
        eachMachine(helper, MASTER, Action.SURVIVAL);
        helper.succeed();
    }

    /** One blast reaches several cells but gives one set of parts and contents. */
    public static void anExplosionOverSeveralCellsGivesEveryPartAndEverySlotOnce(
            GameTestHelper helper) {
        eachMachine(helper, MASTER, Action.EXPLOSION);
        helper.succeed();
    }

    /** A breaker collects the loot once, with or without the player break hook. */
    public static void aQuestionForTheDropsThenARemovalGivesEveryPartAndEverySlotOnce(
            GameTestHelper helper) {
        eachMachine(helper, MASTER, Action.QUERY_AND_REMOVE);
        eachMachine(helper, MASTER, Action.BREAK_HOOK_AND_QUERY);
        helper.succeed();
    }

    /** A loot preview leaves all cells and slots intact and creates no item entity. */
    public static void aQuestionForTheDropsAloneChangesNothing(GameTestHelper helper) {
        eachMachine(helper, MASTER, Action.QUERY_ONLY);
        helper.succeed();
    }

    /** Both columns give the same drops when the master and the west column span two chunks. */
    public static void aMachineAcrossAChunkBorderGivesEveryPartOnce(GameTestHelper helper) {
        eachMachine(helper, eastOfChunkBorder(helper), Action.SURVIVAL);
        helper.succeed();
    }

    /** Returns the first cell east of a chunk border inside the 24-block arena. */
    public static BlockPos eastOfChunkBorder(GameTestHelper helper) {
        BlockPos start = new BlockPos(4, 1, 10);
        int x = helper.absolutePos(start).getX();
        BlockPos east = start.east(SectionPos.SECTION_SIZE - SectionPos.sectionRelative(x));
        helper.assertValueEqual(
                SectionPos.sectionRelative(helper.absolutePos(east).getX()), 0, "chunk border");
        return east;
    }

    private static void eachMachine(GameTestHelper helper, BlockPos master, Action action) {
        eachCell(helper, master, action, ProcessorFixtures::place, 12, 15);
        eachCell(helper, master, action, SequencerGameTests::placeAssembled, 8, 11);
        eachCell(helper, master, action, EggPrinterFixtures::place, 2, 6);
        eachCell(helper, master, action, IncubatorFixtures::place, 4, 12);
    }

    private static void eachCell(
            GameTestHelper helper,
            BlockPos master,
            Action action,
            BiFunction<GameTestHelper, BlockPos, MachineBlockEntity> place,
            int cellCount,
            int slotCount) {
        for (int index = 0; index < cellCount; index++) {
            MachineBlockEntity owner = place.apply(helper, master);
            helper.assertTrue(owner.isAssembled(), "unfinished " + owner.definition().name());
            helper.assertValueEqual(owner.definition().cellCount(), cellCount, "cell count");
            var block = (MachineBlock) owner.getBlockState().getBlock();
            List<Item> parts = new ArrayList<>();
            for (var part : block.registration().partItems()) {
                parts.add(part.get());
            }
            List<BlockPos> cells = new ArrayList<>(cellCount);
            for (int i = 0; i < cellCount; i++) {
                var offset = owner.definition().cellOffset(i);
                cells.add(master.offset(-offset.getX(), offset.getY(), offset.getZ()));
            }
            BlockPos target = cells.get(index);
            var contents = SLOT_ITEMS.subList(0, slotCount).stream().map(ItemStack::new).toList();
            checkCell(
                    helper,
                    action,
                    cells,
                    target,
                    parts,
                    contents,
                    () -> MachineFrameworkGameTests.breakAs(helper, GameType.SURVIVAL, target));
        }
    }

    /**
     * Checks one break or preview. The first cell owns the slots. Positions are relative to the
     * arena. The caller supplies its survival break so the generator also checks events.
     */
    public static void checkCell(
            GameTestHelper helper,
            Action action,
            List<BlockPos> cells,
            BlockPos target,
            List<Item> parts,
            List<ItemStack> contents,
            Runnable mine) {
        var level = helper.getLevel();
        BlockPos pos = helper.absolutePos(target);
        var inventory = helper.getBlockEntity(cells.getFirst(), BaseContainerBlockEntity.class);
        for (BlockPos cell : cells) {
            helper.assertTrue(!helper.getBlockState(cell).isAir(), "missing cell " + cell);
        }
        helper.assertValueEqual(inventory.getContainerSize(), contents.size(), "slot count");
        for (int slot = 0; slot < contents.size(); slot++) {
            inventory.setItem(slot, contents.get(slot).copy());
        }
        checkContents(helper, inventory, contents);
        Map<Item, Integer> expected = new HashMap<>();
        for (Item part : parts) {
            expected.put(part, 1);
        }
        Set<BlockPos> origins = Set.of(pos);
        switch (action) {
            case SURVIVAL -> mine.run();
            case EXPLOSION -> origins = explode(helper, cells, pos);
            case QUERY_AND_REMOVE, BREAK_HOOK_AND_QUERY -> collectAndRemove(helper, action, pos);
            case QUERY_ONLY -> {
                checkPreview(helper, cells, pos, expected);
                checkContents(helper, inventory, contents);
                // Clear the fixture only after all checks on the standing machine.
                level.removeBlock(helper.absolutePos(cells.getFirst()), false);
                expected.clear();
            }
        }
        for (BlockPos cell : cells) {
            helper.assertBlockPresent(Blocks.AIR, cell);
        }
        for (ItemStack stack : contents) {
            expected.merge(stack.getItem(), stack.getCount(), Integer::sum);
        }
        checkItems(helper, action, origins, parts, expected);
    }

    private static void collectAndRemove(GameTestHelper helper, Action action, BlockPos pos) {
        var level = helper.getLevel();
        var state = level.getBlockState(pos);
        if (action == Action.BREAK_HOOK_AND_QUERY) {
            // Some breakers send the break event before collecting the loot themselves.
            var player = helper.makeMockServerPlayer(GameType.SURVIVAL);
            state.getBlock().playerWillDestroy(level, pos, state, player);
        }
        for (ItemStack stack : Block.getDrops(state, level, pos, level.getBlockEntity(pos))) {
            Block.popResource(level, pos, stack);
        }
        helper.assertTrue(level.removeBlock(pos, false), "removal at " + pos);
    }

    private static void checkContents(
            GameTestHelper helper, Container inventory, List<ItemStack> contents) {
        for (int slot = 0; slot < contents.size(); slot++) {
            helper.assertTrue(
                    ItemStack.matches(inventory.getItem(slot), contents.get(slot)), "slot " + slot);
        }
    }

    private static void checkPreview(
            GameTestHelper helper,
            List<BlockPos> cells,
            BlockPos pos,
            Map<Item, Integer> expected) {
        var level = helper.getLevel();
        var before = cells.stream().map(helper::getBlockState).toList();
        var state = level.getBlockState(pos);
        var owner = level.getBlockEntity(helper.absolutePos(cells.getFirst()));
        var params =
                new LootParams.Builder(level)
                        .withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(pos))
                        .withParameter(LootContextParams.TOOL, ItemStack.EMPTY)
                        .withOptionalParameter(
                                LootContextParams.BLOCK_ENTITY, level.getBlockEntity(pos));
        helper.assertValueEqual(counts(state.getDrops(params)), expected, "preview at " + pos);
        helper.assertTrue(
                params.getOptionalParameter(LootContextParams.BLOCK_ENTITY) == owner,
                "wrong loot owner at " + pos);
        helper.assertValueEqual(
                counts(Block.getDrops(state, level, pos, null)),
                expected,
                "origin alone at " + pos);
        helper.assertValueEqual(
                cells.stream().map(helper::getBlockState).toList(),
                before,
                "cells after preview at " + pos);
        helper.assertTrue(helper.getEntities(EntityTypes.ITEM).isEmpty(), "preview dropped items");
    }

    private static Map<Item, Integer> counts(List<ItemStack> stacks) {
        Map<Item, Integer> totals = new HashMap<>();
        for (ItemStack stack : stacks) {
            totals.merge(stack.getItem(), stack.getCount(), Integer::sum);
        }
        return Map.copyOf(totals);
    }

    private static void checkItems(
            GameTestHelper helper,
            Action action,
            Set<BlockPos> origins,
            List<Item> parts,
            Map<Item, Integer> expected) {
        var drops = helper.getEntities(EntityTypes.ITEM);
        var actual = counts(drops.stream().map(ItemEntity::getItem).toList());
        helper.assertValueEqual(actual, expected, action + " at " + origins);
        // Vanilla shuffles the cells in a blast. The first one broken must give all the parts.
        var positions =
                drops.stream()
                        .filter(drop -> parts.contains(drop.getItem().getItem()))
                        .map(ItemEntity::blockPosition)
                        .distinct()
                        .toList();
        helper.assertTrue(
                positions.size() <= 1 && origins.containsAll(positions),
                "parts at " + positions + " for a break in " + origins);
        drops.forEach(ItemEntity::discard);
    }

    private static Set<BlockPos> explode(
            GameTestHelper helper, List<BlockPos> cells, BlockPos pos) {
        var footprint = cells.stream().map(helper::absolutePos).toList();
        BlockPos next =
                footprint.stream()
                        .filter(cell -> cell.distManhattan(pos) == 1)
                        .findFirst()
                        .orElseThrow();
        // Start just inside the target. A ray crosses the face in one step even at minimum power.
        Vec3 centre = Vec3.atCenterOf(pos).lerp(Vec3.atCenterOf(next), 0.4);
        Set<BlockPos> hit = new HashSet<>();
        var blast =
                new SimpleExplosionDamageCalculator(
                        true, false, Optional.of(0.0F), Optional.empty()) {
                    @Override
                    public boolean shouldBlockExplode(
                            Explosion explosion,
                            BlockGetter level,
                            BlockPos cell,
                            BlockState state,
                            float power) {
                        // Keep vanilla resistance and protect the arena floor.
                        if (!footprint.contains(cell)) {
                            return false;
                        }
                        hit.add(cell.immutable());
                        return true;
                    }
                };
        helper.getLevel()
                .explode(
                        null,
                        null,
                        blast,
                        centre,
                        BLAST_POWER,
                        false,
                        Level.ExplosionInteraction.BLOCK);
        helper.assertTrue(hit.contains(pos) && hit.contains(next), "blast reached only " + hit);
        return Set.copyOf(hit);
    }
}
