package net.dumbcode.projectnublar.gametest.power;

import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.block.LargeGeneratorBlock;
import net.dumbcode.projectnublar.block.entity.LargeGeneratorBlockEntity;
import net.dumbcode.projectnublar.gametest.machine.SequencerPipeGameTests;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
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
    /** Places with the registered item and checks the result and the player's stack. */
    public static LargeGeneratorFixtures place(
            GameTestHelper helper, ServerPlayer player, BlockPos core, Direction facing) {
        BlockPos pos = helper.absolutePos(core);
        player.setPos(Vec3.atBottomCenterOf(pos.relative(facing.getOpposite(), 2)));
        InteractionResult result = tryPlace(player, pos, facing);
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
        player.setYRot(facing.toYRot());
        ItemStack stack = new ItemStack(BlockInit.LARGE_GENERATOR.get(), 2);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        BlockPos clicked =
                player.level().getBlockState(pos.below()).canBeReplaced() ? pos : pos.below();
        return stack.useOn(
                new UseOnContext(player, InteractionHand.MAIN_HAND, hit(clicked, Direction.UP)));
    }

    /** Puts coal in the first fuel slot. */
    public void fuel(int count) {
        core.setItem(0, new ItemStack(Items.COAL, count));
        core.setChanged();
    }

    /** Checks a pipe's insert, aborted extract and committed extract on an empty generator. */
    public void checkFuelTransfer(BlockPos cellPos, SequencerPipeGameTests.Pipe pipe) {
        var level = helper.getLevel();
        BlockPos pos = helper.absolutePos(cellPos);
        var coal = new ItemStack(Items.COAL, 2);
        helper.assertValueEqual(
                pipe.move(level, pos, ItemStack.EMPTY, coal, true), 2, "insert at " + cellPos);
        helper.assertValueEqual(core.countItem(Items.COAL), 2, "fuel after insert");
        helper.assertValueEqual(
                pipe.move(level, pos, coal, ItemStack.EMPTY, false), 2, "trial at " + cellPos);
        helper.assertValueEqual(core.countItem(Items.COAL), 2, "fuel after rollback");
        helper.assertValueEqual(
                pipe.move(level, pos, coal, ItemStack.EMPTY, true), 2, "extract at " + cellPos);
        helper.assertValueEqual(core.countItem(Items.COAL), 0, "fuel after extract");
    }

    /** Fills the energy buffer without burning fuel. */
    public void fill() {
        var storage = core.getEnergyStorage();
        storage.setEnergy(storage.getCapacity());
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
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        return player.gameMode.useItemOn(
                player,
                helper.getLevel(),
                ItemStack.EMPTY,
                InteractionHand.MAIN_HAND,
                hit(pos, face));
    }

    private static BlockHitResult hit(BlockPos pos, Direction face) {
        return new BlockHitResult(Vec3.atCenterOf(pos).relative(face, 0.5), face, pos, false);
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
        helper.assertTrue(pump().consumesAction(), "pump use was refused");
        return helper.startSequence().thenIdle(63);
    }
}
