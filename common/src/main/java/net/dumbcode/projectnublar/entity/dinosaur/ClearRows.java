package net.dumbcode.projectnublar.entity.dinosaur;

import it.unimi.dsi.fastutil.HashCommon;
import java.lang.ref.WeakReference;
import java.util.Arrays;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.IntFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

/**
 * Remembers where the land of a level has nothing that a body can touch. All dinosaurs of the level
 * share it: in a crowd they test the same open ground thousands of times a tick, and nearly every
 * block that they would read is air.
 *
 * <p>It only ever says that a box is surely free of blocks ({@link #isClear}). Any other box takes
 * the exact test ({@link BlockReads#isFreeOfBlocks}), so no answer of a walk changes.
 *
 * <p>A changed block is forgotten at once ({@link #blockChanged}). For land that changes with no
 * call to the level, a column is read again after five seconds.
 */
public final class ClearRows {
    /** The columns kept, each one section high: a power of two. */
    private static final int SLOTS = 1 << 16;

    private static final int KEPT_TICKS = 100;
    private static final int NEVER = -KEPT_TICKS;
    private static final int ROWS = SectionPos.SECTION_SIZE;
    private static final int ALL_ROWS = (1 << ROWS) - 1;

    /** The rows of a column of air. */
    private static final long NOTHING = (1L << 3 * ROWS) - 1;

    /** Vanilla's block sweep widens a box by so much. */
    private static final double SWEEP_EPSILON = 1.0E-7;

    private static final Map<ServerLevel, ClearRows> BY_LEVEL = new WeakHashMap<>();

    /** The memory asked for last, and its level: a crowd asks for the same one all the time. */
    private static @Nullable ClearRows latest;

    private static WeakReference<ServerLevel> latestLevel = new WeakReference<>(null);

    private final Source source;
    private final long[] keys = new long[SLOTS];
    private final long[] rows = new long[SLOTS];
    private final int[] readAt = new int[SLOTS];

    ClearRows(Source source) {
        this.source = source;
        Arrays.fill(this.readAt, NEVER);
    }

    /** The blocks of a level. */
    @FunctionalInterface
    interface Source {
        /**
         * Returns the rows of one column in one section of 16 blocks: in the lower 16 bits those
         * that no body can touch ({@link #isClear(BlockState)}), in the upper 16 those with no part
         * outside their own cell ({@link #isSmall(BlockState)}), and in the next 16 those that hurt
         * no body ({@link BlockReads#hurts}).
         */
        long rowsOf(int x, int section, int z);
    }

    /** Returns the memory of a level. Only for the server thread. */
    public static ClearRows of(ServerLevel level) {
        if (latest != null && latestLevel.refersTo(level)) {
            return latest;
        }
        ClearRows known = BY_LEVEL.get(level);
        if (known == null) {
            // Held weakly, or the memory would keep the level of a world that is left.
            WeakReference<ServerLevel> blocks = new WeakReference<>(level);
            known = new ClearRows((x, section, z) -> read(blocks.get(), x, section, z));
            BY_LEVEL.put(level, known);
        }
        latest = known;
        latestLevel = new WeakReference<>(level);
        return known;
    }

    /** Forgets a changed block. */
    static void blockChanged(ServerLevel level, BlockPos pos) {
        ClearRows known = BY_LEVEL.get(level);
        if (known != null) {
            known.forget(pos);
        }
    }

    void forget(BlockPos pos) {
        long key = BlockPos.asLong(pos.getX(), pos.getY() >> 4, pos.getZ());
        int slot = slotOf(key);
        if (this.keys[slot] == key) {
            this.readAt[slot] = NEVER;
        }
    }

    /**
     * Returns whether surely no block reaches into a box. False means that it is not sure.
     *
     * @param box the box, in loaded land
     * @param now the ticks of the server so far
     */
    public boolean isClear(AABB box, int now) {
        // As vanilla's sweep: one block more on each side, from where a fence can reach in.
        int minX = Mth.floor(box.minX - SWEEP_EPSILON) - 1;
        int maxX = Mth.floor(box.maxX + SWEEP_EPSILON) + 1;
        int minY = Mth.floor(box.minY - SWEEP_EPSILON) - 1;
        int maxY = Mth.floor(box.maxY + SWEEP_EPSILON) + 1;
        int minZ = Mth.floor(box.minZ - SWEEP_EPSILON) - 1;
        int maxZ = Mth.floor(box.maxZ + SWEEP_EPSILON) + 1;
        for (int section = minY >> 4; section <= maxY >> 4; section++) {
            int bottom = section << 4;
            long small = (long) rowsBetween(minY - bottom, maxY - bottom) << ROWS;
            long inside = small | rowsBetween(minY + 1 - bottom, maxY - 1 - bottom);
            for (int x = minX; x <= maxX; x++) {
                boolean isSide = x == minX || x == maxX;
                for (int z = minZ; z <= maxZ; z++) {
                    long needed = isSide || z == minZ || z == maxZ ? small : inside;
                    if ((this.rowsAt(x, section, z, now) & needed) != needed) {
                        return false;
                    }
                }
            }
        }
        return true;
    }

