package net.dumbcode.projectnublar.entity.vehicle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.TestBootstrap;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.CollisionGetter;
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

/** Which blocks a vehicle asks for when it looks for leaves in its way. */
class VehicleFoliageTest {
    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    /** The game and the server hung: from minus infinity the search went up to the largest int. */
    @Test
    void aColumnThatNoSectionCoversIsNotSearched() {
        Air air = new Air();
        VehicleFoliage.Way way = new VehicleFoliage.Way();
        way.searchBetween(air, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY, 0.0);
        assertEquals(List.of(), air.asked);
    }

    /** A block that the top only touches is not in the way. */
    @Test
    void aColumnIsSearchedFromTheBottomToTheTopOfTheSections() {
        Air air = new Air();
        VehicleFoliage.Way way = new VehicleFoliage.Way();
        way.searchBetween(air, 63.5, 66.0, 0.0);
        assertEquals(List.of(63, 64, 65), air.asked);

        air.asked.clear();
        way.searchBetween(air, 63.5, 66.1, 0.0);
        assertEquals(List.of(63, 64, 65, 66), air.asked);
    }

    // ---- Walls before the leaves. The car stands at x 30 on ground of height 64. ----

    @Test
    void aWallOfTwoLogsEndsTheWayOfTheLeaves() {
        assertEquals(10.0, wayToAWall((x, y) -> x == 40 && y <= 65));
        assertEquals(10.0, wayToAWall((x, y) -> x == 40 && y <= 67));
        assertEquals(Double.POSITIVE_INFINITY, wayToAWall((x, y) -> false), "an open road");
        assertEquals(
                Double.POSITIVE_INFINITY,
                wayToAWall((x, y) -> x == 51 && y <= 67),
                "it is farther than the leaves");
    }

    /** Else a Jeep would stop at each leaf on a hill. */
    @Test
    void aLedgeAndAHillAreNoWall() {
        assertEquals(Double.POSITIVE_INFINITY, wayToAWall((x, y) -> x == 40 && y == 64));
        assertEquals(Double.POSITIVE_INFINITY, wayToAWall((x, y) -> y - 64 <= x - 40));
        assertEquals(
                12.0,
                wayToAWall((x, y) -> y - 64 <= x - 40 || (x == 42 && y <= 67)),
                "two blocks more on the second step of a stair");
    }

    /** The car is 1.75 blocks high: it goes through under y 66. */
    @Test
    void aBranchCountsOnlyAsLowAsTheCarIsHigh() {
        assertEquals(10.0, wayToAWall((x, y) -> x == 40 && y == 65));
        assertEquals(Double.POSITIVE_INFINITY, wayToAWall((x, y) -> x == 40 && y == 66));
    }

    @Test
    void whereTheWorldIsNotLoadedThereIsNoWall() {
        Logs logs = new Logs((x, y) -> x == 40);
        logs.isLoaded = false;
        assertEquals(Double.POSITIVE_INFINITY, wayToAWall(logs));
    }

    private static double wayToAWall(LogAt logAt) {
        return wayToAWall(new Logs(logAt));
    }

    private static double wayToAWall(Logs logs) {
        return VehicleFoliage.wayToAWall(logs, new Vec3(30.0, 64.0, 12.5), 1.0, 0.0, 1.75, 20.0);
    }

    /** Says where a log is. */
    @FunctionalInterface
    private interface LogAt {
        boolean test(int x, int y);
    }

    /** Logs from the ground on, the same in every row from west to east. */
    private static final class Logs implements CollisionGetter {
        private final LogAt logAt;
        private boolean isLoaded = true;

        Logs(LogAt logAt) {
            this.logAt = logAt;
        }

        @Override
        public BlockState getBlockState(BlockPos pos) {
            boolean isLog = pos.getY() >= 64 && logAt.test(pos.getX(), pos.getY());
            return (isLog ? Blocks.OAK_LOG : Blocks.AIR).defaultBlockState();
        }

        @Override
        public @Nullable BlockGetter getChunkForCollisions(int chunkX, int chunkZ) {
            return isLoaded ? this : null;
        }

        @Override
        public WorldBorder getWorldBorder() {
            throw new UnsupportedOperationException("nobody asks for the border");
        }

        @Override
        public List<VoxelShape> getEntityCollisions(@Nullable Entity source, AABB area) {
            return List.of();
        }

        @Override
        public FluidState getFluidState(BlockPos pos) {
            return getBlockState(pos).getFluidState();
        }

        @Override
        public @Nullable BlockEntity getBlockEntity(BlockPos pos) {
            return null;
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

    /** Nothing but air. It ends a search that does not end by itself. */
    private static final class Air implements BlockGetter {
        private final List<Integer> asked = new ArrayList<>();

        @Override
        public BlockState getBlockState(BlockPos pos) {
            assertTrue(asked.size() < 1_000, "the search does not end");
            asked.add(pos.getY());
            return Blocks.AIR.defaultBlockState();
        }

        @Override
        public FluidState getFluidState(BlockPos pos) {
            return Blocks.AIR.defaultBlockState().getFluidState();
        }

        @Override
        public @Nullable BlockEntity getBlockEntity(BlockPos pos) {
            return null;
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
