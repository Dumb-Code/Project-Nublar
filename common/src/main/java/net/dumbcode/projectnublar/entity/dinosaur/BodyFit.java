package net.dumbcode.projectnublar.entity.dinosaur;

import it.unimi.dsi.fastutil.longs.Long2ByteOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2DoubleOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import java.util.EnumMap;
import java.util.Map;
import java.util.function.Predicate;
import net.dumbcode.projectnublar.entity.dinosaur.ai.WaterSpots;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.CollisionGetter;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * The stand and fit tests of a body against the blocks, with a cache (spec "Fitting"). Every test
 * uses the movement box of the animal that asks, at its real size: the same box that the game moves
 * and that its paths are planned for (F2.2).
 *
 * <ul>
 *   <li><b>Fit</b>: the whole box at feet height, or raised by a step of {@link #STEP_HEIGHT},
 *       holds no block, no boat and no world border ({@link BlockReads#isFreeFor}). The blocks
 *       count as they are for this animal ({@link BlockFilter}): leaves that it walks through do
 *       not. One more exception: a thing on water that the animal breaks, such as a lily pad
 *       ({@link ThinCover}), counts as air.
 *   <li><b>Ground</b>: a collision shape within {@link #MAX_DROP} blocks under the column that
 *       holds the box centre (fix P12c, {@link GroundSupport#standTop}: under at least half the
 *       columns when the centre lies on a column boundary; before P12c any footprint column was
 *       enough, so a body 0.6 past a rim "stood"), with no hazard (fluid, fire, cactus, fences,
 *       walls, electric fences ...) under any column on the way down and none in the feet layer.
 *       The stand height is the highest ground top under the box. Water is a hazard, or ground for
 *       an animal that wades there: the caller says which ({@link Footing}).
 * </ul>
 *
 * Results are cached, keyed by {@link ProbeGrid#probeKey}; probe positions are rounded to 0.25
 * first ({@link ProbeGrid}), and each exact size of a body has keys of its own, so a cached answer
 * is exact. Stand results live {@link #STAND_CACHE_TICKS}: the ground does not change faster than
 * that, and a walking animal probes the same cells again a few ticks later (a per-tick cache would
 * miss on every probe). The fit results live one tick. One instance per animal ({@link #of}).
 * Server thread only. No test loads a chunk: land that is not loaded holds no block and is no
 * ground. The block tests that need no cache lie in {@link BlockReads}; the static methods here
 * pass on to them.
 *
 * <p>Public for the callers outside the package, {@code FenceAwareNodeEvaluator} above all: the
 * path node test ({@link #pathProbe}, {@link PathProbe}), so a path never leads an animal where its
 * body does not fit, and the rim rules of every dinosaur's paths ({@link #nodeSupport}, {@link
 * NodeSupport}).
 */
public final class BodyFit {

    /**
     * Largest drop of a calm animal, in blocks: the vanilla safe fall for mobs. The checks of a
     * walk and the landing of a jump use it for each animal, also for a hunter.
     */
    public static final int MAX_DROP = 3;

    /**
     * Largest drop that the path of an animal with an attack target goes down, in blocks. A wounded
     * animal gets less, by vanilla's rule ({@code Dinosaur.getMaxFallDistance}). A fall of 6 costs
     * 3 health points. A start value for the playtest.
     */
    public static final int MAX_HUNT_DROP = 6;

    /** The rise that each stand and fit test tries, in blocks. */
    static final double STEP_HEIGHT = 1.0D;

    /** Rounding of a floor height: two heights this close are equal. In blocks. */
    private static final double RISE_TOLERANCE = 0.001;

    static final double SIDE_ROOM_STEP = 0.5D;

    /**
     * Side room is measured up to this far: 3 lanes 4.2 apart in open ground (Gallimimus) need 4.2
     * on each side, a wider species more (plan review decision 9).
     */
    static final double MAX_SIDE_ROOM = 5.5D;

    /** A straight-line reach is sampled every this many blocks (spec: every block). */
    static final double REACH_STEP = 1.0D;

    /** Stand results are kept this many ticks; a block placed or broken is seen within a second. */
    static final int STAND_CACHE_TICKS = 20;

    /**
     * Rows a path node's rim rule reads per column (fix P12c, {@link NodeSupport}): the node cell
     * and the two rows under it. Ground one step ({@link #STEP_HEIGHT}) below the node floor is the
     * top of a full block in the second row down ({@link GroundSupport#columnGrounds}); nothing
     * lower can ground the node.
     */
    static final int NODE_GROUND_ROWS = 3;

    static final double EPSILON = 1.0E-7D;

    /**
     * {@link #standCaches} value for a key not cached (stand results are a height or NaN, never
     * this).
     */
    private static final double STAND_ABSENT = Double.NEGATIVE_INFINITY;

    /** {@link #fitCache} values: one lookup per probe, with 0 for a key not cached. */
    private static final byte FIT_ABSENT = 0;

    private static final byte FIT_NO = 1;
    private static final byte FIT_YES = 2;

    /** What water is for the question where an animal can stand. */
    enum Footing {
        /**
         * No water: for a place where the animal grazes or rests, because it does not lie down in
         * water.
         */
        DRY,
        /**
         * Water in which it wades is ground, by the test of the path search; water in which it
         * swims is not.
         */
        WADE,
        /** Water in which it swims is a way too. */
        SWIM
    }

    /** The stand results, for each answer to the question about the water. */
    private final Map<Footing, Long2DoubleOpenHashMap> standCaches = new EnumMap<>(Footing.class);

    private final Long2ByteOpenHashMap fitCache = new Long2ByteOpenHashMap();

    /**
     * The number of each exact size of a body in the keys of the two caches ({@link #bodyNumber}).
     */
    private final Long2IntOpenHashMap bodyNumbers = new Long2IntOpenHashMap();

    private final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
    private long fitTick = Long.MIN_VALUE;
    private long standTick = -STAND_CACHE_TICKS;

    /**
     * One column scan of {@link #groundBelow} ({@link #scanColumn}), made once so a probe allocates
     * no lambda.
     */
    private final GroundSupport.ColumnTop columnScan = this::scanColumn;

    /**
     * The level, the collision context, what the blocks are for the body, and the top row that
     * {@link #scanColumn} reads; set by {@link #groundBelow} for its scan only.
     */
    private @Nullable ServerLevel scanLevel;

    private CollisionContext scanContext = CollisionContext.empty();
    private BlockFilter scanFilter = BlockFilter.VANILLA;
    private Predicate<BlockState> scanCovers = state -> false;
    private int scanStart;

    /**
     * The question about the water of the test that runs, and whether it has met water that is no
     * hazard for it.
     */
    private Footing scanFooting = Footing.DRY;

    private boolean scanMetWater;

    /**
     * The collision context of the animal whose batch of tests runs ({@link #startBatch}); null
     * outside a batch.
     */
    private @Nullable CollisionContext batchContext;

    /** The move of the body that runs now takes no step up ({@link #beginMove}). */
    private boolean refusesStep;

    /**
     * How far the last move of the animal's own walk went over the ground, in blocks; 0 after a
     * move that something else gave it ({@link #isOwnWalk}).
     */
    private double lastWalkMove;

    BodyFit() {
        for (Footing footing : Footing.values()) {
            Long2DoubleOpenHashMap cache = new Long2DoubleOpenHashMap();
            cache.defaultReturnValue(STAND_ABSENT);
            this.standCaches.put(footing, cache);
        }
        this.fitCache.defaultReturnValue(FIT_ABSENT);
        this.bodyNumbers.defaultReturnValue(-1);
    }

    /**
     * The tests that an animal uses: its own ({@link HerdMoveControl#ownFit}). An animal that rides
     * has the move control of what it rides, and then it gets new ones.
     */
    static BodyFit of(Dinosaur animal) {
        return animal.getMoveControl() instanceof HerdMoveControl control
                ? control.ownFit()
                : new BodyFit();
    }

    /**
     * Begins a batch of tests of one animal that does not move meanwhile: they share one collision
     * context. Always end it ({@link #endBatch}): the context holds the animal, and these tests
     * outlive it.
     */
    void startBatch(Dinosaur walker) {
        this.batchContext = CollisionContext.of(walker);
    }

    void endBatch() {
        this.batchContext = null;
    }

    private CollisionContext contextOf(Dinosaur walker) {
        return this.batchContext == null ? CollisionContext.of(walker) : this.batchContext;
    }

    /** {@link #standY(ServerLevel, Dinosaur, double, double, double, Footing)} on dry land. */
    double standY(ServerLevel level, Dinosaur walker, double x, double feetY, double z) {
        return standY(level, walker, x, feetY, z, Footing.DRY);
    }

    /**
     * The feet height at which the walker's box stands with its bottom centre at (x, z), starting
     * from {@code feetY} (stepping up at most {@link #STEP_HEIGHT}, down at most {@link
     * #MAX_DROP}), or NaN if it cannot stand there (no fit, no ground, or a hazard). Where it
     * swims, with {@link Footing#SWIM}, its feet stay at the height at which they are free. Cached
     * for {@link #STAND_CACHE_TICKS}.
     */
    double standY(
            ServerLevel level, Dinosaur walker, double x, double feetY, double z, Footing footing) {
        double qx = ProbeGrid.quantise(x);
        double qy = ProbeGrid.quantiseFeet(feetY);
        double qz = ProbeGrid.quantise(z);
        if (walker.isCharging()) {
            // Logs can be air for it, and for no other animal: its answers stay out of the cache.
            return standUncached(level, walker, qx, qy, qz, footing);
        }
        refresh(level);
        int body = bodyNumber(walker.getBbWidth(), walker.getBbHeight());
        long key = ProbeGrid.probeKey(qx, qy, qz, body);
        Long2DoubleOpenHashMap cache = this.standCaches.get(footing);
        double cached = cache.get(key);
        if (cached != STAND_ABSENT) {
            return cached;
        }
        double result = standUncached(level, walker, qx, qy, qz, footing);
        cache.put(key, result);
        return result;
    }

    boolean canStand(
            ServerLevel level, Dinosaur walker, double x, double feetY, double z, Footing footing) {
        return !Double.isNaN(standY(level, walker, x, feetY, z, footing));
    }

    /**
     * The number of a body in the keys of the caches: one for each exact width and height, so no
     * body gets the answer of one that is a little larger. The numbers live as long as the stand
     * results. An animal that uses up all numbers of the key ({@link ProbeGrid#MAX_BODIES}) before
     * that starts with an empty cache.
     */
    int bodyNumber(float width, float height) {
        long size = (long) Float.floatToIntBits(width) << 32 | Float.floatToIntBits(height);
        int known = this.bodyNumbers.get(size);
        if (known >= 0) {
            return known;
        }
        if (this.bodyNumbers.size() == ProbeGrid.MAX_BODIES) {
            clear();
        }
        int number = this.bodyNumbers.size();
        this.bodyNumbers.put(size, number);
        return number;
    }

    /**
     * The path node test for this animal's next path computation: {@code null} only for one that is
     * in no server level. Server thread only; paths are computed synchronously in the mob's tick.
     *
     * @param readAsAir the blocks that count as air when they lie on water ({@link
     *     ThinCover#readAsAir})
     */
    public static @Nullable PathProbe pathProbe(
            Dinosaur dinosaur, Predicate<BlockState> readAsAir) {
        return dinosaur.level() instanceof ServerLevel level
                ? new PathProbe(of(dinosaur), level, dinosaur, readAsAir)
                : null;
    }

    /**
     * The rim rules for this dinosaur's next path computation, or {@code null} for a body one
     * column wide ({@link BlockReads#cells}): it lies inside its column, so it has no rim to hang
     * over.
     */
    public static @Nullable NodeSupport nodeSupport(Dinosaur dinosaur) {
        int footprint = BlockReads.cells(dinosaur.getBbWidth());
        return footprint < 2 ? null : new NodeSupport(dinosaur, footprint);
    }

    /** Returns how many block columns a body covers on one axis: {@link BlockReads#cells}. */
    public static int cells(float width) {
        return BlockReads.cells(width);
    }

    /**
     * Returns whether a box stands on ground with its whole footprint: {@link
     * BlockReads#fullSupport}.
     */
    public static boolean fullSupport(BlockGetter level, AABB box) {
        return BlockReads.fullSupport(level, box);
    }

    /**
     * Returns whether a body in a box touches or stands on a block that paths avoid: {@link
     * BlockReads#touchesHazard}.
     */
    public static boolean touchesHazard(BlockGetter level, AABB box) {
        return BlockReads.touchesHazard(level, box);
    }

    /**
     * Returns whether a body that may stand in water touches a hazard: {@link
     * BlockReads#touchesHazardInWater}.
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

    /**
     * Collision only: does the walker's box fit at feet height or one step up? The path's test. The
     * answer at the rounded place is cached for this tick. Where that place has no room the real
     * place decides, so rounding never stops a body in a gap that it fits.
     */
    boolean fits(ServerLevel level, Dinosaur walker, double x, double feetY, double z) {
        double qx = ProbeGrid.quantise(x);
        double qy = ProbeGrid.quantiseFeet(feetY);
        double qz = ProbeGrid.quantise(z);
        if (fitsOnGrid(level, walker, qx, qy, qz)) {
            return true;
        }
        boolean isOnGrid = qx == x && qy == feetY && qz == z;
        return !isOnGrid && hasRoom(level, walker, x, feetY, z);
    }

    /** {@link #fits} at a place of the grid, with the cache. */
    private boolean fitsOnGrid(
            ServerLevel level, Dinosaur walker, double x, double feetY, double z) {
        if (walker.isCharging()) {
            // As in standY.
            return hasRoom(level, walker, x, feetY, z);
        }
        refresh(level);
        int body = bodyNumber(walker.getBbWidth(), walker.getBbHeight());
        long key = ProbeGrid.probeKey(x, feetY, z, body);
        byte cached = this.fitCache.get(key);
        if (cached != FIT_ABSENT) {
            return cached == FIT_YES;
        }
        boolean result = hasRoom(level, walker, x, feetY, z);
        this.fitCache.put(key, result ? FIT_YES : FIT_NO);
        return result;
    }

    private boolean hasRoom(ServerLevel level, Dinosaur walker, double x, double feetY, double z) {
        return isFreeAt(level, walker, x, feetY, z)
                || !Double.isNaN(steppedUp(level, walker, x, feetY, z));
    }

    /**
     * Walks a straight line from (fromX, fromY, fromZ) to (toX, toZ), standing every {@link
     * #REACH_STEP} blocks, each step starting from the height found at the previous one.
     *
     * @return the feet height at the destination, or NaN if any step cannot stand
     */
    double reachY(
            ServerLevel level,
            Dinosaur walker,
            double fromX,
            double fromY,
            double fromZ,
            double toX,
            double toZ) {
        double dx = toX - fromX;
        double dz = toZ - fromZ;
        int steps = Math.max(1, (int) Math.ceil(Math.sqrt(dx * dx + dz * dz) / REACH_STEP));
        double y = fromY;
        for (int i = 1; i <= steps; i++) {
            double t = i / (double) steps;
            y = standY(level, walker, fromX + dx * t, y, fromZ + dz * t);
            if (Double.isNaN(y)) {
                return Double.NaN;
            }
        }
        return y;
    }

    /**
     * How far the box can stand sideways from (x, z) along the unit direction (sideX, sideZ), in
     * steps of {@link #SIDE_ROOM_STEP}, at most {@link #MAX_SIDE_ROOM}. Water in which the animal
     * wades is room. The first step at or past {@code enough} ends the measure, so a caller that
     * needs to know "at least this much" does not probe the whole {@link #MAX_SIDE_ROOM} in open
     * ground. Returns at least {@code enough} when the room reaches it, the room found otherwise.
     */
    float sideRoom(
            ServerLevel level,
            Dinosaur walker,
            double x,
            double feetY,
            double z,
            double sideX,
            double sideZ,
            double enough) {
        double limit = Math.min(enough, MAX_SIDE_ROOM);
        for (double shift = SIDE_ROOM_STEP; ; shift += SIDE_ROOM_STEP) {
            if (!canStand(
                    level, walker, x + sideX * shift, feetY, z + sideZ * shift, Footing.WADE)) {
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
            clear();
            this.standTick = now;
        }
    }

    /** Forgets every answer, and with them the numbers of the bodies in their keys. */
    private void clear() {
        for (Long2DoubleOpenHashMap cache : this.standCaches.values()) {
            cache.clear();
        }
        this.fitCache.clear();
        this.bodyNumbers.clear();
    }

    private double standUncached(
            ServerLevel level, Dinosaur walker, double x, double feetY, double z, Footing footing) {
        double feet = feetWithRoom(level, walker, x, feetY, z);
        return Double.isNaN(feet) ? Double.NaN : groundAt(level, walker, x, feet, z, footing);
    }

    /**
     * The feet height at which the body has room at a place: its own, else that of a step up. NaN
     * for none, and where the step would lead onto a hopper or a fence.
     */
    private double feetWithRoom(
            ServerLevel level, Dinosaur walker, double x, double feetY, double z) {
        if (isFreeAt(level, walker, x, feetY, z)) {
            // The step up scans a part of the same columns, so it finds no ground that is missed.
            return feetY;
        }
        double up = steppedUp(level, walker, x, feetY, z);
        return Double.isNaN(up) || holdsStepStopper(level, walker, boxAt(walker, x, z, feetY, up))
                ? Double.NaN
                : up;
    }

    /** The ground under a box that is free at this feet height, or NaN for none or for a hazard. */
    private double groundAt(
            ServerLevel level, Dinosaur walker, double x, double feetY, double z, Footing footing) {
        this.scanFooting = footing;
        this.scanMetWater = false;
        if (feetHazard(level, walker, x, feetY, z)) {
            return Double.NaN;
        }
        double ground = groundBelow(level, walker, x, feetY, z);
        if (!this.scanMetWater) {
            return ground;
        }
        // In water the middle of the body decides how the animal moves, as in the path search. With
        // no ground in
        // reach it looks at the water right under the feet.
        double feet = Double.isNaN(ground) ? feetY - EPSILON : ground + EPSILON;
        if (!WaterNodes.wouldSwimAt(walker, BlockPos.containing(x, feet, z))) {
            return ground;
        }
        return footing == Footing.SWIM ? feetY : Double.NaN;
    }

    /**
     * Whether a block is a hazard for the test that runs. With {@link Footing#DRY} each fluid is
     * one. Else water is none, but what lies in it can be, such as a fence under water.
     */
    private boolean isHazard(BlockState state) {
        if (this.scanFooting == Footing.DRY || !WaterSpots.isWater(state)) {
            return BlockReads.isHazard(state);
        }
        this.scanMetWater = true;
        return state.hasProperty(BlockStateProperties.WATERLOGGED)
                && BlockReads.isHazard(state.setValue(BlockStateProperties.WATERLOGGED, false));
    }

    /**
     * The feet height to which the body steps at a place that is not free at its own height, or NaN
     * when it finds no room there: a whole step of {@link #STEP_HEIGHT}, and under a roof that is
     * too low for that, only as high as what lies at its feet. So a carpet under a low roof stops
     * no body that fits over it. The search for what lies there begins one step of the grid lower,
     * because the feet can be rounded up by that much.
     */
    private double steppedUp(ServerLevel level, Dinosaur walker, double x, double feetY, double z) {
        double up = feetY + STEP_HEIGHT;
        if (isFreeAt(level, walker, x, up, z)) {
            return up;
        }
        double top = highestIn(level, walker, boxAt(walker, x, z, feetY - ProbeGrid.QUANTUM, up));
        boolean isOtherHeight = top < up - EPSILON && Math.abs(top - feetY) > EPSILON;
        return isOtherHeight && isFreeAt(level, walker, x, top, z) ? top : Double.NaN;
    }

    /**
     * The walker's box at (x, z) between two heights, a hair smaller so touching faces do not
     * count.
     */
    static AABB boxAt(Dinosaur walker, double x, double z, double bottom, double top) {
        double half = walker.getBbWidth() / 2D;
        return new AABB(
                x - half + EPSILON,
                bottom + EPSILON,
                z - half + EPSILON,
                x + half - EPSILON,
                top - EPSILON,
                z + half - EPSILON);
    }

    /**
     * Whether the walker's box is free with its bottom centre exactly at (x, feetY, z), with no
     * cache: no block that stops this animal, no boat, no world border. A thing on water that it
     * breaks does not count.
     */
    boolean isFreeAt(ServerLevel level, Dinosaur walker, double x, double feetY, double z) {
        AABB box = boxAt(walker, x, z, feetY, feetY + walker.getBbHeight());
        return BlockReads.isFreeFor(
                level,
                walker,
                box,
                ThinCover.readAsAir(walker),
                walker.blockFilter(),
                contextOf(walker));
    }

    /** Whether a block is a door that stands open. */
    static boolean isOpenDoor(BlockState state) {
        return state.getBlock() instanceof DoorBlock && state.getValue(DoorBlock.OPEN);
    }

    /** The height of the highest block in a box that stops this animal, or NaN for none. */
    private double highestIn(ServerLevel level, Dinosaur walker, AABB box) {
        BlockFilter filter = walker.blockFilter();
        Predicate<BlockState> covers = ThinCover.readAsAir(walker);
        CollisionContext context = contextOf(walker);
        double highest = Double.NaN;
        for (int bx = Mth.floor(box.minX); bx <= Mth.floor(box.maxX); bx++) {
            for (int bz = Mth.floor(box.minZ); bz <= Mth.floor(box.maxZ); bz++) {
                if (!isColumnLoaded(level, bx, bz)) {
                    continue;
                }
                // From the row under the box: a shape can rise above its own cell, as a fence does.
                for (int by = Mth.floor(box.minY) - 1; by <= Mth.floor(box.maxY); by++) {
                    BlockState state = level.getBlockState(this.pos.set(bx, by, bz));
                    if (state.isAir()) {
                        continue;
                    }
                    VoxelShape shape = BlockReads.shape(level, this.pos, state, filter, context);
                    if (meets(shape, this.pos, box)
                            && !BlockReads.isBrokenCover(level, this.pos, covers)) {
                        double top = by + shape.max(Direction.Axis.Y);
                        highest = top <= highest ? highest : top;
                    }
                }
            }
        }
        return highest;
    }

    /**
     * Whether a step in a box could take the walker onto a block that stops a step (D387): a fence,
     * a wall, or another block that is no full one and is taller than 1 or has a gap in it ({@link
     * BlockReads#stopsStep}).
     *
     * <p>A block counts when the box meets it and it has a surface in the height of the box. So a
     * fence of 1.5 blocks does not count for an animal with a step of 1: no step leads onto it, and
     * the animal still steps onto a full block beside it.
     *
     * @param zone the box of the body over the way of its move, from the feet to the highest place
     *     of its step
     */
    boolean holdsStepStopper(ServerLevel level, Dinosaur walker, AABB zone) {
        return holdsStepStopper(level, walker.blockFilter(), zone);
    }

    /**
     * Returns whether a step in a box could take a body onto a block that stops a step (D387): the
     * one answer for the move that the game makes, for the places of {@link #standY} and for the
     * ways that {@code SweptBody} tests.
     *
     * @param level the blocks; it loads no chunk
     * @param filter what blocks are for the body
     * @param zone the box of the body over the way of its move, from the feet to the highest place
     *     of its step
     */
    public static boolean holdsStepStopper(CollisionGetter level, BlockFilter filter, AABB zone) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int feetRow = Mth.floor(zone.minY);
        for (int bx = Mth.floor(zone.minX); bx <= Mth.floor(zone.maxX); bx++) {
            for (int bz = Mth.floor(zone.minZ); bz <= Mth.floor(zone.maxZ); bz++) {
                if (!isColumnLoaded(level, bx, bz)) {
                    continue;
                }
                // A fence one row under the feet reaches half a block into the box.
                for (int by = feetRow - 1; by <= Mth.floor(zone.maxY); by++) {
                    BlockState state = level.getBlockState(pos.set(bx, by, bz));
                    if (state.isAir() || state.isCollisionShapeFullBlock(level, pos)) {
                        continue;
                    }
                    VoxelShape shape = BlockReads.shape(level, pos, state, filter);
                    if (meets(shape, pos, zone)
                            && hasSurfaceIn(shape, by, zone)
                            && (by < feetRow
                                    ? isOpenFence(level, pos, filter)
                                    : BlockReads.stopsStep(level, pos, filter))) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    /**
     * Settles, before the game moves the body, whether this move may step up (D387). Vanilla's step
     * takes a body onto each top that its step height reaches, so a Brachiosaurus would walk over a
     * fence, and a small animal onto one that stands a block lower. The path search plans no such
     * step ({@code FenceAwareNodeEvaluator.canStepTo}), and here the same rule holds for the body:
     * where the way of the move meets such a block ({@link #holdsStepStopper}), the step height of
     * this move is 0. The body then slides along the block as along a high wall, so the rule never
     * holds an animal that only passes it.
     *
     * <p>Only the animal's own walk has the rule ({@link #isOwnWalk}).
     *
     * @param walker the animal whose tests these are, on the server
     * @param mayBeWalk whether the walk can have given the body this move: it is no push by a
     *     piston, no jump, no other move operation and no swim step
     * @param motion the motion of the move
     * @return the answer for the move inside which this one runs, for {@link #endMove}
     */
    boolean beginMove(Dinosaur walker, boolean mayBeWalk, Vec3 motion) {
        boolean refusedBefore = this.refusesStep;
        // The test reads the step height, so the old answer must be gone first.
        this.refusesStep = false;
        this.refusesStep =
                mayBeWalk && walksItself(walker, motion) && meetsStepStopper(walker, motion);
        return refusedBefore;
    }

    /** Ends a move of the body, also one that failed: {@link #beginMove} gave the answer before. */
    void endMove(boolean refusedBefore) {
        this.refusesStep = refusedBefore;
    }

    /** Whether the move of the body that runs now takes no step up. */
    boolean refusesStep() {
        return this.refusesStep;
    }

    /**
     * Whether this move is one of the animal's own walk ({@link #isOwnWalk}), and notes its way.
     */
    private boolean walksItself(Dinosaur walker, Vec3 motion) {
        double blocks = motion.horizontalDistance();
        boolean isWalk = isOwnWalk(walker.zza > 0F, blocks, this.lastWalkMove);
        this.lastWalkMove = isWalk ? blocks : 0;
        return isWalk;
    }

    /**
     * Whether the animal moves itself: it has forward input, or it still glides after its last
     * step. A glide only gets slower. A body that gets faster with no input of its own is pushed or
     * pulled, by a boat, another animal or a lead, and steps up as before.
     *
     * @param hasInput whether the animal has forward input in this tick
     * @param blocks how far this move goes over the ground, in blocks
     * @param lastBlocks how far the last move of its own walk went; 0 for none
     */
    static boolean isOwnWalk(boolean hasInput, double blocks, double lastBlocks) {
        return hasInput || blocks < lastBlocks;
    }

    /** Whether a step in this move could take the body onto a block that stops a step. */
    private boolean meetsStepStopper(Dinosaur walker, Vec3 motion) {
        double feetY = walker.getY();
        AABB zone =
                boxAt(walker, walker.getX(), walker.getZ(), feetY, feetY + walker.maxUpStep())
                        .expandTowards(motion.x, 0, motion.z);
        return holdsStepStopper((ServerLevel) walker.level(), walker, zone);
    }

    /**
     * Whether a part of a block in this row begins or ends in the height of a box. Vanilla's step
     * tries exactly these heights.
     */
    private static boolean hasSurfaceIn(VoxelShape shape, int row, AABB box) {
        // The box is a hair smaller than the body on each side.
        double highest = box.maxY + 2 * EPSILON;
        for (double height : shape.getCoords(Direction.Axis.Y)) {
            if (row + height > box.minY && row + height <= highest) {
                return true;
            }
        }
        return false;
    }

    /**
     * Whether a block one row under the feet is a fence with no full block on it. Such a block
     * hides the fence, and the step goes onto that block. Leaves that the walker goes through hide
     * nothing.
     */
    private static boolean isOpenFence(BlockGetter level, BlockPos pos, BlockFilter filter) {
        BlockPos above = pos.above();
        return BlockReads.isFenceLike(level, pos)
                && !BlockReads.isFullBlock(level, above, level.getBlockState(above), filter);
    }

    /** Whether the shape of the block at a place reaches into a box. */
    static boolean meets(VoxelShape shape, BlockPos pos, AABB box) {
        if (shape.isEmpty()) {
            return false;
        }
        return shape == Shapes.block()
                ? box.intersects(
                        pos.getX(),
                        pos.getY(),
                        pos.getZ(),
                        pos.getX() + 1D,
                        pos.getY() + 1D,
                        pos.getZ() + 1D)
                : Shapes.joinIsNotEmpty(shape.move(pos), Shapes.create(box), BooleanOp.AND);
    }

    /**
     * Whether a block column can be read without loading its chunk: the question of vanilla's own
     * collision test.
     */
    static boolean isColumnLoaded(CollisionGetter level, int bx, int bz) {
        return level.getChunkForCollisions(
                        SectionPos.blockToSectionCoord(bx), SectionPos.blockToSectionCoord(bz))
                != null;
    }

    /**
     * Returns whether a box is free for a body: {@link BlockReads#isFree(CollisionGetter, Entity,
     * AABB, Predicate)}.
     */
    public static boolean isFree(
            CollisionGetter level,
            @Nullable Entity walker,
            AABB box,
            Predicate<BlockState> readAsAir) {
        return BlockReads.isFree(level, walker, box, readAsAir);
    }

    /**
     * Returns whether a box is free for a body that opens some blocks: {@link
     * BlockReads#isFree(CollisionGetter, Entity, AABB, Predicate, Predicate)}.
     */
    public static boolean isFree(
            CollisionGetter level,
            @Nullable Entity walker,
            AABB box,
            Predicate<BlockState> readAsAir,
            Predicate<BlockState> opened) {
        return BlockReads.isFree(level, walker, box, readAsAir, opened);
    }

    /**
     * Returns whether a block lies on water and counts as air there: {@link
     * BlockReads#isBrokenCover}.
     */
    public static boolean isBrokenCover(
            BlockGetter level, BlockPos pos, Predicate<BlockState> readAsAir) {
        return BlockReads.isBrokenCover(level, pos, readAsAir);
    }

    /**
     * A hazard in the feet layer (a fluid has no collision shape, so the fit test does not see it).
     */
    private boolean feetHazard(
            ServerLevel level, Dinosaur walker, double x, double feetY, double z) {
        double half = walker.getBbWidth() / 2D;
        int y = Mth.floor(feetY + EPSILON);
        int lastX = Mth.floor(x + half - EPSILON);
        int lastZ = Mth.floor(z + half - EPSILON);
        for (int bx = Mth.floor(x - half + EPSILON); bx <= lastX; bx++) {
            for (int bz = Mth.floor(z - half + EPSILON); bz <= lastZ; bz++) {
                if (isColumnLoaded(level, bx, bz)
                        && isHazard(level.getBlockState(this.pos.set(bx, y, bz)))) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * The ground under the box within {@link #MAX_DROP} blocks below the feet: the highest ground
     * top under its columns, or NaN if any column meets a hazard first or the box centre is not
     * over ground (fix P12c, the centre column rule, {@link GroundSupport#standTop}). Every stand
     * test goes through it ({@link #standY}).
     */
    private double groundBelow(
            ServerLevel level, Dinosaur walker, double x, double feetY, double z) {
        this.scanLevel = level;
        this.scanContext = contextOf(walker);
        this.scanFilter = walker.blockFilter();
        this.scanCovers = ThinCover.readAsAir(walker);
        this.scanStart = Mth.floor(feetY - EPSILON);
        double top = GroundSupport.standTop(x, z, walker.getBbWidth() / 2D, this.columnScan);
        this.scanLevel = null;
        this.scanContext = CollisionContext.empty();
        return top;
    }

    /**
     * One column of {@link #groundBelow}: the top of the first collision shape from the row under
     * the feet down {@link #MAX_DROP} more rows, NaN if none or if the column is not loaded, {@link
     * GroundSupport#HAZARD} if a hazard comes first. A lily pad that the body breaks is no ground:
     * the water under it is what the animal comes to.
     */
    private double scanColumn(int bx, int bz) {
        if (!isColumnLoaded(this.scanLevel, bx, bz)) {
            return Double.NaN;
        }
        for (int by = this.scanStart; by >= this.scanStart - MAX_DROP; by--) {
            BlockState state = this.scanLevel.getBlockState(this.pos.set(bx, by, bz));
            if (isHazard(state)) {
                return GroundSupport.HAZARD;
            }
            double top =
                    BlockReads.groundTop(
                            this.scanLevel, this.pos, state, this.scanFilter, this.scanContext);
            if (!Double.isNaN(top)
                    && !BlockReads.isBrokenCover(this.scanLevel, this.pos, this.scanCovers)) {
                return top;
            }
        }
        return Double.NaN;
    }

    /**
     * Where the feet rest at a path node: the highest {@link ProbeGrid#columnFeet} over the columns
     * of the box ({@link BlockReads#cells} square: half the box width each side of the node centre
     * lands on exactly those columns), read from the node cell row and the row below, or the node
     * floor when every column is a hole (a cell vanilla only falls through). Only what lies under
     * the box lifts the feet ({@link #topUnder}): not a ladder on the wall beside it, and not the
     * panel of an open door. Reads through the path's region (no chunk loads).
     */
    double feetAt(BlockGetter region, PathProbe probe, double x, int nodeY, double z) {
        double half = probe.width / 2D;
        int lastX = Mth.floor(x + half - EPSILON);
        int lastZ = Mth.floor(z + half - EPSILON);
        double feet = Double.NaN;
        for (int bx = Mth.floor(x - half + EPSILON); bx <= lastX; bx++) {
            for (int bz = Mth.floor(z - half + EPSILON); bz <= lastZ; bz++) {
                double cellTop = topUnder(region, probe, x, z, bx, nodeY, bz);
                double belowTop = topUnder(region, probe, x, z, bx, nodeY - 1, bz);
                double column = ProbeGrid.columnFeet(nodeY, cellTop, belowTop);
                if (!Double.isNaN(column) && !(column <= feet)) {
                    feet = column;
                }
            }
        }
        return Double.isNaN(feet) ? nodeY : feet;
    }

    /**
     * The top of those parts of the collision shape in one cell that lie under a box with its
     * middle at (x, z), 0 when there are none. An open door has none.
     */
    private double topUnder(
            BlockGetter region, PathProbe probe, double x, double z, int bx, int by, int bz) {
        double top = shapeTop(region, probe, bx, by, bz);
        if (top == 0D) {
            return 0D;
        }
        BlockState state = region.getBlockState(this.pos.set(bx, by, bz));
        if (isOpenDoor(state)) {
            return 0D;
        }
        VoxelShape shape = BlockReads.shape(region, this.pos, state, probe.filter, probe.context);
        if (shape == Shapes.block()) {
            return top;
        }
        double reach = probe.width / 2D - EPSILON;
        double under = 0D;
        for (AABB part : shape.toAabbs()) {
            if (bx + part.maxX > x - reach
                    && bx + part.minX < x + reach
                    && bz + part.maxZ > z - reach
                    && bz + part.minZ < z + reach) {
                under = Math.max(under, part.maxY);
            }
        }
        return under;
    }

    /**
     * The top of the collision shape in one cell, 0 when it has none or the body breaks the block
     * or passes it.
     */
    private double shapeTop(BlockGetter region, PathProbe probe, int bx, int by, int bz) {
        BlockState state = region.getBlockState(this.pos.set(bx, by, bz));
        if (state.isAir()) {
            return 0D;
        }
        VoxelShape shape = BlockReads.shape(region, this.pos, state, probe.filter, probe.context);
        return shape.isEmpty() || BlockReads.isBrokenCover(region, this.pos, probe.readAsAir)
                ? 0D
                : shape.max(Direction.Axis.Y);
    }

    /**
     * The path test's pre-filter: no collision shape in the box's columns, from the row under the
     * feet up to the box top, reaches above the feet, so the collision query could find no block
     * and the box fits. The row under the feet counts because a fence, wall or fence gate there is
     * 1.5 high and reaches into the box (the feet rule caps the feet at the node floor). It can
     * only say "fits", never "does not", and it does not look at entities (boats) or the world
     * border; vanilla's typing ignores them too. Reads through the path's region (no chunk loads).
     */
    boolean boxCellsEmpty(BlockGetter region, PathProbe probe, double x, double feetY, double z) {
        double half = probe.width / 2D;
        int top = Mth.floor(feetY + probe.height - EPSILON);
        for (int by = Mth.floor(feetY + EPSILON) - 1; by <= top; by++) {
            for (int bx = Mth.floor(x - half + EPSILON);
                    bx <= Mth.floor(x + half - EPSILON);
                    bx++) {
                for (int bz = Mth.floor(z - half + EPSILON);
                        bz <= Mth.floor(z + half - EPSILON);
                        bz++) {
                    double shapeTop = shapeTop(region, probe, bx, by, bz);
                    if (shapeTop > 0D && by + shapeTop > feetY + EPSILON) {
                        return false;
                    }
                }
            }
        }
        return true;
    }

    /**
     * Returns whether a body can step up a rise.
     *
     * @param rise the height of the new floor above the old one, in blocks; a drop is negative
     * @param step the step height of the body, in blocks
     */
    public static boolean canStep(double rise, double step) {
        return rise <= step + RISE_TOLERANCE;
    }
}
