package net.dumbcode.projectnublar.entity.dinosaur;

import java.util.List;
import java.util.function.BiPredicate;
import java.util.function.Function;
import java.util.function.Predicate;
import net.dumbcode.projectnublar.entity.dinosaur.ai.WalkCount;
import net.dumbcode.projectnublar.entity.dinosaur.ai.WaterSpots;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.BlockCollisions;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.CollisionGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.pathfinder.NodeEvaluator;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * The block tests that need no cache: what a body box touches, stands on and is free of. {@link
 * BodyFit} keeps the cached stand tests of one animal and asks this class.
 *
 * <p>{@link #shape} is the one place where code for walks, paths and probes gets the collision
 * shape of a block. It takes the {@link BlockFilter} of the animal, so leaves that the animal
 * passes have no shape in any test. A test with no filter in its call takes each block as vanilla
 * has it ({@link BlockFilter#VANILLA}).
 */
public final class BlockReads {
    /**
     * A body this little wider than a whole number of blocks counts as that number ({@link
     * #cells}): the tolerance of vanilla's collision, on both sides of the body. A body that is
     * wider than that does not fit into so many blocks.
     */
    private static final double CELL_TOLERANCE = 2 * BodyFit.EPSILON;

    /** Two heights this close are equal for a step. In blocks. */
    private static final double SAME_HEIGHT = 1.0E-4;

    private BlockReads() {
        throw new AssertionError("No instances");
    }

    // The shape of one block.

    /**
     * Returns the collision shape of a block for a body, in its own cell (not moved). It is empty
     * for a block that the body goes through. An electric wire has its shape here; the cached shape
     * of its state is empty.
     *
     * @param level the blocks to read
     * @param pos the place of the block
     * @param state the block
     * @param filter what blocks are for the body
     */
    public static VoxelShape shape(
            BlockGetter level, BlockPos pos, BlockState state, BlockFilter filter) {
        return shape(level, pos, state, filter, CollisionContext.empty());
    }

    /**
     * Returns the collision shape of a block for a body, as {@link #shape(BlockGetter, BlockPos,
     * BlockState, BlockFilter)}, for a reader that knows the body. One context serves all reads of
     * a batch, while the body does not move.
     *
     * @param context the body, for blocks whose shape depends on it
     */
    public static VoxelShape shape(
            BlockGetter level,
            BlockPos pos,
            BlockState state,
            BlockFilter filter,
            CollisionContext context) {
        // Most blocks round a body are air, and to ask a block for its shape is dear.
        return state.isAir() || filter.readsAsAir(state)
                ? Shapes.empty()
                : state.getCollisionShape(level, pos, context);
    }

    /**
     * Returns the collision shape that a block has by its state alone, for a body: as {@link
     * #shape}, but an electric wire, whose shape comes from its block entity, has none. Only the
     * water probe asks this. A wire over the water must be no roof for it: a swimmer goes down
     * under a roof, and so it would leave its pen under the wire.
     *
     * @param level the blocks to read
     * @param pos the place of the block
     * @param state the block
     * @param filter what blocks are for the body
     */
    public static VoxelShape shapeOfState(
            BlockGetter level, BlockPos pos, BlockState state, BlockFilter filter) {
        return filter.readsAsAir(state) ? Shapes.empty() : state.getCollisionShape(level, pos);
    }

    /**
     * Returns whether a block fills its whole cell for a body. A block that the body goes through
     * does not.
     *
     * @param level the blocks to read
     * @param pos the place of the block
     * @param state the block
     * @param filter what blocks are for the body
     */
    public static boolean isFullBlock(
            BlockGetter level, BlockPos pos, BlockState state, BlockFilter filter) {
        return state.isCollisionShapeFullBlock(level, pos) && !filter.readsAsAir(state);
    }

    /**
     * Returns the height of the ground in one cell: the top of the collision shape in it, or NaN
     * when a body finds no ground there. It looks at this cell only, and at no fluid and no hazard.
     *
     * @param level the blocks to read
     * @param pos the cell
     * @param filter what blocks are for the body
     */
    public static double groundTop(BlockGetter level, BlockPos pos, BlockFilter filter) {
        return groundTop(level, pos, level.getBlockState(pos), filter, CollisionContext.empty());
    }

    /**
     * Returns the height of the ground in one cell, as {@link #groundTop(BlockGetter, BlockPos,
     * BlockFilter)}, for a reader that has the block already and knows the body.
     *
     * @param state the block in the cell
     * @param context the body, for blocks whose shape depends on it
     */
    public static double groundTop(
            BlockGetter level,
            BlockPos pos,
            BlockState state,
            BlockFilter filter,
            CollisionContext context) {
        VoxelShape shape = shape(level, pos, state, filter, context);
        return shape.isEmpty() ? Double.NaN : pos.getY() + shape.max(Direction.Axis.Y);
    }

    // The ground and the hazards of a box.

    /**
     * Returns how many block columns a body covers on one axis when it stands in line with the
     * blocks: a body of exactly 2 blocks covers 2. The search, the walk and each reader of a path
     * count this way; vanilla counts one more for a body of whole blocks. It holds for the rows
     * that a body covers too.
     *
     * @param width the width or the height of the movement box, in blocks
     */
    public static int cells(float width) {
        return Mth.ceil(width - CELL_TOLERANCE);
    }

    /**
     * Returns whether an area lies in land that is loaded: no look ahead may load any. It loads no
     * chunk itself.
     *
     * @param level the blocks
     * @param minX the lowest x, in blocks
     * @param minZ the lowest z, in blocks
     * @param maxX the highest x, in blocks
     * @param maxZ the highest z, in blocks
     */
    public static boolean isLoaded(
            CollisionGetter level, double minX, double minZ, double maxX, double maxZ) {
        int lastX = SectionPos.blockToSectionCoord(maxX);
        int lastZ = SectionPos.blockToSectionCoord(maxZ);
        for (int x = SectionPos.blockToSectionCoord(minX); x <= lastX; x++) {
            for (int z = SectionPos.blockToSectionCoord(minZ); z <= lastZ; z++) {
                if (level.getChunkForCollisions(x, z) == null) {
                    return false;
                }
            }
        }
        return true;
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
        return fullSupport(level, box, BlockFilter.VANILLA);
    }

    /**
     * Returns whether a box stands on ground with its whole footprint, as {@link
     * #fullSupport(BlockGetter, AABB)}, for a body that goes through some blocks: they are no
     * ground.
     *
     * @param filter what blocks are for the body
     */
    public static boolean fullSupport(BlockGetter level, AABB box, BlockFilter filter) {
        BlockPos.MutableBlockPos cell = new BlockPos.MutableBlockPos();
        for (int bx = Mth.floor(box.minX + BodyFit.EPSILON);
                bx <= Mth.floor(box.maxX - BodyFit.EPSILON);
                bx++) {
            for (int bz = Mth.floor(box.minZ + BodyFit.EPSILON);
                    bz <= Mth.floor(box.maxZ - BodyFit.EPSILON);
                    bz++) {
                if (!hasGround(level, cell, bx, box.minY, bz, filter)) {
                    return false;
                }
            }
        }
        return true;
    }

    /**
     * Returns whether a body in a box touches a block that the path search refuses or takes only at
     * a price, or stands on one: a hazard of {@link #isHazard}, a lit campfire, a cauldron of lava,
     * honey, or a rail. The box must be free of collisions and stand on ground ({@link
     * #fullSupport}).
     *
     * @param level the blocks to read, all in loaded chunks
     * @param box the box of the body, with its bottom at the feet
     */
    public static boolean touchesHazard(BlockGetter level, AABB box) {
        return touchesHazard(level, box, BlockFilter.VANILLA);
    }

    /**
     * Returns whether a body in a box touches a hazard or stands on one, as {@link
     * #touchesHazard(BlockGetter, AABB)}, for a body that goes through some blocks: it stands on
     * what lies under them.
     *
     * @param filter what blocks are for the body
     */
    public static boolean touchesHazard(BlockGetter level, AABB box, BlockFilter filter) {
        return touchesBlock(level, box, (cell, state) -> hazardOf(state) != null, filter);
    }

    /**
     * Returns whether a body that goes on into a box comes to a hazard that is new to it (F2.2,
     * rule 11). A body that touches a hazard already may go on through that patch ({@link
     * HazardPatch}), because it must get out, and may enter no other: not the next one of the same
     * kind, and none of another kind. The boxes are as in {@link #touchesHazard(BlockGetter,
     * AABB)}.
     *
     * @param level the blocks to read, all in loaded chunks
     * @param body the box of the body now
     * @param ahead the box where it goes
     * @param filter what blocks are for the body
     */
    public static boolean entersHazard(
            BlockGetter level, AABB body, AABB ahead, BlockFilter filter) {
        return entersHazard(level, body, ahead, filter, BlockReads::hazardOf);
    }

    /**
     * Returns whether a body that goes on into a box comes to a block that hurts it, such as fire,
     * lava, a cactus or powder snow, and that is new to it. It is the part of {@link #entersHazard}
     * that the path search refuses too: water, rails, honey and the cell of an open gate are ways
     * for it. The boxes are as in {@link #touchesHazard(BlockGetter, AABB)}.
     *
     * @param level the blocks to read, all in loaded chunks
     * @param body the box of the body now
     * @param ahead the box where it goes
     * @param filter what blocks are for the body
     */
    public static boolean entersHarm(BlockGetter level, AABB body, AABB ahead, BlockFilter filter) {
        return entersHazard(level, body, ahead, filter, BlockReads::harmOf);
    }

    /**
     * Returns whether a body that goes on into a box comes to a hazard that is new to it, as {@link
     * #entersHazard(BlockGetter, AABB, AABB, BlockFilter)}, where only some kinds count.
     *
     * @param kindOf gives the hazard that a block is, or null for a block that does not count
     */
    static boolean entersHazard(
            BlockGetter level,
            AABB body,
            AABB ahead,
            BlockFilter filter,
            Function<BlockState, @Nullable Hazard> kindOf) {
        return touchesBlock(level, ahead, (cell, state) -> kindOf.apply(state) != null, filter)
                && entersHazard(level, patchAt(level, body, filter, kindOf), ahead, filter, kindOf);
    }

    private static boolean entersHazard(
            BlockGetter level,
            HazardPatch patch,
            AABB ahead,
            BlockFilter filter,
            Function<BlockState, @Nullable Hazard> kindOf) {
        return touchesBlock(
                level,
                ahead,
                (cell, state) -> kindOf.apply(state) != null && !patch.holds(cell),
                filter);
    }

    /**
     * Returns whether a body in a box comes to a block that hurts it and that is new to it, for a
     * reader that keeps the patch, such as a path search.
     *
     * @param level the blocks to read
     * @param patch the patch in which the body stands ({@link #harmAt})
     * @param ahead the box where it goes
     * @param filter what blocks are for the body
     */
    public static boolean entersHarm(
            BlockGetter level, HazardPatch patch, AABB ahead, BlockFilter filter) {
        return entersHazard(level, patch, ahead, filter, BlockReads::harmOf);
    }

    /**
     * Returns the hazards that hurt a body where it stands, each with the whole patch.
     *
     * @param level the blocks to read
     * @param body the box of the body
     * @param filter what blocks are for the body
     */
    public static HazardPatch harmAt(BlockGetter level, AABB body, BlockFilter filter) {
        return patchAt(level, body, filter, BlockReads::harmOf);
    }

    private static HazardPatch patchAt(
            BlockGetter level,
            AABB body,
            BlockFilter filter,
            Function<BlockState, @Nullable Hazard> kindOf) {
        HazardPatch patch = new HazardPatch(level, kindOf);
        touchesBlock(
                level,
                body,
                (cell, state) -> {
                    Hazard kind = kindOf.apply(state);
                    if (kind != null) {
                        patch.add(cell, kind);
                    }
                    return false;
                },
                filter);
        return patch;
    }

    /**
     * Returns the kind of the hazard that a block is, or null for a block that a path takes at no
     * price. A block with water in it, such as a waterlogged fence, counts by its own kind.
     */
    public static @Nullable Hazard hazardOf(BlockState state) {
        if (state.isAir()) {
            return null;
        }
        Hazard harm = harmOf(state);
        if (harm != null) {
            return harm;
        }
        if (isFenceLike(state)) {
            return Hazard.FENCE;
        }
        if (state.is(Blocks.HONEY_BLOCK)) {
            return Hazard.HONEY;
        }
        if (state.is(BlockTags.RAILS)) {
            return Hazard.RAIL;
        }
        if (state.getFluidState().isEmpty()) {
            return null;
        }
        return WaterSpots.isWater(state) ? Hazard.WATER : Hazard.FLUID;
    }

    /**
     * Returns whether a block hurts a body that touches it: one of those of {@link
     * #entersHarm(BlockGetter, HazardPatch, AABB, BlockFilter)}.
     */
    public static boolean hurts(BlockState state) {
        return harmOf(state) != null;
    }

    /** The part of {@link #hazardOf} that hurts a body which touches it or stands on it. */
    private static @Nullable Hazard harmOf(BlockState state) {
        if (state.isAir()) {
            return null;
        }
        if (state.is(Blocks.LAVA)) {
            return Hazard.LAVA;
        }
        if (NodeEvaluator.isBurningBlock(state)) {
            return Hazard.FIRE;
        }
        if (state.is(Blocks.CACTUS)) {
            return Hazard.CACTUS;
        }
        if (state.is(Blocks.SWEET_BERRY_BUSH)) {
            return Hazard.BERRY_BUSH;
        }
        return state.is(Blocks.POWDER_SNOW) ? Hazard.POWDER_SNOW : null;
    }

    /**
     * Returns whether a body that may stand in water touches a hazard: as {@link #touchesHazard},
     * but water is none. A block with water in it, such as a waterlogged fence, still counts by its
     * own kind.
     */
    public static boolean touchesHazardInWater(BlockGetter level, AABB box) {
        return touchesHazardInWater(level, box, BlockFilter.VANILLA);
    }

    /**
     * Returns whether a body that may stand in water touches a hazard, as {@link
     * #touchesHazardInWater(BlockGetter, AABB)}, for a body that goes through some blocks.
     *
     * @param filter what blocks are for the body
     */
    public static boolean touchesHazardInWater(BlockGetter level, AABB box, BlockFilter filter) {
        return touchesBlock(
                level,
                box,
                (cell, state) -> {
                    Hazard kind = hazardOf(state);
                    return kind != null && kind != Hazard.WATER;
                },
                filter);
    }

    /**
     * Returns whether a cell of a box holds a post or a wire of an electric fence. The path search
     * takes no swimmer through such a cell, also where the thin wire leaves room for the body.
     *
     * @param level the blocks to read, all in loaded chunks
     */
    public static boolean hasElectricFence(BlockGetter level, AABB box) {
        BlockPos.MutableBlockPos cell = new BlockPos.MutableBlockPos();
        for (int bx = Mth.floor(box.minX); bx < Mth.ceil(box.maxX); bx++) {
            for (int bz = Mth.floor(box.minZ); bz < Mth.ceil(box.maxZ); bz++) {
                for (int by = Mth.floor(box.minY); by < Mth.ceil(box.maxY); by++) {
                    BlockState state = level.getBlockState(cell.set(bx, by, bz));
                    if (state.is(BlockInit.ELECTRIC_FENCE.get())
                            || state.is(BlockInit.LOW_SECURITY_ELECTRIC_FENCE_POST.get())
                            || state.is(BlockInit.HIGH_SECURITY_ELECTRIC_FENCE_POST.get())) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private static boolean touchesBlock(
            BlockGetter level,
            AABB box,
            BiPredicate<BlockPos, BlockState> isAvoided,
            BlockFilter filter) {
        BlockPos.MutableBlockPos cell = new BlockPos.MutableBlockPos();
        LastChunk blocks = LastChunk.of(level);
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
                    BlockState state = blocks.blockAt(cell.set(bx, by, bz));
                    if (isAvoided.test(cell, state)) {
                        return true;
                    }
                    if (by <= feet && !shape(level, cell, state, filter).isEmpty()) {
                        break;
                    }
                }
            }
        }
        return false;
    }

    /**
     * Returns whether a block is a fence, a wall, a fence gate (open or closed), an electric fence
     * post or a wire. {@code FenceAwareNodeEvaluator.isFenceLike} is the same test for code outside
     * this package.
     *
     * @param level the blocks to read
     * @param pos the place of the block
     */
    public static boolean isFenceLike(BlockGetter level, BlockPos pos) {
        return isFenceLike(level.getBlockState(pos));
    }

    private static boolean isFenceLike(BlockState state) {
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
            BlockGetter level,
            BlockPos.MutableBlockPos cell,
            int bx,
            double feetY,
            int bz,
            BlockFilter filter) {
        int start = Mth.floor(feetY - BodyFit.EPSILON);
        for (int by = start; by > start - BodyFit.NODE_GROUND_ROWS; by--) {
            double top = groundTop(level, cell.set(bx, by, bz), filter);
            if (!Double.isNaN(top)) {
                return top >= feetY - BodyFit.STEP_HEIGHT - BodyFit.EPSILON;
            }
        }
        return false;
    }

    // What stops a step up.

    /**
     * Returns whether a block between the old and the new height of the feet stops a step up
     * (D387): a fence, a wall, a gate, an electric post or a wire, a shape taller than one block,
     * or a shape with a gap. A full block, and one that the body goes through, stop no step.
     *
     * @param level the blocks to read
     * @param pos the place of the block
     * @param filter what blocks are for the body
     */
    public static boolean stopsStep(BlockGetter level, BlockPos pos, BlockFilter filter) {
        if (isFenceLike(level, pos)) {
            return true;
        }
        BlockState state = level.getBlockState(pos);
        if (state.isCollisionShapeFullBlock(level, pos)) {
            return false;
        }
        VoxelShape shape = shape(level, pos, state, filter);
        return !shape.isEmpty()
                && (shape.max(Direction.Axis.Y) > 1.0 + SAME_HEIGHT || hasGap(shape));
    }

    /**
     * Whether there is free space between two parts of a shape that face each other, as between
     * table legs.
     */
    private static boolean hasGap(VoxelShape shape) {
        List<AABB> parts = shape.toAabbs();
        for (AABB low : parts) {
            for (AABB high : parts) {
                for (Direction.Axis axis : Direction.Axis.VALUES) {
                    // For two parts that face each other the intersection is the space between
                    // them.
                    if (areApart(low, high, axis)
                            && Shapes.joinIsNotEmpty(
                                    Shapes.create(low.intersect(high)),
                                    shape,
                                    BooleanOp.ONLY_FIRST)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    /** Whether two parts of a shape are apart on one axis and overlap on the two others. */
    private static boolean areApart(AABB low, AABB high, Direction.Axis axis) {
        for (Direction.Axis other : Direction.Axis.VALUES) {
            if (other != axis
                    && (low.max(other) <= high.min(other) || high.max(other) <= low.min(other))) {
                return false;
            }
        }
        return low.max(axis) < high.min(axis);
    }

    // The room for a box.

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
        return isFreeFor(level, walker, box, readAsAir, BlockFilter.VANILLA);
    }

    /**
     * Returns whether a box is free for a body that goes through some blocks: no other block, no
     * boat and no other solid entity is in it, and it lies inside the world border. A thing on
     * water that the body breaks does not count.
     *
     * @param level the blocks and the entities to ask
     * @param walker the body that the box belongs to, or null for none
     * @param box the box
     * @param readAsAir the blocks that count as air when they lie on water ({@link
     *     ThinCover#readAsAir})
     * @param filter what blocks are for the body
     */
    public static boolean isFreeFor(
            CollisionGetter level,
            @Nullable Entity walker,
            AABB box,
            Predicate<BlockState> readAsAir,
            BlockFilter filter) {
        return isFreeFor(level, walker, box, readAsAir, filter, contextOf(walker));
    }

    private static CollisionContext contextOf(@Nullable Entity walker) {
        return walker == null ? CollisionContext.empty() : CollisionContext.of(walker);
    }

    /**
     * Returns whether a box is free for a body, as {@link #isFreeFor(CollisionGetter, Entity, AABB,
     * Predicate, BlockFilter)}, for a reader that has the collision context of the body. One
     * context serves all reads of a batch, while the body does not move.
     *
     * @param body the context of {@code walker}
     */
    static boolean isFreeFor(
            CollisionGetter level,
            @Nullable Entity walker,
            AABB box,
            Predicate<BlockState> readAsAir,
            BlockFilter filter,
            CollisionContext body) {
        if (!isFreeOfBlocks(level, walker, box, readAsAir, filter, body)) {
            return false;
        }
        WalkCount.addEntitySearch();
        return level.noEntityCollision(walker, box);
    }

    /**
     * Returns whether a box is free for a body as {@link #isFreeFor}, but asks for no entity: for a
     * reader that has the entities already.
     *
     * @param level the blocks to ask
     * @param walker the body that the box belongs to, or null for none
     * @param box the box
     * @param readAsAir the blocks that count as air when they lie on water ({@link
     *     ThinCover#readAsAir})
     * @param filter what blocks are for the body
     * @param body the context of {@code walker}. It keeps the height of the feet and the sneaking
     *     of the moment in which it was made, so take a new one once the body has moved
     */
    public static boolean isFreeOfBlocks(
            CollisionGetter level,
            @Nullable Entity walker,
            AABB box,
            Predicate<BlockState> readAsAir,
            BlockFilter filter,
            CollisionContext body) {
        BlockCollisions<Boolean> hits =
                new BlockCollisions<>(
                        level,
                        new FilteredContext(body, filter),
                        box,
                        false,
                        (pos, shape) -> isBrokenCover(level, pos, readAsAir));
        while (hits.hasNext()) {
            if (!hits.next()) {
                return false;
            }
        }
        return level.noBorderCollision(walker, box);
    }

    /**
     * A body as vanilla's block sweep ({@link BlockCollisions}) asks it for shapes, with a filter:
     * the sweep gets each shape from {@link BlockReads#shape}. The other answers are those of the
     * body.
     *
     * @param body the body without the filter
     * @param filter what blocks are for the body
     */
    private record FilteredContext(CollisionContext body, BlockFilter filter)
            implements CollisionContext {
        @Override
        public VoxelShape getCollisionShape(BlockState state, CollisionGetter level, BlockPos pos) {
            return shape(level, pos, state, this.filter, this.body);
        }

        @Override
        public boolean isDescending() {
            return this.body.isDescending();
        }

        @Override
        public boolean isAbove(VoxelShape shape, BlockPos pos, boolean defaultValue) {
            return this.body.isAbove(shape, pos, defaultValue);
        }

        @Override
        public boolean isHoldingItem(Item item) {
            return this.body.isHoldingItem(item);
        }

        @Override
        public boolean alwaysCollideWithFluid() {
            return this.body.alwaysCollideWithFluid();
        }

        @Override
        public boolean canStandOnFluid(FluidState above, FluidState fluid) {
            return this.body.canStandOnFluid(above, fluid);
        }

        @Override
        public boolean isPlacement() {
            return this.body.isPlacement();
        }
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
        return isBrokenCover(level, pos, level.getBlockState(pos), readAsAir);
    }

    /**
     * Returns whether a block lies on water and counts as air there, as {@link
     * #isBrokenCover(BlockGetter, BlockPos, Predicate)}, for a reader that has the block already.
     *
     * @param state the block at the place
     */
    public static boolean isBrokenCover(
            BlockGetter level, BlockPos pos, BlockState state, Predicate<BlockState> readAsAir) {
        return readAsAir.test(state) && WaterSpots.isWater(level.getBlockState(pos.below()));
    }

    /**
     * Whether a place with a block in it is no place to stand, to graze or to rest: each fluid, and
     * each hazard but honey, a rail, a lit campfire and a cauldron of lava.
     */
    static boolean isHazard(BlockState state) {
        if (!state.getFluidState().isEmpty()) {
            return true;
        }
        Hazard kind = hazardOf(state);
        return kind != null
                && kind != Hazard.HONEY
                && kind != Hazard.RAIL
                && !CampfireBlock.isLitCampfire(state)
                && !state.is(Blocks.LAVA_CAULDRON);
    }
}
