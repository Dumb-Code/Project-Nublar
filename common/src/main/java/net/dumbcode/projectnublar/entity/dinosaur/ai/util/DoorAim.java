package net.dumbcode.projectnublar.entity.dinosaur.ai.util;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.util.Mth;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The line on which a body walks through an open door, beside the panel (row B52b). An open door
 * keeps its panel, 3/16 of a block thick, on one side of the opening. A path runs through the
 * middle of the block, so a body that nearly fills the opening catches on the panel. The line runs
 * through the middle of the free part.
 *
 * @param way the direction in which the body goes through the door
 * @param doorCentre the middle of the body at the door's path node, on the axis of {@code way}
 * @param line the middle of the free part of the opening, on the other horizontal axis
 */
record DoorAim(Direction way, double doorCentre, double line) {

    /** The body lines up for a door from this many blocks before it. */
    private static final int REACH_BLOCKS = 3;

    /** The body keeps to the line until it is this many blocks past the door. */
    private static final double RELEASE_BLOCKS = 1.0;

    /** A body farther than this beside the line first walks on along its path. In blocks. */
    private static final double SIDE_BLOCKS = 1.0;

    /**
     * Path nodes before the next one in which a door can still be less than {@link #RELEASE_BLOCKS}
     * behind the body: vanilla goes on to the next node of a 3-wide body up to 2 blocks early.
     */
    private static final int NODES_BACK = 4;

    /**
     * Returns the place to walk to because of an open door on the path, or {@code null} for none:
     * level with the next path node, or straight on where the path turns off behind the door.
     *
     * <p>It reads the doors again at each call, so a door that closes ends this at once. It reads
     * no block when no {@link DoorNode} is near. It goes on past the path nodes beside which the
     * body already is: vanilla asks the body to come within half its width of a node, and the line
     * can lie farther from it.
     *
     * @param level the blocks to read
     * @param path the path that the body walks on, not at its end
     * @param feet the place of the body
     * @param width the hitbox width of the body, in blocks
     */
    static @Nullable Vec3 steer(BlockGetter level, Path path, Vec3 feet, float width) {
        int next = path.getNextNodeIndex();
        int last = Math.min(next + REACH_BLOCKS, path.getNodeCount() - 1);
        for (int door = Math.max(0, next - NODES_BACK); door <= last; door++) {
            double reach = door < next ? RELEASE_BLOCKS : REACH_BLOCKS;
            if (path.getNode(door) instanceof DoorNode
                    && isNear(centreOf(path, door, width), feet, reach)) {
                DoorAim aim = of(level, path.getNodePos(door), travelAt(path, door), width);
                if (aim != null
                        && aim.along(feet) <= RELEASE_BLOCKS
                        && aim.beside(feet) <= SIDE_BLOCKS) {
                    return aim.follow(path, door, feet, width);
                }
            }
        }
        return null;
    }

    private static boolean isNear(Vec3 centre, Vec3 feet, double reach) {
        return Math.abs(centre.x - feet.x) <= reach && Math.abs(centre.z - feet.z) <= reach;
    }

    /** Where the middle of the body stands at a path node, as {@link Path#getEntityPosAtNode}. */
    private static Vec3 centreOf(Path path, int index, float width) {
        double half = Mth.floor(width + 1F) / 2.0;
        return Vec3.atLowerCornerOf(path.getNodePos(index)).add(half, 0, half);
    }

    /** The way from the path node before a door to the one after it. */
    private static Vec3i travelAt(Path path, int door) {
        BlockPos before = path.getNodePos(Math.max(0, door - 1));
        BlockPos after = path.getNodePos(Math.min(door + 1, path.getNodeCount() - 1));
        return after.subtract(before);
    }

    private @Nullable Vec3 follow(Path path, int door, Vec3 feet, float width) {
        double along = this.along(feet);
        while (!path.isDone()
                && this.isInLine(path, door, path.getNextNodeIndex())
                && this.along(centreOf(path, path.getNextNodeIndex(), width)) <= along) {
            path.advance();
        }
        if (path.isDone()) {
            return null;
        }

        int next = path.getNextNodeIndex();
        if (this.isInLine(path, door, next)) {
            Vec3 centre = centreOf(path, next, width);
            return this.at(this.along(centre), centre.y);
        }
        boolean goesStraightOn = next > door && this.isInLine(path, door, door + 1);
        return goesStraightOn ? this.at(along + RELEASE_BLOCKS, feet.y) : null;
    }

    /**
     * Whether a path node lies straight before or behind the door, so that the line leads to it.
     */
    private boolean isInLine(Path path, int door, int index) {
        Direction.Axis across = this.way.getClockWise().getAxis();
        return path.getNodePos(index).get(across) == path.getNodePos(door).get(across);
    }

