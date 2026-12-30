package net.dumbcode.projectnublar.entity.vehicle;

import it.unimi.dsi.fastutil.doubles.DoubleList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;
import net.dumbcode.projectnublar.entity.vehicle.rule.CarSpace;
import net.dumbcode.projectnublar.entity.vehicle.rule.WinchRule;
import net.dumbcode.projectnublar.registry.TagInit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.BlockCollisions;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * Moves a whole vehicle through the world: every box of its outline stops at walls, climbs a ledge
 * and falls together with the others. Runs on the side that runs the vehicle.
 *
 * <p>Each question collects the solid things around the vehicle once, into plain numbers. {@link
 * CarSpace} does the rest.
 */
public final class VehicleMover {
    /** The outlines of each kind of vehicle; they never change. */
    private static final Map<VehicleKind, Roofs> OUTLINES = outlines();

    /**
     * The most that a vehicle with no room to turn goes to the side in one tick, in blocks. It
     * comes free of a wall with it, and nobody sees a jump.
     */
    private static final double MAX_SHIFT = 0.2;

    /**
     * How far the outline of a vehicle stands out of its sections at a slant, in blocks: 0.14 for a
     * Jeep and 0.29 for a truck. The level finds a vehicle by its sections.
     */
    private static final double OUTLINE_OVER_SECTIONS = 0.3;

    /** What lies on water is thinner than this, in blocks. Only such blocks are looked at twice. */
    private static final double THICKEST_COVER = 0.5;

    /** One set of work arrays per game thread: in single player two sides move vehicles. */
    private static final ThreadLocal<Surroundings> SURROUNDINGS =
            ThreadLocal.withInitial(Surroundings::new);

    private VehicleMover() {
        throw new AssertionError("No instances");
    }

    /** The outline of a kind of vehicle with an open and with a closed roof. */
    private record Roofs(CarSpace.Outline open, CarSpace.Outline closed) {}

    /**
     * Moves a vehicle by a step and turns it, as far as the world lets it.
     *
     * <p>The step is that of the entity's place, with the way that the turn about the rear point
     * gives that place already in it. The vehicle turns first and then moves; with no room for that
     * it moves first and then turns. With no room for that either the yaw stays as it is, and the
     * caller finds the old value in {@link VehicleEntity#getYRot}. Of the way to the side that the
     * turn would have given it makes {@link #MAX_SHIFT} at most then. A new yaw is written as it
     * was given.
     *
     * <p>A step of zero with the same yaw only looks whether the vehicle stands. Where the world is
     * not loaded yet, the vehicle waits: it does not move, not even down. A block that has come
     * into the vehicle does not hold it, so it can drive out.
     *
     * @param vehicle the vehicle
     * @param step the wanted way, in blocks
     * @param newYaw the wanted yaw; the old one stays when the vehicle has no room to turn
     * @param out takes what became of the step
     */
    public static void move(VehicleEntity vehicle, Vec3 step, float newYaw, Result out) {
        out.startAnew();
        float yaw = vehicle.getYRot();
        boolean turns = newYaw != yaw;
        if (!turns && step.x == 0.0 && step.y == 0.0 && step.z == 0.0) {
            out.turned = true;
            rest(vehicle, out);
            return;
        }

        double swingX = swingX(vehicle.spec(), yaw, newYaw);
        double swingZ = swingZ(vehicle.spec(), yaw, newYaw);
        out.wantedRearX = step.x - swingX;
        out.wantedRearZ = step.z - swingZ;
        Surroundings around = SURROUNDINGS.get();
        around.setBoxes(vehicle, yaw, newYaw);
        if (!collectForMove(vehicle, step, swingX, swingZ, around)) {
            out.waits = true;
            out.cutX = step.x != 0.0;
            out.cutZ = step.z != 0.0;
            out.stands = vehicle.onGround();
            return;
        }

        CarSpace space = around.space;
        CarSpace.Way way = around.way;
        double startX = vehicle.getX();
        double startY = vehicle.getY();
        double startZ = vehicle.getZ();
        space.at(startX, startY, startZ).dropOverlapping(around.before, CarSpace.EDGE);
        boolean stood = vehicle.onGround() || space.canClimb(around.before, step.y);
        space.at(startX + swingX, startY, startZ + swingZ);
        boolean turned = !turns || space.isFree(around.after, CarSpace.SKIN);
        if (turned) {
            space.move(
                    around.after,
                    stood,
                    out.wantedRearX,
                    step.y,
                    out.wantedRearZ,
                    VehicleSpec.STEP_HEIGHT,
                    way);
        } else {
            space.at(startX, startY, startZ);
            turned = moveAndTurn(around, stood, step.y, swingX, swingZ, out);
        }

        out.take(way);
        out.turned = turned;
        out.x = space.x() - startX;
        out.y = space.y() - startY;
        out.z = space.z() - startZ;
        out.rearX = turned ? out.x - swingX : out.x;
        out.rearZ = turned ? out.z - swingZ : out.z;
        out.stands = space.stands(turned ? around.after : around.before);
        put(vehicle, space.x(), space.y(), space.z(), turned ? newYaw : yaw, out);
    }

