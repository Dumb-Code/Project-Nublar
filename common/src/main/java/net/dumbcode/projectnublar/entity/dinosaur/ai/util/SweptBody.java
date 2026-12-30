package net.dumbcode.projectnublar.entity.dinosaur.ai.util;

import java.util.Arrays;
import java.util.function.Predicate;
import net.dumbcode.projectnublar.entity.dinosaur.BlockFilter;
import net.dumbcode.projectnublar.entity.dinosaur.BlockReads;
import net.dumbcode.projectnublar.entity.dinosaur.BodyFit;
import net.dumbcode.projectnublar.entity.dinosaur.BodyRoom;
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
import net.minecraft.world.entity.LivingEntity;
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
 * <p>On the level part the body has its head room too ({@link BodyRoom#walkHeight}): no block hangs
 * lower than that over its footprint. Two bodies need room for their movement box only: one that is
 * under a lower roof already, as {@link BodyRoom#headRoom} has it, and one that goes under a deck
 * over water in which it swims. A way for the low pose ({@link LowPose}) asks for the low box only,
 * and an animal that is low already has that box on any way. An interval asks for all this anew in
 * each of its parts, so a long one gives the same answer as the short ones on the same way.
 *
 * <p>A body that is in a block already, as in a gate that closed on it, may stay in it or get out,
 * but not go deeper. The same holds for the space of its head room. One whose middle is past an
 * edge may go along the edge or back.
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

    /**
     * The corners that a box round a slanting way holds too much are no longer than this on their
     * shorter side, where a block is near. In blocks (a guess).
     */
    private static final double CORNER = 0.01;

    /** Two boxes that only touch do not overlap. In blocks. */
    private static final double TOUCH = 1.0E-7;

    /** So far a body may stick out over a drop on a curve with room, in blocks (a guess). */
    private static final double EDGE_ROOM = 0.02;

    /**
     * A body takes a higher step than this straight on, as long as it has another way. A swimmer
     * has no such step: the water lifts it.
     */
    private static final double TURN_STEP = 0.5;

    /** The nose goes at most so deep into a block on a curve out of a dead end (design). */
    private static final double NOSE_BLOCKS = 0.25;

    /** A fence that carries a body reaches so far up from its own block, in blocks. */
    private static final double FENCE_TOP = 1.5;

    /**
     * How far a search for bodies looks beside its box, in blocks. Vanilla finds an animal by its
     * hitbox, and the body of an adult Gallimimus stands 0.2 blocks beside that on each side.
     */
    private static final double BODY_BESIDE_HITBOX = 0.5;

    /** A cover on the ground or on water is at most this thick, in blocks: a lily pad is 3/32. */
    private static final double COVER = BodyRoom.COVER;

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

    /** The height of the movement box in the test that runs: that of now, or the low one. */
    private float height;

    /** Whether the tests are for the low pose, also of an animal that still stands upright. */
    private boolean isDucked;

    /** Whether the trunk is low in the test that runs. */
    private boolean isTrunkLow;

    /** The free height that the body needs over its feet in the test that runs, in blocks. */
    private double headRoom;

    /** The lowest floor of a planned drop, and the yaw of its line over the edge. */
    private double lowestFloor = NO_DROP;

    private double dropYaw;

    /** The block onto which the body does not step ({@link #keepOff}); null for none. */
    private @Nullable BlockPos keptOff;

    /** Whether the way that is tested goes along that line. */
    private boolean isOnDropLine;

    /** The footprint for which {@link #topOfColumn} looks for ground; whether it met a fluid. */
    private AABB footprint = new AABB(0, 0, 0, 0, 0, 0);

    private boolean hasMetFluid;

    /** The top of the highest row of that fluid. */
    private double fluidTop;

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

        /**
         * Returns the free height over its floor that it needs to walk, at least the height of the
         * movement box.
         */
        double headRoom();

        /** Returns the height of the movement box in the low pose, for a body that ducks. */
        default float lowHeight() {
            return this.height();
        }

        /** Returns the highest rise that it steps. */
        double step();

        /** Returns the height of the highest ledge onto which it climbs from the water, or NaN. */
        double highestLedge();

        /** Returns the deepest drop that it goes down, in rows of blocks. */
        double drop();

        /** Returns a box of the trunk, the front or the rear one, with the feet at a place. */
        AABB trunkAt(boolean isFront, double x, double feet, double z, double yaw);

        /** Returns how far the trunk reaches from the middle of the body, in blocks. */
        double trunkReach();

        /** Returns how far the tip of the nose lies ahead of the middle of the body, in blocks. */
        double noseReach();

        /** Returns the height of the nose over the feet, in blocks. */
        double noseHeight();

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
     * <p>Water in which the animal wades or swims is a way, as for the path search. A step backward
     * ({@code to.speed()} below 0) does not lead onto a fence.
     *
     * @param animal the animal, on the server
     * @param from the pose at the start: see the class for its height
     * @param to the pose at the end; its bend says whether the body turns on the way to it
     * @param margin the free room round the trunk, in blocks: 0.2, or 0. A straight way ignores it
     * @param isDucked whether the way is one for the low pose ({@link LowPose}): then the low box
     *     is all the head room that the body needs. Only for an animal that ducks
     */
    public static boolean isFree(
            Dinosaur animal, Pose from, Pose to, double margin, boolean isDucked) {
        SweptBody body = animal.sweptBody();
        body.isDucked = isDucked;
        return body.isFree(from, to, margin);
    }

    /**
     * Returns the box of all that the tests of an animal read since the last {@link
     * #resetTested()}, for a closed way: a block that changes in it can open the way. The ground
     * under the way is in it, down to where the tests looked for it.
     */
    public static AABB testedBox(Dinosaur animal) {
        return animal.sweptBody().testedBox();
    }

    /**
     * Lets no way lead up onto a block, until the next call: an animal goes round the feeder from
     * which it eats.
     *
     * @param block the block, or null for none
     */
    void keepOff(@Nullable BlockPos block) {
        this.keptOff = block;
    }

    // The test.

    /** Returns the answer of {@link #isFree(Dinosaur, Pose, Pose, double, boolean)}. */
    boolean isFree(Pose from, Pose to, double margin) {
        this.filter = this.body.filter();
        Entity entity = this.body.entity();
        this.context = entity == null ? CollisionContext.empty() : CollisionContext.of(entity);
        this.height = this.isDucked ? this.body.lowHeight() : this.body.height();
        this.isTrunkLow = this.isDucked || (entity != null && entity.isCrouching());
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
            double floor = feet;
            feet = this.settle(x, z, nextX, nextZ, level);
            if (Double.isNaN(feet)
                    || (isTurning
                            && margin > 0
                            && ((Math.abs(feet - floor) > TURN_STEP + ROUNDING
                                            && !this.swims(Mth.floor(x), floor, Mth.floor(z)))
                                    || this.leansOut(x, z, nextX, nextZ, feet)))
                    || (to.speed() < 0 && this.isOnFence(nextX, nextZ, feet))) {
                return false;
            }
            AABB after = this.bodyAt(nextX, feet, nextZ);
            AABB way =
                    this.bodyAt(x, level, z).minmax(this.bodyAt(nextX, level, nextZ)).minmax(after);
            // The box of a slanted step reaches over the way at its corners, and where the real
            // steps begin on the way is not known: so much farther a fire may reach.
            double corner = Math.min(Math.abs(nextX - x), Math.abs(nextZ - z));
            AABB near = way.inflate(corner, 0, corner);
            if (BlockReads.entersHarm(this.body.level(), before, near, this.filter)) {
                return false;
            }
            before = after;
            x = nextX;
            z = nextZ;
        }
        this.keep(to, feet);
        return true;
    }

    /** Whether a fence is under the feet of a body at a place. */
    private boolean isOnFence(double x, double z, double feet) {
        AABB body = this.bodyAt(x, feet, z);
        return this.body.refusesStep(body.setMinY(feet - FENCE_TOP).setMaxY(feet - TOUCH));
    }

    /** Whether the land under an interval is loaded, and one block more on each side. */
    private boolean isLoaded(AABB before, Pose to, double more) {
        AABB all = before.minmax(this.bodyAt(to.x(), before.minY, to.z())).inflate(more, 0, more);
        return BlockReads.isLoaded(
                this.body.level(), all.minX - 1, all.minZ - 1, all.maxX + 1, all.maxZ + 1);
    }

    /** The movement box with the middle of its feet at a place, a hair smaller than the body. */
    private AABB bodyAt(double x, double feet, double z) {
        return this.boxAt(x, feet, z, this.body.width() / 2D - TOUCH);
    }

    /** The movement box with the head room over it, for a test of its room ({@link #SIDE_ROOM}). */
    private AABB roomAt(double x, double feet, double z) {
        double top = BodyRoom.topOver(feet, this.height, this.headRoom);
        return this.boxAt(x, feet, z, this.body.width() / 2D - SIDE_ROOM).setMaxY(top - TOUCH);
    }

    private AABB boxAt(double x, double feet, double z, double half) {
        return new AABB(
                x - half, feet + TOUCH, z - half, x + half, feet + this.height - TOUCH, z + half);
    }

    // The floor.

    /**
     * Returns the height of the feet at which the body goes level from one place to the next, with
     * its head room, or with room for its movement box only where that is enough (see the class).
     * NaN where it is not free.
     */
    private double levelOf(double x, double z, double nextX, double nextZ, double feet) {
        this.headRoom = this.isDucked ? this.height : this.body.headRoom();
        double level = this.levelWithRoom(x, z, nextX, nextZ, feet);
        if (!Double.isNaN(level) || !this.needsBoxOnly(x, z, nextX, nextZ, feet)) {
            return level;
        }
        this.headRoom = this.height;
        return this.levelWithRoom(x, z, nextX, nextZ, feet);
    }

    /**
     * Whether low roofs hang over a level way and the body may go under them: it is under one at
     * the start, or it swims at the end. A body on a bank goes under those that all hang over water
     * in which it would swim, because its front is there before its middle.
     */
    private boolean needsBoxOnly(double x, double z, double nextX, double nextZ, double feet) {
        double width = this.body.width();
        double box = this.height;
        if (this.headRoom <= box) {
            return false;
        }
        AABB start = BodyRoom.roofZone(x, feet, z, width, box, this.headRoom);
        AABB way = start.minmax(BodyRoom.roofZone(nextX, feet, nextZ, width, box, this.headRoom));
        return this.hasRoof(way, BodyRoom.ANY_COLUMN)
                && (this.hasRoof(start, BodyRoom.ANY_COLUMN)
                        || this.swims(Mth.floor(nextX), feet, Mth.floor(nextZ))
                        || !this.hasRoof(way, (bx, bz) -> !this.swims(bx, feet, bz)));
    }

    private boolean hasRoof(AABB zone, BodyRoom.ColumnTest columns) {
        return BodyRoom.isUnderRoof(
                this.body.level(), this.filter, this.body.covers(), zone, columns);
    }

    /** Whether the body would swim in the water of a column, at its feet or right under them. */
    private boolean swims(int x, double feet, int z) {
        return this.body.swimsAt(x + 0.5, feet + ROUNDING, z + 0.5)
                || this.body.swimsAt(x + 0.5, feet - ROUNDING, z + 0.5);
    }

    /**
     * Returns the height of the feet at which the body goes level with the head room of the test
     * that runs: its own, or that of the block in its way that it steps onto. NaN where neither is
     * free. A body that is in a block takes no step: it has to get out first.
     */
    private double levelWithRoom(double x, double z, double nextX, double nextZ, double feet) {
        AABB before = this.roomAt(x, feet, z);
        AABB after = this.roomAt(nextX, feet, nextZ);
        AABB way = before.minmax(after);
        if (this.hasRoomOnWay(x, z, nextX, nextZ, feet) || this.isNoDeeper(before, after)) {
            return feet;
        }
        AABB body = this.bodyAt(x, feet, z).minmax(this.bodyAt(nextX, feet, nextZ));
        // NaN: no block is in the way, but a boat or the border of the world.
        double top = this.highestIn(way);
        double step = this.body.step();
        if (top - feet > step && top <= this.body.highestLedge() + ROUNDING) {
            // A swimmer climbs out of the water there.
            step = top - feet;
        }
        AABB zone = new AABB(body.minX, body.minY, body.minZ, body.maxX, feet + step, body.maxZ);
        if (Double.isNaN(top)
                || !BodyFit.canStep(top - feet, step)
                || this.body.refusesStep(zone)
                || (this.keptOff != null && zone.intersects(new AABB(this.keptOff)))) {
            return Double.NaN;
        }
        // The game lifts the whole body before it moves it to the side.
        AABB lifted = this.roomAt(x, top, z);
        return this.hasRoom(before.minmax(lifted))
                        && this.hasRoom(lifted.minmax(this.roomAt(nextX, top, nextZ)))
                ? top
                : Double.NaN;
    }

    /**
     * Whether the movement box has room on a level way. On a slanting way the box round both ends
     * also holds two corners to which the body never comes. So where that box is not free, each
     * half of the way is tested by itself: a body that just clears the end of a wall gets the same
     * answer wherever its interval begins.
     */
    private boolean hasRoomOnWay(double x, double z, double nextX, double nextZ, double feet) {
        if (this.hasRoom(this.roomAt(x, feet, z).minmax(this.roomAt(nextX, feet, nextZ)))) {
            return true;
        }
        if (Math.min(Math.abs(nextX - x), Math.abs(nextZ - z)) <= CORNER) {
            return false;
        }
        double middleX = (x + nextX) / 2;
        double middleZ = (z + nextZ) / 2;
        return this.hasRoomOnWay(x, z, middleX, middleZ, feet)
                && this.hasRoomOnWay(middleX, middleZ, nextX, nextZ, feet);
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
     * Whether a body on a curve sticks out farther over a drop at the end of a way than at its
     * start. As with the room round its trunk, a way with no margin may do that: a body that is
     * wider than its ledge has no other one.
     */
    private boolean leansOut(double x, double z, double nextX, double nextZ, double feet) {
        if (this.lowestFloor != NO_DROP) {
            return false;
        }
        double half = this.wayOverDrop((x + nextX) / 2, (z + nextZ) / 2, feet);
        double after = Math.max(half, this.wayOverDrop(nextX, nextZ, feet));
        return after > EDGE_ROOM && after > this.wayOverDrop(x, z, feet) + ROUNDING;
    }

    /** Returns how far a body sticks out over columns that are deeper than a step, in blocks. */
    private double wayOverDrop(double x, double z, double feet) {
        this.footprint = this.bodyAt(x, feet, z);
        AABB body = this.footprint;
        double most = 0;
        for (int bx = Mth.floor(body.minX); bx <= Mth.floor(body.maxX); bx++) {
            for (int bz = Mth.floor(body.minZ); bz <= Mth.floor(body.maxZ); bz++) {
                this.hasMetFluid = false;
                if (Double.isNaN(this.topOfColumn(bx, bz)) && !this.hasMetFluid) {
                    double alongX = Math.min(body.maxX, bx + 1) - Math.max(body.minX, bx);
                    double alongZ = Math.min(body.maxZ, bz + 1) - Math.max(body.minZ, bz);
                    most = Math.max(most, Math.min(alongX, alongZ));
                }
            }
        }
        return most;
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
            boolean isAbove = Double.isNaN(ground) && this.fluidTop < feet - ROUNDING;
            double top = isAbove ? this.fluidTop : feet;
            double inWater = Double.isNaN(ground) ? top - ROUNDING : ground + ROUNDING;
            if (this.body.swimsAt(x, inWater, z)) {
                // A bank under a part of the body still holds it over the water.
                boolean isHeld = isAbove && !Double.isNaN(this.wayPastEdge(x, z, feet));
                return isHeld ? Math.max(top, this.heldAt) : top;
            }
        }
        return ground;
    }

    /**
     * The height of the ground in one column under the feet, or NaN when it lies deeper than the
     * body goes down: one step, and along the line of a planned drop to its floor. From a lily pad
     * or a carpet the step counts from the row in which it lies, as on a path.
     */
    private double topOfColumn(int x, int z) {
        double feet = this.footprint.minY - TOUCH;
        double row = Mth.floor(feet + ROUNDING);
        double lowest = (feet - row <= COVER ? row : feet) - this.body.step() - ROUNDING;
        int lowestRow = this.isOnDropLine ? this.lowestRow(feet) : Integer.MAX_VALUE;
        for (int y = Mth.floor(feet - ROUNDING); y + 1 >= lowest || y >= lowestRow; y--) {
            this.note(x, y, z, x + 1, y + 1, z + 1);
            BlockState state = this.blockAt(x, y, z);
            if (!state.getFluidState().isEmpty()) {
                this.fluidTop = this.hasMetFluid ? Math.max(this.fluidTop, y + 1) : y + 1;
                this.hasMetFluid = true;
            }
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
        double top = this.isTrunkLow ? Math.min(trunk.maxY, feet + this.height) : trunk.maxY;
        return trunk.inflate(room, 0, room).setMaxY(top);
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

    // The nose.

    /**
     * Returns whether the tip of the nose is in no block at a pose, or at most a quarter block deep
     * in it from the side.
     */
    boolean hasNoseRoom(Pose pose) {
        double reach = this.body.noseReach();
        double x = pose.x() - Math.sin(pose.yaw()) * reach;
        double z = pose.z() + Math.cos(pose.yaw()) * reach;
        double y = this.feetAt(pose) + this.body.noseHeight();
        this.filter = this.body.filter();
        return !(this.isInBlock(x - NOSE_BLOCKS, y, z)
                && this.isInBlock(x + NOSE_BLOCKS, y, z)
                && this.isInBlock(x, y, z - NOSE_BLOCKS)
                && this.isInBlock(x, y, z + NOSE_BLOCKS));
    }

    private boolean isInBlock(double x, double y, double z) {
        int cellX = Mth.floor(x);
        int cellY = Mth.floor(y);
        int cellZ = Mth.floor(z);
        AABB cellOf = new AABB(cellX, cellY, cellZ, cellX + 1, cellY + 1, cellZ + 1);
        this.note(cellOf);
        for (AABB part : this.shapeAt(cellX, cellY, cellZ).toAabbs()) {
            if (part.contains(x - cellX, y - cellY, z - cellZ)) {
                return true;
            }
        }
        return false;
    }

    // Other bodies.

    /**
     * Returns whether a step takes the body of an animal into another animal or a player, or deeper
     * into one that it touches: on its way backward nothing pushes it back. An animal at its side,
     * whose box often touches it at a feeder, does not hold it. A small animal at the foot of a
     * step does: the body goes down there, by one block at most. Two dinosaurs meet with their
     * whole bodies ({@link Dinosaur#bodyBox}), not only with their legs.
     */
    public static boolean meetsBody(Dinosaur animal, Pose from, Pose to) {
        AABB before = animal.bodyBoxInWorld();
        AABB after = before.move(to.x() - from.x(), 0, to.z() - from.z());
        AABB way = after.setMinY(after.minY - BodyFit.STEP_HEIGHT);
        AABB search = way.inflate(BODY_BESIDE_HITBOX, 0, BODY_BESIDE_HITBOX);
        for (Entity other : animal.level().getEntities(animal, search, SweptBody::isBody)) {
            AABB body = bodyOf(other);
            if (overlap(way, body) > overlap(before, body) + TOUCH) {
                return true;
            }
        }
        return false;
    }

    /** Whether another animal or a player is in a box, dinosaurs with their whole bodies. */
    public static boolean isBodyIn(Dinosaur animal, AABB box) {
        AABB search = box.inflate(BODY_BESIDE_HITBOX, 0, BODY_BESIDE_HITBOX);
        for (Entity other : animal.level().getEntities(animal, search, SweptBody::isBody)) {
            if (bodyOf(other).intersects(box)) {
                return true;
            }
        }
        return false;
    }

    private static AABB bodyOf(Entity entity) {
        return entity instanceof Dinosaur dinosaur
                ? dinosaur.bodyBoxInWorld()
                : entity.getBoundingBox();
    }

    private static boolean isBody(Entity entity) {
        return entity instanceof LivingEntity && entity.isAlive() && !entity.isSpectator();
    }

    /**
     * Returns how deep two bodies are in each other: the shortest level way that parts them, in
     * blocks, 0 when they do not touch, also when one is below the other.
     */
    static double overlap(AABB body, AABB other) {
        if (body.minY >= other.maxY || other.minY >= body.maxY) {
            return 0;
        }
        double alongX = Math.min(body.maxX, other.maxX) - Math.max(body.minX, other.minX);
        double alongZ = Math.min(body.maxZ, other.maxZ) - Math.max(body.minZ, other.minZ);
        return Math.max(0, Math.min(alongX, alongZ));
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
        if (this.minX > this.maxX) {
            this.height = this.body.height();
            return this.bodyAt(this.body.x(), this.body.y(), this.body.z());
        }
        return new AABB(this.minX, this.minY, this.minZ, this.maxX, this.maxY, this.maxZ);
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
        public float lowHeight() {
            return LowPose.height(this.animal);
        }

        @Override
        public double headRoom() {
            return BodyRoom.walkHeight(this.animal);
        }

        @Override
        public double step() {
            return this.animal.maxUpStep();
        }

        @Override
        public double highestLedge() {
            return this.animal.ownMoveControl().highestLedge();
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
        public double noseReach() {
            return Trunk.noseReach(this.animal);
        }

        @Override
        public double noseHeight() {
            return Trunk.noseHeight(this.animal);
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
