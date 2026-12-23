package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.ClimbOut.Kick;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.CollisionGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * The kick out of the water on a small world of blocks. The highest water block ends at 64, the
 * pond floor is at 50, and the bank begins at x = 10. The body has the box of an adult
 * Tyrannosaurus and goes toward higher x.
 */
class ClimbOutTest {
    private static final double EXACT = 1.0E-6;
    private static final double WATER_TOP = 64;
    private static final double STEP = 1;
    private static final int BANK_X = 10;
    private static final double WIDTH = 1.56;
    private static final double HEIGHT = 4;
    private static final Vec3 EAST = new Vec3(1, 0, 0);
    private static final Predicate<BlockState> NEVER = state -> false;

    /** The feet of an adult Tyrannosaurus at its waterline: 3.08 under the surface at 63.889. */
    private static final double FLOATING = 63 + 8.0 / 9.0 - 3.08;

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    /** The lift is 4.191. It is longer than 3.5, so it is seven equal ticks. */
    @Test
    void aBankAtSixtyFiveIsReachedFromTheFloatingFeet() {
        Blocky world = bank(65);
        Kick kick = plan(world, FLOATING, STEP, 0.1);
        assertNotNull(kick);
        assertEquals(65, kick.ledgeY(), EXACT);
        assertEquals(7, kick.liftTicks());
        assertEquals(1, kick.crossingTicks());

        List<Vec3> motions = climb(world, kick, box(FLOATING, 0.1));
        assertEquals(8, motions.size());
        for (int tick = 0; tick < 7; tick++) {
            assertMotion(0, (65 - FLOATING) / 7, motions.get(tick));
        }
        assertMotion(0.2, 0, motions.get(7));
    }

    @Test
    void aBankAtSixtyFiveAndAHalfGivesNoKick() {
        Blocky world = bank(65);
        world.fillBank(65, Blocks.STONE_SLAB);
        for (double gap : new double[] {0, 0.3, 0.5}) {
            assertNull(plan(world, FLOATING, STEP, gap), "a gap of " + gap);
        }
    }

    @Test
    void aBankAtSixtyFourAndAHalfIsReachedAndTheFeetEndThere() {
        Blocky world = bank(64);
        world.fillBank(64, Blocks.STONE_SLAB);
        Kick kick = plan(world, FLOATING, STEP, 0.1);
        assertNotNull(kick);
        assertEquals(64.5, kick.ledgeY(), EXACT);
        assertEquals(7, kick.liftTicks());

        AABB box = box(FLOATING, 0.1);
        for (Vec3 motion : climb(world, kick, box)) {
            box = box.move(motion);
        }
        assertEquals(64.5, box.minY, EXACT);
        assertTrue(ClimbOut.standsOnGround(world, null, box, NEVER));
    }

    /** The body is 4 high, so its head is at 69 when its feet are at 65. */
    @Test
    void noHeadroomOverTheLedgeGivesNoKick() {
        Blocky world = bank(65);
        world.fillBank(69, Blocks.STONE);
        assertNotNull(plan(world, FLOATING, STEP, 0.1));
        world.fillBank(68, Blocks.STONE);
        assertNull(plan(world, FLOATING, STEP, 0.1));
    }

    /**
     * The block lies over the last 0.1 blocks of the body, at x 7.9 to 8. The body leaves it with
     * the first tick to the side, so only the way up is not free.
     */
    @Test
    void aBlockInTheWayUpGivesNoKick() {
        Blocky world = bank(65);
        assertNotNull(plan(world, FLOATING, STEP, 0.54));
        world.set(7, 67, 0, Blocks.STONE);
        assertNull(plan(world, FLOATING, STEP, 0.54));
    }

    /** The lift is 3.111: six ticks of 0.5 and one of 0.111. */
    @Test
    void aShortLiftRisesHalfABlockInATick() {
        double feet = 65 - 3 - 1.0 / 9.0;
        Kick kick = plan(bank(65), feet, STEP, 0.1);
        assertNotNull(kick);
        assertEquals(7, kick.liftTicks());

        List<Vec3> motions = climb(bank(65), kick, box(feet, 0.1));
        for (int tick = 0; tick < 6; tick++) {
            assertMotion(0, 0.5, motions.get(tick));
        }
        assertMotion(0, 1.0 / 9.0, motions.get(6));
    }

