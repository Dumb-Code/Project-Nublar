package net.dumbcode.projectnublar.entity.dinosaur.ai.task;

import java.util.List;
import java.util.function.BiPredicate;
import java.util.function.IntBinaryOperator;
import java.util.function.Predicate;
import net.dumbcode.projectnublar.api.dinosaur.DinoDietData;
import net.dumbcode.projectnublar.api.dinosaur.PlantFood;
import net.dumbcode.projectnublar.entity.dinosaur.ActReach;
import net.dumbcode.projectnublar.entity.dinosaur.ActReach.Reach;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.FoodFinds;
import net.dumbcode.projectnublar.entity.dinosaur.FoodFinds.PlantFind;
import net.dumbcode.projectnublar.entity.dinosaur.LabHatchling;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ColumnPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * One look of a plant eater for a plant that its head reaches: in random columns round it ({@link
 * #look}), or right beside a plant that it ate ({@link #nextTo}). It reads only blocks at the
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

    /**
     * What one look round an animal gave.
     *
     * @param hasRun false when the level had no room for the look in this tick: it is not done yet
     * @param find the plant, or null for none
     */
    public record Look(boolean hasRun, @Nullable PlantFind find) {
        private static final Look NO_ROOM = new Look(false, null);
        private static final Look NOTHING = new Look(true, null);
    }

    /**
     * Looks once for a plant that an animal eats, in some random columns round it, when the level
     * has room for {@value #MOST_READS} block reads in this tick. It writes no walk and no look,
     * and it asks nothing about what the animal does.
     *
     * <p>It takes the first plant in the columns of any kind that counts now. In one column the
     * first choice of the animal comes first. So an animal that got nothing for a while eats low
     * plants, however many leaves it sees behind a fence, and then the nearest column comes first:
     * low plants stand behind that fence too.
     *
     * <p>A grass block under a fence, a wall or another block that keeps the mouth out is no food.
     * For each block of the ground that it could take, the look reads the block above it too.
     *
     * @param level the level of the animal
     * @param animal the animal, whose diet names a plant
     * @param emptyScans how many looks in a row gave it nothing
     */
    public static Look look(ServerLevel level, Dinosaur animal, int emptyScans) {
        long now = level.getGameTime();
        GrazeReads reads = GrazeReads.of(level);
        if (!reads.hasRoom(now, MOST_READS)) {
            return Look.NO_ROOM;
        }
        GrazeScan scan =
                new GrazeScan(
                        level,
                        reads,
                        MOST_READS,
                        place ->
                                !animal.failedGoals().isFailedPlant(place, now)
                                        && LabHatchling.mayGoTo(
                                                animal, place.getX() + 0.5, place.getZ() + 0.5));
        List<PlantFood> foods = foodsOf(animal);
        BlockPos feet = animal.blockPosition();
        long[] columns = randomColumns(feet, animal.getRandom());
        if (emptyScans > 0) {
            sortNearestFirst(columns, feet);
        }
        for (long column : columns) {
            for (PlantFood food : foods) {
                BlockPos plant =
                        food.afterEmptyScans() <= emptyScans
                                ? scan.plantIn(level, animal, food, column)
                                : null;
                if (plant != null) {
                    return new Look(true, new PlantFind(plant, food));
                }
            }
        }
        return Look.NOTHING;
    }

    private @Nullable BlockPos plantIn(
            ServerLevel level, Dinosaur animal, PlantFood food, long column) {
        return this.inColumn(
                (place, state) -> state.is(food.blocks()) && this.isOpenTo(animal, place, state),
                Band.of(food, animal.getY(), animal.getGrowthFraction()),
                column,
                (x, z) -> level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1);
    }

    /**
     * Returns whether the mouth of an animal gets to a plant past the block above it. Only for a
     * block that it eats from above this reads that block, as one of the reads of this look.
     */
    boolean isOpenTo(Dinosaur animal, BlockPos plant, BlockState state) {
        if (!ActReach.isEatenFromAbove(animal, plant, state)) {
            return true;
        }
        if (this.readsLeft == 0) {
            return false;
        }
        BlockPos above = plant.above();
        return !ActReach.isShutBy(this.level, above, this.read(above), animal.blockFilter());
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
    public static int looksInAWalk(long walkTicks) {
        return Math.clamp(walkTicks / FoodFinds.PLANT_TICKS, 1, MOST_LOOKS_IN_A_WALK);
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
     * @param plants whether a block is such a plant, by its place, which changes after the call,
     *     and by the block
     * @param band the heights that the animal reaches
     * @param column the column, as {@link ColumnPos#asLong}
     * @param tops gives the y of the highest block that is not air, by x and z
     * @return the plant, or null when there is none or the limit is reached
     */
    @Nullable
    BlockPos inColumn(
            BiPredicate<BlockPos, BlockState> plants,
            Band band,
            long column,
            IntBinaryOperator tops) {
        BlockPos.MutableBlockPos place = new BlockPos.MutableBlockPos();
        int x = ColumnPos.getX(column);
        int z = ColumnPos.getZ(column);
        int top = Math.min(band.highest(), tops.applyAsInt(x, z));
        for (int y = top; y >= band.lowest() && this.readsLeft > 0; y--) {
            if (this.places.test(place.set(x, y, z)) && plants.test(place, this.read(place))) {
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
            if (band.holds(place.getY())
                    && this.places.test(place)
                    && plants.test(this.read(place))
                    && ways.test(place)) {
                return place.immutable();
            }
        }
        return null;
    }

    private BlockState read(BlockPos place) {
        this.readsLeft--;
        return this.reads.read(this.level, place);
    }
}
