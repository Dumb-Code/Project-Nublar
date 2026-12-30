package net.dumbcode.projectnublar.entity.api;

import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.ints.IntList;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

/**
 * The standing vehicles for one path search. Vanilla's search reads blocks only. With this one a
 * dinosaur plans its way round a parked Jeep, and each animal can plan its way over the deck of a
 * truck from a dock of its height.
 *
 * <ul>
 *   <li><b>Floor:</b> where the body of the animal is over a solid box of a vehicle, the top of
 *       that box is the floor. As for vanilla's animals on a slab, the place of the path is the row
 *       that is nearest to it. A heavy animal walks onto it on the level only ({@link
 *       #refusesStepOnto}).
 *   <li><b>Wall:</b> a dinosaur has no place at which its body would be in a vehicle. One that no
 *       animal can push ({@link ParkVehicle#isFixed}), as with a player in it, is a wall for the
 *       animals of vanilla too.
 *   <li><b>A vehicle that gives way</b> to a dinosaur ({@link ParkVehicle#givesWayTo}) is a wall
 *       too, but the search notes that it met one ({@link #metOneThatGivesWay}). When it finds no
 *       way, one more search takes such vehicles as open. So a Tyrannosaurus goes round a Jeep
 *       where it can, and shoves it away where there is no other way (D1161).
 *   <li><b>Open</b> for an animal of vanilla, so a cow still shoves a Jeep a little. But from the
 *       row of its lowest top upward each vehicle closes the way in the air for all, or a path on
 *       the deck would lead down through the cab.
 *   <li>A vehicle that moves is not in the search.
 * </ul>
 *
 * <p>The search asks for a place of its path, which has the middle of the body and a row. The
 * entities are searched once for each cell of {@value #CELL_BLOCKS} blocks and each tick, when the
 * first path comes there, so a path far from each vehicle costs one map read per cell. The server
 * thread only.
 */
public final class ParkedVehicles {
    /** No vehicle at all: for a search on a client. */
    public static final ParkedVehicles NONE = new ParkedVehicles(null, null, 0, null);

    private static final int CELL_BLOCKS = 32;

    /**
     * So far from a cell a vehicle can stand that reaches into the body of an animal there: {@link
     * ParkVehicle#REACH_BLOCKS} and half the widest body. In blocks.
     */
    private static final double LOOK_BLOCKS = ParkVehicle.REACH_BLOCKS + 4;

    /** Two boxes that only touch do not overlap. In blocks. */
    private static final double TOUCH = 1.0E-4;

    /**
     * The standing vehicles of the levels. They hold nothing of the level, so a closed one goes.
     */
    private static final Map<ServerLevel, OfLevel> OF_LEVELS = new WeakHashMap<>();

    private final @Nullable ServerLevel level;
    private final @Nullable Mob animal;
    private final double height;

    /** What a vehicle is that gives way to the animal, or null for an animal of vanilla. */
    private final @Nullable Sides pushed;

    /** The vehicles near the cells to which this search came. */
    private final Long2ObjectOpenHashMap<List<Body>> cells = new Long2ObjectOpenHashMap<>();

    private boolean metOneThatGivesWay;

    private ParkedVehicles(
            @Nullable ServerLevel level,
            @Nullable Mob animal,
            double height,
            @Nullable Sides pushed) {
        this.level = level;
        this.animal = animal;
        this.height = height;
        this.pushed = pushed;
    }

    /**
     * One vehicle as the animal of this search meets it.
     *
     * @param boxes its solid boxes
     * @param outer the box round all of them: most questions end at it
     * @param lowestTop the row of its lowest top
     * @param sides what its sides are for the animal
     * @param takesSteps whether the animal can step up onto it
     */
    private record Body(
            List<AABB> boxes, AABB outer, int lowestTop, Sides sides, boolean takesSteps) {
        private static Body of(List<AABB> boxes, Sides sides, boolean takesSteps) {
            AABB outer = boxes.getFirst();
            double lowest = outer.maxY;
            for (AABB box : boxes) {
                outer = outer.minmax(box);
                lowest = Math.min(lowest, box.maxY);
            }
            return new Body(boxes, outer, rowOf(lowest), sides, takesSteps);
        }

        /** Whether it closes a place in which it is, by the type that the blocks give the place. */
        private boolean closes(int row, PathType byBlocks) {
            return this.sides != Sides.OPEN || (byBlocks == PathType.OPEN && row >= this.lowestTop);
        }
    }

    private enum Sides {
        WALL,
        /** A wall that the animal could push away. */
        GIVES_WAY,
        OPEN
    }

    /** The entity ids of the standing vehicles near each cell, for the tick in which one asked. */
    private static final class OfLevel {
        private final Long2ObjectOpenHashMap<IntList> cells = new Long2ObjectOpenHashMap<>();
        private long tick = Long.MIN_VALUE;
    }

