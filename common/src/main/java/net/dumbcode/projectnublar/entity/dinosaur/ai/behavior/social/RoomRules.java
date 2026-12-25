package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

import it.unimi.dsi.fastutil.doubles.DoubleArrayList;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import it.unimi.dsi.fastutil.longs.LongSets;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.RoomRecord.Result;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import org.jetbrains.annotations.Nullable;

/**
 * The rules for the ground that a herd can reach (BD-25 parts B to D, F2.2): how a pen is measured,
 * and what a herd may do for what is known of it. In game a fenced herd makes its journeys inside
 * its paddock and never leaves it by a jump. Pure: the blocks come in through {@link Ground}.
 *
 * <p>A place is a cell: the block in which the middle of the body stands, with the height of its
 * feet rounded down. A body of an even number of columns stands with its middle on a corner of four
 * blocks, and its cell is the one to the south-east ({@link #middleOf}).
 */
final class RoomRules {
    /**
     * The cap of one measure, in cells, deep water included. Ground with that many is open (BD-25).
     */
    static final int MOST_CELLS = 16_384;

    /** A journey inside a pen goes at least so far, in blocks. */
    static final double LEAST_JOURNEY_BLOCKS = 12D;

    /** So many random places of a pen are looked at for one journey; the farthest is the target. */
    static final int TARGET_TRIES = 8;

    /**
     * How far the near places lie from the leader, as parts of a leg (start values). The far ones
     * are asked first, so the herd walks as far as its unknown pen lets it.
     */
    private static final double[] NEAR_PARTS = {1, 0.7, 0.45, 0.25};

    private static final int PLACES_PER_PART = 4;

    /** So many near places are asked for one journey. */
    static final int NEAR_TRIES = NEAR_PARTS.length * PLACES_PER_PART;

    /** The turn from one near place to the next, so that no two of them lie in one direction. */
    private static final double GOLDEN_ANGLE = Math.PI * (3 - Math.sqrt(5));

    /** The most cells that one step of a fill can add: one to each side. */
    private static final int SIDES = 4;

    /** What a question with the full stand test counts, in cells of free ground. */
    static final int FULL_TEST_CELLS = 8;

    /** What the begin of a fill counts: the most places at which it looks for a start. */
    static final int START_CELLS = 6 * FULL_TEST_CELLS;

    /** Two heights this close are equal, in blocks. */
    private static final double SAME_HEIGHT = 1.0E-4;

    private RoomRules() {
        throw new AssertionError("No RoomRules instances");
    }

    // What a herd may do.

    /** Where a new roaming journey may go. */
    enum Targets {
        /** To a place of the measured pen. */
        PEN,
        /** As far as in open ground. */
        FAR,
        /** To a near place that the leader finds a whole way to. */
        NEAR
    }

    /**
     * Returns where a new roaming journey may go.
     *
     * @param result what the measure of the ground says; null with none
     * @param isStale whether the ground has changed since
     */
    static Targets targets(@Nullable Result result, boolean isStale) {
        if (result == null || isStale) {
            return Targets.NEAR;
        }
        return switch (result) {
            case COMPLETE -> Targets.PEN;
            case OPEN -> Targets.FAR;
            case UNKNOWN -> Targets.NEAR;
        };
    }

    /** Returns where a new roaming journey may go, for a record or for none. */
    static Targets targets(@Nullable RoomRecord record) {
        return record == null ? Targets.NEAR : targets(record.result(), record.stale());
    }

    /**
     * Returns the highest rise that a walk of a roaming journey may jump, in blocks. It is 0 unless
     * the ground is measured, open, not changed since, and has no fence in it: a herd never leaves
     * a pen by a jump, also not a pen that is too large to measure. The measure of such a pen can
     * end right before its fence, so a walk to a place behind the last cell has no jump either.
     *
     * @param result what the measure of the ground says; null with none
     * @param isStale whether the ground has changed since
     * @param metFence whether the measure met a fence or a wall
     * @param endsInside whether the walk ends in the measured ground
     * @param herdLimit the rise that every animal of the herd jumps
     */
    static double jumpLimit(
            @Nullable Result result,
            boolean isStale,
            boolean metFence,
            boolean endsInside,
            double herdLimit) {
        boolean isOpen = result == Result.OPEN && !isStale && !metFence;
        return isOpen && endsInside ? herdLimit : 0D;
    }

