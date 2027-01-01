package net.dumbcode.projectnublar.entity.dinosaur.behaviour;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.entity.dinosaur.BareDinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.TestChunks;
import net.dumbcode.projectnublar.entity.dinosaur.behaviour.LoadedLine.Result;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Where a line of sight ends, in air with a few walls. A read in a chunk that is not there now
 * throws: on a server it would wait for that chunk.
 */
class LoadedLineTest {
    /** The middle of the chunk 0, 0. */
    private static final Vec3 START = new Vec3(8.5, 64.5, 8.5);

    /** 32 blocks east of the start, in the chunk 2, 0. */
    private static final Vec3 END = new Vec3(40.5, 64.5, 8.5);

    /** The chunk between the two. */
    private static final ChunkPos BETWEEN = new ChunkPos(1, 0);

    private World world;

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @BeforeEach
    void makeTheWorld() {
        this.world = BareDinosaur.withoutConstructor(World.class);
        this.world.missing = new HashSet<>();
        this.world.loading = new HashSet<>();
        this.world.walls = new HashSet<>();
        this.world.asked = new ArrayList<>();
        this.world.chunks = TestChunks.where(this.world::answer);
    }

    @Test
    void aLineIntoAMissingChunkIsUnknownWithNoRead() {
        this.world.missing.add(BETWEEN);
        assertEquals(Result.UNKNOWN, this.walk(START, END));
        assertFalse(this.isFree(START, END), "what nobody knows is not free");
        // From inside that chunk.
        assertEquals(Result.UNKNOWN, this.walk(new Vec3(20.5, 64.5, 8.5), START));
    }

    /** As on a server: the chunk has its ticket, so the level says that it has the chunk. */
    @Test
    void aLineIntoAChunkThatStillLoadsIsUnknownWithNoRead() {
        this.world.loading.add(BETWEEN);
        assertTrue(this.world.hasChunk(BETWEEN.x(), BETWEEN.z()), "the chunk has its ticket");
        assertEquals(Result.UNKNOWN, this.walk(START, END));
        assertFalse(this.isFree(START, END));
        this.world.loading.clear();
        assertEquals(Result.MISS, this.walk(START, END), "once the chunk is there");
    }

    @Test
    void aWallBeforeTheMissingChunkIsAHit() {
        this.world.missing.add(BETWEEN);
        this.world.walls.add(new BlockPos(15, 64, 8));
        assertEquals(Result.HIT, this.walk(START, END));
        assertFalse(this.isFree(START, END));
    }

    @Test
    void theMissingChunkBeforeTheWallIsUnknown() {
        this.world.walls.add(new BlockPos(36, 64, 8));
        assertEquals(Result.HIT, this.walk(START, END), "with each chunk loaded");
        this.world.missing.add(BETWEEN);
        assertEquals(Result.UNKNOWN, this.walk(START, END));
    }

    @Test
    void aClearLoadedLineIsAMiss() {
        this.world.walls.add(new BlockPos(20, 64, 9));
        this.world.missing.add(new ChunkPos(1, 1));
        assertEquals(Result.MISS, this.walk(START, END), "a wall and a missing chunk beside it");
        assertTrue(this.isFree(START, END));
    }

    @Test
    void theCellsEqualVanillasWalk() {
        // To a corner of the grid, where four chunks meet.
        this.assertCellsOfVanilla(new Vec3(3.3, 64.5, 5.7), new Vec3(32, 70, 48));
        // Between two chunks.
        this.assertCellsOfVanilla(new Vec3(16, 64.5, 2.5), new Vec3(16, 66.5, 30.5));
        this.assertCellsOfVanilla(new Vec3(-3.5, -20.3, -7.5), new Vec3(-41.2, -12.5, -20.8));
    }

    @Test
    void eachNewColumnIsAskedOnce() {
        this.walk(START, new Vec3(40.5, 70.5, 24.5));
        // Not the two other corners of the rectangle round the line: 2, 0 and 0, 1.
        assertEquals(
                List.of(
                        new ChunkPos(0, 0),
                        new ChunkPos(1, 0),
                        new ChunkPos(1, 1),
                        new ChunkPos(2, 1)),
                this.world.asked);
    }

    /** Both ways along the line. */
    private void assertCellsOfVanilla(Vec3 from, Vec3 to) {
        assertEquals(cellsOfVanilla(from, to), this.cells(from, to), from + " to " + to);
        assertEquals(cellsOfVanilla(to, from), this.cells(to, from), to + " to " + from);
    }

    private static List<BlockPos> cellsOfVanilla(Vec3 from, Vec3 to) {
        List<BlockPos> cells = new ArrayList<>();
        BlockGetter.traverseBlocks(
                from,
                to,
                cells,
                (list, pos) -> {
                    list.add(pos.immutable());
                    return null;
                },
                list -> list);
        assertTrue(cells.size() > 1, "the line goes through more than one block");
        return cells;
    }

    private List<BlockPos> cells(Vec3 from, Vec3 to) {
        List<BlockPos> cells = new ArrayList<>();
        Result result =
                LoadedLine.walk(
                        this.world,
                        from,
                        to,
                        (level, pos) -> {
                            cells.add(pos.immutable());
                            return false;
                        });
        assertEquals(Result.MISS, result);
        return cells;
    }

    private Result walk(Vec3 from, Vec3 to) {
        return LoadedLine.walk(this.world, from, to, LoadedLineTest::isWall);
    }

    private boolean isFree(Vec3 from, Vec3 to) {
        return LoadedLine.isFree(this.world, from, to, LoadedLineTest::isWall);
    }

    private static boolean isWall(BlockGetter level, BlockPos pos) {
        return !level.getBlockState(pos).isAir();
    }

    /** Air and a few walls. It keeps the chunks that a line asks for, in this order. */
    private static final class World extends ServerLevel {
        private Set<ChunkPos> missing;

        /** The chunks that have a ticket and are not there yet. */
        private Set<ChunkPos> loading;

        private Set<BlockPos> walls;
        private List<ChunkPos> asked;
        private TestChunks chunks;

        private World() {
            super(null, null, null, null, null, null, false, 0, null, false);
        }

        /** Answers a line that asks for a chunk. */
        private boolean answer(ChunkPos chunk) {
            this.asked.add(chunk);
            return this.isThere(chunk);
        }

        private boolean isThere(ChunkPos chunk) {
            return !this.missing.contains(chunk) && !this.loading.contains(chunk);
        }

        @Override
        public ServerChunkCache getChunkSource() {
            return this.chunks;
        }

        @Override
        public boolean hasChunk(int chunkX, int chunkZ) {
            return !this.missing.contains(new ChunkPos(chunkX, chunkZ));
        }

        @Override
        public BlockState getBlockState(BlockPos pos) {
            if (!this.isThere(ChunkPos.containing(pos))) {
                throw new AssertionError("a read in a chunk that is not there, at " + pos);
            }
            return this.walls.contains(pos.immutable())
                    ? Blocks.STONE.defaultBlockState()
                    : Blocks.AIR.defaultBlockState();
        }
    }
}
