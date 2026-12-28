package net.dumbcode.projectnublar.entity.vehicle;

import java.util.List;
import net.dumbcode.projectnublar.platform.Services;
import net.dumbcode.projectnublar.registry.TagInit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.CollisionGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * What a vehicle breaks on its way. A fast one breaks the leaves and vines ahead of it, and they
 * cost it some speed. Leaves that a player has placed stay. A log stops the vehicle as any block
 * does, and leaves behind a wall stay. A vehicle of any speed breaks the lily pads that it goes
 * through; they never carry it. What the driver may not break stays.
 */
public final class VehicleFoliage {
    /** The most blocks that one vehicle breaks in a tick. */
    private static final int MOST_PER_TICK = 32;

    /**
     * The server breaks what a vehicle reaches within this many ticks. So the way is free when the
     * driver's client gets there, also with a slow connection.
     */
    private static final double TICKS_AHEAD = 10.0;

    /**
     * The client looks this much further ahead than the server breaks, in blocks. Closer to the car
     * the leaves are gone before they could slow it.
     */
    private static final double SEEN_AHEAD = 2.0;

    /**
     * The way ahead is looked at for a wall along so many lines, from the one side of a vehicle to
     * the other. They are less than one block apart, so no gap of a block is missed.
     */
    private static final int LINES = 5;

    /** The lines are this far inside the sides: a wall that a car drives along is not ahead. */
    private static final double LINE_INSET = 0.05;

    /** The way between two looks along a line, in blocks. */
    private static final double LINE_STEP = 0.25;

    private static final double ROUNDING = 1.0E-6;

    private static final double TICKS_PER_SECOND = 20.0;

    private VehicleFoliage() {
        throw new AssertionError("No instances");
    }

    /**
     * Breaks the lily pads in a vehicle, and the leaves ahead of one that a player with a client
     * drives. Server side, once per tick.
     *
     * @param vehicle the vehicle
     */
    public static void tick(VehicleEntity vehicle) {
        if (!(vehicle.level() instanceof ServerLevel level)) {
            return;
        }
        ServerPlayer driver = vehicle.driver() instanceof ServerPlayer player ? player : null;
        Way way = vehicle.terrain.leaves;
        if (vehicle.terrain.isAtCover) {
            vehicle.terrain.isAtCover = false;
            way.search(vehicle, 0.0, MOST_PER_TICK, true);
            breakFound(vehicle, way, level, driver);
        }
        double speed = VehicleMoveCheck.lastSpeed(vehicle);
        if (driver != null && speed > vehicle.kind().handling().hits().foliageBreakSpeed()) {
            way.search(vehicle, speed / TICKS_PER_SECOND * TICKS_AHEAD, MOST_PER_TICK, false);
            breakFound(vehicle, way, level, driver);
        }
    }

    /** Breaks what a search has found, with its drops. With no player it asks nobody, as a boat. */
    private static void breakFound(
            VehicleEntity vehicle, Way way, ServerLevel level, @Nullable ServerPlayer driver) {
        for (int i = 0; i < way.found; i++) {
            BlockPos pos = BlockPos.of(way.cells[i]);
            BlockState state = level.getBlockState(pos);
            // A vine is gone when the leaf above it breaks first.
            if (way.looksFor(state) && (driver == null || mayBreak(driver, level, pos, state))) {
                level.destroyBlock(pos, true, driver == null ? vehicle : driver);
            }
        }
    }

    /** Asks everything that a player's own hand would be asked. */
    private static boolean mayBreak(
            ServerPlayer driver, ServerLevel level, BlockPos pos, BlockState state) {
        return driver.mayInteract(level, pos)
                && !driver.blockActionRestricted(level, pos, driver.gameMode())
                && Services.PLATFORM.firePlayerBlockBreak(level, driver, pos, state);
    }

    /**
     * Returns whether a car drives into leaves or vines that it breaks, with no wall before them.
     * The side that runs it asks this for a car with a player's client.
     *
     * @param vehicle the vehicle
     * @param speed its speed in blocks per second
     */
    static boolean isAhead(VehicleEntity vehicle, double speed) {
        Way way = vehicle.terrain.leaves;
        way.search(vehicle, speed / TICKS_PER_SECOND * TICKS_AHEAD + SEEN_AHEAD, 1, false);
        return way.found > 0;
    }

    /** Leaves that a player has placed say so. Vines and the like count as natural. */
    private static boolean isBreakable(BlockState state) {
        return (state.is(BlockTags.LEAVES) || state.is(VehicleInit.VEHICLE_BREAKABLE))
                && !(state.hasProperty(LeavesBlock.PERSISTENT)
                        && state.getValue(LeavesBlock.PERSISTENT));
    }

