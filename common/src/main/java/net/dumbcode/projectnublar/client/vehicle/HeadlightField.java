package net.dumbcode.projectnublar.client.vehicle;

import it.unimi.dsi.fastutil.longs.Long2IntMap;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiFunction;
import net.dumbcode.projectnublar.config.VehicleConfig;
import net.dumbcode.projectnublar.entity.vehicle.VehicleEntity;
import net.dumbcode.projectnublar.entity.vehicle.VehicleSpec;
import net.dumbcode.projectnublar.entity.vehicle.rule.CarModel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.lighting.LayerLightEventListener;
import net.minecraft.world.level.lighting.LightEngine;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The real light of the headlights: it falls on the road, the walls and the animals ahead. Only the
 * two vehicles that are nearest to the player have it, his own one first. It comes from a few
 * invisible light blocks in the air ahead of the lamps ({@link LightCells}), and only this client
 * has them. The server and the other players never know them.
 *
 * <p>The field owns each cell that it has laid. In each tick it compares what the vehicles want
 * with what it owns, and a cell that no vehicle wants goes back to air, whatever the reason: the
 * vehicle has moved on or is gone, its lights or the setting are off. The field never writes to a
 * block that is not air, and never to a cell that is not its own.
 *
 * <p>The game can take a cell away: the server sends a block, a chunk or a section of light, or the
 * chunk goes out of view. What the cell has lit around that place would then stay lit for good. So
 * the field clears the light of such a cell itself ({@link #clearLight}).
 *
 * <p>Client thread only.
 */
public final class HeadlightField {
    private static final HeadlightField FIELD = new HeadlightField();
    private static final LevelWorld LEVEL = new LevelWorld();

    /**
     * So many vehicles have the real light at most. For each one the game builds the land around it
     * anew while it drives; the soft light of the others costs much less.
     */
    private static final int REAL_LIGHT_CARS = 2;

    /** The light around each cell is looked at once in this many ticks. */
    private static final int LOOK_TICKS = 5;

    /**
     * How long a lost cell is watched. When the server refuses a block that the player has put into
     * a cell, its answer brings the light block back. After 30 seconds with no answer the game ends
     * the connection.
     */
    private static final int WATCH_TICKS = 600;

    /**
     * When the light in a section has not changed for so many ticks, the section is drawn once
     * more. The game runs at most 10 ticks between two frames, so a frame lies in between.
     */
    private static final int STILL_TICKS = 20;

    private static final long NOWHERE = LightCells.Sight.NOWHERE;

    private static final Direction[] DIRECTIONS = Direction.values();

    /** Every vehicle with its lights on that this client has ticked. */
    private final List<LightCells.Car> cars = new ArrayList<>();

    private final List<Cell> cells = new ArrayList<>();

    /** The sections in which the light has changed, each with the tick of its last change. */
    private final Long2IntOpenHashMap changedSections = new Long2IntOpenHashMap();

    /** The cells that shine since the last {@link #step}, for {@link #strongestAt}. */
    private final long[] shiningPlaces = new long[REAL_LIGHT_CARS * LightCells.PER_CAR];

    private final int[] shiningLevels = new int[REAL_LIGHT_CARS * LightCells.PER_CAR];

    private int shining;

    /** The value of {@link #glow()} since the last {@link #step}. */
    private int glow;

    private final BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();

    /** Made once: a walk makes no garbage for it. */
    private final BiFunction<World, BlockPos, @Nullable Boolean> walk = this::walkInto;

    /** The last free place of the last walk, or {@link #NOWHERE}. */
    private long lastFree = NOWHERE;

    /** The level of the cells. The weak link keeps no level that the player has left. */
    private WeakReference<Object> home = new WeakReference<>(null);

    private int ticks;

    /** Whether a cell has changed since the light engine ran. */
    private boolean changed;

    HeadlightField() {}

    /** The blocks and the block light of the client's level. */
    interface World {
        /** Returns the block of a cell: {@code VOID_AIR} where no chunk is loaded. */
        BlockState block(BlockPos pos);

        /** Changes the block of a cell on this client only, and tells no block beside it. */
        void put(BlockPos pos, BlockState block);

        /** Returns the block light of a cell, as the last {@link #spreadLight} has left it. */
        int light(BlockPos pos);

        /** Notes that the block light of a cell can be wrong. */
        void checkLight(BlockPos pos);

        /** Lets the light follow all changes now. */
        void spreadLight();

        /** Lets the game draw a section anew, also when it comes into view only later. */
        void drawAgain(long section);
    }

    /** The client's level. It is only held while a tick uses it. */
    private static final class LevelWorld implements World {
        private @Nullable ClientLevel level;

        private LayerLightEventListener blockLight() {
            return level.getLightEngine().getLayerListener(LightLayer.BLOCK);
        }

        @Override
        public BlockState block(BlockPos pos) {
            return level.getBlockState(pos);
        }

        @Override
        public void put(BlockPos pos, BlockState block) {
            level.setBlock(pos, block, Block.UPDATE_KNOWN_SHAPE);
        }

        @Override
        public int light(BlockPos pos) {
            return blockLight().getLightValue(pos);
        }

        @Override
        public void checkLight(BlockPos pos) {
            blockLight().checkBlock(pos);
        }

        @Override
        public void spreadLight() {
            level.getLightEngine().runLightUpdates();
        }

        @Override
        public void drawAgain(long section) {
            int x = SectionPos.x(section);
            int y = SectionPos.y(section);
            int z = SectionPos.z(section);
            level.setSectionRangeDirty(x, y, z, x, y, z);
        }
    }

    /** One place in the air that has a light block of the field, or had one a moment ago. */
    private static final class Cell {
        private final BlockPos pos;

        /** The air that was there; it comes back when the light goes. */
        private BlockState air = Blocks.AIR.defaultBlockState();

        /** The level of the light block that the field has there; 0 = it has none there now. */
        private int laid;

        /**
         * Every level that the field has laid there, one bit each. A block that the server puts
         * there clears them: a light block is then the server's own, however bright it is.
         */
        private int everLaid;

        /** The level that the vehicles want in this tick, the highest one of all; 0 = none. */
        private int wanted;

        /** The ticks for which a lost cell is still watched. */
        private int watched;

        private Cell(BlockPos pos) {
            this.pos = pos;
        }

        /** Returns the level of a light block that the field has laid there, or 0. */
        private int ownLevel(BlockState block) {
            if (!block.is(Blocks.LIGHT) || block.getValue(LightBlock.WATERLOGGED)) {
                return 0;
            }
            int level = block.getValue(LightBlock.LEVEL);
            return (everLaid & 1 << level) != 0 ? level : 0;
        }
    }

    // ---- The game ----

    /**
     * Notes a vehicle that this client has ticked, so that its lights count in {@link #tick}.
     *
     * @param vehicle the vehicle
     */
    public static void seen(VehicleEntity vehicle) {
        // A spectator can look through the eyes of a player who is far from his own place.
        Entity viewer = Minecraft.getInstance().getCameraEntity();
        if (viewer == null || !vehicle.flag(VehicleEntity.LIGHTS)) {
            return;
        }
        LightCells.Car car = FIELD.car(vehicle.getId(), vehicle.spec().headlight());
        car.own = viewer.getVehicle() == vehicle;
        car.distance = viewer.distanceTo(vehicle);
        car.x = vehicle.getX();
        car.y = vehicle.getY();
        car.z = vehicle.getZ();
        car.yaw = vehicle.getYRot();
        car.pitch = VehicleClientState.of(vehicle).body.pose(1.0F).groundPitch();
        car.thicken(FIELD.hasHaze(vehicle));
    }

    /** Returns whether rain, snow or the smoke of a drift is in the air before the lamps. */
    private boolean hasHaze(VehicleEntity vehicle) {
        boolean drifts =
                vehicle.isLocalInstanceAuthoritative()
                        ? vehicle.car().drift != 0
                        : vehicle.flag(CarModel.DRIFT_LEFT | CarModel.DRIFT_RIGHT);
        if (drifts && VehicleConfig.looks().driftSmoke() > 0.0) {
            return true;
        }
        VehicleSpec.Point lamp = vehicle.spec().headlight();
        cursor.set(
                vehicle.getX() + VehicleSpec.offsetX(lamp.forward(), 0.0, vehicle.getYRot()),
                vehicle.getY() + lamp.up(),
                vehicle.getZ() + VehicleSpec.offsetZ(lamp.forward(), 0.0, vehicle.getYRot()));
        return vehicle.level().precipitationAt(cursor) != Biome.Precipitation.NONE;
    }

    /**
     * Returns how thick the air before the lamps of a vehicle is: 0 clear, 1 with rain, snow or the
     * smoke of a drift in it. It changes softly.
     *
     * @param vehicle the vehicle
     * @param partialTick the part of the running tick, 0 to 1
     */
    static float haze(VehicleEntity vehicle, float partialTick) {
        LightCells.Car car = FIELD.find(vehicle.getId());
        return car == null ? 0.0F : car.haze(partialTick);
    }

    /**
     * Returns whether a vehicle is one of the nearest vehicles with their lights on that get light
     * ({@code headlight_cars}), the player's own first. It holds also while the real light is off.
     *
     * @param vehicle the vehicle
     */
    public static boolean ranked(VehicleEntity vehicle) {
        return FIELD.isRanked(vehicle.getId());
    }

    /**
     * Returns the block light that the body of a vehicle is drawn with; see {@link BodyLight}.
     *
     * @param vehicle the vehicle
     * @param probe the block at its eyes
     * @param found the block light in it
     */
    static int lightOnBody(VehicleEntity vehicle, BlockPos probe, int found) {
        double way =
                Math.abs(vehicle.getX() - vehicle.xo)
                        + Math.abs(vehicle.getY() - vehicle.yo)
                        + Math.abs(vehicle.getZ() - vehicle.zo);
        return VehicleClientState.of(vehicle)
                .bodyLight
                .onBody(FIELD, vehicle.getId(), vehicle.tickCount, way, probe, found);
    }

    /** Runs at the end of each client tick, after every vehicle was {@link #seen}. */
    public static void tick() {
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        if (level == null) {
            FIELD.leave();
            return;
        }
        if (minecraft.isPaused()) {
            // No vehicle has ticked, and the picture behind the pause screen stays as it is.
            return;
        }
        VehicleConfig.Looks looks = VehicleConfig.looks();
        LEVEL.level = level;
        FIELD.step(
                level,
                LEVEL,
                looks.headlightCars(),
                looks.headlightRealLight(),
                looks.headlightSoftLight());
        LEVEL.level = null;
    }

    /**
     * Notes that the server has put a block into a place. When that is a light block, it stays
     * there after the vehicle has gone, also when it is as bright as one of the headlights.
     *
     * @param pos the place
     */
    public static void serverPut(BlockPos pos) {
        FIELD.giveUp(pos);
    }

    /**
     * Notes that the server has sent a chunk, for the first time or again. The light blocks in it
     * stay as those of {@link #serverPut}.
     *
     * @param chunkX the place of the chunk
     * @param chunkZ the place of the chunk
     */
    public static void serverSentChunk(int chunkX, int chunkZ) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level != null) {
            FIELD.giveUpChunk(level, chunkX, chunkZ);
        }
    }

    // ---- The vehicles ----

    /**
     * Returns the entry of a vehicle, for its values of this tick. The first call makes it.
     *
     * @param id the entity id
     * @param lamp the left headlight
     */
    LightCells.Car car(int id, VehicleSpec.Point lamp) {
        LightCells.Car car = find(id);
        if (car == null) {
            car = new LightCells.Car(id, lamp);
            cars.add(car);
        }
        car.seen = true;
        return car;
    }

    private LightCells.@Nullable Car find(int id) {
        for (int i = 0; i < cars.size(); i++) {
            if (cars.get(i).id == id) {
                return cars.get(i);
            }
        }
        return null;
    }

    boolean isRanked(int id) {
        LightCells.Car car = find(id);
        return car != null && car.ranked;
    }

    /** Returns whether a vehicle has its lights on. */
    boolean hasLights(int id) {
        return find(id) != null;
    }

    /**
     * Returns the light on a vehicle with its lights on, or in the light of another one. It is as
     * bright as the nearest cell can be, so nobody sees on a vehicle where the cells stand: before
     * a wall or a hill they come up to its lamps. It is 0 while the settings allow no cell.
     */
    int glow() {
        return glow;
    }

    /**
     * Returns the most block light that the cells of all vehicles can give to a block: the light of
     * each one with a free way to it. It is 0 when no cell is near.
     *
     * @param place the block
     */
    int strongestAt(BlockPos place) {
        int most = 0;
        for (int i = 0; i < shining; i++) {
            int way = LightCells.blocksBetween(place, shiningPlaces[i]);
            most = Math.max(most, shiningLevels[i] - way);
        }
        return most;
    }

    /** Forgets the vehicles that this client has not ticked in this tick. */
    private void dropUnseen() {
        for (int i = cars.size() - 1; i >= 0; i--) {
            if (cars.get(i).seen) {
                cars.get(i).seen = false;
            } else {
                cars.remove(i);
            }
        }
    }

    // ---- The cells ----

    /** Forgets everything with no write: the level is gone, and its light with it. */
    void leave() {
        cars.clear();
        cells.clear();
        shining = 0;
        changedSections.clear();
        home.clear();
    }

    /**
     * Brings the cells in line with the vehicles.
     *
     * @param level the client's level; for another object than before the field starts anew
     * @param world its blocks and its light
     * @param most how many vehicles get light; the nearest of them get this one
     * @param realLight whether the player wants this light
     * @param softLight whether the soft light lies on the road too
     */
    void step(Object level, World world, int most, boolean realLight, boolean softLight) {
        if (!home.refersTo(level)) {
            cells.clear();
            changedSections.clear();
            home = new WeakReference<>(level);
        }
        dropUnseen();
        LightCells.rank(cars, most);
        LightCells.rankRealLight(cars, REAL_LIGHT_CARS);

        ticks++;
        boolean looks = ticks % LOOK_TICKS == 0;
        for (int i = 0; i < cells.size(); i++) {
            Cell cell = cells.get(i);
            cell.wanted = 0;
            check(world, cell);
            if (looks && cell.laid > 0 && mendLight(world, cell)) {
                // The light block stays, and its light is whole again before the next frame.
                noteSections(cell.pos, cell.laid);
                changed = true;
            }
        }
        glow = realLight && most > 0 ? LightCells.level(0, softLight) : 0;
        if (realLight) {
            ask(world, softLight, looks);
        }
        shining = 0;
        // The new cells come first: a section that never runs empty costs less light work.
        for (int i = 0; i < cells.size(); i++) {
            Cell cell = cells.get(i);
            lay(world, cell);
            if (cell.wanted > 0) {
                shiningPlaces[shining] = cell.pos.asLong();
                shiningLevels[shining] = cell.wanted;
                shining++;
            }
        }
        for (int i = cells.size() - 1; i >= 0; i--) {
            Cell cell = cells.get(i);
            if (cell.laid > 0 && cell.wanted == 0) {
                takeOut(world, cell);
            }
            if (cell.laid == 0 && cell.watched == 0) {
                cells.remove(i);
            }
        }
        if (changed) {
            world.spreadLight();
            changed = false;
        }
        drawStillSectionsAgain(world);
    }

    /**
     * Lets the game draw each section once more after its last change of light. The game itself
     * draws a section anew at each change. But when the old and the new picture of a section are
     * ready in the same frame, it keeps one of the two by chance ({@code UberGpuBuffer}): the light
     * of a car that is gone would then stay on the road.
     */
    private void drawStillSectionsAgain(World world) {
        if (changedSections.isEmpty()) {
            return;
        }
        var sections = changedSections.long2IntEntrySet().fastIterator();
        while (sections.hasNext()) {
            Long2IntMap.Entry section = sections.next();
            if (ticks - section.getIntValue() >= STILL_TICKS) {
                world.drawAgain(section.getLongKey());
                sections.remove();
            }
        }
    }

    /**
     * Notes the sections that show the light of a cell: a block shows the light of those beside it.
     */
    private void noteSections(BlockPos pos, int level) {
        for (int x = pos.getX() - level >> 4; x <= pos.getX() + level >> 4; x++) {
            int wayX = blocksOutside(pos.getX(), x);
            for (int y = pos.getY() - level >> 4; y <= pos.getY() + level >> 4; y++) {
                int wayXy = wayX + blocksOutside(pos.getY(), y);
                for (int z = pos.getZ() - level >> 4; z <= pos.getZ() + level >> 4; z++) {
                    if (wayXy + blocksOutside(pos.getZ(), z) < level) {
                        changedSections.put(SectionPos.asLong(x, y, z), ticks);
                    }
                }
            }
        }
    }

    /** Returns how far a block is, on one axis, from a section and the blocks beside it. */
    private static int blocksOutside(int block, int section) {
        int first = (section << 4) - 1;
        return Math.max(Math.max(first - block, block - (first + 17)), 0);
    }

    /** Gives a cell to the server, which has put a block of its own there. */
    void giveUp(BlockPos pos) {
        Cell cell = cellAt(pos);
        if (cell != null) {
            cell.everLaid = 0;
        }
    }

    /**
     * Gives those cells of a chunk to the server in which it has a light block of its own. The
     * others stay watched, for an answer to the player can still bring their light blocks back.
     *
     * @param blocks the blocks of the level, with those of the new chunk
     * @param chunkX the place of the chunk
     * @param chunkZ the place of the chunk
     */
    void giveUpChunk(BlockGetter blocks, int chunkX, int chunkZ) {
        for (int i = 0; i < cells.size(); i++) {
            Cell cell = cells.get(i);
            boolean isInside =
                    SectionPos.blockToSectionCoord(cell.pos.getX()) == chunkX
                            && SectionPos.blockToSectionCoord(cell.pos.getZ()) == chunkZ;
            if (isInside && cell.ownLevel(blocks.getBlockState(cell.pos)) > 0) {
                cell.everLaid = 0;
            }
        }
    }

    /** Looks whether the light block of a cell is still there, or is there again. */
    private void check(World world, Cell cell) {
        int level = cell.ownLevel(world.block(cell.pos));
        if (cell.laid > 0 && level == 0) {
            clearLight(world, cell);
            cell.laid = 0;
            cell.watched = WATCH_TICKS;
        } else {
            cell.laid = level;
            cell.watched = Math.max(cell.watched - 1, 0);
        }
    }

    /**
     * Notes which cells the vehicles want, and how bright.
     *
     * @param looks whether each vehicle looks again for cells that it knows
     */
    private void ask(World world, boolean softLight, boolean looks) {
        for (int i = 0; i < cars.size(); i++) {
            LightCells.Car car = cars.get(i);
            for (int number = 0; car.hasRealLight && number < LightCells.PER_CAR; number++) {
                long place = findPlace(world, car, number, looks);
                if (place == NOWHERE) {
                    continue;
                }
                Cell cell = cellAt(cursor.set(place));
                if (cell == null) {
                    cell = new Cell(cursor.immutable());
                    cells.add(cell);
                }
                cell.wanted = Math.max(cell.wanted, LightCells.level(number, softLight));
            }
        }
    }

    /**
     * Returns the place of a cell of a vehicle in this tick, or {@link #NOWHERE}. The vehicle looks
     * for it when the cell moves on, when something stands in it now, and every few ticks.
     */
    private long findPlace(World world, LightCells.Car car, int number, boolean looks) {
        LightCells.place(car, number, cursor);
        LightCells.Sight sight = car.sights.get(number);
        if (looks || sight.isNew(cursor) || isTaken(world, sight.found())) {
            LightCells.place(car, number, cursor);
            long lowest = cursor.asLong();
            Vec3 lamps = LightCells.lamps(car);
            boolean seen = findAir(world, cursor) && sees(world, lamps, cursor);
            long place = seen ? cursor.asLong() : NOWHERE;
            if (!seen && number == 0) {
                // So a wall in front of a parked car stays lit.
                sees(world, lamps, cursor.set(lowest));
                place = lastFree;
            }
            sight.look(lowest, place);
        }
        return sight.isLit() ? sight.found() : NOWHERE;
    }

    /** Returns whether a place that was free has a block now. */
    private boolean isTaken(World world, long place) {
        return place != NOWHERE && !isFree(world, cursor.set(place));
    }

    /** Returns whether a cell can stand at a place: in the air, or where one stands already. */
    private boolean isFree(World world, BlockPos place) {
        Cell cell = cellAt(place);
        return cell != null && cell.laid > 0 || isAir(world.block(place));
    }

    /**
     * Finds the first free place from a place upward.
     *
     * @param place the lowest place; it is moved to the free one
     * @return whether there is one
     */
    private boolean findAir(World world, BlockPos.MutableBlockPos place) {
        for (int above = 0; above <= LightCells.BLOCKS_ABOVE; above++) {
            if (isFree(world, place)) {
                return true;
            }
            place.move(Direction.UP);
        }
        return false;
    }

    /**
     * Walks from the lamps to a place, up to the first block that stops light: no light comes out
     * behind a house or a hill. {@link #lastFree} is then the last free place on the way.
     *
     * @return whether the lamps see the place
     */
    private boolean sees(World world, Vec3 lamps, BlockPos place) {
        lastFree = NOWHERE;
        return BlockGetter.traverseBlocks(lamps, Vec3.atCenterOf(place), world, walk, _ -> true);
    }

    /** One block of the walk: returns false where it ends, and null where it goes on. */
    private @Nullable Boolean walkInto(World world, BlockPos pos) {
        if (stopsLight(world, pos)) {
            return false;
        }
        if (isFree(world, pos)) {
            lastFree = pos.asLong();
        }
        return null;
    }

    /** Leaves, glass and fences let light through. */
    private static boolean stopsLight(World world, BlockPos pos) {
        return world.block(pos).getLightDampening() >= LightEngine.MAX_LEVEL;
    }

    private @Nullable Cell cellAt(BlockPos pos) {
        for (int i = 0; i < cells.size(); i++) {
            if (cells.get(i).pos.equals(pos)) {
                return cells.get(i);
            }
        }
        return null;
    }

    /** Where no chunk is loaded, and above and below the world, there is no real air. */
    private static boolean isAir(BlockState block) {
        return block.isAir() && !block.is(Blocks.VOID_AIR);
    }

    private void lay(World world, Cell cell) {
        if (cell.wanted > 0 && cell.wanted != cell.laid) {
            noteSections(cell.pos, Math.max(cell.laid, cell.wanted));
            if (cell.laid == 0) {
                cell.air = world.block(cell.pos);
            } else if (leavesLight(world, cell)) {
                clearLight(world, cell);
            }
            world.put(
                    cell.pos,
                    Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, cell.wanted));
            cell.laid = cell.wanted;
            cell.everLaid |= 1 << cell.wanted;
            changed = true;
        }
    }

    /** Puts the air back. */
    private void takeOut(World world, Cell cell) {
        if (leavesLight(world, cell)) {
            clearLight(world, cell);
        }
        noteSections(cell.pos, cell.laid);
        world.put(cell.pos, cell.air);
        cell.laid = 0;
        changed = true;
    }

    /**
     * Brings the light of a cell back where the server has taken it away. The server does not know
     * the cell, and the light that it sends for a section takes the place of all light in there.
     * The light engine does not look at such a section by itself. So the light has a break at a
     * side of the section, wherever it came in: also round a corner or round a wall. The dark place
     * at each break is worked out anew, and from there the light goes on. Light that is in order is
     * only read.
     *
     * @return whether light was missing
     */
    private boolean mendLight(World world, Cell cell) {
        boolean missing = world.light(cell.pos) < cell.laid;
        if (missing) {
            world.checkLight(cell.pos);
        }
        for (Direction direction : DIRECTIONS) {
            missing |= mendBorder(world, cell, direction);
        }
        return missing;
    }

    /**
     * Mends the light along the next border between sections in one direction. The light of a cell
     * goes less far than a section is wide, so it never comes to a second border there.
     */
    private boolean mendBorder(World world, Cell cell, Direction direction) {
        Direction.Axis axis = direction.getAxis();
        int inSection = cell.pos.get(axis) & 15;
        boolean goesUp = direction.getAxisDirection() == Direction.AxisDirection.POSITIVE;
        int way = goesUp ? 15 - inSection : inSection;
        // So far to the sides the light still has a level for the first block behind the border.
        int reach = cell.laid - 2 - way;
        if (reach < 0) {
            return false;
        }
        BlockPos border = cell.pos.relative(direction, way);
        int reachX = axis == Direction.Axis.X ? 0 : reach;
        int reachY = axis == Direction.Axis.Y ? 0 : reach;
        int reachZ = axis == Direction.Axis.Z ? 0 : reach;
        boolean missing = false;
        for (BlockPos pos : BlockPos.withinManhattan(border, reachX, reachY, reachZ)) {
            if (pos.distManhattan(border) > reach) {
                // The places come from near to far.
                break;
            }
            BlockPos beyond = cursor.setWithOffset(pos, direction);
            int more = world.light(pos) - world.light(beyond);
            // Light loses one level or more from each place to the next one.
            if (more > 1 && more > lostInto(world, pos, beyond, direction)) {
                world.checkLight(beyond);
                missing = true;
            } else if (more < -1 && -more > lostInto(world, beyond, pos, direction.getOpposite())) {
                world.checkLight(pos);
                missing = true;
            }
        }
        return missing;
    }

    /**
     * Returns how many levels light loses on its way from a place into the next one. Where no chunk
     * is loaded it loses all.
     */
    private static int lostInto(World world, BlockPos from, BlockPos to, Direction direction) {
        BlockState beside = world.block(from);
        BlockState block = world.block(to);
        if (beside.is(Blocks.VOID_AIR) || block.is(Blocks.VOID_AIR)) {
            return LightEngine.MAX_LEVEL;
        }
        int lost = Math.max(block.getLightDampening(), 1);
        return lostBetween(beside, block, direction.getOpposite(), lost);
    }

    /**
     * Returns whether light of a cell would stay when its light block goes. The light engine
     * follows a light from its source, from each place to the darker ones beside it. So the light
     * stays when the brightest place of it has no brighter one beside it. That happens where the
     * server has sent the light of the section next door, and thus only at the side of a section.
     */
    private boolean leavesLight(World world, Cell cell) {
        int reach = cell.laid - 1;
        for (BlockPos pos : BlockPos.withinManhattan(cell.pos, reach, reach, reach)) {
            int brightest = cell.laid - pos.distManhattan(cell.pos);
            if (brightest <= 0) {
                // The places come from near to far.
                return false;
            }
            if (isAtSideOfSection(pos)) {
                int light = world.light(pos);
                if (light > 0 && light <= brightest && !isFed(world, pos, light)) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Returns whether the light of a place comes from a brighter one beside it or is its own. A
     * slab or a stair can close the side between the two: a torch under a floor feeds nothing on
     * it.
     */
    private boolean isFed(World world, BlockPos pos, int light) {
        BlockState block = world.block(pos);
        int lost = Math.max(block.getLightDampening(), 1);
        for (Direction direction : DIRECTIONS) {
            int beside = world.light(cursor.setWithOffset(pos, direction));
            if (beside - lost >= light
                    && beside - lostBetween(world.block(cursor), block, direction, lost) >= light) {
                return true;
            }
        }
        return block.getLightEmission() >= light;
    }

    /** Returns how many levels light loses on its way from a block beside another one into it. */
    private static int lostBetween(
            BlockState beside, BlockState block, Direction toBeside, int lost) {
        return LightEngine.getLightDampeningInto(beside, block, toBeside.getOpposite(), lost);
    }

    private static boolean isAtSideOfSection(BlockPos pos) {
        return isAtSide(pos.getX()) || isAtSide(pos.getY()) || isAtSide(pos.getZ());
    }

    private static boolean isAtSide(int coordinate) {
        int inSection = coordinate & 15;
        return inSection == 0 || inSection == 15;
    }

    /**
     * Clears what a cell has lit, also where the way of the light from the cell is broken. Each
     * place that is no brighter than the cell could make it is worked out anew. A torch near it
     * keeps its light.
     */
    private void clearLight(World world, Cell cell) {
        noteSections(cell.pos, cell.laid);
        int reach = cell.laid - 1;
        for (BlockPos pos : BlockPos.withinManhattan(cell.pos, reach, reach, reach)) {
            int brightest = cell.laid - pos.distManhattan(cell.pos);
            if (brightest <= 0) {
                break;
            }
            int light = world.light(pos);
            if (light > 0 && light <= brightest) {
                world.checkLight(pos);
            }
        }
        changed = true;
    }
}
