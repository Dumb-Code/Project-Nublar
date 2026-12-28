package net.dumbcode.projectnublar.entity.dinosaur;

import it.unimi.dsi.fastutil.longs.LongSet;
import it.unimi.dsi.fastutil.longs.LongSets;
import java.util.Objects;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * What one measure found of the ground that an animal can reach (F2.2). In game it is the pen in
 * which the animal lives, or the open land round it.
 *
 * <p>There is one per animal ({@link RoomRecords}). It holds the cells in which the body can be; a
 * cell is the block in which the middle of the body stands. When a block in it changes it is {@link
 * #stale} until the next measure, and then the same object holds the new cells. It is not saved.
 * The server thread only.
 */
public final class RoomRecord {
    /** How far below or above its cell the feet of a jumping or falling animal can be. */
    private static final int ROWS_OFF = 2;

    /** What a measure says of the ground. */
    public enum Result {
        /** Closed: the measure found every cell. */
        COMPLETE,
        /** Open: there are more cells than a measure takes. */
        OPEN,
        /** Not known: a part of it lies in land that does not tick. */
        UNKNOWN
    }

    private final UUID owner;
    private final int bodyKey;

    /** The cells of the last measure; null before the first one has ended. */
    private RoomRules.@Nullable Fill area;

    /** What blocks were for the body at the last measure. */
    private BlockFilter filter = BlockFilter.VANILLA;

    /** The height of the body at the last measure, in blocks. */
    private double height;

    /** The result that a test has set, or null. */
    private @Nullable Result forced;

    private boolean isStale;
    private int version;
    private long measuredAt;

    /** The tick in which the last measure began. */
    long startedAt = Long.MIN_VALUE;

    /** Whether a measure of this record waits or runs. */
    boolean isQueued;

    /**
     * Makes a record that has no measure yet.
     *
     * @param owner the id of the animal
     * @param bodyKey the size and the step of its body ({@link RoomRules#bodyKey(double, double,
     *     double)}): when it has grown, the record is not its ground any more
     */
    RoomRecord(UUID owner, int bodyKey) {
        this.owner = Objects.requireNonNull(owner, "owner");
        this.bodyKey = bodyKey;
    }

    /** Returns what the last measure says of the ground. */
    public Result result() {
        return this.forced == null ? Objects.requireNonNull(this.area.result()) : this.forced;
    }

    /**
     * Returns whether a cell belongs to the ground, deep water included.
     *
     * @param cell the block in which the middle of the body stands
     */
    public boolean contains(BlockPos cell) {
        return this.area.contains(cell.asLong());
    }

    /** Returns the cells that have a side to which the body cannot go; it cannot be changed. */
    public LongSet boundary() {
        return this.area == null ? LongSets.emptySet() : this.area.boundary();
    }

    /** Returns how many cells are floor: all but those in deep water. */
    public int floorCells() {
        return this.area.floorCells();
    }

    /** Returns how many cells the measure found, deep water included. */
    public int cells() {
        return this.area.cells();
    }

    /** Returns a number that grows with each new result and with each change of the ground. */
    public int version() {
        return this.version;
    }

    /** Returns whether the ground has changed since the last measure, or the record is dropped. */
    public boolean stale() {
        return this.isStale;
    }

    /** Returns the game time at which the last measure ended. */
    public long measuredAt() {
        return this.measuredAt;
    }

    /** The id of the animal. */
    UUID owner() {
        return this.owner;
    }

    int bodyKey() {
        return this.bodyKey;
    }

    // The places.

    /** Whether an animal is in this ground, also while it leans on a fence, jumps or falls. */
    boolean holds(Dinosaur animal) {
        return this.forced != null
                || this.area.holdsBody(animal.getX(), feetOf(animal), animal.getZ(), ROWS_OFF);
    }

    /** The height of the feet of an animal, or of the surface for one that swims. */
    static double feetOf(Dinosaur animal) {
        double water = WaterNodes.swimRow(animal);
        return Double.isNaN(water) ? animal.getY() : water + 1;
    }

    // The measures.

    /** The cells of the last measure, or null before the first one. */
    RoomRules.@Nullable Fill area() {
        return this.area;
    }

    /** Takes the result of a measure that has ended. */
    void take(RoomRules.Fill measured, BlockFilter bodyFilter, double bodyHeight, long now) {
        this.area = measured;
        this.filter = bodyFilter;
        this.height = bodyHeight;
        this.forced = null;
        this.isStale = false;
        this.measuredAt = now;
        this.version++;
    }

    /** Notes that the ground is not as it was measured. */
    void markStale() {
        this.isStale = true;
        this.version++;
    }

    /** Sets a result for a test; the cells stay. */
    void force(Result result) {
        this.forced = result;
        this.isStale = false;
        this.version++;
    }

    /** Whether a place is near enough to the cells to change them ({@code Fill.isTouchedBy}). */
    boolean isTouchedBy(BlockPos pos) {
        return this.area != null && this.area.isTouchedBy(pos, this.height);
    }

    /**
     * Whether a changed block can change the cells: it lies near them, and it stops the body in
     * another way than before, or its fluid is another one.
     */
    boolean isChangedBy(ServerLevel level, BlockPos pos, BlockState before, BlockState after) {
        return this.isTouchedBy(pos) && differs(level, pos, before, after, this.filter);
    }

    /** Whether two states of a block are different for a body. */
    static boolean differs(
            ServerLevel level,
            BlockPos pos,
            BlockState before,
            BlockState after,
            BlockFilter filter) {
        if (before.getFluidState() != after.getFluidState()) {
            return true;
        }
        VoxelShape old = BlockReads.shape(level, pos, before, filter);
        VoxelShape now = BlockReads.shape(level, pos, after, filter);
        return old != now && Shapes.joinIsNotEmpty(old, now, BooleanOp.NOT_SAME);
    }
}
