package net.dumbcode.projectnublar.gametest.machine;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.dumbcode.projectnublar.registry.FossilBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.Vec3;

/** Mining, map colours and land paths for the registered lab blocks. */
public final class SolidBlockGameTests {
    private static final BlockPos MASTER = new BlockPos(6, 1, 6);
    private static final int MAX_STILL_TICKS = 40;
    private static final double MIN_MOVEMENT_SQUARED = 0.01 * 0.01;
    private static final int SEQUENCER_PARTS = 4;

    private SolidBlockGameTests() {
        throw new AssertionError("No instances");
    }

    private static List<Block> machines() {
        return List.of(
                BlockInit.PROCESSOR_MACHINE.block().get(),
                BlockInit.PROCESSOR_MACHINE.partBlock().get(),
                BlockInit.SEQUENCER.block().get(),
                BlockInit.SEQUENCER.partBlock().get(),
                BlockInit.EGG_PRINTER.block().get(),
                BlockInit.EGG_PRINTER.partBlock().get(),
                BlockInit.INCUBATOR.block().get(),
                BlockInit.INCUBATOR.partBlock().get(),
                BlockInit.BASIC_GENERATOR.get(),
                BlockInit.CREATIVE_GENERATOR.get(),
                BlockInit.ADVANCED_GENERATOR.get(),
                TestMachineInit.MACHINE.block().get(),
                TestMachineInit.MACHINE.partBlock().get());
    }

    private static List<Block> cables() {
        return List.of(BlockInit.POWER_CONDUIT.get(), BlockInit.GOLD_POWER_CONDUIT.get());
    }

    /** Each machine cell has furnace hardness and blast resistance six. */
    public static void eachLabBlockHasTheMachineValues(GameTestHelper helper) {
        for (Block block : machines()) {
            checkStrength(helper, block, 3.5F, 6.0F);
        }
        helper.succeed();
    }

    /** Both cable tiers take less time to mine than a machine. */
    public static void eachCableHasTheCableValues(GameTestHelper helper) {
        for (Block block : cables()) {
            checkStrength(helper, block, 0.5F, 0.5F);
        }
        helper.succeed();
    }

    /** Lab strength does not apply to the fence or its posts. */
    public static void fencePostsAndWiresStillHaveZero(GameTestHelper helper) {
        checkStrength(helper, BlockInit.ELECTRIC_FENCE.get(), 0, 0);
        checkStrength(helper, BlockInit.LOW_SECURITY_ELECTRIC_FENCE_POST.get(), 0, 0);
        checkStrength(helper, BlockInit.HIGH_SECURITY_ELECTRIC_FENCE_POST.get(), 0, 0);
        helper.succeed();
    }

    private static void checkStrength(
            GameTestHelper helper, Block block, float hardness, float resistance) {
        var state = block.defaultBlockState();
        helper.assertValueEqual(
                state.getDestroySpeed(helper.getLevel(), helper.absolutePos(MASTER)),
                hardness,
                "hardness of " + block);
        helper.assertValueEqual(block.getExplosionResistance(), resistance, "blast of " + block);
        helper.assertTrue(
                helper.makeMockPlayer(GameType.SURVIVAL).hasCorrectToolForDrops(state),
                "Empty hand cannot collect " + block);
    }

    /** Each new block needs a map colour or a reason why it has none. */
    public static void everyBlockOfTheModHasItsExpectedMapColour(GameTestHelper helper) {
        Set<Block> metal = new HashSet<>(machines());
        metal.addAll(cables());
        Set<Block> ores = new HashSet<>(FossilBlocks.amberOres());
        ores.addAll(FossilBlocks.fossilOres());
        for (Block block : BuiltInRegistries.BLOCK) {
            var id = BuiltInRegistries.BLOCK.getKey(block);
            if (!Constants.MODID.equals(id.getNamespace())) {
                continue;
            }
            MapColor expected;
            if (metal.contains(block)) {
                expected = MapColor.METAL;
            } else if (ores.contains(block)) {
                String host = id.getPath().split("_", 2)[0];
                Block stone =
                        switch (host) {
                            case "stone" -> Blocks.STONE;
                            case "sandstone" -> Blocks.SANDSTONE;
                            case "deepslate" -> Blocks.DEEPSLATE;
                            default ->
                                    throw helper.assertionException(
                                            Component.literal("Unknown ore host for " + id));
                        };
                expected = colour(helper, stone);
            } else {
                expected =
                        switch (id.getPath()) {
                            // The fence and feeder keep their colours until F3.x.
                            case "electric_fence",
                                    "low_security_electric_fence_post",
                                    "high_security_electric_fence_post",
                                    "carnivore_feeder_one" ->
                                    MapColor.NONE;
                            // These power test blocks have no player-facing map symbol.
                            case "gametest_cable", "gametest_consumer" -> MapColor.NONE;
                            default ->
                                    throw helper.assertionException(
                                            Component.literal("No map colour rule for " + id));
                        };
            }
            helper.assertValueEqual(colour(helper, block), expected, "map colour of " + id);
        }
        helper.succeed();
    }

