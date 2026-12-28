package net.dumbcode.projectnublar.entity.dinosaur;

import it.unimi.dsi.fastutil.doubles.DoubleArrayList;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import it.unimi.dsi.fastutil.longs.LongSets;
import net.dumbcode.projectnublar.entity.dinosaur.RoomRecord.Result;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import org.jetbrains.annotations.Nullable;

/**
 * The rules for the ground that an animal can reach (BD-25 part B, F2.2): how a pen is measured.
 * Pure: the blocks come in through {@link Ground}.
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

    // Sizes and places.

    /**
     * Returns the number of a body size: a record is the ground of an animal only while the animal
     * has the same one. The width is rounded up to half a block and the height to a whole one.
     */
    static int bodyKey(double width, double height) {
        return Mth.ceil(width * 2 - SAME_HEIGHT) << 16 | Mth.ceil(height - SAME_HEIGHT);
    }

    /**
     * Returns the number of a body as {@link #bodyKey(double, double)}, with its step in half
     * blocks: with a higher step it gets up more banks.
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
        return BlockReads.cells((float) width);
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

        int cells() {
            return this.cells.size();
        }

        int floorCells() {
            return this.cells.size() - this.deep.size();
        }

        boolean contains(long cell) {
            return this.cells.contains(cell);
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
