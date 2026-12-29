package net.dumbcode.projectnublar.item;

import java.util.Objects;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The item of a generator that fills one block: the Basic and the Creative Generator. The game
 * places it as it places any block. The item also tells, before the click, what the click does.
 */
public final class GeneratorBlockItem extends BlockItem {
    /** Creates the block item registered under the generator's id. */
    public GeneratorBlockItem(Block block, Properties properties) {
        super(block, properties);
    }

    /**
     * Returns whether a click would place the generator, by the checks of {@link #place}. It
     * changes nothing, on either side.
     */
    public boolean fits(BlockPlaceContext context) {
        // The last check is that of Level.setBlock, which refuses a block over the build height.
        return context.canPlace()
                && getPlacementState(context) != null
                && context.getLevel().isInValidBounds(context.getClickedPos());
    }

    /** Returns the state that a click gives the generator, also where it does not fit. */
    public BlockState stateToPlace(BlockPlaceContext context) {
        return Objects.requireNonNull(getBlock().getStateForPlacement(context), "no state");
    }
}
