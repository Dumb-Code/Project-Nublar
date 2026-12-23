package net.dumbcode.projectnublar.block;

import net.dumbcode.projectnublar.block.api.fence.BlockConnectableBase;
import net.dumbcode.projectnublar.block.api.fence.ConnectableBlockEntity;
import net.dumbcode.projectnublar.block.api.fence.Connection;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Tells whether a post or a wire of an electric fence has power now. It reads what the fence itself
 * uses for its shock and keeps nothing of its own.
 */
public final class FencePower {
    private FencePower() {
        throw new AssertionError("No FencePower instances");
    }

    /**
     * Whether a block is a post or a wire with power. A post has power when its column has energy.
     * A wire, and the piece of wire at a post, has power when one end of its run has energy.
     *
     * @param level the blocks
     * @param pos the place of the block
     */
    public static boolean isPowered(BlockGetter level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof BlockConnectableBase)) {
            return false;
        }
        if (state.hasProperty(ElectricFencePostBlock.POWERED_PROPERTY)
                && state.getValue(ElectricFencePostBlock.POWERED_PROPERTY)) {
            return true;
        }
        if (level.getBlockEntity(pos) instanceof ConnectableBlockEntity fence) {
            for (Connection wire : fence.getConnections()) {
                if (!wire.isBroken() && wire.isPowered(level)) {
                    return true;
                }
            }
        }
        return false;
    }
}