    /**
     * Moves a vehicle that has no room to turn where it is, and tries the turn again after that. It
     * lies against something: a part of the swing to the side brings it free.
     *
     * @return whether it has turned
     */
    private static boolean moveAndTurn(
            Surroundings around,
            boolean stood,
            double stepY,
            double swingX,
            double swingZ,
            Result out) {
        double share = shareOfSwing(swingX, swingZ);
        CarSpace space = around.space;
        space.move(
                around.before,
                stood,
                out.wantedRearX + share * swingX,
                stepY,
                out.wantedRearZ + share * swingZ,
                VehicleSpec.STEP_HEIGHT,
                around.way);
        // Only the whole swing leaves the rear point where the turn wants it, and a car that has
        // just climbed a ledge does not turn off it again in the same tick.
        return share == 1.0
                && space.isFree(around.after, CarSpace.SKIN)
                && (space.stands(around.after) || !space.stands(around.before));
    }

    /** Returns the part of a swing that a vehicle with no room to turn makes in one tick. */
    private static double shareOfSwing(double swingX, double swingZ) {
        double swing = Math.sqrt(swingX * swingX + swingZ * swingZ);
        return swing > MAX_SHIFT ? MAX_SHIFT / swing : 1.0;
    }

    /** Looks whether a vehicle that does not move still stands. It moves nothing. */
    private static void rest(VehicleEntity vehicle, Result out) {
        out.stands =
                stands(vehicle, vehicle.getX(), vehicle.getY(), vehicle.getZ(), vehicle.getYRot());
        if (vehicle.onGround() != out.stands) {
            vehicle.setOnGround(out.stands);
        }
    }

    private static boolean collectForMove(
            VehicleEntity vehicle, Vec3 step, double swingX, double swingZ, Surroundings around) {
        double x = vehicle.getX();
        double z = vehicle.getZ();
        around.coverMove(x, z, x + step.x, z + step.z, swingX, swingZ);
        // With only a part of the swing it can even go the other way along one axis.
        double left = 1.0 - shareOfSwing(swingX, swingZ);
        around.cover(around.before, x + step.x - left * swingX, z + step.z - left * swingZ);
        AABB region =
                around.region(
                        vehicle.getY() + Math.min(step.y, 0.0) - CarSpace.GROUND_REACH,
                        vehicle.getY()
                                + Math.max(step.y, 0.0)
                                + VehicleSpec.STEP_HEIGHT
                                + around.highest());
        if (!around.collectBlocks(vehicle.level(), vehicle, region)) {
            return false;
        }
        around.collectStoppers(vehicle, region);
        return true;
    }