    /**
     * Whether an animal is outside of the pen of its herd and goes home. One in other closed ground
     * stays there: that is a neighbour paddock, or a part of the pen that a new fence cuts off.
     *
     * @param ground what the measure of the ground of the animal says; null with none
     * @param holdsMiddle whether that ground holds the middle of the herd area, as the pen does
     */
    static boolean isOutside(@Nullable Result ground, boolean holdsMiddle) {
        return ground != null && ground != Result.COMPLETE && !holdsMiddle;
    }

    /**
     * Returns the highest rise that a member of a herd may jump on a walk of its own or behind its
     * leader, in blocks. A jump leads home from outside, and none leads out of closed ground, also
     * not to a leader that is outside.
     *
     * @param leadsHome whether the member is outside of the pen and the walk ends in it
     * @param ground what the measure of the ground of the member says; null with none, and then
     *     nobody knows whether it is closed
     * @param groundLimit the limit for any other walk
     */
    static double memberJumpLimit(boolean leadsHome, @Nullable Result ground, double groundLimit) {
        if (leadsHome) {
            return Double.POSITIVE_INFINITY;
        }
        return ground == null || ground == Result.COMPLETE ? 0D : groundLimit;
    }

    /**
     * Returns a near place for a journey in ground that is not measured. The leader takes the first
     * one that it finds a whole way to.
     *
     * @param heading the direction of the first place, in radians
     * @param attempt the number of the place, below {@link #NEAR_TRIES}
     */
    static HerdArea.Point nearPlace(double fromX, double fromZ, double heading, int attempt) {
        double way = heading + attempt * GOLDEN_ANGLE;
        double blocks = JourneyPolicy.LEG_LENGTH * NEAR_PARTS[attempt / PLACES_PER_PART];
        return new HerdArea.Point(fromX + Math.cos(way) * blocks, fromZ + Math.sin(way) * blocks);
    }

    // Sizes and places.

    /**
     * Returns the number of a body size: animals with the same one read the same record. The width
     * is rounded up to half a block and the height to a whole one.
     */
    static int bodyKey(double width, double height) {
        return Mth.ceil(width * 2 - SAME_HEIGHT) << 16 | Mth.ceil(height - SAME_HEIGHT);
    }

    /**
     * Returns the number of a body as {@link #bodyKey(double, double)}, with its step in half
     * blocks: of two animals of nearly one size only one can get up a bank.
     */
    static int bodyKey(double width, double height, double step) {
        return Mth.floor(leastStep(step) * 2 + SAME_HEIGHT) << 24 | bodyKey(width, height);
    }

    /** Returns the step that a measure takes for a body: at least one block. */
    private static double leastStep(double step) {
        return Math.max(1D, step);
    }

    /** Returns how many columns a body covers on one axis, as the path search counts them. */
    static int columnsOf(double width) {
        return Mth.floor(width + 1);
    }

    /** Returns the middle of a body in a cell, on one axis. */
    static double middleOf(int cell, int columns) {
        return columns % 2 == 0 ? cell : cell + 0.5;
    }

    /** Returns the cell in which a body stands, on one axis. */
    static int cellOf(double middle, int columns) {
        return columns % 2 == 0 ? Mth.floor(middle + 0.5) : Mth.floor(middle);
    }

    /**
     * Returns on which side of the middle of its cell a body stands, on one axis: -1 or 1. A body
     * that leans on a fence can have its middle in a cell of the fence; its own ground is on this
     * side.
     */
    private static int sideOf(double middle, int cell, int columns) {
        return middle < middleOf(cell, columns) ? -1 : 1;
    }

    /**
     * Returns the lowest column under a body in a cell, on one axis. It is also the place of the
     * path node there.
     */
    static int firstColumn(int cell, int columns) {
        return cell - columns / 2;
    }

    /** Returns the row of the cell of a body whose feet are at this height. */
    static int rowOf(double feet) {
        return Mth.floor(feet + SAME_HEIGHT);
    }

    // The fill.

    /** The blocks for one body, while its ground is measured. */
    interface Ground {
        /** Whether the land of a column is loaded and ticks. Nothing else is asked where not. */
        boolean ticks(int x, int z);

        /**
         * Whether the body surely stands in a column at the same height as before: on a full block,
         * with nothing in its way. A cheap question that comes before the others.
         */
        boolean isFree(int x, double feet, int z);

        /**
         * The height of the feet with which the body stands in a column of a cell, on land or
         * wading; NaN where it cannot.
         *
         * @param feet the height of its feet in the cell beside it, from which it comes
         * @param swims whether it swims there
         */
        double standAt(int x, double feet, int z, boolean swims);

        /**
         * The height of the surface at which the body swims in a column, on water that it comes to
         * from this height; NaN with no such water.
         */
        double swimAt(int x, double feet, int z);

