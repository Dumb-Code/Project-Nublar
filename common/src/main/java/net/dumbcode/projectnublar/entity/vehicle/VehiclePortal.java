package net.dumbcode.projectnublar.entity.vehicle;

import it.unimi.dsi.fastutil.longs.Long2DoubleLinkedOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2DoubleMap;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.entity.vehicle.rule.CarSpace;
import net.dumbcode.projectnublar.entity.vehicle.rule.Footprint;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * Takes a vehicle through a portal with its riders and goods, as vanilla does with a boat, and lets
 * it come out where the whole vehicle has room. Without such a place it stays where it is.
 *
 * <p>Vanilla finds the portal, the exit and the exit's place, and it carries everything over. Only
 * the free place is this class's own work: {@link #waits} keeps the exit that vanilla found, and
 * {@link #tick} looks for the place and sends the vehicle, in the same tick when the world at the
 * exit is loaded. A vehicle that a command sends to another level takes no part in this. Server
 * thread only.
 */
public final class VehiclePortal {
    /** As a boat, also with nobody in it: vanilla gives other empty entities 300 ticks. */
    static final int COOLDOWN_TICKS = 10;

    /** The vehicle comes out at most this far from vanilla's place, in blocks. */
    private static final int FLAT_REACH = 16;

    /** The same upward and downward. */
    private static final int HEIGHT_REACH = 8;

    /** Each wheel has ground at most this far below it, so that no vehicle hangs over a drop. */
    private static final int DROP_UNDER_WHEEL = 3;

    /** Water may stand this many blocks deep around a vehicle and over the ground of a wheel. */
    private static final int WADING_DEPTH = 1;

    /** How far the head of a rider is above his seat cushion, and how wide it is, in blocks. */
    private static final double HEAD_ABOVE_SEAT = 1.2;

    private static final double HEAD_WIDTH = 0.6;

    /**
     * Vehicles that are parked at the exit come from the disk one or two ticks after their chunk,
     * on a slow disk later. The trip waits for them. A vehicle that has driven out of its portal
     * does not wait longer than this, in ticks.
     */
    private static final int WAIT_OUTSIDE_TICKS = 20;

    /** Further than this from where it met the portal a vehicle has driven on, in blocks. */
    private static final double DRIVEN_ON_BLOCKS = 1.0;

    /** The ticket that keeps the exit loaded lasts 300 ticks, so a long wait asks for it again. */
    private static final int LOAD_AGAIN_TICKS = 200;

    /** Two places this close are the same one, in blocks. */
    private static final double SAME_PLACE = 1.0E-6;

    /** The turns from vanilla's exit yaw. With places equally near the first one counts. */
    private static final float[] TURNS = {0.0F, 90.0F, 270.0F, 180.0F};

    private VehiclePortal() {
        throw new AssertionError("No instances");
    }

    // ---- The trip ----

    /**
     * Decides what a teleport of a vehicle is. The way through a portal waits for {@link #tick},
     * which finds the place first. Every other teleport goes on as vanilla wants it.
     *
     * @param vehicle the vehicle, before anything has changed
     * @param way where vanilla wants to put it
     * @return true when the vehicle does not go now
     */
    static boolean waits(VehicleEntity vehicle, TeleportTransition way) {
        State state = vehicle.portal;
        if (state.atPortal) {
            state.exit = way;
            state.metAt = vehicle.position();
            state.waitedTicks = 0;
            return true;
        }
        state.exit = null;
        state.riders = vehicle.getPassengers();
        vehicle.travelling = true;
        return false;
    }

    /**
     * Ends a teleport of any kind, also one that has failed: the vehicle has its body at once at
     * the new place, and a rider who did not come along is out of it.
     *
     * @param vehicle the vehicle that was teleported; in another level it is removed now
     * @param arrived the vehicle at its new place, or null when it did not go
     */
    static void arrive(VehicleEntity vehicle, @Nullable Entity arrived) {
        List<Entity> riders = vehicle.portal.riders;
        vehicle.portal.riders = List.of();
        vehicle.travelling = false;

        VehicleEntity now = arrived instanceof VehicleEntity there ? there : vehicle;
        if (now.level() instanceof ServerLevel level && level.getEntity(now.getId()) == now) {
            // Another mod can keep it out of the level; a body with no vehicle would stay for ever.
            now.ensureSections();
        }
        for (Entity rider : riders) {
            if (rider.getVehicle() != now) {
                leaveBehind(now, rider);
            }
        }
    }

    /** Another mod can keep a rider from the trip. For him it is as if he had got out. */
    private static void leaveBehind(VehicleEntity vehicle, Entity rider) {
        int seat = vehicle.savedSeats.seatOf(rider.getUUID());
        VehicleRiders.gotOut(vehicle, rider, seat);
        vehicle.savedSeats.forget(rider.getUUID());
        if (seat != SavedSeats.NONE && vehicle.riderId(seat) == rider.getId()) {
            vehicle.setRider(seat, null);
        }
    }

    /**
     * Sends a vehicle that has met a portal through it. Server side, once per tick. After it the
     * vehicle may be removed: another one stands in the other dimension.
     *
     * @param vehicle the vehicle
     */
    public static void tick(VehicleEntity vehicle) {
        State state = vehicle.portal;
        TeleportTransition exit = state.exit;
        if (exit == null) {
            return;
        }
        if (state.waitedTicks % LOAD_AGAIN_TICKS == 0) {
            loadAround(exit);
        }
        if (!areEntitiesLoaded(exit)) {
            // Nobody knows yet what stands there, so the vehicle never goes now.
            state.waitedTicks++;
            boolean drivenOn = !vehicle.position().closerThan(state.metAt, DRIVEN_ON_BLOCKS);
            if (!waitsOn(state.waitedTicks, vehicle.isOnPortalCooldown(), drivenOn)) {
                state.exit = null;
            }
            return;
        }

        state.exit = null;
        // Anew, because the wait may have used it up: it goes along, and the vehicle can come out
        // in the other portal.
        vehicle.setPortalCooldown();
        if (hasCopyBehind(vehicle, exit)) {
            return;
        }
        Place place = findPlace(vehicle, exit);
        if (place == null) {
            for (Entity rider : vehicle.getPassengers()) {
                if (rider instanceof Player player) {
                    VehicleBuild.tellNoRoom(player);
                }
            }
            return;
        }
        travel(vehicle, exit, place);
    }

    /**
     * Returns whether a trip still waits for what stands at the exit.
     *
     * @param waitedTicks for how long it has waited
     * @param isAtPortal whether the vehicle is in its portal or was there a moment ago: vanilla
     *     starts the cooldown anew in each tick in which it is there
     * @param drivenOn whether it is somewhere else than where it met the portal
     */
    static boolean waitsOn(int waitedTicks, boolean isAtPortal, boolean drivenOn) {
        return isAtPortal || !drivenOn || waitedTicks < WAIT_OUTSIDE_TICKS;
    }

    /** Vanilla carries the vehicle over; it stands at rest at its new place. */
    private static void travel(VehicleEntity vehicle, TeleportTransition exit, Place place) {
        // Before the trip: vanilla puts the riders out for it, and they must read the text too.
        VehicleWinch.goesAway(vehicle);
        VehicleLashing.setDown(vehicle);
        // Vanilla adds the old pitch to that of the exit, and the vehicle may be in a jump.
        vehicle.setXRot(0.0F);
        Entity arrived =
                vehicle.teleport(
                        exit.withPosition(place.position())
                                .withRotation(exit.yRot() + place.turn(), exit.xRot()));
        if (arrived instanceof VehicleEntity there) {
            VehicleDrive.corrected(there);
            // The server's guard starts from here: it must know that this is ground.
            there.setOnGround(true);
        }
    }

    // ---- The world at the exit ----

    /**
     * Loads the chunks in which the place can be, at most nine. Vanilla does the same when it makes
     * a portal. The ticket keeps them while the trip waits.
     */
    private static void loadAround(TeleportTransition exit) {
        ServerLevel level = exit.newLevel();
        ChunkPos middle = ChunkPos.containing(BlockPos.containing(exit.position()));
        level.getChunkSource().addTicketWithRadius(TicketType.PORTAL, middle, 1);
        for (int x = middle.x() - 1; x <= middle.x() + 1; x++) {
            for (int z = middle.z() - 1; z <= middle.z() + 1; z++) {
                level.getChunk(x, z);
            }
        }
    }

    private static boolean areEntitiesLoaded(TeleportTransition exit) {
        ServerLevel level = exit.newLevel();
        ChunkPos middle = ChunkPos.containing(BlockPos.containing(exit.position()));
        for (int x = middle.x() - 1; x <= middle.x() + 1; x++) {
            for (int z = middle.z() - 1; z <= middle.z() + 1; z++) {
                if (!level.areEntitiesLoaded(ChunkPos.pack(x, z))) {
                    return false;
                }
            }
        }
        return true;
    }

    /**
     * Returns whether the same vehicle is on the other side already, and says so in the log. A
     * crash between the saves of two levels can leave such a copy. The level would take no second
     * one, and the vehicle that arrives would be gone with its goods.
     */
    private static boolean hasCopyBehind(VehicleEntity vehicle, TeleportTransition exit) {
        if (exit.newLevel() == vehicle.level()) {
            return false;
        }
        Entity copy = exit.newLevel().getEntity(vehicle.getUUID());
        if (copy == null) {
            return false;
        }
        Constants.LOG.warn(
                "Vehicle {} at {} in {} stays before its portal: a copy of it stands at {} in {}."
                        + " One of the two must go",
                vehicle.getUUID(),
                vehicle.blockPosition().toShortString(),
                vehicle.level().dimension().identifier(),
                copy.blockPosition().toShortString(),
                exit.newLevel().dimension().identifier());
        return true;
    }

    /** Returns the nearest place at an exit where the finished vehicle has room, or null. */
    private static @Nullable Place findPlace(VehicleEntity vehicle, TeleportTransition exit) {
        ServerLevel level = exit.newLevel();
        Vec3 middle = exit.position();
        float yaw =
                exit.relatives().contains(Relative.Y_ROT)
                        ? vehicle.getYRot() + exit.yRot()
                        : exit.yRot();
        ExitBlocks blocks = new ExitBlocks(middle);
        blocks.read(level, CollisionContext.of(vehicle));
        closeOtherVehicles(blocks, level, vehicle);
        int ceiling = level.getMinY() + level.getLogicalHeight();
        // From under the roof of the Nether no vehicle comes out on top of it.
        double highestTop = middle.y < ceiling ? ceiling : Double.POSITIVE_INFINITY;
        return nearestPlace(
                blocks,
                stances(vehicle.spec(), vehicle.variation(), middle, yaw),
                middle,
                highestTop,
                place -> fits(vehicle, level, place, yaw));
    }

    private static boolean fits(VehicleEntity vehicle, ServerLevel level, Place place, float yaw) {
        Vec3 at = place.position();
        return VehicleMover.fits(
                level,
                vehicle.kind(),
                vehicle.variation(),
                vehicle,
                at.x,
                at.y,
                at.z,
                yaw + place.turn());
    }

    private static void closeOtherVehicles(
            ExitBlocks blocks, ServerLevel level, VehicleEntity vehicle) {
        AABB area = blocks.area();
        for (VehicleEntity other : level.getEntitiesOfClass(VehicleEntity.class, area)) {
            // One that was loaded in this tick has no sections yet.
            other.ensureSections();
        }
        for (VehicleSectionEntity section :
                level.getEntitiesOfClass(VehicleSectionEntity.class, area)) {
            if (section.parent() != null && section.parent() != vehicle) {
                blocks.close(section.getBoundingBox());
            }
        }
    }

    // ---- The search ----

    /**
     * A place at which a vehicle comes out.
     *
     * @param position the place of the vehicle
     * @param turn the turn from vanilla's exit yaw, in degrees
     */
    record Place(Vec3 position, float turn) {}

    /**
     * A way from vanilla's place along the ground.
     *
     * @param stances the vehicle at the end of the way, at each yaw
     * @param x whole blocks to the east; the shift of the stances comes on top
     * @param z whole blocks to the south, in the same way
     * @param squared the square of the whole way
     * @param ahead how far the way goes ahead, as vanilla's exit yaw looks
     */
    private record Way(List<Stance> stances, int x, int z, double squared, double ahead) {}

    /**
     * Returns the nearest place where a vehicle has room and stands with ground under each wheel.
     * It asks {@code isFree} only for a place that is nearer than each one before.
     *
     * @param blocks the world at the exit
     * @param stances what {@link #stances} returns
     * @param middle vanilla's place
     * @param highestTop the height that no part of the vehicle may pass
     * @param isFree has the last word on a place
     */
    static @Nullable Place nearestPlace(
            ExitBlocks blocks,
            List<Stance> stances,
            Vec3 middle,
            double highestTop,
            Predicate<Place> isFree) {
        Place best = null;
        double nearest = Double.POSITIVE_INFINITY;
        for (Way way : nearToFar(stances)) {
            if (way.squared() >= nearest) {
                break;
            }
            for (Stance stance : way.stances()) {
                if (!blocks.covers(stance, way.x(), way.z())) {
                    continue;
                }
                long floors = blocks.floors(stance, way.x(), way.z());
                while (floors != 0L) {
                    int cell = Long.numberOfTrailingZeros(floors);
                    floors &= floors - 1L;
                    double y = blocks.floorHeight(stance, way.x(), way.z(), cell);
                    double rise = y - middle.y;
                    double distance = way.squared() + rise * rise;
                    if (Math.abs(rise) > HEIGHT_REACH
                            || distance >= nearest
                            || y + stance.highest > highestTop
                            || !blocks.hasRoom(stance, way.x(), way.z(), cell, y)) {
                        continue;
                    }
                    Place place =
                            new Place(
                                    new Vec3(
                                            middle.x + stance.shiftX + way.x(),
                                            y,
                                            middle.z + stance.shiftZ + way.z()),
                                    stance.turn);
                    if (isFree.test(place)) {
                        best = place;
                        nearest = distance;
                    }
                }
            }
        }
        return best;
    }

    /** Returns each way in reach, the shortest first; of equal ones the one ahead comes first. */
    private static List<Way> nearToFar(List<Stance> stances) {
        List<Way> ways = new ArrayList<>();
        for (int first = 0; first < stances.size(); first += TURNS.length) {
            addWays(ways, stances.subList(first, first + TURNS.length));
        }
        ways.sort(
                Comparator.comparingDouble(Way::squared)
                        .thenComparing(Comparator.comparingDouble(Way::ahead).reversed()));
        return ways;
    }

    /** Adds each way in reach that ends at one part of a block. */
    private static void addWays(List<Way> ways, List<Stance> turned) {
        Stance first = turned.getFirst();
        double aheadX = VehicleSpec.offsetX(1.0, 0.0, first.yaw);
        double aheadZ = VehicleSpec.offsetZ(1.0, 0.0, first.yaw);
        // One block more on each side: the shift can bring such a way back into reach.
        for (int x = -FLAT_REACH - 1; x <= FLAT_REACH + 1; x++) {
            for (int z = -FLAT_REACH - 1; z <= FLAT_REACH + 1; z++) {
                double east = x + first.shiftX;
                double south = z + first.shiftZ;
                double squared = east * east + south * south;
                if (squared <= FLAT_REACH * FLAT_REACH) {
                    ways.add(new Way(turned, x, z, squared, east * aheadX + south * aheadZ));
                }
            }
        }
    }

    /**
     * Returns the finished vehicle at each of the four yaws, and for each of them at vanilla's own
     * part of a block, on the edge of a block and in the middle of one. A truck is 3.63 blocks
     * wide, so between two walls 4 blocks apart it has room only when it stands in their middle.
     * The four yaws at one part of a block come one after the other, vanilla's own yaw first.
     *
     * @param spec the measures of the vehicle
     * @param variation its variation, from 1
     * @param middle vanilla's place
     * @param yaw vanilla's yaw
     */
    static List<Stance> stances(VehicleSpec spec, int variation, Vec3 middle, float yaw) {
        List<Stance> stances = new ArrayList<>();
        for (double shiftX : shifts(middle.x)) {
            for (double shiftZ : shifts(middle.z)) {
                for (float turn : TURNS) {
                    stances.add(new Stance(spec, variation, middle, shiftX, shiftZ, yaw, turn));
                }
            }
        }
        return stances;
    }

    /**
     * Returns the ways from a coordinate to the places in a block that count, each at most half a
     * block long: 0 for its own place, then the nearest edge and the middle of its block.
     */
    private static List<Double> shifts(double coordinate) {
        List<Double> shifts = new ArrayList<>();
        shifts.add(0.0);
        double toEdge = Math.rint(coordinate) - coordinate;
        if (Math.abs(toEdge) > SAME_PLACE) {
            shifts.add(toEdge);
        }
        double toMiddle = Math.floor(coordinate) + 0.5 - coordinate;
        if (Math.abs(toMiddle) > SAME_PLACE) {
            shifts.add(toMiddle);
        }
        return shifts;
    }

    /**
     * The block columns that a vehicle covers at one yaw, when it stands at vanilla's place or at
     * most half a block beside it along each axis. All other places are whole blocks away from
     * there, so the columns there are the same ones, moved.
     */
    static final class Stance {
        private final float yaw;
        private final float turn;

        /** The way from vanilla's place. */
        private final double shiftX;

        private final double shiftZ;

        /** The columns, from the nose to the tail, and how high the vehicle is in each. */
        private final int[] x;

        private final int[] z;
        private final double[] height;
        private final double highest;

        /** The columns under the wheels. */
        private final int[] wheelX;

        private final int[] wheelZ;

        private Stance(
                VehicleSpec spec,
                int variation,
                Vec3 vanillasPlace,
                double shiftX,
                double shiftZ,
                float exitYaw,
                float turn) {
            this.yaw = exitYaw + turn;
            this.turn = turn;
            this.shiftX = shiftX;
            this.shiftZ = shiftZ;

            Vec3 middle = vanillasPlace.add(shiftX, 0.0, shiftZ);
            Long2DoubleMap columns = columns(spec, variation, middle, yaw);
            x = columns.keySet().longStream().mapToInt(ChunkPos::getX).toArray();
            z = columns.keySet().longStream().mapToInt(ChunkPos::getZ).toArray();
            height = columns.values().toDoubleArray();
            highest = Arrays.stream(height).max().orElseThrow();

            int wheels = spec.wheelCount();
            wheelX = new int[wheels];
            wheelZ = new int[wheels];
            for (int wheel = 0; wheel < wheels; wheel++) {
                double forward = spec.wheelForward()[wheel];
                double left = spec.wheelLeft()[wheel];
                wheelX[wheel] = Mth.floor(middle.x + VehicleSpec.offsetX(forward, left, yaw));
                wheelZ[wheel] = Mth.floor(middle.z + VehicleSpec.offsetZ(forward, left, yaw));
            }
        }

        /**
         * Takes the boxes of {@link VehicleMover#fits}, and one more for the head of a rider on
         * each seat, whether somebody sits there or not: over an open roof a head is higher than
         * the solid body, and a rider with his head in a block chokes.
         */
        private static Long2DoubleMap columns(
                VehicleSpec spec, int variation, Vec3 middle, float yaw) {
            int boxes =
                    Footprint.boxesAlong(spec.length()) * Footprint.boxesAlong(spec.bodyWidth());
            double[] east = new double[boxes];
            double[] south = new double[boxes];
            double[] left = new double[boxes];
            double[] forward = new double[boxes];
            Footprint.boxes(spec.length(), spec.bodyWidth(), spec.nose(), yaw, east, south);
            Footprint.boxes(spec.length(), spec.bodyWidth(), spec.nose(), 0.0, left, forward);

            boolean closedRoof = spec.closedRoof(variation, spec.allParts());
            Long2DoubleMap columns = new Long2DoubleLinkedOpenHashMap();
            for (int box = 0; box < boxes; box++) {
                cover(
                        columns,
                        middle.x + east[box],
                        middle.z + south[box],
                        Footprint.BOX_SIZE,
                        spec.topAt(forward[box], closedRoof));
            }
            for (int seat = 0; seat < spec.seats().size(); seat++) {
                VehicleSpec.Point cushion = spec.seats().get(seat);
                cover(
                        columns,
                        middle.x + VehicleSpec.offsetX(cushion.forward(), cushion.left(), yaw),
                        middle.z + VehicleSpec.offsetZ(cushion.forward(), cushion.left(), yaw),
                        HEAD_WIDTH,
                        spec.seatUp(seat, variation) + HEAD_ABOVE_SEAT);
            }
            return columns;
        }

        /** Makes each column that a box is in as high as that box. */
        private static void cover(
                Long2DoubleMap columns, double boxX, double boxZ, double width, double top) {
            double reach = width / 2.0 - CarSpace.EDGE;
            for (int x = Mth.floor(boxX - reach); x <= Mth.floor(boxX + reach); x++) {
                for (int z = Mth.floor(boxZ - reach); z <= Mth.floor(boxZ + reach); z++) {
                    columns.mergeDouble(ChunkPos.pack(x, z), top, Math::max);
                }
            }
        }
    }

    /**
     * The blocks around an exit, read once, so that thousands of places can be asked in little
     * time. It has one cell per block. A block that is not a whole one across, such as a fence,
     * counts as whole across: a place beside it can be refused, but none in it is taken.
     */
    static final class ExitBlocks {
        /** The highest and the lowest cell are this far from vanilla's place. */
        private static final int CELLS_DOWN = HEIGHT_REACH + DROP_UNDER_WHEEL + 1;

        private static final int CELLS_UP = HEIGHT_REACH + 5;
        private static final int CELLS = CELLS_DOWN + CELLS_UP + 1;

        /** Three chunks. */
        private static final int WIDTH = 3 * SectionPos.SECTION_SIZE;

        private final int minX;
        private final int minY;
        private final int minZ;

        /** Cells with something solid in them, one bit per cell of a column, the lowest first. */
        private final long[] solid = new long[WIDTH * WIDTH];

        /** Solid cells with a flat top on which a vehicle can stand. */
        private final long[] floor = new long[WIDTH * WIDTH];

        /** Cells that no vehicle may touch: lava, another vehicle, a chunk that is not loaded. */
        private final long[] closed = new long[WIDTH * WIDTH];

        private final long[] water = new long[WIDTH * WIDTH];

        /** Between which heights a solid cell is solid, from the bottom of the cell. */
        private final float[] bottom = new float[WIDTH * WIDTH * CELLS];

        private final float[] top = new float[WIDTH * WIDTH * CELLS];

        /**
         * Makes a world with nothing in it.
         *
         * @param middle vanilla's place
         */
        ExitBlocks(Vec3 middle) {
            ChunkPos chunk = ChunkPos.containing(BlockPos.containing(middle));
            minX = chunk.getMinBlockX() - SectionPos.SECTION_SIZE;
            minZ = chunk.getMinBlockZ() - SectionPos.SECTION_SIZE;
            minY = Mth.floor(middle.y) - CELLS_DOWN;
        }

        /** Returns the part of the world that this holds. */
        AABB area() {
            return new AABB(minX, minY, minZ, minX + WIDTH, minY + CELLS, minZ + WIDTH);
        }

        /** Reads all nine chunks. */
        private void read(ServerLevel level, CollisionContext context) {
            for (int x = minX; x < minX + WIDTH; x += SectionPos.SECTION_SIZE) {
                for (int z = minZ; z < minZ + WIDTH; z += SectionPos.SECTION_SIZE) {
                    BlockGetter chunk =
                            level.getChunkForCollisions(
                                    SectionPos.blockToSectionCoord(x),
                                    SectionPos.blockToSectionCoord(z));
                    readChunk(level, chunk, x, z, context);
                }
            }
        }

        /**
         * Reads one chunk.
         *
         * @param level the level
         * @param chunk the chunk in it, or null when it is not loaded
         * @param fromX its first block
         * @param fromZ its first block
         * @param context the vehicle that asks for the shapes
         */
        void readChunk(
                BlockGetter level,
                @Nullable BlockGetter chunk,
                int fromX,
                int fromZ,
                CollisionContext context) {
            BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
            for (int x = fromX; x < fromX + SectionPos.SECTION_SIZE; x++) {
                for (int z = fromZ; z < fromZ + SectionPos.SECTION_SIZE; z++) {
                    int column = column(x, z);
                    if (chunk == null) {
                        closed[column] = -1L;
                        continue;
                    }
                    for (int cell = 0; cell < CELLS; cell++) {
                        BlockState state = chunk.getBlockState(pos.set(x, minY + cell, z));
                        if (!state.isAir()) {
                            readBlock(level, pos, state, column, cell, context);
                        }
                    }
                }
            }
        }

        private void readBlock(
                BlockGetter level,
                BlockPos pos,
                BlockState state,
                int column,
                int cell,
                CollisionContext context) {
            long bit = 1L << cell;
            if (state.getFluidState().is(FluidTags.LAVA)) {
                closed[column] |= bit;
            } else if (state.getFluidState().is(FluidTags.WATER)) {
                water[column] |= bit;
            }

            VoxelShape shape = state.getCollisionShape(level, pos, context);
            if (shape.isEmpty()) {
                return;
            }
            solid[column] |= bit;
            bottom[column * CELLS + cell] = (float) shape.min(Direction.Axis.Y);
            top[column * CELLS + cell] = (float) shape.max(Direction.Axis.Y);
            if (isOneBoxAcrossTheBlock(shape)) {
                floor[column] |= bit;
            }
        }

        /** A whole block, a slab, a path: a vehicle stands on it wherever it touches it. */
        private static boolean isOneBoxAcrossTheBlock(VoxelShape shape) {
            return shape.getCoords(Direction.Axis.Y).size() == 2
                    && isWhole(shape, Direction.Axis.X)
                    && isWhole(shape, Direction.Axis.Z);
        }

        private static boolean isWhole(VoxelShape shape, Direction.Axis axis) {
            return shape.getCoords(axis).size() == 2
                    && shape.min(axis) <= 0.0
                    && shape.max(axis) >= 1.0;
        }

        /** Closes each cell that a solid thing is in. */
        void close(AABB thing) {
            int fromX = Math.max(minX, Mth.floor(thing.minX));
            int toX = Math.min(minX + WIDTH - 1, Mth.floor(thing.maxX));
            int fromZ = Math.max(minZ, Mth.floor(thing.minZ));
            int toZ = Math.min(minZ + WIDTH - 1, Mth.floor(thing.maxZ));
            int lowest = Math.max(0, Mth.floor(thing.minY) - minY);
            int highest = Math.min(CELLS - 1, Mth.floor(thing.maxY) - minY);
            if (lowest > highest) {
                return;
            }
            for (int x = fromX; x <= toX; x++) {
                for (int z = fromZ; z <= toZ; z++) {
                    closed[column(x, z)] |= cells(lowest, highest);
                }
            }
        }

        private int column(int x, int z) {
            return (x - minX) * WIDTH + z - minZ;
        }

        /** Returns the bits from one cell up to another one. */
        private static long cells(int from, int to) {
            return (-1L << from) & (-1L >>> (Long.SIZE - 1 - to));
        }

        /** Returns whether all of a vehicle at a place is over the nine chunks. */
        private boolean covers(Stance stance, int wayX, int wayZ) {
            for (int i = 0; i < stance.x.length; i++) {
                int x = stance.x[i] + wayX - minX;
                int z = stance.z[i] + wayZ - minZ;
                if (x < 0 || z < 0 || x >= WIDTH || z >= WIDTH) {
                    return false;
                }
            }
            return true;
        }

        /**
         * Returns the cells whose top can carry a vehicle at a place, one bit per cell. Where any
         * column has something in the cell above, the vehicle would be in it, so that cell is out.
         */
        private long floors(Stance stance, int wayX, int wayZ) {
            long floors = 0L;
            long taken = 0L;
            for (int i = 0; i < stance.x.length; i++) {
                int column = column(stance.x[i] + wayX, stance.z[i] + wayZ);
                floors |= floor[column];
                taken |= solid[column] | closed[column];
            }
            return floors & ~(taken >>> 1);
        }

        /** Returns the height of the highest floor in a cell under a vehicle. */
        private double floorHeight(Stance stance, int wayX, int wayZ, int cell) {
            float highest = 0.0F;
            for (int i = 0; i < stance.x.length; i++) {
                int column = column(stance.x[i] + wayX, stance.z[i] + wayZ);
                if ((floor[column] & (1L << cell)) != 0L) {
                    highest = Math.max(highest, top[column * CELLS + cell]);
                }
            }
            return minY + cell + (double) highest;
        }

        /**
         * Returns whether a vehicle that stands on a cell has room and ground under its wheels, and
         * no deep water in any place.
         */
        private boolean hasRoom(Stance stance, int wayX, int wayZ, int cell, double y) {
            double up = y - minY;
            int feet = Mth.floor(up);
            for (int i = 0; i < stance.x.length; i++) {
                int column = column(stance.x[i] + wayX, stance.z[i] + wayZ);
                double roof = up + stance.height[i];
                int head = Math.min(CELLS - 1, Mth.floor(roof - CarSpace.SKIN));
                if ((closed[column] & cells(feet, head)) != 0L
                        || (water[column] & cells(feet + WADING_DEPTH, head)) != 0L
                        || isSolidBetween(column, Math.max(0, feet - 1), head, up, roof)) {
                    return false;
                }
            }
            for (int wheel = 0; wheel < stance.wheelX.length; wheel++) {
                if (!hasGround(
                        column(stance.wheelX[wheel] + wayX, stance.wheelZ[wheel] + wayZ), cell)) {
                    return false;
                }
            }
            return true;
        }

        private boolean isSolidBetween(int column, int from, int to, double low, double high) {
            long rest = solid[column] & cells(from, to);
            while (rest != 0L) {
                int cell = Long.numberOfTrailingZeros(rest);
                rest &= rest - 1L;
                int index = column * CELLS + cell;
                if (cell + top[index] > low + CarSpace.SKIN
                        && cell + bottom[index] < high - CarSpace.SKIN) {
                    return true;
                }
            }
            return false;
        }

        /** Returns whether the first thing below a wheel is ground, near enough and no lake bed. */
        private boolean hasGround(int column, int cell) {
            long below = (solid[column] | closed[column]) & cells(0, cell);
            int first = Long.SIZE - 1 - Long.numberOfLeadingZeros(below);
            return first >= cell - DROP_UNDER_WHEEL
                    && (closed[column] & (1L << first)) == 0L
                    && Long.bitCount(water[column] & cells(first + 1, cell + 1)) <= WADING_DEPTH;
        }
    }

    /** What this class keeps for one vehicle, in the field {@code portal} of the vehicle. */
    static final class State {
        /** True while vanilla looks whether the vehicle is in a portal. */
        boolean atPortal;

        /** Where vanilla lets the vehicle out; null = it goes nowhere. */
        private @Nullable TeleportTransition exit;

        /** Where the vehicle was when it met the portal. */
        private Vec3 metAt = Vec3.ZERO;

        private int waitedTicks;

        /** Who sat in the vehicle when its present teleport began. */
        private List<Entity> riders = List.of();
    }
}
