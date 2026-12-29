package net.dumbcode.projectnublar.gametest.power;

import static net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests.makeMenuPlayer;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.BiConsumer;
import net.dumbcode.projectnublar.block.AdvancedGeneratorBlock;
import net.dumbcode.projectnublar.block.AdvancedGeneratorCells;
import net.dumbcode.projectnublar.block.entity.AdvancedGeneratorBlockEntity;
import net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests.RecordingPacketListener;
import net.dumbcode.projectnublar.gametest.machine.SequencerPipeGameTests;
import net.dumbcode.projectnublar.power.PowerNetworkManager;
import net.dumbcode.projectnublar.power.rule.BreakerRule.State;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * One placed Advanced Generator and its player. Test positions are relative to the arena.
 *
 * @param helper the running test
 * @param player the server player who placed the generator
 * @param core the fuel and power owner at cell zero
 */
public record AdvancedGeneratorFixtures(
        GameTestHelper helper, ServerPlayer player, AdvancedGeneratorBlockEntity core) {
    static final BlockPos CORE = new BlockPos(6, 1, 6);
    static final BlockPos LEFT = socketNeighbour(CORE, Direction.NORTH, 2);
    static final BlockPos RIGHT = socketNeighbour(CORE, Direction.NORTH, 3);
    static final List<Integer> PART_SETS = List.of(1, 3, 7, 11, 15, 19, 23, 27, 31);
    private static final int SILENT = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    static AdvancedGeneratorFixtures place(GameTestHelper helper) {
        return place(helper, makeMenuPlayer(helper, CORE), CORE, Direction.NORTH);
    }

    // The position for a cable or a load outside the socket, in the same space as the core.
    static BlockPos socketNeighbour(BlockPos core, Direction facing, int cell) {
        Direction side = AdvancedGeneratorCells.socketFace(facing, cell);
        if (side == null) {
            throw new IllegalArgumentException("No socket on cell " + cell);
        }
        return AdvancedGeneratorCells.cellPos(core, facing, cell).relative(side);
    }

    static AdvancedGeneratorFixtures beside(GameTestHelper helper) {
        BlockPos next = CORE.east(2);
        return place(helper, makeMenuPlayer(helper, next), next, Direction.NORTH);
    }

    // SplitRun uses absolute positions far outside the arena. Its chunks must already be ready.
    static AdvancedGeneratorFixtures placeInRun(GameTestHelper helper, BlockPos pos) {
        ServerPlayer player = makeMenuPlayer(helper, CORE);
        player.setPos(Vec3.atBottomCenterOf(pos.south(2)));
        var result = tryPlace(player, pos, Direction.NORTH);
        helper.assertTrue(result.consumesAction(), "placement failed at " + pos);
        helper.assertValueEqual(player.getMainHandItem().getCount(), 1, "placed item");
        return new AdvancedGeneratorFixtures(
                helper,
                player,
                GridMemoryFixtures.blockEntityAt(helper, pos, AdvancedGeneratorBlockEntity.class));
    }

    /** Places with the registered item and checks the result and the player's stack. */
    public static AdvancedGeneratorFixtures place(
            GameTestHelper helper, ServerPlayer player, BlockPos core, Direction facing) {
        var assembled = BlockInit.ADVANCED_GENERATOR.get().asItem();
        var placed = placeItem(helper, player, core, facing, assembled);
        helper.assertValueEqual(
                placed.core.getBlockState().getValue(AdvancedGeneratorBlock.PARTS),
                31,
                "assembled item");
        return placed;
    }

    private static AdvancedGeneratorFixtures placeItem(
            GameTestHelper helper,
            ServerPlayer player,
            BlockPos core,
            Direction facing,
            Item item) {
        BlockPos pos = helper.absolutePos(core);
        player.setPos(Vec3.atBottomCenterOf(pos.relative(facing.getOpposite(), 2)));
        InteractionResult result = tryPlace(player, pos, facing, item);
        helper.assertTrue(result.consumesAction(), "placement failed at " + core);
        helper.assertValueEqual(
                player.getMainHandItem().getCount(),
                player.hasInfiniteMaterials() ? 2 : 1,
                "items left after placement");
        return new AdvancedGeneratorFixtures(
                helper, player, helper.getBlockEntity(core, AdvancedGeneratorBlockEntity.class));
    }

    /** Uses two stacked items at an absolute target, leaving the player where the test put them. */
    static InteractionResult tryPlace(ServerPlayer player, BlockPos pos, Direction facing) {
        return tryPlace(player, pos, facing, BlockInit.ADVANCED_GENERATOR.get().asItem());
    }

    static InteractionResult tryPlace(
            ServerPlayer player, BlockPos pos, Direction facing, Item item) {
        player.setYRot(facing.toYRot());
        ItemStack stack = new ItemStack(item, 2);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        BlockPos clicked =
                player.level().getBlockState(pos.below()).canBeReplaced() ? pos : pos.below();
        return stack.useOn(
                new UseOnContext(player, InteractionHand.MAIN_HAND, hit(clicked, Direction.UP)));
    }

    // Keep the expected bit order independent of the list used to give loot.
    static List<Item> parts(int mask) {
        var items =
                List.of(
                        ItemInit.ADVANCED_GENERATOR_CHASSIS.get(),
                        ItemInit.ADVANCED_GENERATOR_HOUSING.get(),
                        ItemInit.ADVANCED_GENERATOR_POWER_RACK.get(),
                        ItemInit.ADVANCED_GENERATOR_BREAKER_UNIT.get(),
                        ItemInit.ADVANCED_GENERATOR_CONTROL_CONSOLE.get());
        List<Item> placed = new ArrayList<>();
        for (int i = 0; i < items.size(); i++) {
            if ((mask & (1 << i)) != 0) {
                placed.add(items.get(i));
            }
        }
        return List.copyOf(placed);
    }

    static AdvancedGeneratorFixtures build(
            GameTestHelper helper, ServerPlayer player, BlockPos core, int mask) {
        var items = parts(mask);
        var placed = placeItem(helper, player, core, Direction.NORTH, items.getFirst());
        for (int i = 1; i < items.size(); i++) {
            placed.addPart(placed.core.getBlockPos(), items.get(i));
        }
        helper.assertValueEqual(
                placed.core.getBlockState().getValue(AdvancedGeneratorBlock.PARTS),
                mask,
                "parts after assembly");
        return placed;
    }

    void addPart(BlockPos worldPos, Item item) {
        var result = useAtWorldPosition(worldPos, Direction.UP, new ItemStack(item, 2));
        helper.assertTrue(result.consumesAction(), "could not add " + item + " at " + worldPos);
        helper.assertTrue(
                ItemStack.matches(player.getMainHandItem(), new ItemStack(item)),
                "wrong stack after adding " + item);
    }

    /**
     * Places a north-facing generator and releases its charge without waiting for a feed. In play a
     * new generator gives outside blocks nothing before its first tick and feed.
     */
    public static AdvancedGeneratorFixtures charged(GameTestHelper helper) {
        var placed = place(helper);
        placed.offer(400);
        return placed;
    }

    /** Leaves just the console to fit. Even a released charge must stay in this generator. */
    public static AdvancedGeneratorFixtures unfinished(GameTestHelper helper) {
        var placed = build(helper, makeMenuPlayer(helper, CORE), CORE, 15);
        placed.offer(400);
        return placed;
    }

    // As after the first tick in play: the line has allowed the tick, and a feed left the charge.
    private void offer(int amount) {
        core.allowTick(helper.getLevel().getGameTime());
        core.buffer().setEnergy(amount);
        core.leaveForOutside(amount);
    }

    /** Fits the last part with the player's hand. */
    public void finishAssembly() {
        addPart(core.getBlockPos(), ItemInit.ADVANCED_GENERATOR_CONTROL_CONSOLE.get());
        helper.assertValueEqual(
                core.getBlockState().getValue(AdvancedGeneratorBlock.PARTS),
                31,
                "finished generator");
    }

    /** Returns the absolute position of cell 2 in the north-facing test layout. */
    public BlockPos leftSocket() {
        return core.getBlockPos().north();
    }

    /** Removes only the core so the test can keep the same part and loader answer. */
    public void removeCore() {
        helper.assertTrue(
                helper.getLevel()
                        .setBlock(core.getBlockPos(), Blocks.AIR.defaultBlockState(), SILENT),
                "remove core");
    }

    /** Puts a different core in the gap with a charge distinct from the old one. */
    public AdvancedGeneratorFixtures replaceCore() {
        helper.assertTrue(
                helper.getLevel().setBlock(core.getBlockPos(), core.getBlockState(), SILENT),
                "replace core");
        var replacement = helper.getBlockEntity(CORE, AdvancedGeneratorBlockEntity.class);
        helper.assertTrue(replacement != core, "same core after replacement");
        var placed = new AdvancedGeneratorFixtures(helper, player, replacement);
        placed.offer(70);
        return placed;
    }

    /** A loader lookup and a committed request for 100 FE at an absolute cell position. */
    @FunctionalInterface
    public interface EnergyCheck {
        /** Checks the visible charge and the amount drawn, including a lookup without a side. */
        void check(BlockPos cell, @Nullable Direction side, int visible, int drawn);
    }

    /** Checks both sockets first so each refusal has a working transfer for comparison. */
    public void checkOutsideFaces(EnergyCheck lookup) {
        BlockPos left = leftSocket();
        BlockPos right = left.east();
        lookup.check(left, Direction.WEST, 400, 100);
        assertStored(300);
        lookup.check(right, Direction.EAST, 300, 100);
        assertStored(200);
        // Keep the original north lookup at the core. It faces another cell.
        lookup.check(core.getBlockPos(), Direction.NORTH, 0, 0);
        lookup.check(left, Direction.EAST, 0, 0);
        lookup.check(right, Direction.WEST, 0, 0);
        assertStored(200);
        forEachOutsideFace((cell, side) -> {
            if ((cell.equals(left) && side == Direction.WEST)
                    || (cell.equals(right) && side == Direction.EAST)) {
                return;
            }
            lookup.check(cell, side, 0, 0);
            assertStored(200);
        });
    }

    // The footprint gives the neighbour's face. A pipe asks at the opposite face on the cell.
    void forEachOutsideFace(BiConsumer<BlockPos, Direction> check) {
        Set<BlockPos> visited = new HashSet<>();
        AdvancedGeneratorCells.forEachOutsideNeighbour(
                core.getBlockPos(),
                Direction.NORTH,
                (pos, face) -> {
                    visited.add(pos);
                    check.accept(pos.relative(face), face.getOpposite());
                });
        helper.assertValueEqual(visited.size(), 40, "distinct outside places");
        helper.assertTrue(visited.contains(leftSocket().west()), "missing left socket");
        helper.assertTrue(visited.contains(leftSocket().east(2)), "missing right socket");
    }

    /** Checks every cell without a side while the left socket can supply energy. */
    public void checkWithoutSide(EnergyCheck lookup) {
        lookup.check(leftSocket(), Direction.WEST, 400, 100);
        assertStored(300);
        for (int cell = 0; cell < 16; cell++) {
            BlockPos pos =
                    AdvancedGeneratorCells.cellPos(core.getBlockPos(), Direction.NORTH, cell);
            lookup.check(pos, null, 0, 0);
            assertStored(300);
        }
    }

    /** Puts coal in the first fuel slot. */
    public void fuel(int count) {
        core.setItem(0, new ItemStack(Items.COAL, count));
        core.setChanged();
    }

    /** Checks that the pipe can take only the bucket. Leaves the core empty for the next cell. */
    public void checkFuelTransfer(BlockPos cellPos, SequencerPipeGameTests.Pipe pipe) {
        var level = helper.getLevel();
        BlockPos pos = helper.absolutePos(cellPos);
        var coal = new ItemStack(Items.COAL, 2);
        helper.assertValueEqual(
                pipe.move(level, pos, ItemStack.EMPTY, coal, true), 2, "insert at " + cellPos);
        helper.assertValueEqual(core.countItem(Items.COAL), 2, "fuel after insert");
        helper.assertValueEqual(
                pipe.move(level, pos, coal, ItemStack.EMPTY, false), 0, "trial at " + cellPos);
        helper.assertValueEqual(
                pipe.move(level, pos, coal, ItemStack.EMPTY, true), 0, "extract at " + cellPos);
        helper.assertValueEqual(core.countItem(Items.COAL), 2, "fuel after refusal");

        var bucket = new ItemStack(Items.BUCKET);
        core.setItem(1, bucket.copy());
        helper.assertValueEqual(
                pipe.move(level, pos, bucket, ItemStack.EMPTY, false), 1, "trial at " + cellPos);
        helper.assertValueEqual(core.countItem(Items.BUCKET), 1, "bucket after rollback");
        helper.assertValueEqual(
                pipe.move(level, pos, bucket, ItemStack.EMPTY, true), 1, "bucket at " + cellPos);
        helper.assertValueEqual(core.countItem(Items.BUCKET), 0, "bucket after extract");
        helper.assertValueEqual(core.countItem(Items.COAL), 2, "fuel after bucket extract");
        core.clearContent();
        core.setChanged();
    }

    /** Fills the energy buffer without burning fuel. */
    public void fill() {
        var storage = core.buffer();
        storage.setEnergy(storage.getCapacity());
    }

    int stored() {
        return core.buffer().getEnergy();
    }

    /** Checks the generator's own charge independently of the loader's answer. */
    public void assertStored(int expected) {
        helper.assertValueEqual(stored(), expected, "stored FE at " + core.getBlockPos());
    }

    void assertState(State expected) {
        helper.assertValueEqual(core.breakerState(), expected, "breaker at " + core.getBlockPos());
        helper.assertValueEqual(core.isTripped(), expected == State.TRIPPED, "trip");
        helper.assertValueEqual(
                core.isSwitchedOn(), expected == State.ON || expected == State.TRIPPED, "switch");
    }

    void click(State expected) {
        var menu = player.containerMenu;
        helper.assertTrue(pump().consumesAction(), "pump use was refused");
        helper.assertTrue(player.containerMenu == menu, "pump opened a menu");
        assertState(expected);
    }

    CompoundTag save() {
        return core.saveWithoutMetadata(helper.getLevel().registryAccess());
    }

    CompoundTag update() {
        return core.getUpdateTag(helper.getLevel().registryAccess());
    }

    AdvancedGeneratorBlockEntity copy(CompoundTag tag) {
        var copy = new AdvancedGeneratorBlockEntity(core.getBlockPos(), core.getBlockState());
        copy.setLevel(helper.getLevel());
        GridMemoryFixtures.load(helper, copy, tag);
        return copy;
    }

    AdvancedGeneratorFixtures reload() {
        var restored = copy(save());
        var level = helper.getLevel();
        level.removeBlockEntity(core.getBlockPos());
        level.setBlockEntity(restored);
        helper.assertTrue(level.getBlockEntity(core.getBlockPos()) == restored, "reload failed");
        return new AdvancedGeneratorFixtures(helper, player, restored);
    }

    // Start a network test from a running save. The next real burn precedes the first feed.
    void running(int storedFe) {
        fuel(1);
        CompoundTag tag = save();
        tag.putBoolean("switched_off", false);
        tag.putInt("energy", storedFe);
        GridMemoryFixtures.load(helper, core, tag);
        assertState(State.ON);
    }

    /**
     * Sets the generator's line back by some ticks and replays them at once, so the next tick is a
     * live one. The line must be whole and must have fed.
     */
    void ageBurnClock(int ticks) {
        var level = helper.getLevel();
        var manager = PowerNetworkManager.get(level);
        BlockPos pos = core.getBlockPos();
        manager.setBackForTests(pos, ticks);
        manager.settleForTests(pos, level.getGameTime());
        AwayLineFixtures.hold(level, pos, false);
    }

    /** Leaves the lit item this many ticks to burn, through the save. */
    void burnTicksLeft(int ticks) {
        CompoundTag tag = save();
        tag.putInt("burn_ticks_left", ticks);
        GridMemoryFixtures.load(helper, core, tag);
    }

    /** Uses the middle of the pump face on cell 11, inside the handle box in every facing. */
    public InteractionResult pump() {
        Direction facing = core.getBlockState().getValue(AdvancedGeneratorBlock.FACING);
        Direction side = facing.getClockWise();
        BlockPos pump = core.getBlockPos().relative(facing).relative(side).above();
        return useAtWorldPosition(pump, side);
    }

    /** Uses an empty hand at the centre of a face, preserving the player's sneak state. */
    public InteractionResult useAt(BlockPos cellPos, Direction face) {
        return useAtWorldPosition(helper.absolutePos(cellPos), face);
    }

    // In 26.2 relativePos rotates even an unrotated arena. Keep world positions in world space.
    InteractionResult useAtWorldPosition(BlockPos pos, Direction face) {
        return useAtWorldPosition(pos, face, ItemStack.EMPTY);
    }

    InteractionResult useAtWorldPosition(BlockPos pos, Direction face, ItemStack stack) {
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        return player.gameMode.useItemOn(
                player, helper.getLevel(), stack, InteractionHand.MAIN_HAND, hit(pos, face));
    }

    static BlockHitResult hit(BlockPos pos, Direction face) {
        return new BlockHitResult(Vec3.atCenterOf(pos).relative(face, 0.5), face, pos, false);
    }

    /** The hint that names one part, or three that all fit. The keys stand here in full. */
    static MutableComponent hint(List<Item> parts) {
        Object[] names =
                parts.stream()
                        .map(part -> Component.translatable(part.getDescriptionId() + ".short"))
                        .toArray();
        return Component.translatable(
                "message.projectnublar.machine."
                        + (names.length == 1 ? "part_first" : "three_parts"),
                names);
    }

    void assertPartFirst(Item needed, Runnable click) {
        assertHint(List.of(needed), click);
    }

    void assertHint(List<Item> parts, Runnable click) {
        var packets = ((RecordingPacketListener) player.connection).sent();
        int before = packets.size();
        click.run();
        var expected = hint(parts);
        helper.assertTrue(
                packets.subList(before, packets.size()).stream()
                        .anyMatch(packet ->
                                packet instanceof ClientboundSystemChatPacket chat
                                        && chat.overlay()
                                        && expected.equals(chat.content())),
                "missing part warning for " + parts);
    }

    /** Places consumers whose actual drain equals their rated draw, in position order. */
    public List<TestConsumerBlockEntity> consumers(List<BlockPos> positions, int drawEach) {
        List<TestConsumerBlockEntity> consumers = new ArrayList<>(positions.size());
        for (BlockPos pos : positions) {
            var consumer = PowerFlowFixtures.placeConsumer(helper, pos);
            consumer.setRatedDrawFePerTick(drawEach);
            consumer.setDrainFePerTick(drawEach);
            consumers.add(consumer);
        }
        return List.copyOf(consumers);
    }

    /** Clicks the pump and resumes the test sequence at the expected engine start. */
    public GameTestSequence startAndRun() {
        click(State.STARTING);
        return helper.startSequence().thenIdle(63);
    }
}
