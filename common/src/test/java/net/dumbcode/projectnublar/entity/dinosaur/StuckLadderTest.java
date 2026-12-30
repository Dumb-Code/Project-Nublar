package net.dumbcode.projectnublar.entity.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Set;
import java.util.function.Predicate;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.entity.dinosaur.StuckLadder.Ground;
import net.dumbcode.projectnublar.entity.dinosaur.StuckLadder.Run;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The free way that a stuck animal takes: the longest of the 8 directions. */
class StuckLadderTest {
    private static final double EXACT = 1.0E-9;
    private static final double NO_GROUND = Double.NaN;
    private static final Vec3 HERE = new Vec3(0.5, 0, 0.5);

    /** A body with room to turn into each direction. */
    private static final Predicate<Vec3> ANYWHERE = end -> true;

    /** As wide and as high as a Velociraptor. */
    private static final double HALF_WIDTH = 0.335;

    private static final double HEIGHT = 1.53;

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    /** 3 steps east, 5 south and 4 to the north-west. */
    @Test
    void theLongestRunWins() {
        Ground ground =
                (from, x, z) -> {
                    double east = x - HERE.x;
                    double south = z - HERE.z;
                    boolean isEast = Math.abs(south) < EXACT && east > 0 && east < 3.5;
                    boolean isSouth = Math.abs(east) < EXACT && south > 0 && south < 5.5;
                    boolean isNorthWest =
                            Math.abs(east - south) < EXACT
                                    && east < 0
                                    && Math.hypot(east, south) < 4.5;
                    return isEast || isSouth || isNorthWest ? from.y : NO_GROUND;
                };
        for (int draw = 0; draw < 20; draw++) {
            Run run = StuckLadder.longestRun(ground, ANYWHERE, HERE, RandomSource.create(draw));
            assertEquals(5, run.steps());
            assertEquals(HERE.x, run.end().x, EXACT);
            assertEquals(HERE.z + 5, run.end().z, EXACT);
        }
    }

    @Test
    void aRunHasAtMostEightStepsAndFollowsTheGround() {
        Ground stairs =
                (from, x, z) -> z > HERE.z && Math.abs(x - HERE.x) < EXACT ? from.y + 1 : NO_GROUND;
        Run run = StuckLadder.longestRun(stairs, ANYWHERE, HERE, RandomSource.create(1));
        assertEquals(8, run.steps());
        assertEquals(8, run.end().y, EXACT);
    }

    /** So a step can be tested for what lies between its two places. */
    @Test
    void eachStepBeginsWhereTheLastOneEnded() {
        Ground ground =
                (from, x, z) ->
                        Math.abs(Math.hypot(x - from.x, z - from.z) - 1) < EXACT
                                ? from.y
                                : NO_GROUND;
        Run run = StuckLadder.longestRun(ground, ANYWHERE, HERE, RandomSource.create(1));
        assertEquals(8, run.steps());
    }

    @Test
    void withNoWayAtAllTheRunHasNoStep() {
        RandomSource random = RandomSource.create(1);
        Run run = StuckLadder.longestRun((from, x, z) -> NO_GROUND, ANYWHERE, HERE, random);
        assertEquals(0, run.steps());
        assertEquals(HERE, run.end());
    }

    /** All 8 directions are free: each one comes up, about as often as the others. */
    @Test
    void equalRunsArePickedAtRandom() {
        RandomSource random = RandomSource.create(20261224);
        int[] picks = new int[8];
        for (int draw = 0; draw < 4000; draw++) {
            Vec3 way =
                    StuckLadder.longestRun((from, x, z) -> from.y, ANYWHERE, HERE, random)
                            .end()
                            .subtract(HERE);
            assertEquals(8, way.horizontalDistance(), EXACT, "a step is a block long");
            picks[(int) Math.round(Math.toDegrees(Math.atan2(way.z, way.x)) / 45 + 8) % 8]++;
        }
        for (int count : picks) {
            assertEquals(500, count, 120);
        }
    }

    /** All 8 directions are free, and the body goes only to an end in the east. */
    @Test
    void aRunToWhichTheBodyCannotDriveIsNotPicked() {
        Predicate<Vec3> isEast = end -> end.x > HERE.x + 7;
        for (int draw = 0; draw < 20; draw++) {
            RandomSource random = RandomSource.create(draw);
            Run run = StuckLadder.longestRun((from, x, z) -> from.y, isEast, HERE, random);
            assertEquals(HERE.add(8, 0, 0), run.end());
        }
        RandomSource random = RandomSource.create(1);
        Predicate<Vec3> nowhere = end -> false;
        assertEquals(
                0, StuckLadder.longestRun((from, x, z) -> from.y, nowhere, HERE, random).steps());
    }

    /** A hole of a block, then with one side open for a step, and then for two. */
    @Test
    void twoFreeStepsToOneSideAreAWayOut() {
        for (int steps = 0; steps <= 2; steps++) {
            double reach = steps + 0.5;
            Ground ground =
                    (from, x, z) ->
                            Math.abs(x - HERE.x) < EXACT && z < HERE.z && HERE.z - z < reach
                                    ? from.y
                                    : NO_GROUND;
            assertEquals(steps == 2, StuckLadder.hasWayOut(ground, HERE), steps + " steps");
        }
    }

