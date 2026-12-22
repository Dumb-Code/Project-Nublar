package net.dumbcode.projectnublar.entity.dinosaur.ai.util;

import it.unimi.dsi.fastutil.longs.Long2DoubleMap;
import it.unimi.dsi.fastutil.longs.Long2DoubleOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.BodyFit;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.dumbcode.projectnublar.util.DinoNeedsUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.PathNavigationRegion;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.pathfinder.PathfindingContext;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Set;

/**
 * The dinosaurs' node evaluator: vanilla walking paths with these changes.
 * <ul>
 *   <li>Electric fences and wire are {@link PathType#FENCE} (impassable) unless every need of the
 *       animal is at zero, when they are open and the animal walks up to break them. The exemption covers
 *       a node whose own footprint (the columns vanilla types, floor(hitbox width + 1) square) holds the
 *       fence; a species whose clearance box is wider than that footprint still gets the box test on the
 *       cells beside it.</li>
 *   <li>A node a herd member's clearance box does not fit at is {@link PathType#BLOCKED}
 *       ({@link BodyFit.PathProbe#fitsAt}). Vanilla sizes the body check in whole blocks (3 high for a 2.6
 *       hitbox) and takes a trapdoor or carpet as passable without a collision test, so it routes a
 *       Gallimimus through gaps 2.6-3.0 high that its 3.0 box forbids; the herd guard then stops the body
 *       there and the journey stalls (playtest 1 fix P6). The probe is made once per path computation
 *       ({@link #prepare}: group, box and cache lookups) and dropped in {@link #done}; the box test runs
 *       only on nodes vanilla accepted, reads blocks through the path's own region (no chunk loads), and
 *       vanilla caches the result per node for the path. The start node is used whatever its type
 *       (vanilla), so a body already in a tight spot can still path out to a node that fits.</li>
 *   <li>Cliff edges, for every dinosaur wider than one block (fix P12c, {@link BodyFit.NodeSupport}): a node
 *       whose centre has no ground under it (for a Gallimimus: ground under only 1 of its 4 columns) is
 *       {@link PathType#BLOCKED}; a rim node (ground under the centre, a drop of more than one step
 *       beside it) is {@link PathType#DAMAGING_IN_NEIGHBOR} (malus 8; {@code DANGER_OTHER} before the 26.1
 *       rename), so routes keep one block in from a rim where they can and do not cut corners along it.
 *       Planned drops onto solid ground stay allowed (lead decision): up to {@link BodyFit#MAX_DROP} blocks for
 *       a calm animal, up to {@link BodyFit#MAX_HUNT_DROP} for one with an attack target. Before P12c a 2-wide
 *       body's node counted as walkable with ground under any one column, so paths ran on rims and round pit
 *       corners, and turns and corner cutting dropped the body.</li>
 *   <li>The step rule (row B23a, {@link #findAcceptedNode}): the search plans only the rises that the body steps
 *       ({@link StepRule}), and no step onto a fence or a block with a gap. For a body that steps more than one
 *       block, a node that hangs over the edge of such a step ({@link #isOverStep}) is a rim, not a cliff.</li>
 *   <li>The places whose footprint holds an open door are noted for the navigation (row B52b,
 *       {@link #holdsOpenDoor}).</li>
 * </ul>
 * <p>
 * How vanilla 26.2 calls the two overrides ({@code WalkNodeEvaluator}): every node type comes from
 * {@code getCachedPathType}, which keeps {@link #getPathTypeOfMob} results per position for one path
 * computation and clears them in {@link #done}. {@code getPathTypeOfMob} types every block of the body
 * ({@code getPathTypeWithinMobBB}) through {@link #getPathType}, so a fence anywhere in the body reaches the
 * one-block check, and {@code fenceOpened} is set before the node's type is stored. {@link PathfindingContext}
 * caches only vanilla's block-state type ({@code getPathTypeFromState}, the server level's shared
 * {@code PathTypeCache}); {@link PathfindingContext#getBlockState} is not cached, so the fence test runs on
 * every call and one animal's open fence never enters a cache another animal reads.
 */
public class FenceAwareNodeEvaluator extends WalkNodeEvaluator {

