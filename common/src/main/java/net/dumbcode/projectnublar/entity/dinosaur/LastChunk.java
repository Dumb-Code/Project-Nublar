package net.dumbcode.projectnublar.entity.dinosaur;

import java.lang.ref.WeakReference;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * Reads the blocks for the tests of bodies, and keeps the chunks that it read. A level looks the
 * chunk up again for each block, and the tests of one tick lie in a few chunks.
 *
 * <p>A chunk can go between two ticks, so {@link #of} gives a new reader for each tick. Any blocks
 * other than a level, such as those of a path search, are asked for each block as before.
 */
public final class LastChunk {
    /** The chunks kept are those of a square with this many on a side: a power of two. */
    private static final int SIDE = 4;

    /** The reader of this tick, held weakly: it holds the level. Only for the server thread. */
    private static WeakReference<LastChunk> ofThisTick = new WeakReference<>(null);

    private final BlockGetter blocks;
    private final @Nullable Level level;
    private final int tick;
    private final @Nullable BlockGetter[] chunks = new BlockGetter[SIDE * SIDE];
    private final int[] chunksX = new int[SIDE * SIDE];
    private final int[] chunksZ = new int[SIDE * SIDE];

    private LastChunk(BlockGetter blocks, int tick) {
        this.blocks = blocks;
        this.level = blocks instanceof Level all ? all : null;
        this.tick = tick;
    }

    /**
     * Returns a reader for the tests of now. Do not keep it for another tick.
     *
     * @param blocks the blocks to read, all in loaded chunks
     */
    public static LastChunk of(BlockGetter blocks) {
        if (!(blocks instanceof ServerLevel level) || !level.getServer().isSameThread()) {
            return new LastChunk(blocks, 0);
        }
        int tick = level.getServer().getTickCount();
        LastChunk known = ofThisTick.get();
        if (known == null || known.blocks != blocks || known.tick != tick) {
            known = new LastChunk(blocks, tick);
            ofThisTick = new WeakReference<>(known);
        }
        return known;
    }

    /** Returns the block at a place, the same one as the level gives. */
    public BlockState blockAt(BlockPos pos) {
        if (this.level == null || this.level.isOutsideBuildHeight(pos)) {
            return this.blocks.getBlockState(pos);
        }
        int x = SectionPos.blockToSectionCoord(pos.getX());
        int z = SectionPos.blockToSectionCoord(pos.getZ());
        int slot = (x & (SIDE - 1)) * SIDE + (z & (SIDE - 1));
        BlockGetter chunk = this.chunks[slot];
        if (chunk == null || x != this.chunksX[slot] || z != this.chunksZ[slot]) {
            chunk = this.level.getChunkForCollisions(x, z);
            this.chunks[slot] = chunk;
            this.chunksX[slot] = x;
            this.chunksZ[slot] = z;
        }
        return chunk == null ? this.blocks.getBlockState(pos) : chunk.getBlockState(pos);
    }
}