    /**
     * Starts the search of a dinosaur.
     *
     * @param animal the animal
     * @param height the height of the body in this search: that of now or of its low pose
     * @param isShoving whether its way may lead through the vehicles that give way to it
     */
    public static ParkedVehicles forDinosaur(Mob animal, double height, boolean isShoving) {
        return of(animal, height, isShoving ? Sides.OPEN : Sides.GIVES_WAY);
    }

    /** Starts the search of an animal of vanilla: a vehicle is a floor for it, but no wall. */
    public static ParkedVehicles forVanilla(Mob animal) {
        return of(animal, animal.getBbHeight(), null);
    }

    private static ParkedVehicles of(Mob animal, double height, @Nullable Sides pushed) {
        return animal.level() instanceof ServerLevel level
                ? new ParkedVehicles(level, animal, height, pushed)
                : NONE;
    }

    // The questions of a search.

    /**
     * Returns the type of a place, by what the blocks and the vehicles are there.
     *
     * @param x the middle of the body at the place
     * @param row the row of the place
     * @param z the middle of the body at the place
     * @param byBlocks the type that the blocks give it
     */
    public PathType typeAt(double x, int row, double z, PathType byBlocks) {
        List<Body> near = this.near(x, z);
        if (near.isEmpty() || byBlocks == PathType.BLOCKED) {
            return byBlocks;
        }
        double floor = this.floorAt(x, row, z);
        double feet = Double.isNaN(floor) ? row : floor;
        for (Body vehicle : near) {
            if (vehicle.closes(row, byBlocks) && this.isIn(vehicle, x, feet, z)) {
                this.metOneThatGivesWay |= vehicle.sides == Sides.GIVES_WAY;
                return PathType.BLOCKED;
            }
        }
        return byBlocks == PathType.OPEN && !Double.isNaN(floor) ? PathType.WALKABLE : byBlocks;
    }

    /**
     * Returns whether a vehicle closes a place at which the animal swims.
     *
     * @param x the middle of the body at the place
     * @param feet the height of its feet there
     * @param z the middle of the body at the place
     */
    public boolean closesSwim(double x, double feet, double z) {
        for (Body vehicle : this.near(x, z)) {
            if (vehicle.sides != Sides.OPEN && this.isIn(vehicle, x, feet, z)) {
                this.metOneThatGivesWay |= vehicle.sides == Sides.GIVES_WAY;
                return true;
            }
        }
        return false;
    }

    /** Returns whether a vehicle that the animal could push away has closed a place so far. */
    public boolean metOneThatGivesWay() {
        return this.metOneThatGivesWay;
    }

    /**
     * Returns the height at which the animal stands on a vehicle at a place, or NaN when there is
     * no vehicle top for that row.
     *
     * @param x the middle of the body at the place
     * @param row the row of the place
     * @param z the middle of the body at the place
     */
    public double floorAt(double x, int row, double z) {
        double floor = Double.NaN;
        for (Body vehicle : this.near(x, z)) {
            double top = this.topOf(vehicle, x, row, z);
            floor = Double.isNaN(floor) || top > floor ? top : floor;
        }
        return floor;
    }

    /**
     * Returns whether a step up to a place would lead onto a vehicle that does not take the step
     * ({@link ParkVehicle#takesStepOf}).
     *
     * @param x the middle of the body at the place
     * @param row the row of the place
     * @param z the middle of the body at the place
     * @param feet the height at which the animal would stand there
     */
    public boolean refusesStepOnto(double x, int row, double z, double feet) {
        for (Body vehicle : this.near(x, z)) {
            if (!vehicle.takesSteps && this.topOf(vehicle, x, row, z) >= feet) {
                return true;
            }
        }
        return false;
    }

    /** The highest top of a vehicle under the body for a row, or NaN. */
    private double topOf(Body vehicle, double x, int row, double z) {
        double highest = Double.NaN;
        if (this.isOver(vehicle.outer, x, z)) {
            for (AABB box : vehicle.boxes) {
                if (rowOf(box.maxY) == row && !(box.maxY <= highest) && this.isOver(box, x, z)) {
                    highest = box.maxY;
                }
            }
        }
        return highest;
    }

