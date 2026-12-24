package net.dumbcode.projectnublar.entity.vehicle;

import net.minecraft.world.entity.Entity;

/** The players and animals that stand on a vehicle: on the truck's deck or on a roof. */
public final class VehicleDeck {
    private VehicleDeck() {
        throw new AssertionError("No instances");
    }

    /**
     * Returns whether an entity stands on top of a vehicle, as nobody's rider.
     *
     * @param entity the entity
     * @param vehicle the vehicle
     */
    public static boolean standsOn(Entity entity, VehicleEntity vehicle) {
        return false;
    }

    /**
     * Returns whether a vehicle does not hit an entity, because it has just thrown it off.
     *
     * @param vehicle the vehicle
     * @param target the entity
     */
    public static boolean immune(VehicleEntity vehicle, Entity target) {
        return false;
    }

    /** What this class keeps for one vehicle, in the field {@code deck} of the vehicle. */
    static final class State {}
}
