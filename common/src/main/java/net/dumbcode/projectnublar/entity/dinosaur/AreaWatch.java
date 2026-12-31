package net.dumbcode.projectnublar.entity.dinosaur;

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * Watches the blocks of the measured ground of one level (BD-25 part B, F2.2). In game an animal
 * notices that the last gap of its pen is closed, or that a wall fell.
 *
 * <p>The loaders tell each block change ({@link #blockChanged}), and the fences tell a wire or its
 * power ({@link #fencesChanged}). A change costs one look-up of its chunk, and nothing more where
 * no measured ground lies.
 */
public final class AreaWatch {
    /** The records whose cells lie in a chunk or beside it, by {@link ChunkPos#pack}. */
    private final Long2ObjectOpenHashMap<List<RoomRecord>> byChunk = new Long2ObjectOpenHashMap<>();

    AreaWatch() {}

    /**
     * Hears of a changed block. The mixin of each loader calls it for every change of a server
     * level, right after the change. World generation changes blocks on other threads; those calls
     * are ignored, because no measured ground lies in land that is made now.
     *
     * @param level the level
     * @param pos the block
     * @param before what it was
     * @param after what it is now
     */
    public static void blockChanged(
            ServerLevel level, BlockPos pos, BlockState before, BlockState after) {
        if (!level.getServer().isSameThread()) {
            return;
        }
        ClearRows.blockChanged(level, pos);
        RoomRecords records = RoomRecords.ofMeasured(level);
        if (records == null) {
            return;
        }
        long chunk = ChunkPos.pack(pos);
        List<RoomRecord> here = records.watch().byChunk.get(chunk);
        if (here != null) {
            tell(records, level, here, record -> record.isChangedBy(level, pos, before, after));
        }
        records.fills().blockChanged(level, chunk, pos, before, after);
    }

    /** Hears of the places where a wire, a post or its power changed. The block can be the same. */
    static void fencesChanged(ServerLevel level, Collection<BlockPos> places) {
        RoomRecords records = RoomRecords.ofMeasured(level);
        if (records == null) {
            return;
        }
        for (BlockPos pos : places) {
            long chunk = ChunkPos.pack(pos);
            List<RoomRecord> here = records.watch().byChunk.get(chunk);
            if (here != null) {
                tell(records, level, here, record -> record.isTouchedBy(pos));
            }
            records.fills().fenceChanged(chunk, pos);
        }
    }

    private static void tell(
            RoomRecords records,
            ServerLevel level,
            List<RoomRecord> here,
            Predicate<RoomRecord> isChanged) {
        List<RoomRecord> changed = null;
        for (RoomRecord record : here) {
            if (!record.stale() && isChanged.test(record)) {
                changed = changed == null ? new ArrayList<>() : changed;
                changed.add(record);
            }
        }
        // Those who hear of it can ask for new records, so this list is not read any more.
        if (changed != null) {
            changed.forEach(records::groundChanged);
        }
    }

    /** Watches the cells of a record from now on. */
    void add(RoomRecord record) {
        record.area()
                .chunks()
                .forEach(chunk ->
                        this.byChunk.computeIfAbsent(chunk, key -> new ArrayList<>(1)).add(record));
    }

    /** Watches the cells of a record no more. Call it before the record takes a new measure. */
    void remove(RoomRecord record) {
        RoomRules.@Nullable Fill area = record.area();
        if (area == null) {
            return;
        }
        area.chunks()
                .forEach(chunk -> {
                    List<RoomRecord> here = this.byChunk.get(chunk);
                    if (here != null && here.remove(record) && here.isEmpty()) {
                        this.byChunk.remove(chunk);
                    }
                });
    }
}
