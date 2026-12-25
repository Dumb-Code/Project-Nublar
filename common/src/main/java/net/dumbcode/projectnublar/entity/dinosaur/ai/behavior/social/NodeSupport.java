package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

import net.dumbcode.projectnublar.entity.dinosaur.BlockFilter;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.shapes.CollisionContext;
import org.jetbrains.annotations.Nullable;

/**
 * The rim rules of one dinosaur's path computation (fix P12c, cliff causes 1 and 5; every dinosaur,
 * herd or not: the lead saw "entities in general" fall). Vanilla types a node for a body wider than
 * one block by its whole footprint and takes {walkable, open} as walkable, so a Gallimimus node
 * with ground under 1 of its 4 columns was a walkable node, and A*, with no cost on a rim, ran
 * routes along rims and round pit corners. {@link #typeAt} keeps vanilla's type on a {@link
 * GroundSupport.Edge#FULL} node, makes a {@link GroundSupport.Edge#RIM} node {@code
 * DAMAGING_IN_NEIGHBOR} (malus 8: the route moves one block in where it can, and vanilla does not
 * cut corners on it) and a {@link GroundSupport.Edge#HANG} node {@code BLOCKED}. Made once per path
 * computation ({@code FenceAwareNodeEvaluator.prepare}); reads blocks only through the path's
 * region (no chunk loads), at most {@link BodyFit#NODE_GROUND_ROWS} per footprint column. The
 * search keeps the answer of each column ({@link Columns}), and vanilla the type of each node.
 */
public final class NodeSupport implements GroundSupport.ColumnGround {

    private final Mob mob;

    /** The body does not move while its path is computed, so one context serves every node. */
    private final CollisionContext context;

    /** What blocks are for the body: leaves that it passes are no ground. */
    private final BlockFilter filter;

    private final int footprint;
    private final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();

    /**
     * The columns and the node row {@link #grounded} reads; set by {@link #typeAt} for its count
     * only.
     */
    private @Nullable Columns columns;

    private int nodeY;

    /** The columns of a search: whether each one holds the body at a node in a row. */
    @FunctionalInterface
    public interface Columns {
        /** Returns the answer of {@link NodeSupport#isGrounded} for a column. */
        boolean isGrounded(int x, int y, int z);
    }

    NodeSupport(Mob mob, int footprint) {
        this.mob = mob;
        this.context = CollisionContext.of(mob);
        this.filter =
                mob instanceof Dinosaur dinosaur ? dinosaur.blockFilter() : BlockFilter.VANILLA;
        this.footprint = footprint;
    }

    /**
     * The type of the node (x, y, z) given vanilla's {@code vanilla} type: {@code BLOCKED} on a
     * hang, {@code DAMAGING_IN_NEIGHBOR} on a rim (only when that costs more than vanilla's type),
     * vanilla's otherwise. An {@code OPEN} node (no ground under any column at the node's own
     * floor) keeps its type: vanilla tests the fall from it itself. Planned drops stay allowed
     * (lead decision): up to {@link BodyFit#MAX_DROP} blocks for a calm animal, up to {@link
     * BodyFit#MAX_HUNT_DROP} for one with an attack target.
     *
     * @param columns the columns of the search
     */
    public PathType typeAt(Columns columns, int x, int y, int z, PathType vanilla) {
        if (vanilla == PathType.OPEN) {
            return vanilla;
        }
        this.columns = columns;
        this.nodeY = y;
        GroundSupport.Edge edge = GroundSupport.nodeEdge(x, z, this.footprint, this);
        this.columns = null;
        if (edge == GroundSupport.Edge.HANG) {
            return PathType.BLOCKED;
        }
        if (edge == GroundSupport.Edge.RIM
                && this.mob.getPathfindingMalus(PathType.DAMAGING_IN_NEIGHBOR)
                        > this.mob.getPathfindingMalus(vanilla)) {
            return PathType.DAMAGING_IN_NEIGHBOR;
        }
        return vanilla;
    }

    @Override
    public boolean grounded(int x, int z) {
        return this.columns.isGrounded(x, this.nodeY, z);
    }

    /**
     * Returns whether the column (x, z) grounds a node in the row {@code y} ({@link
     * GroundSupport#columnGrounds}): the first collision shape from the node cell down {@link
     * BodyFit#NODE_GROUND_ROWS} rows tops at most one step below the node floor. A fluid counts as
     * ground: water and lava are vanilla's own types and costs, and a body that goes over a shore
     * steps into the fluid, it does not fall.
     *
     * @param region the blocks of the search
     */
    public boolean isGrounded(BlockGetter region, int x, int y, int z) {
        for (int by = y; by > y - BodyFit.NODE_GROUND_ROWS; by--) {
            BlockState state = region.getBlockState(this.pos.set(x, by, z));
            if (!state.getFluidState().isEmpty()) {
                return true;
            }
            double top = BlockReads.groundTop(region, this.pos, state, this.filter, this.context);
            if (!Double.isNaN(top)) {
                return GroundSupport.columnGrounds(y, top);
            }
        }
        return false;
    }
}