    /**
     * Returns how far a car can go along one line until something is there that it cannot climb. It
     * climbs ledges of one block one after another, so a hill or a stair is no wall. Leaves that it
     * breaks are none either.
     *
     * @param level the level; where it is not loaded there is no wall
     * @param from the start of the line, as high as the car stands
     * @param aheadX the direction of the line, one block long
     * @param aheadZ the direction of the line
     * @param height the height of the car, in blocks
     * @param farthest how far to look, in blocks
     * @return the way in blocks, or infinity when there is no wall
     */
    static double wayToAWall(
            CollisionGetter level,
            Vec3 from,
            double aheadX,
            double aheadZ,
            double height,
            double farthest) {
        BlockPos.MutableBlockPos cell = new BlockPos.MutableBlockPos();
        double floor = from.y;
        for (double way = 0.0; way <= farthest; way += LINE_STEP) {
            int x = Mth.floor(from.x + way * aheadX);
            int z = Mth.floor(from.z + way * aheadZ);
            if (way > 0.0 && x == cell.getX() && z == cell.getZ()) {
                continue;
            }
            cell.set(x, 0, z);
            double top = solidTop(level, cell, floor, floor + height);
            if (top > floor + VehicleSpec.STEP_HEIGHT + ROUNDING) {
                return way;
            }
            // Where the ground falls the car can be higher than it: the last height counts.
            floor = Math.max(floor, top);
        }
        return Double.POSITIVE_INFINITY;
    }

    /** Returns the top of the highest thing in a block column that stops a car, or -infinity. */
    private static double solidTop(
            CollisionGetter level, BlockPos.MutableBlockPos cell, double bottom, double top) {
        BlockGetter chunk =
                level.getChunkForCollisions(
                        SectionPos.blockToSectionCoord(cell.getX()),
                        SectionPos.blockToSectionCoord(cell.getZ()));
        if (chunk == null) {
            return Double.NEGATIVE_INFINITY;
        }
        int lowest = Mth.floor(bottom);
        for (int y = Mth.ceil(top) - 1; y >= lowest; y--) {
            BlockState state = chunk.getBlockState(cell.setY(y));
            if (!state.isAir() && !isBreakable(state)) {
                VoxelShape shape = state.getCollisionShape(chunk, cell);
                if (!shape.isEmpty()) {
                    return y + shape.max(Direction.Axis.Y);
                }
            }
        }
        return Double.NEGATIVE_INFINITY;
    }

    /** The breakable blocks in the way of one vehicle, the nearest first. One object is reused. */
    static final class Way {
        private final long[] cells = new long[MOST_PER_TICK];
        private final double[] distances = new double[MOST_PER_TICK];
        private final BlockPos.MutableBlockPos cell = new BlockPos.MutableBlockPos();
        private int found;

        /** How many blocks are enough. */
        private int most;

        /** Whether it looks for lily pads and not for leaves. */
        private boolean forCovers;

        /** The vehicle on the deck: this one meets the leaves up to the top of that one. */
        private VehicleLashing.@Nullable Loaded loaded;

        /** The way by which each section is grown to the front, in blocks. */
        private double ahead;

        /** How far a block reaches from its middle along the vehicle, and across it, in blocks. */
        private double half;

        /**
         * Looks through the solid sections of a vehicle, each grown to the front by a way.
         *
         * @param wayAhead the way in blocks
         * @param enough the number of blocks that are enough
         * @param covers whether to look for lily pads, else for leaves and vines
         */
        private void search(VehicleEntity vehicle, double wayAhead, int enough, boolean covers) {
            found = 0;
            forCovers = covers;
            loaded = VehicleLashing.loaded(vehicle);
            most = enough;
            ahead = wayAhead;
            VehicleSpec spec = vehicle.spec();
            float yaw = vehicle.getYRot();
            double radians = Math.toRadians(yaw);
            half = (Math.abs(Math.cos(radians)) + Math.abs(Math.sin(radians))) / 2.0;
            VehicleSpec.Section widest = spec.sections().getFirst();
            double aside = Math.abs(widest.left()) + widest.size() / 2.0;

            double from = spec.tail();
            double to = spec.nose() + ahead;
            double middleX = vehicle.getX() + VehicleSpec.offsetX((from + to) / 2.0, 0.0, yaw);
            double middleZ = vehicle.getZ() + VehicleSpec.offsetZ((from + to) / 2.0, 0.0, yaw);
            double alongX = (to - from) / 2.0 * Math.abs(Math.sin(radians));
            double alongZ = (to - from) / 2.0 * Math.abs(Math.cos(radians));
            double reachX = alongX + aside * Math.abs(Math.cos(radians));
            double reachZ = alongZ + aside * Math.abs(Math.sin(radians));
            for (int x = Mth.floor(middleX - reachX); x <= Mth.floor(middleX + reachX); x++) {
                for (int z = Mth.floor(middleZ - reachZ); z <= Mth.floor(middleZ + reachZ); z++) {
                    double offX = x + 0.5 - vehicle.getX();
                    double offZ = z + 0.5 - vehicle.getZ();
                    double forward = VehicleSpec.forwardOf(offX, offZ, yaw);
                    if (Math.abs(VehicleSpec.leftOf(offX, offZ, yaw)) < aside + half
                            && forward + half > from
                            && forward - half < to) {
                        searchColumn(vehicle, x, z, forward);
                    }
                }
            }
            if (!covers && found > 0) {
                dropBehind(wayToTheWall(vehicle, distances[found - 1]));
            }
        }

