package net.dumbcode.projectnublar.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * The small block entity of a part cell. It has no ticker, no field and no save data: the cell's
 * index is in the block state, and everything else belongs to the master's
 * {@link MachineBlockEntity}, which {@link #master()} finds.
 */
public final class MachinePartBlockEntity extends BlockEntity {
    /**
     * Makes the block entity of one part cell.
     *
     * @param type  the machine's part block entity type
     * @param pos   the part cell
     * @param state the part cell's block state
     */
    public MachinePartBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    /**
     * Returns the block entity of this cell's master. It never loads a chunk.
     *
     * @return the master's block entity; null when this block entity is not in a level, or the
     *         master cell is unloaded or holds no master of this machine
     */
    public @Nullable MachineBlockEntity master() {
        if (this.level == null) {
            return null;
        }
        BlockPos masterPos = MachineBlock.findMaster(this.level, this.worldPosition,
                getBlockState());
        if (masterPos == null) {
            return null;
        }
        return this.level.getBlockEntity(masterPos) instanceof MachineBlockEntity machine
                ? machine
                : null;
    }
}
