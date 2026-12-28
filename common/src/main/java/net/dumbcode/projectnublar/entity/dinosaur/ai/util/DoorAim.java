package net.dumbcode.projectnublar.entity.dinosaur.ai.util;

import java.util.function.Predicate;
import net.dumbcode.projectnublar.entity.dinosaur.BlockFilter;
import net.dumbcode.projectnublar.entity.dinosaur.BlockReads;
import net.dumbcode.projectnublar.entity.dinosaur.ProbeGrid;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * The line on which a body walks through an open door or an open gate.
 *
 * <ul>
 *   <li><b>Door</b> (row B52b): an open door keeps its panel, 3/16 of a block thick, on one side of
 *       the opening. A path runs through the middle of the block, so a body that nearly fills the
 *       opening catches on the panel. The line runs through the middle of the free part.
 *   <li><b>Gate</b> (BD-33, {@link Gates}): the line runs through the middle of the gap, so the
 *       animal comes square through it and does not clip a post. An open gate has no collision
 *       shape, so its whole width is free.
 * </ul>
 *
 * <p>Below, "door" stands for both. Nothing here opens one.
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

    /**
     * The body walks to a place on the line that it reaches in so many ticks (start values), but no
     * nearer than {@value #LEAST_LEAD_BLOCKS} blocks and no farther than {@value
     * #MOST_LEAD_BLOCKS}. With a nearer place a runner swings past the line. With a farther one a
     * walking body that comes from a block beside the line is not on it at the gate, and touches
     * the post.
     */
    private static final double LEAD_TICKS = 5;

    private static final double LEAST_LEAD_BLOCKS = 0.7;
    private static final double MOST_LEAD_BLOCKS = 1.0;

    /** A body farther than this beside the line first walks on along its path. In blocks. */
    private static final double SIDE_BLOCKS = 1.0;

    /**
     * Path nodes before the next one in which a door can still be less than {@link #RELEASE_BLOCKS}
     * behind the body: vanilla goes on to the next node of a 3-wide body up to 2 blocks early.
     */
    private static final int NODES_BACK = 4;

    /** A body steps over what is at most this high beside a gate. In blocks. */
    private static final double LOW_BLOCKS = 0.5;

    /**
     * The gates that a body lines up with, and from where.
     *
     * @param isTagged whether a block is one of the gates, open or closed. A test of its own,
     *     because a unit test has no block tags
     * @param filter what blocks are for the body
     * @param placesAhead how many of the next places of the path count; 0 for no gate
     * @param alignBlocks the body lines up from this many blocks before a gate
     * @param sideBlocks a body farther than this beside the line first walks on along its path
     */
    record Gates(
            Predicate<BlockState> isTagged,
            BlockFilter filter,
            int placesAhead,
            double alignBlocks,
            double sideBlocks) {
        /** Doors only. */
        static final Gates NONE = new Gates(state -> false, BlockFilter.VANILLA, 0, 0, 0);

        /** Whether a block is a gate that can stand open and that faces a side. */
        private boolean isGate(BlockState state) {
            return state.hasProperty(BlockStateProperties.OPEN)
                    && state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)
                    && this.isTagged.test(state);
        }

        /** Whether an open gate stands in the footprint of a body at a path node. */
        boolean isOpenGateAt(BlockGetter level, BlockPos node, float width) {
            int cells = BlockReads.cells(width);
            for (BlockPos cell :
                    BlockPos.betweenClosed(node, node.offset(cells - 1, 0, cells - 1))) {
                BlockState state = level.getBlockState(cell);
                if (this.isGate(state) && state.getValue(BlockStateProperties.OPEN)) {
                    return true;
                }
            }
            return false;
        }
    }

    /**
     * Returns the place to walk to because of an open door on the path, or {@code null} for none:
     * level with the next path node, or straight on where the path turns off behind the door. The
     * next node can be many blocks away, so the place is never far ahead: the body comes to the
     * line first, and then goes straight on.
     *
     * <p>It reads the doors again at each call, so a door that closes ends this at once. It reads
     * no block when no {@link DoorNode} is near. It goes on past the path nodes beside which the
     * body already is: vanilla asks the body to come within half its width of a node, and the line
     * can lie farther from it. So the path can be at its end afterwards.
     *
     * @param level the blocks to read
     * @param path the path that the body walks on, not at its end
     * @param feet the place of the body
     * @param width the hitbox width of the body, in blocks
     * @param speed how fast the body moves now, in blocks per tick
     * @param gates the gates that count beside the doors
     */
    static @Nullable Vec3 steer(
            BlockGetter level, Path path, Vec3 feet, float width, double speed, Gates gates) {
        int next = path.getNextNodeIndex();
        int ahead = Math.max(REACH_BLOCKS, gates.placesAhead - 1);
        int last = Math.min(next + ahead, path.getNodeCount() - 1);
        for (int door = Math.max(0, next - NODES_BACK); door <= last; door++) {
            if (!(path.getNode(door) instanceof DoorNode node)) {
                continue;
            }
            boolean isGate = node instanceof GateNode;
            if (isGate && door - next >= gates.placesAhead) {
                continue;
            }
            double before = isGate ? gates.alignBlocks : REACH_BLOCKS;
            double reach = door < next ? RELEASE_BLOCKS : before;
            if (!isNear(centreOf(path, door, width), feet, reach)) {
                continue;
            }
            DoorAim aim = of(level, path.getNodePos(door), travelAt(path, door), width, gates);
            if (aim != null
                    && aim.along(feet) <= RELEASE_BLOCKS
                    && aim.beside(feet) <= (isGate ? gates.sideBlocks : SIDE_BLOCKS)) {
                return aim.follow(path, door, feet, width, speed);
            }
        }
        return null;
    }

    /** Whether an open door, and no gate, is at a path node, and the body fits through it. */
    static boolean isOpenAt(BlockGetter level, Path path, int door, float width) {
        Node node = path.getNode(door);
        return node instanceof DoorNode
                && !(node instanceof GateNode)
                && of(level, path.getNodePos(door), travelAt(path, door), width, Gates.NONE)
                        != null;
    }

    private static boolean isNear(Vec3 centre, Vec3 feet, double reach) {
        return Math.abs(centre.x - feet.x) <= reach && Math.abs(centre.z - feet.z) <= reach;
    }

    /** Where the middle of the body stands at a path node, as {@link ProbeGrid#placeOnPath}. */
    private static Vec3 centreOf(Path path, int index, float width) {
        Node node = path.getNode(index);
        return new Vec3(
                ProbeGrid.nodeCentre(node.x, width), node.y, ProbeGrid.nodeCentre(node.z, width));
    }

    /** The way from the path node before a door to the one after it. */
    private static Vec3i travelAt(Path path, int door) {
        BlockPos before = path.getNodePos(Math.max(0, door - 1));
        BlockPos after = path.getNodePos(Math.min(door + 1, path.getNodeCount() - 1));
        return after.subtract(before);
    }

    private @Nullable Vec3 follow(Path path, int door, Vec3 feet, float width, double speed) {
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
            double farthest =
                    along + Math.clamp(LEAD_TICKS * speed, LEAST_LEAD_BLOCKS, MOST_LEAD_BLOCKS);
            double place = this.along(centreOf(path, next, width));
            // Not only to the next place: the body would come to it at a slant, and swing past the
            // line in its turn there.
            for (int i = next + 1; place < farthest && this.goesOnAlongLine(path, door, i); i++) {
                place = this.along(centreOf(path, i, width));
            }
            return this.at(Math.min(place, farthest), centreOf(path, next, width).y);
        }
        boolean goesStraightOn = next > door && this.isInLine(path, door, door + 1);
        return goesStraightOn ? this.at(along + RELEASE_BLOCKS, feet.y) : null;
    }

    /**
     * Whether the line leads on to a path node from the one before it, on foot and on level ground.
     */
    private boolean goesOnAlongLine(Path path, int door, int index) {
        if (index >= path.getNodeCount()
                || !this.isInLine(path, door, index)
                || path.getNode(index) instanceof JumpEdge.Landing) {
            return false;
        }
        BlockPos step = path.getNodePos(index).subtract(path.getNodePos(index - 1));
        return step.getY() == 0
                && step.get(this.way.getAxis()) * this.way.getAxisDirection().getStep() > 0;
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
     * @param gates the gates that count beside the doors
     * @return the line, or {@code null} when a door in the opening is closed, when the path does
     *     not go through the door on the axis that the door faces, or when the body is wider than
     *     the free part
     */
    static @Nullable DoorAim of(
            BlockGetter level, BlockPos node, Vec3i travel, float width, Gates gates) {
        int cells = BlockReads.cells(width);
        BlockPos door = openDoor(level, node, node.offset(cells - 1, 0, cells - 1), gates);
        if (door == null) {
            return null;
        }
        Direction.Axis axis = axisOf(level.getBlockState(door));
        int steps = travel.get(axis);
        if (steps == 0) {
            return null;
        }

        Direction.Axis across = axis == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X;
        BlockPos from = node;
        BlockPos to = node.relative(across, cells - 1).relative(axis, cells - 1);
        if (isDoorBeside(level, from.relative(across, -1), axis, cells, gates)) {
            from = from.relative(across, -1);
        }
        if (isDoorBeside(level, node.relative(across, cells), axis, cells, gates)) {
            to = to.relative(across, 1);
        }
        Gap gap = freeGap(level, from, to, door, node.get(across) + cells / 2.0, gates);
        if (gap == null || gap.high - gap.low < width) {
            return null;
        }
        Direction.AxisDirection sign =
                steps > 0 ? Direction.AxisDirection.POSITIVE : Direction.AxisDirection.NEGATIVE;
        return new DoorAim(
                Direction.fromAxisAndDirection(axis, sign),
                node.get(axis) + cells / 2.0,
                (gap.low + gap.high) / 2.0);
    }

    private static boolean isDoor(BlockState state, Gates gates) {
        return state.getBlock() instanceof DoorBlock || gates.isGate(state);
    }

    /** The axis of the way through a door. */
    private static Direction.Axis axisOf(BlockState door) {
        return door.getValue(BlockStateProperties.HORIZONTAL_FACING).getAxis();
    }

    /**
     * Returns the place of the first open door between two corners of a floor area, or {@code null}
     * for none.
     */
    private static @Nullable BlockPos openDoor(
            BlockGetter level, BlockPos from, BlockPos to, Gates gates) {
        for (BlockPos cell : BlockPos.betweenClosed(from, to)) {
            BlockState state = level.getBlockState(cell);
            if (isDoor(state, gates) && state.getValue(BlockStateProperties.OPEN)) {
                return cell.immutable();
            }
        }
        return null;
    }

    /**
     * Whether the row of blocks beside the footprint holds an open door that faces the same way.
     */
    private static boolean isDoorBeside(
            BlockGetter level, BlockPos start, Direction.Axis axis, int cells, Gates gates) {
        BlockPos door = openDoor(level, start, start.relative(axis, cells - 1), gates);
        return door != null && axisOf(level.getBlockState(door)) == axis;
    }

    /** The free part of an opening, from its low side to its high side. */
    private record Gap(double low, double high) {}

    /**
     * Returns the part of the opening that nothing fills, or null when a door in it is closed. A
     * panel bounds the side of {@code middle}, the middle of the footprint, on which it lies. So
     * does a block that stands beside a gate in its row, such as a post. The opening of a door
     * knows the panels only.
     *
     * @param from the corner of the opening with the lowest x and z
     * @param to the corner with the highest
     * @param door the open door that was found
     */
    private static @Nullable Gap freeGap(
            BlockGetter level,
            BlockPos from,
            BlockPos to,
            BlockPos door,
            double middle,
            Gates gates) {
        BlockState found = level.getBlockState(door);
        Direction.Axis along = axisOf(found);
        Direction.Axis across = along == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X;
        boolean isGate = !(found.getBlock() instanceof DoorBlock);
        double low = from.get(across);
        double high = to.get(across) + 1.0;
        for (BlockPos cell : BlockPos.betweenClosed(from, to)) {
            BlockState state = level.getBlockState(cell);
            boolean isDoor = isDoor(state, gates);
            if (isDoor && !state.getValue(BlockStateProperties.OPEN)) {
                return null;
            }
            if (!isDoor && !(isGate && cell.get(along) == door.get(along))) {
                continue;
            }
            VoxelShape shape = BlockReads.shape(level, cell, state, gates.filter);
            if (shape.isEmpty() || (!isDoor && shape.max(Direction.Axis.Y) <= LOW_BLOCKS)) {
                continue;
            }
            AABB panel = shape.bounds().move(cell);
            if (panel.getCenter().get(across) < middle) {
                low = Math.max(low, panel.max(across));
            } else {
                high = Math.min(high, panel.min(across));
            }
        }
        return new Gap(low, high);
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
    static sealed class DoorNode extends Node permits GateNode {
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

    /** A path node whose footprint held an open gate when the walk along the path came near it. */
    static final class GateNode extends DoorNode {
        /**
         * Makes a copy of a path node with the mark.
         *
         * @param node the node of the path
         */
        GateNode(Node node) {
            super(node);
        }
    }
}