        /** Whether a fence or a wall lies under or in the body in a column that it cannot enter. */
        boolean isFenceAt(int x, double feet, int z);
    }

    /**
     * The measure of the ground from one place: a flood over the four sides. It goes where the body
     * walks, steps, drops and wades, and it crosses deep water. It takes no jump. It works in parts
     * ({@link #advance}), and then it keeps what it found.
     */
    static final class Fill {
        private final int columns;
        private final double step;
        private final double drop;

        /** The cells in the order in which the fill came to them. */
        private final LongArrayList order = new LongArrayList();

        /** The height of the feet in each cell of {@link #order}, while the fill runs. */
        private @Nullable DoubleArrayList feet = new DoubleArrayList();

        private final LongOpenHashSet cells = new LongOpenHashSet();

        /** The cells of deep water: they are no floor. */
        private final LongOpenHashSet deep = new LongOpenHashSet();

        private final LongOpenHashSet boundary = new LongOpenHashSet();

        /** The chunks of the cells and of the blocks beside them, as {@link ChunkPos#pack}. */
        private final LongOpenHashSet chunks = new LongOpenHashSet();

        /** The chunks that the fill came to and that did not tick. */
        private final LongOpenHashSet closedChunks = new LongOpenHashSet();

        /** The next cell whose sides are looked at, and the next one of its sides. */
        private int next;

        private int nextSide;

        /** The lowest and the highest row of the cells. */
        private int lowestRow = Integer.MAX_VALUE;

        private int highestRow = Integer.MIN_VALUE;

        private boolean metFence;
        private @Nullable Result result;

        /**
         * Makes a fill that has no cell yet.
         *
         * @param columns the columns of the body on one axis ({@link #columnsOf})
         * @param step the highest rise that the body steps, in blocks; at least 1 counts
         * @param drop the deepest drop that it takes, in blocks
         */
        Fill(int columns, double step, double drop) {
            this.columns = columns;
            this.step = leastStep(step);
            this.drop = drop;
        }

        /**
         * Begins at the place of a body, or beside it when it stands half in a wall there: first on
         * the side on which its middle is, because a fence can lie between that and the other.
         *
         * @param middleX the middle of the body
         * @param middleZ the middle of the body
         * @param feetY the height of its feet; of the surface for one that swims
         * @return whether there is a place to begin at
         */
        boolean begin(Ground ground, double middleX, double feetY, double middleZ) {
            int x = cellOf(middleX, this.columns);
            int z = cellOf(middleZ, this.columns);
            int sideX = sideOf(middleX, x, this.columns);
            int sideZ = sideOf(middleZ, z, this.columns);
            return this.beginsAt(ground, x, feetY, z)
                    || this.beginsAt(ground, x + sideX, feetY, z)
                    || this.beginsAt(ground, x, feetY, z + sideZ)
                    || this.beginsAt(ground, x + sideX, feetY, z + sideZ)
                    || this.beginsAt(ground, x - sideX, feetY, z)
                    || this.beginsAt(ground, x, feetY, z - sideZ);
        }

        private boolean beginsAt(Ground ground, int x, double feetY, int z) {
            return ground.ticks(x, z) && this.enter(ground, x, feetY, z, false);
        }

        /**
         * Goes on with the fill, for a part of a tick. A new cell on free ground counts as one, and
         * each question that needs the full stand test as {@link #FULL_TEST_CELLS}: at a wall, a
         * step, a slab, a tree or water. So a tick in rough land takes no longer than one on a
         * meadow, and the measure takes more ticks.
         *
         * @param budget the most that this part may count, at least {@link #FULL_TEST_CELLS}
         * @return what it counted; it adds no more cells than that
         */
        int advance(Ground ground, int budget) {
            int count = 0;
            while (this.result == null && count + FULL_TEST_CELLS <= budget) {
                if (this.next == this.order.size()) {
                    this.end(this.closedChunks.isEmpty() ? Result.COMPLETE : Result.UNKNOWN);
                } else {
                    count += this.spread(ground);
                    if (this.cells.size() >= MOST_CELLS) {
                        this.end(Result.OPEN);
                    }
                }
            }
            return count;
        }

        private void end(Result ending) {
            // The sides of the last cells of open ground were never looked at.
            for (int i = this.next; i < this.order.size(); i++) {
                this.boundary.add(this.order.getLong(i));
            }
            this.feet = null;
            this.order.trim();
            this.result = ending;
        }

