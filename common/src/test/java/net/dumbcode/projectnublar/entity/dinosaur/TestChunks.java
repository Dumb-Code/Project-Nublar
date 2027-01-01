package net.dumbcode.projectnublar.entity.dinosaur;

import java.util.function.Predicate;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.LevelChunk;
import org.jetbrains.annotations.Nullable;

/**
 * The chunks of a test level that was made without its constructor, which has none of its own. It
 * tells only which chunks are there now ({@link #getChunkNow}): the chunk that it gives is empty,
 * and the level answers each block read itself. The test calls {@code TestBootstrap.ensure()}
 * before it names this class.
 */
public final class TestChunks extends ServerChunkCache {
    /** Every chunk is there. */
    public static final TestChunks ALL = where(chunk -> true);

    private Predicate<ChunkPos> isThere;
    private LevelChunk chunk;

    private TestChunks() {
        super(null, null, null, null, null, null, 0, 0, false, null, null);
    }

    /**
     * Makes the chunks of a level.
     *
     * @param isThere whether a chunk is there now; it gets each question, in order
     */
    public static TestChunks where(Predicate<ChunkPos> isThere) {
        TestChunks chunks = BareDinosaur.withoutConstructor(TestChunks.class);
        chunks.isThere = isThere;
        chunks.chunk = BareDinosaur.withoutConstructor(LevelChunk.class);
        return chunks;
    }

    @Override
    public @Nullable LevelChunk getChunkNow(int x, int z) {
        return this.isThere.test(new ChunkPos(x, z)) ? this.chunk : null;
    }
}
