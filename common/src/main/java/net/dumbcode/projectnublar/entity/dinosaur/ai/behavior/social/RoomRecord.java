package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

import it.unimi.dsi.fastutil.longs.LongSet;
import it.unimi.dsi.fastutil.longs.LongSets;
import java.util.Objects;
import java.util.UUID;
import net.dumbcode.projectnublar.entity.dinosaur.BlockFilter;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.WaterNodes;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * What one measure found of the ground that a herd, or an animal with no herd, can reach (F2.2). In
 * game it is the pen in which the herd lives, or the open land round it.
 *
 * <p>There is one per herd, body size and part of the ground, and one per animal with no herd
 * ({@link RoomRecords}). It holds the cells in which the body can be; a cell is the block in which
 * the middle of the body stands. When a block in it changes it is {@link #stale} until the next
 * measure, and then the same object holds the new cells. It is not saved. The server thread only.
 */
public final class RoomRecord {
    /** How far below or above its cell the feet of a jumping or falling animal can be. */
    private static final int ROWS_OFF = 2;

    /** How far above and below an animal its next place can lie, in blocks. */
    private static final int SLOPE_ROWS = (int) JourneyPolicy.JOURNEY_MAX_HEIGHT_DIFF;

    /** What a measure says of the ground. */
    public enum Result {
        /** Closed: the measure found every cell. */
        COMPLETE,
        /** Open: there are more cells than a measure takes. */
        OPEN,
        /** Not known: a part of it lies in land that does not tick. */
        UNKNOWN
    }

    private final Object owner;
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

    /** The tick in which somebody asked for this record last. */
    long readAt;

    /**
     * Makes a record that has no measure yet.
     *
     * @param owner the {@link DinoGroup} or, for an animal with no herd, its {@link UUID}
     * @param bodyKey the size of the bodies that read it ({@link RoomRules#bodyKey})
     */
    RoomRecord(Object owner, int bodyKey) {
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

    /** The herd, or the id of an animal with no herd. */
    Object owner() {
        return this.owner;
    }

    int bodyKey() {
        return this.bodyKey;
    }

    /**
     * How high a walk of a roaming journey may jump: {@link RoomRules#jumpLimit}.
     *
     * @param goal the goal of the walk, as the path search takes it
     */
    double jumpLimit(BlockPos goal, double herdLimit) {
        boolean metFence = this.forced == null && this.area.metFence();
        return RoomRules.jumpLimit(
                this.result(), this.isStale, metFence, this.hasGoal(goal), herdLimit);
    }

    /** Whether the goal of a walk lies in this ground, or a block beside it. */
    boolean hasGoal(BlockPos goal) {
        int shift = this.area.columns() / 2;
        return this.forced != null
                || this.area.isBeside(goal.getX() + shift, goal.getY(), goal.getZ() + shift, 1);
    }

    /** Whether the ground is a pen now: closed, and not changed since. */
    boolean isPen() {
        return RoomRules.targets(this) == RoomRules.Targets.PEN;
    }

    // The places.

    /** Whether an animal is in this ground, also while it leans on a fence, jumps or falls. */
    boolean holds(Dinosaur animal) {
        return this.forced != null
                || this.isBeside(animal.getX(), feetOf(animal), animal.getZ(), ROWS_OFF);
    }

    /** Whether the middle of a body at a place is in this ground, or a little beside it. */
    boolean holds(double x, double feetY, double z) {
        return this.isBeside(x, feetY, z, 1);
    }

    private boolean isBeside(double x, double feetY, double z, int rows) {
        int columns = this.area.columns();
        return this.area.isBeside(
                RoomRules.cellOf(x, columns),
                RoomRules.rowOf(feetY),
                RoomRules.cellOf(z, columns),
                rows);
    }

    /** The height of the feet of an animal, or of the surface for one that swims. */
    static double feetOf(Dinosaur animal) {
        double water = WaterNodes.swimRow(animal);
        return Double.isNaN(water) ? animal.getY() : water + 1;
    }

    /** Whether a body stands on floor of this ground with its middle at a place. */
    boolean hasFloorAt(double x, double feetY, double z) {
        return this.hasFloorNear(x, feetY, z, 1);
    }

    private boolean hasFloorNear(double x, double feetY, double z, int reach) {
        int columns = this.area.columns();
        int cellX = RoomRules.cellOf(x, columns);
        int cellZ = RoomRules.cellOf(z, columns);
        return this.area.floorRow(cellX, feetY, cellZ, reach) != Integer.MIN_VALUE;
    }

    /**
     * The height of the floor at a goal of a walk, or NaN with none.
     *
     * @param x a place in the block that the path search takes as the goal
     * @param nearY the height that is looked for
     */
    double floorAtGoal(double x, double nearY, double z) {
        int shift = this.area.columns() / 2;
        int cellX = (int) Math.floor(x) + shift;
        int cellZ = (int) Math.floor(z) + shift;
        int row = this.area.floorRow(cellX, nearY, cellZ, SLOPE_ROWS);
        return row == Integer.MIN_VALUE ? Double.NaN : row;
    }

    /** A random place of the floor for the middle of a body, or null when it seems to have none. */
    @Nullable
    Vec3 randomFloor(RandomSource random) {
        long cell = this.area.randomFloor(random);
        if (!this.area.isFloor(cell)) {
            return null;
        }
        int columns = this.area.columns();
        return new Vec3(
                RoomRules.middleOf(BlockPos.getX(cell), columns),
                BlockPos.getY(cell),
                RoomRules.middleOf(BlockPos.getZ(cell), columns));
    }

    /** The point, or a random place of the floor when the point lies outside this ground. */
    HerdArea.Point orInside(HerdArea.Point point, Dinosaur animal) {
        if (this.hasFloorNear(point.x(), animal.getY(), point.z(), SLOPE_ROWS)) {
            return point;
        }
        Vec3 place = this.randomFloor(animal.getRandom());
        return place == null ? point : new HerdArea.Point(place.x, place.z);
    }

    /** The place that a walk takes as its goal to bring the middle of the body to a place. */
    double goalOf(double middle) {
        int columns = this.area.columns();
        return RoomRules.firstColumn(RoomRules.cellOf(middle, columns), columns) + 0.5;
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
