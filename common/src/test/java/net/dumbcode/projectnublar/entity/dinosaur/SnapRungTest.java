package net.dumbcode.projectnublar.entity.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.dumbcode.projectnublar.TestBootstrap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.CollisionGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Where the last rung sets a stuck animal down. The floor is a layer of stone with its top at 0,
 * and the reach is 1.5 blocks.
 */
class SnapRungTest {
    private static final double REACH = 1.5;

    /** As wide and as high as a Velociraptor. */
    private static final double WIDTH = 0.67;

    private static final double HEIGHT = 1.53;

    /**
     * It stands at a fence in column 1: the fence is 0.25 blocks thick, and the body touches it
     * from the west. The middle of the next column behind the fence is 1.46 blocks away.
     */
    private static final Vec3 AT_FENCE = new Vec3(1.04, 0, 0.5);

    /** The way that it looks. */
    private static final Vec3 EAST = new Vec3(1, 0, 0);

    private Blocky world;

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @BeforeEach
    void makeFloor() {
        this.world = new Blocky();
        this.world.fill(-5, -1, -5, 5, -1, 5, Blocks.STONE.defaultBlockState());
    }

    /** It stands in the middle of a full column, a little nearer to each side in turn. */
    @Test
    void ofAboutEquallyNearSpotsTheOneAheadComesFirst() {
        this.world.fill(0, 0, 0, 0, 0, 0, Blocks.STONE.defaultBlockState());
        this.world.fill(0, 1, 0, 0, 1, 0, Blocks.STONE.defaultBlockState());
        for (Vec3 heading : List.of(EAST, EAST.reverse(), new Vec3(0, 0, 1), new Vec3(0, 0, -1))) {
            for (Vec3 aside : List.of(EAST, EAST.reverse(), new Vec3(0, 0, 1))) {
                Vec3 feet = new Vec3(0.5, 0, 0.5).add(aside.scale(0.05));
                Vec3 spot = SnapRung.find(this.world, this.body(), feet, heading, REACH);
                assertSpot(0.5 + heading.x, 0, 0.5 + heading.z, spot);
            }
        }
    }

    /** Its own column is full, and the free ones beside it are 0.6, 0.9, 1.1 and 1.4 away. */
    @Test
    void theNearestTopThatFitsWins() {
        Vec3 feet = new Vec3(0.9, 0, 0.6);
        this.world.fill(0, 0, 0, 0, 2, 0, Blocks.STONE.defaultBlockState());
        assertSpot(1.5, 0, 0.5, this.find(feet));

        this.world.fill(1, 0, 0, 1, 2, 0, Blocks.STONE.defaultBlockState());
        assertSpot(0.5, 0, 1.5, this.find(new Vec3(0.6, 0, 0.9)));
    }

    /** The top of a slab in its own column is nearer than the floor of the next one. */
    @Test
    void aBodyOverTheEdgeOfASlabGetsTheMiddleOfItsTop() {
        this.world.put(0, 0, 0, Blocks.SMOOTH_STONE_SLAB.defaultBlockState());
        assertSpot(0.5, 0.5, 0.5, this.find(new Vec3(0.95, 0, 0.5)));
    }

    /** The slab is under a block with a gap of 1: the body is higher than that. */
    @Test
    void aTopWithTooLittleRoomOverItIsNotTaken() {
        this.world.put(0, 0, 0, Blocks.SMOOTH_STONE_SLAB.defaultBlockState());
        this.world.put(0, 1, 0, Blocks.SMOOTH_STONE_SLAB.defaultBlockState());
        assertSpot(1.5, 0, 0.5, this.find(new Vec3(1.2, 0, 0.5)));
    }

    @Test
    void aTopFartherUpThanTheReachIsNotTaken() {
        this.closeRing();
        this.world.put(1, 1, 0, Blocks.SMOOTH_STONE_SLAB.defaultBlockState());
        this.world.put(1, 2, 0, Blocks.AIR.defaultBlockState());
        assertSpot(1.5, 1.5, 0.5, this.find(new Vec3(0.5, 0, 0.5)));

        this.world.put(1, 1, 0, Blocks.STONE.defaultBlockState());
        assertNull(this.find(new Vec3(0.5, 0, 0.5)));
    }

