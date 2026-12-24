package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

import it.unimi.dsi.fastutil.longs.Long2ByteOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2DoubleOpenHashMap;
import net.dumbcode.projectnublar.entity.dinosaur.BodyMass;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.ThinCover;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.CollisionGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.function.Predicate;

/**
 * The only herd class that reads blocks (spec "Fitting"; the 26.2 port changes this one place). Every test
 * uses a member's {@link ClearanceBox}:
 * <ul>
 *   <li><b>Fit</b>: the vanilla collision query ({@code noCollision}) on the whole box at feet height, or
 *       raised by {@link #STEP_HEIGHT}. Real collision shapes: leaves, slabs, carpets, glass and barrier
 *       blocks count as they are. One exception: a thing on water that the animal breaks, such as a lily pad
 *       ({@link ThinCover}), counts as air.</li>
 *   <li><b>Ground</b>: a collision shape within {@link #MAX_DROP} blocks under the column that holds the box
 *       centre (fix P12c, {@link GroundSupport#standTop}: under at least half the columns when the centre lies on
 *       a column boundary; before P12c any footprint column was enough, so a body 0.6 past a rim "stood"), with
 *       no hazard (fluid, fire, cactus, fences, walls, electric fences ...) under any column on the way down
 *       and none in the feet layer. The stand height is the highest ground top under the box.</li>
 * </ul>
 * Results are cached per herd, keyed by {@link ClearanceBox#probeKey}; probe positions are rounded to 0.25
 * first so a cached answer is exact. Stand results live {@link #STAND_CACHE_TICKS}: the ground does not
 * change faster than that, and followers in a column probe the same cells a few ticks apart, so they share
 * them (a per-tick cache would miss on every probe). The guard's fit results live one tick. One instance
 * per herd. Server thread only. The block tests that need no cache lie in {@link BlockReads}; the
 * static methods here pass on to them.
 * <p>
 * Public for one caller outside the package, {@code FenceAwareNodeEvaluator}: the path node test
 * ({@link #pathProbe}, {@link PathProbe}), so a vanilla path never leads a herd member where the guard stops it,
 * and the rim rules of every dinosaur's paths ({@link #nodeSupport}, {@link NodeSupport}).
 */
public final class BodyFit {

    /**
     * Largest drop of a calm animal, in blocks: the vanilla safe fall for mobs. The herd's own checks and the
     * landing of a jump use it for each animal, also for a hunter.
     */
    public static final int MAX_DROP = 3;
    /**
     * Largest drop that the path of an animal with an attack target goes down, in blocks. A wounded animal gets
     * less, by vanilla's rule ({@code Dinosaur.getMaxFallDistance}). A fall of 6 costs 3 health points. A start
     * value for the playtest.
     */
    public static final int MAX_HUNT_DROP = 6;
    /**
     * The rise that each stand and fit test tries, in blocks. For a body with a higher step the
     * guard of {@code HerdMoveControl} asks once more, at that height.
     */
    static final double STEP_HEIGHT = 1.0D;
    static final double SIDE_ROOM_STEP = 0.5D;
    /** Side room is measured up to this far: 3 lanes 4.2 apart in open ground (Gallimimus) need 4.2 on each side, a wider species more (plan review decision 9). */
    static final double MAX_SIDE_ROOM = 5.5D;
    /** A straight-line reach is sampled every this many blocks (spec: every block). */
    static final double REACH_STEP = 1.0D;
    /** Stand results are kept this many ticks; a block placed or broken is seen within a second. */
    static final int STAND_CACHE_TICKS = 20;
    /**
     * Rows a path node's rim rule reads per column (fix P12c, {@link NodeSupport}): the node cell and the two
     * rows under it. Ground one step ({@link #STEP_HEIGHT}) below the node floor is the top of a full block in
     * the second row down ({@link GroundSupport#columnGrounds}); nothing lower can ground the node.
     */
    static final int NODE_GROUND_ROWS = 3;
    static final double EPSILON = 1.0E-7D;
    /** {@link #standCache} value for a key not cached (stand results are a height or NaN, never this). */
    private static final double STAND_ABSENT = Double.NEGATIVE_INFINITY;
    /** {@link #fitCache} values: one lookup per probe, with 0 for a key not cached. */
    private static final byte FIT_ABSENT = 0;
    private static final byte FIT_NO = 1;
    private static final byte FIT_YES = 2;

