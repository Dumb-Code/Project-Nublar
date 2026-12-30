package net.dumbcode.projectnublar.entity.dinosaur.ai.util;

import net.dumbcode.projectnublar.entity.dinosaur.BlockReads;
import net.minecraft.core.Direction;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.Path;
import org.jetbrains.annotations.Nullable;

/**
 * A plain gap in a wall, through which a path leads (F2.2, rule 4). It counts when the trunk of the
 * body has no room to turn in it, and when the wall is no deeper than the trunk is long: a longer
 * one is a lane. In a wider gap the animal needs no line, and its middle may lie far off its path.
 *
 * <p>A post, a tree or a pillar is no wall: beside the gap the wall is at least {@value
 * #WALL_BLOCKS} blocks long.
 *
 * @param way the direction in which the path goes through the gap
 * @param face the side of the wall to which the body comes, on the axis of {@code way}, in blocks
 * @param depth how deep the wall is, in blocks
 * @param middle the middle of the gap, on the other horizontal axis, in blocks
 */
record WallGap(Direction way, int face, int depth, double middle) {
    /** So many blocks of a wall beside a gap are looked at: a thick tree has two (a guess). */
    private static final int WALL_BLOCKS = 4;

    /** Tells where the walls are, for the body that goes on the path. */
    @FunctionalInterface
    interface Walls {
        /**
         * Returns whether the body can neither go under nor step over the blocks of a column.
         *
         * @param feet the height of its feet
         */
        boolean isWall(int x, int feet, int z);
    }

    /** The free blocks of a row: from the first one up to before the end. */
    private record Row(int first, int end) {}

    /**
     * Returns the gap that a path enters at a place, or null for none.
     *
     * @param walls where the walls are
     * @param path the path
     * @param place a place of it, neither the first one nor the last one
     * @param body the animal
     */
    static @Nullable WallGap at(Walls walls, Path path, int place, PassPoints.Walker body) {
        int x = path.getNode(place + 1).x - path.getNode(place - 1).x;
        int z = path.getNode(place + 1).z - path.getNode(place - 1).z;
        Direction east = x > 0 ? Direction.EAST : Direction.WEST;
        Direction south = z > 0 ? Direction.SOUTH : Direction.NORTH;
        double most = 2 * (body.trunkReach() + CurveLook.ROOM);
        WallGap alongX = x == 0 ? null : along(walls, path, place, body, east, most);
        WallGap alongZ = z == 0 ? null : along(walls, path, place, body, south, most);
        if (alongX != null && alongZ != null) {
            return null;
        }
        return alongX == null ? alongZ : alongX;
    }

    private static @Nullable WallGap along(
            Walls walls, Path path, int place, PassPoints.Walker body, Direction way, double most) {
        int cells = BlockReads.cells(body.width());
        Row row = row(walls, path.getNode(place), cells, way, most);
        if (row == null || row(walls, path.getNode(place - 1), cells, way, most) != null) {
            return null;
        }
        int front = front(path.getNode(place), cells, way);
        int first = row.first;
        int end = row.end;
        int depth = 0;
        for (int i = place; row != null; i++) {
            Node node = path.getNode(i);
            depth = Math.abs(front(node, cells, way) - front) + 1;
            if (node instanceof DoorAim.DoorNode
                    || node instanceof JumpEdge.Landing
                    || depth > 2 * body.trunkReach()) {
                return null;
            }
            first = Math.max(first, row.first);
            end = Math.min(end, row.end);
            boolean isLast = i + 1 == path.getNodeCount();
            row = isLast ? null : row(walls, path.getNode(i + 1), cells, way, most);
        }
        int face = isForward(way) ? front : front + 1;
        return new WallGap(way, face, depth, (first + end) / 2.0);
    }

    private static boolean isForward(Direction way) {
        return way.getAxisDirection() == Direction.AxisDirection.POSITIVE;
    }

    /** Returns the front row of blocks of a body at a place. */
    private static int front(Node node, int cells, Direction way) {
        int first = way.getAxis() == Direction.Axis.X ? node.x : node.z;
        return isForward(way) ? first + cells - 1 : first;
    }

    /** Returns the free blocks of the front row of a body between two walls, or null for none. */
    private static @Nullable Row row(
            Walls walls, Node node, int cells, Direction way, double most) {
        int front = front(node, cells, way);
        int side = way.getAxis() == Direction.Axis.X ? node.z : node.x;
        int first = side;
        while (!isWall(walls, node, front, first - 1, way)) {
            first--;
            if (side + cells - first >= most) {
                return null;
            }
        }
        int end = side + cells;
        while (!isWall(walls, node, front, end, way)) {
            end++;
            if (end - first >= most) {
                return null;
            }
        }
        for (int i = 1; i < WALL_BLOCKS; i++) {
            if (!isWall(walls, node, front, first - 1 - i, way)
                    || !isWall(walls, node, front, end + i, way)) {
                return null;
            }
        }
        return new Row(first, end);
    }

    private static boolean isWall(Walls walls, Node node, int front, int side, Direction way) {
        return way.getAxis() == Direction.Axis.X
                ? walls.isWall(front, node.y, side)
                : walls.isWall(side, node.y, front);
    }
}
