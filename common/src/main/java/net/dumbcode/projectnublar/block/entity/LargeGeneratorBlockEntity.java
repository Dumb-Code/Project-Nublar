package net.dumbcode.projectnublar.block.entity;

import java.util.function.BiConsumer;
import net.blay09.mods.balm.world.BalmContainerProvider;
import net.dumbcode.projectnublar.block.LargeGeneratorBlock;
import net.dumbcode.projectnublar.block.LargeGeneratorCells;
import net.dumbcode.projectnublar.platform.Services;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** The Large Generator's single power source, inventory and server tick. Game thread only. */
public final class LargeGeneratorBlockEntity extends GeneratorBlockEntity
        implements BalmContainerProvider {
    private final BlockPos[] cells = new BlockPos[LargeGeneratorCells.CELLS];
    private boolean cellsChecked;

    /** Creates an initially switched-off generator with four fuel slots. */
    public LargeGeneratorBlockEntity(BlockPos pos, BlockState state) {
        super(BlockInit.LARGE_GENERATOR_BLOCK_ENTITY.get(), pos, state, GeneratorRules.LARGE);
        Direction facing = state.getValue(LargeGeneratorBlock.FACING);
        for (int i = 0; i < cells.length; i++) {
            cells[i] = LargeGeneratorCells.cellPos(worldPosition, facing, i);
        }
    }

    @Override
    public Container getContainer() {
        return this;
    }

    @Override
    public void tick(Level level, BlockPos pos, BlockState state, GeneratorBlockEntity be) {
        if (!cellsChecked && level instanceof ServerLevel server) {
            cellsChecked = checkPartCells(server, state);
            if (isRemoved()) {
                return;
            }
        }
        super.tick(level, pos, state, be);
    }

    // A missing chunk defers the check. A known gap breaks the machine even if another chunk waits.
    private boolean checkPartCells(ServerLevel level, BlockState state) {
        boolean complete = true;
        for (int i = 1; i < cells.length; i++) {
            BlockPos pos = cells[i];
            var blocks = LargeGeneratorBlock.loadedAt(level, pos);
            if (blocks == null) {
                complete = false;
                continue;
            }
            BlockState part = blocks.getBlockState(pos);
            if (part != state.setValue(LargeGeneratorBlock.CELL, i)) {
                level.destroyBlock(worldPosition, true);
                return true;
            }
        }
        return complete;
    }

    @Override
    public void clearRemoved() {
        super.clearRemoved();
        cellsChecked = false;
        refreshPartLookups();
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        refreshPartLookups();
    }

    private void refreshPartLookups() {
        if (level instanceof ServerLevel server) {
            for (int i = 1; i < cells.length; i++) {
                Services.PLATFORM.invalidateCapabilities(server, cells[i]);
            }
        }
    }

    @Override
    protected void forEachOutsideNeighbour(BiConsumer<BlockPos, Direction> sink) {
        LargeGeneratorCells.forEachOutsideNeighbour(
                worldPosition, getBlockState().getValue(LargeGeneratorBlock.FACING), sink);
    }

    @Override
    public void toggleSwitch() {
        // The pump stays idle until the breaker is installed.
    }
}
