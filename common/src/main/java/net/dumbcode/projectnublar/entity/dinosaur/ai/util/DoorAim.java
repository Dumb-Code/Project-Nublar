package net.dumbcode.projectnublar.entity.dinosaur.ai.util;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import net.dumbcode.projectnublar.entity.dinosaur.BlockFilter;
import net.dumbcode.projectnublar.entity.dinosaur.BlockReads;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.ProbeGrid;
import net.dumbcode.projectnublar.entity.dinosaur.TravelKeys;
import net.dumbcode.projectnublar.registry.TagInit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.pathfinder.PathType;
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

    /** A body lines up for a door no farther than this before it, in blocks. */
    private static final double DOOR_BLOCKS = 3;

    private static final Predicate<BlockState> IS_GATE =
            state -> state.is(TagInit.ALIGNED_PASSAGES);

    /** A body steps over what is at most this high beside a gate. In blocks. */
    private static final double LOW_BLOCKS = 0.5;

    /**
     * The gates that a body lines up with, and from where.
     *
     * @param isTagged whether a block is one of the gates, open or closed. A test of its own,
     *     because a unit test has no block tags
     * @param filter what blocks are for the body
     * @param alignBlocks the body lines up no farther than this before a gate, in blocks
     */
    record Gates(Predicate<BlockState> isTagged, BlockFilter filter, double alignBlocks) {
        /** Doors only. */
        static final Gates NONE = new Gates(state -> false, BlockFilter.VANILLA, 0);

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

    /** Where the middle of the body stands at a path node, as {@link ProbeGrid#placeOnPath}. */
    private static Vec3 centreOf(Path path, int index, float width) {
        Node node = path.getNode(index);
        return new Vec3(
                ProbeGrid.nodeCentre(node.x, width), node.y, ProbeGrid.nodeCentre(node.z, width));
    }

    /**
     * The block of the footprint in which a gate or a door stands at a path node. A gate over water
     * stands above the places of a swimmer.
     */
    private static BlockPos openingAt(Path path, int index) {
        Node node = path.getNode(index);
        return node.type == PathType.WATER ? node.asBlockPos().above() : node.asBlockPos();
    }

    /** The way from the path node before a door to the one after it. */
    private static Vec3i travelAt(Path path, int door) {
        BlockPos before = path.getNodePos(Math.max(0, door - 1));
        BlockPos after = path.getNodePos(Math.min(door + 1, path.getNodeCount() - 1));
        return after.subtract(before);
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

    /**
     * The open doors and gates before an animal on its path. The place of the path at such a door
     * becomes a pass point: it lies on the line, so far before the opening that the trunk is
     * straight when it comes in, and the body must be on the line there. The next places lie on the
     * line until the trunk is out again.
     *
     * <p>{@link #read} reads the doors anew, so one that closes is none in the next tick. It reads
     * no block on a path with no {@link DoorNode}. One per animal.
     */
    static final class Passages {
        /** So many places more than those of a look count. */
        private static final int PLACES_MORE = 4;

        /** Places before the next one at which the trunk can still be in a door (start value). */
        private static final int PLACES_BACK = 4;

        private final List<Passage> passages = new ArrayList<>();
        private @Nullable Path path;
        private float width;

        /**
         * One opening.
         *
         * @param first the first place of the path in the opening
         * @param last the last one: a wide body has the door in the front row of its footprint, and
         *     then in the back row
         * @param aim the line, measured at the first place
         * @param before how far before the first place the pass point lies, in blocks
         * @param isPassPoint whether the body still has to line up
         * @param straight the way from there until the trunk is out again
         */
        private record Passage(
                int first,
                int last,
                DoorAim aim,
                double before,
                boolean isPassPoint,
                PassPoints.Straight straight) {
            private static Passage of(
                    int first, int last, DoorAim aim, double before, boolean isPassPoint) {
                Vec3 start = aim.at(-before, 0);
                double yaw = Math.toRadians(aim.way.toYRot());
                double blocks = 2 * before + last - first;
                PassPoints.Straight straight =
                        new PassPoints.Straight(start.x, start.z, yaw, blocks);
                return new Passage(first, last, aim, before, isPassPoint, straight);
            }

            /** How far past the first place the trunk is out again, in blocks. */
            private double out() {
                return this.last - this.first + this.before;
            }
        }

        /** Forgets all. */
        void clear() {
            this.passages.clear();
            this.path = null;
        }

        /**
         * Reads the doors and gates on the next places of a path.
         *
         * @param level the blocks to read
         * @param path the path, not at its end
         * @param inSight the last place to which a curve can lead now
         * @param body the animal
         * @param gates the gates that count beside the doors
         */
        void read(BlockGetter level, Path path, int inSight, PassPoints.Walker body, Gates gates) {
            this.passages.clear();
            this.path = path;
            this.width = body.width();
            int next = path.getNextNodeIndex();
            int last = Math.min(inSight + PLACES_MORE, path.getNodeCount() - 1);
            for (int door = Math.max(0, next - PLACES_BACK); door <= last; door++) {
                if (path.getNode(door) instanceof DoorNode node) {
                    DoorAim aim =
                            of(
                                    level,
                                    openingAt(path, door),
                                    travelAt(path, door),
                                    this.width,
                                    gates);
                    if (aim != null && !this.isSameOpening(door, aim)) {
                        this.add(door, aim, body, node instanceof GateNode, gates);
                    }
                }
            }
        }

        /** Whether a door is that of the last opening, which then goes on. */
        private boolean isSameOpening(int door, DoorAim aim) {
            if (this.passages.isEmpty()) {
                return false;
            }
            Passage before = this.passages.getLast();
            boolean isSame =
                    before.last == door - 1
                            && before.aim.way == aim.way
                            && before.aim.line == aim.line;
            if (isSame) {
                this.passages.set(
                        this.passages.size() - 1,
                        Passage.of(
                                before.first, door, before.aim, before.before, before.isPassPoint));
            }
            return isSame;
        }

        private void add(
                int door, DoorAim aim, PassPoints.Walker body, boolean isGate, Gates gates) {
            // At its first place the front row of the footprint is in the opening.
            double needed =
                    body.trunkReach() + CurveLook.ROOM + 1 - BlockReads.cells(this.width) / 2.0;
            double before = Math.clamp(needed, 0, isGate ? gates.alignBlocks : DOOR_BLOCKS);
            Passage passage = Passage.of(door, door, aim, before, true);
            double past = PassPoints.Straight.RELEASE_BLOCKS;
            boolean isPassed = door < this.path.getNextNodeIndex() && aim.along(body.feet()) > 0;
            this.passages.add(
                    isPassed || passage.straight.isWalkedBy(body.pose(), past)
                            ? Passage.of(door, door, aim, before, false)
                            : passage);
        }

        /** Returns the place on a line to which a place of a path belongs; null for none. */
        @Nullable
        Vec3 placeOf(Path path, int index) {
            if (this.isEmptyFor(path)) {
                return null;
            }
            for (Passage passage : this.passages) {
                if (index == passage.first
                        && passage.isPassPoint
                        && index < path.getNodeCount() - 1) {
                    return passage.aim.at(-passage.before, 0);
                }
                if (index >= passage.first
                        && passage.aim.isInLine(path, passage.first, index)
                        && !(path.getNode(index) instanceof JumpEdge.Landing)) {
                    double along = passage.aim.along(centreOf(path, index, this.width));
                    if (along >= 0 && along <= passage.out()) {
                        return passage.aim.at(along, 0);
                    }
                }
            }
            return null;
        }

        /** Returns the yaw of the line of a pass point, in radians; NaN for any other place. */
        double lineYaw(Path path, int index) {
            if (this.isEmptyFor(path)) {
                return Double.NaN;
            }
            for (Passage passage : this.passages) {
                if (index == passage.first && passage.isPassPoint) {
                    return Math.toRadians(passage.aim.way.toYRot());
                }
            }
            return Double.NaN;
        }

        /** Returns the straight way through the door at a place; null for any other place. */
        PassPoints.@Nullable Straight straightAt(Path path, int index) {
            if (!this.isEmptyFor(path)) {
                for (Passage passage : this.passages) {
                    if (index == passage.first) {
                        return passage.straight;
                    }
                }
            }
            return null;
        }

        /** Whether a body goes along the line through a door, until its trunk is out. */
        boolean isOnLine(CurveStep.Pose pose) {
            for (Passage passage : this.passages) {
                if (passage.straight.isWalkedBy(pose, -PassPoints.Straight.RELEASE_BLOCKS)) {
                    return true;
                }
            }
            return false;
        }

        /** Whether a step turns the body off the line on which it goes through a door. */
        boolean isLineLeftBy(CurveStep.Pose from, CurveStep.Pose to) {
            for (Passage passage : this.passages) {
                if (passage.straight.isLeftBy(from, to)) {
                    return true;
                }
            }
            return false;
        }

        private boolean isEmptyFor(Path path) {
            return path != this.path || this.passages.isEmpty();
        }
    }

    // The marks.

    /**
     * Marks the next places of a path that hold an open gate, as the search marks those with an
     * open door. {@link Passages} reads the marked ones in each tick, so a gate that closes ends
     * the line-up at once.
     *
     * <p>It looks at all places to which a curve can lead, because none may go past a gate, and at
     * some more ({@code ai.path.gate_lookahead_nodes}). It loads no chunk.
     *
     * @param level the blocks
     * @param path the path that the animal walks
     * @param inSight the last place to which a curve can lead now
     * @param animal the animal
     * @return the gates that count for the animal
     */
    static Gates markGates(Level level, Path path, int inSight, Dinosaur animal) {
        int placesAhead = TravelKeys.pathGateLookaheadNodes();
        if (placesAhead == 0) {
            return Gates.NONE;
        }
        Gates gates = new Gates(IS_GATE, animal.blockFilter(), TravelKeys.pathGateAlignBlocks());
        float width = animal.getBbWidth();
        int next = path.getNextNodeIndex();
        int last = Math.min(inSight + placesAhead, path.getNodeCount() - 1);
        for (int i = next; i <= last; i++) {
            Node node = path.getNode(i);
            if (!BlockReads.isLoaded(level, node.x, node.z, node.x + width, node.z + width)) {
                return gates;
            }
            if (!(node instanceof DoorNode)
                    && !(node instanceof JumpEdge.Landing)
                    && gates.isOpenGateAt(level, openingAt(path, i), width)) {
                path.replaceNode(i, new GateNode(node));
            }
        }
        return gates;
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