        /** Looks at the next side of the next cell. Returns what that counts. */
        private int spread(Ground ground) {
            long cell = this.order.getLong(this.next);
            double feetY = this.feet.getDouble(this.next);
            Direction side = Direction.from2DDataValue(this.nextSide);
            this.nextSide = (this.nextSide + 1) % SIDES;
            this.next += this.nextSide == 0 ? 1 : 0;
            int x = BlockPos.getX(cell) + side.getStepX();
            int z = BlockPos.getZ(cell) + side.getStepZ();
            if (this.cells.contains(BlockPos.asLong(x, BlockPos.getY(cell), z))) {
                return 0;
            }
            if (!ground.ticks(x, z)) {
                this.closedChunks.add(ChunkPos.pack(x >> 4, z >> 4));
                this.boundary.add(cell);
                return 1;
            }
            if (ground.isFree(x, feetY, z)) {
                this.add(x, feetY, z, false);
                return 1;
            }
            if (!this.enter(ground, x, feetY, z, this.deep.contains(cell))) {
                this.metFence |= ground.isFenceAt(x, feetY, z);
                this.boundary.add(cell);
            }
            return FULL_TEST_CELLS;
        }

        /** Adds the cell of a column, unless the body cannot get into it from this height. */
        private boolean enter(Ground ground, int x, double feetY, int z, boolean swims) {
            double stand = ground.standAt(x, feetY, z, swims);
            if (this.mayGo(feetY, stand, swims)) {
                this.add(x, stand, z, false);
                return true;
            }
            double surface = ground.swimAt(x, feetY, z);
            if (Double.isNaN(surface) || feetY - surface > this.drop + SAME_HEIGHT) {
                return false;
            }
            this.add(x, surface, z, true);
            return true;
        }

        /** Whether the body steps up or drops so far; it sinks to the ground in no fall. */
        private boolean mayGo(double from, double to, boolean swims) {
            return !Double.isNaN(to)
                    && to - from <= this.step + SAME_HEIGHT
                    && (swims || from - to <= this.drop + SAME_HEIGHT);
        }

        private void add(int x, double feetY, int z, boolean isDeep) {
            int row = rowOf(feetY);
            long cell = BlockPos.asLong(x, row, z);
            if (this.cells.add(cell)) {
                this.lowestRow = Math.min(this.lowestRow, row);
                this.highestRow = Math.max(this.highestRow, row);
                this.order.add(cell);
                this.feet.add(feetY);
                if (isDeep) {
                    this.deep.add(cell);
                }
                int reach = this.columns / 2 + 1;
                this.chunks.add(ChunkPos.pack(x - reach >> 4, z - reach >> 4));
                this.chunks.add(ChunkPos.pack(x - reach >> 4, z + reach >> 4));
                this.chunks.add(ChunkPos.pack(x + reach >> 4, z - reach >> 4));
                this.chunks.add(ChunkPos.pack(x + reach >> 4, z + reach >> 4));
            }
        }

        /** The result, or null while the fill runs. */
        @Nullable
        Result result() {
            return this.result;
        }

        boolean metFence() {
            return this.metFence;
        }

        int columns() {
            return this.columns;
        }

        int cells() {
            return this.cells.size();
        }

        int floorCells() {
            return this.cells.size() - this.deep.size();
        }

        /** The first cell of the fill. */
        long firstCell() {
            return this.order.getLong(0);
        }

        boolean contains(long cell) {
            return this.cells.contains(cell);
        }

        boolean isFloor(long cell) {
            return this.cells.contains(cell) && !this.deep.contains(cell);
        }

        LongSet boundary() {
            return LongSets.unmodifiable(this.boundary);
        }

        /** The chunks at which the fill stopped because they did not tick. */
        LongSet closedChunks() {
            return LongSets.unmodifiable(this.closedChunks);
        }

        /** The chunks of the cells and of the blocks beside them, so far. */
        LongSet chunks() {
            return LongSets.unmodifiable(this.chunks);
        }

        /**
         * Whether a cell or one beside it belongs to the ground, as for the goal of a walk.
         *
         * @param rows how many rows above and below count too
         */
        boolean isBeside(int x, int row, int z, int rows) {
            for (int y = row - rows; y <= row + rows; y++) {
                if (this.cells.contains(BlockPos.asLong(x, y, z))
                        || this.cells.contains(BlockPos.asLong(x + 1, y, z))
                        || this.cells.contains(BlockPos.asLong(x - 1, y, z))
                        || this.cells.contains(BlockPos.asLong(x, y, z + 1))
                        || this.cells.contains(BlockPos.asLong(x, y, z - 1))) {
                    return true;
                }
            }
            return false;
        }