    /**
     * The longest lift still leaves three ticks to cross. At exactly 0.4 blocks the box only
     * touches the bank after two ticks, so it needs a third one.
     */
    @Test
    void theLongestLiftTakesSevenTicksAndLeavesThreeToCross() {
        double feet = 65 - ClimbOut.MAX_LIFT;
        Kick kick = plan(bank(65), feet, STEP, 0.4);
        assertNotNull(kick);
        assertEquals(7, kick.liftTicks());
        assertEquals(3, kick.crossingTicks());
        assertEquals(ClimbOut.MAX_TICKS, climb(bank(65), kick, box(feet, 0.4)).size());
    }

    /**
     * Seven equal ticks add up to a height a rounding error off, and the body would hit the edge.
     */
    @Test
    void theFeetEndExactlyAtTheLedge() {
        for (double lift = 3.5; lift < ClimbOut.MAX_LIFT; lift += 0.01) {
            double feet = 65 - lift;
            ClimbOut climb = new ClimbOut(plan(bank(65), feet, STEP, 0.1));
            for (int tick = 0; tick < 7; tick++) {
                feet += climb.nextMotion(feet).y;
            }
            assertEquals(65, feet, 0, "a lift of " + lift);
        }
    }

    @Test
    void aLiftOfFivePointThreeBlocksGivesNoKick() {
        assertNull(plan(bank(65), 59.7, STEP, 0.1));
    }

    /** The feet are at 62.5: from 60.809 the lift would be 5.691, which is too high. */
    @Test
    void withAStepOfTwoAndAHalfABankAtSixtySixAndAHalfIsReached() {
        Blocky world = bank(66);
        world.fillBank(66, Blocks.STONE_SLAB);
        Kick kick = plan(world, 62.5, 2.5, 0.1);
        assertNotNull(kick);
        assertEquals(66.5, kick.ledgeY(), EXACT);
        assertEquals(7, kick.liftTicks());
        assertNull(plan(world, FLOATING, 2.5, 0.1));
        assertNull(plan(world, 62.5, STEP, 0.1));
    }

    @Test
    void aBankTooFarAwayGivesNoKick() {
        Kick kick = plan(bank(65), FLOATING, STEP, 0.5);
        assertNotNull(kick);
        assertEquals(3, kick.crossingTicks());
        // Also with a lift of only 4 ticks.
        assertNotNull(plan(bank(65), 63, STEP, 0.5));
        assertNull(plan(bank(65), 63, STEP, 0.7));
    }

    /** Shelves 1 and 2 blocks deep: the lifts are 2.191 and 1.191, in ticks of 0.5. */
    @Test
    void aShelfUnderWaterIsReachedAndTheFeetEndThere() {
        assertGetsOntoShelf(63, 5);
        assertGetsOntoShelf(62, 3);
    }

    private static void assertGetsOntoShelf(int top, int liftTicks) {
        Blocky world = bank(top);
        Kick kick = plan(world, FLOATING, STEP, 0.1);
        assertNotNull(kick);
        assertEquals(top, kick.ledgeY(), EXACT);
        assertEquals(liftTicks, kick.liftTicks());

        AABB box = box(FLOATING, 0.1);
        for (Vec3 motion : climb(world, kick, box)) {
            box = box.move(motion);
        }
        assertEquals(top, box.minY, EXACT);
        assertTrue(ClimbOut.standsOnGround(world, null, box, NEVER));
    }

    /** On the shelf at 63 the head is at 67. One step over the water it would be at 69. */
    @Test
    void aShelfUnderALowBridgeHasRoomOnlyAtItsOwnHeight() {
        Blocky world = bank(63);
        world.fillBank(67, Blocks.STONE);
        assertNull(plan(world, FLOATING, STEP, 0.1));
        Kick kick = plan(world, FLOATING, 63 - WATER_TOP, 0.1);
        assertNotNull(kick);
        assertEquals(63, kick.ledgeY(), EXACT);
        world.fillBank(66, Blocks.STONE);
        assertNull(plan(world, FLOATING, 63 - WATER_TOP, 0.1));
    }

    /** The floor of the pond is under the feet, or just at them: it is no ledge. */
    @Test
    void thePondFloorIsNoLedge() {
        Blocky world = new Blocky();
        world.fill(0, 61, 20, 61, Blocks.STONE);
        assertNull(plan(world, 62, STEP, 0.1));
        assertNull(plan(world, 62.5, STEP, 0.1));
    }

    /** A kick that something holds up ends after 10 ticks. */
    @Test
    void aKickThatDoesNotArriveEndsAfterTenTicks() {
        Kick kick = plan(bank(65), FLOATING, STEP, 0.1);
        ClimbOut climb = new ClimbOut(kick);
        for (int tick = 1; tick <= 10; tick++) {
            assertNotNull(climb.nextMotion(FLOATING), "tick " + tick);
        }
        assertNull(climb.nextMotion(FLOATING));
    }