    /** The place behind the fence is free and in reach, and without the fence it is taken. */
    @Test
    void aSpotBehindAFenceIsRefused() {
        this.fillInside();
        this.placeFence(Blocks.OAK_FENCE.defaultBlockState());
        assertNull(this.find(AT_FENCE));

        this.world.fill(1, 0, -5, 1, 1, 5, Blocks.AIR.defaultBlockState());
        assertNotNull(this.find(AT_FENCE), "without the fence");
    }

    /** The ground behind the fence is as high as its top, so a step up would clear it. */
    @Test
    void aHighSpotBehindAFenceIsRefusedToo() {
        this.fillInside();
        this.world.fill(1, 0, -5, 1, 0, 5, Blocks.OAK_FENCE.defaultBlockState());
        this.world.fill(2, 0, -5, 2, 0, 5, Blocks.STONE.defaultBlockState());
        this.world.fill(2, 1, -5, 2, 1, 5, Blocks.SMOOTH_STONE_SLAB.defaultBlockState());
        assertNull(this.find(AT_FENCE));
    }

    /** The shape is a plate high up in its block, as a wire is: a small body fits under it. */
    @Test
    void aSmallBodyIsNotSetOutUnderAThinFence() {
        this.fillInside();
        this.world.fill(1, 0, -5, 1, 0, 5, topTrapdoor());
        Vec3 feet = new Vec3(1.1, 0, 0.5);
        assertNull(SnapRung.find(this.world, this.lowBody(true), feet, EAST, REACH));
        assertNotNull(
                SnapRung.find(this.world, this.lowBody(false), feet, EAST, REACH),
                "under a plate that is no fence");
    }

    /** The body is 0.3 wide and high. The plate fills the column of x 1 from 0.8 up. */
    @Test
    void aMoveUnderAThinFenceCrossesIt() {
        this.world.fill(1, 0, -5, 1, 0, 5, topTrapdoor());
        Vec3 west = new Vec3(0.5, 0, 0.5);
        Vec3 east = new Vec3(2.5, 0, 0.5);
        assertTrue(this.crosses(west, east));
        assertTrue(this.crosses(east, west));
        assertTrue(this.crosses(new Vec3(1.5, 0, 0.5), east), "from under the fence");
        assertFalse(this.crosses(west, new Vec3(0.84, 0, 3.5)), "along the fence");
        this.world.fill(1, 0, -5, 1, 0, 5, Blocks.AIR.defaultBlockState());
        assertFalse(this.crosses(west, east), "no fence");
    }

    private boolean crosses(Vec3 from, Vec3 to) {
        SnapRung.Body body = this.lowBody(true);
        return SnapRung.crossesFence(this.world, body, from, to, body.isFence());
    }

    /** The way up to the high spot passes 0.5 blocks over the fence. */
    @Test
    void aSpotOverAFenceIsRefusedAtALongReach() {
        this.world.fill(2, 0, -5, 2, 0, 5, Blocks.OAK_FENCE.defaultBlockState());
        this.world.fill(3, 0, -5, 3, 2, 5, Blocks.STONE.defaultBlockState());
        SnapRung.Body body =
                new SnapRung.Body(
                        WIDTH,
                        HEIGHT,
                        BlockFilter.VANILLA,
                        box -> box.minX > 3,
                        (level, pos) -> level.getBlockState(pos).is(Blocks.OAK_FENCE));
        assertNull(SnapRung.find(this.world, body, new Vec3(0.5, 0, 0.5), EAST, 4));
    }

    @Test
    void theTopOfAFenceIsNotTaken() {
        this.closeRing();
        this.world.put(1, 0, 0, Blocks.OAK_FENCE.defaultBlockState());
        this.world.fill(1, 1, 0, 1, 2, 0, Blocks.AIR.defaultBlockState());
        assertNull(this.find(new Vec3(0.5, 0, 0.5)));
    }