    private final Long2DoubleOpenHashMap standCache = new Long2DoubleOpenHashMap();
    private final Long2ByteOpenHashMap fitCache = new Long2ByteOpenHashMap();
    private final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
    private long fitTick = Long.MIN_VALUE;
    private long standTick = -STAND_CACHE_TICKS;
    /** One column scan of {@link #groundBelow} ({@link #scanColumn}), made once so a probe allocates no lambda. */
    private final GroundSupport.ColumnTop columnScan = this::scanColumn;
    /** The level, collision context and top row {@link #scanColumn} reads; set by {@link #groundBelow} for its scan only. */
    private @Nullable ServerLevel scanLevel;
    private @Nullable CollisionContext scanContext;
    private int scanStart;

    BodyFit() {
        this.standCache.defaultReturnValue(STAND_ABSENT);
        this.fitCache.defaultReturnValue(FIT_ABSENT);
    }

    /**
     * The clearance box of a herd member, from its species, its hitbox and its size ratio
     * ({@link BodyMass#sizeRatio}), which holds the growth, the size gene and the rolled size.
     */
    static ClearanceBox boxOf(Dinosaur dinosaur) {
        return ClearanceBox.of(BuiltInRegistries.ENTITY_TYPE.getKey(dinosaur.getType()).getPath(),
                dinosaur.getBbWidth(), dinosaur.getBbHeight(), BodyMass.sizeRatio(dinosaur));
    }

    /**
     * The feet height at which the box stands with its bottom centre at (x, z), starting from {@code feetY}
     * (stepping up at most {@link #STEP_HEIGHT}, down at most {@link #MAX_DROP}), or NaN if it cannot stand
     * there (no fit, no ground, or a hazard). Cached for {@link #STAND_CACHE_TICKS}.
     */
    double standY(ServerLevel level, Entity walker, ClearanceBox box, double x, double feetY, double z) {
        refresh(level);
        double qx = ClearanceBox.quantise(x);
        double qy = ClearanceBox.quantise(feetY);
        double qz = ClearanceBox.quantise(z);
        long key = box.probeKey(qx, qy, qz);
        double cached = this.standCache.get(key);
        if (cached != STAND_ABSENT) {
            return cached;
        }
        double result = standUncached(level, walker, box, qx, qy, qz);
        this.standCache.put(key, result);
        return result;
    }

    boolean canStand(ServerLevel level, Entity walker, ClearanceBox box, double x, double feetY, double z) {
        return !Double.isNaN(standY(level, walker, box, x, feetY, z));
    }

