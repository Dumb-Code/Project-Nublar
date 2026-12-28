package net.dumbcode.projectnublar.entity.dinosaur.ai.util;

import java.util.Arrays;
import java.util.function.Predicate;
import net.dumbcode.projectnublar.entity.dinosaur.BlockFilter;
import net.dumbcode.projectnublar.entity.dinosaur.BlockReads;
import net.dumbcode.projectnublar.entity.dinosaur.BodyFit;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.GroundSupport;
import net.dumbcode.projectnublar.entity.dinosaur.ThinCover;
import net.dumbcode.projectnublar.entity.dinosaur.Trunk;
import net.dumbcode.projectnublar.entity.dinosaur.WaterNodes;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.CurveStep.Pose;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.CollisionGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * Whether the body of an animal may go from one pose to the next (F2.2, rule 1): the one test for
 * the planner, the step and the way back.
 *
 * <p>It plays the move as the game makes it. The movement box goes level at the height of its feet.
 * Where a block is in its way that it can step onto, it first rises to the top of that block and
 * goes level there. Then it comes down to the highest ground under it. So no box spans two floor
 * heights. While the body turns, both boxes of its trunk must be free on the level part too.
 *
 * <p>A body that is in a block already, as in a gate that closed on it, may stay in it or get out,
 * but not go deeper. One whose middle is past an edge may go along the edge or back.
 *
 * <p>The search asks the same methods: {@link BlockReads#isFreeFor} for the room, {@link
 * BodyFit#canStep} and {@link BodyFit#holdsStepStopper} for a step, {@link GroundSupport} for the
 * ground.
 *
 * <p><b>The floor of a pose.</b> A {@link Pose} has no height. The pose at which the animal stands
 * has the height of its feet. Each pose that was free keeps the height at which the body came to
 * it, so a chain of intervals follows the ground. A pose that is neither counts at the height of
 * the animal: begin each chain at the animal, or at the place where it was at the last {@link
 * #resetTested()}.
 *
 * <p>One per animal, for the server thread only. It loads no chunk.
 */
public final class SweptBody {
    /** No drop is planned ({@link #mayDropTo}). */
    public static final double NO_DROP = Double.POSITIVE_INFINITY;

    /** A way with a smaller bend is straight: a curve ends in rounding errors. In 1/blocks. */
    private static final double STRAIGHT_BEND = 1.0E-9;

    /**
     * Each side of the movement box is so much narrower in a test of its room. A body as wide as
     * its gap is never quite in line with it: it goes on, touches the wall and slides into line. In
     * blocks.
     */
    private static final double SIDE_ROOM = 0.005;

    /**
     * With no margin the trunk may go so deep into a block, or a body beside a wall could not turn
     * away from it. In blocks.
     */
    private static final double SWING_ROOM = 0.1;

    /** The heading of a body on a planned drop is at most so far off its line, in radians. */
    private static final double DROP_ANGLE = Math.toRadians(10);

    /** An interval is at most this share of the width of the movement box long (task W8). */
    private static final double INTERVAL_WIDTHS = 0.25;

    /** Two boxes that only touch do not overlap. In blocks. */
    private static final double TOUCH = 1.0E-7;

    /**
     * A body that stepped up is a hair higher or lower than the block, because the game rounds its
     * step. And a trunk box lies in a block only when it is deeper in it than this. In blocks.
     */
    private static final double ROUNDING = 1.0E-5;

    /**
     * How many free poses keep their height. A look of the planner goes on from its last pose one
     * tick later, after up to three tests of a braking distance; that of a strong Brachiosaurus
     * takes some 80 intervals. So 512 is enough with room to spare (a guess).
     */
    private static final int KEPT_POSES = 512;

    private final Body body;
    private final BlockPos.MutableBlockPos cell = new BlockPos.MutableBlockPos();
    private final GroundSupport.ColumnTop columns = this::topOfColumn;

    /** The free poses and the heights of the feet there; the newest lies before the next one. */
    private final double[] keptX = new double[KEPT_POSES];

    private final double[] keptZ = new double[KEPT_POSES];
    private final double[] keptFeet = new double[KEPT_POSES];
    private int nextKept;

    /** Where the animal was at the last {@link #resetTested()}. */
    private double resetX = Double.NaN;

    private double resetZ;
    private double resetFeet;

    /** What the body asks the blocks in the test that runs. */
    private CollisionContext context = CollisionContext.empty();

    private BlockFilter filter = BlockFilter.VANILLA;

    /** The lowest floor of a planned drop, and the yaw of its line over the edge. */
    private double lowestFloor = NO_DROP;

    private double dropYaw;

    /** Whether the way that is tested goes along that line. */
    private boolean isOnDropLine;

    /** The footprint for which {@link #topOfColumn} looks for ground; whether it met a fluid. */
    private AABB footprint = new AABB(0, 0, 0, 0, 0, 0);

    private boolean hasMetFluid;

    /** The highest ground that the last {@link #wayPastEdge} found. */
    private double heldAt;

    /** The space of the tests since the last reset; empty while the minimum is infinite. */
    private double minX;

    private double minY;
    private double minZ;
    private double maxX;
    private double maxY;
    private double maxZ;

    private long boxTests;

    /**
     * Makes the tests of an animal. It reads nothing of the animal yet.
     *
     * @param animal the animal
     */
    public SweptBody(Dinosaur animal) {
        this(new OfAnimal(animal));
    }

    /** Makes the tests of a body. */
    SweptBody(Body body) {
        this.body = body;
        Arrays.fill(this.keptX, Double.NaN);
        this.forgetTested();
    }

    /** A body as the tests see it: its numbers now, and its world. In blocks. */
    interface Body {
        /** Returns the blocks, and the entities that are solid for the body. */
        CollisionGetter level();

        /** Returns the animal, or null for a body with none. */
        @Nullable
        Entity entity();

        double x();

        /** Returns the height of the feet. */
        double y();

        double z();

        /** Returns the width of the movement box. */
        float width();

        /** Returns the height of the movement box. */
        float height();

        /** Returns the highest rise that it steps. */
        double step();

        /** Returns the deepest drop that it goes down, in rows of blocks. */
        double drop();

        /** Returns a box of the trunk, the front or the rear one, with the feet at a place. */
        AABB trunkAt(boolean isFront, double x, double feet, double z, double yaw);

        /** Returns how far the trunk reaches from the middle of the body, in blocks. */
        double trunkReach();

        /** Returns what blocks are for the body. */
        BlockFilter filter();

        /** Returns the blocks that count as air when they lie on water. */
        Predicate<BlockState> covers();

        /** Returns whether a block in a box stops each step in it, as a fence does. */
        boolean refusesStep(AABB zone);

        /** Returns whether it swims in the water at a place, and so does not sink to its ground. */
        boolean swimsAt(double x, double y, double z);
    }

    // The animal.

    /**
     * Returns whether the body may go from one pose to the next: the swept movement box, and where
     * the bend is not 0 the swept trunk boxes, on the floor of the interval (a floor change is
     * split into the rise or fall and the level move); step height, support, head room, hazards,
     * loaded land.
     *
     * <p>Water in which the animal wades or swims is a way, as for the path search.
     *
     * @param animal the animal, on the server
     * @param from the pose at the start: see the class for its height
     * @param to the pose at the end; its bend says whether the body turns on the way to it
     * @param margin the free room round the trunk, in blocks: 0.2, or 0. A straight way ignores it
     * @param isDucked whether the low head room counts. Not read yet: until the head room of a walk
     *     has a height of its own, that of the movement box counts
     */
    public static boolean isFree(
            Dinosaur animal, Pose from, Pose to, double margin, boolean isDucked) {
        return animal.sweptBody().isFree(from, to, margin);
    }

    /**
     * Returns the box of all that the tests of an animal read since the last {@link
     * #resetTested()}, for a closed way: a block that changes in it can open the way. The ground
     * under the way is in it, down to where the tests looked for it.
     */
    public static AABB testedBox(Dinosaur animal) {
        return animal.sweptBody().testedBox();
    }

    // The test.

    /** Returns the answer of {@link #isFree(Dinosaur, Pose, Pose, double, boolean)}. */
    boolean isFree(Pose from, Pose to, double margin) {
        this.filter = this.body.filter();
        Entity entity = this.body.entity();
        this.context = entity == null ? CollisionContext.empty() : CollisionContext.of(entity);
        double start = this.feetAt(from);
        double feet = start;
        AABB before = this.bodyAt(from.x(), start, from.z());
        boolean isTurning = Math.abs(to.bend()) > STRAIGHT_BEND;
        // The remainder is the smaller of the two angles between them.
        double offLine = Math.IEEEremainder(to.yaw() - this.dropYaw, 2 * Math.PI);
        this.isOnDropLine = Math.abs(offLine) <= DROP_ANGLE;
        if (!this.isLoaded(before, to, isTurning ? margin + this.body.trunkReach() : 0)) {
            return false;
        }

        double wayX = to.x() - from.x();
        double wayZ = to.z() - from.z();
        double longest = INTERVAL_WIDTHS * this.body.width();
        int parts = Math.max(1, Mth.ceil(Math.hypot(wayX, wayZ) / longest));
        double x = from.x();
        double z = from.z();
        for (int part = 1; part <= parts; part++) {
            double share = part / (double) parts;
            double nextX = from.x() + wayX * share;
            double nextZ = from.z() + wayZ * share;
            double level = this.levelOf(x, z, nextX, nextZ, feet);
            if (Double.isNaN(level)
                    || (isTurning && !this.isTrunkFree(from, to, part - 1, parts, level, margin))) {
                return false;
            }
            feet = this.settle(x, z, nextX, nextZ, level);
            if (Double.isNaN(feet)) {
                return false;
            }
            AABB way =
                    this.bodyAt(x, level, z)
                            .minmax(this.bodyAt(nextX, level, nextZ))
                            .minmax(this.bodyAt(nextX, feet, nextZ));
            if (BlockReads.entersHarm(this.body.level(), before, way, this.filter)) {
                return false;
            }
            x = nextX;
            z = nextZ;
        }
        this.keep(to, feet);
        return true;
    }

    /** Whether the land under an interval is loaded, and one block more on each side. */
    private boolean isLoaded(AABB before, Pose to, double more) {
        AABB all = before.minmax(this.bodyAt(to.x(), before.minY, to.z())).inflate(more, 0, more);
        return PathFollow.isLoaded(
                this.body.level(), all.minX - 1, all.minZ - 1, all.maxX + 1, all.maxZ + 1);
    }

    /** The movement box with the middle of its feet at a place, a hair smaller than the body. */
    private AABB bodyAt(double x, double feet, double z) {
        return this.boxAt(x, feet, z, this.body.width() / 2D - TOUCH);
    }

    /** The movement box for a test of its room ({@link #SIDE_ROOM}). */
    private AABB roomAt(double x, double feet, double z) {
        return this.boxAt(x, feet, z, this.body.width() / 2D - SIDE_ROOM);
    }

    private AABB boxAt(double x, double feet, double z, double half) {
        return new AABB(
                x - half,
                feet + TOUCH,
                z - half,
                x + half,
                feet + this.body.height() - TOUCH,
                z + half);
    }

    // The floor.

    /**
     * Returns the height of the feet at which the body goes level from one place to the next: its
     * own, or that of the block in its way that it steps onto. NaN where neither is free. A body
     * that is in a block takes no step: it has to get out first.
     */
    private double levelOf(double x, double z, double nextX, double nextZ, double feet) {
        AABB before = this.roomAt(x, feet, z);
        AABB after = this.roomAt(nextX, feet, nextZ);
        AABB way = before.minmax(after);
        if (this.hasRoom(way) || this.isNoDeeper(before, after)) {
            return feet;
        }
        AABB body = this.bodyAt(x, feet, z).minmax(this.bodyAt(nextX, feet, nextZ));
        // NaN: no block is in the way, but a boat or the border of the world.
        double top = this.highestIn(way);
        double step = this.body.step();
        AABB zone = new AABB(body.minX, body.minY, body.minZ, body.maxX, feet + step, body.maxZ);
        if (Double.isNaN(top)
                || !BodyFit.canStep(top - feet, step)
                || this.body.refusesStep(zone)) {
            return Double.NaN;
        }
        // The game lifts the whole body before it moves it to the side.
        AABB lifted = this.roomAt(x, top, z);
        return this.hasRoom(before.minmax(lifted))
                        && this.hasRoom(lifted.minmax(this.roomAt(nextX, top, nextZ)))
                ? top
                : Double.NaN;
    }

    private boolean hasRoom(AABB box) {
        this.boxTests++;
        this.note(box);
        return BlockReads.isFreeFor(
                this.body.level(), this.body.entity(), box, this.body.covers(), this.filter);
    }

    /** Whether the movement box, which is in a block already, goes no deeper and meets no other. */
    private boolean isNoDeeper(AABB before, AABB after) {
        AABB swept = before.minmax(after);
        Entity entity = this.body.entity();
        return this.isNoDeeper(before, after, null, false)
                && this.body.level().noEntityCollision(entity, swept)
                && this.body.level().noBorderCollision(entity, swept);
    }

    /** The height of the highest block that reaches into a box, or NaN for none. */
    private double highestIn(AABB box) {
        double highest = Double.NaN;
        // From one row down: a fence there is 1.5 blocks high.
        for (int y = Mth.floor(box.minY) - 1; y <= Mth.floor(box.maxY); y++) {
            for (int x = Mth.floor(box.minX); x <= Mth.floor(box.maxX); x++) {
                for (int z = Mth.floor(box.minZ); z <= Mth.floor(box.maxZ); z++) {
                    for (AABB part : this.shapeAt(x, y, z).toAabbs()) {
                        double top = y + part.maxY;
                        if (!(top <= highest) && box.intersects(part.move(x, y, z))) {
                            highest = top;
                        }
                    }
                }
            }
        }
        return highest;
    }

    private BlockState blockAt(int x, int y, int z) {
        return this.body.level().getBlockState(this.cell.set(x, y, z));
    }

    private VoxelShape shapeAt(int x, int y, int z) {
        return this.shapeOf(this.blockAt(x, y, z));
    }

    /** The shape that the block read last has for the body, in its own cell. */
    private VoxelShape shapeOf(BlockState state) {
        if (state.isAir()) {
            return Shapes.empty();
        }
        CollisionGetter level = this.body.level();
        VoxelShape shape = BlockReads.shape(level, this.cell, state, this.filter, this.context);
        return !shape.isEmpty()
                        && BlockReads.isBrokenCover(level, this.cell, state, this.body.covers())
                ? Shapes.empty()
                : shape;
    }

    /**
     * Returns the height at which the feet come to rest at the end of a level way: that of the
     * highest ground under the body. NaN where the way leads over a gap, or over an edge that is
     * too high for it. A body whose middle is past an edge already rests on what holds it, as long
     * as its middle comes no farther from there. It does not leave ground that carries it that way.
     *
     * @param feet the height of the feet on the way
     */
    private double settle(double x, double z, double nextX, double nextZ, double feet) {
        double ground = this.groundAt(nextX, nextZ, feet);
        if (!Double.isNaN(ground)) {
            return ground;
        }
        double before = this.wayPastEdge(x, z, feet);
        double held = this.heldAt;
        double after = this.wayPastEdge(nextX, nextZ, feet);
        if (Double.isNaN(after) || after > before + ROUNDING) {
            return Double.NaN;
        }
        double nowHeld = this.heldAt;
        boolean goesDown = nowHeld < held - ROUNDING;
        return goesDown && !Double.isNaN(this.groundAt(x, z, feet)) ? Double.NaN : nowHeld;
    }

    /**
     * Returns how far the middle of a body is beside the nearest of the highest columns under it,
     * which hold it, in blocks; NaN with no ground under it. Keeps the height of those columns.
     */
    private double wayPastEdge(double x, double z, double feet) {
        this.footprint = this.bodyAt(x, feet, z);
        this.heldAt = Double.NaN;
        double least = Double.NaN;
        for (int bx = Mth.floor(this.footprint.minX); bx <= Mth.floor(this.footprint.maxX); bx++) {
            for (int bz = Mth.floor(this.footprint.minZ);
                    bz <= Mth.floor(this.footprint.maxZ);
                    bz++) {
                double top = this.topOfColumn(bx, bz);
                if (Double.isNaN(top) || top < this.heldAt - ROUNDING) {
                    continue;
                }
                double besideX = Math.max(0, Math.max(bx - x, x - bx - 1));
                double besideZ = Math.max(0, Math.max(bz - z, z - bz - 1));
                double way = Math.hypot(besideX, besideZ);
                // A lower column does not hold the body.
                least = top <= this.heldAt + ROUNDING && way >= least ? least : way;
                this.heldAt = top <= this.heldAt ? this.heldAt : top;
            }
        }
        return least;
    }

    /**
     * Returns the height of the highest ground that carries a body at a place, or the height of its
     * feet where it swims; NaN where nothing carries it.
     */
    private double groundAt(double x, double z, double feet) {
        this.footprint = this.bodyAt(x, feet, z);
        this.hasMetFluid = false;
        double ground = GroundSupport.walkTop(x, z, this.body.width(), this.columns);
        if (this.hasMetFluid) {
            double inWater = Double.isNaN(ground) ? feet - ROUNDING : ground + ROUNDING;
            if (this.body.swimsAt(x, inWater, z)) {
                return feet;
            }
        }
        return ground;
    }

    /**
     * The height of the ground in one column under the feet, or NaN when it lies deeper than the
     * body goes down: one step, and along the line of a planned drop to its floor.
     */
    private double topOfColumn(int x, int z) {
        double feet = this.footprint.minY - TOUCH;
        double lowest = feet - this.body.step() - ROUNDING;
        int lowestRow = this.isOnDropLine ? this.lowestRow(feet) : Integer.MAX_VALUE;
        for (int y = Mth.floor(feet - ROUNDING); y + 1 >= lowest || y >= lowestRow; y--) {
            this.note(x, y, z, x + 1, y + 1, z + 1);
            BlockState state = this.blockAt(x, y, z);
            this.hasMetFluid |= !state.getFluidState().isEmpty();
            double top = this.topUnder(this.shapeOf(state), x, y, z, feet + ROUNDING);
            if (!Double.isNaN(top)) {
                return top >= lowest || y >= lowestRow ? top : Double.NaN;
            }
        }
        return Double.NaN;
    }

    /**
     * The lowest row in which a block may end the planned drop. Vanilla counts a drop so: from the
     * row of one path place to that of the next, and the ground lies in the row below it.
     */
    private int lowestRow(double feet) {
        if (this.lowestFloor == NO_DROP) {
            return Integer.MAX_VALUE;
        }
        int deepest = rowOf(feet) - Mth.floor(this.body.drop());
        return Math.max(deepest, rowOf(this.lowestFloor)) - 1;
    }

    /** The row of the path place at which a body stands with its feet at a height. */
    private static int rowOf(double feet) {
        return Mth.floor(feet + 0.5);
    }

    /**
     * The highest top of a shape in a cell that lies under the footprint and not above a height;
     * NaN for none. In a cell beside the footprint each part of the block counts.
     */
    private double topUnder(VoxelShape shape, int x, int y, int z, double highest) {
        if (shape.isEmpty()) {
            return Double.NaN;
        }
        if (shape == Shapes.block()) {
            return y + 1 <= highest ? y + 1 : Double.NaN;
        }
        AABB feet = this.footprint;
        boolean isBeside =
                x + 1 <= feet.minX || x >= feet.maxX || z + 1 <= feet.minZ || z >= feet.maxZ;
        double top = Double.NaN;
        for (AABB part : shape.toAabbs()) {
            boolean isUnder =
                    isBeside
                            || (x + part.maxX > feet.minX
                                    && x + part.minX < feet.maxX
                                    && z + part.maxZ > feet.minZ
                                    && z + part.minZ < feet.maxZ);
            if (isUnder && y + part.maxY <= highest && !(y + part.maxY <= top)) {
                top = y + part.maxY;
            }
        }
        return top;
    }

    // The trunk.

    /**
     * Whether both boxes of the trunk are free in one part of an interval.
     *
     * @param part the parts before this one
     * @param parts all parts of the interval
     * @param feet the height of the feet on the level part of the move
     */
    private boolean isTrunkFree(
            Pose from, Pose to, int part, int parts, double feet, double margin) {
        double begin = part / (double) parts;
        double end = (part + 1) / (double) parts;
        return this.isTrunkFree(true, from, to, begin, end, feet, margin)
                && this.isTrunkFree(false, from, to, begin, end, feet, margin);
    }

    /** Whether one box of the trunk is free. With no margin it may swing a little into a block. */
    private boolean isTrunkFree(
            boolean isFront,
            Pose from,
            Pose to,
            double begin,
            double end,
            double feet,
            double margin) {
        AABB before = this.trunkAt(isFront, from, to, begin, feet, margin);
        AABB after = this.trunkAt(isFront, from, to, end, feet, margin);
        this.boxTests++;
        this.note(before.minmax(after));
        AABB noSwing = null;
        if (margin == 0) {
            double x = Mth.lerp(end, from.x(), to.x());
            double z = Mth.lerp(end, from.z(), to.z());
            noSwing = after.move(x - after.getCenter().x, 0, z - after.getCenter().z);
        }
        return this.isNoDeeper(before, after, noSwing, true);
    }

    /**
     * Whether a box that goes from one place to the next comes into no block. In a block that it
     * touches already it may stay, or get out of it, but not go deeper.
     *
     * @param noSwing the box where the turn does not move it, for one that may swing a little into
     *     a block ({@link #SWING_ROOM}); else null
     * @param isTrunk whether the blocks beside such a block are the same wall. The trunk goes along
     *     a wall that it touches and comes to the next block of it in each step. The game stops the
     *     movement box there
     */
    private boolean isNoDeeper(AABB before, AABB after, @Nullable AABB noSwing, boolean isTrunk) {
        AABB swept = before.minmax(after);
        for (int y = Mth.floor(swept.minY) - 1; y <= Mth.floor(swept.maxY); y++) {
            for (int x = Mth.floor(swept.minX); x <= Mth.floor(swept.maxX); x++) {
                for (int z = Mth.floor(swept.minZ); z <= Mth.floor(swept.maxZ); z++) {
                    if (this.depthIn(swept, x, y, z) <= ROUNDING
                            || (noSwing != null && this.isSmallSwing(swept, noSwing, x, y, z))) {
                        continue;
                    }
                    double known =
                            isTrunk
                                    ? this.depthInWall(before, x, y, z)
                                    : this.depthIn(before, x, y, z);
                    if (known <= ROUNDING || this.depthIn(after, x, y, z) > known + ROUNDING) {
                        return false;
                    }
                }
            }
        }
        return true;
    }

    /**
     * Whether a box of the trunk is only a little deep in the block of a cell. Where the turn moves
     * it only a little to that side, the part of the trunk that is wider than the movement box
     * comes on top: it lies in a wall that the movement box touches.
     */
    private boolean isSmallSwing(AABB swept, AABB noSwing, int x, int y, int z) {
        double wider = Math.max(0, (noSwing.getXsize() - this.body.width()) / 2) + SIDE_ROOM;
        for (AABB part : this.shapeAt(x, y, z).toAabbs()) {
            if (!isBesideInHeight(swept, y, part)) {
                continue;
            }
            double east = swept.maxX - x - part.minX;
            double west = x + part.maxX - swept.minX;
            double south = swept.maxZ - z - part.minZ;
            double north = z + part.maxZ - swept.minZ;
            double depth = Math.min(Math.min(east, west), Math.min(south, north));
            double swing;
            if (depth == east) {
                swing = swept.maxX - noSwing.maxX;
            } else if (depth == west) {
                swing = noSwing.minX - swept.minX;
            } else if (depth == south) {
                swing = swept.maxZ - noSwing.maxZ;
            } else {
                swing = noSwing.minZ - swept.minZ;
            }
            double most = swing <= SWING_ROOM + ROUNDING ? SWING_ROOM + wider : SWING_ROOM;
            if (depth > most + ROUNDING) {
                return false;
            }
        }
        return true;
    }

    /**
     * A box of the trunk at a share of the way from one pose to the next. It is no wider than the
     * whole blocks that the movement box needs, or no wide body could turn in its own lane.
     */
    private AABB trunkAt(
            boolean isFront, Pose from, Pose to, double share, double feet, double margin) {
        double x = Mth.lerp(share, from.x(), to.x());
        double z = Mth.lerp(share, from.z(), to.z());
        double yaw = Mth.lerp(share, from.yaw(), to.yaw());
        AABB trunk = this.body.trunkAt(isFront, x, feet, z, yaw);
        double tooWide = Math.max(0, trunk.getXsize() - BlockReads.cells(this.body.width()));
        double room = margin - tooWide / 2;
        return trunk.inflate(room, 0, room);
    }

    /** How deep a box lies in the block of a cell, or in one of the four beside it. */
    private double depthInWall(AABB box, int x, int y, int z) {
        double alongX = Math.max(this.depthIn(box, x - 1, y, z), this.depthIn(box, x + 1, y, z));
        double alongZ = Math.max(this.depthIn(box, x, y, z - 1), this.depthIn(box, x, y, z + 1));
        return Math.max(this.depthIn(box, x, y, z), Math.max(alongX, alongZ));
    }

    /**
     * How far a box must go to the side to be out of the block of a cell, in blocks; 0 for a box
     * that is not in it.
     */
    private double depthIn(AABB box, int x, int y, int z) {
        VoxelShape shape = this.shapeAt(x, y, z);
        if (shape.isEmpty() || y + shape.max(Direction.Axis.Y) <= box.minY + ROUNDING) {
            return 0;
        }
        double depth = 0;
        for (AABB part : shape.toAabbs()) {
            if (isBesideInHeight(box, y, part)) {
                double inX = Math.min(x + part.maxX - box.minX, box.maxX - x - part.minX);
                double inZ = Math.min(z + part.maxZ - box.minZ, box.maxZ - z - part.minZ);
                depth = Math.max(depth, Math.min(inX, inZ));
            }
        }
        return depth;
    }

    /** Whether a part of the block in a row is as high as a part of a box. */
    private static boolean isBesideInHeight(AABB box, int y, AABB part) {
        return y + part.maxY > box.minY + ROUNDING && y + part.minY < box.maxY - ROUNDING;
    }

    // The heights of the poses.

    /** Returns the height of the feet at a pose, as far as it is known (see the class). */
    double feetAt(Pose pose) {
        double x = pose.x();
        double z = pose.z();
        if (x == this.body.x() && z == this.body.z()) {
            return this.body.y();
        }
        if (x == this.resetX && z == this.resetZ) {
            return this.resetFeet;
        }
        for (int back = 1; back <= KEPT_POSES; back++) {
            int index = Math.floorMod(this.nextKept - back, KEPT_POSES);
            if (this.keptX[index] == x && this.keptZ[index] == z) {
                return this.keptFeet[index];
            }
        }
        return this.body.y();
    }

    private void keep(Pose pose, double feet) {
        this.keptX[this.nextKept] = pose.x();
        this.keptZ[this.nextKept] = pose.z();
        this.keptFeet[this.nextKept] = feet;
        this.nextKept = (this.nextKept + 1) % KEPT_POSES;
    }

    // The planned drop.

    /**
     * Lets the ways that are tested from now on lead over an edge that is higher than a step. With
     * no planned drop a way goes down one step height at most, so no body leaves its path over an
     * edge beside it. Only the caller knows where the path goes down: it calls this before the
     * tests of a curve to a place below the edge, and with {@link #NO_DROP} after them, also when
     * they fail. The body takes the drop only while its heading at the end of an interval is within
     * 10° of the line, straight or in a turn. No drop is deeper than the animal goes down ({@code
     * getMaxFallDistance}).
     *
     * @param lowestFloor the lowest of the next places of the path to which the body may fall: the
     *     height of its node ({@code Node.y}) or of the feet there
     * @param lineYaw the yaw of the line over the edge, from the last place above it to the first
     *     one below, in radians as in {@link Pose}; any value with {@link #NO_DROP}
     */
    public void mayDropTo(double lowestFloor, double lineYaw) {
        this.lowestFloor = lowestFloor;
        this.dropYaw = lineYaw;
    }

    // The tested space.

    /** Forgets the tested space, and notes where the animal stands. The box tests count on. */
    public void resetTested() {
        this.forgetTested();
        this.resetX = this.body.x();
        this.resetZ = this.body.z();
        this.resetFeet = this.body.y();
    }

    private void forgetTested() {
        this.minX = Double.POSITIVE_INFINITY;
        this.minY = Double.POSITIVE_INFINITY;
        this.minZ = Double.POSITIVE_INFINITY;
        this.maxX = Double.NEGATIVE_INFINITY;
        this.maxY = Double.NEGATIVE_INFINITY;
        this.maxZ = Double.NEGATIVE_INFINITY;
    }

    private void note(AABB box) {
        this.note(box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ);
    }

    private void note(
            double fromX, double fromY, double fromZ, double toX, double toY, double toZ) {
        this.minX = Math.min(this.minX, fromX);
        this.minY = Math.min(this.minY, fromY);
        this.minZ = Math.min(this.minZ, fromZ);
        this.maxX = Math.max(this.maxX, toX);
        this.maxY = Math.max(this.maxY, toY);
        this.maxZ = Math.max(this.maxZ, toZ);
    }

    /**
     * Returns the space of all tests since the last reset ({@link #testedBox(Dinosaur)}); with no
     * test since then the box of the body.
     */
    AABB testedBox() {
        return this.minX > this.maxX
                ? this.bodyAt(this.body.x(), this.body.y(), this.body.z())
                : new AABB(this.minX, this.minY, this.minZ, this.maxX, this.maxY, this.maxZ);
    }

    /** Returns how many boxes were tested against the blocks so far; it only grows. */
    public long boxTests() {
        return this.boxTests;
    }

    /** An animal as the tests see it. Each answer is that of now. */
    private record OfAnimal(Dinosaur animal) implements Body {
        @Override
        public CollisionGetter level() {
            return this.animal.level();
        }

        @Override
        public Entity entity() {
            return this.animal;
        }

        @Override
        public double x() {
            return this.animal.getX();
        }

        @Override
        public double y() {
            return this.animal.getY();
        }

        @Override
        public double z() {
            return this.animal.getZ();
        }

        @Override
        public float width() {
            return this.animal.getBbWidth();
        }

        @Override
        public float height() {
            return this.animal.getBbHeight();
        }

        @Override
        public double step() {
            return this.animal.maxUpStep();
        }

        @Override
        public double drop() {
            return this.animal.getMaxFallDistance();
        }

        @Override
        public AABB trunkAt(boolean isFront, double x, double feet, double z, double yaw) {
            return Trunk.boxAt(this.animal, isFront, x, feet, z, yaw);
        }

        @Override
        public double trunkReach() {
            return Trunk.reach(this.animal);
        }

        @Override
        public BlockFilter filter() {
            return this.animal.blockFilter();
        }

        @Override
        public Predicate<BlockState> covers() {
            return ThinCover.readAsAir(this.animal);
        }

        /** The same answer as for the move that the game makes. */
        @Override
        public boolean refusesStep(AABB zone) {
            return BodyFit.holdsStepStopper(this.level(), this.filter(), zone);
        }

        @Override
        public boolean swimsAt(double x, double y, double z) {
            return WaterNodes.wouldSwimAt(this.animal, BlockPos.containing(x, y, z));
        }
    }
}