    @Test
    void aSpotBehindAWallOrAClosedGateIsRefused() {
        this.fillInside();
        this.placeFence(Blocks.COBBLESTONE_WALL.defaultBlockState());
        // Beside a wall it stands 0.125 blocks farther from the middle of it.
        assertNull(SnapRung.find(this.world, this.body(), new Vec3(0.91, 0, 0.5), EAST, 1.7));

        this.placeFence(gate(false));
        assertNull(this.find(AT_FENCE));
        this.placeFence(gate(true));
        assertSpot(1.5, 0, 0.5, this.find(AT_FENCE));
    }

    /** With a longer reach the free floor behind a wall of full blocks is in reach too. */
    @Test
    void aSpotBehindAWallOfFullBlocksIsRefused() {
        this.closeRing();
        Vec3 feet = new Vec3(0.5, 0, 0.5);
        double longReach = 2.2;
        assertNull(SnapRung.find(this.world, this.body(), feet, EAST, longReach));

        this.world.fill(1, 1, 0, 1, 2, 0, Blocks.AIR.defaultBlockState());
        assertSpot(1.5, 1, 0.5, SnapRung.find(this.world, this.body(), feet, EAST, longReach));
    }

    /**
     * The sky over the ring is open, so its top is free. The reach of the config goes up to 4
     * blocks.
     */
    @Test
    void theTopOfAHighWallIsNotTakenAtALongReach() {
        this.closeRing();
        Vec3 feet = new Vec3(0.5, 0, 0.5);
        for (double longReach : new double[] {3, 4}) {
            assertNull(SnapRung.find(this.world, this.body(), feet, EAST, longReach));
        }

        this.world.put(1, 1, 0, Blocks.SMOOTH_STONE_SLAB.defaultBlockState());
        this.world.put(1, 2, 0, Blocks.AIR.defaultBlockState());
        assertSpot(1.5, 1.5, 0.5, SnapRung.find(this.world, this.body(), feet, EAST, 3));
    }

    /** The panel of an open trapdoor stands at the side of its block: nobody stands on it. */
    @Test
    void aTopBesideTheMiddleOfItsBlockIsNotTaken() {
        this.closeRing();
        BlockState panel =
                Blocks.OAK_TRAPDOOR
                        .defaultBlockState()
                        .setValue(TrapDoorBlock.FACING, Direction.EAST)
                        .setValue(TrapDoorBlock.OPEN, true);
        this.world.put(0, 0, 0, panel);
        assertNull(this.find(new Vec3(0.6, 0, 0.5)));
    }

    /** Over the body lies a plate, and over the plate is room for it. */
    @Test
    void aSpotOverItsRoofIsRefused() {
        this.closeRing();
        Vec3 feet = new Vec3(0.5, 0, 0.5);
        this.world.put(0, 0, 0, topTrapdoor());
        assertNull(SnapRung.find(this.world, this.lowBody(false), feet, EAST, REACH));
    }

    private static BlockState topTrapdoor() {
        return Blocks.OAK_TRAPDOOR.defaultBlockState().setValue(TrapDoorBlock.HALF, Half.TOP);
    }

    /** Behind a fence, but on its own side. */
    @Test
    void aSpotOnItsOwnSideOfTheFenceIsTaken() {
        this.placeFence(Blocks.OAK_FENCE.defaultBlockState());
        assertSpot(0.5, 0, 0.5, this.find(AT_FENCE));
    }

    @Test
    void withNoSpotThePlaceStays() {
        this.closeRing();
        assertNull(this.find(new Vec3(0.5, 0, 0.5)), "it stands on the only free top");
        assertSpot(0.5, 0, 0.5, this.find(new Vec3(0.6, 0, 0.35)));
    }