    /**
     * The feet height at which the box stands on the surface at (x, z), or NaN (journey targets, playtest fix
     * P9). Loads no chunk: NaN unless the column's chunk is loaded and entity-ticking, which is checked before
     * any block read. An entity-ticking chunk has its neighbours loaded, so the box's footprint reads only
     * loaded chunks. The start height is the chunk's heightmap ({@code MOTION_BLOCKING_NO_LEAVES}: just above
     * the ground, or the water, under any leaves); {@link #standY} then rejects water, hazards and places where
     * the box does not fit (under low leaves, on a trunk among leaves).
     */
    double surfaceStandY(ServerLevel level, Entity walker, ClearanceBox box, double x, double z) {
        int blockX = Mth.floor(x);
        int blockZ = Mth.floor(z);
        if (!level.isPositionEntityTicking(this.pos.set(blockX, walker.getBlockY(), blockZ))) {
            return Double.NaN;
        }
        int surface = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, blockX, blockZ);
        return standY(level, walker, box, x, surface, z);
    }

    /**
     * The path node test for this animal's next path computation, or {@code null} when the guard does not
     * run for it ({@link HerdSpacing#applies}: no group, or fighting), so vanilla pathing stays as it was: a
     * solo animal's box can be far taller than its hitbox (the model top sets it), and nothing stops its
     * body at a gap. Server thread only; paths are computed synchronously in the mob's tick.
     *
     * @param readAsAir the blocks that count as air when they lie on water ({@link ThinCover#readAsAir})
     */
    public static @Nullable PathProbe pathProbe(Dinosaur dinosaur, Predicate<BlockState> readAsAir) {
        if (!(dinosaur.level() instanceof ServerLevel level) || !HerdSpacing.applies(dinosaur)) {
            return null;
        }
        DinoGroup group = GroupManager.groupOf(dinosaur);
        if (group == null) {
            return null;
        }
        ClearanceBox box = dinosaur.getMoveControl() instanceof HerdMoveControl control ? control.box() : boxOf(dinosaur);
        return new PathProbe(group.fit(), level, dinosaur, box, readAsAir);
    }

    /**
     * The rim rules for this dinosaur's next path computation, or {@code null} for a body one column wide
     * (floor(width + 1) = 1, vanilla's footprint): it lies inside its column, so it has no rim to hang over.
     */
    public static @Nullable NodeSupport nodeSupport(Dinosaur dinosaur) {
        int footprint = Mth.floor(dinosaur.getBbWidth() + 1.0F);
        return footprint < 2 ? null : new NodeSupport(dinosaur, footprint);
    }

    /** Returns how many block columns a body covers on one axis: {@link BlockReads#cells}. */
    public static int cells(float width) {
        return BlockReads.cells(width);
    }

    /**
     * Returns whether a box stands on ground with its whole footprint:
     * {@link BlockReads#fullSupport}.
     */
    public static boolean fullSupport(BlockGetter level, AABB box) {
        return BlockReads.fullSupport(level, box);
    }

    /**
     * Returns whether a body in a box touches or stands on a block that paths avoid:
     * {@link BlockReads#touchesHazard}.
     */
    public static boolean touchesHazard(BlockGetter level, AABB box) {
        return BlockReads.touchesHazard(level, box);
    }

    /**
     * Returns whether a body that may stand in water touches a hazard:
     * {@link BlockReads#touchesHazardInWater}.
     */
    public static boolean touchesHazardInWater(BlockGetter level, AABB box) {
        return BlockReads.touchesHazardInWater(level, box);
    }

    /**
     * Returns whether a block is a fence, a wall, a fence gate or a part of an electric fence:
     * {@link BlockReads#isFenceLike}.
     */
    public static boolean isFenceLike(BlockGetter level, BlockPos pos) {
        return BlockReads.isFenceLike(level, pos);
    }

    /** Collision only: does the box fit at feet height or one step up? The guard's test. Cached for this tick. */
    boolean fits(ServerLevel level, Entity walker, ClearanceBox box, double x, double feetY, double z) {
        refresh(level);
        double qx = ClearanceBox.quantise(x);
        double qy = ClearanceBox.quantise(feetY);
        double qz = ClearanceBox.quantise(z);
        long key = box.probeKey(qx, qy, qz);
        byte cached = this.fitCache.get(key);
        if (cached != FIT_ABSENT) {
            return cached == FIT_YES;
        }
        boolean result = boxClear(level, walker, box, qx, qy, qz) || boxClear(level, walker, box, qx, qy + STEP_HEIGHT, qz);
        this.fitCache.put(key, result ? FIT_YES : FIT_NO);
        return result;
    }

    /**
     * Walks a straight line from (fromX, fromY, fromZ) to (toX, toZ), standing every {@link #REACH_STEP}
     * blocks, each step starting from the height found at the previous one.
     *
     * @return the feet height at the destination, or NaN if any step cannot stand
     */
    double reachY(ServerLevel level, Entity walker, ClearanceBox box, double fromX, double fromY, double fromZ, double toX, double toZ) {
        double dx = toX - fromX;
        double dz = toZ - fromZ;
        int steps = Math.max(1, (int) Math.ceil(Math.sqrt(dx * dx + dz * dz) / REACH_STEP));
        double y = fromY;
        for (int i = 1; i <= steps; i++) {
            double t = i / (double) steps;
            y = standY(level, walker, box, fromX + dx * t, y, fromZ + dz * t);
            if (Double.isNaN(y)) {
                return Double.NaN;
            }
        }
        return y;
    }

    /**
     * How far the box can stand sideways from (x, z) along the unit direction (sideX, sideZ), in steps of
     * {@link #SIDE_ROOM_STEP}, at most {@link #MAX_SIDE_ROOM}.
     */
    float sideRoom(ServerLevel level, Entity walker, ClearanceBox box, double x, double feetY, double z, double sideX, double sideZ) {
        return sideRoom(level, walker, box, x, feetY, z, sideX, sideZ, MAX_SIDE_ROOM);
    }

    /**
     * {@link #sideRoom} measured only as far as {@code enough}: the first step at or past it ends the measure,
     * so a caller that needs to know "at least this much" (the passage rule, {@code FollowFormation.roomBeside})
     * does not probe the whole {@link #MAX_SIDE_ROOM} in open ground. Returns at least {@code enough} when the
     * room reaches it, the room found otherwise.
     */
    float sideRoom(ServerLevel level, Entity walker, ClearanceBox box, double x, double feetY, double z,
                   double sideX, double sideZ, double enough) {
        double limit = Math.min(enough, MAX_SIDE_ROOM);
        for (double shift = SIDE_ROOM_STEP; ; shift += SIDE_ROOM_STEP) {
            if (!canStand(level, walker, box, x + sideX * shift, feetY, z + sideZ * shift)) {
                return (float) (shift - SIDE_ROOM_STEP);
            }
            if (shift >= limit - EPSILON) {
                return (float) shift;
            }
        }
    }

    private void refresh(ServerLevel level) {
        long now = level.getGameTime();
        if (now != this.fitTick) {
            this.fitCache.clear();
            this.fitTick = now;
        }
        if (now - this.standTick >= STAND_CACHE_TICKS || now < this.standTick) {
            this.standCache.clear();
            this.standTick = now;
        }
    }

    private double standUncached(ServerLevel level, Entity walker, ClearanceBox box, double x, double feetY, double z) {
        if (boxClear(level, walker, box, x, feetY, z)) {
            // The step-up scans a subset of the same columns, so it cannot succeed when this one fits.
            return feetHazard(level, box, x, feetY, z) ? Double.NaN : groundBelow(level, walker, box, x, feetY, z);
        }
        double up = feetY + STEP_HEIGHT;
        if (boxClear(level, walker, box, x, up, z) && !feetHazard(level, box, x, up, z)) {
            return groundBelow(level, walker, box, x, up, z);
        }
        return Double.NaN;
    }

    /**
     * The vanilla collision query on the whole box, a hair smaller so touching faces do not count. A thing on water
     * that the animal breaks does not count either.
     */
    private boolean boxClear(ServerLevel level, Entity walker, ClearanceBox box, double x, double feetY, double z) {
        double half = box.halfWidth();
        AABB aabb = new AABB(x - half + EPSILON, feetY + EPSILON, z - half + EPSILON,
                x + half - EPSILON, feetY + box.height() - EPSILON, z + half - EPSILON);
        return level.noCollision(walker, aabb) || (walker instanceof Dinosaur dinosaur
                && BlockReads.hitsOnlyCovers(level, walker, aabb, ThinCover.readAsAir(dinosaur),
                        state -> false));
    }

    /**
     * Returns whether a box is free for a body:
     * {@link BlockReads#isFree(CollisionGetter, Entity, AABB, Predicate)}.
     */
    public static boolean isFree(CollisionGetter level, @Nullable Entity walker, AABB box,
                                 Predicate<BlockState> readAsAir) {
        return BlockReads.isFree(level, walker, box, readAsAir);
    }

    /**
     * Returns whether a box is free for a body that opens some blocks:
     * {@link BlockReads#isFree(CollisionGetter, Entity, AABB, Predicate, Predicate)}.
     */
    public static boolean isFree(CollisionGetter level, @Nullable Entity walker, AABB box,
                                 Predicate<BlockState> readAsAir, Predicate<BlockState> opened) {
        return BlockReads.isFree(level, walker, box, readAsAir, opened);
    }

    /**
     * Returns whether a block lies on water and counts as air there:
     * {@link BlockReads#isBrokenCover}.
     */
    public static boolean isBrokenCover(BlockGetter level, BlockPos pos, Predicate<BlockState> readAsAir) {
        return BlockReads.isBrokenCover(level, pos, readAsAir);
    }

    /** A hazard in the feet layer (water has no collision shape, so the fit test does not see it). */
    private boolean feetHazard(ServerLevel level, ClearanceBox box, double x, double feetY, double z) {
        double half = box.halfWidth();
        int y = Mth.floor(feetY + EPSILON);
        for (int bx = Mth.floor(x - half + EPSILON); bx <= Mth.floor(x + half - EPSILON); bx++) {
            for (int bz = Mth.floor(z - half + EPSILON); bz <= Mth.floor(z + half - EPSILON); bz++) {
                if (BlockReads.isHazard(level.getBlockState(this.pos.set(bx, y, bz)))) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * The ground under the box within {@link #MAX_DROP} blocks below the feet: the highest ground top under its
     * columns, or NaN if any column meets a hazard first or the box centre is not over ground (fix P12c, the
     * centre column rule, {@link GroundSupport#standTop}). Every herd placement test goes through it
     * ({@link #standY}): steering masks, lane room ({@link #sideRoom}), graze spots and leader graze moves
     * ({@link #reachY}), journey targets and leg points ({@link #surfaceStandY}), side steps, tight ground and the
     * guard.
     */
    private double groundBelow(ServerLevel level, Entity walker, ClearanceBox box, double x, double feetY, double z) {
        this.scanLevel = level;
        this.scanContext = CollisionContext.of(walker);
        this.scanStart = Mth.floor(feetY - EPSILON);
        double top = GroundSupport.standTop(x, z, box.halfWidth(), this.columnScan);
        this.scanLevel = null;
        this.scanContext = null;
        return top;
    }

    /**
     * One column of {@link #groundBelow}: the top of the first collision shape from the row under the feet down
     * {@link #MAX_DROP} more rows, NaN if none, {@link GroundSupport#HAZARD} if a hazard comes first.
     */
    private double scanColumn(int bx, int bz) {
        for (int by = this.scanStart; by >= this.scanStart - MAX_DROP; by--) {
            BlockState state = this.scanLevel.getBlockState(this.pos.set(bx, by, bz));
            if (BlockReads.isHazard(state)) {
                return GroundSupport.HAZARD;
            }
            VoxelShape shape = state.getCollisionShape(this.scanLevel, this.pos, this.scanContext);
            if (!shape.isEmpty()) {
                return by + shape.max(Direction.Axis.Y);
            }
        }
        return Double.NaN;
    }

    /**
     * Where the feet rest at a path node: the highest {@link ClearanceBox#columnFeet} over the hitbox
     * columns (vanilla's footprint, floor(width + 1) square: half the hitbox width each side of the node
     * centre lands on exactly those columns), read from the node cell row and the row below, or the node
     * floor when every column is a hole (a cell vanilla only falls through). The clearance box's wider
     * columns are not used here: a block in an overhang column (a wall beside a velociraptor or a
     * triceratops) is not under the body and must not lift the feet; the fit test looks at it instead.
     * Reads through the path's region (no chunk loads).
     */
    double feetAt(BlockGetter region, PathProbe probe, double x, int nodeY, double z) {
        double half = probe.width / 2D;
        double feet = Double.NaN;
        for (int bx = Mth.floor(x - half + EPSILON); bx <= Mth.floor(x + half - EPSILON); bx++) {
            for (int bz = Mth.floor(z - half + EPSILON); bz <= Mth.floor(z + half - EPSILON); bz++) {
                double column = ClearanceBox.columnFeet(nodeY, shapeTop(region, probe, bx, nodeY, bz), shapeTop(region, probe, bx, nodeY - 1, bz));
                if (!Double.isNaN(column) && !(column <= feet)) {
                    feet = column;
                }
            }
        }
        return Double.isNaN(feet) ? nodeY : feet;
    }

    /** The top of the collision shape in one cell, 0 when it has none or the body breaks the block. */
    private double shapeTop(BlockGetter region, PathProbe probe, int bx, int by, int bz) {
        VoxelShape shape = region.getBlockState(this.pos.set(bx, by, bz)).getCollisionShape(region, this.pos, probe.context);
        return shape.isEmpty() || BlockReads.isBrokenCover(region, this.pos, probe.readAsAir)
                ? 0D : shape.max(Direction.Axis.Y);
    }

    /**
     * The path test's pre-filter: no collision shape in the box's columns, from the row under the feet up
     * to the box top, reaches above the feet, so the collision query could find no block and the box fits.
     * The row under the feet counts because a fence, wall or fence gate there is 1.5 high and reaches into
     * the box (the feet rule caps the feet at the node floor). It can only say "fits", never "does not",
     * and it does not look at entities (boats) or the world border; vanilla's typing ignores them too, and
     * the guard still sees them. Reads through the path's region (no chunk loads).
     */
    boolean boxCellsEmpty(BlockGetter region, PathProbe probe, double x, double feetY, double z) {
        ClearanceBox box = probe.box;
        double half = box.halfWidth();
        int top = Mth.floor(feetY + box.height() - EPSILON);
        for (int by = Mth.floor(feetY + EPSILON) - 1; by <= top; by++) {
            for (int bx = Mth.floor(x - half + EPSILON); bx <= Mth.floor(x + half - EPSILON); bx++) {
                for (int bz = Mth.floor(z - half + EPSILON); bz <= Mth.floor(z + half - EPSILON); bz++) {
                    double shapeTop = shapeTop(region, probe, bx, by, bz);
                    if (shapeTop > 0D && by + shapeTop > feetY + EPSILON) {
                        return false;
                    }
                }
            }
        }
        return true;
    }
}