    /** Puts a vehicle at the place that the outline has reached. */
    private static void put(
            VehicleEntity vehicle, double x, double y, double z, float yaw, Result out) {
        vehicle.setYRot(yaw);
        // Vanilla's move also notes the way, so that the vehicle presses plates and trips wires.
        vehicle.move(MoverType.SELF, new Vec3(out.x, out.y, out.z));
        if (vehicle.isRemoved()) {
            return;
        }
        if (vehicle.getX() != x || vehicle.getY() != y || vehicle.getZ() != z) {
            // The entity's own box can meet what the outline passes: a chassis with no cab is
            // lower than that box.
            vehicle.setPos(x, y, z);
        }
        vehicle.setOnGround(out.stands);
        vehicle.placeSections();
    }

    /**
     * Returns whether a finished vehicle has room at a place: no block, no other vehicle and no
     * world border is in its way, and all of the place is loaded.
     *
     * @param level the level
     * @param kind the kind of vehicle
     * @param variation its variation, from 1
     * @param self the vehicle that asks for itself, or null for one that does not exist yet
     * @param x the place of the vehicle
     * @param y the place of the vehicle
     * @param z the place of the vehicle
     * @param yaw the yaw of the vehicle
     */
    public static boolean fits(
            Level level,
            VehicleKind kind,
            int variation,
            @Nullable VehicleEntity self,
            double x,
            double y,
            double z,
            float yaw) {
        VehicleSpec spec = kind.spec();
        Surroundings around = SURROUNDINGS.get();
        CarSpace.Outline outline = outline(kind, spec.closedRoof(variation, spec.allParts()));
        around.after.set(outline, yaw);
        around.startRegion();
        around.cover(around.after, x, z);
        AABB region = around.region(y, y + outline.highest());
        if (!level.getWorldBorder().isWithinBounds(region)
                || !around.collectBlocks(level, self, region)) {
            return false;
        }
        around.collectVehicles(level, self, region);
        around.space.at(x, y, z);
        return around.space.isFree(around.after, CarSpace.SKIN);
    }

    /**
     * Returns whether a vehicle would stand on something at a place: on a block or on an entity
     * that stops it. Where the world is not loaded, the answer is that of the vehicle now.
     *
     * @param vehicle the vehicle
     * @param x the place of the vehicle
     * @param y the place of the vehicle
     * @param z the place of the vehicle
     * @param yaw the yaw of the vehicle
     */
    public static boolean stands(VehicleEntity vehicle, double x, double y, double z, float yaw) {
        Surroundings around = SURROUNDINGS.get();
        around.setBoxes(vehicle, yaw, yaw);
        around.startRegion();
        around.cover(around.after, x, z);
        AABB ground = around.region(y - CarSpace.GROUND_REACH, y);
        if (!around.collectBlocks(vehicle.level(), vehicle, ground)) {
            return vehicle.onGround();
        }
        around.collectStoppers(vehicle, ground);
        around.space.at(x, y, z);
        return around.space.stands(around.after);
    }

    /**
     * Returns whether a vehicle stands, or still has the edge of what it stood on between two boxes
     * of its outline ({@link CarSpace#isAtEdge}). A car on falling ground is set down on it in the
     * same tick, but not at an edge: over the side of a ramp it would go down and up again in every
     * second tick.
     *
     * @param vehicle the vehicle
     */
    static boolean isAtEdge(VehicleEntity vehicle) {
        Surroundings around = SURROUNDINGS.get();
        around.setBoxes(vehicle, vehicle.getYRot(), vehicle.getYRot());
        around.startRegion();
        around.cover(around.after, vehicle.getX(), vehicle.getZ());
        AABB region =
                around.region(
                        vehicle.getY() - CarSpace.GROUND_REACH,
                        vehicle.getY() + CarSpace.EDGE_FALL);
        if (!around.collectBlocks(vehicle.level(), vehicle, region)) {
            return true;
        }
        around.collectStoppers(vehicle, region);
        return around.space
                .at(vehicle.getX(), vehicle.getY(), vehicle.getZ())
                .isAtEdge(around.after);
    }

