package net.dumbcode.projectnublar.entity.dinosaur;

import it.unimi.dsi.fastutil.longs.Long2ByteOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2DoubleOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import java.util.List;
import java.util.function.Predicate;
import net.dumbcode.projectnublar.api.dinosaur.BodyProfile;
import net.dumbcode.projectnublar.api.dinosaur.WaterMotion;
import net.dumbcode.projectnublar.api.dinosaur.WaterMotion.Column;
import net.dumbcode.projectnublar.api.dinosaur.WaterMotion.Mode;
import net.dumbcode.projectnublar.api.dinosaur.WaterMotion.Surface;
import net.dumbcode.projectnublar.entity.dinosaur.ai.WaterSpots;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.BlockReads;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ColumnPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.BlockCollisions;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.CollisionGetter;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.pathfinder.PathfindingContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * The water in the path search of an animal (F2.1, BD-15 and BD-34): which water it wades in, and
 * where it can swim. The search asks for a <b>node</b>, the lowest corner of the block columns
 * under the body. A swim node lies in the highest cell of the water.
 *
 * <ul>
 *   <li>Water in which the animal wades is ground for it, so its cells read as air.
 *   <li>A swim node needs water over the whole footprint, room for the body at its waterline, no
 *       fluid at the part above the water, and a free way from the node before.
 *   <li>Where the water is not that deep, the body swims with its feet on the highest ground under
 *       it (D1099), and it goes up onto such ground by a step.
 *   <li>An electric fence closes a swim node as it closes a place on land, also in the first row
 *       over the water: a low body would swim right under the wire.
 *   <li>A cover that the animal breaks, such as a lily pad, reads as air ({@link ThinCover}).
 *   <li>Leaves that the animal goes through read as air ({@link BlockFilter}), and with water in
 *       them as water.
 * </ul>
 *
 * <p>One object serves all searches of an animal. It reads the water of each block column once in a
 * search: {@link #begin} starts one and {@link #clear} ends it. The server thread only.
 */
public final class WaterNodes {
    /** What {@link #surfaceRow} gives for a cell with no water. */
    public static final int NO_ROW = Integer.MIN_VALUE;

    /** Two boxes that only touch do not overlap. In blocks. */
    private static final double TOUCH = 1.0E-7;

    private static final Predicate<BlockState> NEVER = state -> false;

    /** The body cannot swim at the node. */
    private static final byte NO_ROOM = 1;

    /** The body has room between the blocks that are near it. */
    private static final byte ROOM = 2;

    /** No block is near the body. */
    private static final byte EMPTY_ROOM = 3;

    /** Half the thickness of the line on which {@link #isFenceBefore} looks. In blocks. */
    private static final double LINE = 0.01;

    /**
     * The types of the blocks that a search asked for. It asks for most of them many times: the
     * type of one place on the ground needs the 24 blocks beside it. The table of a long search
     * takes up to 200 KB, so the searches of a thread share one map, as vanilla's {@code Block}
     * does with its cache. Only one search runs at a time, and it empties the map first ({@link
     * #view}).
     */
    private static final ThreadLocal<Long2ObjectOpenHashMap<PathType>> TYPES =
            ThreadLocal.withInitial(Long2ObjectOpenHashMap::new);

    private final Long2ObjectOpenHashMap<Column> columns = new Long2ObjectOpenHashMap<>();

    /** The room of the body at each swim node; 0 for one that nobody asked for yet. */
    private final Long2ByteOpenHashMap swimRooms = new Long2ByteOpenHashMap();

    /** The answers of {@link #swimFeet} by node; NaN for one that nobody asked for yet. */
    private final Long2DoubleOpenHashMap feetHeights = new Long2DoubleOpenHashMap();

    private final BlockPos.MutableBlockPos cell = new BlockPos.MutableBlockPos();

    /** Whether a block is a post or a wire of an electric fence. */
    private final Predicate<BlockState> isFence;

    private @Nullable CollisionGetter level;
    private @Nullable Entity swimmer;
    private @Nullable Body body;
    private Predicate<BlockState> readAsAir = NEVER;
    private BlockFilter filter = BlockFilter.VANILLA;

    /**
     * What the shape of a block can depend on. Without it the game gives the shape from its cache,
     * and there a wire has none, because its shape comes from its block entity.
     */
    private CollisionContext shapes = CollisionContext.empty();

    private boolean opensFences;
    private boolean isSwimWaterClosed;
    private boolean hasWater;

    /**
     * The numbers of a body in water.
     *
     * @param columns the block columns under the body on each axis, as the path search counts them
     * @param width the width of the movement box, in blocks
     * @param boxHeight the height of the body box, in blocks: a swimmer needs room for its neck
     * @param heightBlocks the height of the animal, in blocks
     * @param waterline the part of that height that is under water while it swims
     * @param entryDepth the depth above which it swims, in blocks
     * @param step the highest rise that it steps, in blocks
     */
    record Body(
            int columns,
            double width,
            double boxHeight,
            double heightBlocks,
            double waterline,
            double entryDepth,
            double step) {
        /**
         * The body of an animal now, with a herd or alone: as wide as its movement box, and as high
         * as its body box, because its neck needs room over the water too.
         */
        static Body of(Dinosaur animal) {
            BodyProfile profile = BodyMass.profile(animal);
            double height = heightOf(animal);
            return new Body(
                    Mth.floor(animal.getBbWidth() + 1.0F),
                    animal.getBbWidth(),
                    animal.bodyBox().height(),
                    height,
                    profile.waterline(),
                    WaterMotion.swimEntryDepth(profile.wadeShare(), height),
                    animal.maxUpStep());
        }

        /** How deep the feet are when it floats, in blocks. */
        double floatDepth() {
            return this.waterline * this.heightBlocks;
        }

        /** How deep the search looks for ground: for the mode, and for the feet of a swimmer. */
        double scanDepth() {
            return Math.max(this.entryDepth, this.floatDepth());
        }

        /** The height in use; an animal with no size yet has the height of its body box. */
        private static double heightOf(Dinosaur animal) {
            double height = BodyMass.heightBlocks(animal);
            return Double.isNaN(height) ? animal.bodyBox().height() : height;
        }
    }

    /**
     * Makes the water of the searches of one animal.
     *
     * @param isFence whether a block is a post or a wire of an electric fence
     */
    public WaterNodes(Predicate<BlockState> isFence) {
        this.isFence = isFence;
        this.feetHeights.defaultReturnValue(Double.NaN);
    }

    // An animal, without a search.

    /**
     * Returns the row of the swim node in which an animal swims now: the highest cell of its water.
     *
     * @return the height of that cell; NaN for an animal that does not swim
     */
    public static double swimRow(Dinosaur animal) {
        return animal.waterMode() == Mode.SWIM ? animal.waterColumn().waterTopY() - 1 : Double.NaN;
    }

    /** Returns whether an animal would swim at a place, however it moves now. Loads no chunk. */
    public static boolean wouldSwimAt(Dinosaur animal, BlockPos pos) {
        Body body = Body.of(animal);
        Column column =
                WaterProbe.probe(
                        animal.level(),
                        pos,
                        body.entryDepth(),
                        body.heightBlocks(),
                        ThinCover.readAsAir(animal),
                        animal.blockFilter());
        return WaterMotion.classify(column, body.entryDepth()) == Mode.SWIM;
    }

    // One search.

    /**
     * Starts a search for an animal.
     *
     * @param level the blocks of the search
     * @param animal the animal
     * @param readAsAir the blocks that count as air when they lie on water
     * @param opensFences whether an electric fence counts as air
     * @param mayNotSwim whether the way leads through no water in which the animal swims. One that
     *     swims already still finds its way out
     */
    public void begin(
            CollisionGetter level,
            Dinosaur animal,
            Predicate<BlockState> readAsAir,
            boolean opensFences,
            boolean mayNotSwim) {
        this.begin(
                level,
                animal,
                Body.of(animal),
                readAsAir,
                animal.blockFilter(),
                PathCosts.closesSwimWater(mayNotSwim || animal.isWaterTired(), animal.waterMode()),
                opensFences);
    }

    void begin(
            CollisionGetter level,
            @Nullable Entity swimmer,
            Body body,
            Predicate<BlockState> readAsAir,
            boolean isSwimWaterClosed,
            boolean opensFences) {
        this.begin(
                level,
                swimmer,
                body,
                readAsAir,
                BlockFilter.VANILLA,
                isSwimWaterClosed,
                opensFences);
    }

    void begin(
            CollisionGetter level,
            @Nullable Entity swimmer,
            Body body,
            Predicate<BlockState> readAsAir,
            BlockFilter filter,
            boolean isSwimWaterClosed,
            boolean opensFences) {
        this.clear();
        this.level = level;
        this.swimmer = swimmer;
        this.body = body;
        this.readAsAir = readAsAir;
        this.filter = filter;
        this.isSwimWaterClosed = isSwimWaterClosed;
        this.opensFences = opensFences;
        this.shapes = swimmer == null ? CollisionContext.empty() : CollisionContext.of(swimmer);
    }

    /** Ends the search: forgets its blocks and its animal. */
    public void clear() {
        this.columns.clear();
        this.swimRooms.clear();
        this.feetHeights.clear();
        this.level = null;
        this.swimmer = null;
        this.body = null;
        this.filter = BlockFilter.VANILLA;
        this.shapes = CollisionContext.empty();
        this.hasWater = false;
    }

    /**
     * Returns vanilla's view of the blocks of this search, with the water as this animal meets it
     * ({@link #typeOf}). So vanilla's own rules find the ground below water in which it wades, and
     * a shore beside such water is plain ground. A cover that the animal breaks stops no body there
     * ({@link WithoutCovers}).
     *
     * @param mob the animal
     */
    public PathfindingContext view(CollisionGetter level, Mob mob) {
        Long2ObjectOpenHashMap<PathType> types = TYPES.get();
        types.clear();
        CollisionGetter withoutCovers = new WithoutCovers(level, this.readAsAir, this.filter);
        return new PathfindingContext(level, mob) {
            /** Covers lie on water, so a search that met none reads its blocks directly. */
            @Override
            public CollisionGetter level() {
                return WaterNodes.this.hasWater ? withoutCovers : super.level();
            }

            @Override
            public PathType getPathTypeFromState(int x, int y, int z) {
                long place = BlockPos.asLong(x, y, z);
                PathType type = types.get(place);
                if (type == null) {
                    type = typeOf(x, y, z, super.getPathTypeFromState(x, y, z));
                    types.put(place, type);
                }
                return type;
            }
        };
    }

    /**
     * The blocks of a search, in which the covers that the animal breaks stop no body. Vanilla
     * itself tests the room over the place that a body leaves by a step up, but only for one that
     * is narrower than a block ({@code WalkNodeEvaluator.tryJumpOn}). In a pond full of lily pads
     * the pad over that body would close each bank to it.
     *
     * @param level the blocks
     * @param readAsAir the blocks that count as air when they lie on water
     * @param filter what blocks are for the animal
     */
    private record WithoutCovers(
            CollisionGetter level, Predicate<BlockState> readAsAir, BlockFilter filter)
            implements CollisionGetter {
        @Override
        public boolean noCollision(@Nullable Entity entity, AABB box) {
            return BlockReads.isFreeFor(this.level, entity, box, this.readAsAir, this.filter);
        }

        @Override
        public WorldBorder getWorldBorder() {
            return this.level.getWorldBorder();
        }

        @Override
        public @Nullable BlockGetter getChunkForCollisions(int chunkX, int chunkZ) {
            return this.level.getChunkForCollisions(chunkX, chunkZ);
        }

        @Override
        public List<VoxelShape> getEntityCollisions(@Nullable Entity source, AABB testArea) {
            return this.level.getEntityCollisions(source, testArea);
        }

        @Override
        public @Nullable BlockEntity getBlockEntity(BlockPos pos) {
            return this.level.getBlockEntity(pos);
        }

        @Override
        public BlockState getBlockState(BlockPos pos) {
            return this.level.getBlockState(pos);
        }

        @Override
        public FluidState getFluidState(BlockPos pos) {
            return this.level.getFluidState(pos);
        }

        @Override
        public int getHeight() {
            return this.level.getHeight();
        }

        @Override
        public int getMinY() {
            return this.level.getMinY();
        }
    }

    /** Returns whether this search met water that an animal can be in. */
    public boolean hasWater() {
        return this.hasWater;
    }

    /** Returns whether the animal goes into no water in which it would swim. */
    public boolean isSwimWaterClosed() {
        return this.isSwimWaterClosed;
    }

    /**
     * Returns the type of one block for this animal: {@code OPEN} for water in which it wades, for
     * a cover that it breaks and for a block that it goes through, {@code WATER} for water in which
     * it swims, else vanilla's. So a canopy is no floor, and leaves with water in them are water.
     *
     * @param vanilla vanilla's type of the block's state
     */
    PathType typeOf(int x, int y, int z, PathType vanilla) {
        if (vanilla == PathType.OPEN) {
            return vanilla;
        }
        if (vanilla == PathType.WATER) {
            return this.typeOfWater(x, y, z);
        }
        BlockState state = this.level.getBlockState(this.cell.set(x, y, z));
        if (this.filter.readsAsAir(state)) {
            return WaterSpots.isWater(state) ? this.typeOfWater(x, y, z) : PathType.OPEN;
        }
        return BlockReads.isBrokenCover(this.level, this.cell, state, this.readAsAir)
                ? PathType.OPEN
                : vanilla;
    }

    private PathType typeOfWater(int x, int y, int z) {
        this.hasWater = true;
        return this.modeAt(x, y, z) == Mode.WADE ? PathType.OPEN : PathType.WATER;
    }

    /** Returns whether a block lies on water and breaks under the animal, such as a lily pad. */
    public boolean isBrokenCover(BlockPos pos) {
        return this.level != null && BlockReads.isBrokenCover(this.level, pos, this.readAsAir);
    }

    /** Returns whether a cell holds water. */
    public boolean isWater(int x, int y, int z) {
        boolean isWater = WaterSpots.isWater(this.level.getBlockState(this.cell.set(x, y, z)));
        this.hasWater |= isWater;
        return isWater;
    }

    /**
     * Returns whether a body at a node is in water, wading or swimming: whether the cell under the
     * middle of the body holds water. A search that met no water reads no block here.
     */
    public boolean isWet(int x, int y, int z) {
        int middle = this.middle();
        return this.hasWater && this.isWater(x + middle, y, z + middle);
    }

    /** Returns the highest cell of the water at a node, or {@link #NO_ROW} for a dry one. */
    public int surfaceRow(int x, int y, int z) {
        int middle = this.middle();
        return this.isWet(x, y, z) ? this.topRow(x + middle, y, z + middle) : NO_ROW;
    }

    /** Returns the highest cell that the probe saw of the water that a cell of water belongs to. */
    public int topRow(int x, int y, int z) {
        return Mth.floor(this.columnAt(x, y, z).waterTopY()) - 1;
    }

    /**
     * Returns whether a cell holds water in which the animal would swim. False without a search.
     */
    public boolean isSwimWater(int x, int y, int z) {
        return this.level != null && this.isWater(x, y, z) && this.modeAt(x, y, z) == Mode.SWIM;
    }

    /** How the animal moves through a cell of water. */
    private Mode modeAt(int x, int y, int z) {
        return WaterMotion.classify(this.columnAt(x, y, z), this.body.entryDepth());
    }

    /** The water that a cell of water belongs to. A column can hold more than one: a cave pond. */
    private Column columnAt(int x, int y, int z) {
        long key = ColumnPos.asLong(x, z);
        Column known = this.columns.get(key);
        if (known != null && holds(known, y)) {
            return known;
        }
        Column read =
                WaterProbe.probe(
                        this.level,
                        this.cell.set(x, y, z),
                        this.body.scanDepth(),
                        this.body.heightBlocks(),
                        this.readAsAir,
                        this.filter);
        this.columns.put(key, read);
        return read;
    }

    /**
     * Whether a cell lies in the part of its water that the probe saw. The highest cell of a scan
     * that ended in water does not: the probe did not see what is over it.
     */
    private static boolean holds(Column column, int y) {
        boolean isTopSeen = column.surface() != Surface.SUBMERGED;
        double highest = isTopSeen ? column.waterTopY() : column.waterTopY() - 1;
        return y + 1 <= highest && y + 1 > surfaceOf(column) - column.depth();
    }

    /** The height of the surface, or of the highest water that the probe saw; NaN for no water. */
    private static double surfaceOf(Column column) {
        return Double.isNaN(column.surfaceY()) ? column.waterTopY() : column.surfaceY();
    }

    /**
     * Returns whether a body that wades at a node touches something that lies on the water. A body
     * that stands on it does not touch it: then the node is above the water.
     */
    public boolean isUnderRoof(int x, int y, int z) {
        for (int dx = 0; dx < this.body.columns(); dx++) {
            for (int dz = 0; dz < this.body.columns(); dz++) {
                if (this.isWater(x + dx, y, z + dz)) {
                    Column column = this.columnAt(x + dx, y, z + dz);
                    if (column.surface() == Surface.ROOFED
                            && column.roofY() < y + this.body.boxHeight()) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    // Swim nodes.

    /**
     * Returns whether a node is a place where the animal can swim (row B54b): water with its
     * surface in this row over the whole footprint, so deep in the middle that the animal swims,
     * room for the body at {@link #swimFeet}, and no fluid at the part of the body above the water.
     */
    public boolean canSwimAt(int x, int y, int z) {
        return this.roomAt(x, y, z) != NO_ROOM;
    }

    /**
     * Returns whether an electric fence that the animal does not open lies between the middle of
     * its body and the middle of a node, from its feet up to the first row over the water.
     *
     * @param y the row of the water in which it swims
     */
    public boolean isFenceBefore(int x, int y, int z) {
        double half = this.body.columns() / 2.0;
        Vec3 feet = this.swimmer.position();
        AABB line = new AABB(feet, new Vec3(x + half, y + 2, z + half)).inflate(LINE, 0, LINE);
        BlockCollisions<Boolean> fences =
                new BlockCollisions<>(
                        this.level,
                        this.swimmer,
                        line,
                        false,
                        (pos, shape) -> this.isFence.test(this.level.getBlockState(pos)));
        while (!this.opensFences && fences.hasNext()) {
            if (fences.next()) {
                return true;
            }
        }
        return false;
    }

    private byte roomAt(int x, int y, int z) {
        long key = BlockPos.asLong(x, y, z);
        byte room = this.swimRooms.get(key);
        if (room == 0) {
            room = this.isSwimSurface(x, y, z) ? this.readRoom(x, y, z) : NO_ROOM;
            this.swimRooms.put(key, room);
        }
        return room;
    }

    private boolean isSwimSurface(int x, int y, int z) {
        int middle = this.middle();
        if (!this.isSurface(x + middle, y, z + middle)
                || this.modeAt(x + middle, y, z + middle) != Mode.SWIM) {
            return false;
        }
        for (int dx = 0; dx < this.body.columns(); dx++) {
            for (int dz = 0; dz < this.body.columns(); dz++) {
                if (!this.isSurface(x + dx, y, z + dz)) {
                    return false;
                }
            }
        }
        return true;
    }

    /** Whether a cell is the highest one of its water. */
    private boolean isSurface(int x, int y, int z) {
        if (!this.isWater(x, y, z)) {
            return false;
        }
        Column column = this.columnAt(x, y, z);
        return column.surface() != Surface.SUBMERGED && column.waterTopY() == y + 1;
    }

    private byte readRoom(int x, int y, int z) {
        AABB box = this.boxAt(x, this.swimFeet(x, y, z), z);
        int feetRow = Mth.floor(box.minY);
        int topRow = Math.max(y + 1, Mth.floor(box.maxY));
        boolean isEmpty = true;
        for (int by = feetRow - 1; by <= topRow; by++) {
            for (int bx = Mth.floor(box.minX); bx <= Mth.floor(box.maxX); bx++) {
                for (int bz = Mth.floor(box.minZ); bz <= Mth.floor(box.maxZ); bz++) {
                    BlockState state = this.level.getBlockState(this.cell.set(bx, by, bz));
                    if (state.isAir()) {
                        continue;
                    }
                    if (by > y && !state.getFluidState().isEmpty()) {
                        return NO_ROOM;
                    }
                    if (by >= feetRow && !this.opensFences && this.isFence.test(state)) {
                        return NO_ROOM;
                    }
                    isEmpty &= this.shapeAtCell(state).isEmpty();
                }
            }
        }
        if (isEmpty) {
            return EMPTY_ROOM;
        }
        return this.isFree(box) ? ROOM : NO_ROOM;
    }

    /**
     * Returns whether the body can go from a node to a swim node: level at the height of the higher
     * one, and straight up or down at the lower one. It goes up onto ground by a step, and water
     * alone lifts it as high as it is.
     *
     * @param fromFeet the height of the feet at the node that it comes from
     */
    public boolean isWayFree(int fromX, double fromFeet, int fromZ, int toX, int toY, int toZ) {
        double toFeet = this.swimFeet(toX, toY, toZ);
        if (toFeet - fromFeet > this.body.step() + TOUCH
                && toFeet > this.lineAt(toX, toY, toZ) + TOUCH) {
            return false;
        }
        double across = Math.max(fromFeet, toFeet);
        boolean isLevel = Math.abs(fromFeet - toFeet) < TOUCH;
        if (isLevel && this.isEmptyBetween(fromX, fromZ, toX, toZ, toY)) {
            return true;
        }
        if (isLevel && (fromX == toX || fromZ == toZ) && this.body.width() >= 1) {
            // Each of the two places is free, and their boxes leave no gap between them.
            return true;
        }
        AABB from = this.boxAt(fromX, fromFeet, fromZ);
        AABB to = this.boxAt(toX, toFeet, toZ);
        AABB start = this.boxAt(fromX, across, fromZ);
        return this.isFree(start.expandTowards((double) toX - fromX, 0, (double) toZ - fromZ))
                && (across - fromFeet < TOUCH
                        || this.isFree(from.expandTowards(0, across - fromFeet, 0)))
                && (across - toFeet < TOUCH
                        || this.isFree(to.expandTowards(0, across - toFeet, 0)));
    }

    /** Whether no block is near the body at two swim nodes and, for a corner, at the two beside. */
    private boolean isEmptyBetween(int fromX, int fromZ, int toX, int toZ, int y) {
        return this.roomAt(toX, y, toZ) == EMPTY_ROOM
                && this.roomAt(fromX, y, fromZ) == EMPTY_ROOM
                && this.roomAt(fromX, y, toZ) == EMPTY_ROOM
                && this.roomAt(toX, y, fromZ) == EMPTY_ROOM;
    }

    /**
     * Returns the height of the feet of a body that swims at a node: at its line, or on the highest
     * ground under the whole footprint where the water is not that deep.
     */
    public double swimFeet(int x, int y, int z) {
        long key = BlockPos.asLong(x, y, z);
        double feet = this.feetHeights.get(key);
        if (Double.isNaN(feet)) {
            feet = this.readFeet(x, y, z);
            this.feetHeights.put(key, feet);
        }
        return feet;
    }

    /**
     * Ground above the surface does not count, and the top of a fence neither (D387). The feet then
     * stay below it, so the block is in the way of the body and closes the node.
     */
    private double readFeet(int x, int y, int z) {
        double surface = surfaceOf(this.middleColumn(x, y, z));
        double feet = this.lineAt(x, y, z);
        for (int dx = 0; dx < this.body.columns(); dx++) {
            for (int dz = 0; dz < this.body.columns(); dz++) {
                Column column = this.columnAt(x + dx, y, z + dz);
                // NaN where the column has no water, and then no comparison is true.
                double ground = surfaceOf(column) - column.depth();
                if (!column.deep()
                        && ground > feet
                        && ground <= surface
                        && !this.isFenceTop(x + dx, ground, z + dz)) {
                    feet = ground;
                }
            }
        }
        return feet;
    }

    /**
     * Whether a height is the top of an electric fence, or of a block that is higher than one
     * block: a fence, a wall or a gate.
     */
    private boolean isFenceTop(int x, double top, int z) {
        this.cell.set(x, Mth.ceil(top - TOUCH) - 1, z);
        BlockState state = this.level.getBlockState(this.cell);
        return this.isFence.test(state) || this.shapeAtCell(state).isEmpty();
    }

    /** The collision shape of the block at the scratch position for this animal. */
    private VoxelShape shapeAtCell(BlockState state) {
        return BlockReads.shape(this.level, this.cell, state, this.filter, this.shapes);
    }

    /** The height of the feet of a body that floats at a node. */
    private double lineAt(int x, int y, int z) {
        return surfaceOf(this.middleColumn(x, y, z)) - this.body.floatDepth();
    }

    private Column middleColumn(int x, int y, int z) {
        int middle = this.middle();
        return this.columnAt(x + middle, y, z + middle);
    }

    /** The column under the middle of the body, counted from the node. */
    private int middle() {
        return this.body.columns() / 2;
    }

    private AABB boxAt(int x, double feet, int z) {
        double middleX = x + this.body.columns() / 2.0;
        double middleZ = z + this.body.columns() / 2.0;
        double half = this.body.width() / 2.0;
        return new AABB(
                        middleX - half,
                        feet,
                        middleZ - half,
                        middleX + half,
                        feet + this.body.boxHeight(),
                        middleZ + half)
                .deflate(TOUCH);
    }

    private boolean isFree(AABB box) {
        Predicate<BlockState> opened = this.opensFences ? this.isFence : NEVER;
        return BlockReads.isFreeFor(
                this.level, this.swimmer, box, this.readAsAir, opened, this.filter);
    }
}