    private static MapColor colour(GameTestHelper helper, Block block) {
        return block.defaultBlockState().getMapColor(helper.getLevel(), helper.absolutePos(MASTER));
    }

    /** A narrow shape must still close its cell to land paths. */
    public static void everyStateOfTheLabBlocksIsClosedForLandPaths(GameTestHelper helper) {
        for (var group : List.of(machines(), cables())) {
            for (Block block : group) {
                for (var state : block.getStateDefinition().getPossibleStates()) {
                    if (state.isPathfindable(PathComputationType.LAND)) {
                        helper.fail("Land path open through " + state);
                    }
                }
            }
        }
        helper.succeed();
    }

    /** The first survival attack starts mining and leaves the machine in place. */
    public static void oneAttackTickLeavesASequencerStanding(GameTestHelper helper) {
        SequencerGameTests.placeAssembled(helper, MASTER);
        ServerPlayer player = MachineFrameworkGameTests.makeMenuPlayer(helper, MASTER);
        player.setOnGround(true);
        BlockPos pos = helper.absolutePos(MASTER);
        float progress =
                helper.getBlockState(MASTER).getDestroyProgress(player, helper.getLevel(), pos);
        player.gameMode.handleBlockBreakAction(
                pos,
                ServerboundPlayerActionPacket.Action.START_DESTROY_BLOCK,
                Direction.SOUTH,
                helper.getLevel().getMaxY(),
                0);
        helper.assertTrue(progress > 0 && progress < 1, "first attack progress " + progress);
        helper.assertBlockPresent(BlockInit.SEQUENCER.block().get(), MASTER);
        helper.assertTrue(helper.getEntities(EntityTypes.ITEM).isEmpty(), "first hit dropped loot");
        helper.succeed();
    }