        /**
         * Returns how far the nose can go until a wall stops the whole width of a vehicle. When one
         * line is free there is no wall: past a trunk the car can still slide or steer.
         *
         * @param farthest how far to look, in blocks
         * @return the way in blocks, or infinity
         */
        private double wayToTheWall(VehicleEntity vehicle, double farthest) {
            VehicleSpec spec = vehicle.spec();
            float yaw = vehicle.getYRot();
            double aheadX = VehicleSpec.offsetX(1.0, 0.0, yaw);
            double aheadZ = VehicleSpec.offsetZ(1.0, 0.0, yaw);
            double height = loaded == null ? 0.0 : loaded.top();
            for (int i = 0; i < spec.sections().size(); i++) {
                height = Math.max(height, spec.sections().get(i).top(vehicle.coversRiders()));
            }
            double side = spec.bodyWidth() / 2.0 - LINE_INSET;
            double way = 0.0;
            for (int line = 0; line < LINES && way < Double.POSITIVE_INFINITY; line++) {
                double left = side * (2.0 * line / (LINES - 1) - 1.0);
                double x = vehicle.getX() + VehicleSpec.offsetX(spec.nose(), left, yaw);
                double z = vehicle.getZ() + VehicleSpec.offsetZ(spec.nose(), left, yaw);
                Vec3 nose = new Vec3(x, vehicle.getY(), z);
                double free = wayToAWall(vehicle.level(), nose, aheadX, aheadZ, height, farthest);
                way = Math.max(way, free);
            }
            return way;
        }

        /** Forgets every block that begins behind a wall. */
        private void dropBehind(double wayToTheWall) {
            while (found > 0 && distances[found - 1] - half > wayToTheWall) {
                found--;
            }
        }

        private boolean looksFor(BlockState state) {
            return forCovers ? state.is(TagInit.THIN_WATER_COVER) : isBreakable(state);
        }

        /** Looks through the part of a block column that the sections pass through. */
        private void searchColumn(VehicleEntity vehicle, int x, int z, double forward) {
            double bottom = Double.POSITIVE_INFINITY;
            double top = Double.NEGATIVE_INFINITY;
            List<VehicleSpec.Section> sections = vehicle.spec().sections();
            for (int i = 0; i < sections.size(); i++) {
                VehicleSpec.Section section = sections.get(i);
                double back = forward - section.forward();
                double reach = section.size() / 2.0 + half;
                if (back > -reach && back < reach + ahead) {
                    bottom = Math.min(bottom, section.bottom(true));
                    top = Math.max(top, section.top(vehicle.coversRiders()));
                }
            }
            if (loaded != null
                    && forward + half > loaded.rear()
                    && forward - half < loaded.front() + ahead) {
                top = Math.max(top, loaded.top());
            }

            Level level = vehicle.level();
            BlockGetter chunk =
                    level.getChunkForCollisions(
                            SectionPos.blockToSectionCoord(x), SectionPos.blockToSectionCoord(z));
            if (chunk == null) {
                return;
            }
            double distance = Math.max(0.0, forward - vehicle.spec().nose());
            cell.set(x, 0, z);
            searchBetween(chunk, vehicle.getY() + bottom, vehicle.getY() + top, distance);
        }

        /**
         * Looks through the blocks of the column of {@link #cell} between two heights. At the last
         * edge of a vehicle the rounding can say that it reaches a column that no section covers.
         * The bottom is above the top then, both are infinite, and there is nothing to look at.
         */
        void searchBetween(BlockGetter blocks, double bottom, double top, double distance) {
            if (bottom > top) {
                return;
            }
            int highest = Mth.ceil(top) - 1;
            for (int y = Mth.floor(bottom); y <= highest; y++) {
                if (looksFor(blocks.getBlockState(cell.setY(y)))) {
                    add(cell.asLong(), distance);
                }
            }
        }

        /** Keeps a block when it is one of the nearest. */
        private void add(long pos, double distance) {
            int place = found;
            while (place > 0 && distances[place - 1] > distance) {
                place--;
            }
            if (place >= most) {
                return;
            }
            int last = Math.min(found, most - 1);
            for (int i = last; i > place; i--) {
                cells[i] = cells[i - 1];
                distances[i] = distances[i - 1];
            }
            cells[place] = pos;
            distances[place] = distance;
            found = Math.min(found + 1, most);
        }
    }
}
