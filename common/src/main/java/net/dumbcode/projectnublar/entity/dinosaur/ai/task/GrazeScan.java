package net.dumbcode.projectnublar.entity.dinosaur.ai.task;

import java.util.List;
import java.util.function.IntBinaryOperator;
import java.util.function.Predicate;
import net.dumbcode.projectnublar.api.dinosaur.DinoDietData;
import net.dumbcode.projectnublar.api.dinosaur.PlantFood;
import net.dumbcode.projectnublar.entity.dinosaur.ActReach;
import net.dumbcode.projectnublar.entity.dinosaur.ActReach.Reach;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ColumnPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * One look of a plant eater for a plant that its head reaches: in random columns round it ({@link
 * #inColumn}), or right beside a plant that it ate ({@link #nextTo}). It reads only blocks at the
 * heights that the animal reaches ({@link Band}), and no more than its limit in all.
 */
public final class GrazeScan {
    /** The columns of one look round the animal. */
    static final int COLUMNS = 16;

    /** How far away these columns lie, in blocks along each axis. */
    static final int RANGE_BLOCKS = 12;

    /** The most blocks that a look round the animal reads. */
    static final int MOST_READS = 200;

    /**
     * A walk to a plant with no way counts as at most so many looks. It is below the {@code
     * after_empty_scans} of the low plants of a Brachiosaurus (5), so one such walk alone does not
     * make it eat them.
     */
    private static final int MOST_LOOKS_IN_A_WALK = 3;

    /** How far from an eaten plant the next one is, in blocks along each axis. */
    static final int NEXT_RANGE_BLOCKS = 2;

    /** The most blocks that a look beside an eaten plant reads. */
    static final int MOST_NEXT_READS = 64;

    private final BlockGetter level;
    private final GrazeReads reads;
    private final Predicate<BlockPos> places;
    private int readsLeft;

    /**
     * Starts a look. Ask {@link GrazeReads#hasRoom} for its limit first.
     *
     * @param level the blocks
     * @param reads what counts the blocks that it reads
     * @param mostReads its limit
     * @param places whether the animal may take a plant at a place; asked before the block is read,
     *     with a position that changes after the call
     */
    GrazeScan(BlockGetter level, GrazeReads reads, int mostReads, Predicate<BlockPos> places) {
        this.level = level;
        this.reads = reads;
        this.readsLeft = mostReads;
        this.places = places;
    }

    /** Returns the plants that an animal eats where they stand; none for a meat eater. */
    static List<PlantFood> foodsOf(Dinosaur animal) {
        DinoDietData diet = animal.getDinoDiet();
        return diet == null ? List.of() : diet.foodBlocks();
    }

    /**
     * Returns the reach of a meal to a plant: its column is as near to the body as a feeder must
     * be, and its block is at a height at which the animal eats this kind of plant.
     *
     * @param food the kind of plant
     * @param plant the place of the plant, which does not change after the call
     * @param slack what the reach to the column is longer than at the start of a meal, in blocks
     */
    public static Reach reachTo(PlantFood food, BlockPos plant, double slack) {
        return (animal, feet) ->
                isNear(animal, feet, plant, slack)
                        && Band.of(food, feet.y, animal.getGrowthFraction()).holds(plant.getY());
    }

    /** Returns whether the column of a plant is as near to the body as a feeder must be. */
    static boolean isNear(Dinosaur animal, Vec3 feet, BlockPos plant, double slack) {
        double reach = ActReach.foodBlocks(animal) + slack;
        Vec3 column = new Vec3(plant.getX() + 0.5, feet.y, plant.getZ() + 0.5);
        AABB body = animal.bodyBox().makeBoundingBox(feet);
        return body.distanceToSqr(column) <= reach * reach;
    }

    /**
     * The heights at which an animal eats a kind of plant: each block of which a part, or the top
     * face, is in its reach.
     *
     * @param lowest the y of the lowest block
     * @param highest the y of the highest block
     */
    record Band(int lowest, int highest) {
        /**
         * Returns the heights for an animal.
         *
         * @param food the plants
         * @param feetY the y of its feet
         * @param growth its growth fraction, 1 for an adult
         */
        static Band of(PlantFood food, double feetY, double growth) {
            double low = feetY + food.reachBlocks().minInclusive() * growth;
            double high = feetY + food.reachBlocks().maxInclusive() * growth;
            // The top of a grass block is at the feet.
            return new Band(Mth.ceil(low) - 1, Mth.ceil(high) - 1);
        }

        boolean holds(int y) {
            return y >= this.lowest && y <= this.highest;
        }
    }

    /** Returns random columns round a place for one look, each as {@link ColumnPos#asLong}. */
    static long[] randomColumns(BlockPos middle, RandomSource random) {
        long[] columns = new long[COLUMNS];
        for (int i = 0; i < columns.length; i++) {
            columns[i] =
                    ColumnPos.asLong(
                            middle.getX() + Mth.nextInt(random, -RANGE_BLOCKS, RANGE_BLOCKS),
                            middle.getZ() + Mth.nextInt(random, -RANGE_BLOCKS, RANGE_BLOCKS));
        }
        return columns;
    }

    /**
     * Returns as how many looks for nothing a walk to a plant with no way counts: as those that it
     * took the time of, 1 to {@value #MOST_LOOKS_IN_A_WALK}.
     *
     * @param walkTicks how long the walk took
     */
    static int looksInAWalk(long walkTicks) {
        return Math.clamp(walkTicks / WalkToPlant.SCAN_TICKS, 1, MOST_LOOKS_IN_A_WALK);
    }

    /** Sorts the columns of one look by their distance from a place, the nearest one first. */
    static void sortNearestFirst(long[] columns, BlockPos middle) {
        for (int i = 1; i < columns.length; i++) {
            long column = columns[i];
            int blocks = squareTo(column, middle);
            int at = i;
            while (at > 0 && squareTo(columns[at - 1], middle) > blocks) {
                columns[at] = columns[at - 1];
                at--;
            }
            columns[at] = column;
        }
    }

    private static int squareTo(long column, BlockPos middle) {
        return Mth.square(ColumnPos.getX(column) - middle.getX())
                + Mth.square(ColumnPos.getZ(column) - middle.getZ());
    }

    /**
     * Returns the highest plant in a column, which is read from its top down.
     *
     * @param plants whether a block is such a plant
     * @param band the heights that the animal reaches
     * @param column the column, as {@link ColumnPos#asLong}
     * @param tops gives the y of the highest block that is not air, by x and z
     * @return the plant, or null when there is none or the limit is reached
     */
    @Nullable
    BlockPos inColumn(
            Predicate<BlockState> plants, Band band, long column, IntBinaryOperator tops) {
        BlockPos.MutableBlockPos place = new BlockPos.MutableBlockPos();
        int x = ColumnPos.getX(column);
        int z = ColumnPos.getZ(column);
        int top = Math.min(band.highest(), tops.applyAsInt(x, z));
        for (int y = top; y >= band.lowest() && this.readsLeft > 0; y--) {
            if (this.isPlant(plants, place.set(x, y, z))) {
                return place.immutable();
            }
        }
        return null;
    }

    /**
     * Returns the nearest plant to one that the animal ate, in steps along the axes.
     *
     * @param plants whether a block is such a plant
     * @param band the heights that the animal reaches
     * @param eaten the plant that it ate
     * @param ways whether nothing holds a plant back from the animal; asked only for a plant
     * @return the plant, or null when there is none or the limit is reached
     */
    @Nullable
    BlockPos nextTo(
            Predicate<BlockState> plants, Band band, BlockPos eaten, Predicate<BlockPos> ways) {
        for (BlockPos place :
                BlockPos.withinManhattan(
                        eaten, NEXT_RANGE_BLOCKS, NEXT_RANGE_BLOCKS, NEXT_RANGE_BLOCKS)) {
            if (this.readsLeft == 0) {
                break;
            }
            if (band.holds(place.getY()) && this.isPlant(plants, place) && ways.test(place)) {
                return place.immutable();
            }
        }
        return null;
    }

    private boolean isPlant(Predicate<BlockState> plants, BlockPos place) {
        if (!this.places.test(place)) {
            return false;
        }
        this.readsLeft--;
        return plants.test(this.reads.read(this.level, place));
    }
}