    /**
     * Returns whether a block is close before a vehicle that something has stopped on its cable. An
     * animal and another vehicle are no blocks.
     *
     * @param vehicle the vehicle
     * @param winch its winch
     * @param stopped the step that something has stopped
     */
    static boolean isStoppedByBlocks(VehicleEntity vehicle, WinchRule.State winch, Result stopped) {
        // A bank also stops a vehicle that is lower than its top by a hair, so look a bit deeper.
        double y = winch.isLifted() ? vehicle.getY() - CarSpace.EDGE : vehicle.getY();
        Surroundings around = SURROUNDINGS.get();
        return collectAhead(vehicle, y, around)
                && !WinchRule.isWayFree(
                        around.space.at(vehicle.getX(), y, vehicle.getZ()),
                        around.after,
                        stopped.wantedRearX,
                        stopped.wantedRearZ);
    }

    /**
     * Returns whether the bank that has stopped a vehicle is so low that the cable lifts it also
     * toward a hook that is lower than the winch ({@link WinchRule#isBankLow}).
     *
     * @param vehicle the vehicle
     * @param winch its winch
     * @param stopped the step that the bank has stopped
     */
    static boolean isBankLow(VehicleEntity vehicle, WinchRule.State winch, Result stopped) {
        Surroundings around = SURROUNDINGS.get();
        return collectAhead(vehicle, WinchRule.lastGround(winch) + WinchRule.LOW_BANK, around)
                && WinchRule.isBankLow(
                        winch,
                        around.space,
                        around.after,
                        vehicle.getX(),
                        vehicle.getZ(),
                        stopped.wantedRearX,
                        stopped.wantedRearZ);
    }

    /** Collects the blocks up to one block around a vehicle, as if it were at another height. */
    private static boolean collectAhead(VehicleEntity vehicle, double y, Surroundings around) {
        around.setBoxes(vehicle, vehicle.getYRot(), vehicle.getYRot());
        around.startRegion();
        around.cover(around.after, vehicle.getX() + 1.0, vehicle.getZ() + 1.0);
        around.cover(around.after, vehicle.getX() - 1.0, vehicle.getZ() - 1.0);
        AABB region = around.region(y, y + around.highest());
        return around.collectBlocks(vehicle.level(), vehicle, region);
    }

    /**
     * Returns whether the server takes a vehicle for one that stands ({@link CarSpace#isHeld}).
     *
     * @param vehicle the vehicle
     */
    static boolean isHeld(VehicleEntity vehicle) {
        double x = vehicle.getX();
        double y = vehicle.getY();
        double z = vehicle.getZ();
        if (stands(vehicle, x, y, z, vehicle.getYRot())) {
            return true;
        }
        Surroundings around = SURROUNDINGS.get();
        AABB region = around.region(y - CarSpace.GROUND_REACH, y + around.highest());
        if (!around.collectBlocks(vehicle.level(), vehicle, region)) {
            return vehicle.onGround();
        }
        around.collectStoppers(vehicle, region);
        return around.space.at(x, y, z).isHeld(around.after);
    }

    /**
     * Returns the way to the east that a turn about the rear point gives the vehicle's place.
     *
     * @param spec the measures of the vehicle
     * @param fromYaw the yaw before the turn
     * @param toYaw the yaw after it
     */
    static double swingX(VehicleSpec spec, float fromYaw, float toYaw) {
        return VehicleSpec.offsetX(spec.rearPoint(), 0.0, fromYaw)
                - VehicleSpec.offsetX(spec.rearPoint(), 0.0, toYaw);
    }

    /** Returns the way to the south that a turn about the rear point gives the place. */
    static double swingZ(VehicleSpec spec, float fromYaw, float toYaw) {
        return VehicleSpec.offsetZ(spec.rearPoint(), 0.0, fromYaw)
                - VehicleSpec.offsetZ(spec.rearPoint(), 0.0, toYaw);
    }