    /**
     * Returns whether a vehicle in a block column holds up a part of a wide body: its top is in the
     * row of the place, or at most one block lower.
     */
    public boolean isGround(int x, int row, int z) {
        for (Body vehicle : this.near(x + 0.5, z + 0.5)) {
            if (!isInColumn(vehicle.outer, x, z)) {
                continue;
            }
            for (AABB box : vehicle.boxes) {
                if (box.maxY >= row - 1 && rowOf(box.maxY) <= row && isInColumn(box, x, z)) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Returns the goal of a walk to a place on a vehicle: the row of its top. Vanilla moves a goal
     * in the air down to the first block, so a cow went to the ground under the truck on which the
     * player stood.
     *
     * @param animal the animal that walks
     * @param asked the place to which it wants to go
     * @param onBlocks the goal that vanilla makes of it
     */
    public static BlockPos goalOn(Mob animal, BlockPos asked, BlockPos onBlocks) {
        ParkedVehicles vehicles = forVanilla(animal);
        int highest = onBlocks.getY();
        for (Body vehicle : vehicles.near(asked.getX() + 0.5, asked.getZ() + 0.5)) {
            for (AABB box : vehicle.boxes) {
                if (box.maxY <= asked.getY() + 1 && isInColumn(box, asked.getX(), asked.getZ())) {
                    highest = Math.max(highest, rowOf(box.maxY));
                }
            }
        }
        return highest == onBlocks.getY() ? onBlocks : asked.atY(highest);
    }

    private boolean isIn(Body vehicle, double x, double feet, double z) {
        if (!this.isIn(vehicle.outer, x, feet, z)) {
            return false;
        }
        for (AABB box : vehicle.boxes) {
            if (this.isIn(box, x, feet, z)) {
                return true;
            }
        }
        return false;
    }

    private boolean isIn(AABB box, double x, double feet, double z) {
        return box.maxY > feet + TOUCH
                && box.minY < feet + this.height - TOUCH
                && this.isOver(box, x, z);
    }

    private boolean isOver(AABB box, double x, double z) {
        double half = this.animal.getBbWidth() / 2.0 - TOUCH;
        return box.minX < x + half
                && box.maxX > x - half
                && box.minZ < z + half
                && box.maxZ > z - half;
    }

    private static boolean isInColumn(AABB box, int x, int z) {
        return box.minX < x + 1 - TOUCH
                && box.maxX > x + TOUCH
                && box.minZ < z + 1 - TOUCH
                && box.maxZ > z + TOUCH;
    }

    /** The row of the path place at which a body stands with its feet at a height, as vanilla's. */
    private static int rowOf(double feet) {
        return Mth.floor(feet + 0.5);
    }

    // The lookup.

    /** The vehicles near the cell of a place. */
    private List<Body> near(double x, double z) {
        if (this.level == null) {
            return List.of();
        }
        long cell = cellAt(x, z);
        List<Body> known = this.cells.get(cell);
        if (known == null) {
            known = this.bodiesOf(idsNear(this.level, cell));
            this.cells.put(cell, known);
        }
        return known;
    }

    private List<Body> bodiesOf(IntList ids) {
        if (ids.isEmpty()) {
            return List.of();
        }
        List<Body> bodies = new ArrayList<>(ids.size());
        for (int i = 0; i < ids.size(); i++) {
            if (this.level.getEntity(ids.getInt(i)) instanceof ParkVehicle vehicle) {
                List<AABB> boxes = vehicle.solidBoxes();
                if (!boxes.isEmpty()) {
                    boolean takesSteps = vehicle.takesStepOf(this.animal);
                    bodies.add(Body.of(boxes, this.sidesOf(vehicle), takesSteps));
                }
            }
        }
        return bodies;
    }

    private Sides sidesOf(ParkVehicle vehicle) {
        if (vehicle.isFixed()) {
            return Sides.WALL;
        }
        if (this.pushed == null) {
            return Sides.OPEN;
        }
        return vehicle.givesWayTo(this.animal) ? this.pushed : Sides.WALL;
    }

    /** The ids of the vehicles that stand near a cell now, with one entity search per tick. */
    private static IntList idsNear(ServerLevel level, long cell) {
        OfLevel known = OF_LEVELS.computeIfAbsent(level, key -> new OfLevel());
        if (known.tick != level.getGameTime()) {
            known.tick = level.getGameTime();
            known.cells.clear();
        }
        IntList ids = known.cells.get(cell);
        if (ids == null) {
            ids = find(level, cell);
            known.cells.put(cell, ids);
        }
        return ids;
    }

    private static IntList find(ServerLevel level, long cell) {
        double x = (double) ChunkPos.getX(cell) * CELL_BLOCKS;
        double z = (double) ChunkPos.getZ(cell) * CELL_BLOCKS;
        AABB area =
                new AABB(x, level.getMinY(), z, x + CELL_BLOCKS, level.getMaxY(), z + CELL_BLOCKS)
                        .inflate(LOOK_BLOCKS);
        IntList ids = new IntArrayList();
        for (Entity vehicle : level.getEntities((Entity) null, area, ParkedVehicles::isStanding)) {
            ids.add(vehicle.getId());
        }
        return ids;
    }

    private static boolean isStanding(Entity entity) {
        return entity instanceof ParkVehicle vehicle && vehicle.isStanding();
    }

    private static long cellAt(double x, double z) {
        return ChunkPos.pack(
                Math.floorDiv(Mth.floor(x), CELL_BLOCKS), Math.floorDiv(Mth.floor(z), CELL_BLOCKS));
    }
}