        /**
         * Whether the middle of a body is in the ground or a little beside it, as when the body
         * leans on a fence. In the corner of a fence only the slanted cell is ground.
         *
         * <p>A body of one column can have its middle in the column of a fence, on both sides of
         * it. Then only the cells on its own side count. A wider body does not come so near to a
         * cell behind a fence.
         *
         * @param rows how many rows above and below count too
         */
        boolean holdsBody(double middleX, double feetY, double middleZ, int rows) {
            int x = cellOf(middleX, this.columns);
            int z = cellOf(middleZ, this.columns);
            int row = rowOf(feetY);
            if (this.hasCellNear(x, row, z, rows)) {
                return true;
            }
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    if ((dx != 0 || dz != 0)
                            && this.isOnSide(middleX, x, dx)
                            && this.isOnSide(middleZ, z, dz)
                            && this.hasCellNear(x + dx, row, z + dz, rows)) {
                        return true;
                    }
                }
            }
            return false;
        }

        /** Whether the cell so far beside that of a body can be its ground, on one axis. */
        private boolean isOnSide(double middle, int cell, int away) {
            return away == 0 || this.columns > 1 || away == sideOf(middle, cell, this.columns);
        }

        private boolean hasCellNear(int x, int row, int z, int rows) {
            for (int y = row - rows; y <= row + rows; y++) {
                if (this.cells.contains(BlockPos.asLong(x, y, z))) {
                    return true;
                }
            }
            return false;
        }

        /**
         * A random place where the body stands.
         *
         * @return a floor cell; the first cell when there is none among some tries, as in a lake
         */
        long randomFloor(RandomSource random) {
            for (int i = 0; i < TARGET_TRIES; i++) {
                long cell = this.order.getLong(random.nextInt(this.order.size()));
                if (!this.deep.contains(cell)) {
                    return cell;
                }
            }
            return this.firstCell();
        }

        /**
         * The row of the floor in a column that is the nearest to a height, or {@link
         * Integer#MIN_VALUE} with none in reach.
         *
         * @param reach how far above and below the height is looked, in blocks
         */
        int floorRow(int x, double feetY, int z, int reach) {
            int row = rowOf(feetY);
            for (int away = 0; away <= reach; away++) {
                if (this.isFloor(BlockPos.asLong(x, row - away, z))) {
                    return row - away;
                }
                if (this.isFloor(BlockPos.asLong(x, row + away, z))) {
                    return row + away;
                }
            }
            return Integer.MIN_VALUE;
        }

        /**
         * Whether a block can change what the fill found: it lies in a body or right under one, or
         * in the column beside one. Under a swimmer it counts as deep as the body is high: there it
         * can become a bottom on which the body wades.
         *
         * @param height the height of the body, in blocks
         */
        boolean isTouchedBy(BlockPos pos, double height) {
            int above = Mth.ceil(height + this.step);
            int depth = this.deep.isEmpty() ? 1 : 1 + Mth.ceil(height);
            int most = Math.max(depth, 1 + Mth.ceil(this.drop));
            if (pos.getY() - above + 1 > this.highestRow || pos.getY() + most < this.lowestRow) {
                return false;
            }
            int low = this.columns / 2 - this.columns;
            int high = this.columns / 2 + 1;
            for (int dx = low; dx <= high; dx++) {
                for (int dz = low; dz <= high; dz++) {
                    boolean isBesideX = dx == low || dx == high;
                    boolean isBesideZ = dz == low || dz == high;
                    if (!(isBesideX && isBesideZ)
                            && this.isNear(pos, dx, dz, above, depth, isBesideX || isBesideZ)) {
                        return true;
                    }
                }
            }
            return false;
        }

        private boolean isNear(
                BlockPos pos, int dx, int dz, int above, int depth, boolean isBeside) {
            int x = pos.getX() + dx;
            int z = pos.getZ() + dz;
            // The ground under the feet, and beside the last cell also the foot of the drop there.
            int below = isBeside ? 1 + Mth.ceil(this.drop) : 1;
            int first = Math.max(this.lowestRow, pos.getY() - above + 1);
            int last = Math.min(this.highestRow, pos.getY() + Math.max(below, depth));
            for (int row = first; row <= last; row++) {
                long cell = BlockPos.asLong(x, row, z);
                if (this.cells.contains(cell)
                        && (row <= pos.getY() + 1
                                || row <= pos.getY() + below && this.boundary.contains(cell)
                                || this.deep.contains(cell))) {
                    return true;
                }
            }
            return false;
        }
    }
}