    /** Two heights this close are equal. In blocks. */
    private static final double EPSILON = 1.0E-4;
    /**
     * The highest step of a herd member, in blocks. Its guard ({@code HerdMoveControl}) tests the body at its own
     * height and one block up, so it holds the body at each higher step.
     */
    private static final double GUARDED_STEP = 1.0;

    /**
     * The three electric blocks. The search tests each block that the body covers at each place, and a lookup in
     * the registry for each test was a third of its time.
     */
    private final Block wire = BlockInit.ELECTRIC_FENCE.get();
    private final Block lowPost = BlockInit.LOW_SECURITY_ELECTRIC_FENCE_POST.get();
    private final Block highPost = BlockInit.HIGH_SECURITY_ELECTRIC_FENCE_POST.get();

    /** The herd member's box test for the path being computed; {@code null} when the guard does not run for it. */
    private @Nullable BodyFit.PathProbe probe;
    /** The dinosaur's rim rules for the path being computed; {@code null} for a mob that is not a dinosaur or is one column wide. */
    private @Nullable BodyFit.NodeSupport edges;
    /** Set while a node's blocks are typed when a fence in them was opened for a desperate animal. */
    private boolean fenceOpened;
    /** The highest rise that the body steps on this path, in blocks. */
    private double step;
    /** Where the feet of the body stand at the node whose neighbours are searched. */
    private double fromFeet;
    /** How many calls of {@link #findAcceptedNode} run: vanilla calls it again for each cell of a rise. */
    private int searchDepth;
    /** Scratch position of the step rule. */
    private final BlockPos.MutableBlockPos cell = new BlockPos.MutableBlockPos();
    /** The heights of {@link #feetAt} by place, for one search: the search asks for a place up to 9 times. */
    private final Long2DoubleMap feetHeights = new Long2DoubleOpenHashMap();
    /** The places of the last search whose footprint holds an open door. */
    private final LongSet openDoorNodes = new LongOpenHashSet();

    @Override
    public void prepare(PathNavigationRegion region, Mob mob) {
        super.prepare(region, mob);
        this.openDoorNodes.clear();
        this.feetHeights.clear();
        this.probe = mob instanceof Dinosaur dinosaur ? BodyFit.pathProbe(dinosaur) : null;
        this.edges = mob instanceof Dinosaur dinosaur ? BodyFit.nodeSupport(dinosaur) : null;
        this.fenceOpened = false;
        this.step = this.probe == null ? mob.maxUpStep() : Math.min(mob.maxUpStep(), GUARDED_STEP);
    }

    @Override
    public void done() {
        this.probe = null;
        this.edges = null;
        this.feetHeights.clear();
        super.done();
    }

    /**
     * The node check: vanilla's whole-body typing, then the cliff-edge rules (fix P12c), then the clearance
     * box. A node whose fence was opened keeps its vanilla type, so the walk up to the fence stays as it was;
     * a node vanilla refused is not read again.
     */
    @Override
    public PathType getPathTypeOfMob(PathfindingContext context, int x, int y, int z, Mob mob) {
        this.fenceOpened = false;
        PathType type = super.getPathTypeOfMob(context, x, y, z, mob);
        if (this.fenceOpened || mob.getPathfindingMalus(type) < 0F) {
            return type;
        }
        if (this.edges != null) {
            type = this.edges.typeAt(context.level(), x, y, z, type);
            if (mob.getPathfindingMalus(type) < 0F) {
                if (!this.isOverStep(context.level(), x, y, z)) {
                    return type;
                }
                type = PathType.DAMAGING_IN_NEIGHBOR;
            }
        }
        if (this.probe != null && !this.probe.fitsAt(context.level(), x, y, z)) {
            return PathType.BLOCKED;
        }
        return type;
    }

    /**
     * The one-block check. Vanilla's mob-aware check calls it for every block the mob's body covers,
     * so a large dinosaur only plans steps its whole body fits through, and a fence anywhere in that
     * space blocks the step.
     */
    @Override
    public PathType getPathType(PathfindingContext context, int x, int y, int z) {
        if (this.isFenceOrWire(context.getBlockState(new BlockPos(x, y, z)))) {
            if (this.mob instanceof Dinosaur dinosaur && DinoNeedsUtils.allNeedsAtZero(dinosaur)) {
                this.fenceOpened = true;
                return PathType.OPEN;
            }
            return PathType.FENCE;
        }
        return super.getPathType(context, x, y, z);
    }