    /** Returns the work arrays of this thread. Each move, check and question fills them anew. */
    static Surroundings surroundings() {
        return SURROUNDINGS.get();
    }

    /** Returns the outline of a kind of vehicle with nothing on its deck. */
    static CarSpace.Outline outline(VehicleKind kind, boolean closedRoof) {
        Roofs roofs = OUTLINES.get(kind);
        return closedRoof ? roofs.closed() : roofs.open();
    }

    private static Map<VehicleKind, Roofs> outlines() {
        Map<VehicleKind, Roofs> outlines = new EnumMap<>(VehicleKind.class);
        for (VehicleKind kind : VehicleKind.values()) {
            outlines.put(kind, new Roofs(outline(kind.spec(), false), outline(kind.spec(), true)));
        }
        return outlines;
    }

    private static CarSpace.Outline outline(VehicleSpec spec, boolean closedRoof) {
        return CarSpace.Outline.of(
                spec.length(),
                spec.bodyWidth(),
                spec.nose(),
                forward -> spec.topAt(forward, closedRoof));
    }

    /**
     * The solid things around one vehicle and the boxes of that vehicle. The numbers are of the
     * last question only; it holds no level and no entity.
     */
    static final class Surroundings {
        final CarSpace space = new CarSpace();

        /** The boxes at the yaw that the vehicle has. */
        final CarSpace.Boxes before = new CarSpace.Boxes();

        /** The boxes at the yaw that it wants. */
        final CarSpace.Boxes after = new CarSpace.Boxes();

        /** The boxes at a yaw on its way from the one to the other. */
        final CarSpace.Boxes between = new CarSpace.Boxes();

        private final CarSpace.Way way = new CarSpace.Way();

        /** The boxes of another vehicle that is in the way. */
        private final CarSpace.Boxes other = new CarSpace.Boxes();

        /** Kept here, so that a fence or a stair makes no new one. */
        private final Shapes.DoubleLineConsumer addSolid = space::addSolid;

        /** Kept here for the same reason. */
        private final BiFunction<BlockPos.MutableBlockPos, VoxelShape, VoxelShape> carrying =
                this::withoutCovers;

        /** The level, only while a question runs. */
        private @Nullable Level blocks;

        /** Whether a lily pad or the like was in the region. */
        private boolean coverFound;

        private @Nullable CarSpace.Outline outline;
        private double highest;
        private double minX;
        private double minZ;
        private double maxX;
        private double maxZ;

        /** Turns both sets of boxes. A vehicle that carries another one is as high as that one. */
        void setBoxes(VehicleEntity vehicle, float yaw, float newYaw) {
            VehicleLashing.Loaded loaded = VehicleLashing.loaded(vehicle);
            outline =
                    loaded == null
                            ? outline(vehicle.kind(), vehicle.coversRiders())
                            : loaded.outline();
            before.set(outline, yaw);
            after.set(outline, newYaw);
            highest = outline.highest();
        }

        /** Turns the boxes of the way to a yaw. Call {@link #setBoxes} first. */
        void setBetween(float yaw) {
            between.set(outline, yaw);
        }

        /** Returns the height of the vehicle, in blocks. */
        double highest() {
            return highest;
        }

        /** Starts an empty region. */
        void startRegion() {
            minX = Double.POSITIVE_INFINITY;
            minZ = Double.POSITIVE_INFINITY;
            maxX = Double.NEGATIVE_INFINITY;
            maxZ = Double.NEGATIVE_INFINITY;
        }

        /** Makes the region wide enough for a set of boxes at a place. */
        void cover(CarSpace.Boxes boxes, double x, double z) {
            minX = Math.min(minX, x + boxes.minX());
            minZ = Math.min(minZ, z + boxes.minZ());
            maxX = Math.max(maxX, x + boxes.maxX());
            maxZ = Math.max(maxZ, z + boxes.maxZ());
        }

