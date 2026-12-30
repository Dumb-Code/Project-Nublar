package net.dumbcode.projectnublar.entity.dinosaur.ai.util;

import it.unimi.dsi.fastutil.doubles.DoubleArrayList;
import it.unimi.dsi.fastutil.doubles.DoubleList;
import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.entity.dinosaur.BlockFilter;
import net.dumbcode.projectnublar.entity.dinosaur.BlockReads;
import net.dumbcode.projectnublar.entity.dinosaur.BodyFit;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.GenomeEffects;
import net.dumbcode.projectnublar.entity.dinosaur.HazardPatch;
import net.dumbcode.projectnublar.entity.dinosaur.JumpFlight;
import net.dumbcode.projectnublar.entity.dinosaur.JumpRules;
import net.dumbcode.projectnublar.entity.dinosaur.LabHatchling;
import net.dumbcode.projectnublar.entity.dinosaur.ProbeGrid;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * One jump of a path (F2.1, D754): up onto a ledge, or onto or over a fence, straight to one of the
 * four sides. {@link #findTargets} gives what a body can jump at from a place, {@link #plan} gives
 * the way of the body in each tick, and {@link #isWayFree} tests that way. The path search asks all
 * three, and the animal asks them again at the launch, from the place where it stands then.
 *
 * <p>The power of a fence is no reason to stay in: a flight only may not come so near a live wire
 * that it gets a shock, and none ends on a live part.
 *
 * <p>A place here is a path node: the lowest corner of the block columns under the body. The class
 * reads blocks only, and it keeps nothing. A block that the body goes through ({@link
 * Jumper#filter}), such as leaves, is not there for a jump: it is no ledge, no ground and no wall.
 *
 * @param kind what the body jumps at
 * @param landing the node where it lands
 * @param top the height that the body must clear before it moves to the side
 * @param floor the height of its feet after the jump
 */
record JumpEdge(Kind kind, BlockPos landing, double top, double floor) {
    /** How far the top of the arc is above the obstacle, in blocks. */
    private static final double ARC_CLEARANCE = 0.25;

    /** The body moves to the side while its feet are so far above the obstacle, in blocks. */
    private static final double SIDE_MOVE_CLEARANCE = 0.01;

    /**
     * A live wire shocks a body that is nearer to it than this, in blocks on every side: the number
     * of the wire's own test ({@code BlockConnectableBase.entityInside}).
     */
    private static final double SHOCK_REACH = 0.1;

    /** The collision height of a vanilla fence, the highest shape of one block. */
    private static final double FENCE_HEIGHT = 1.5;

    /** Two floors this close have one height, in blocks. */
    private static final double SAME_HEIGHT = 0.01;

    /** So much level ground ahead lets a body turn behind its landing, in blocks (a guess). */
    private static final int TURN_BLOCKS = 3;

    /** Two boxes that only touch do not overlap. In blocks. */
    private static final double TOUCH = 1.0E-5;

    /** What the body jumps at. */
    enum Kind {
        /** Ground that is higher than a step. */
        LEDGE,
        /** The top of a fence, a wall or a closed gate. */
        ONTO,
        /** The ground behind a fence, a wall or a closed gate. */
        OVER
    }

    /** What a jump asks about the fences in its way. */
    interface Fences {
        /** Whether a block is a fence, a wall, a gate, or a post or a wire of an electric fence. */
        boolean isFence(BlockGetter level, BlockPos pos);

        /** Whether a block is a post or a wire of an electric fence that has power now. */
        boolean isPowered(BlockGetter level, BlockPos pos);
    }

    /**
     * A body that jumps.
     *
     * @param width the width of the hitbox, in blocks
     * @param height the height of the hitbox, in blocks
     * @param step the step height, in blocks
     * @param riseLimit the highest rise that it jumps, in blocks
     * @param filter what blocks are for the body
     */
    record Jumper(float width, float height, double step, double riseLimit, BlockFilter filter) {
        /**
         * Returns the body of an animal, or null for one that jumps no higher than it steps ({@link
         * JumpRules#riseBlocks(Dinosaur)}).
         */
        static @Nullable Jumper of(Dinosaur animal) {
            return of(
                    animal.getBbWidth(),
                    animal.getBbHeight(),
                    animal.maxUpStep(),
                    JumpRules.riseBlocks(animal),
                    animal.blockFilter());
        }

        /**
         * Returns a body that goes through some blocks, or null for one that jumps no higher than
         * it steps.
         */
        static @Nullable Jumper of(
                float width, float height, double step, double riseLimit, BlockFilter filter) {
            return riseLimit > step ? new Jumper(width, height, step, riseLimit, filter) : null;
        }

        /** The same body with a lower limit of its rise. */
        Jumper withRiseLimit(double limit) {
            return new Jumper(this.width, this.height, this.step, limit, this.filter);
        }

        /** The block columns under the body on each axis, as the path search counts them. */
        int columns() {
            return BlockReads.cells(this.width);
        }

        /** The box of the body on a node, with its feet at a height. */
        AABB boxAt(BlockPos node, double feet) {
            double half = this.width / 2.0;
            double x = ProbeGrid.nodeCentre(node.getX(), this.width);
            double z = ProbeGrid.nodeCentre(node.getZ(), this.width);
            return new AABB(x - half, feet, z - half, x + half, feet + this.height, z + half);
        }
    }

    /** A path node that the body reaches by a jump from the node before it. */
    static final class Landing extends Node {
        /**
         * Makes a copy of a path node with the mark.
         *
         * @param node the node of the search
         */
        Landing(Node node) {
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

    // What the body can jump at.

    /**
     * Returns the jumps from a place to one side that the heights allow and that end on ground, or
     * on a fence, that holds the whole body. The way to it is not tested yet ({@link #isWayFree}).
     *
     * <p>The look goes down from the highest rise, and a roof there hides what is below it. So a
     * body that jumps higher by its gene looks once more from the ordinary rise: a raised gene
     * takes no jump away.
     *
     * @param level the blocks
     * @param fences the fences among them
     * @param body the body
     * @param from the node where it stands
     * @param feet the height of its feet
     * @param side the side
     */
    static List<JumpEdge> findTargets(
            BlockGetter level,
            Fences fences,
            Jumper body,
            BlockPos from,
            double feet,
            Direction side) {
        List<JumpEdge> targets = new Front(level, fences, body, from, feet, side).findTargets();
        if (targets.isEmpty() && body.riseLimit() > JumpRules.ORDINARY_RISE_BLOCKS) {
            Jumper lower = body.withRiseLimit(JumpRules.ORDINARY_RISE_BLOCKS);
            return new Front(level, fences, lower, from, feet, side).findTargets();
        }
        return targets;
    }

    /**
     * Returns the jump between two nodes that a path took, as the blocks are now.
     *
     * @param level the blocks
     * @param fences the fences among them
     * @param body the body
     * @param from the node where it stands
     * @param feet the height of its feet
     * @param to the node where the path lands
     * @return the jump, or null when there is none any more
     */
    static @Nullable JumpEdge findBetween(
            BlockGetter level,
            Fences fences,
            Jumper body,
            BlockPos from,
            double feet,
            BlockPos to) {
        Direction side =
                Direction.getApproximateNearest(
                        to.getX() - from.getX(), 0, to.getZ() - from.getZ());
        for (JumpEdge edge : findTargets(level, fences, body, from, feet, side)) {
            if (edge.landing.equals(to)) {
                return edge;
            }
        }
        return null;
    }

    /**
     * The blocks in front of a body: the line of columns that the body enters first when it goes to
     * one side.
     */
    private static final class Front {
        private final BlockGetter level;
        private final Fences fences;
        private final Jumper body;
        private final BlockPos from;
        private final Direction side;
        private final int columns;
        private final double feet;

        /** The highest and the lowest floor that is a rise for a jump. */
        private final double highest;

        private final double lowest;

        /** The row of blocks that the body goes through above each obstacle. */
        private final int freeRow;

        private final BlockPos.MutableBlockPos cell = new BlockPos.MutableBlockPos();

        Front(
                BlockGetter level,
                Fences fences,
                Jumper body,
                BlockPos from,
                double feet,
                Direction side) {
            this.level = level;
            this.fences = fences;
            this.body = body;
            this.from = from;
            this.side = side;
            this.columns = body.columns();
            this.feet = feet;
            this.highest = feet + body.riseLimit();
            this.lowest = feet + body.step();
            this.freeRow = Mth.floor(this.highest + SIDE_MOVE_CLEARANCE);
        }

        /** Sets the scratch position to a column of the line. */
        private void moveTo(int column, int row) {
            int ahead = this.columns;
            this.cell.set(
                    this.from.getX() + offset(this.side.getStepX(), ahead, column),
                    row,
                    this.from.getZ() + offset(this.side.getStepZ(), ahead, column));
        }

        private static int offset(int step, int ahead, int column) {
            if (step == 0) {
                return column;
            }
            return step > 0 ? ahead : -1;
        }

        /** The jumps that the heights allow and that end where the whole body stands. */
        List<JumpEdge> findTargets() {
            if (this.isClosedAbove()) {
                return List.of();
            }
            double fenceTop = this.fenceTop();
            if (!Double.isNaN(fenceTop)) {
                return this.isInReach(fenceTop) ? this.findFenceTargets(fenceTop) : List.of();
            }
            JumpEdge ledge = this.findLedge();
            return ledge == null ? List.of() : List.of(ledge);
        }

        /** Whether a wall goes higher than the body jumps. It ends most looks after one block. */
        private boolean isClosedAbove() {
            for (int i = 0; i < this.columns; i++) {
                this.moveTo(i, this.freeRow);
                if (this.isFullBlock(this.level.getBlockState(this.cell))) {
                    return true;
                }
            }
            return false;
        }

        /** Whether the block at the scratch position is a full block for the body. */
        private boolean isFullBlock(BlockState state) {
            return BlockReads.isFullBlock(this.level, this.cell, state, this.body.filter());
        }

        private boolean isInReach(double top) {
            return StepRule.allowed(top - this.feet, this.highest - this.feet);
        }

        /** The highest top of the fences in the line that are higher than the feet, or NaN. */
        private double fenceTop() {
            double top = Double.NaN;
            for (int i = 0; i < this.columns; i++) {
                this.moveTo(i, this.freeRow);
                double columnTop = this.fenceTopAtCell();
                if (!(columnTop <= top)) {
                    top = Double.isNaN(columnTop) ? top : columnTop;
                }
            }
            return top;
        }

        /**
         * The top of the highest fence in the column of the scratch position, from its row down, or
         * NaN for none. An open gate has no top. The position stays at the fence.
         */
        private double fenceTopAtCell() {
            for (; this.cell.getY() + FENCE_HEIGHT > this.feet; this.cell.move(Direction.DOWN)) {
                BlockState state = this.level.getBlockState(this.cell);
                if (state.isAir()) {
                    continue;
                }
                if (this.isFullBlock(state)) {
                    return Double.NaN;
                }
                if (this.fences.isFence(this.level, this.cell)) {
                    double top = this.topOfCell();
                    if (top > this.feet + SAME_HEIGHT) {
                        return top;
                    }
                }
            }
            return Double.NaN;
        }

        private List<JumpEdge> findFenceTargets(double fenceTop) {
            List<JumpEdge> targets = new ArrayList<>(2);
            BlockPos behind = this.from.relative(this.side, this.columns + 1);
            int lowestRow = Mth.floor(this.feet - BodyFit.MAX_DROP - SAME_HEIGHT);
            double floor = this.floorUnder(behind, Mth.floor(fenceTop), lowestRow);
            if (floor < fenceTop
                    && this.feet - floor <= BodyFit.MAX_DROP + SAME_HEIGHT
                    && isGround(this.level, this.body.boxAt(behind, floor), this.body.filter())) {
                targets.add(new JumpEdge(Kind.OVER, onFloor(behind, floor), fenceTop, floor));
            }
            BlockPos on = this.from.relative(this.side, this.columns);
            AABB onTop = this.body.boxAt(on, fenceTop);
            if (isFenceTop(this.level, this.fences, onTop, this.body.filter())) {
                targets.add(
                        new JumpEdge(Kind.ONTO, this.onFence(on, fenceTop), fenceTop, fenceTop));
            }
            return targets;
        }

        /** The ledge that begins at the line, or null for none. */
        private @Nullable JumpEdge findLedge() {
            int lowestRow = Mth.floor(this.lowest);
            boolean hasRiser = false;
            for (int i = 0; i < this.columns && !hasRiser; i++) {
                this.moveTo(i, this.freeRow);
                hasRiser = !Double.isNaN(this.topAtCell(lowestRow));
            }
            if (!hasRiser) {
                return null;
            }
            BlockPos ledge = this.from.relative(this.side, this.columns);
            double floor = this.floorUnder(ledge, this.freeRow, lowestRow);
            return floor > this.lowest + SAME_HEIGHT
                            && this.isInReach(floor)
                            && isGround(
                                    this.level, this.body.boxAt(ledge, floor), this.body.filter())
                            && !this.isStairAcross(ledge, floor)
                    ? new JumpEdge(Kind.LEDGE, onFloor(ledge, floor), floor, floor)
                    : null;
        }

        /**
         * Whether a ledge is a step of stairs that lead up beside the flight, and has less level
         * ground ahead than a turn needs. On it the body would face across the stairs with no way
         * to turn: a body that turns takes no step.
         */
        private boolean isStairAcross(BlockPos ledge, double floor) {
            Direction left = this.side.getCounterClockWise();
            if (!this.isStepUp(ledge.relative(left, this.columns), floor)
                    && !this.isStepUp(ledge.relative(left.getOpposite(), this.columns), floor)) {
                return false;
            }
            for (int ahead = 1; ahead <= TURN_BLOCKS; ahead++) {
                double next = this.floorNear(ledge.relative(this.side, ahead), floor);
                if (!(Math.abs(next - floor) <= SAME_HEIGHT)) {
                    return true;
                }
            }
            return false;
        }

        private boolean isStepUp(BlockPos node, double floor) {
            double rise = this.floorNear(node, floor) - floor;
            return rise > SAME_HEIGHT && rise <= this.body.step() + SAME_HEIGHT;
        }

        /** The highest floor under the footprint at a node from a step above a floor down to it. */
        private double floorNear(BlockPos node, double floor) {
            return this.floorUnder(
                    node, Mth.floor(floor + this.body.step()), Mth.floor(floor - SAME_HEIGHT));
        }

        /** The highest floor under the footprint at a node between two rows, or NaN for none. */
        private double floorUnder(BlockPos node, int highestRow, int lowestRow) {
            double floor = Double.NaN;
            for (int x = 0; x < this.columns; x++) {
                for (int z = 0; z < this.columns; z++) {
                    this.cell.set(node.getX() + x, highestRow, node.getZ() + z);
                    double top = this.topAtCell(lowestRow);
                    if (!Double.isNaN(top) && !(top <= floor)) {
                        floor = top;
                    }
                }
            }
            return floor;
        }

        /** The first top in the column of the scratch position, from its row down, or NaN. */
        private double topAtCell(int lowestRow) {
            for (; this.cell.getY() >= lowestRow; this.cell.move(Direction.DOWN)) {
                double top = this.topOfCell();
                if (!Double.isNaN(top)) {
                    return top;
                }
            }
            return Double.NaN;
        }

        /** The top of the block at the scratch position for the body, or NaN. */
        private double topOfCell() {
            return topOf(this.level, this.cell, this.body.filter());
        }

        /** The node of a body whose feet are at a height: the lowest row with no floor in it. */
        private static BlockPos onFloor(BlockPos node, double floor) {
            return new BlockPos(node.getX(), Mth.ceil(floor - SAME_HEIGHT), node.getZ());
        }

        /**
         * The node of a body on top of a fence, as vanilla has it: the row right above the block of
         * the fence. An oak fence is 1.5 blocks high, so the feet are in the middle of that row.
         */
        private BlockPos onFence(BlockPos node, double top) {
            BlockPos above = onFloor(node, top);
            BlockPos below = above.below();
            return this.fences.isFence(this.level, below) ? above : below;
        }
    }

    /**
     * The height of the top of what a block collides with for a body, or NaN for nothing. A wire
     * has a top.
     */
    static double topOf(BlockGetter level, BlockPos pos, BlockFilter filter) {
        return BlockReads.groundTop(level, pos, filter);
    }

    // Where the body lands.

    /** Whether a fence with no power ends at the feet in each column under a box. */
    private static boolean isFenceTop(
            BlockGetter level, Fences fences, AABB box, BlockFilter filter) {
        BlockPos.MutableBlockPos cell = new BlockPos.MutableBlockPos();
        for (int x = Mth.floor(box.minX + TOUCH); x <= Mth.floor(box.maxX - TOUCH); x++) {
            for (int z = Mth.floor(box.minZ + TOUCH); z <= Mth.floor(box.maxZ - TOUCH); z++) {
                cell.set(x, Mth.floor(box.minY), z);
                if (!isFenceUnder(level, fences, cell, box.minY, filter)) {
                    return false;
                }
            }
        }
        return true;
    }

    private static boolean isFenceUnder(
            BlockGetter level,
            Fences fences,
            BlockPos.MutableBlockPos cell,
            double feet,
            BlockFilter filter) {
        for (; cell.getY() + FENCE_HEIGHT >= feet - SAME_HEIGHT; cell.move(Direction.DOWN)) {
            if (Math.abs(topOf(level, cell, filter) - feet) <= SAME_HEIGHT) {
                return fences.isFence(level, cell) && !fences.isPowered(level, cell);
            }
        }
        return false;
    }

    /** Whether a box stands on ground in each column, with a sturdy top under its middle. */
    private static boolean isGround(BlockGetter level, AABB box, BlockFilter filter) {
        return BlockReads.fullSupport(level, box, filter) && isMiddleSturdy(level, box, filter);
    }

    /**
     * Whether the ground under the middle of a box has a sturdy top at its feet. On the line
     * between two columns, or the corner of four, half of them are enough.
     */
    private static boolean isMiddleSturdy(BlockGetter level, AABB box, BlockFilter filter) {
        Vec3 middle = box.getCenter();
        int columns = 0;
        int sturdy = 0;
        for (int x = Mth.floor(middle.x - TOUCH); x <= Mth.floor(middle.x + TOUCH); x++) {
            for (int z = Mth.floor(middle.z - TOUCH); z <= Mth.floor(middle.z + TOUCH); z++) {
                BlockPos ground = new BlockPos(x, Mth.floor(box.minY - TOUCH), z);
                columns++;
                if (level.getBlockState(ground).isFaceSturdy(level, ground, Direction.UP)
                        && Math.abs(topOf(level, ground, filter) - box.minY) <= SAME_HEIGHT) {
                    sturdy++;
                }
            }
        }
        return sturdy * 2 >= columns;
    }

    // The way of the body.

    /**
     * Returns the box of the body at the launch and after each tick of the jump. The body goes
     * straight up beside the obstacle, with vanilla's free flight from a launch that brings it
     * {@value #ARC_CLEARANCE} blocks above the top. From the first tick with its feet above the top
     * it also moves to the side, in equal steps, until the tick in which it would come below the
     * top again. In that tick it lands on the top, or it falls straight down behind the fence: the
     * move to the side is over by then, because the game moves a body down before it moves it to
     * the side, and the body would come down on the fence.
     *
     * @param body the body
     * @param takeOff its box at the launch
     */
    List<AABB> plan(Jumper body, AABB takeOff) {
        DoubleList heights = this.findHeights(takeOff.minY);
        double clear = this.top + SIDE_MOVE_CLEARANCE;
        int up = 0;
        while (heights.getDouble(up) < clear) {
            up++;
        }
        int down = up;
        while (heights.getDouble(down) >= clear) {
            down++;
        }
        int lastSideMove = this.kind == Kind.OVER ? down - 1 : down;

        Vec3 way = body.boxAt(this.landing, this.floor).getCenter().subtract(takeOff.getCenter());
        List<AABB> boxes = new ArrayList<>(heights.size());
        for (int tick = 0; tick < heights.size(); tick++) {
            double share = Mth.clamp((tick - up) / (double) (lastSideMove - up), 0, 1);
            boxes.add(
                    takeOff.move(
                            way.x * share, heights.getDouble(tick) - takeOff.minY, way.z * share));
        }
        return boxes;
    }

    /** The height of the feet at the launch and after each tick, down to the floor. */
    private DoubleList findHeights(double feet) {
        double speed = GenomeEffects.jumpStrength(this.top - feet + ARC_CLEARANCE);
        DoubleList heights = new DoubleArrayList();
        double height = feet;
        heights.add(height);
        boolean isAbove = false;
        do {
            height += speed;
            isAbove |= height >= this.top + SIDE_MOVE_CLEARANCE;
            // It lands only after the top of the arc.
            if (isAbove && speed < 0) {
                height = Math.max(height, this.floor);
            }
            heights.add(height);
            speed =
                    (speed - LivingEntity.DEFAULT_BASE_GRAVITY)
                            * LivingEntity.BASE_VERTICAL_AIR_DRAG;
        } while (height > this.floor || !isAbove);
        return heights;
    }

    /**
     * Returns whether a body can fly a plan: no block is in its way, slows it or hurts it, also not
     * at the launch, and no wire gives it a shock. For blocks it tests all the space between two
     * boxes, so also a thin block that lies between them. A block that hurts is no hindrance in the
     * patch in which the body stands at the launch ({@link HazardPatch}). A live wire shocks a body
     * that came into its block in a tick and is within {@value #SHOCK_REACH} blocks of it after
     * that tick, so the plan is tested box by box. It does not look at entities.
     *
     * @param level the blocks, all in loaded chunks
     * @param fences the fences among them
     * @param plan the plan ({@link #plan})
     */
    static boolean isWayFree(BlockGetter level, Fences fences, List<AABB> plan) {
        return isWayFree(level, fences, plan, BlockFilter.VANILLA);
    }

    /**
     * Returns whether a body can fly a plan, as {@link #isWayFree(BlockGetter, Fences, List)}, for
     * a body that goes through some blocks.
     *
     * @param filter what blocks are for the body ({@link Jumper#filter})
     */
    static boolean isWayFree(
            BlockGetter level, Fences fences, List<AABB> plan, BlockFilter filter) {
        List<AABB> ways = new ArrayList<>(plan.size() - 1);
        AABB all = plan.getFirst();
        for (int tick = 1; tick < plan.size(); tick++) {
            ways.add(plan.get(tick - 1).minmax(plan.get(tick)).deflate(TOUCH));
            all = all.minmax(plan.get(tick));
        }
        AABB near = all.inflate(SHOCK_REACH);
        // From one row down: a fence there reaches half a block up.
        BlockPos first = BlockPos.containing(near.minX, near.minY - 1, near.minZ);
        BlockPos last = BlockPos.containing(near.maxX, near.maxY, near.maxZ);
        HazardPatch patch = null;
        for (BlockPos pos : BlockPos.betweenClosed(first, last)) {
            BlockState state = level.getBlockState(pos);
            if (state.isAir()) {
                continue;
            }
            if (hits(level, pos, state, ways, filter)
                    || shocks(level, fences, pos, state, plan, ways, filter)) {
                return false;
            }
            if (BlockReads.hurts(state) && touches(pos, 1, ways)) {
                if (patch == null) {
                    patch = BlockReads.harmAt(level, plan.getFirst(), filter);
                }
                if (!patch.holds(pos)) {
                    return false;
                }
            }
        }
        return true;
    }

    private static boolean hits(
            BlockGetter level,
            BlockPos pos,
            BlockState state,
            List<AABB> ways,
            BlockFilter filter) {
        if (!touches(pos, FENCE_HEIGHT, ways)) {
            return false;
        }
        if (slows(state) || BlockReads.isFullBlock(level, pos, state, filter)) {
            return touches(pos, 1, ways);
        }
        VoxelShape shape = BlockReads.shape(level, pos, state, filter);
        for (AABB part : shape.toAabbs()) {
            AABB block = part.move(pos);
            for (AABB way : ways) {
                if (way.intersects(block)) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Whether a block slows a dinosaur that is in it, so that it cannot fly a plan. A berry bush
     * does not ({@link Dinosaur#makeStuckInBlock}).
     */
    private static boolean slows(BlockState state) {
        return state.is(Blocks.COBWEB) || state.is(Blocks.POWDER_SNOW);
    }

    /** Whether the body comes into the column of a block, from its floor up to a height. */
    private static boolean touches(BlockPos pos, double height, List<AABB> ways) {
        int x = pos.getX();
        int y = pos.getY();
        int z = pos.getZ();
        for (AABB way : ways) {
            if (way.intersects(x, y, z, x + 1, y + height, z + 1)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Whether a block has power and one of its wires reaches a box of a plan. The game asks a wire
     * only about a body that comes into the block of the wire in that tick, so a wire that is near
     * the body in the block beside it does nothing.
     */
    private static boolean shocks(
            BlockGetter level,
            Fences fences,
            BlockPos pos,
            BlockState state,
            List<AABB> plan,
            List<AABB> ways,
            BlockFilter filter) {
        if (!touches(pos, 1, ways) || !fences.isPowered(level, pos)) {
            return false;
        }
        List<AABB> wires = BlockReads.shape(level, pos, state, filter).toAabbs();
        AABB block = new AABB(pos);
        for (int tick = 0; tick < plan.size(); tick++) {
            // The first box has no way to it: the body stands there.
            if (ways.get(Math.max(tick - 1, 0)).intersects(block)
                    && isInReach(plan.get(tick), wires, pos)) {
                return true;
            }
        }
        return false;
    }

    private static boolean isInReach(AABB body, List<AABB> wires, BlockPos pos) {
        AABB reach = body.move(-pos.getX(), -pos.getY(), -pos.getZ()).inflate(SHOCK_REACH);
        for (AABB wire : wires) {
            if (wire.intersects(reach)) {
                return true;
            }
        }
        return false;
    }

    // The launch.

    /** Whether a path goes on from a place only by a jump. */
    static boolean isTakeOff(Path path, int index) {
        return isLandingAt(path, index + 1);
    }

    /** Returns the yaw of the jump of a path from its take-off, in radians. */
    static double flightYaw(Path path, int takeOff) {
        BlockPos way = path.getNodePos(takeOff + 1).subtract(path.getNodePos(takeOff));
        Direction side = Direction.getApproximateNearest(way.getX(), 0, way.getZ());
        return Math.toRadians(side.toYRot());
    }

    /** Whether a path comes to a place by a jump. */
    static boolean isLandingAt(Path path, int index) {
        return index < path.getNodeCount() && path.getNode(index) instanceof Landing;
    }

    /**
     * The jumps of one animal along its path (D754). At the last place before a jump it tests the
     * flight again from where it stands, and jumps. It jumps only when it is lined up with its
     * flight ({@link WalkPlanner#isOnLine}): nothing turns it in the air. When it cannot jump
     * there, it plans another way. The server thread only.
     */
    static final class TakeOffs {
        /**
         * An animal jumps from here to the middle of its take-off place, in blocks on each axis: a
         * fence can stop it beside the middle. One that lines up farther before it jumps there.
         */
        private static final double TAKE_OFF_BLOCKS = 0.6;

        /** An animal so near the middle of its take-off place gets no nearer, in blocks. */
        private static final double MIDDLE_BLOCKS = 0.1;

        /**
         * An animal that could not jump for so long at its take-off place takes another way. In
         * ticks.
         */
        private static final int TAKE_OFF_TICKS = 20;

        /** So long after a jump that failed the animal does not jump from the same place. */
        private static final int REFUSED_JUMP_TICKS = 100;

        /** A body that lands so deep in another one only touches it, in blocks, as on a walk. */
        private static final double TOUCH_BLOCKS = 0.1;

        /** What became of a take-off in one tick. */
        enum Answer {
            /** The animal is not there yet, or waits there: it walks on to the middle. */
            NOT_YET,
            /** Another body is on the landing now ({@link #onLanding}). */
            LANDING_TAKEN,
            /** The jump runs now. */
            JUMPS,
            /** The animal cannot jump from there. */
            REFUSED
        }

        private final Dinosaur animal;
        private final Level level;
        private final FenceAwareNodeEvaluator evaluator;
        private final Surroundings around;

        /** What was where the last jump would have landed; null for nothing. */
        private @Nullable Obstacle onLanding;

        /** For how many ticks in a row the animal has been at a take-off and could not jump. */
        private int ticks;

        /** Game time from which the next jump may start. */
        private long nextTime;

        /**
         * Makes the jumps of an animal. It reads nothing of the animal yet.
         *
         * @param animal the animal
         * @param level its level
         * @param evaluator the node evaluator of its searches, which leaves out refused jumps
         */
        TakeOffs(Dinosaur animal, Level level, FenceAwareNodeEvaluator evaluator) {
            this.animal = animal;
            this.level = level;
            this.evaluator = evaluator;
            this.around = new Surroundings(animal);
        }

        /** Begins with another place of the path. */
        void begin() {
            this.ticks = 0;
            this.onLanding = null;
        }

        /** Returns the body that kept the animal from its jump in this tick; null for none. */
        @Nullable
        Obstacle onLanding() {
            return this.onLanding;
        }

        /**
         * Starts the jump as soon as the flight from where the body stands is free, and not before
         * {@code movement.jump_gap_ticks} after the last start. The body must be lined up. A flight
         * that is still not free in the middle of the place, or after {@value #TAKE_OFF_TICKS}
         * ticks, is refused. Another body on the landing can go on at any time, so that refuses no
         * jump: how long the animal waits for it is for {@link Meetings} to say.
         *
         * @param path the path; its next place is the take-off
         * @param line the way from the line-up to the take-off
         * @param reachY how far the feet may be above or below the place, in blocks
         */
        Answer tick(Path path, PassPoints.Straight line, double reachY) {
            if (!this.isLinedUp(path, line, reachY)
                    || !this.animal.onGround()
                    || this.level.getGameTime() < this.nextTime
                    || this.animal.isSitting()
                    || this.animal.isResting()) {
                return Answer.NOT_YET;
            }
            if (this.jump(path)) {
                this.ticks = 0;
                return Answer.JUMPS;
            }
            if (this.onLanding != null) {
                return Answer.LANDING_TAKEN;
            }
            this.ticks++;
            boolean isInTheMiddle =
                    line.along(this.animal.getX(), this.animal.getZ())
                            > line.blocks() - MIDDLE_BLOCKS;
            return this.ticks >= TAKE_OFF_TICKS || isInTheMiddle ? Answer.REFUSED : Answer.NOT_YET;
        }

        /** Whether the last jump was so short a time ago that the next one may not start yet. */
        boolean waitsForGap() {
            return this.animal.onGround() && this.level.getGameTime() < this.nextTime;
        }

        /**
         * Whether the body is at the take-off that is the next place of a path, and faces along its
         * flight.
         */
        boolean isLinedUp(Path path, PassPoints.Straight line, double reachY) {
            CurveStep.Pose pose = this.animal.ownMoveControl().pose();
            double along = line.along(pose.x(), pose.z());
            double before = Math.max(TAKE_OFF_BLOCKS - line.blocks(), WalkPlanner.LINE_BLOCKS);
            double height = path.getNextNode().y;
            return Math.abs(this.animal.getY() - height) < reachY
                    && along >= -before
                    && along <= line.blocks() + TAKE_OFF_BLOCKS
                    && WalkPlanner.isOnLine(pose, line.x(), line.z(), line.yaw());
        }

        /** Starts the jump to the next but one place of the path when its flight is free now. */
        private boolean jump(Path path) {
            List<AABB> plan =
                    this.planFlight(path, path.getNextNodeIndex(), this.animal.getBoundingBox());
            this.onLanding = plan == null ? null : this.bodyIn(plan.getLast());
            if (plan == null
                    || this.onLanding != null
                    || !this.animal
                            .ownMoveControl()
                            .request(MoveOperation.JUMP, new JumpFlight(plan))) {
                return false;
            }
            this.nextTime = this.level.getGameTime() + JumpRules.gapTicks();
            return true;
        }

        /** Returns the body where the jump from a place of a path would land now; null for none. */
        @Nullable
        Obstacle bodyOnLanding(Path path, int takeOff) {
            Vec3 landing = ProbeGrid.placeOnPath(path, takeOff + 1, this.animal);
            Vec3 way = landing.subtract(this.animal.position());
            return this.bodyIn(this.animal.getBoundingBox().move(way));
        }

        /**
         * Returns the body in the box of a landing now, or null for none: one round which the
         * animal walks, or one at which the game stops it. Like a walk, a jump may push the prey of
         * a hunter and a small animal away.
         */
        private @Nullable Obstacle bodyIn(AABB landing) {
            for (Obstacle other : this.around.in(landing)) {
                if (other.kind() != Obstacle.Kind.PUSHED
                        && other.depthOf(landing, 0) > TOUCH_BLOCKS) {
                    return other;
                }
            }
            return null;
        }

        /**
         * Whether the blocks leave the flight from a pose at a take-off free now. Who stands on the
         * landing can be gone when the animal comes to the take-off: the launch asks that.
         *
         * @param feet the height of the feet there
         */
        boolean isFlightFree(Path path, int takeOff, CurveStep.Pose at, double feet) {
            Vec3 here = this.animal.position();
            AABB box =
                    this.animal
                            .getBoundingBox()
                            .move(at.x() - here.x, feet - here.y, at.z() - here.z);
            return this.planFlight(path, takeOff, box) != null;
        }

        /** Returns the flight from a box at a take-off, or null when there is none now. */
        private @Nullable List<AABB> planFlight(Path path, int takeOff, AABB box) {
            Vec3 aim = ProbeGrid.placeOnPath(path, takeOff + 1, this.animal);
            Jumper body = Jumper.of(this.animal);
            if (body == null || LabHatchling.blocksMove(this.animal, aim.x, aim.z)) {
                return null;
            }
            JumpEdge edge =
                    findBetween(
                            this.level,
                            FenceJump.IN_WORLD,
                            body,
                            path.getNodePos(takeOff),
                            box.minY,
                            path.getNodePos(takeOff + 1));
            if (edge == null) {
                return null;
            }
            List<AABB> plan = edge.plan(body, box);
            BlockFilter filter = body.filter();
            return isWayFree(this.level, FenceJump.IN_WORLD, plan, filter)
                            && !BlockReads.entersHarm(this.level, box, plan.getLast(), filter)
                    ? plan
                    : null;
        }

        /** Leaves the jumps from a place of a path out of the next searches. */
        void refuse(Path path, int takeOff) {
            this.ticks = 0;
            this.evaluator.refuseJumpsFrom(
                    path.getNodePos(Math.max(takeOff, 0)),
                    this.level.getGameTime() + REFUSED_JUMP_TICKS);
        }
    }
}