    /** Vanilla's types of the blocks that the body covers. Notes the place when one of them is an open door. */
    @Override
    public Set<PathType> getPathTypeWithinMobBB(PathfindingContext context, int x, int y, int z) {
        Set<PathType> types = super.getPathTypeWithinMobBB(context, x, y, z);
        if (types.contains(PathType.DOOR_OPEN)) {
            this.openDoorNodes.add(BlockPos.asLong(x, y, z));
        }
        return types;
    }

    /** Whether the footprint at a node of the last search holds an open door. Reads no block. */
    boolean holdsOpenDoor(Node node) {
        return this.openDoorNodes.contains(BlockPos.asLong(node.x, node.y, node.z));
    }

    @Override
    public int getNeighbors(Node[] neighbors, Node node) {
        this.fromFeet = this.feetAt(node.x, node.y, node.z);
        return super.getNeighbors(neighbors, node);
    }

    /**
     * The step rule (row B23a). Vanilla tries the whole blocks of the step height as rise cells. Here the search
     * tries them rounded up, so it finds a bank of 2.5 blocks for a step of 2.5, and then refuses a node that lies
     * higher than the body steps. A budget of 0 stays 0: vanilla gives it under a low roof and on honey. The calls
     * that vanilla makes inside this one count the cells of one rise down, so they keep their budget. They end at
     * the first cell in which the feet stand too high: they stand no lower in the cells above it, and typing the
     * whole body in each of those costs the most in a search.
     */
    @Override
    protected @Nullable Node findAcceptedNode(int x, int y, int z, int jumpSize, double nodeHeight,
                                              Direction travelDirection, PathType blockPathTypeCurrent) {
        if (this.searchDepth > 0) {
            return StepRule.allowed(this.feetAt(x, y, z) - this.fromFeet, this.step)
                    ? super.findAcceptedNode(x, y, z, jumpSize, nodeHeight, travelDirection, blockPathTypeCurrent)
                    : null;
        }
        int riseCells = jumpSize > 0 ? StepRule.riseCells(this.step) : jumpSize;
        Node node;
        this.searchDepth++;
        try {
            node = super.findAcceptedNode(x, y, z, riseCells, nodeHeight, travelDirection, blockPathTypeCurrent);
        } finally {
            this.searchDepth--;
        }
        return node == null || node.y < y || this.canStepTo(node) ? node : null;
    }

    /** Whether the body can go from the node whose neighbours are searched to this one, which is not lower. */
    private boolean canStepTo(Node node) {
        double feet = this.feetAt(node.x, node.y, node.z);
        double rise = feet - this.fromFeet;
        return rise <= EPSILON || (StepRule.allowed(rise, this.step) && this.isStepFree(node, feet));
    }

    /**
     * Whether no block between the old and the new height of the feet stops a step up (D387): a fence, a wall, a
     * gate, an electric post or a wire, a shape taller than one block, or a shape with a gap.
     */
    private boolean isStepFree(Node node, double feet) {
        BlockGetter level = this.currentContext.level();
        for (int y = Mth.floor(this.fromFeet + EPSILON); y < Mth.ceil(feet - EPSILON); y++) {
            for (int dx = 0; dx < this.entityWidth; dx++) {
                for (int dz = 0; dz < this.entityDepth; dz++) {
                    if (stopsStep(level, this.cell.set(node.x + dx, y, node.z + dz))) {
                        return false;
                    }
                }
            }
        }
        return true;
    }

    private static boolean stopsStep(BlockGetter level, BlockPos pos) {
        if (isFenceLike(level, pos)) {
            return true;
        }
        BlockState state = level.getBlockState(pos);
        if (state.isCollisionShapeFullBlock(level, pos)) {
            return false;
        }
        VoxelShape shape = state.getCollisionShape(level, pos);
        return !shape.isEmpty() && (shape.max(Direction.Axis.Y) > 1.0 + EPSILON || hasGap(shape));
    }

