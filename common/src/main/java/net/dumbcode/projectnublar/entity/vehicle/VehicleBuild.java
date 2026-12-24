package net.dumbcode.projectnublar.entity.vehicle;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.level.Level;

/** How a vehicle is placed, and how the hits of a player take it apart. */
public final class VehicleBuild {
    private VehicleBuild() {
        throw new AssertionError("No instances");
    }

    /**
     * Counts a hit on a vehicle and breaks it into its parts after enough of them.
     *
     * @param vehicle the vehicle that was hit, itself or through a section
     * @param level its level
     * @param source the damage
     * @param amount the size of the damage
     * @return whether the hit counts
     */
    public static boolean hit(
            VehicleEntity vehicle, ServerLevel level, DamageSource source, float amount) {
        return false;
    }

    /**
     * Returns whether a player may place a body or a chassis: the finished vehicle has room there.
     *
     * @param level the level
     * @param kind the kind of vehicle
     * @param x the place of the vehicle
     * @param y the place of the vehicle
     * @param z the place of the vehicle
     * @param yaw the yaw of the vehicle
     */
    public static boolean fitsBody(
            Level level, VehicleKind kind, double x, double y, double z, float yaw) {
        return VehicleMover.fits(level, kind, VehicleEntity.FIRST_VARIATION, null, x, y, z, yaw);
    }

    /** What this class keeps for one vehicle, in the field {@code build} of the vehicle. */
    static final class State {}
}
