package net.dumbcode.projectnublar.machine.rule;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.function.IntFunction;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/** The space a block needs at the time of a click or preview. Read the level on its game thread. */
public final class PlacementCells {
    private PlacementCells() {
        throw new AssertionError("No instances");
    }

    /**
     * One cell of the proposed block.
     *
     * @param pos position in the world
     * @param free true if the cell can take the block
     */
    public record Cell(BlockPos pos, boolean free) {
        /** Keeps the position even if the caller moves its cursor. */
        public Cell {
            pos = pos.immutable();
        }
    }

    /** A cell's index selects its shape. Its position selects the block to replace. */
    @FunctionalInterface
    public interface CellTest {
        /** Returns whether the cell at this index and world position is free. */
        boolean isFree(int index, BlockPos pos);
    }

    /** Checks every cell in placement order, including the cells after the first obstruction. */
    public static List<Cell> check(int count, IntFunction<BlockPos> position, CellTest test) {
        Objects.requireNonNull(position);
        Objects.requireNonNull(test);
        List<Cell> cells = new ArrayList<>(count);
        for (int index = 0; index < count; index++) {
            BlockPos pos = position.apply(index);
            cells.add(new Cell(pos, test.isFree(index, pos)));
        }
        return List.copyOf(cells);
    }

    /** Checks a machine cell. The machine tests its whole shape for entities once. */
    public static boolean isFree(Level level, BlockPos pos) {
        return isFree(level, pos, level);
    }

    private static boolean isFree(Level level, BlockPos pos, @Nullable BlockGetter blocks) {
        return level.isInValidBounds(pos) && blocks != null && isFree(blocks.getBlockState(pos));
    }

    static boolean isFree(BlockState existing) {
        return existing.canBeReplaced();
    }

    /**
     * Checks a generator cell against the border, the loaded blocks and the entities at the cell. A
     * missing chunk blocks placement. The player can be absent from the level's entity index.
     */
    public static boolean isFree(
            Level level,
            BlockPos pos,
            @Nullable BlockGetter loaded,
            BlockState state,
            @Nullable Player player,
            CollisionContext collision) {
        if (!level.getWorldBorder().isWithinBounds(pos) || !isFree(level, pos, loaded)) {
            return false;
        }
        return isUnobstructed(level, pos, state.getCollisionShape(level, pos, collision), player);
    }

    /**
     * Checks only the collision that a new part adds to a cell. Count the player even if the level
     * has not indexed them yet, with the same exclusions as the level's entity check.
     */
    public static boolean canAddPart(
            Level level,
            BlockPos pos,
            VoxelShape before,
            VoxelShape after,
            @Nullable Player player) {
        VoxelShape added = Shapes.joinUnoptimized(after, before, BooleanOp.ONLY_FIRST);
        boolean blocks =
                player != null
                        && player.blocksBuilding
                        && !player.isRemoved()
                        && !player.isSpectator();
        return isUnobstructed(level, pos, added, blocks ? player : null);
    }

    private static boolean isUnobstructed(
            Level level, BlockPos pos, VoxelShape local, @Nullable Player player) {
        if (local.isEmpty()) {
            return true;
        }
        VoxelShape shape = local.move(pos);
        return level.isUnobstructed(null, shape)
                && (player == null || clearOfPlayer(shape, player.getBoundingBox()));
    }

    // Intersect the occupied boxes only. A player in a gap does not block the cell.
    static boolean clearOfPlayer(VoxelShape shape, AABB player) {
        return shape.isEmpty()
                || !Shapes.joinIsNotEmpty(shape, Shapes.create(player), BooleanOp.AND);
    }

    /** Returns whether all cells can be placed when each cell has its own entity check. */
    public static boolean canPlace(List<Cell> cells) {
        for (Cell cell : cells) {
            if (!cell.free()) {
                return false;
            }
        }
        return true;
    }

    /** Checks all reserved cells and tests the machine's whole shape in world coordinates. */
    public static boolean canPlace(
            List<Cell> cells, VoxelShape shape, Predicate<VoxelShape> unobstructed) {
        return canPlace(cells) && (shape.isEmpty() || unobstructed.test(shape));
    }

    /** Finds the cells to mark on the client after a failed machine click. */
    public static List<Cell> blocked(Level level, List<Cell> cells, VoxelShape shape) {
        List<AABB> bodies = new ArrayList<>();
        if (!shape.isEmpty()) {
            // Use the same bodies as EntityGetter.isUnobstructed(null, shape).
            for (Entity entity : level.getEntities(null, shape.bounds())) {
                if (!entity.isRemoved() && entity.blocksBuilding) {
                    bodies.add(entity.getBoundingBox());
                }
            }
        }
        return blocked(cells, shape, bodies);
    }

    static List<Cell> blocked(List<Cell> cells, VoxelShape shape, List<AABB> bodies) {
        Set<Cell> result = new LinkedHashSet<>();
        for (Cell cell : cells) {
            if (!cell.free()) {
                result.add(cell);
            }
        }
        // A base can extend beyond its reserved cells. Mark only where a body touches it.
        for (AABB body : bodies) {
            VoxelShape overlap = Shapes.joinUnoptimized(shape, Shapes.create(body), BooleanOp.AND);
            if (overlap.isEmpty()) {
                continue;
            }
            for (BlockPos pos : BlockPos.betweenClosed(overlap.bounds())) {
                if (Shapes.joinIsNotEmpty(overlap, Shapes.block().move(pos), BooleanOp.AND)) {
                    result.add(new Cell(pos, false));
                }
            }
        }
        return List.copyOf(result);
    }
}
