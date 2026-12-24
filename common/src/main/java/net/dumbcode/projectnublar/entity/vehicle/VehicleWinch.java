package net.dumbcode.projectnublar.entity.vehicle;

import net.dumbcode.projectnublar.entity.vehicle.rule.CarModel;
import net.dumbcode.projectnublar.entity.vehicle.rule.WinchRule;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;
import org.joml.Vector3fc;

/**
 * What the hook of the winch holds on to, and when it lets go. The server decides both; {@link
 * WinchRule} says how the cable moves the car.
 */
public final class VehicleWinch {
    private VehicleWinch() {
        throw new AssertionError("No instances");
    }

    // ---- Where the cable is ----

    /** Returns whether the hook of a vehicle holds on to something. Both sides know it. */
    public static boolean isHooked(VehicleEntity vehicle) {
        return vehicle.winchEntityId() != 0 || vehicle.winchBlock() != null;
    }

    /**
     * Returns where the hook of a vehicle is in the world, or null when it holds on to nothing that
     * this side knows. Both sides may ask.
     *
     * @param vehicle the vehicle with the winch
     */
    public static @Nullable Vec3 hook(VehicleEntity vehicle) {
        BlockPos block = vehicle.winchBlock();
        if (block != null) {
            return Vec3.atCenterOf(block);
        }
        VehicleEntity anchor = anchor(vehicle);
        return anchor == null ? null : onVehicle(anchor, vehicle.winchOffset());
    }

    /**
     * Returns the vehicle that holds the hook, or null.
     *
     * @param vehicle the vehicle with the winch
     */
    public static @Nullable VehicleEntity anchor(VehicleEntity vehicle) {
        int id = vehicle.winchEntityId();
        return id != 0
                        && vehicle.level().getEntity(id) instanceof VehicleEntity anchor
                        && !anchor.isRemoved()
                ? anchor
                : null;
    }

    /** Returns where the cable comes out of a vehicle, or null for one that has no winch. */
    static @Nullable Vec3 outlet(VehicleEntity vehicle) {
        VehicleSpec.Point winch = vehicle.spec().winchPoint();
        return winch == null
                ? null
                : vehicle.position()
                        .add(
                                RiderSeats.inWorld(
                                        winch.forward(),
                                        winch.left(),
                                        winch.up(),
                                        vehicle.getYRot()));
    }

    private static Vec3 onVehicle(VehicleEntity anchor, Vector3fc offset) {
        return anchor.position()
                .add(RiderSeats.inWorld(offset.x(), offset.y(), offset.z(), anchor.getYRot()));
    }

    // ---- The key ----

    /**
     * Lets the hook go, or hooks the cable onto the nearest thing ahead that can hold it. With
     * nothing in reach it does nothing. Server side.
     *
     * @param vehicle a vehicle with a driver
     */
    static void useKey(VehicleEntity vehicle) {
        if (isHooked(vehicle)) {
            letGo(vehicle);
            return;
        }
        LivingEntity driver = vehicle.getControllingPassenger();
        Vec3 from = outlet(vehicle);
        double range = vehicle.kind().handling().extras().winchRange();
        if (driver == null || from == null || range <= 0.0 || !vehicle.isComplete()) {
            return;
        }

        Search search = new Search(vehicle, from, range);
        search.lookAtBlocks();
        search.lookAtVehicles();
        if (search.block != null) {
            vehicle.hookWinch(search.block);
        } else if (search.anchor != null) {
            vehicle.hookWinch(search.anchor, search.offset);
        } else {
            return;
        }
        vehicle.extras.hookedBy = driver.getUUID();
    }

    /** Takes the hook off whatever holds it. Server side. */
    static void letGo(VehicleEntity vehicle) {
        vehicle.unhookWinch();
        vehicle.setFlag(VehicleEntity.WINCH_PULL, false);
        vehicle.extras.hookedBy = null;
    }

    /**
     * Looks for the nearest place that can hold the hook: in the reach of the cable, ahead of the
     * car, and with no block in the way. It reads loaded chunks only.
     */
    private static final class Search {
        private final VehicleEntity vehicle;
        private final Level level;
        private final Vec3 from;
        private final double range;
        private final float yaw;

        private double nearest = Double.POSITIVE_INFINITY;
        private @Nullable BlockPos block;
        private @Nullable VehicleEntity anchor;
        private Vector3f offset = new Vector3f();

        private Search(VehicleEntity vehicle, Vec3 from, double range) {
            this.vehicle = vehicle;
            this.level = vehicle.level();
            this.from = from;
            this.range = range;
            this.yaw = vehicle.getYRot();
        }

        /** Looks at every block column in the triangle that holds the reach of the cable. */
        private void lookAtBlocks() {
            double side = range / Math.cos(Math.toRadians(WinchRule.REACH_DEGREES));
            float left = yaw - (float) WinchRule.REACH_DEGREES;
            float right = yaw + (float) WinchRule.REACH_DEGREES;
            double leftX = VehicleSpec.offsetX(side, 0.0, left);
            double leftZ = VehicleSpec.offsetZ(side, 0.0, left);
            double rightX = VehicleSpec.offsetX(side, 0.0, right);
            double rightZ = VehicleSpec.offsetZ(side, 0.0, right);
            int lastX = Mth.floor(from.x + Math.max(0.0, Math.max(leftX, rightX)));
            int lastZ = Mth.floor(from.z + Math.max(0.0, Math.max(leftZ, rightZ)));
            int firstZ = Mth.floor(from.z + Math.min(0.0, Math.min(leftZ, rightZ)));
            for (int x = Mth.floor(from.x + Math.min(0.0, Math.min(leftX, rightX)));
                    x <= lastX;
                    x++) {
                for (int z = firstZ; z <= lastZ; z++) {
                    lookAtColumn(x, z);
                }
            }
        }

