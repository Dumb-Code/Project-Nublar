package net.dumbcode.projectnublar.gametest.power;

import static net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests.makeMenuPlayer;

import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.block.LargeGeneratorBlock;
import net.dumbcode.projectnublar.block.entity.LargeGeneratorBlockEntity;
import net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests.RecordingPacketListener;
import net.dumbcode.projectnublar.gametest.machine.SequencerPipeGameTests;
import net.dumbcode.projectnublar.power.rule.BreakerRule.State;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * One placed Large Generator and its player. Test positions are relative to the arena.
 *
 * @param helper the running test
 * @param player the server player who placed the generator
 * @param core the fuel and power owner at cell zero
 */
public record LargeGeneratorFixtures(
        GameTestHelper helper, ServerPlayer player, LargeGeneratorBlockEntity core) {
    static final BlockPos CORE = new BlockPos(6, 1, 6);
    static final List<Integer> PART_SETS = List.of(1, 3, 7, 11, 15, 19, 23, 27, 31);

    static LargeGeneratorFixtures place(GameTestHelper helper) {
        return place(helper, makeMenuPlayer(helper, CORE), CORE, Direction.NORTH);
    }

    static LargeGeneratorFixtures beside(GameTestHelper helper) {
        BlockPos next = CORE.east(2);
        return place(helper, makeMenuPlayer(helper, next), next, Direction.NORTH);
    }

    // SplitRun uses absolute positions far outside the arena. Its chunks must already be ready.
    static LargeGeneratorFixtures placeInRun(GameTestHelper helper, BlockPos pos) {
        ServerPlayer player = makeMenuPlayer(helper, CORE);
        player.setPos(Vec3.atBottomCenterOf(pos.south(2)));
        var result = tryPlace(player, pos, Direction.NORTH);
        helper.assertTrue(result.consumesAction(), "placement failed at " + pos);
        helper.assertValueEqual(player.getMainHandItem().getCount(), 1, "placed item");
        return new LargeGeneratorFixtures(
                helper,
                player,
                GridMemoryFixtures.blockEntityAt(helper, pos, LargeGeneratorBlockEntity.class));
    }

    /** Places with the registered item and checks the result and the player's stack. */
    public static LargeGeneratorFixtures place(
            GameTestHelper helper, ServerPlayer player, BlockPos core, Direction facing) {
        var assembled = BlockInit.LARGE_GENERATOR.get().asItem();
        var placed = placeItem(helper, player, core, facing, assembled);
        helper.assertValueEqual(
                placed.core.getBlockState().getValue(LargeGeneratorBlock.PARTS),
                31,
                "assembled item");
        return placed;
    }

    private static LargeGeneratorFixtures placeItem(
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
        return new LargeGeneratorFixtures(
                helper, player, helper.getBlockEntity(core, LargeGeneratorBlockEntity.class));
    }

    /** Uses two stacked items at an absolute target, leaving the player where the test put them. */
    static InteractionResult tryPlace(ServerPlayer player, BlockPos pos, Direction facing) {
        return tryPlace(player, pos, facing, BlockInit.LARGE_GENERATOR.get().asItem());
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
        var items = List.of(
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

    static LargeGeneratorFixtures build(
            GameTestHelper helper, ServerPlayer player, BlockPos core, int mask) {
        var items = parts(mask);
        var placed = placeItem(helper, player, core, Direction.NORTH, items.getFirst());
        for (int i = 1; i < items.size(); i++) {
            placed.addPart(placed.core.getBlockPos(), items.get(i));
        }
        helper.assertValueEqual(placed.core.getBlockState().getValue(LargeGeneratorBlock.PARTS),
                mask, "parts after assembly");
        return placed;
    }

    void addPart(BlockPos worldPos, Item item) {
        var result = useAtWorldPosition(worldPos, Direction.UP, new ItemStack(item, 2));
        helper.assertTrue(result.consumesAction(), "could not add " + item + " at " + worldPos);
        helper.assertTrue(ItemStack.matches(player.getMainHandItem(), new ItemStack(item)),
                "wrong stack after adding " + item);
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
        var storage = core.getEnergyStorage();
        storage.setEnergy(storage.getCapacity());
    }

    int stored() {
        return core.getEnergyStorage().getEnergy();
    }

    void assertStored(int expected) {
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

    LargeGeneratorBlockEntity copy(CompoundTag tag) {
        var copy = new LargeGeneratorBlockEntity(core.getBlockPos(), core.getBlockState());
        copy.setLevel(helper.getLevel());
        GridMemoryFixtures.load(helper, copy, tag);
        return copy;
    }

    LargeGeneratorFixtures reload() {
        var restored = copy(save());
        var level = helper.getLevel();
        level.removeBlockEntity(core.getBlockPos());
        level.setBlockEntity(restored);
        helper.assertTrue(level.getBlockEntity(core.getBlockPos()) == restored, "reload failed");
        return new LargeGeneratorFixtures(helper, player, restored);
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

    void ageBurnClock(int ticks) {
        CompoundTag tag = save();
        tag.putLong("last_burn_game_time", helper.getLevel().getGameTime() - ticks);
        GridMemoryFixtures.load(helper, core, tag);
    }

    /** Uses the middle of the pump face on cell 11, inside the handle box in every facing. */
    public InteractionResult pump() {
        Direction facing = core.getBlockState().getValue(LargeGeneratorBlock.FACING);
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

    void assertPartFirst(Item needed, Runnable click) {
        var packets = ((RecordingPacketListener) player.connection).sent();
        int before = packets.size();
        click.run();
        var expected =
                Component.translatable(
                        "message.projectnublar.machine.part_first",
                        Component.translatable(needed.getDescriptionId()));
        helper.assertTrue(
                packets.subList(before, packets.size()).stream()
                        .anyMatch(packet -> packet instanceof ClientboundSystemChatPacket chat
                                && chat.overlay() && expected.equals(chat.content())),
                "missing part warning for " + needed);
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
