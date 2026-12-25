package net.dumbcode.projectnublar.gametest.power;

import static net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests.makeMenuPlayer;
import static net.dumbcode.projectnublar.gametest.power.AdvancedGeneratorFixtures.PART_SETS;
import static net.dumbcode.projectnublar.gametest.power.AdvancedGeneratorFixtures.build;
import static net.dumbcode.projectnublar.gametest.power.AdvancedGeneratorFixtures.parts;
import static net.dumbcode.projectnublar.gametest.power.PowerFlowFixtures.networkAt;

import java.util.ArrayList;
import java.util.List;
import net.blay09.mods.balm.world.BalmContainerProvider;
import net.dumbcode.projectnublar.block.AdvancedGeneratorBlock;
import net.dumbcode.projectnublar.block.ConduitBlock;
import net.dumbcode.projectnublar.block.GeneratorBlock;
import net.dumbcode.projectnublar.block.entity.AdvancedGeneratorBlockEntity;
import net.dumbcode.projectnublar.block.entity.AdvancedGeneratorPartBlockEntity;
import net.dumbcode.projectnublar.gametest.machine.MachineDropGameTests;
import net.dumbcode.projectnublar.gametest.machine.MachineDropGameTests.Action;
import net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests;
import net.dumbcode.projectnublar.gametest.machine.SequencerPipeGameTests.Pipe;
import net.dumbcode.projectnublar.machine.HoverInfoProvider;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.SectionPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.BlockPositionSource;
import net.minecraft.world.level.gameevent.DynamicGameEventListener;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.gameevent.GameEventListener;
import net.minecraft.world.level.gameevent.PositionSource;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;

/** The Advanced Generator's footprint, drops, loaded cells and outside connections. */
public final class AdvancedGeneratorBlockGameTests {
    private static final BlockPos CORE = new BlockPos(6, 1, 6);
    private static final BlockPos LAST = CORE.offset(1, 1, -3);
    private static final int SILENT = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
    private static final int FUEL = 7;

    private AdvancedGeneratorBlockGameTests() {
        throw new AssertionError();
    }

    private static AdvancedGeneratorFixtures place(GameTestHelper helper) {
        return AdvancedGeneratorFixtures.place(
                helper, makeMenuPlayer(helper, CORE), CORE, Direction.NORTH);
    }

    // Compute the expected layout independently of the block's offset table.
    private static BlockPos cell(BlockPos core, Direction facing, int index) {
        return core.relative(facing, index % 8 / 2)
                .relative(facing.getClockWise(), index % 2)
                .above(index / 8);
    }

