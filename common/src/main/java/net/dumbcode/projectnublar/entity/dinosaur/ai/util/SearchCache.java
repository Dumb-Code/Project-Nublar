package net.dumbcode.projectnublar.entity.dinosaur.ai.util;

import it.unimi.dsi.fastutil.longs.Long2DoubleOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BooleanSupplier;
import net.dumbcode.projectnublar.entity.dinosaur.ai.SearchCount;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.CollisionGetter;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * What one path search learned of its blocks (F2.2, audit 877). In game the server hitches less
 * when a large animal sets off: the body of a Brachiosaurus covers 54 blocks at each place of a
 * path, and two places side by side have most of them in common. So the search asks each block, and
 * each column of blocks under and in the body, once.
 *
 * <p>An answer is kept by its place, and it depends on nothing else that changes in a search. A
 * question that also depends on where the body comes from has that in its key ({@link #hasRoom}),
 * or only what it reads of each block is kept.
 *
 * <p>The maps of a long search take some hundred kilobytes, so the searches of a thread share one
 * cache, as they share the map of {@code WaterNodes}. Only one search runs at a time: {@link
 * #begin} empties the cache, and {@link #end} empties it again. A block that changes between two
 * searches is read again.
 */
final class SearchCache {
    private static final ThreadLocal<SearchCache> OF_THREAD =
            ThreadLocal.withInitial(SearchCache::new);

    /** The path type of a block, with the fences of the mod. */
    final Things<PathType> blockTypes = new Things<>("the type of a block");

    /** The path types in a column over the height of the body, from the row of a node up. */
    final Things<ColumnTypes> columnTypes = new Things<>("the types of a column");

    /** Whether a column holds the body at a node in its row. */
    final Things<Boolean> grounded = new Things<>("the ground of a column");

    /** Whether a block stops a step up. */
    final Things<Boolean> stepStoppers = new Things<>("a block that stops a step");

    /** Whether a block is a fence, a wall, a gate, or a part of an electric fence. */
    final Things<Boolean> fences = new Things<>("a fence");

    /** The top of a fence onto which no step leads, or -infinity. */
    final Heights openFences = new Heights("the top of a fence");

    /** The ground in a cell, or NaN. */
    final Heights floors = new Heights("the ground in a cell");

    /** Whether something lies in a cell that can carry the body. */
    final Things<Boolean> layers = new Things<>("what lies in a cell");

    /** Where the feet of the body stand at a node. */
    final Heights feet = new Heights("the feet at a node");

    /** The top of a block for the box test of the body, as {@code PathProbe.readTop} gives it. */
    final Heights blockTops = new Heights("the top of a block");

    /** The highest of these tops in a column over the height of the body. */
    final Heights columnTops = new Heights("the top of a column");

    /** The answers of {@link #hasRoom}. */
    private final Map<Rise, Boolean> rooms = new HashMap<>();

    private final List<Answers> answers =
            List.of(
                    this.blockTypes,
                    this.columnTypes,
                    this.grounded,
                    this.stepStoppers,
                    this.fences,
                    this.openFences,
                    this.floors,
                    this.layers,
                    this.feet,
                    this.blockTops,
                    this.columnTops);

    private boolean isBypassed;
    private boolean isComparing;
    private @Nullable CountedBlocks counted;

    /**
     * The path types of the blocks in a column.
     *
     * @param types the types
     * @param hasOpenedFence whether one of the blocks is a fence that the animal goes at as if it
     *     were not there
     */
    record ColumnTypes(Set<PathType> types, boolean hasOpenedFence) {}

    /**
     * A step up from a node.
     *
     * @param from the node
     * @param feet the height of the feet there
     * @param rise how much higher they are after the step
     */
    private record Rise(long from, double feet, double rise) {}

    /** Reads an answer from the blocks. */
    @FunctionalInterface
    interface ThingReader<T> {
        /** Returns the answer for a place. */
        T read(int x, int y, int z);
    }

    /** Reads a height from the blocks. */
    @FunctionalInterface
    interface HeightReader {
        /** Returns the height for a place. */
        double read(int x, int y, int z);
    }

    /** The answers to one question. */
    private interface Answers {
        void clear();

        int size();
    }

    /** The answers to one question that are no numbers, by place. */
    final class Things<T> implements Answers {
        private final String question;
        private final Long2ObjectOpenHashMap<T> known = new Long2ObjectOpenHashMap<>();

        private Things(String question) {
            this.question = question;
        }

        /** Returns the answer for a place; the reader gives it when it is not known yet. */
        T at(int x, int y, int z, ThingReader<T> reader) {
            if (SearchCache.this.isBypassed) {
                return reader.read(x, y, z);
            }
            long place = BlockPos.asLong(x, y, z);
            T kept = this.known.get(place);
            if (kept == null) {
                T read = reader.read(x, y, z);
                this.known.put(place, read);
                return read;
            }
            if (SearchCache.this.isComparing) {
                SearchCache.this.compare(
                        this.question, x, y, z, () -> kept.equals(reader.read(x, y, z)));
            }
            return kept;
        }

        @Override
        public void clear() {
            this.known.clear();
        }

        @Override
        public int size() {
            return this.known.size();
        }
    }

    /** The answers to one question that are heights, by place. */
    final class Heights implements Answers {
        /** No height in a world. NaN is an answer: there is none. */
        private static final double UNKNOWN = Double.MAX_VALUE;

        private final String question;
        private final Long2DoubleOpenHashMap known = new Long2DoubleOpenHashMap();

        private Heights(String question) {
            this.question = question;
            this.known.defaultReturnValue(UNKNOWN);
        }

        /** Returns the height for a place; the reader gives it when it is not known yet. */
        double at(int x, int y, int z, HeightReader reader) {
            if (SearchCache.this.isBypassed) {
                return reader.read(x, y, z);
            }
            long place = BlockPos.asLong(x, y, z);
            double kept = this.known.get(place);
            if (kept == UNKNOWN) {
                double read = reader.read(x, y, z);
                this.known.put(place, read);
                return read;
            }
            if (SearchCache.this.isComparing) {
                SearchCache.this.compare(
                        this.question,
                        x,
                        y,
                        z,
                        () -> Double.compare(kept, reader.read(x, y, z)) == 0);
            }
            return kept;
        }

        @Override
        public void clear() {
            this.known.clear();
        }

        @Override
        public int size() {
            return this.known.size();
        }
    }

    /** Returns the cache for the search that begins now on this thread. */
    static SearchCache ofThread() {
        return OF_THREAD.get();
    }

    /**
     * Starts a search with an empty cache.
     *
     * @param blocks the blocks of the search
     * @return the blocks to read from: the same ones, or a view that counts the reads for a test
     */
    CollisionGetter begin(CollisionGetter blocks) {
        this.end();
        this.isBypassed = SearchCount.isBypassing();
        this.isComparing = SearchCount.isComparing();
        if (!SearchCount.isOn()) {
            return blocks;
        }
        this.counted = new CountedBlocks(blocks);
        return this.counted;
    }

    /** Ends the search: forgets each answer. */
    void end() {
        for (Answers known : this.answers) {
            known.clear();
        }
        this.rooms.clear();
        this.counted = null;
    }

    /** Returns how many answers the cache holds. */
    int size() {
        int size = this.rooms.size();
        for (Answers known : this.answers) {
            size += known.size();
        }
        return size;
    }

    /** Returns how many blocks the search read; 0 while no test counts. */
    long blockReads() {
        return this.counted == null ? 0 : this.counted.reads;
    }

    /**
     * Returns whether a body has room to go up at the node that it leaves.
     *
     * @param node the node, as a number
     * @param feet the height of its feet there
     * @param rise the height of the step
     * @param reader reads the answer from the blocks
     */
    boolean hasRoom(long node, double feet, double rise, BooleanSupplier reader) {
        if (this.isBypassed) {
            return reader.getAsBoolean();
        }
        Rise step = new Rise(node, feet, rise);
        Boolean kept = this.rooms.get(step);
        if (kept == null) {
            boolean read = reader.getAsBoolean();
            this.rooms.put(step, read);
            return read;
        }
        BlockPos from = BlockPos.of(node);
        this.compare(
                "the room for a step",
                from.getX(),
                from.getY(),
                from.getZ(),
                () -> kept == reader.getAsBoolean());
        return kept;
    }

    /**
     * Checks an answer against the blocks while a test compares; else it does nothing.
     *
     * @param question what was asked, for the message
     * @param isSame reads the answer again and tells whether it is the same. The cache gives no
     *     answer while it runs
     * @throws IllegalStateException when the two differ
     */
    void compare(String question, int x, int y, int z, BooleanSupplier isSame) {
        if (!this.isComparing || this.isBypassed) {
            return;
        }
        this.isBypassed = true;
        try {
            if (!isSame.getAsBoolean()) {
                throw new IllegalStateException(
                        "The search cache is wrong about "
                                + question
                                + " at "
                                + new BlockPos(x, y, z).toShortString());
            }
        } finally {
            this.isBypassed = false;
        }
    }

    /** The blocks of a search, with a count of the blocks that it read. For tests. */
    private static final class CountedBlocks implements CollisionGetter {
        private final CollisionGetter blocks;
        private long reads;

        private CountedBlocks(CollisionGetter blocks) {
            this.blocks = blocks;
        }

        @Override
        public BlockState getBlockState(BlockPos pos) {
            this.reads++;
            return this.blocks.getBlockState(pos);
        }

        @Override
        public FluidState getFluidState(BlockPos pos) {
            this.reads++;
            return this.blocks.getFluidState(pos);
        }

        @Override
        public @Nullable BlockEntity getBlockEntity(BlockPos pos) {
            return this.blocks.getBlockEntity(pos);
        }

        /** A collision test reads the blocks of a chunk, so it gets this view of them. */
        @Override
        public @Nullable BlockGetter getChunkForCollisions(int chunkX, int chunkZ) {
            return this.blocks.getChunkForCollisions(chunkX, chunkZ) == null ? null : this;
        }

        @Override
        public List<VoxelShape> getEntityCollisions(@Nullable Entity source, AABB testArea) {
            return this.blocks.getEntityCollisions(source, testArea);
        }

        @Override
        public WorldBorder getWorldBorder() {
            return this.blocks.getWorldBorder();
        }

        @Override
        public int getHeight() {
            return this.blocks.getHeight();
        }

        @Override
        public int getMinY() {
            return this.blocks.getMinY();
        }
    }
}
