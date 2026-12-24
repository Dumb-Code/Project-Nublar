package net.dumbcode.projectnublar.entity.vehicle;

import it.unimi.dsi.fastutil.doubles.DoubleList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.dumbcode.projectnublar.entity.vehicle.rule.CarSpace;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MoverType;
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

    /** Deeper than this in something solid, a vehicle got there by no move of its own. */
    private static final double DEEP = CarSpace.SKIN + 0.001;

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
     * caller finds the old value in {@link VehicleEntity#getYRot}. A new yaw is written as it was
     * given.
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
        space.at(startX, startY, startZ).dropOverlapping(around.before, DEEP);
        space.at(startX + swingX, startY, startZ + swingZ);
        boolean turned = !turns || space.isFree(around.after, CarSpace.SKIN);
        if (turned) {
            space.move(
                    around.after,
                    out.wantedRearX,
                    step.y,
                    out.wantedRearZ,
                    VehicleSpec.STEP_HEIGHT,
                    way);
        } else {
            space.at(startX, startY, startZ);
            space.move(around.before, step.x, step.y, step.z, VehicleSpec.STEP_HEIGHT, way);
            turned = space.isFree(around.after, CarSpace.SKIN);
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
        around.after.set(outline(vehicle.kind(), vehicle.coversRiders()), yaw);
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

    private static CarSpace.Outline outline(VehicleKind kind, boolean closedRoof) {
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

        private final CarSpace.Way way = new CarSpace.Way();

        /** Kept here, so that a fence or a stair makes no new one. */
        private final Shapes.DoubleLineConsumer addSolid = space::addSolid;

        private double highest;
        private double minX;
        private double minZ;
        private double maxX;
        private double maxZ;

        /** Turns both sets of boxes. */
        void setBoxes(VehicleEntity vehicle, float yaw, float newYaw) {
            CarSpace.Outline outline = outline(vehicle.kind(), vehicle.coversRiders());
            before.set(outline, yaw);
            after.set(outline, newYaw);
            highest = outline.highest();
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

        /** Starts a region for a move of the vehicle: it turns before the flat way or after it. */
        void coverMove(
                double fromX, double fromZ, double toX, double toZ, double swingX, double swingZ) {
            startRegion();
            cover(before, fromX, fromZ);
            cover(before, toX, toZ);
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
            for (VoxelShape shape : level.getBlockCollisions(self, region)) {
                add(shape);
            }
            WorldBorder border = level.getWorldBorder();
            if (self != null && border.isInsideCloseToBorder(self, region)) {
                add(border.getCollisionShape());
            }
            return true;
        }

        /** Adds every entity that stops a vehicle as a wall does. */
        void collectStoppers(VehicleEntity vehicle, AABB region) {
            List<Entity> near = vehicle.level().getEntities(vehicle, region);
            for (int i = 0; i < near.size(); i++) {
                Entity other = near.get(i);
                if (VehicleContacts.stopsAt(vehicle, other)) {
                    add(other.getBoundingBox());
                }
            }
        }

        /** Adds the bodies of all other vehicles. */
        void collectVehicles(Level level, @Nullable VehicleEntity self, AABB region) {
            List<Entity> near = level.getEntities(self, region);
            for (int i = 0; i < near.size(); i++) {
                if (near.get(i) instanceof VehicleSectionEntity section
                        && section.parent() != null
                        && section.parent() != self) {
                    add(section.getBoundingBox());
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
        }

        private void take(CarSpace.Way way) {
            cutX = way.cutX;
            cutY = way.cutY;
            cutZ = way.cutZ;
            stepped = way.stepped;
        }
    }
}
