package net.dumbcode.projectnublar.item;

import net.dumbcode.projectnublar.block.LargeGeneratorBlock;
import net.dumbcode.projectnublar.block.LargeGeneratorCells;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.shapes.CollisionContext;
import org.jetbrains.annotations.Nullable;

/** Places the Large Generator in one use, with its display end nearest the player. */
public final class LargeGeneratorItem extends BlockItem {
    /** Creates the block item registered under the generator's id. */
    public LargeGeneratorItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    public InteractionResult place(BlockPlaceContext context) {
        if (context.getClickedFace() != Direction.UP) {
            return InteractionResult.FAIL;
        }
        Level level = context.getLevel();
        BlockPos core = context.getClickedPos();
        Direction facing = context.getHorizontalDirection();
        BlockState base =
                getBlock().defaultBlockState().setValue(LargeGeneratorBlock.FACING, facing);
        Player player = context.getPlayer();
        CollisionContext collision = CollisionContext.placementContext(player);
        BlockPos[] positions = new BlockPos[LargeGeneratorCells.CELLS];
        for (int cell = 0; cell < positions.length; cell++) {
            BlockPos pos = LargeGeneratorCells.cellPos(core, facing, cell);
            BlockState state = base.setValue(LargeGeneratorBlock.CELL, cell);
            if (!canPlaceCell(level, pos, state, player, collision)) {
                return InteractionResult.FAIL;
            }
            positions[cell] = pos;
        }
        if (!level.isClientSide()) {
            // The core must stand before a neighbour update can reach the first part.
            for (int cell = 0; cell < positions.length; cell++) {
                level.setBlock(
                        positions[cell],
                        base.setValue(LargeGeneratorBlock.CELL, cell),
                        Block.UPDATE_ALL_IMMEDIATE);
            }
            finishPlacement(level, core, base, player, context.getItemInHand());
        }
        return InteractionResult.SUCCESS;
    }

    private static boolean canPlaceCell(
            Level level,
            BlockPos pos,
            BlockState state,
            @Nullable Player player,
            CollisionContext collision) {
        if (!level.isInValidBounds(pos) || !level.getWorldBorder().isWithinBounds(pos)) {
            return false;
        }
        var blocks = LargeGeneratorBlock.loadedAt(level, pos);
        if (blocks == null
                || !blocks.getBlockState(pos).canBeReplaced()
                || !level.isUnobstructed(state, pos, collision)) {
            return false;
        }
        // A player using the item need not be in the level's entity index. Each cell is one box.
        return player == null
                || !state.getCollisionShape(level, pos, collision)
                        .bounds()
                        .move(pos)
                        .intersects(player.getBoundingBox());
    }

    private static void finishPlacement(
            Level level,
            BlockPos core,
            BlockState state,
            @Nullable Player player,
            ItemStack stack) {
        var entity = level.getBlockEntity(core);
        if (entity != null) {
            entity.applyComponentsFromItemStack(stack);
            entity.setChanged();
        }
        SoundType sound = state.getSoundType();
        level.playSound(
                null,
                core,
                sound.getPlaceSound(),
                SoundSource.BLOCKS,
                (sound.getVolume() + 1.0F) / 2.0F,
                sound.getPitch() * 0.8F);
        level.gameEvent(GameEvent.BLOCK_PLACE, core, GameEvent.Context.of(player, state));
        stack.consume(1, player);
    }
}