    /** The display end stays at the target and the footprint grows away from the player. */
    public static void advancedGeneratorItemPlacesSixteenCellsInEachFacing(GameTestHelper helper) {
        ServerPlayer player = makeMenuPlayer(helper, CORE);
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            var placed = AdvancedGeneratorFixtures.place(helper, player, CORE, facing);
            checkCells(helper, CORE, facing, placed.core());
            helper.assertTrue(!placed.core().isSwitchedOn(), "new generator started");
            helper.assertTrue(placed.pump().consumesAction(), "pump use failed facing " + facing);
            helper.assertTrue(player.containerMenu == player.inventoryMenu, "pump opened a menu");
            helper.getLevel().removeBlock(placed.core().getBlockPos(), false);
            checkGone(helper, facing);
        }
        helper.succeed();
    }

    private static void checkCells(
            GameTestHelper helper,
            BlockPos core,
            Direction facing,
            AdvancedGeneratorBlockEntity owner) {
        for (int i = 0; i < 16; i++) {
            BlockPos pos = cell(core, facing, i);
            BlockState state = helper.getBlockState(pos);
            helper.assertBlockPresent(BlockInit.ADVANCED_GENERATOR.get(), pos);
            helper.assertValueEqual(
                    state.getValue(AdvancedGeneratorBlock.CELL), i, "cell at " + pos);
            helper.assertValueEqual(
                    state.getValue(AdvancedGeneratorBlock.FACING), facing, "facing");
            helper.assertTrue(!state.hasProperty(GeneratorBlock.LIT), "lit property at " + pos);
            for (var type : PathComputationType.values()) {
                helper.assertTrue(!state.isPathfindable(type), type + " path into " + pos);
            }
            BlockPos world = helper.absolutePos(pos);
            helper.assertValueEqual(helper.getLevel().getLightEmission(world), 0, "emitted light");
            var level = helper.getLevel();
            var outline = state.getShape(level, world);
            var origin = helper.absolutePos(core);
            var whole = helper.getBlockState(core).getShape(level, origin).move(origin);
            helper.assertTrue(
                    !Shapes.joinIsNotEmpty(whole, outline.move(world), BooleanOp.NOT_SAME),
                    "outline at " + pos);
            var collision = state.getCollisionShape(level, world);
            var clipped = Shapes.join(outline, Shapes.block(), BooleanOp.AND);
            helper.assertTrue(
                    !Shapes.joinIsNotEmpty(clipped, collision, BooleanOp.NOT_SAME),
                    "collision at " + pos);
            var box = collision.bounds();
            int row = i % 8 / 2;
            double depth = facing.getStepX() == 0 ? box.getZsize() : box.getXsize();
            double expected = row == 0 || row == 3 ? 11 : 16;
            helper.assertTrue(Math.abs(depth * 16 - expected) <= 1, "cell depth at " + pos);
            helper.assertTrue(
                    AdvancedGeneratorBlock.findCore(helper.getLevel(), world, state) == owner,
                    "wrong core at " + pos);
            if (i != 0) {
                helper.getBlockEntity(pos, AdvancedGeneratorPartBlockEntity.class);
            }
        }
    }

    /** Even a solid block in the last cell prevents the entire placement. */
    public static void advancedGeneratorNeedsAllSixteenCellsFree(GameTestHelper helper) {
        helper.setBlock(LAST, Blocks.STONE);
        refused(helper, makeMenuPlayer(helper, CORE), helper.absolutePos(CORE));
        helper.succeed();
    }

    /** A living entity in any one of the sixteen collision boxes vetoes placement. */
    public static void advancedGeneratorIsRefusedByAnEntityInAnyCell(GameTestHelper helper) {
        ServerPlayer player = makeMenuPlayer(helper, CORE);
        for (int i = 0; i < 16; i++) {
            var pig = helper.spawnWithNoFreeWill(EntityTypes.PIG, cell(CORE, Direction.NORTH, i));
            refused(helper, player, helper.absolutePos(CORE));
            pig.discard();
        }
        helper.succeed();
    }

    /** The player placing the item cannot stand inside its far end. */
    public static void advancedGeneratorIsRefusedAroundThePlayer(GameTestHelper helper) {
        ServerPlayer player = makeMenuPlayer(helper, CORE);
        player.setPos(Vec3.atBottomCenterOf(helper.absolutePos(LAST.below())));
        refused(helper, player, helper.absolutePos(CORE));
        helper.succeed();
    }

    /** A valid core cannot put the roof above the ceiling or the front past the border. */
    public static void advancedGeneratorIsRefusedAtTheBuildHeightAndTheWorldBorder(
            GameTestHelper helper) {
        ServerPlayer player = makeMenuPlayer(helper, CORE);
        BlockPos pos = helper.absolutePos(CORE);
        var level = helper.getLevel();
        refused(helper, player, pos.atY(level.getMaxY()));
        var border = level.getWorldBorder();
        double x = border.getCenterX();
        double z = border.getCenterZ();
        double size = border.getSize();
        try {
            border.setCenter(pos.getX(), pos.getZ());
            border.setSize(4);
            helper.assertTrue(border.isWithinBounds(pos), "core outside test border");
            helper.assertTrue(!border.isWithinBounds(pos.north(3)), "front inside test border");
            refused(helper, player, pos);
        } finally {
            border.setSize(size);
            border.setCenter(x, z);
        }
        helper.succeed();
    }

    private static void refused(GameTestHelper helper, ServerPlayer player, BlockPos core) {
        var level = helper.getLevel();
        BlockState[] before = new BlockState[16];
        for (int i = 0; i < 16; i++) {
            before[i] = level.getBlockState(cell(core, Direction.NORTH, i));
        }
        var result = AdvancedGeneratorFixtures.tryPlace(player, core, Direction.NORTH);
        helper.assertTrue(result == InteractionResult.FAIL, "placement was not refused at " + core);
        helper.assertValueEqual(player.getMainHandItem().getCount(), 2, "items after refusal");
        for (int i = 0; i < 16; i++) {
            BlockPos pos = cell(core, Direction.NORTH, i);
            helper.assertValueEqual(level.getBlockState(pos), before[i], "changed block at " + pos);
        }
    }

    /** Mining any cell in survival drops only the fitted parts and the contents of the core. */
    public static void aPlayerBreakGivesEachPlacedPartOnce(GameTestHelper helper) {
        checkEachCell(helper, CORE, Action.SURVIVAL);
        helper.succeed();
    }

    /** A creative break suppresses the block loot and still empties the fuel slots. */
    public static void aCreativeBreakGivesNoPart(GameTestHelper helper) {
        var creative = (ServerPlayer) helper.makeMockServerPlayer(GameType.CREATIVE);
        var builder = makeMenuPlayer(helper, CORE);
        for (int mask : PART_SETS) {
            for (int i = 0; i < 16; i++) {
                build(helper, builder, CORE, mask).fuel(FUEL);
                mine(helper, creative, cell(CORE, Direction.NORTH, i));
                checkGone(helper, Direction.NORTH);
                checkDrops(helper, 0, FUEL);
                helper.getEntities(EntityTypes.ITEM).forEach(ItemEntity::discard);
            }
        }
        helper.succeed();
    }

    private static void mine(GameTestHelper helper, ServerPlayer player, BlockPos pos) {
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        BlockPos target = helper.absolutePos(pos);
        var breaks = new BreakListener(target);
        var listener = new DynamicGameEventListener<>(breaks);
        listener.add(helper.getLevel());
        try {
            helper.assertTrue(player.gameMode.destroyBlock(target), "break " + pos);
            helper.assertValueEqual(breaks.positions, List.of(target), "block destroy events");
        } finally {
            listener.remove(helper.getLevel());
        }
    }

    private static final class BreakListener implements GameEventListener {
        private final PositionSource source;
        private final List<BlockPos> positions = new ArrayList<>();

        private BreakListener(BlockPos target) {
            source = new BlockPositionSource(target);
        }

        @Override
        public PositionSource getListenerSource() {
            return source;
        }

        @Override
        public int getListenerRadius() {
            return 4;
        }

        @Override
        public boolean handleGameEvent(
                ServerLevel level, Holder<GameEvent> event, GameEvent.Context context, Vec3 pos) {
            if (event != GameEvent.BLOCK_DESTROY) {
                return false;
            }
            positions.add(BlockPos.containing(pos));
            return true;
        }
    }

    private static void checkGone(GameTestHelper helper, Direction facing) {
        for (int i = 0; i < 16; i++) {
            helper.assertBlockPresent(Blocks.AIR, cell(CORE, facing, i));
        }
    }

    static int count(GameTestHelper helper, Item item) {
        int total = 0;
        for (ItemEntity entity : helper.getEntities(EntityTypes.ITEM)) {
            if (entity.getItem().getItem() == item) {
                total += entity.getItem().getCount();
            }
        }
        return total;
    }

    private static void checkDrops(GameTestHelper helper, int mask, int coal) {
        helper.assertValueEqual(
                count(helper, BlockInit.ADVANCED_GENERATOR.get().asItem()), 0, "generator items");
        var expected = parts(mask);
        for (Item part : parts(31)) {
            helper.assertValueEqual(
                    count(helper, part), expected.contains(part) ? 1 : 0, "drops of " + part);
        }
        helper.assertValueEqual(count(helper, Items.COAL), coal, "coal dropped");
    }

    /** A blast gives all the parts and fuel even with block drop decay. */
    public static void anExplosionWithDropDecayGivesEachPlacedPartOnce(GameTestHelper helper) {
        var level = helper.getLevel();
        var rules = level.getGameRules();
        boolean previous = rules.get(GameRules.BLOCK_EXPLOSION_DROP_DECAY);
        try {
            rules.set(GameRules.BLOCK_EXPLOSION_DROP_DECAY, true, level.getServer());
            checkEachCell(helper, CORE, Action.EXPLOSION);
        } finally {
            rules.set(GameRules.BLOCK_EXPLOSION_DROP_DECAY, previous, level.getServer());
        }
        helper.succeed();
    }

    /** A breaker collects the parts and the contents of each fuel slot. */
    public static void aQuestionThenARemovalGivesEachPlacedPartOnce(GameTestHelper helper) {
        checkEachCell(helper, CORE, Action.QUERY_AND_REMOVE);
        checkEachCell(helper, CORE, Action.BREAK_HOOK_AND_QUERY);
        helper.succeed();
    }

    /** Every cell previews the same parts without spending fuel or changing the world. */
    public static void aQuestionForTheDropsAloneChangesNothing(GameTestHelper helper) {
        checkEachCell(helper, CORE, Action.QUERY_ONLY);
        helper.succeed();
    }

    /** Both columns give the same loot when the generator spans two chunks. */
    public static void aGeneratorAcrossAChunkBorderGivesEachPlacedPartOnce(GameTestHelper helper) {
        checkEachCell(
                helper, MachineDropGameTests.eastOfChunkBorder(helper).west(), Action.SURVIVAL);
        helper.succeed();
    }

    private static void checkEachCell(GameTestHelper helper, BlockPos core, Action action) {
        ServerPlayer player = makeMenuPlayer(helper, core);
        List<BlockPos> cells = new ArrayList<>(16);
        for (int i = 0; i < 16; i++) {
            cells.add(cell(core, Direction.NORTH, i));
        }
        var fuel =
                List.of(
                        new ItemStack(Items.COAL, FUEL),
                        new ItemStack(Items.STICK, 3),
                        new ItemStack(Items.BLAZE_ROD, 4),
                        new ItemStack(Items.CHARCOAL, 2));
        for (int mask : PART_SETS) {
            for (BlockPos target : cells) {
                build(helper, player, core, mask);
                MachineDropGameTests.checkCell(
                        helper,
                        action,
                        cells,
                        target,
                        parts(mask),
                        fuel,
                        () -> mine(helper, player, target));
            }
        }
    }

    /** Pick block gives the assembled item, but even a complete generator drops only parts. */
    public static void aCompleteGeneratorGivesNoAssembledItem(GameTestHelper helper) {
        var player = makeMenuPlayer(helper, CORE);
        var assembled = new ItemStack(BlockInit.ADVANCED_GENERATOR.get());
        var level = helper.getLevel();
        for (int mask : PART_SETS) {
            build(helper, player, CORE, mask);
            for (int i = 0; i < 16; i++) {
                var pos = helper.absolutePos(cell(CORE, Direction.NORTH, i));
                var state = level.getBlockState(pos);
                var picked = state.getCloneItemStack(level, pos, false);
                helper.assertTrue(ItemStack.matches(picked, assembled), "pick at " + pos);
                var drops = Block.getDrops(state, level, pos, level.getBlockEntity(pos));
                helper.assertFalse(drops.isEmpty(), "empty loot at " + pos);
                for (ItemStack drop : drops) {
                    helper.assertFalse(drop.is(assembled.getItem()), "assembled drop at " + pos);
                }
            }
            level.removeBlock(helper.absolutePos(CORE), false);
        }
        helper.succeed();
    }

    /** World destruction spills two stacks of the same fuel once, beside the part loot. */
    public static void theFuelDropsOnceBesideTheParts(GameTestHelper helper) {
        var player = makeMenuPlayer(helper, CORE);
        var level = helper.getLevel();
        for (int mask : PART_SETS) {
            for (int i = 0; i < 16; i++) {
                var placed = build(helper, player, CORE, mask);
                placed.fuel(7);
                placed.core().setItem(3, new ItemStack(Items.COAL, 11));
                var pos = helper.absolutePos(cell(CORE, Direction.NORTH, i));
                helper.assertTrue(level.destroyBlock(pos, true), "destroy at " + pos);
                checkGone(helper, Direction.NORTH);
                checkDrops(helper, mask, 18);
                helper.getEntities(EntityTypes.ITEM).forEach(ItemEntity::discard);
            }
        }
        helper.succeed();
    }

    /** A second generator occupying two gaps in the first keeps every cell and its fuel. */
    public static void advancedGeneratorLeavesTheGeneratorBesideItWhole(GameTestHelper helper) {
        // Farther from the arena's wall: the second footprint runs three blocks past the first.
        BlockPos core = CORE.south(6);
        var first =
                AdvancedGeneratorFixtures.place(
                        helper, makeMenuPlayer(helper, core), core, Direction.NORTH);
        BlockPos beside = cell(core, Direction.NORTH, 7);
        for (BlockPos pos : List.of(beside, beside.above())) {
            helper.getLevel()
                    .setBlock(helper.absolutePos(pos), Blocks.AIR.defaultBlockState(), SILENT);
        }
        var second =
                AdvancedGeneratorFixtures.place(helper, first.player(), beside, Direction.NORTH);
        second.fuel(FUEL);
        mine(helper, first.player(), core);
        for (int i = 0; i < 16; i++) {
            if (i != 7 && i != 15) {
                helper.assertBlockPresent(Blocks.AIR, cell(core, Direction.NORTH, i));
            }
        }
        checkCells(helper, beside, Direction.NORTH, second.core());
        helper.assertValueEqual(second.core().getItem(0).getCount(), FUEL, "neighbour's fuel");
        checkDrops(helper, 31, 0);
        helper.succeed();
    }

    /** A saved core detects a silently lost cell on its first tick back and drops only once. */
    public static void advancedGeneratorCoreFindsAGapAfterALoadAndBreaksOnce(
            GameTestHelper helper) {
        var placed = place(helper);
        placed.fuel(FUEL);
        var level = helper.getLevel();
        var core = placed.core();
        var saved = core.saveWithFullMetadata(level.registryAccess());
        level.removeBlockEntity(core.getBlockPos());
        level.setBlock(helper.absolutePos(LAST), Blocks.AIR.defaultBlockState(), SILENT);
        helper.assertBlockPresent(BlockInit.ADVANCED_GENERATOR.get(), CORE);
        checkDrops(helper, 0, 0);
        var loaded =
                BlockEntity.loadStatic(
                        core.getBlockPos(), core.getBlockState(), saved, level.registryAccess());
        helper.assertTrue(loaded instanceof AdvancedGeneratorBlockEntity, "failed to load core");
        level.setBlockEntity(loaded);
        helper.startSequence()
                .thenExecuteAfter(1, () -> checkGone(helper, Direction.NORTH))
                .thenExecuteAfter(2, () -> checkDrops(helper, 31, FUEL))
                .thenSucceed();
    }

    /** Use clears a known orphan without loot and leaves a part across a chunk edge alone. */
    public static void advancedGeneratorOrphanCellGoesAtItsNextUse(GameTestHelper helper) {
        var placed = place(helper);
        checkUnloadedCore(placed);
        helper.getLevel()
                .setBlock(placed.core().getBlockPos(), Blocks.AIR.defaultBlockState(), SILENT);
        helper.assertBlockPresent(BlockInit.ADVANCED_GENERATOR.get(), LAST);
        BlockState orphan = helper.getBlockState(LAST);
        helper.assertTrue(placed.useAt(LAST, Direction.EAST).consumesAction(), "orphan use");
        helper.assertBlockPresent(Blocks.AIR, LAST);

        // Restore just the orphan for each tool, without triggering a neighbour update.
        BlockPos pos = helper.absolutePos(LAST);
        for (Item tool : List.of(Items.DYE.pick(DyeColor.RED), Items.WET_SPONGE)) {
            helper.assertTrue(helper.getLevel().setBlock(pos, orphan, SILENT), "restore orphan");
            var use = placed.useAtWorldPosition(pos, Direction.EAST, new ItemStack(tool));
            helper.assertValueEqual(use, InteractionResult.SUCCESS, "orphan use with " + tool);
            helper.assertBlockPresent(Blocks.AIR, LAST);
            helper.assertTrue(
                    ItemStack.matches(placed.player().getMainHandItem(), new ItemStack(tool)),
                    "orphan consumed " + tool);
        }
        helper.assertTrue(helper.getEntities(EntityTypes.ITEM).isEmpty(), "orphan dropped loot");
        helper.succeed();
    }

    /** Returns the last loaded block in this row, looking east or west toward the source. */
    static BlockPos edgeMaster(ServerLevel level, BlockPos origin, Direction sourceSide) {
        int x = SectionPos.blockToSectionCoord(origin.getX());
        int z = SectionPos.blockToSectionCoord(origin.getZ());
        var chunks = level.getChunkSource();
        int step = sourceSide == Direction.WEST ? -1 : 1;
        while (chunks.getChunkNow(x + step, z) != null) {
            x += step;
        }
        int edge = SectionPos.sectionToBlockCoord(x, step > 0 ? 15 : 0);
        return new BlockPos(edge, level.getMaxY() - 2, origin.getZ());
    }

    /** Loads only the owner and gets its loot before any tick or neighbour update. */
    static List<ItemStack> dropsAtEdge(
            GameTestHelper helper, BlockEntity original, Direction sourceSide) {
        var level = helper.getLevel();
        var chunks = level.getChunkSource();
        var pos = edgeMaster(level, original.getBlockPos(), sourceSide);
        var old = level.getBlockState(pos);
        helper.assertTrue(old.isAir(), "occupied edge " + pos);
        try {
            helper.assertTrue(level.setBlock(pos, original.getBlockState(), SILENT), "owner");
            var owner = GridMemoryFixtures.blockEntityAt(helper, pos, BlockEntity.class);
            var saved = original.saveWithoutMetadata(level.registryAccess());
            GridMemoryFixtures.load(helper, owner, saved);
            var source = pos.relative(sourceSide);
            int x = SectionPos.blockToSectionCoord(source.getX());
            int z = SectionPos.blockToSectionCoord(source.getZ());
            helper.assertTrue(chunks.getChunkNow(x, z) == null, "source loaded");
            var drops = Block.getDrops(owner.getBlockState(), level, pos, owner);
            helper.assertTrue(chunks.getChunkNow(x, z) == null, "loot loaded source");
            return List.copyOf(drops);
        } finally {
            level.setBlock(pos, old, Block.UPDATE_SKIP_ALL_SIDEEFFECTS);
        }
    }

    // Use the last loaded chunk in this row. No tickets or neighbour updates at the edge.
    private static void checkUnloadedCore(AdvancedGeneratorFixtures placed) {
        var helper = placed.helper();
        var level = helper.getLevel();
        BlockPos core = edgeMaster(level, placed.core().getBlockPos(), Direction.EAST).east();
        int x = SectionPos.blockToSectionCoord(core.getX());
        int z = SectionPos.blockToSectionCoord(core.getZ());
        BlockPos part = core.west(3);
        BlockState state =
                BlockInit.ADVANCED_GENERATOR
                        .get()
                        .defaultBlockState()
                        .setValue(AdvancedGeneratorBlock.FACING, Direction.WEST)
                        .setValue(AdvancedGeneratorBlock.CELL, 6);
        BlockState old = level.getBlockState(part);
        helper.assertTrue(old.isAir(), "occupied test position " + part);
        try {
            helper.assertTrue(level.setBlock(part, state, SILENT), "part placement at " + part);
            checkEmptyPart(helper, part);
            var use = placed.useAtWorldPosition(part, Direction.WEST);
            helper.assertTrue(!use.consumesAction(), "unloaded core answered");
            Item dye = Items.DYE.pick(DyeColor.RED);
            var dyed = placed.useAtWorldPosition(part, Direction.WEST, new ItemStack(dye));
            helper.assertValueEqual(dyed, InteractionResult.PASS, "dye with unloaded core");
            helper.assertTrue(
                    ItemStack.matches(placed.player().getMainHandItem(), new ItemStack(dye)),
                    "unloaded core took dye");
            helper.assertValueEqual(level.getBlockState(part), state, "unloaded core lost a part");
            helper.assertTrue(
                    level.getChunkSource().getChunkNow(x, z) == null, "part loaded the core chunk");
        } finally {
            level.setBlock(part, old, SILENT);
        }
    }

    /** Hoppers above and beside the generator pass coal to the core and keep the stone. */
    public static void aHopperFuelsFromAboveAndFromTheFourSides(GameTestHelper helper) {
        var placed = place(helper);
        var hoppers =
                List.of(
                        MachineFrameworkGameTests.placeHopper(helper, LAST.above(), Direction.DOWN),
                        MachineFrameworkGameTests.placeHopper(
                                helper, LAST.north(), Direction.SOUTH),
                        MachineFrameworkGameTests.placeHopper(helper, LAST.east(), Direction.WEST),
                        MachineFrameworkGameTests.placeHopper(
                                helper, CORE.south(), Direction.NORTH),
                        MachineFrameworkGameTests.placeHopper(helper, CORE.west(), Direction.EAST));
        for (var hopper : hoppers) {
            hopper.setItem(0, new ItemStack(Items.STONE));
            hopper.setItem(1, new ItemStack(Items.COAL, 2));
        }
        helper.startSequence()
                .thenIdle(40)
                .thenExecute(() -> {
                    for (var hopper : hoppers) {
                        String where = " in hopper at " + hopper.getBlockPos();
                        helper.assertValueEqual(hopper.countItem(Items.STONE), 1, "stone" + where);
                        helper.assertValueEqual(hopper.countItem(Items.COAL), 0, "coal" + where);
                    }
                    helper.assertValueEqual(placed.core().countItem(Items.COAL), 10, "core fuel");
                    helper.assertValueEqual(placed.core().countItem(Items.STONE), 0, "core stone");
                })
                .thenSucceed();
    }

    /** Pipes can also feed the underside. Every face refuses fuel without the console. */
    public static void aPipePutsFuelInAtEachOfThe40OutsidePlaces(GameTestHelper helper, Pipe pipe) {
        var placed = place(helper);
        placed.checkFuelTransfer(CORE, pipe);
        placed.checkFuelTransfer(LAST, pipe);
        checkFuelFaces(placed, pipe, 1);
        helper.getLevel().removeBlock(placed.core().getBlockPos(), false);
        checkFuelFaces(build(helper, placed.player(), CORE, 15), pipe, 0);
        helper.succeed();
    }

    private static void checkFuelFaces(AdvancedGeneratorFixtures placed, Pipe pipe, int expected) {
        var helper = placed.helper();
        placed.forEachOutsideFace((cell, side) -> {
            String where = " at " + cell + " on " + side;
            int moved =
                    pipe.move(
                            helper.getLevel(),
                            cell,
                            side,
                            ItemStack.EMPTY,
                            new ItemStack(Items.COAL),
                            true);
            helper.assertValueEqual(moved, expected, "coal transferred" + where);
            helper.assertValueEqual(
                    placed.core().countItem(Items.COAL), expected, "coal in the core" + where);
            placed.core().clearContent();
        });
    }

    /** A part loses its slots and hover lines as soon as its core goes away. */
    public static void advancedGeneratorPartGivesNoSlotWithoutALoadedCore(GameTestHelper helper) {
        var placed = place(helper);
        BlockEntity core = placed.core();
        helper.assertTrue(
                core instanceof BalmContainerProvider provider && provider.getContainer() == core,
                "core does not offer its own inventory");
        var part = helper.getBlockEntity(LAST, AdvancedGeneratorPartBlockEntity.class);
        helper.assertTrue(part.getContainer() == placed.core(), "part has a separate inventory");
        placed.fill();
        helper.assertValueEqual(part.getEnergyStorage().getCapacity(), 0, "unsided part");
        helper.assertValueEqual(placed.core().getEnergyStorage().getEnergy(), 0, "unsided core");
        placed.assertStored(80_000);
        helper.getLevel()
                .setBlock(placed.core().getBlockPos(), Blocks.AIR.defaultBlockState(), SILENT);
        checkEmptyPart(helper, helper.absolutePos(LAST));
        helper.setBlock(LAST.east(), Blocks.STONE);
        helper.assertBlockPresent(BlockInit.ADVANCED_GENERATOR.get(), LAST);
        helper.startSequence()
                .thenExecuteAfter(
                        2,
                        () -> {
                            helper.assertBlockPresent(Blocks.AIR, LAST);
                            checkDrops(helper, 0, 0);
                        })
                .thenSucceed();
    }

    private static void checkEmptyPart(GameTestHelper helper, BlockPos worldPos) {
        var entity = helper.getLevel().getBlockEntity(worldPos);
        if (!(entity instanceof AdvancedGeneratorPartBlockEntity part)) {
            throw helper.assertionException(Component.literal("Missing part at " + worldPos));
        }
        helper.assertValueEqual(part.getContainer().getContainerSize(), 0, "orphan slots");
        helper.assertValueEqual(part.getEnergyStorage().getCapacity(), 0, "orphan buffer");
        List<Component> lines = new ArrayList<>();
        part.addHoverLines(lines::add, helper.getLevel().getGameTime());
        helper.assertTrue(lines.isEmpty(), "orphan hover lines");
    }

    /** A cable can pull and receive a push at the right socket. The upper end gives neither. */
    public static void advancedGeneratorGivesEnergyThroughAPartCell(GameTestHelper helper) {
        var placed = place(helper);
        placed.fill();
        BlockPos pos = AdvancedGeneratorFixtures.RIGHT;
        BlockPos end = LAST.east();
        helper.setBlock(pos, PowerTestInit.CABLE.get());
        helper.setBlock(end, PowerTestInit.CABLE.get());
        var cable = helper.getBlockEntity(pos, TestCableBlockEntity.class);
        var upper = helper.getBlockEntity(end, TestCableBlockEntity.class);
        helper.startSequence()
                .thenIdle(3)
                .thenExecute(() -> {
                    helper.assertTrue(cable.takenFe() > 0, "no energy pulled through part");
                    helper.assertValueEqual(upper.takenFe(), 0L, "pull at the upper end");
                    helper.assertValueEqual(
                            cable.heldFe() + placed.core().buffer().getEnergy(),
                            80_000,
                            "core and cable total");
                    helper.destroyBlock(pos);
                    helper.destroyBlock(end);
                })
                .thenIdle(2)
                .thenExecute(() -> {
                    helper.setBlock(pos, PowerTestInit.CABLE.get());
                    helper.getBlockEntity(pos, TestCableBlockEntity.class).receiveOnly();
                    helper.setBlock(end, PowerTestInit.CABLE.get());
                    helper.getBlockEntity(end, TestCableBlockEntity.class).receiveOnly();
                })
                .thenExecuteAfter(
                        1,
                        () -> {
                            var receiver = helper.getBlockEntity(pos, TestCableBlockEntity.class);
                            var other = helper.getBlockEntity(end, TestCableBlockEntity.class);
                            helper.assertValueEqual(other.heldFe(), 0, "push at the upper end");
                            helper.assertValueEqual(
                                    receiver.heldFe(), 800, "first push to part cable");
                            helper.assertValueEqual(
                                    placed.core().buffer().getEnergy() + cable.heldFe(),
                                    79_200,
                                    "energy left after the push");
                        })
                .thenSucceed();
    }

    /** Each bank of eight cables reaches the one source through its own socket. */
    public static void advancedGeneratorJoinsOneNetworkWithOneSourceFromAnyCell(
            GameTestHelper helper) {
        var placed = placeWithConduits(helper);
        helper.startSequence()
                .thenExecuteAfter(
                        3,
                        () -> {
                            checkNetwork(helper);
                            mine(helper, placed.player(), LAST);
                            checkGone(helper, Direction.NORTH);
                            checkDrops(helper, 31, 0);
                        })
                .thenExecuteAfter(1, () -> checkDetachedConduits(helper))
                .thenSucceed();
    }

    private static void checkNetwork(GameTestHelper helper) {
        var network = networkAt(helper, CORE);
        helper.assertValueEqual(network.sourceCount(), 1, "source count");
        helper.assertValueEqual(network.conductorCount(), 32, "cells and side conduits");
        for (int i = 0; i < 16; i++) {
            BlockPos pos = cell(CORE, Direction.NORTH, i);
            helper.assertTrue(networkAt(helper, pos) == network, "separate cell " + i);
            helper.assertTrue(
                    networkAt(helper, pos.relative(outward(i))) == network,
                    "separate conduit at cell " + i);
        }
    }

    private static void checkDetachedConduits(GameTestHelper helper) {
        for (int i = 0; i < 16; i++) {
            BlockPos cell = cell(CORE, Direction.NORTH, i);
            helper.assertTrue(
                    PowerNetworkGameTests.networkOf(helper, cell) == null, "still joined " + cell);
            BlockPos pos = cell.relative(outward(i));
            Direction side = outward(i).getOpposite();
            var state = helper.getBlockState(pos);
            helper.assertTrue(
                    !state.getValue(PipeBlock.PROPERTY_BY_DIRECTION.get(side)), "arm " + pos);
            helper.assertTrue(
                    !state.getValue(ConduitBlock.GENERATOR_BY_DIRECTION.get(side)),
                    "long arm " + pos);
            var network = networkAt(helper, pos);
            helper.assertValueEqual(network.conductorCount(), 8, "conduits on side at " + pos);
            helper.assertValueEqual(network.sourceCount(), 0, "source left at " + pos);
        }
    }

    /** Only the two sockets get conduit arms, and both are plain. */
    public static void advancedGeneratorGetsPlainConduitArmsOnlyAtItsSockets(
            GameTestHelper helper) {
        placeWithConduits(helper);
        for (int i = 0; i < 16; i++) {
            Direction side = outward(i);
            BlockPos pos = cell(CORE, Direction.NORTH, i).relative(side);
            BlockState state = helper.getBlockState(pos);
            helper.assertValueEqual(
                    state.getValue(PipeBlock.PROPERTY_BY_DIRECTION.get(side.getOpposite())),
                    pos.equals(AdvancedGeneratorFixtures.LEFT)
                            || pos.equals(AdvancedGeneratorFixtures.RIGHT),
                    "arm at cell " + i);
            helper.assertFalse(
                    state.getValue(ConduitBlock.GENERATOR_BY_DIRECTION.get(side.getOpposite())),
                    "long arm at cell " + i);
        }
        helper.succeed();
    }

    private static Direction outward(int cell) {
        return cell % 2 == 0 ? Direction.WEST : Direction.EAST;
    }

    private static AdvancedGeneratorFixtures placeWithConduits(GameTestHelper helper) {
        for (int i = 0; i < 16; i++) {
            BlockPos pos = cell(CORE, Direction.NORTH, i).relative(outward(i));
            helper.setBlock(pos, BlockInit.POWER_CONDUIT.get());
        }
        return place(helper);
    }

    /** No generator kind or part provides a comparator signal, even when full. */
    public static void advancedGeneratorGivesNoComparatorSignal(GameTestHelper helper) {
        var placed = place(helper);
        placed.fuel(64);
        placed.fill();
        for (int i = 0; i < 16; i++) {
            checkComparator(helper, cell(CORE, Direction.NORTH, i));
        }
        PowerFlowFixtures.placeGenerator(helper, CORE.west()).setItem(0, new ItemStack(Items.COAL));
        helper.setBlock(CORE.west(2), BlockInit.CREATIVE_GENERATOR.get());
        checkComparator(helper, CORE.west());
        checkComparator(helper, CORE.west(2));
        helper.succeed();
    }

    private static void checkComparator(GameTestHelper helper, BlockPos pos) {
        var state = helper.getBlockState(pos);
        helper.assertTrue(!state.hasAnalogOutputSignal(), "comparator source at " + pos);
        helper.assertValueEqual(
                state.getAnalogOutputSignal(
                        helper.getLevel(), helper.absolutePos(pos), Direction.NORTH),
                0,
                "comparator output at " + pos);
    }

    /** An empty main hand lets a part that fits go on from the off hand at either cell. */
    public static void offHandPartFitsAnUnfinishedGenerator(GameTestHelper helper) {
        var placed = build(helper, makeMenuPlayer(helper, CORE), CORE, 1);
        var side = cell(CORE, Direction.NORTH, 1);
        var all = parts(31);
        Item housing = all.get(1);
        Item rack = all.get(2);
        Item breaker = all.get(3);

        placed.assertPartFirst(housing, () -> checkOffHand(placed, side, breaker, 1, false));
        checkOffHand(placed, CORE, housing, 3, true);
        placed.assertPartFirst(rack, () -> checkOffHand(placed, CORE, housing, 3, false));
        placed.assertPartFirst(rack, () -> checkOffHand(placed, side, Items.STICK, 3, false));
        // The breaker can go on before the rack, even though the hint names the rack.
        checkOffHand(placed, side, breaker, 11, true);
        helper.succeed();
    }

    private static void checkOffHand(
            AdvancedGeneratorFixtures placed, BlockPos pos, Item item, int mask, boolean fits) {
        var helper = placed.helper();
        var player = placed.player();
        var listener = (MachineFrameworkGameTests.RecordingPacketListener) player.connection;
        int before = listener.sent().size();
        var hand = InteractionHand.OFF_HAND;
        player.setItemInHand(hand, new ItemStack(item, 2));
        var main = placed.useAt(pos, Direction.UP);
        helper.assertTrue(
                fits ? main == InteractionResult.PASS : main.consumesAction(),
                "wrong main-hand result at " + pos);
        if (main == InteractionResult.PASS) {
            var hit = AdvancedGeneratorFixtures.hit(helper.absolutePos(pos), Direction.UP);
            var off =
                    player.gameMode.useItemOn(
                            player, helper.getLevel(), player.getOffhandItem(), hand, hit);
            helper.assertTrue(off.consumesAction(), "off hand failed at " + pos);
        }
        var state = placed.core().getBlockState();
        helper.assertValueEqual(state.getValue(AdvancedGeneratorBlock.PARTS), mask, "parts");
        helper.assertTrue(
                ItemStack.matches(player.getOffhandItem(), new ItemStack(item, fits ? 1 : 2)),
                "wrong off-hand stack at " + pos);
        int messages = 0;
        for (var packet : listener.sent().subList(before, listener.sent().size())) {
            if (packet instanceof ClientboundSystemChatPacket chat && chat.overlay()) {
                messages++;
            }
        }
        helper.assertValueEqual(messages, fits ? 0 : 1, "messages at " + pos);
    }

    /** All cells name the next part until the last part restores the five generator lines. */
    public static void anUnfinishedGeneratorNamesItsNextPartAtEveryCell(GameTestHelper helper) {
        var placed = build(helper, makeMenuPlayer(helper, CORE), CORE, 1);
        var all = parts(31);
        long chassis = checkMissingPart(placed, all.get(1));
        placed.addPart(placed.core().getBlockPos(), all.get(1));
        long housing = checkMissingPart(placed, all.get(2));
        helper.assertTrue(chassis != housing, "stale chassis hover key");
        for (Item item : all.subList(2, 5)) {
            placed.addPart(placed.core().getBlockPos(), item);
        }
        var lines = new ArrayList<Component>();
        placed.core().addHoverLines(lines::add, 0);
        helper.assertValueEqual(lines.size(), 5, "finished generator lines");
        helper.assertTrue(placed.core().hoverLinesKey(0) != housing, "stale housing hover key");
        helper.succeed();
    }

    private static long checkMissingPart(AdvancedGeneratorFixtures placed, Item needed) {
        var helper = placed.helper();
        var hint =
                Component.translatable(
                                "message.projectnublar.machine.part_first",
                                Component.translatable(needed.getDescriptionId()))
                        .withColor(HoverInfoProvider.FAULT_COLOUR);
        var name = placed.core().getBlockState().getBlock().getName();
        long key = placed.core().hoverLinesKey(0);
        for (int i = 0; i < 16; i++) {
            BlockPos pos = cell(CORE, Direction.NORTH, i);
            var provider = (HoverInfoProvider) helper.getBlockEntity(pos, BlockEntity.class);
            var lines = new ArrayList<Component>();
            provider.addHoverLines(lines::add, 0);
            helper.assertValueEqual(lines, List.of(name, hint), "hover at " + pos);
            helper.assertValueEqual(provider.hoverLinesKey(0), key, "hover key at " + pos);
            placed.assertPartFirst(needed, () -> placed.useAt(pos, Direction.UP));
        }
        return key;
    }

    /** A part supplies the core's complete styled lines and its cache key. */
    public static void advancedGeneratorPartShowsTheCoresHoverLines(GameTestHelper helper) {
        var placed = place(helper);
        placed.fuel(FUEL);
        placed.fill();
        var core = placed.core();
        var part = helper.getBlockEntity(LAST, AdvancedGeneratorPartBlockEntity.class);
        long time = helper.getLevel().getGameTime();
        List<Component> expected = new ArrayList<>();
        List<Component> actual = new ArrayList<>();
        core.addHoverLines(expected::add, time);
        part.addHoverLines(actual::add, time);
        helper.assertTrue(!expected.isEmpty(), "missing core lines");
        helper.assertValueEqual(actual, expected, "hover lines");
        helper.assertValueEqual(part.hoverLinesKey(time), core.hoverLinesKey(time), "hover key");
        helper.succeed();
    }
}
