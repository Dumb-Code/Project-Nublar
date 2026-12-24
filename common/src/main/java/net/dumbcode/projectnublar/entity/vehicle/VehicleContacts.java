package net.dumbcode.projectnublar.entity.vehicle;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/** What happens where a vehicle touches others: bumps, pushes, hits, and who is solid to whom. */
public final class VehicleContacts {
    private VehicleContacts() {
        throw new AssertionError("No instances");
    }

    /**
     * Lets animals and driven vehicles push a parked one. Server side, once per tick.
     *
     * @param vehicle the vehicle
     */
    public static void tick(VehicleEntity vehicle) {}

    /**
     * Returns whether an entity stops a driven vehicle as a wall does.
     *
     * @param vehicle the vehicle that moves
     * @param other the entity in its way
     */
    public static boolean stopsAt(VehicleEntity vehicle, Entity other) {
        return false;
    }

    /**
     * Returns whether the sections of a vehicle are solid to an entity.
     *
     * @param vehicle the vehicle
     * @param asker the entity that moves against it
     */
    public static boolean solidFor(VehicleEntity vehicle, Entity asker) {
        return false;
    }

    /**
     * Shoves a vehicle that has no driver.
     *
     * @param vehicle the vehicle, on the server
     * @param push the way of the shove, in blocks
     */
    public static void jolt(VehicleEntity vehicle, Vec3 push) {}

    /**
     * Hits and pushes what the vehicle met on its way. Server side, once per committed move.
     *
     * @param vehicle the vehicle at its new place
     * @param from the place before the move
     * @param fromYaw the yaw before the move
     * @param speed the signed speed of the rear point, in blocks per second
     */
    public static void moved(VehicleEntity vehicle, Vec3 from, float fromYaw, double speed) {}

    /** What this class keeps for one vehicle, in the field {@code contacts} of the vehicle. */
    static final class State {}
}
