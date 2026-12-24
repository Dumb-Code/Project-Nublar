package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.Map;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.BodySpine;
import net.dumbcode.projectnublar.api.dinosaur.BodySpine.TrunkBox;
import net.dumbcode.projectnublar.entity.dinosaur.BlockFilter;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * An adult Triceratops needs 4.0 blocks for a full turn. Yaw 0 looks to higher z, 90 to lower x and
 * -90 to higher x.
 */
class TurnRoomTest {
    private static final BodySpine TRICERATOPS =
            new BodySpine(
                    3.46,
                    2.00,
                    1.35,
                    3.88,
                    0.725,
                    new TrunkBox(1.17, 1.67, 0.90, 2.81),
                    new TrunkBox(-0.51, 1.67, 0.90, 2.81));

    private static final BodySpine GALLIMIMUS =
            new BodySpine(
                    2.20,
                    1.23,
                    0.40,
                    2.95,
                    0.40,
                    new TrunkBox(0.82, 0.81, 1.32, 2.39),
                    new TrunkBox(0.01, 0.81, 1.32, 2.39));

    private static final Vec3 FEET = new Vec3(0.5, 0, 0.5);

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @Test
    void aFreeRoomHasRoom() {
        Blocks3d blocks = new Blocks3d();
        assertTrue(hasRoom(blocks, TRICERATOPS, 1, FEET, 180));
        // Its own ground does not count.
        blocks.fill(-4, -1, -4, 4, -1, 4, Blocks.STONE);
        assertTrue(hasRoom(blocks, TRICERATOPS, 1, FEET, 180));
    }

    /** The post stands 1.5 blocks to the side. The body beside it is free before the turn. */
    @Test
    void aPostInsideTheSweepHasNone() {
        Blocks3d blocks = new Blocks3d();
        blocks.fill(2, 0, 0, 2, 3, 0, Blocks.STONE);
        assertFalse(hasRoom(blocks, TRICERATOPS, 1, FEET, -90));
        assertFalse(hasRoom(blocks, TRICERATOPS, 1, FEET, -179));
        assertTrue(hasRoom(blocks, TRICERATOPS, 1, FEET, 90), "the turn goes the other way");
        assertTrue(hasRoom(blocks, TRICERATOPS, 1, FEET, -10), "the turn ends before the post");
    }

    /**
     * The front of its trunk is in the wall. The rear box is free, and it stays 0.015 blocks from
     * the wall at the end of the quarter turn.
     */
    @Test
    void aBoxThatIsBlockedNowDoesNotCount() {
        Blocks3d blocks = new Blocks3d();
        blocks.fill(-5, 0, 1, 5, 3, 1, Blocks.STONE);
        Vec3 atWall = new Vec3(0.5, 0, 0.2);
        assertTrue(hasRoom(blocks, TRICERATOPS, 1, atWall, 90));
        assertFalse(
                hasRoom(blocks, TRICERATOPS, 1, atWall, 180),
                "the rear box is free now: it counts");
    }

    /**
     * A Brachiosaurus in a lane 3 wide has 0.12 blocks on each side of its trunk. With its yaw 9
     * degrees aside its chest touches one wall and its hips the other.
     */
    @Test
    void withBothBoxesInAWallThereIsNoRoom() {
        BodySpine brachiosaurus =
                new BodySpine(
                        3.0,
                        3.0,
                        2.5,
                        3.0,
                        1.2,
                        new TrunkBox(1.69, 2.77, 1.72, 5.74),
                        new TrunkBox(-1.09, 2.77, 1.72, 5.74));
        Vec3 middle = new Vec3(1.5, 0, 0.5);
        for (float yaw : new float[] {0, 9, -9}) {
            assertFalse(
                    TurnRoom.hasRoom(
                            tallLane(), BlockFilter.VANILLA, brachiosaurus, 1, middle, yaw, 180),
                    "yaw " + yaw);
        }
    }

    @Test
    void aHalfSizeAnimalTurnsInHalfTheWidth() {
        Blocks3d threeWide = lane(3);
        Vec3 middleOfThree = new Vec3(1.5, 0, 0.5);
        assertFalse(hasRoom(threeWide, TRICERATOPS, 1, middleOfThree, 180));
        assertTrue(hasRoom(threeWide, TRICERATOPS, 0.5, middleOfThree, 180));
        assertTrue(hasRoom(lane(5), TRICERATOPS, 1, new Vec3(2.5, 0, 0.5), 180));
        // Its clear width is 4.01, and a path walks it to the edge between two blocks.
        assertTrue(hasRoom(lane(4), TRICERATOPS, 1, new Vec3(2, 0, 0.5), 180));
        assertTrue(hasRoom(lane(2), TRICERATOPS, 0.5, new Vec3(1, 0, 0.5), 180));
    }

    /** The trunk of a Gallimimus begins 1.32 blocks up, and a fence is 1.5 blocks high. */
    @Test
    void aFenceReachesIntoTheTrunkFromTheRowBelowIt() {
        Blocks3d blocks = new Blocks3d();
        blocks.fill(1, 0, 0, 1, 0, 0, Blocks.STONE);
        assertTrue(hasRoom(blocks, GALLIMIMUS, 1, FEET, -90), "the trunk is above the block");
        blocks.fill(1, 0, 0, 1, 0, 0, Blocks.OAK_FENCE);
        assertFalse(hasRoom(blocks, GALLIMIMUS, 1, FEET, -90));
    }

    @Test
    void aBlockThatTheAnimalPassesIsNoObstacle() {
        BlockFilter passesAll = state -> BlockFilter.Pass.PASS;
        assertTrue(
                TurnRoom.hasRoom(
                        lane(3), passesAll, TRICERATOPS, 1, new Vec3(1.5, 0, 0.5), 0, 180));
    }

    private static boolean hasRoom(
            Blocks3d blocks, BodySpine spine, double ratio, Vec3 feet, float wanted) {
        return TurnRoom.hasRoom(blocks, BlockFilter.VANILLA, spine, ratio, feet, 0, wanted);
    }

    /** A lane along z whose free columns are x = 0 to {@code width} - 1. */
    private static Blocks3d lane(int width) {
        Blocks3d blocks = new Blocks3d();
        blocks.fill(-1, 0, -6, -1, 3, 6, Blocks.STONE);
        blocks.fill(width, 0, -6, width, 3, 6, Blocks.STONE);
        return blocks;
    }

    /** A lane 3 wide between walls as high as the trunk of a Brachiosaurus. */
    private static Blocks3d tallLane() {
        Blocks3d blocks = new Blocks3d();
        blocks.fill(-1, 0, -6, -1, 6, 6, Blocks.STONE);
        blocks.fill(3, 0, -6, 3, 6, 6, Blocks.STONE);
        return blocks;
    }

    /** Blocks by their place; all others are air. */
    private static final class Blocks3d implements BlockGetter {
        private final Map<BlockPos, BlockState> states = new HashMap<>();

        void fill(int x1, int y1, int z1, int x2, int y2, int z2, Block block) {
            for (BlockPos pos : BlockPos.betweenClosed(x1, y1, z1, x2, y2, z2)) {
                this.states.put(pos.immutable(), block.defaultBlockState());
            }
        }

        @Override
        public @Nullable BlockEntity getBlockEntity(BlockPos pos) {
            return null;
        }

        @Override
        public BlockState getBlockState(BlockPos pos) {
            return this.states.getOrDefault(pos, Blocks.AIR.defaultBlockState());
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