    /** A pickaxe speeds up mining. Either tool choice gives one of each part. */
    public static void aPickaxeBreaksASequencerFasterThanAHandAndBothDropEveryPart(
            GameTestHelper helper) {
        BlockPos second = MASTER.east(8);
        SequencerGameTests.placeAssembled(helper, MASTER);
        SequencerGameTests.placeAssembled(helper, second);
        ServerPlayer player = MachineFrameworkGameTests.makeMenuPlayer(helper, MASTER);
        player.setOnGround(true);
        BlockPos pos = helper.absolutePos(MASTER);
        var state = helper.getBlockState(MASTER);
        float hand = state.getDestroyProgress(player, helper.getLevel(), pos);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_PICKAXE));
        float pick = state.getDestroyProgress(player, helper.getLevel(), pos);
        helper.assertTrue(hand > 0 && pick > hand, "hand " + hand + ", pickaxe " + pick);
        breakAndCount(helper, player, MASTER);
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        MachineFrameworkGameTests.standAt(helper, player, second, 2);
        breakAndCount(helper, player, second);
        helper.succeed();
    }

    private static void breakAndCount(GameTestHelper helper, ServerPlayer player, BlockPos master) {
        helper.assertTrue(
                player.gameMode.destroyBlock(helper.absolutePos(master)), "break " + master);
        helper.assertBlockPresent(Blocks.AIR, master);
        var drops = helper.getEntities(EntityTypes.ITEM, master, 3);
        for (int part = 0; part < SEQUENCER_PARTS; part++) {
            var item = SequencerGameTests.partItem(part);
            int count = 0;
            for (var drop : drops) {
                if (drop.getItem().is(item)) {
                    count += drop.getItem().getCount();
                }
            }
            helper.assertValueEqual(count, 1, "drops of " + item + " at " + master);
        }
    }

    /** Water fills an empty cell. A cable displaces it and refuses the next bucket. */
    public static void aBucketOfWaterDoesNotReplaceACable(GameTestHelper helper) {
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        var bucket = (BucketItem) Items.WATER_BUCKET;
        BlockPos cell = MASTER;
        for (Block cable : cables()) {
            BlockPos pos = helper.absolutePos(cell);
            helper.assertTrue(bucket.emptyContents(player, helper.getLevel(), pos, null), "pour");
            helper.assertBlockPresent(Blocks.WATER, cell);
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(cable));
            MachineFrameworkGameTests.use(helper, player, cell.below(), Direction.UP);
            helper.assertTrue(player.getMainHandItem().isEmpty(), "unused " + cable);
            helper.assertBlockPresent(cable, cell);
            helper.assertTrue(
                    !bucket.emptyContents(player, helper.getLevel(), pos, null),
                    "bucket replaced " + cable);
            helper.assertBlockPresent(cable, cell);
            helper.assertTrue(helper.getBlockState(cell).getFluidState().isEmpty(), "wet " + cable);
            cell = cell.east(3);
        }
        helper.succeed();
    }

    /** A villager must reach the bed without planning a step inside a lab block. */
    public static void aVillagerReachesABedBehindASequencerACableRowAndAnIncubator(
            GameTestHelper helper) {
        BlockPos start = new BlockPos(11, 1, 3);
        SequencerGameTests.placeAssembled(helper, start.south(3));
        for (int x = -2; x <= 2; x++) {
            helper.setBlock(start.offset(x, 0, 7), BlockInit.POWER_CONDUIT.get());
            // A low beam leaves room to walk but prevents a jump over the cable.
            helper.setBlock(start.offset(x, 2, 7), Blocks.STONE);
        }
        IncubatorFixtures.place(helper, start.south(10));
        BlockPos bed = start.south(13);
        var player = helper.makeMockPlayer(GameType.CREATIVE);
        player.setYRot(0);
        player.setItemInHand(
                InteractionHand.MAIN_HAND, new ItemStack(Items.BED.pick(DyeColor.RED)));
        MachineFrameworkGameTests.use(helper, player, bed.below(), Direction.UP);
        helper.assertBlockPresent(Blocks.BED.pick(DyeColor.RED), bed);

        Villager villager = helper.spawnWithNoFreeWill(EntityTypes.VILLAGER, start);
        villager.setOnGround(true);
        var navigation = villager.getNavigation();
        var target = helper.absolutePos(bed);
        var path = navigation.createPath(target.above(), 0);
        helper.assertTrue(path != null && path.canReach(), "no path to the bed");
        helper.assertTrue(navigation.moveTo(path, 1.0), "villager did not start");
        var walk = new Walk(helper, villager, target);
        walk.checkPath();
        helper.onEachTick(walk::tick);
    }

    private static final class Walk {
        private final GameTestHelper helper;
        private final Villager villager;
        private final BlockPos bed;
        private final Set<Block> obstacles = new HashSet<>(machines());
        private Vec3 last;
        private int stillTicks;

        private Walk(GameTestHelper helper, Villager villager, BlockPos bed) {
            this.helper = helper;
            this.villager = villager;
            this.bed = bed;
            obstacles.addAll(cables());
            last = villager.position();
        }

        private void checkPath() {
            var path = villager.getNavigation().getPath();
            if (path == null) {
                return;
            }
            for (int i = 0; i < path.getNodeCount(); i++) {
                BlockPos pos = path.getNodePos(i);
                if (obstacles.contains(helper.getLevel().getBlockState(pos).getBlock())) {
                    helper.fail("Path enters a lab block at " + pos);
                }
            }
        }

        private void tick() {
            checkPath();
            helper.assertTrue(villager.isAlive(), "Villager did not survive the walk");
            BlockPos feet = villager.blockPosition();
            if (feet.equals(bed) || feet.below().equals(bed)) {
                helper.succeed();
                return;
            }
            if (last.distanceToSqr(villager.position()) < MIN_MOVEMENT_SQUARED) {
                stillTicks++;
                if (stillTicks > MAX_STILL_TICKS) {
                    helper.fail("Villager stuck at " + feet);
                }
            } else {
                last = villager.position();
                stillTicks = 0;
            }
        }
    }
}
