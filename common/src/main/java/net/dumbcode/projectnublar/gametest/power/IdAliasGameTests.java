package net.dumbcode.projectnublar.gametest.power;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.List;
import java.util.function.Supplier;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.block.entity.ConduitBlockEntity;
import net.dumbcode.projectnublar.power.PowerNetwork;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.dumbcode.projectnublar.registry.IdAliases;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.nbt.TagParser;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * What a 0.0.33 world holds of the Power Conduit loads as the Power Cable, through the aliases
 * ({@link IdAliases}) that each loader entry point adds. The saved forms are those that a 0.0.33
 * chunk holds; the tests also save again and look for the new ids. {@link PowerTestInit} registers
 * the bodies.
 */
public final class IdAliasGameTests {
    private static final List<Tier> TIERS =
            List.of(
                    new Tier("power_conduit", "power_cable", BlockInit.POWER_CONDUIT),
                    new Tier(
                            "gold_power_conduit",
                            "gold_power_cable",
                            BlockInit.GOLD_POWER_CONDUIT));

    /** A saved cable with an arm to the north, one to the west and one into a generator above. */
    private static final String ARMS =
            "{generator_down:\"false\",east:\"false\",south:\"false\",generator_south:\"false\","
                    + "north:\"true\",generator_east:\"false\",west:\"true\","
                    + "generator_north:\"false\",up:\"true\",generator_west:\"false\","
                    + "down:\"false\",generator_up:\"true\"}";

    /** Where the saved cables stand: a copper one, and a gold one on its east side. */
    private static final BlockPos LINE_START = new BlockPos(2, 1, 2);

    /** Ticks after a change by which the network manager has handled it. */
    private static final int JOIN_TICKS = 2;

    /** Block flags of a chunk load: the state stays as saved, and no neighbour updates. */
    private static final int AS_SAVED_FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    private IdAliasGameTests() {
        throw new AssertionError("No instances");
    }

    /** Both old ids give the cable of their tier, and no block or item is registered under one. */
    public static void anOldConduitBlockIdGivesTheCable(GameTestHelper helper) {
        for (Tier tier : TIERS) {
            checkRegistry(helper, BuiltInRegistries.BLOCK, tier, tier.block());
            checkRegistry(helper, BuiltInRegistries.ITEM, tier, tier.block().asItem());
        }
        helper.succeed();
    }

    private static <T> void checkRegistry(
            GameTestHelper helper, Registry<T> registry, Tier tier, T cable) {
        String where = " in " + registry.key().identifier();
        helper.assertTrue(
                registry.getValue(tier.oldId()) == cable,
                tier.oldId() + " gives " + registry.getValue(tier.oldId()) + where);
        helper.assertValueEqual(registry.getKey(cable), tier.newId(), "the id" + where);
        helper.assertFalse(
                registry.keySet().contains(tier.oldId()),
                tier.oldId() + " is still registered" + where);
    }

    /** A chest with a stack of each old item loads with the cables and saves their new ids. */
    public static void anOldConduitItemStackLoadsAsTheCable(GameTestHelper helper) {
        var registries = helper.getLevel().registryAccess();
        CompoundTag saved =
                parse(
                        "{id:\"minecraft:chest\",x:0,y:0,z:0,keepPacked:0b,components:{},Items:["
                                + "{Slot:0b,id:\"projectnublar:power_conduit\",count:3},"
                                + "{Slot:1b,id:\"projectnublar:gold_power_conduit\",count:64}]}");
        BlockEntity chest =
                BlockEntity.loadStatic(
                        BlockPos.ZERO, Blocks.CHEST.defaultBlockState(), saved, registries);
        if (!(chest instanceof Container container)) {
            helper.fail("The saved chest loaded as " + chest);
            return;
        }
        checkStack(helper, container.getItem(0), BlockInit.POWER_CONDUIT.get(), 3);
        checkStack(helper, container.getItem(1), BlockInit.GOLD_POWER_CONDUIT.get(), 64);

        var items = chest.saveWithFullMetadata(registries).getListOrEmpty("Items");
        for (int slot = 0; slot < TIERS.size(); slot++) {
            helper.assertValueEqual(
                    items.getCompoundOrEmpty(slot).getStringOr("id", ""),
                    TIERS.get(slot).newId().toString(),
                    "the id that the chest saves in slot " + slot);
        }
        helper.succeed();
    }

    private static void checkStack(GameTestHelper helper, ItemStack stack, Block cable, int count) {
        helper.assertTrue(
                stack.is(cable.asItem()) && stack.getCount() == count,
                "The saved stack of " + count + " " + cable + " loaded as " + stack);
    }

    /**
     * A block state of each old id loads with all its properties, through the chunk's codec and
     * through the structure reader, and saves the new id with the same properties.
     */
    public static void anOldConduitBlockStateLoadsWithItsArms(GameTestHelper helper) {
        for (Tier tier : TIERS) {
            CompoundTag saved = savedState(tier.oldId());
            BlockState state = loadState(saved);
            helper.assertTrue(state.is(tier.block()), tier.oldId() + " loaded as " + state);
            Tag savedAgain = BlockState.CODEC.encodeStart(NbtOps.INSTANCE, state).getOrThrow();
            helper.assertValueEqual(
                    savedAgain, (Tag) savedState(tier.newId()), "the state saved again");
            helper.assertValueEqual(
                    NbtUtils.readBlockState(BuiltInRegistries.BLOCK, saved),
                    state,
                    "the state that a structure reads");
        }
        helper.succeed();
    }