    @Test
    void theReachIsSixTenthsFromTheSideOfTheBox() {
        BlockPos ledge = new BlockPos(BANK_X, 65, 0);
        Vec3 east = new Vec3(1, 0, 0);
        assertTrue(ClimbOut.isInReach(box(FLOATING, 0), ledge, east));
        assertTrue(ClimbOut.isInReach(box(FLOATING, 0.59), ledge, east));
        assertFalse(ClimbOut.isInReach(box(FLOATING, 0.61), ledge, east));
        // 0.5 on each of the two axes is 0.707.
        Vec3 southEast = new Vec3(1, 0, 1).normalize();
        assertFalse(ClimbOut.isInReach(box(FLOATING, 0.5), ledge.offset(0, 0, 2), southEast));
    }

    @Test
    void aKickAtAnAngleReachesLessFar() {
        BlockPos ledge = new BlockPos(BANK_X, 65, 0);
        Vec3 southEast = new Vec3(1, 0, 1).normalize();
        // Its 0.6 blocks take it 0.424 to the east.
        assertTrue(ClimbOut.isInReach(box(FLOATING, 0.42), ledge, southEast));
        assertFalse(ClimbOut.isInReach(box(FLOATING, 0.43), ledge, southEast));
    }

    /** Runs a kick to its end, as the travel step does, and returns its motions. */
    private static List<Vec3> climb(Blocky world, Kick kick, AABB start) {
        ClimbOut climb = new ClimbOut(kick);
        List<Vec3> motions = new ArrayList<>();
        AABB box = start;
        boolean isLevel = false;
        while (!isLevel || !ClimbOut.standsOnGround(world, null, box, NEVER)) {
            Vec3 motion = climb.nextMotion(box.minY);
            assertNotNull(motion, "it stands nowhere after " + motions);
            box = box.move(motion);
            assertTrue(world.noCollision(box.deflate(EXACT)), "it is in a block at " + box);
            motions.add(motion);
            isLevel = motion.y == 0;
        }
        return motions;
    }

    private static @Nullable Kick plan(Blocky world, double feet, double step, double gap) {
        return ClimbOut.plan(world, null, box(feet, gap), WATER_TOP + step, EAST, NEVER);
    }

    /** The body with its front so far before the bank. */
    private static AABB box(double feet, double gap) {
        double front = BANK_X - gap;
        return new AABB(front - WIDTH, feet, 0, front, feet + HEIGHT, WIDTH);
    }

    private static void assertMotion(double x, double y, Vec3 motion) {
        assertEquals(x, motion.x, EXACT);
        assertEquals(y, motion.y, EXACT);
        assertEquals(0, motion.z, EXACT);
    }

    /** A bank whose blocks end at a height. */
    private static Blocky bank(int top) {
        Blocky world = new Blocky();
        world.fill(0, 49, 20, 49, Blocks.STONE);
        world.fill(BANK_X, 50, 20, top - 1, Blocks.STONE);
        return world;
    }

    /** A world of blocks with no water: a kick reads only what is solid. */
    private static final class Blocky implements CollisionGetter {
        private final Map<BlockPos, BlockState> states = new HashMap<>();

        private void set(int x, int y, int z, Block block) {
            this.states.put(new BlockPos(x, y, z), block.defaultBlockState());
        }

        private void fill(int firstX, int firstY, int lastX, int lastY, Block block) {
            for (BlockPos pos : BlockPos.betweenClosed(firstX, firstY, -3, lastX, lastY, 3)) {
                this.set(pos.getX(), pos.getY(), pos.getZ(), block);
            }
        }

        /** One layer over the bank. */
        private void fillBank(int y, Block block) {
            this.fill(BANK_X, y, 20, y, block);
        }

        @Override
        public BlockState getBlockState(BlockPos pos) {
            return this.states.getOrDefault(pos.immutable(), Blocks.AIR.defaultBlockState());
        }

        @Override
        public FluidState getFluidState(BlockPos pos) {
            return this.getBlockState(pos).getFluidState();
        }

        @Override
        public @Nullable BlockEntity getBlockEntity(BlockPos pos) {
            return null;
        }

        @Override
        public WorldBorder getWorldBorder() {
            return new WorldBorder();
        }

        @Override
        public BlockGetter getChunkForCollisions(int chunkX, int chunkZ) {
            return this;
        }

        @Override
        public List<VoxelShape> getEntityCollisions(@Nullable Entity source, AABB testArea) {
            return List.of();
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
