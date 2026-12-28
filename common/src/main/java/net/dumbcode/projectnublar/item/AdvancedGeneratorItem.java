package net.dumbcode.projectnublar.item;

import java.util.List;
import net.dumbcode.projectnublar.block.AdvancedGeneratorBlock;
import net.dumbcode.projectnublar.block.AdvancedGeneratorCells;
import net.dumbcode.projectnublar.block.AdvancedGeneratorParts;
import net.dumbcode.projectnublar.machine.MachinePartItem;
import net.dumbcode.projectnublar.machine.rule.PlacementCells;
import net.dumbcode.projectnublar.machine.rule.PlacementCells.Cell;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.dumbcode.projectnublar.registry.ItemInit;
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

/** Places the Advanced Generator in one use, with its display end nearest the player. */
public final class AdvancedGeneratorItem extends BlockItem {
    // The property runs from zero in cell order. Box its values once before the first preview.
    private static final List<Integer> CELL_VALUES =
            List.copyOf(AdvancedGeneratorBlock.CELL.getPossibleValues());

    /** Creates the block item registered under the generator's id. */
    public AdvancedGeneratorItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    public InteractionResult place(BlockPlaceContext context) {
        return placeGenerator(context);
    }

    static InteractionResult placeGenerator(BlockPlaceContext context) {
        if (context.getClickedFace() != Direction.UP) {
            return InteractionResult.FAIL;
        }
        BlockState base = baseState(context);
        List<Cell> cells = placementCells(context, base);
        Level level = context.getLevel();
        if (!PlacementCells.canPlace(cells)) {
            if (level.isClientSide()) {
                MachinePartItem.markBlocked(cells);
            }
            return InteractionResult.FAIL;
        }
        if (!level.isClientSide()) {
            BlockPos core = cells.getFirst().pos();
            // The core must stand before a neighbour update can reach the first part.
            for (int cell = 0; cell < cells.size(); cell++) {
                level.setBlock(
                        cells.get(cell).pos(), cellState(base, cell), Block.UPDATE_ALL_IMMEDIATE);
            }
            finishPlacement(level, core, base, context.getPlayer(), context.getItemInHand());
        }
        return InteractionResult.SUCCESS;
    }

    /** Returns whether a click can start a new footprint with this stack. */
    public static boolean placesGenerator(ItemStack stack) {
        return stack.getItem() instanceof AdvancedGeneratorItem
                || stack.is(ItemInit.ADVANCED_GENERATOR_CHASSIS.get());
    }

    /** Returns the cells the Chassis or assembled item would use, with the core first. */
    public static List<Cell> placementCells(BlockPlaceContext context) {
        return placementCells(context, baseState(context));
    }

    /** Returns the state of the core that the Chassis or assembled item would place. */
    public static BlockState baseState(BlockPlaceContext context) {
        BlockState base =
                BlockInit.ADVANCED_GENERATOR
                        .get()
                        .defaultBlockState()
                        .setValue(AdvancedGeneratorBlock.FACING, context.getHorizontalDirection());
        return context.getItemInHand().is(ItemInit.ADVANCED_GENERATOR_CHASSIS.get())
                ? base.setValue(AdvancedGeneratorBlock.PARTS, 1 << AdvancedGeneratorParts.CHASSIS)
                : base;
    }

    private static List<Cell> placementCells(BlockPlaceContext context, BlockState base) {
        Level level = context.getLevel();
        BlockPos core = context.getClickedPos();
        Direction facing = base.getValue(AdvancedGeneratorBlock.FACING);
        Player player = context.getPlayer();
        CollisionContext collision = CollisionContext.placementContext(player);
        return PlacementCells.check(
                AdvancedGeneratorCells.CELLS,
                cell -> AdvancedGeneratorCells.cellPos(core, facing, cell),
                (cell, pos) -> canPlaceCell(level, pos, base, cell, player, collision));
    }

    private static boolean canPlaceCell(
            Level level,
            BlockPos pos,
            BlockState base,
            int cell,
            @Nullable Player player,
            CollisionContext collision) {
        BlockState state = cellState(base, cell);
        return PlacementCells.isFree(
                level, pos, AdvancedGeneratorBlock.loadedAt(level, pos), state, player, collision);
    }

    private static BlockState cellState(BlockState base, int cell) {
        return base.setValue(AdvancedGeneratorBlock.CELL, CELL_VALUES.get(cell));
    }

    private static void finishPlacement(
            Level level,
            BlockPos core,
            BlockState state,
            @Nullable Player player,
            ItemStack stack) {
        if (!AdvancedGeneratorBlock.isComplete(state)) {
            var entity = level.getBlockEntity(core);
            if (entity != null) {
                entity.applyComponentsFromItemStack(stack);
                entity.setChanged();
            }
        }
        playPlaceSound(level, core, state);
        level.gameEvent(GameEvent.BLOCK_PLACE, core, GameEvent.Context.of(player, state));
        stack.consume(1, player);
    }

    static void playPlaceSound(Level level, BlockPos core, BlockState state) {
        SoundType sound = state.getSoundType();
        level.playSound(
                null,
                core,
                sound.getPlaceSound(),
                SoundSource.BLOCKS,
                (sound.getVolume() + 1.0F) / 2.0F,
                sound.getPitch() * 0.8F);
    }
}
