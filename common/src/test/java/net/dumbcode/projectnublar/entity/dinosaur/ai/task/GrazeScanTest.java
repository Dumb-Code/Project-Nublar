package net.dumbcode.projectnublar.entity.dinosaur.ai.task;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiPredicate;
import java.util.function.Predicate;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.PlantFood;
import net.dumbcode.projectnublar.entity.dinosaur.BareDinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.ai.FailedGoals;
import net.dumbcode.projectnublar.entity.dinosaur.ai.task.GrazeScan.Band;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ColumnPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.InclusiveRange;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Tests which blocks {@link GrazeScan} reads and takes, and how many ({@link GrazeReads}). */
class GrazeScanTest {
    private static final long NOW = 1_000;

    /** The feet of the animal. */
    private static final BlockPos FEET = new BlockPos(-5, 64, 7);

    private static final Predicate<BlockState> FERNS = state -> state.is(Blocks.FERN);
    private static final BiPredicate<BlockPos, BlockState> FERN_PLACES =
            (place, state) -> FERNS.test(state);
    private static final Predicate<BlockPos> ANYWHERE = place -> true;

    /** The top of each column lies above every band. */
    private static final int HIGH_TOP = 200;

    private static final Band LOW = new Band(63, 65);

    /** More heights than one look can read in all columns. */
    private static final Band TALL = new Band(63, 100);

    private final Garden garden = new Garden();
    private final GrazeReads reads = new GrazeReads();

    @BeforeEach
    void beginTheTick() {
        this.reads.hasRoom(NOW, 0);
    }

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @Test
    void aLookReadsAtMostTwoHundredBlocks() {
        assertNull(this.look(TALL, randomColumns(), ANYWHERE));
        assertEquals(200, this.garden.seen.size());
        assertEquals(200, this.reads.in(NOW));
    }

    @Test
    void theLookForTheNextPlantReadsAtMostSixtyFour() {
        assertNull(this.lookBeside(FEET, TALL, ANYWHERE));
        assertEquals(64, this.garden.seen.size());
        assertEquals(64, this.reads.in(NOW));
    }

    @Test
    void aHundredAnimalsOnOneTickStayInsideTheAllowance() {
        int waiting = 100;
        for (long tick = NOW; tick < NOW + 10; tick++) {
            int ran = 0;
            for (int animal = 0; animal < waiting; animal++) {
                if (this.reads.hasRoom(tick, GrazeScan.MOST_READS)) {
                    this.look(TALL, randomColumns(), ANYWHERE);
                    ran++;
                }
            }
            waiting -= ran;
            assertTrue(this.reads.in(tick) <= 2_000, this.reads.in(tick) + " reads in a tick");
            assertTrue(ran >= 10, ran + " looks in a tick");
        }
        assertEquals(0, waiting, "the animals that never looked");
    }

    @Test
    void noBlockOutsideTheReachIsRead() {
        this.look(LOW, randomColumns(), ANYWHERE);
        assertEquals(16 * 3, this.garden.seen.size());
        this.lookBeside(FEET, LOW, ANYWHERE);
        this.garden.seen.forEach(
                place -> assertTrue(LOW.holds(place.getY()), "it read the block " + place));
    }

    @Test
    void aColumnThatEndsBelowTheReachIsNotRead() {
        GrazeScan scan = this.scan(GrazeScan.MOST_READS, ANYWHERE);
        assertNull(inColumns(scan, FERN_PLACES, LOW, randomColumns(), 62));
        assertEquals(List.of(), this.garden.seen);
    }

    @Test
    void theOneFernInSixteenColumnsIsFound() {
        long[] columns = row();
        BlockPos fern = FEET.offset(9, 0, 0);
        this.garden.plants.put(fern, Blocks.FERN);
        assertEquals(fern, this.look(LOW, columns, ANYWHERE));
    }

    @Test
    void aFailedPlantIsPassedOver() {
        BlockPos first = FEET.offset(3, 0, 0);
        BlockPos second = FEET.offset(5, 0, 0);
        this.garden.plants.put(first, Blocks.FERN);
        this.garden.plants.put(second, Blocks.FERN);
        FailedGoals failed = new FailedGoals();
        failed.addPlant(first, NOW);
        Predicate<BlockPos> places = place -> !failed.isFailedPlant(place, NOW);
        assertEquals(second, this.look(LOW, row(), places));
        assertEquals(second, this.lookBeside(FEET.offset(4, 0, 0), LOW, places));
    }

    /**
     * Glass stands on the first grass block and a plant on the second. In each column the look
     * reads the three heights of the band, and the block above each of the two once more.
     */
    @Test
    void aGrassBlockWithAnotherBlockOnItIsPassedOver() {
        BlockPos shut = FEET.offset(3, -1, 0);
        BlockPos open = FEET.offset(5, -1, 0);
        this.garden.plants.put(shut, Blocks.GRASS_BLOCK);
        this.garden.plants.put(shut.above(), Blocks.GLASS);
        this.garden.plants.put(open, Blocks.GRASS_BLOCK);
        this.garden.plants.put(open.above(), Blocks.SHORT_GRASS);
        assertEquals(open, this.grassIn(this.scan(GrazeScan.MOST_READS, ANYWHERE), row()));
        assertEquals(6 * 3 + 2, this.garden.seen.size());
        assertEquals(6 * 3 + 2, this.reads.in(NOW));
    }