    /**
     * Returns whether surely no block hurts a body in a box or on the ground under it ({@link
     * BlockReads#entersHarm}). False means that it is not sure.
     *
     * @param box the box, in loaded land
     * @param now the ticks of the server so far
     */
    public boolean isHarmless(AABB box, int now) {
        int minY = Mth.floor(box.minY) - BodyFit.NODE_GROUND_ROWS;
        int maxY = Mth.floor(box.maxY);
        for (int section = minY >> 4; section <= maxY >> 4; section++) {
            int bottom = section << 4;
            long needed = (long) rowsBetween(minY - bottom, maxY - bottom) << 2 * ROWS;
            for (int x = Mth.floor(box.minX); x <= Mth.floor(box.maxX); x++) {
                for (int z = Mth.floor(box.minZ); z <= Mth.floor(box.maxZ); z++) {
                    if ((this.rowsAt(x, section, z, now) & needed) != needed) {
                        return false;
                    }
                }
            }
        }
        return true;
    }

    private long rowsAt(int x, int section, int z, int now) {
        long key = BlockPos.asLong(x, section, z);
        int slot = slotOf(key);
        if (this.keys[slot] != key || now - this.readAt[slot] >= KEPT_TICKS) {
            this.keys[slot] = key;
            this.rows[slot] = this.source.rowsOf(x, section, z);
            this.readAt[slot] = now;
        }
        return this.rows[slot];
    }

    /** Returns the bits of the rows from one to another, of those in a section. */
    private static int rowsBetween(int from, int to) {
        int first = Math.max(from, 0);
        int last = Math.min(to, ROWS - 1);
        return first > last ? 0 : ALL_ROWS >>> (ROWS - 1 - last + first) << first;
    }

    private static int slotOf(long key) {
        return (int) HashCommon.mix(key) & (SLOTS - 1);
    }

    private static long read(@Nullable ServerLevel level, int x, int section, int z) {
        if (level == null) {
            return 0;
        }
        LevelChunk chunk =
                level.getChunkSource()
                        .getChunkNow(
                                SectionPos.blockToSectionCoord(x),
                                SectionPos.blockToSectionCoord(z));
        if (chunk == null) {
            return 0;
        }
        int index = chunk.getSectionIndexFromSectionY(section);
        if (index < 0 || index >= chunk.getSectionsCount()) {
            return NOTHING;
        }
        LevelChunkSection blocks = chunk.getSection(index);
        if (blocks.hasOnlyAir()) {
            return NOTHING;
        }
        return rowsOf(row -> blocks.getBlockState(x & 15, row, z & 15));
    }

    /** Returns the answer of {@link Source#rowsOf} for the blocks of 16 rows, from the lowest. */
    static long rowsOf(IntFunction<BlockState> blocks) {
        int clear = 0;
        int small = 0;
        int harmless = 0;
        for (int row = 0; row < ROWS; row++) {
            BlockState state = blocks.apply(row);
            harmless |= BlockReads.hurts(state) ? 0 : 1 << row;
            if (isSmall(state)) {
                small |= 1 << row;
                clear |= isClear(state) ? 1 << row : 0;
            }
        }
        return clear | (long) small << ROWS | (long) harmless << 2 * ROWS;
    }

    /**
     * Whether a block has no part outside its own cell, and its shape is that of its state alone.
     * The shape of an electric wire and of a moving piston comes from the block entity.
     */
    private static boolean isSmall(BlockState state) {
        return state.isAir() || (!state.hasBlockEntity() && !state.hasLargeCollisionShape());
    }

    /** Whether no body can touch a small block. Some bodies stand on a fluid. */
    private static boolean isClear(BlockState state) {
        return state.isAir()
                || (state.getFluidState().isEmpty()
                        && state.getCollisionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO)
                                .isEmpty());
    }
}