        /**
         * Starts a region for a move of the vehicle: it turns before the flat way or after it, and
         * a wall can end that way anywhere between its two ends.
         */
        void coverMove(
                double fromX, double fromZ, double toX, double toZ, double swingX, double swingZ) {
            startRegion();
            cover(before, fromX, fromZ);
            cover(before, toX, toZ);
            cover(after, fromX, fromZ);
            cover(after, fromX + swingX, fromZ + swingZ);
            cover(after, toX, toZ);
        }

        /** Returns the region between two heights. */
        AABB region(double bottom, double top) {
            return new AABB(minX, bottom, minZ, maxX, top, maxZ);
        }

        /**
         * Fills the space with the blocks of a region, and with the world border when it is near.
         *
         * @param self the vehicle, or null for one that does not exist yet
         * @return false when a part of the region is not loaded; the space is empty then
         */
        boolean collectBlocks(Level level, @Nullable VehicleEntity self, AABB region) {
            space.clear();
            if (!isLoaded(level, region)) {
                return false;
            }
            blocks = level;
            coverFound = false;
            BlockCollisions<VoxelShape> found =
                    new BlockCollisions<>(level, self, region, false, carrying);
            while (found.hasNext()) {
                add(found.next());
            }
            blocks = null;
            if (self != null) {
                self.terrain.isAtCover |= coverFound;
            }
            WorldBorder border = level.getWorldBorder();
            if (self != null && border.isInsideCloseToBorder(self, region)) {
                add(border.getCollisionShape());
            }
            return true;
        }

        /**
         * Takes out what only lies on water, such as a lily pad: a vehicle is too heavy for it. The
         * server breaks it ({@link VehicleFoliage}).
         */
        private VoxelShape withoutCovers(BlockPos.MutableBlockPos pos, VoxelShape shape) {
            boolean thin = shape.max(Direction.Axis.Y) - pos.getY() < THICKEST_COVER;
            if (thin && blocks.getBlockState(pos).is(TagInit.THIN_WATER_COVER)) {
                coverFound = true;
                return Shapes.empty();
            }
            return shape;
        }

        /** Adds every entity that stops a vehicle as a wall does. */
        void collectStoppers(VehicleEntity vehicle, AABB region) {
            List<Entity> near = near(vehicle.level(), vehicle, region);
            addVehicles(near, vehicle);
            addCreatures(near, vehicle);
        }

        /** Adds all other vehicles, but no creature. */
        void collectVehicles(Level level, @Nullable VehicleEntity self, AABB region) {
            addVehicles(near(level, self, region), self);
        }

        /**
         * Adds the same as {@link #collectStoppers}, the vehicles first.
         *
         * @return how many solid boxes there are without the creatures
         */
        int collectStoppersApart(VehicleEntity vehicle, AABB region) {
            List<Entity> near = near(vehicle.level(), vehicle, region);
            addVehicles(near, vehicle);
            int withoutCreatures = space.solids();
            addCreatures(near, vehicle);
            return withoutCreatures;
        }

        private static List<Entity> near(Level level, @Nullable VehicleEntity self, AABB region) {
            return level.getEntities(
                    self, region.inflate(OUTLINE_OVER_SECTIONS, 0.0, OUTLINE_OVER_SECTIONS));
        }

        /**
         * Adds the outline of another vehicle, and not its sections: these do not turn, so at a
         * slant they stand up to 0.18 block out of the outline with which that vehicle moves. Two
         * vehicles that met would then stand in each other, and drive on into each other.
         */
        void addVehicle(VehicleEntity vehicle) {
            other.set(outline(vehicle.kind(), vehicle.coversRiders()), vehicle.getYRot());
            space.addCar(other, vehicle.getX(), vehicle.getY(), vehicle.getZ());
        }

        private void addVehicles(List<Entity> near, @Nullable VehicleEntity self) {
            for (int i = 0; i < near.size(); i++) {
                if (near.get(i) instanceof VehicleSectionEntity section
                        && section.parent() != null
                        && (self == null || VehicleContacts.stopsAt(self, section))
                        && isFirstOfItsVehicle(near, i, section.parent())) {
                    addVehicle(section.parent());
                }
            }
        }

