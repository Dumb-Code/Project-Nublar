package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Set;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.entity.dinosaur.BlockFilter;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.StuckLadder.Ground;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.StuckLadder.Run;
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

    /** As wide and as high as a Velociraptor. */
    private static final double HALF_WIDTH = 0.335;

    private static final double HEIGHT = 1.53;

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    /**
     * The widths of Velociraptor, Gallimimus, Dilophosaurus, Triceratops, Tyrannosaurus and
     * Brachiosaurus. Each follower walks in the lane beside the middle one, on a straight way and
     * in a bend of 45 degrees.
     */
    @Test
    void aFollowerOfEachWidthTriesToGetToItsSteeringPoint() {
        for (double width : new double[] {0.67, 0.8, 0.94, 1.45, 1.56, 2.37}) {
            double lane = HerdSpacing.personalSpace(width, width);
            for (double offset : new double[] {-lane, 0, lane}) {
                assertTriesAt(trail(0), 10, offset, "straight, width " + width);
            }
            assertTriesAt(trail(1), 10, 0, "in the bend, width " + width);
        }
    }

    /** Also in open ground, where it walks on slowly: it is no block that holds it back. */
    @Test
    void anAnimalWithAPartOfItsTurnLeftIsNotHeldByBlocks() {
        assertTrue(StuckLadder.waitsForItsTurn(TurnGate.Verdict.WALK_SLOWER));
        assertTrue(StuckLadder.waitsForItsTurn(TurnGate.Verdict.STEP_TURN));
        assertTrue(StuckLadder.waitsForItsTurn(TurnGate.Verdict.REVERSE));
        assertFalse(StuckLadder.waitsForItsTurn(TurnGate.Verdict.WALK));
    }

    @Test
    void aFollowerAtItsSteeringPointDoesNotTry() {
        assertFalse(StuckLadder.isSteeringOn(1.9, 0));
        assertTrue(StuckLadder.isSteeringOn(1.5, -1.5));
    }

    /** The follower stands in its lane at this arc of the trail. */
    private static void assertTriesAt(LeaderTrail trail, double arc, double lane, String where) {
        TravelOrder.Target here = TravelOrder.follow(trail, arc - 3, arc + 8, lane);
        TravelOrder.Target ahead = TravelOrder.follow(trail, arc, arc + 8, lane);
        assertTrue(
                StuckLadder.isSteeringOn(ahead.x() - here.x(), ahead.z() - here.z()),
                where + ", lane " + lane + ": " + here + " to " + ahead);
    }

    /** 12 blocks along x, then 12 more with this slope of z against x. */
    private static LeaderTrail trail(double slope) {
        LeaderTrail trail = new LeaderTrail();
        // A little more than a block: the trail takes no point that is nearer to the last one.
        double step = 1.01 / Math.sqrt(1 + slope * slope);
        double x = 0;
        double z = 0;
        for (int i = 0; i <= 24; i++) {
            trail.setRoom(trail.record(x, 64, z), 6F, 6F);
            x += i < 12 ? 1 : step;
            z += i < 12 ? 0 : step * slope;
        }
        return trail;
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
            Run run = StuckLadder.longestRun(ground, HERE, RandomSource.create(draw));
            assertEquals(5, run.steps());
            assertEquals(HERE.x, run.end().x, EXACT);
            assertEquals(HERE.z + 5, run.end().z, EXACT);
        }
    }

    @Test
    void aRunHasAtMostEightStepsAndFollowsTheGround() {
        Ground stairs =
                (from, x, z) -> z > HERE.z && Math.abs(x - HERE.x) < EXACT ? from.y + 1 : NO_GROUND;
        Run run = StuckLadder.longestRun(stairs, HERE, RandomSource.create(1));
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
        assertEquals(8, StuckLadder.longestRun(ground, HERE, RandomSource.create(1)).steps());
    }

    @Test
    void withNoWayAtAllTheRunHasNoStep() {
        Run run = StuckLadder.longestRun((from, x, z) -> NO_GROUND, HERE, RandomSource.create(1));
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
                    StuckLadder.longestRun((from, x, z) -> from.y, HERE, random)
                            .end()
                            .subtract(HERE);
            assertEquals(8, way.horizontalDistance(), EXACT, "a step is a block long");
            picks[(int) Math.round(Math.toDegrees(Math.atan2(way.z, way.x)) / 45 + 8) % 8]++;
        }
        for (int count : picks) {
            assertEquals(500, count, 120);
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
                            lanesWith(cactus), HERE, RandomSource.create(draw * 7919L));
            assertEquals(8, run.steps());
            ends.add(run.end().x);
        }
        assertEquals(Set.of(HERE.x - 8), ends);

        ends.clear();
        for (int draw = 0; draw < 200; draw++) {
            RandomSource random = RandomSource.create(draw * 7919L);
            ends.add(StuckLadder.longestRun(lanesWith(null), HERE, random).end().x);
        }
        assertEquals(Set.of(HERE.x - 8, HERE.x + 8), ends, "with no cactus both lanes are taken");
    }

    @Test
    void aStepGoesDownAtMostTwoBlocks() {
        AABB box = boxAt(3.5, 0, 0.5);
        BlockGetter air = EmptyBlockGetter.INSTANCE;
        assertTrue(StuckLadder.isStepSafe(air, box, 2, BlockFilter.VANILLA));
        assertFalse(StuckLadder.isStepSafe(air, box, 2.5, BlockFilter.VANILLA));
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
            AABB last = boxAt(end.x, 0, end.z);
            assertTrue(StuckLadder.isStepSafe(blocks, last, 0, BlockFilter.VANILLA), "its end");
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
                                        blocks, boxAt(x, from.y, z), from.y, BlockFilter.VANILLA)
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
