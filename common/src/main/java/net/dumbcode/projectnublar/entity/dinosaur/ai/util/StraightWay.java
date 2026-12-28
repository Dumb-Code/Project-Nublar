package net.dumbcode.projectnublar.entity.dinosaur.ai.util;

import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import java.util.function.Predicate;
import net.dumbcode.projectnublar.entity.dinosaur.BendBrake;
import net.dumbcode.projectnublar.entity.dinosaur.BlockFilter;
import net.dumbcode.projectnublar.entity.dinosaur.BlockReads;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.LabHatchling;
import net.dumbcode.projectnublar.entity.dinosaur.ProbeGrid;
import net.dumbcode.projectnublar.entity.dinosaur.ThinCover;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * The straight way of one animal to a later place of its path. A path goes from block centre to
 * block centre, so on a way at a slant to the grid it bends at most of its places. On open ground
 * the animal leaves out the places between and walks in one line.
 *
 * <ul>
 *   <li><b>Choice</b> ({@link #look}): the farthest place to which the box of the body has a free
 *       way, with ground under all of it and no block that the path search avoids. The way must
 *       have {@link #SPARE_BLOCKS} to spare on each side, because no body follows a line exactly.
 *   <li><b>Check</b> ({@link #check}): the way that the body needs to come to rest is read anew in
 *       each tick, the rest of it now and then, both with the exact box. A way that is no longer
 *       free is dropped at once: the animal goes on to the nearest place that it left out. When the
 *       block is right before the body, it gives its path up. On a path in doubt ({@link
 *       FenceAwareNavigation#isInDoubt}) it does that at any place, also where no straight way is.
 *       The game tells of no change to fire or lava, because they have no shape. So the animal
 *       looks for them itself.
 * </ul>
 *
 * <p>Cost: on one path each block column of a way is read once in {@value #COLUMN_TICKS} ticks, but
 * for those right before the body. An animal with no straight way reads one block in each column
 * right before it. It loads no chunk. The server thread only.
 */
final class StraightWay {
    /** The longest way, in blocks and in places of the path (start value). */
    static final int MOST_BLOCKS = 16;

    /** The ticks between two looks for a farther place, and between two checks of a whole way. */
    private static final int LOOK_TICKS = 5;

    /** What is known of a block column far ahead holds so long. In ticks. */
    static final int COLUMN_TICKS = 20;

    /**
     * The room that a way has to spare on each side when the animal takes it, in blocks (start
     * value): after a turn a walking body is up to this far beside its line.
     */
    static final double SPARE_BLOCKS = 0.15;

    /**
     * The box goes along a way in steps of half its width, and of no less than this: a hatchling
     * can be 0.05 blocks wide. In blocks.
     */
    private static final double LEAST_STEP = 0.5;

    /**
     * A way in use that is not free in these steps is tested once more in steps so many times
     * shorter. The box of a whole step on a slant way also covers its corners beside the body. The
     * boxes move on with the walk, and then such a corner can lie on a wall that the body passes
     * with room to spare.
     */
    private static final int SHORT_STEPS = 4;

    /**
     * What is at most this much higher than the feet does not stop a body on its way: grass beside
     * a dirt path, a carpet, one layer of snow. In blocks.
     */
    private static final double LOW_BLOCKS = 0.13;

    /** A body this near a block does not lie in it, in blocks. */
    private static final double TOUCH_BLOCKS = 1.0E-4;

    /** More columns than the longest way of the widest animal has: then the old ones go. */
    private static final int MOST_COLUMNS = 512;

    private static final int NO_PLACE = -1;

    private final FenceAwareNavigation navigation;
    private final Dinosaur animal;
    private final Columns columns = new Columns(this::readColumn);
    private final BlockPos.MutableBlockPos cell = new BlockPos.MutableBlockPos();

    /** The place to which the straight way leads, by its index in the path, or none. */
    private int place = NO_PLACE;

    /** The first place that the way left out. */
    private int firstSkipped;

    /** Where the way began. */
    private @Nullable Vec3 wayFrom;

    private long nextLookTime;
    private long nextCheckTime;

    /** Game time from which the animal may plan again at once for a block right before it. */
    private long nextPlanTime;

    /** Whether the animal gave its path up and has no other one yet. */
    private boolean waitsForPath;

    /** What the columns in {@link #columns} were read for. */
    private double feetY = Double.NaN;

    private double height;
    private BlockFilter filter = BlockFilter.VANILLA;

    /**
     * Makes the straight way of an animal. It reads nothing of the animal yet.
     *
     * @param navigation the navigation of the animal
     * @param animal the animal
     */
    StraightWay(FenceAwareNavigation navigation, Dinosaur animal) {
        this.navigation = navigation;
        this.animal = animal;
    }

    /**
     * Begins with another path, or with none. The animal reads the blocks anew: a new path can lead
     * round one that changed. After a path that was given up it walks for some ticks before it
     * gives up the next one, however long it waited.
     */
    void begin() {
        if (this.waitsForPath) {
            this.waitsForPath = false;
            this.nextPlanTime = this.level().getGameTime() + LOOK_TICKS;
        }
        this.forget();
        this.columns.clear();
    }

    private void forget() {
        this.place = NO_PLACE;
        this.wayFrom = null;
    }

    /** Returns where the straight way to the next place of the path began, or null for none. */
    @Nullable
    Vec3 wayFrom(Path path) {
        return path.getNextNodeIndex() == this.place ? this.wayFrom : null;
    }

    // The check of a way in use.

    /**
     * Drops the way when it is no longer free: the body was pushed aside, or a block changed. Call
     * it in each tick on the ground, before anything reads the next place of the path. The
     * navigation can have another path afterwards, or none.
     */
    void check(Path path) {
        long now = this.level().getGameTime();
        boolean isOnWay = path.getNextNodeIndex() == this.place;
        if (!isOnWay && this.isFireAhead(path)) {
            this.planAgain(now);
            return;
        }
        if (now >= this.nextPlanTime && this.navigation.isInDoubt() && this.isStoppedOn(path)) {
            this.planAgain(now);
            return;
        }
        if (!isOnWay) {
            return;
        }
        boolean isWholeDue = now >= this.nextCheckTime;
        if (isWholeDue) {
            this.nextCheckTime = this.nextTime(now);
        }
        Vec3 way = ProbeGrid.nextOnPath(path, this.animal).subtract(this.animal.position());
        this.standHere();
        if (!this.isNearFree(way)) {
            this.drop(path);
            this.planAgain(now);
        } else if (!this.isOnLevel(way) || (isWholeDue && !this.isStillFree(way))) {
            this.drop(path);
            this.navigation.recomputePath();
        }
    }

    /**
     * Whether something stops the body on its path, as far as it goes before it can come to rest.
     * So the animal stops before a gate that closed, and does not run against it. It looks from
     * place to place, and no farther than to the next step, jump or water. A body that is in a
     * block or in lava already goes on: it must get out.
     */
    private boolean isStoppedOn(Path path) {
        if (this.animal.isInWater()) {
            return false;
        }
        this.standHere();
        double near = this.nearBlocks();
        AABB start = this.animal.getBoundingBox();
        AABB body = start;
        Vec3 from = this.animal.position();
        for (int i = path.getNextNodeIndex(); near > 0 && i < path.getNodeCount(); i++) {
            Vec3 place = ProbeGrid.placeOnPath(path, i, this.animal);
            Vec3 way = place.subtract(from);
            if (!this.isLevelWalkTo(path, i)) {
                return false;
            }
            if (!this.isAtOpenDoor(path, i) && !isFree(body, way, 0, near, this::isPassable)) {
                return this.isPassable(start);
            }
            near -= way.horizontalDistance();
            body = body.move(way.x, 0, way.z);
            from = place;
            if (near >= 0 && !this.hasGround(body)) {
                return true;
            }
        }
        return false;
    }

    /** Whether the body comes to a place of the path with no jump and at the height of its feet. */
    private boolean isLevelWalkTo(Path path, int index) {
        return Math.abs(path.getNode(index).y - this.feetY) <= LOW_BLOCKS
                && !(path.getNode(index) instanceof JumpEdge.Landing);
    }

    /**
     * Whether fire or lava lies on the path, as far as the body goes before it can come to rest. No
     * path leads through them, so they came there after the search. It looks as {@link
     * #isStoppedOn} does, but also over steps, and only at the rows of blocks in which the feet are
     * on the way. A body in the fire goes on.
     */
    private boolean isFireAhead(Path path) {
        if (this.animal.isInWater()) {
            return false;
        }
        this.standHere();
        double near = this.nearBlocks();
        AABB start = this.animal.getBoundingBox();
        AABB body = start;
        Vec3 from = this.animal.position();
        // Dirt paths and soul sand are a little lower than a block.
        int startRow = Mth.floor(this.feetY + LOW_BLOCKS);
        int row = startRow;
        for (int i = path.getNextNodeIndex(); near > 0 && i < path.getNodeCount(); i++) {
            if (path.getNode(i) instanceof JumpEdge.Landing) {
                return false;
            }
            Vec3 place = ProbeGrid.placeOnPath(path, i, this.animal);
            Vec3 way = place.subtract(from);
            int rowBefore = row;
            int rowAfter = path.getNode(i).y;
            if (!isFreeInUse(
                    body,
                    way,
                    near,
                    box ->
                            this.isFreeOfFire(box, rowBefore)
                                    && (rowAfter == rowBefore
                                            || this.isFreeOfFire(box, rowAfter)))) {
                return this.isFreeOfFire(start, startRow);
            }
            near -= way.horizontalDistance();
            body = body.move(way.x, 0, way.z);
            from = place;
            row = rowAfter;
        }
        return false;
    }

    /** Whether no fire and no lava is in a box, in one row of blocks. */
    private boolean isFreeOfFire(AABB box, int row) {
        int lastX = Mth.floor(box.maxX - TOUCH_BLOCKS);
        int lastZ = Mth.floor(box.maxZ - TOUCH_BLOCKS);
        for (int x = Mth.floor(box.minX + TOUCH_BLOCKS); x <= lastX; x++) {
            for (int z = Mth.floor(box.minZ + TOUCH_BLOCKS); z <= lastZ; z++) {
                if (this.isLoaded(x, z)
                        && isFireOrLava(this.level().getBlockState(this.cell.set(x, row, z)))) {
                    return false;
                }
            }
        }
        return true;
    }

    private static boolean isFireOrLava(BlockState state) {
        return state.is(BlockTags.FIRE) || state.getFluidState().is(FluidTags.LAVA);
    }

    /** Whether a place of the path, or the one before it, lies in an open door: the body fits. */
    private boolean isAtOpenDoor(Path path, int index) {
        float width = this.animal.getBbWidth();
        return DoorAim.isOpenAt(this.level(), path, index, width)
                || (index > 0 && DoorAim.isOpenAt(this.level(), path, index - 1, width));
    }

    /**
     * Whether a body at a place of its path has ground at most one step under it, or water, in one
     * block column or more: a wide body stands on a rim too.
     */
    private boolean hasGround(AABB body) {
        int under = Mth.floor(this.feetY) - 1;
        int lastX = Mth.floor(body.maxX - TOUCH_BLOCKS);
        int lastZ = Mth.floor(body.maxZ - TOUCH_BLOCKS);
        for (int x = Mth.floor(body.minX + TOUCH_BLOCKS); x <= lastX; x++) {
            for (int z = Mth.floor(body.minZ + TOUCH_BLOCKS); z <= lastZ; z++) {
                AABB column = new AABB(x, this.feetY, z, x + 1, this.feetY + 1, z + 1);
                if (!this.isLoaded(x, z)
                        || !this.level().getFluidState(this.cell.set(x, under, z)).isEmpty()
                        || BlockReads.fullSupport(this.level(), column, this.filter)) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Whether a body on its path can be in a box: no block is in it, no lava and no fire. That is
     * less than a straight way asks ({@link #isBoxFree}). An open gate, a stream and honey do not
     * stop a path.
     */
    private boolean isPassable(AABB box) {
        Level level = this.level();
        boolean isPartly = false;
        int lastX = Mth.floor(box.maxX - TOUCH_BLOCKS);
        int lastZ = Mth.floor(box.maxZ - TOUCH_BLOCKS);
        int head = Mth.floor(box.maxY + LOW_BLOCKS - TOUCH_BLOCKS);
        for (int x = Mth.floor(box.minX + TOUCH_BLOCKS); x <= lastX; x++) {
            for (int z = Mth.floor(box.minZ + TOUCH_BLOCKS); z <= lastZ; z++) {
                if (!this.isLoaded(x, z)) {
                    return true;
                }
                for (int y = Mth.floor(this.feetY) - 1; y <= head; y++) {
                    BlockState state = level.getBlockState(this.cell.set(x, y, z));
                    if (state.isAir()) {
                        continue;
                    }
                    if (isFireOrLava(state)) {
                        return false;
                    }
                    VoxelShape shape = BlockReads.shape(level, this.cell, state, this.filter);
                    isPartly |=
                            !shape.isEmpty()
                                    && y + shape.max(Direction.Axis.Y) > this.feetY + LOW_BLOCKS;
                }
            }
        }
        return !isPartly || this.isFreeOfBlocks(box);
    }

    /**
     * Asks for a new path, because the old one can lead through the block right before the body. A
     * path that is only marked gets its new plan up to a second later, and a runner is in the lava
     * by then. So the animal gives it up, every {@value #LOOK_TICKS} ticks at most.
     */
    private void planAgain(long now) {
        if (now < this.nextPlanTime) {
            this.navigation.recomputePath();
            return;
        }
        this.nextPlanTime = now + LOOK_TICKS;
        this.waitsForPath = true;
        this.navigation.giveUpPath();
    }

    /**
     * Whether the way is free as far as the body goes before it can come to rest, when it brakes in
     * the next tick. It reads each block anew: lava flows, and doors close.
     */
    private boolean isNearFree(Vec3 way) {
        AABB body = this.animal.getBoundingBox();
        return isFreeInUse(body, way, this.nearBlocks(), box -> this.isBoxFree(box, true));
    }

    /** The way that the body needs to come to rest when it brakes in the next tick, in blocks. */
    private double nearBlocks() {
        double roll = BendBrake.rollBlocks(this.animal) + BendBrake.speedOf(this.animal);
        return Math.max(roll, LEAST_STEP);
    }

    /**
     * Gives the way up: the animal goes to the nearest of the places that it left out. What it knew
     * of the blocks is out of date, or it would take the same way again.
     */
    private void drop(Path path) {
        int nearest = this.firstSkipped;
        double least = Double.POSITIVE_INFINITY;
        for (int i = this.firstSkipped; i < this.place; i++) {
            Vec3 place = ProbeGrid.placeOnPath(path, i, this.animal);
            Vec3 aside = place.subtract(this.animal.position());
            if (aside.horizontalDistanceSqr() < least) {
                least = aside.horizontalDistanceSqr();
                nearest = i;
            }
        }
        path.setNextNodeIndex(nearest);
        this.forget();
        this.columns.clear();
    }

    // The choice of a way.

    /**
     * Makes the farthest place of the path to which a straight way is free the next one.
     *
     * @param isNewPlace whether the next place changed or the path is new. Otherwise the animal
     *     looks every {@value #LOOK_TICKS} ticks, and in between it walks to the last answer
     */
    void look(Path path, boolean isNewPlace) {
        long now = this.level().getGameTime();
        if (!isNewPlace && now < this.nextLookTime) {
            return;
        }
        this.nextLookTime = this.nextTime(now);
        this.standHere();
        int next = path.getNextNodeIndex();
        for (int i = this.lastLevelPlace(path); i > next; i--) {
            Vec3 goal = ProbeGrid.placeOnPath(path, i, this.animal);
            Vec3 way = goal.subtract(this.animal.position());
            // The move control ends the walk of a lone lab hatchling when its next place lies
            // outside its home. So it goes place by place to the edge.
            if (way.horizontalDistance() <= MOST_BLOCKS
                    && this.isOnLevel(way)
                    && !LabHatchling.blocksMove(this.animal, goal.x, goal.z)
                    && this.isWayFree(way, SPARE_BLOCKS)) {
                if (next != this.place) {
                    this.firstSkipped = next;
                }
                this.place = i;
                this.wayFrom = this.animal.position();
                path.setNextNodeIndex(i);
                return;
            }
        }
    }

    /**
     * The time of the next look or check. Animals that set off in one tick spread from there on.
     */
    private long nextTime(long now) {
        return now + LOOK_TICKS - Math.floorMod(now + this.animal.getId(), LOOK_TICKS);
    }

    /**
     * Returns the last place after the next one to which a straight way can lead: they all lie on
     * the same height, and none lies behind a jump, a door or a gate. In water there is none.
     */
    private int lastLevelPlace(Path path) {
        int next = path.getNextNodeIndex();
        if (this.animal.isInWater() || path.getNextNode() instanceof DoorAim.DoorNode) {
            return next;
        }
        int farthest = Math.min(next + MOST_BLOCKS, path.getNodeCount() - 1);
        int last = next;
        while (last < farthest) {
            Node node = path.getNode(last + 1);
            if (node.y != path.getNextNode().y
                    || node instanceof JumpEdge.Landing
                    || node instanceof DoorAim.DoorNode) {
                break;
            }
            last++;
        }
        return last;
    }

    /** Whether the feet are so near the height of the place that the body reaches it on foot. */
    private boolean isOnLevel(Vec3 way) {
        return Math.abs(way.y) < this.navigation.getMaxVerticalDistanceToWaypoint();
    }

    // The way of a box.

    private boolean isWayFree(Vec3 way, double spare) {
        AABB body = this.animal.getBoundingBox();
        return isFree(body, way, spare, MOST_BLOCKS, box -> this.isBoxFree(box, false))
                && this.holdsNoSolidEntity(body, way);
    }

    /** Whether the whole of a way in use is free for the body itself. */
    private boolean isStillFree(Vec3 way) {
        AABB body = this.animal.getBoundingBox();
        return isFreeInUse(body, way, MOST_BLOCKS, box -> this.isBoxFree(box, false))
                && this.holdsNoSolidEntity(body, way);
    }

    /**
     * Returns whether a body can go on along a way that it took, with no room to spare ({@link
     * #SHORT_STEPS}). The parameters are those of {@link #isFree}.
     */
    static boolean isFreeInUse(AABB body, Vec3 way, double nearBlocks, Predicate<AABB> isBoxFree) {
        return isFree(body, way, 0, nearBlocks, 1, isBoxFree)
                || isFree(body, way, 0, nearBlocks, SHORT_STEPS, isBoxFree);
    }

    /**
     * Returns whether a body can go along a way. Its box goes along in steps of half its width;
     * each step asks for the box round all of that step, so it misses no post between two.
     *
     * @param body the box of the body where it stands
     * @param way the way, of which only the horizontal part counts
     * @param spare the room to spare on each side, in blocks. The first step needs none: a body
     *     that stands at a wall can walk away from it
     * @param nearBlocks the part of the way to test, from the body on, in blocks. It has the steps
     *     of the whole way: with others its boxes would cover corners beside a slant way that the
     *     choice of the way did not test
     * @param isBoxFree whether the body can be in a box
     */
    static boolean isFree(
            AABB body, Vec3 way, double spare, double nearBlocks, Predicate<AABB> isBoxFree) {
        return isFree(body, way, spare, nearBlocks, 1, isBoxFree);
    }

    /**
     * Returns whether a body can go along a way, with each step cut into parts. The boxes of the
     * parts lie in the box of the whole step.
     */
    private static boolean isFree(
            AABB body,
            Vec3 way,
            double spare,
            double nearBlocks,
            int parts,
            Predicate<AABB> isBoxFree) {
        double stepBlocks = Math.max(body.getXsize() / 2, LEAST_STEP);
        double blocks = way.horizontalDistance();
        int steps = parts * Math.max(1, Mth.ceil(blocks / stepBlocks));
        Vec3 step = new Vec3(way.x / steps, 0, way.z / steps);
        for (int i = 0; i < steps && i * blocks / steps < nearBlocks; i++) {
            AABB box = body.move(step.scale(i)).expandTowards(step);
            if (!isBoxFree.test(i == 0 ? box : box.inflate(spare, 0, spare))) {
                return false;
            }
        }
        return true;
    }

    /**
     * Whether no boat and no other solid entity stands on a way. Mostly there is none in the whole
     * area round it, so one question is enough.
     */
    private boolean holdsNoSolidEntity(AABB body, Vec3 way) {
        Level level = this.level();
        return level.noEntityCollision(this.animal, body.expandTowards(way.x, 0, way.z))
                || isFree(
                        body,
                        way,
                        0,
                        MOST_BLOCKS,
                        box -> level.noEntityCollision(this.animal, box));
    }

    /**
     * Whether the body can be in a box: each block column under it has ground and nothing that the
     * path search avoids, and no block is in the box.
     *
     * @param isReadAnew whether each column is read now, and not taken from what is known
     */
    private boolean isBoxFree(AABB box, boolean isReadAnew) {
        long now = this.level().getGameTime();
        boolean isPartly = false;
        int lastX = Mth.floor(box.maxX - TOUCH_BLOCKS);
        int lastZ = Mth.floor(box.maxZ - TOUCH_BLOCKS);
        for (int x = Mth.floor(box.minX + TOUCH_BLOCKS); x <= lastX; x++) {
            for (int z = Mth.floor(box.minZ + TOUCH_BLOCKS); z <= lastZ; z++) {
                Column column = isReadAnew ? this.readColumn(x, z) : this.columns.at(x, z, now);
                if (column == Column.CLOSED) {
                    return false;
                }
                isPartly |= column == Column.PARTLY;
            }
        }
        return !isPartly || this.isFreeOfBlocks(box);
    }

    /** Whether no block is in a box, but for what lies low on the ground. */
    private boolean isFreeOfBlocks(AABB box) {
        return BlockReads.isFreeFor(
                this.level(),
                this.animal,
                box.move(0, LOW_BLOCKS, 0).deflate(TOUCH_BLOCKS),
                ThinCover.readAsAir(this.animal),
                this.filter);
    }

    // The block columns.

    /** What a block column is for a body that goes over it on foot. */
    enum Column {
        /** It has ground, and nothing is over it. */
        FREE,
        /** Something is over the ground that does not fill the column, such as a post. */
        PARTLY,
        /** No part of the body may be in it: no ground, a danger or a full block. */
        CLOSED
    }

    /** What an animal knows of the block columns near its way. */
    static final class Columns {
        /** Reads the blocks of a column. */
        @FunctionalInterface
        interface Reader {
            Column read(int x, int z);
        }

        private record Known(Column column, long time) {}

        private final Reader reader;
        private final Long2ObjectMap<Known> known = new Long2ObjectOpenHashMap<>();

        Columns(Reader reader) {
            this.reader = reader;
        }

        /** Returns a column. It reads the blocks when the last answer is too old. */
        Column at(int x, int z, long now) {
            long key = ChunkPos.pack(x, z);
            Known last = this.known.get(key);
            if (last != null && now - last.time < COLUMN_TICKS) {
                return last.column;
            }
            if (this.known.size() >= MOST_COLUMNS) {
                this.known.clear();
            }
            Column column = this.reader.read(x, z);
            this.known.put(key, new Known(column, now));
            return column;
        }

        void clear() {
            this.known.clear();
        }
    }

    /** Forgets the columns when the body stands higher or lower now, or has grown. */
    private void standHere() {
        BlockFilter filterNow = this.animal.blockFilter();
        if (this.feetY != this.animal.getY()
                || this.height != this.animal.getBbHeight()
                || this.filter != filterNow) {
            this.feetY = this.animal.getY();
            this.height = this.animal.getBbHeight();
            this.filter = filterNow;
            this.columns.clear();
        }
    }

    private Column readColumn(int x, int z) {
        Level level = this.level();
        if (!this.isLoaded(x, z)) {
            return Column.CLOSED;
        }
        AABB all = new AABB(x, this.feetY, z, x + 1, this.feetY + this.height, z + 1);
        if (!BlockReads.fullSupport(level, all, this.filter)
                || BlockReads.touchesHazard(level, all, this.filter)) {
            return Column.CLOSED;
        }
        Column column = Column.FREE;
        int head = Mth.floor(all.maxY + LOW_BLOCKS - TOUCH_BLOCKS);
        for (int y = Mth.floor(this.feetY) - 1; y <= head; y++) {
            BlockState state = level.getBlockState(this.cell.set(x, y, z));
            VoxelShape shape = BlockReads.shape(level, this.cell, state, this.filter);
            if (shape.isEmpty()
                    || y + shape.max(Direction.Axis.Y) <= this.feetY + LOW_BLOCKS
                    || y + shape.min(Direction.Axis.Y) >= all.maxY + LOW_BLOCKS - TOUCH_BLOCKS) {
                continue;
            }
            if (state.isCollisionShapeFullBlock(level, this.cell)) {
                return Column.CLOSED;
            }
            column = Column.PARTLY;
        }
        return column;
    }

    private boolean isLoaded(int x, int z) {
        int chunkX = SectionPos.blockToSectionCoord(x);
        int chunkZ = SectionPos.blockToSectionCoord(z);
        return this.level().getChunkForCollisions(chunkX, chunkZ) != null;
    }

    private Level level() {
        return this.animal.level();
    }
}