        private static boolean isFirstOfItsVehicle(
                List<Entity> near, int index, VehicleEntity vehicle) {
            for (int i = 0; i < index; i++) {
                if (near.get(i) instanceof VehicleSectionEntity section
                        && section.parent() == vehicle) {
                    return false;
                }
            }
            return true;
        }

        private void addCreatures(List<Entity> near, VehicleEntity vehicle) {
            for (int i = 0; i < near.size(); i++) {
                Entity creature = near.get(i);
                if (!(creature instanceof VehicleSectionEntity)
                        && VehicleContacts.stopsAt(vehicle, creature)) {
                    add(creature.getBoundingBox());
                }
            }
        }

        /** A chunk that is not there would look like empty air. */
        private static boolean isLoaded(Level level, AABB region) {
            int lastX = SectionPos.posToSectionCoord(region.maxX);
            int lastZ = SectionPos.posToSectionCoord(region.maxZ);
            for (int x = SectionPos.posToSectionCoord(region.minX); x <= lastX; x++) {
                for (int z = SectionPos.posToSectionCoord(region.minZ); z <= lastZ; z++) {
                    if (level.getChunkForCollisions(x, z) == null) {
                        return false;
                    }
                }
            }
            return true;
        }

        private void add(AABB box) {
            space.addSolid(box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ);
        }

        private void add(VoxelShape shape) {
            if (shape.isEmpty()) {
                return;
            }
            DoubleList x = shape.getCoords(Direction.Axis.X);
            DoubleList y = shape.getCoords(Direction.Axis.Y);
            DoubleList z = shape.getCoords(Direction.Axis.Z);
            if (x.size() == 2 && y.size() == 2 && z.size() == 2) {
                // A whole block, a slab, a carpet: one box, and nothing new is made for it.
                space.addSolid(
                        x.getDouble(0),
                        y.getDouble(0),
                        z.getDouble(0),
                        x.getDouble(1),
                        y.getDouble(1),
                        z.getDouble(1));
            } else {
                shape.forAllBoxes(addSolid);
            }
        }
    }

    /** What became of a wanted step. One object is reused, so a move makes no new one. */
    public static final class Result {
        /** The way that the vehicle has moved, in blocks. */
        public double x;

        /** The way upward. */
        public double y;

        /** The way that the vehicle has moved, in blocks. */
        public double z;

        /** The way that the rear point has moved, in blocks: what {@code CarModel} asks for. */
        public double rearX;

        /** The way that the rear point has moved, in blocks. */
        public double rearZ;

        /** The way that the rear point wanted to move, in blocks. */
        public double wantedRearX;

        /** The way that the rear point wanted to move, in blocks. */
        public double wantedRearZ;

        /** Whether something cut the step along this axis. A whole step up a ledge is not cut. */
        public boolean cutX;

        /** Whether the ground ended a fall or a ceiling a rise. */
        public boolean cutY;

        /** Whether something cut the step along this axis. A whole step up a ledge is not cut. */
        public boolean cutZ;

        /** Whether the vehicle has climbed a ledge. */
        public boolean stepped;

        /** Whether the vehicle has the wanted yaw now. */
        public boolean turned;

        /** Whether the vehicle stands on something now. */
        public boolean stands;

        /** Whether a part of the world around the vehicle is not loaded, so it did not move. */
        public boolean waits;

        private void startAnew() {
            x = 0.0;
            y = 0.0;
            z = 0.0;
            rearX = 0.0;
            rearZ = 0.0;
            wantedRearX = 0.0;
            wantedRearZ = 0.0;
            cutX = false;
            cutY = false;
            cutZ = false;
            stepped = false;
            turned = false;
            stands = false;
            waits = false;
        }

        private void take(CarSpace.Way way) {
            cutX = way.cutX;
            cutY = way.cutY;
            cutZ = way.cutZ;
            stepped = way.stepped;
        }
    }
}