    /** The chunk to the west of x = 0 is not loaded. */
    @Test
    void aSpotInAChunkThatIsNotLoadedIsNotTaken() {
        this.world.fill(0, 0, -5, 5, 2, 5, Blocks.STONE.defaultBlockState());
        Vec3 feet = new Vec3(0.3, 0, 0.5);
        assertSpot(-0.5, 0, 0.5, this.find(feet));
        this.world.unloaded.add(new ChunkPos(-1, 0));
        this.world.unloaded.add(new ChunkPos(-1, -1));
        assertNull(this.find(feet));
    }

    /** Full columns at the middle and to the west of the fence: only the way across it is free. */
    private void fillInside() {
        this.world.fill(-5, 0, -5, 0, 2, 5, Blocks.STONE.defaultBlockState());
        // The body itself is free.
        this.world.fill(0, 0, 0, 0, 2, 0, Blocks.AIR.defaultBlockState());
        this.world.put(0, 0, 0, Blocks.IRON_BARS.defaultBlockState());
        this.world.put(0, 1, 0, Blocks.IRON_BARS.defaultBlockState());
    }

    /** Two rows of a fence along z in column 1, each part joined to the next. */
    private void placeFence(BlockState state) {
        BlockState part = state;
        if (state.hasProperty(CrossCollisionBlock.NORTH)) {
            part =
                    state.setValue(CrossCollisionBlock.NORTH, true)
                            .setValue(CrossCollisionBlock.SOUTH, true);
        }
        this.world.fill(1, 0, -5, 1, 1, 5, part);
    }

    /** A gate across the way along x. */
    private static BlockState gate(boolean isOpen) {
        return Blocks.OAK_FENCE_GATE
                .defaultBlockState()
                .setValue(FenceGateBlock.FACING, Direction.EAST)
                .setValue(FenceGateBlock.OPEN, isOpen);
    }

    /** Full columns of 3 blocks round the block at the middle. */
    private void closeRing() {
        this.world.fill(-1, 0, -1, 1, 2, 1, Blocks.STONE.defaultBlockState());
        this.world.fill(0, 0, 0, 0, 2, 0, Blocks.AIR.defaultBlockState());
    }

    private @Nullable Vec3 find(Vec3 feet) {
        return SnapRung.find(this.world, this.body(), feet, EAST, REACH);
    }

    private SnapRung.Body body() {
        return new SnapRung.Body(
                WIDTH,
                HEIGHT,
                BlockFilter.VANILLA,
                box ->
                        BlockReads.isFreeFor(
                                this.world, null, box, state -> false, BlockFilter.VANILLA),
                // The tags of the blocks are not bound in a unit test.
                (level, pos) -> {
                    BlockState state = level.getBlockState(pos);
                    return state.is(Blocks.OAK_FENCE)
                            || state.is(Blocks.COBBLESTONE_WALL)
                            || state.is(Blocks.OAK_FENCE_GATE);
                });
    }

    /** A body of 0.3 blocks, for which a trapdoor is a fence or not. */
    private SnapRung.Body lowBody(boolean isFence) {
        return new SnapRung.Body(
                0.3,
                0.3,
                BlockFilter.VANILLA,
                this.body().isFree(),
                (level, pos) -> isFence && level.getBlockState(pos).is(Blocks.OAK_TRAPDOOR));
    }

    private static void assertSpot(double x, double y, double z, @Nullable Vec3 spot) {
        assertEquals(new Vec3(x, y, z), spot);
    }

    /** Blocks by their place; all others are air. */
    private static final class Blocky implements CollisionGetter {
        final Set<ChunkPos> unloaded = new HashSet<>();
        private final Map<BlockPos, BlockState> states = new HashMap<>();

        void put(int x, int y, int z, BlockState state) {
            this.states.put(new BlockPos(x, y, z), state);
        }

        void fill(int x1, int y1, int z1, int x2, int y2, int z2, BlockState state) {
            for (BlockPos pos : BlockPos.betweenClosed(x1, y1, z1, x2, y2, z2)) {
                this.states.put(pos.immutable(), state);
            }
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
        public @Nullable BlockGetter getChunkForCollisions(int chunkX, int chunkZ) {
            return this.unloaded.contains(new ChunkPos(chunkX, chunkZ)) ? null : this;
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