    @Test
    void theBlockAboveAPlantIsNotReadBeyondTheLimit() {
        BlockPos grass = FEET.below();
        this.garden.plants.put(grass, Blocks.GRASS_BLOCK);
        assertNull(this.grassIn(this.scan(3, ANYWHERE), row()));
        assertEquals(3, this.garden.seen.size());
        assertEquals(grass, this.grassIn(this.scan(4, ANYWHERE), row()));
    }

    /** One look of an animal at {@link #FEET} for grass blocks. */
    private @Nullable BlockPos grassIn(GrazeScan scan, long[] columns) {
        BareDinosaur animal = BareDinosaur.make();
        animal.standAt(FEET.getX() + 0.5, FEET.getY(), FEET.getZ() + 0.5);
        return inColumns(
                scan,
                (place, state) ->
                        state.is(Blocks.GRASS_BLOCK) && scan.isOpenTo(animal, place, state),
                LOW,
                columns,
                HIGH_TOP);
    }

    @Test
    void theNearestPlantIsTheNextOne() {
        BlockPos near = FEET.offset(0, 0, 1);
        this.garden.plants.put(FEET.offset(-1, 0, -1), Blocks.FERN);
        this.garden.plants.put(near, Blocks.FERN);
        assertEquals(near, this.lookBeside(FEET, LOW, ANYWHERE));
    }

    /** A look has 40 ticks. The low plants of a Brachiosaurus count after five looks. */
    @Test
    void aWalkForNothingCountsAsOneToThreeLooks() {
        assertEquals(1, GrazeScan.looksInAWalk(0));
        assertEquals(1, GrazeScan.looksInAWalk(79));
        assertEquals(2, GrazeScan.looksInAWalk(80));
        assertEquals(3, GrazeScan.looksInAWalk(120));
        assertEquals(3, GrazeScan.looksInAWalk(10_000));
    }

    /** After a look for nothing, the plant at the feet comes before the one behind a fence. */
    @Test
    void theNearestColumnComesFirstAfterALookForNothing() {
        long[] columns = randomColumns();
        GrazeScan.sortNearestFirst(columns, FEET);
        long[] drawn = randomColumns();
        Arrays.sort(drawn);
        long[] sorted = columns.clone();
        Arrays.sort(sorted);
        assertArrayEquals(drawn, sorted, "the same columns");
        double last = 0;
        for (long column : columns) {
            BlockPos place =
                    new BlockPos(ColumnPos.getX(column), FEET.getY(), ColumnPos.getZ(column));
            double blocks = place.distSqr(FEET);
            assertTrue(blocks >= last, place + " comes after a column that is farther away");
            last = blocks;
        }
    }

    /** The grass block is under the feet, and the block at 1.5 above them is half in reach. */
    @Test
    void theReachStartsAtTheTopOfTheGround() {
        assertEquals(LOW, Band.of(food(0, 1.5), 64, 1));
        assertEquals(new Band(65, 74), Band.of(food(2, 11), 64, 1));
    }

    @Test
    void aHalfGrownAnimalReachesHalfAsHigh() {
        assertEquals(new Band(64, 69), Band.of(food(2, 11), 64, 0.5));
        assertEquals(new Band(63, 63), Band.of(food(0, 1.5), 64, 0));
    }

    private static PlantFood food(double from, double to) {
        return new PlantFood(BlockTags.LEAVES, 1, new InclusiveRange<>(from, to), 0);
    }

    private static long[] randomColumns() {
        return GrazeScan.randomColumns(FEET, RandomSource.create(5));
    }

    /** Sixteen columns side by side, from the one of the animal on. */
    private static long[] row() {
        long[] columns = new long[GrazeScan.COLUMNS];
        for (int i = 0; i < columns.length; i++) {
            columns[i] = ColumnPos.asLong(FEET.getX() + i, FEET.getZ());
        }
        return columns;
    }

    private @Nullable BlockPos look(Band band, long[] columns, Predicate<BlockPos> places) {
        GrazeScan scan = this.scan(GrazeScan.MOST_READS, places);
        return inColumns(scan, FERN_PLACES, band, columns, HIGH_TOP);
    }

    /** One look: the columns one after the other, up to the first plant. */
    private static @Nullable BlockPos inColumns(
            GrazeScan scan,
            BiPredicate<BlockPos, BlockState> plants,
            Band band,
            long[] columns,
            int top) {
        for (long column : columns) {
            BlockPos plant = scan.inColumn(plants, band, column, (x, z) -> top);
            if (plant != null) {
                return plant;
            }
        }
        return null;
    }

    private @Nullable BlockPos lookBeside(BlockPos eaten, Band band, Predicate<BlockPos> places) {
        return this.scan(GrazeScan.MOST_NEXT_READS, places).nextTo(FERNS, band, eaten, ANYWHERE);
    }

    private GrazeScan scan(int mostReads, Predicate<BlockPos> places) {
        return new GrazeScan(this.garden, this.reads, mostReads, places);
    }

    /** Air with some plants. It notes each block that is read. */
    private static final class Garden implements BlockGetter {
        private final Map<BlockPos, Block> plants = new HashMap<>();
        private final List<BlockPos> seen = new ArrayList<>();

        @Override
        public BlockState getBlockState(BlockPos pos) {
            BlockPos place = pos.immutable();
            this.seen.add(place);
            return this.plants.getOrDefault(place, Blocks.AIR).defaultBlockState();
        }

        @Override
        public @Nullable BlockEntity getBlockEntity(BlockPos pos) {
            return null;
        }

        @Override
        public FluidState getFluidState(BlockPos pos) {
            return this.getBlockState(pos).getFluidState();
        }

        @Override
        public int getHeight() {
            return 384;
        }

        @Override
        public int getMinY() {
            return -64;
        }
    }
}