    /**
     * Returns the line through the open door at a path node.
     *
     * <p>The opening is the footprint of the node. A second open door beside it, as in a double
     * door, belongs to the opening too.
     *
     * @param level the blocks to read; only the row of the feet is read
     * @param node the path node: the block of the footprint with the lowest x and z
     * @param travel the way from the path node before the door to the one after it
     * @param width the hitbox width of the body, in blocks
     * @return the line, or {@code null} when a door in the opening is closed, when the path does
     *     not go through the door on the axis that the door faces, or when the body is wider than
     *     the free part
     */
    static @Nullable DoorAim of(BlockGetter level, BlockPos node, Vec3i travel, float width) {
        int cells = Mth.floor(width + 1F);
        BlockState door = openDoor(level, node, node.offset(cells - 1, 0, cells - 1));
        if (door == null) {
            return null;
        }
        Direction.Axis axis = door.getValue(DoorBlock.FACING).getAxis();
        int steps = travel.get(axis);
        if (steps == 0) {
            return null;
        }

        Direction.Axis across = axis == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X;
        BlockPos from = node;
        BlockPos to = node.relative(across, cells - 1).relative(axis, cells - 1);
        if (isDoorBeside(level, from.relative(across, -1), axis, cells)) {
            from = from.relative(across, -1);
        }
        if (isDoorBeside(level, node.relative(across, cells), axis, cells)) {
            to = to.relative(across, 1);
        }
        double line = freeMiddle(level, from, to, across, node.get(across) + cells / 2.0, width);
        if (Double.isNaN(line)) {
            return null;
        }
        Direction.AxisDirection sign =
                steps > 0 ? Direction.AxisDirection.POSITIVE : Direction.AxisDirection.NEGATIVE;
        return new DoorAim(
                Direction.fromAxisAndDirection(axis, sign), node.get(axis) + cells / 2.0, line);
    }

    /**
     * Returns the first open door between two corners of a floor area, or {@code null} for none.
     */
    private static @Nullable BlockState openDoor(BlockGetter level, BlockPos from, BlockPos to) {
        for (BlockPos cell : BlockPos.betweenClosed(from, to)) {
            BlockState state = level.getBlockState(cell);
            if (state.getBlock() instanceof DoorBlock && state.getValue(DoorBlock.OPEN)) {
                return state;
            }
        }
        return null;
    }

    /**
     * Whether the row of blocks beside the footprint holds an open door that faces the same way.
     */
    private static boolean isDoorBeside(
            BlockGetter level, BlockPos start, Direction.Axis axis, int cells) {
        BlockState door = openDoor(level, start, start.relative(axis, cells - 1));
        return door != null && door.getValue(DoorBlock.FACING).getAxis() == axis;
    }

    /**
     * Returns the middle of the part of the opening that no panel fills, or NaN when a door in it
     * is closed or the body is wider than that part. A panel bounds the side of {@code middle}, the
     * middle of the footprint, on which it lies.
     */
    private static double freeMiddle(
            BlockGetter level,
            BlockPos from,
            BlockPos to,
            Direction.Axis across,
            double middle,
            float width) {
        double low = from.get(across);
        double high = to.get(across) + 1.0;
        for (BlockPos cell : BlockPos.betweenClosed(from, to)) {
            BlockState state = level.getBlockState(cell);
            if (!(state.getBlock() instanceof DoorBlock)) {
                continue;
            }
            if (!state.getValue(DoorBlock.OPEN)) {
                return Double.NaN;
            }
            AABB panel = state.getCollisionShape(level, cell).bounds().move(cell);
            if (panel.getCenter().get(across) < middle) {
                low = Math.max(low, panel.max(across));
            } else {
                high = Math.min(high, panel.min(across));
            }
        }
        return high - low < width ? Double.NaN : (low + high) / 2.0;
    }

    /** Returns how far a place is past the door, in blocks: 0 at the door, negative before it. */
    double along(Vec3 place) {
        double onAxis = place.get(this.way.getAxis());
        return (onAxis - this.doorCentre) * this.way.getAxisDirection().getStep();
    }

    /** Returns how far a place is beside the line, in blocks, 0 or more. */
    double beside(Vec3 place) {
        double across = this.way.getAxis() == Direction.Axis.X ? place.z : place.x;
        return Math.abs(across - this.line);
    }

    /**
     * Returns the place on the line that is a given way past the door.
     *
     * @param along the way past the door, in blocks ({@link #along})
     * @param y the height of the place
     */
    Vec3 at(double along, double y) {
        double onAxis = this.doorCentre + along * this.way.getAxisDirection().getStep();
        return this.way.getAxis() == Direction.Axis.X
                ? new Vec3(onAxis, y, this.line)
                : new Vec3(this.line, y, onAxis);
    }

    /** A path node whose footprint held an open door when the path was made. */
    static final class DoorNode extends Node {
        /**
         * Makes a copy of a path node with the mark.
         *
         * @param node the node of the search
         */
        DoorNode(Node node) {
            super(node.x, node.y, node.z);
            this.type = node.type;
            this.costMalus = node.costMalus;
            this.closed = node.closed;
            this.walkedDistance = node.walkedDistance;
            this.g = node.g;
            this.h = node.h;
            this.f = node.f;
        }
    }
}
