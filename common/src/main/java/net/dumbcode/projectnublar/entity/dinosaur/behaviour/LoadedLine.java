package net.dumbcode.projectnublar.entity.dinosaur.behaviour;

import java.util.function.BiPredicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The one line test of every sight and aim line of a dinosaur. It goes through the blocks of a
 * straight line as vanilla does, and it ends at the first chunk that is not there now. Such a chunk
 * is not loaded, or it is still on its way ({@code Level.hasChunk} is true for that one already).
 * On the server, a read of a block in either one would wait for the chunk.
 *
 * <p>What stops a line is the caller's own test. For the game thread only.
 */
public final class LoadedLine {
    private LoadedLine() {
        throw new AssertionError("No LoadedLine instances");
    }

    /** What a line meets first. */
    public enum Result {
        /** A block that stops it. */
        HIT,
        /** Nothing: the whole line is on loaded land, and no block stops it. */
        MISS,
        /** A chunk that is not there now. What is in it, and behind it, is not known. */
        UNKNOWN
    }

    /**
     * Goes along a line, block by block in the order of {@link BlockGetter#traverseBlocks}, until a
     * block stops it or a chunk is not there now. It asks once for each new chunk column on the
     * line, and never for one beside it. It loads no chunk and waits for none. A line of no length
     * has no block.
     *
     * @param level the level of the line
     * @param from the start
     * @param to the end
     * @param blocks whether a block stops the line. It may read the column of blocks at the
     *     position that it gets and no other one, and it must not keep the position, which changes.
     *     It can get the first position twice
     */
    public static Result walk(
            Level level, Vec3 from, Vec3 to, BiPredicate<BlockGetter, BlockPos> blocks) {
        return BlockGetter.traverseBlocks(
                from, to, new Walk(level, blocks), Walk::visit, _ -> Result.MISS);
    }

    /**
     * Returns whether a line is free to its end. One that comes to a chunk that is not there now is
     * blocked at it. The parameters are those of {@link #walk}.
     */
    public static boolean isFree(
            Level level, Vec3 from, Vec3 to, BiPredicate<BlockGetter, BlockPos> blocks) {
        return walk(level, from, to, blocks) == Result.MISS;
    }

    /** One walk along a line. It knows the chunk column of the last block. */
    private static final class Walk {
        private final Level level;
        private final BiPredicate<BlockGetter, BlockPos> blocks;
        private long column = ChunkPos.INVALID_CHUNK_POS;

        Walk(Level level, BiPredicate<BlockGetter, BlockPos> blocks) {
            this.level = level;
            this.blocks = blocks;
        }

        /** Returns what ends the walk at a block, or null when it goes on. */
        @Nullable
        Result visit(BlockPos pos) {
            long next = ChunkPos.pack(pos);
            if (next != this.column) {
                int x = SectionPos.blockToSectionCoord(pos.getX());
                int z = SectionPos.blockToSectionCoord(pos.getZ());
                if (this.level.getChunkSource().getChunkNow(x, z) == null) {
                    return Result.UNKNOWN;
                }
                this.column = next;
            }
            return this.blocks.test(this.level, pos) ? Result.HIT : null;
        }
    }
}
