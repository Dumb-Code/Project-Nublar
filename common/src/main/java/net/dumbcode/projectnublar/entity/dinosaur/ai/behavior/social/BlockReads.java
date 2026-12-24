package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

import java.util.function.Predicate;
import net.dumbcode.projectnublar.entity.dinosaur.ThinCover;
import net.dumbcode.projectnublar.entity.dinosaur.ai.WaterSpots;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockCollisions;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.CollisionGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.NodeEvaluator;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * The block tests that need no herd and no cache: what a body box touches, stands on and is free
 * of. {@link BodyFit} keeps the cached stand and fit tests of one herd and asks this class.
 */
public final class BlockReads {
    /**
     * A body this little wider than a whole number of blocks counts as that number ({@link
     * #cells}).
     */
    private static final float CELL_TOLERANCE = 0.001F;

    private BlockReads() {
        throw new AssertionError("No instances");
    }

    /**
     * Returns how many block columns a body covers on one axis when it stands in line with the
     * blocks.
     *
     * @param width the hitbox width, in blocks
     */
    public static int cells(float width) {
        return Mth.ceil(width - CELL_TOLERANCE);
    }

    /**
     * Returns whether a box stands on ground with its whole footprint: under each block column that
     * it covers lies a collision shape at most one step ({@link BodyFit#STEP_HEIGHT}) below its
     * bottom. A fluid is no ground here. It does not test whether the box itself is free.
     *
     * @param level the blocks to read, all in loaded chunks
     * @param box the box of the body, with its bottom at the feet
     */
    public static boolean fullSupport(BlockGetter level, AABB box) {
        BlockPos.MutableBlockPos cell = new BlockPos.MutableBlockPos();
        for (int bx = Mth.floor(box.minX + BodyFit.EPSILON);
                bx <= Mth.floor(box.maxX - BodyFit.EPSILON);
                bx++) {
            for (int bz = Mth.floor(box.minZ + BodyFit.EPSILON);
                    bz <= Mth.floor(box.maxZ - BodyFit.EPSILON);
                    bz++) {
                if (!hasGround(level, cell, bx, box.minY, bz)) {
                    return false;
                }
            }
        }
        return true;
    }

    /**
     * Returns whether a body in a box touches a block that the path search refuses or takes only at
     * a price, or stands on one: a hazard of the herd, a lit campfire, a cauldron of lava, honey,
     * or a rail. The box must be free of collisions and stand on ground ({@link #fullSupport}).
     *
     * @param level the blocks to read, all in loaded chunks
     * @param box the box of the body, with its bottom at the feet
     */
    public static boolean touchesHazard(BlockGetter level, AABB box) {
        return touchesBlock(level, box, BlockReads::isAvoidedByPaths);
    }

    /**
     * Returns whether a body that may stand in water touches a hazard: as {@link #touchesHazard},
     * but water is none. A block with water in it, such as a waterlogged fence, still counts by its
     * own kind.
     */
    public static boolean touchesHazardInWater(BlockGetter level, AABB box) {
        return touchesBlock(
                level,
                box,
                state ->
                        WaterSpots.isWater(state)
                                ? isAvoidedBlock(state)
                                : isAvoidedByPaths(state));
    }

    private static boolean touchesBlock(
            BlockGetter level, AABB box, Predicate<BlockState> isAvoided) {
        BlockPos.MutableBlockPos cell = new BlockPos.MutableBlockPos();
        int feet = Mth.floor(box.minY + BodyFit.EPSILON);
        for (int bx = Mth.floor(box.minX + BodyFit.EPSILON);
                bx <= Mth.floor(box.maxX - BodyFit.EPSILON);
                bx++) {
            for (int bz = Mth.floor(box.minZ + BodyFit.EPSILON);
                    bz <= Mth.floor(box.maxZ - BodyFit.EPSILON);
                    bz++) {
                for (int by = Mth.floor(box.maxY - BodyFit.EPSILON);
                        by > feet - BodyFit.NODE_GROUND_ROWS;
                        by--) {
                    BlockState state = level.getBlockState(cell.set(bx, by, bz));
                    if (isAvoided.test(state)) {
                        return true;
                    }
                    if (by <= feet && !state.getCollisionShape(level, cell).isEmpty()) {
                        break;
                    }
                }
            }
        }
        return false;
    }

    private static boolean isAvoidedByPaths(BlockState state) {
        return !state.isAir() && (!state.getFluidState().isEmpty() || isAvoidedBlock(state));
    }

    /** The part of {@link #isAvoidedByPaths} that is no fluid. */
    private static boolean isAvoidedBlock(BlockState state) {
        return isHazardBlock(state)
                || NodeEvaluator.isBurningBlock(state)
                || state.is(Blocks.HONEY_BLOCK)
                || state.is(BlockTags.RAILS);
    }