    /** Two lanes of 8 blocks: a cactus stands on the fifth block of the eastern one. */
    @Test
    void aRunOverCactusIsNeverPicked() {
        BlockPos cactus = new BlockPos(5, 0, 0);
        Set<Double> ends = new HashSet<>();
        for (int draw = 0; draw < 200; draw++) {
            Run run =
                    StuckLadder.longestRun(
                            lanesWith(cactus), ANYWHERE, HERE, RandomSource.create(draw * 7919L));
            assertEquals(8, run.steps());
            ends.add(run.end().x);
        }
        assertEquals(Set.of(HERE.x - 8), ends);

        ends.clear();
        for (int draw = 0; draw < 200; draw++) {
            RandomSource random = RandomSource.create(draw * 7919L);
            ends.add(StuckLadder.longestRun(lanesWith(null), ANYWHERE, HERE, random).end().x);
        }
        assertEquals(Set.of(HERE.x - 8, HERE.x + 8), ends, "with no cactus both lanes are taken");
    }

    @Test
    void aStepGoesDownAtMostTwoBlocks() {
        AABB box = boxAt(3.5, 0, 0.5);
        BlockGetter air = EmptyBlockGetter.INSTANCE;
        AABB before = boxAt(2.5, 0, 0.5);
        assertTrue(StuckLadder.isStepSafe(air, before, box, 2, BlockFilter.VANILLA));
        assertFalse(StuckLadder.isStepSafe(air, before, box, 2.5, BlockFilter.VANILLA));
    }

    /**
     * The body stands beside a corner of the block with the cactus and goes on past that corner on
     * a slant. It touches the block at neither end of the step. The same in the four directions.
     */
    @Test
    void aSlantedStepDoesNotCutTheCornerOfABlockWithACactus() {
        double slant = Math.sqrt(0.5);
        Vec3 from = new Vec3(0, 0, 0.25);
        Vec3 to = from.add(slant, 0, slant);
        Vec3 cactus = new Vec3(1, 0, 0);
        for (int turn = 0; turn < 4; turn++) {
            BlockGetter blocks = new OneCactus(BlockPos.containing(HERE.add(cactus)));
            Vec3 start = HERE.add(from);
            Vec3 end = HERE.add(to);
            AABB first = boxAt(start.x, 0, start.z);
            AABB last = boxAt(end.x, 0, end.z);
            assertTrue(
                    StuckLadder.isStepSafe(blocks, first, last, 0, BlockFilter.VANILLA), "its end");
            assertTrue(StuckLadder.cutsHazard(blocks, raptor(), start, end), "turn " + turn);
            assertFalse(StuckLadder.cutsHazard(EmptyBlockGetter.INSTANCE, raptor(), start, end));
            // The next step leads away from the cactus.
            Vec3 next = end.add(end).subtract(start);
            assertFalse(StuckLadder.cutsHazard(blocks, raptor(), end, next));
            from = turned(from);
            to = turned(to);
            cactus = turned(cactus);
        }
        BlockGetter blocks = new OneCactus(BlockPos.ZERO);
        assertFalse(
                StuckLadder.cutsHazard(blocks, raptor(), HERE, HERE.add(slant, 0, slant)),
                "it stands in the cactus and leaves it");
    }

    /** A quarter turn round the middle. */
    private static Vec3 turned(Vec3 way) {
        return new Vec3(-way.z, 0, way.x);
    }

    private static SnapRung.Body raptor() {
        return new SnapRung.Body(
                2 * HALF_WIDTH, HEIGHT, BlockFilter.VANILLA, box -> true, (level, pos) -> false);
    }

    private static Ground lanesWith(@Nullable BlockPos cactus) {
        BlockGetter blocks = new OneCactus(cactus);
        return (from, x, z) ->
                Math.abs(z - HERE.z) < EXACT
                                && StuckLadder.isStepSafe(
                                        blocks,
                                        boxAt(from.x, from.y, from.z),
                                        boxAt(x, from.y, z),
                                        from.y,
                                        BlockFilter.VANILLA)
                        ? from.y
                        : NO_GROUND;
    }

    private static AABB boxAt(double x, double feetY, double z) {
        return new AABB(
                x - HALF_WIDTH,
                feetY,
                z - HALF_WIDTH,
                x + HALF_WIDTH,
                feetY + HEIGHT,
                z + HALF_WIDTH);
    }

    /**
     * Air with at most one cactus in it.
     *
     * @param cactus its place, or null for none
     */
    private record OneCactus(@Nullable BlockPos cactus) implements BlockGetter {
        @Override
        public @Nullable BlockEntity getBlockEntity(BlockPos pos) {
            return null;
        }

        @Override
        public BlockState getBlockState(BlockPos pos) {
            return (pos.equals(this.cactus) ? Blocks.CACTUS : Blocks.AIR).defaultBlockState();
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
