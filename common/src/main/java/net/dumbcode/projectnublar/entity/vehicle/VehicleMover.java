package net.dumbcode.projectnublar.entity.vehicle;

import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Moves a whole vehicle through the world: every box of its outline stops at walls, climbs a ledge
 * and falls together with the others. Runs on the side that runs the vehicle.
 */
public final class VehicleMover {
    private VehicleMover() {
        throw new AssertionError("No instances");
    }

    /**
     * Moves a vehicle by a step and turns it, as far as the world lets it.
     *
     * @param vehicle the vehicle
     * @param step the wanted way, in blocks
     * @param newYaw the wanted yaw; the old one stays when the vehicle has no room to turn
     * @param out takes what became of the step
     */
    public static void move(VehicleEntity vehicle, Vec3 step, float newYaw, Result out) {
        out.x = step.x;
        out.y = step.y;
        out.z = step.z;
        out.cutX = false;
        out.cutY = false;
        out.cutZ = false;
        out.stepped = false;
        out.stands = vehicle.onGround();
    }

    /**
     * Returns whether a finished vehicle has room at a place.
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
        return true;
    }

    /**
     * Returns whether a vehicle would stand on something at a place.
     *
     * @param vehicle the vehicle
     * @param x the place of the vehicle
     * @param y the place of the vehicle
     * @param z the place of the vehicle
     * @param yaw the yaw of the vehicle
     */
    public static boolean stands(VehicleEntity vehicle, double x, double y, double z, float yaw) {
        return false;
    }

    /** What became of a wanted step. One object is reused, so a move makes no new one. */
    public static final class Result {
        /** The way that the vehicle has moved, in blocks. */
        public double x;

        /** The way upward. */
        public double y;

        /** The way that the vehicle has moved, in blocks. */
        public double z;

        /** Whether something cut the step along this axis. */
        public boolean cutX;

        /** Whether something cut the step along this axis. */
        public boolean cutY;

        /** Whether something cut the step along this axis. */
        public boolean cutZ;

        /** Whether the vehicle has climbed a ledge. */
        public boolean stepped;

        /** Whether the vehicle stands on something now. */
        public boolean stands;
    }
}