    /**
     * Returns whether a block is a fence, a wall, a fence gate (open or closed), an electric fence
     * post or a wire. {@code FenceAwareNodeEvaluator.isFenceLike} is the same test for code outside
     * the herd.
     *
     * @param level the blocks to read
     * @param pos the place of the block
     */
    public static boolean isFenceLike(BlockGetter level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.is(BlockTags.FENCES)
                || state.is(BlockTags.WALLS)
                || state.is(BlockTags.FENCE_GATES)
                || state.getBlock() instanceof FenceGateBlock
                || state.is(BlockInit.ELECTRIC_FENCE.get())
                || state.is(BlockInit.LOW_SECURITY_ELECTRIC_FENCE_POST.get())
                || state.is(BlockInit.HIGH_SECURITY_ELECTRIC_FENCE_POST.get());
    }

    /**
     * Whether the first collision shape under the feet in one column tops at most one step below
     * them.
     */
    private static boolean hasGround(
            BlockGetter level, BlockPos.MutableBlockPos cell, int bx, double feetY, int bz) {
        int start = Mth.floor(feetY - BodyFit.EPSILON);
        for (int by = start; by > start - BodyFit.NODE_GROUND_ROWS; by--) {
            VoxelShape shape =
                    level.getBlockState(cell.set(bx, by, bz)).getCollisionShape(level, cell);
            if (!shape.isEmpty()) {
                return by + shape.max(Direction.Axis.Y)
                        >= feetY - BodyFit.STEP_HEIGHT - BodyFit.EPSILON;
            }
        }
        return false;
    }

    /**
     * Returns whether a box is free for a body: vanilla's collision query, but a thing on water
     * that the body breaks does not count.
     *
     * @param level the blocks and the entities to ask
     * @param walker the body that the box belongs to, or null for none
     * @param box the box
     * @param readAsAir the blocks that count as air when they lie on water ({@link
     *     ThinCover#readAsAir})
     */
    public static boolean isFree(
            CollisionGetter level,
            @Nullable Entity walker,
            AABB box,
            Predicate<BlockState> readAsAir) {
        return isFree(level, walker, box, readAsAir, state -> false);
    }

    /**
     * Returns whether a box is free for a body, as {@link #isFree(CollisionGetter, Entity, AABB,
     * Predicate)}, with more blocks that do not count.
     *
     * @param level the blocks and the entities to ask
     * @param walker the body that the box belongs to, or null for none
     * @param box the box
     * @param readAsAir the blocks that count as air when they lie on water ({@link
     *     ThinCover#readAsAir})
     * @param opened the blocks that count as air at each place
     */
    public static boolean isFree(
            CollisionGetter level,
            @Nullable Entity walker,
            AABB box,
            Predicate<BlockState> readAsAir,
            Predicate<BlockState> opened) {
        return level.noCollision(walker, box)
                || hitsOnlyCovers(level, walker, box, readAsAir, opened);
    }

    /**
     * The second look at a box that is not free: whether only things that the body breaks or opens
     * are in it.
     */
    static boolean hitsOnlyCovers(
            CollisionGetter level,
            @Nullable Entity walker,
            AABB box,
            Predicate<BlockState> readAsAir,
            Predicate<BlockState> opened) {
        BlockCollisions<Boolean> covers =
                new BlockCollisions<>(
                        level,
                        walker,
                        box,
                        false,
                        (pos, shape) ->
                                opened.test(level.getBlockState(pos))
                                        || isBrokenCover(level, pos, readAsAir));
        while (covers.hasNext()) {
            if (!covers.next()) {
                return false;
            }
        }
        return level.noEntityCollision(walker, box) && level.noBorderCollision(walker, box);
    }

    /**
     * Returns whether a block lies on water and counts as air there.
     *
     * @param level the blocks to read
     * @param pos the place of the block
     * @param readAsAir the blocks that count as air when they lie on water ({@link
     *     ThinCover#readAsAir})
     */
    public static boolean isBrokenCover(
            BlockGetter level, BlockPos pos, Predicate<BlockState> readAsAir) {
        return readAsAir.test(level.getBlockState(pos))
                && WaterSpots.isWater(level.getBlockState(pos.below()));
    }

    static boolean isHazard(BlockState state) {
        return !state.getFluidState().isEmpty() || isHazardBlock(state);
    }

    /** The hazards of {@link #isHazard} that are no fluid. */
    private static boolean isHazardBlock(BlockState state) {
        return state.is(BlockTags.FIRE)
                || state.is(Blocks.CACTUS)
                || state.is(Blocks.MAGMA_BLOCK)
                || state.is(Blocks.SWEET_BERRY_BUSH)
                || state.is(Blocks.POWDER_SNOW)
                || state.is(BlockTags.FENCES)
                || state.is(BlockTags.WALLS)
                || state.is(BlockTags.FENCE_GATES)
                || state.is(BlockInit.ELECTRIC_FENCE.get())
                || state.is(BlockInit.LOW_SECURITY_ELECTRIC_FENCE_POST.get())
                || state.is(BlockInit.HIGH_SECURITY_ELECTRIC_FENCE_POST.get());
    }
}