        private void lookAtColumn(int x, int z) {
            double east = x + 0.5 - from.x;
            double south = z + 0.5 - from.z;
            double forward = VehicleSpec.forwardOf(east, south, yaw);
            double left = VehicleSpec.leftOf(east, south, yaw);
            double squared = east * east + south * south;
            double up = Math.sqrt(Math.max(0.0, range * range - squared));
            BlockGetter chunk = null;
            for (int y = Mth.floor(from.y - up); y <= Mth.floor(from.y + up); y++) {
                double above = y + 0.5 - from.y;
                double distance = Math.sqrt(squared + above * above);
                if (distance >= nearest || !WinchRule.reaches(forward, left, distance, range)) {
                    continue;
                }
                if (chunk == null) {
                    chunk =
                            level.getChunkForCollisions(
                                    SectionPos.blockToSectionCoord(x),
                                    SectionPos.blockToSectionCoord(z));
                }
                if (chunk == null) {
                    return;
                }
                BlockPos cell = new BlockPos(x, y, z);
                if (chunk.getBlockState(cell).is(VehicleInit.WINCH_ANCHOR)
                        && isFreeTo(Vec3.atCenterOf(cell), cell)) {
                    nearest = distance;
                    block = cell;
                }
            }
        }

        private void lookAtVehicles() {
            AABB area = AABB.ofSize(from, 2.0 * range, 2.0 * range, 2.0 * range);
            for (VehicleSectionEntity section :
                    level.getEntitiesOfClass(VehicleSectionEntity.class, area)) {
                VehicleEntity other = section.parent();
                if (other == null || other == vehicle) {
                    continue;
                }
                double east = from.x - other.getX();
                double south = from.z - other.getZ();
                Vector3f place =
                        placeOn(
                                other.spec(),
                                section.index(),
                                VehicleSpec.forwardOf(east, south, other.getYRot()),
                                VehicleSpec.leftOf(east, south, other.getYRot()),
                                from.y - other.getY());
                Vec3 hook = onVehicle(other, place);
                double distance = from.distanceTo(hook);
                Vec3 way = hook.subtract(from);
                if (distance < nearest
                        && WinchRule.reaches(
                                VehicleSpec.forwardOf(way.x, way.z, yaw),
                                VehicleSpec.leftOf(way.x, way.z, yaw),
                                distance,
                                range)
                        && isFreeTo(hook, null)) {
                    nearest = distance;
                    block = null;
                    anchor = other;
                    offset = place;
                }
            }
        }

        private boolean isFreeTo(Vec3 place, @Nullable BlockPos target) {
            BlockHitResult hit =
                    level.clip(
                            new ClipContext(
                                    from,
                                    place,
                                    ClipContext.Block.COLLIDER,
                                    ClipContext.Fluid.NONE,
                                    vehicle));
            return hit.getType() == HitResult.Type.MISS || hit.getBlockPos().equals(target);
        }
    }

    /**
     * Returns the place on a section of a vehicle that is nearest to a point. It is on the body and
     * not on the solid box, whose corners stand out of the model at a slant.
     *
     * @param spec the vehicle that takes the hook
     * @param section the index of the section
     * @param forward the point, in blocks ahead of that vehicle's place
     * @param left the point, in blocks to the left of it
     * @param up the point, in blocks above it
     * @return the place in the same frame
     */
    static Vector3f placeOn(VehicleSpec spec, int section, double forward, double left, double up) {
        VehicleSpec.Section box = spec.sections().get(section);
        double half = box.size() / 2.0;
        double halfWidth = spec.bodyWidth() / 2.0;
        return new Vector3f(
                (float)
                        Math.clamp(
                                forward,
                                Math.max(box.forward() - half, spec.tail()),
                                Math.min(box.forward() + half, spec.nose())),
                (float)
                        Math.clamp(
                                left,
                                Math.max(box.left() - half, -halfWidth),
                                Math.min(box.left() + half, halfWidth)),
                (float) Math.clamp(up, box.bottom(), box.openTop()));
    }

    // ---- Each tick ----

    /**
     * Lets the hook go when nothing holds it any more, and tells every client whether the cable
     * pulls. Server side.
     */
    static void tick(VehicleEntity vehicle) {
        if (!isHooked(vehicle)) {
            vehicle.setFlag(VehicleEntity.WINCH_PULL, false);
        } else if (holds(vehicle)) {
            vehicle.setFlag(VehicleEntity.WINCH_PULL, vehicle.flag(CarModel.GAS));
        } else {
            letGo(vehicle);
        }
    }

    /** The driver who hooked it must still be at the wheel, and the thing still there. */
    private static boolean holds(VehicleEntity vehicle) {
        LivingEntity driver = vehicle.getControllingPassenger();
        Vec3 from = outlet(vehicle);
        Vec3 hook = hook(vehicle);
        if (driver == null
                || !driver.getUUID().equals(vehicle.extras.hookedBy)
                || from == null
                || hook == null) {
            return false;
        }
        BlockPos block = vehicle.winchBlock();
        Level level = vehicle.level();
        if (block != null
                && !(level.isLoaded(block)
                        && level.getBlockState(block).is(VehicleInit.WINCH_ANCHOR))) {
            return false;
        }
        return !WinchRule.letsGo(
                from.distanceTo(hook), vehicle.kind().handling().extras().winchRange());
    }
}