    /** Whether there is free space between two parts of a shape that face each other, as between table legs. */
    private static boolean hasGap(VoxelShape shape) {
        List<AABB> parts = shape.toAabbs();
        for (AABB low : parts) {
            for (AABB high : parts) {
                for (Direction.Axis axis : Direction.Axis.VALUES) {
                    // For two parts that face each other the intersection is the space between them.
                    if (areApart(low, high, axis)
                            && Shapes.joinIsNotEmpty(Shapes.create(low.intersect(high)), shape, BooleanOp.ONLY_FIRST)) {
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
            if (other != axis && (low.max(other) <= high.min(other) || high.max(other) <= low.min(other))) {
                return false;
            }
        }
        return low.max(axis) < high.min(axis);
    }

    /**
     * The height at which the feet stand at a node: the highest floor under the footprint. Vanilla's floor level is
     * the top of the block under the first column. A carpet and thin snow lie in the cell of the node itself, so
     * they count here too.
     */
    private double feetAt(int x, int y, int z) {
        long place = BlockPos.asLong(x, y, z);
        double known = this.feetHeights.getOrDefault(place, Double.NaN);
        if (!Double.isNaN(known)) {
            return known;
        }

        double feet = Double.NEGATIVE_INFINITY;
        for (int dx = 0; dx < this.entityWidth; dx++) {
            for (int dz = 0; dz < this.entityDepth; dz++) {
                double layer = this.layerTop(this.cell.set(x + dx, y, z + dz), dx, dz);
                feet = Math.max(feet, layer > 0 ? y + layer : this.getFloorLevel(this.cell));
            }
        }
        this.feetHeights.put(place, feet);
        return feet;
    }

    /**
     * The top of what lies under the body in one cell of the node's own row, 0 for nothing. A door panel and an
     * opened fence are beside or in front of the body, not under it.
     */
    private double layerTop(BlockPos cell, int dx, int dz) {
        BlockGetter level = this.currentContext.level();
        BlockState state = level.getBlockState(cell);
        if (state.isAir() || state.getBlock() instanceof DoorBlock) {
            return 0;
        }
        VoxelShape shape = state.getCollisionShape(level, cell);
        if (shape.isEmpty() || isFenceLike(level, cell)) {
            return 0;
        }
        double half = this.mob.getBbWidth() / 2.0;
        double middleX = this.entityWidth / 2.0 - dx;
        double middleZ = this.entityDepth / 2.0 - dz;
        double top = 0;
        for (AABB part : shape.toAabbs()) {
            boolean isUnderBody = part.maxX > middleX - half && part.minX < middleX + half
                    && part.maxZ > middleZ - half && part.minZ < middleZ + half;
            if (isUnderBody) {
                top = Math.max(top, part.maxY);
            }
        }
        return top;
    }

    /**
     * Whether the body hangs over the edge of a step that it can take: under each column of the footprint lies
     * ground at most one step of this body below its feet. The rim rules ({@link BodyFit.NodeSupport}) know steps
     * of one block only. Without this a 3-wide body finds no way up a higher bank, because its middle is still over
     * the low ground when its front stands on the bank.
     */
    private boolean isOverStep(BlockGetter level, int x, int y, int z) {
        if (this.step <= GUARDED_STEP) {
            return false;
        }
        double lowest = this.feetAt(x, y, z) - this.step;
        for (int dx = 0; dx < this.entityWidth; dx++) {
            for (int dz = 0; dz < this.entityDepth; dz++) {
                if (!isStepBelow(level, this.cell.set(x + dx, y, z + dz), lowest)) {
                    return false;
                }
            }
        }
        return true;
    }

    /** Whether the first collision shape from a cell down has its top at {@code lowest} or higher. */
    private static boolean isStepBelow(BlockGetter level, BlockPos.MutableBlockPos cell, double lowest) {
        while (cell.getY() + 1 >= lowest - EPSILON) {
            VoxelShape shape = level.getBlockState(cell).getCollisionShape(level, cell);
            if (!shape.isEmpty()) {
                return cell.getY() + shape.max(Direction.Axis.Y) >= lowest - EPSILON;
            }
            cell.move(Direction.DOWN);
        }
        return false;
    }

    /**
     * Returns whether a block is a fence, a wall, a fence gate (open or closed), an electric fence post or a wire.
     *
     * @param level the blocks to read
     * @param pos   the place of the block
     */
    public static boolean isFenceLike(BlockGetter level, BlockPos pos) {
        return BodyFit.isFenceLike(level, pos);
    }

    private boolean isFenceOrWire(BlockState state) {
        return state.is(this.lowPost) || state.is(this.highPost) || state.is(this.wire);
    }
}
