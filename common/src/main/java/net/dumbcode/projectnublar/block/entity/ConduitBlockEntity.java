package net.dumbcode.projectnublar.block.entity;

import net.dumbcode.projectnublar.power.api.PowerHooks;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The block entity of a Power Conduit. It has no ticker and saves nothing: it only tells the power
 * networks ({@link PowerHooks#memberChanged}) when the conduit is placed or broken and when its
 * chunk loads or unloads. The game calls {@link #clearRemoved} for a placed block and for a chunk
 * that loads (before the chunk is in the level), and {@link #setRemoved} for a broken block and for
 * a chunk that unloads; both run on the server thread with the level set.
 *
 * <p>Game-thread only, as every block entity.
 */
public final class ConduitBlockEntity extends BlockEntity {

    /**
     * Makes the block entity of a conduit.
     *
     * @param pos the conduit's position
     * @param state the conduit's state
     */
    public ConduitBlockEntity(BlockPos pos, BlockState state) {
        super(BlockInit.POWER_CONDUIT_BLOCK_ENTITY.get(), pos, state);
    }

    /** Marks the block entity removed and tells the power networks. */
    @Override
    public void setRemoved() {
        super.setRemoved();
        PowerHooks.memberChanged(this.level, this.worldPosition);
    }

    /** Marks the block entity in the level again and tells the power networks. */
    @Override
    public void clearRemoved() {
        super.clearRemoved();
        PowerHooks.memberChanged(this.level, this.worldPosition);
    }
}