    /**
     * A saved cable of each tier stands in the world with its saved block entity, under the new
     * block id, and both join one power network. A cable placed next to them then updates them: it
     * joins that network, and the gold cable gets an arm toward it.
     */
    public static void anOldConduitBlockEntityLoadsOnTheCable(GameTestHelper helper) {
        BlockPos added = LINE_START.east(TIERS.size());
        for (int i = 0; i < TIERS.size(); i++) {
            placeSaved(helper, TIERS.get(i), LINE_START.east(i));
        }
        helper.startSequence()
                .thenExecuteAfter(
                        JOIN_TICKS,
                        () -> {
                            checkLine(helper, TIERS.size());
                            helper.setBlock(added, BlockInit.POWER_CONDUIT.get());
                        })
                .thenExecuteAfter(
                        JOIN_TICKS,
                        () -> {
                            checkLine(helper, TIERS.size() + 1);
                            helper.assertTrue(
                                    helper.getBlockState(added.west()).getValue(PipeBlock.EAST),
                                    "the saved gold cable has no arm toward the added cable");
                        })
                .thenSucceed();
    }

    /** Puts a saved cable and its saved block entity in the world, as a chunk load does. */
    private static void placeSaved(GameTestHelper helper, Tier tier, BlockPos pos) {
        ServerLevel level = helper.getLevel();
        BlockPos cell = helper.absolutePos(pos);
        BlockState state = loadState(savedState(tier.oldId()));
        CompoundTag saved =
                parse("{id:\"projectnublar:power_conduit\",keepPacked:0b,components:{}}");
        saved.putInt("x", cell.getX());
        saved.putInt("y", cell.getY());
        saved.putInt("z", cell.getZ());
        BlockEntity loaded = BlockEntity.loadStatic(cell, state, saved, level.registryAccess());
        if (!(loaded instanceof ConduitBlockEntity)) {
            helper.fail("The block entity of " + tier.oldId() + " loaded as " + loaded);
            return;
        }
        level.setBlock(cell, state, AS_SAVED_FLAGS);
        level.setBlockEntity(loaded);
        helper.assertValueEqual(level.getBlockState(cell), state, "the placed state");
        helper.assertTrue(
                level.getBlockEntity(cell) == loaded,
                "the world does not keep the saved block entity of " + tier.oldId());
    }

    /**
     * Checks that each saved cable has its new block id and its block entity's frozen id, and that
     * the whole line, with any cable added at its end, is on one network.
     */
    private static void checkLine(GameTestHelper helper, int length) {
        var registries = helper.getLevel().registryAccess();
        PowerNetwork network = PowerNetworkGameTests.networkOf(helper, LINE_START);
        helper.assertTrue(
                network != null && network.conductorCount() == length,
                "the saved cable is on " + network + ", not on a network of " + length);
        for (int i = 0; i < length; i++) {
            BlockPos pos = LINE_START.east(i);
            helper.assertTrue(
                    PowerNetworkGameTests.networkOf(helper, pos) == network,
                    "the cable at " + pos + " is not on " + network);
        }
        for (int i = 0; i < TIERS.size(); i++) {
            BlockPos pos = LINE_START.east(i);
            helper.assertValueEqual(
                    BuiltInRegistries.BLOCK.getKey(helper.getBlockState(pos).getBlock()),
                    TIERS.get(i).newId(),
                    "the id of the block at " + pos);
            helper.assertValueEqual(
                    helper.getBlockEntity(pos, ConduitBlockEntity.class)
                            .saveWithFullMetadata(registries)
                            .getStringOr("id", ""),
                    "projectnublar:power_conduit",
                    "the frozen block entity id at " + pos);
        }
    }

    private static CompoundTag savedState(Identifier id) {
        return parse("{Name:\"" + id + "\",Properties:" + ARMS + "}");
    }

    /** Reads a block state as a chunk's palette does. */
    private static BlockState loadState(CompoundTag saved) {
        return BlockState.CODEC.parse(NbtOps.INSTANCE, saved).getOrThrow();
    }

    private static CompoundTag parse(String saved) {
        try {
            return TagParser.parseCompoundFully(saved);
        } catch (CommandSyntaxException e) {
            throw new IllegalArgumentException("Not a compound tag: " + saved, e);
        }
    }

    /**
     * One tier of the cable.
     *
     * @param oldId the id of its block and item up to 0.0.33
     * @param newId the id that they have now
     * @param cable gives the registered block
     */
    private record Tier(Identifier oldId, Identifier newId, Supplier<Block> cable) {
        private Tier(String oldPath, String newPath, Supplier<Block> cable) {
            this(Constants.modLoc(oldPath), Constants.modLoc(newPath), cable);
        }

        private Block block() {
            return this.cable.get();
        }
    }
}
