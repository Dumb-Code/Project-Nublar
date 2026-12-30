package net.dumbcode.projectnublar.entity.dinosaur;

import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * Reads the blocks for one test of a body, and keeps the chunk of the last one. A level looks the
 * chunk up again for each block, and nearly all blocks of a test lie in one chunk.
 *
 * <p>Make a new one for each test: a chunk can go between two ticks. Any reader other than a level,
 * such as that of a path search, is asked for each block as before.
 */
public final class LastChunk {
    private final BlockGetter blocks;
    private final @Nullable Level level;
    private @Nullable BlockGetter chunk;
    private int chunkX;
    private int chunkZ;

    /**
     * Makes the reader of one test.
     *
     * @param blocks the blocks to read, all in loaded chunks
     */
    public LastChunk(BlockGetter blocks) {
        this.blocks = blocks;
        this.level = blocks instanceof Level all ? all : null;
    }

    /** Returns the block at a place, the same one as the level gives. */
    public BlockState blockAt(BlockPos pos) {
        if (this.level == null || this.level.isOutsideBuildHeight(pos)) {
            return this.blocks.getBlockState(pos);
        }
        int x = SectionPos.blockToSectionCoord(pos.getX());
        int z = SectionPos.blockToSectionCoord(pos.getZ());
        if (this.chunk == null || x != this.chunkX || z != this.chunkZ) {
            this.chunk = this.level.getChunkForCollisions(x, z);
            this.chunkX = x;
            this.chunkZ = z;
        }
        return this.chunk == null ? this.blocks.getBlockState(pos) : this.chunk.getBlockState(pos);
    }
}
