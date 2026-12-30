package net.dumbcode.projectnublar.entity.api;

import org.jetbrains.annotations.Nullable;

/**
 * One solid piece of a {@link ParkVehicle}. Bodies walk against these pieces and on them, so a
 * search for what is in a place finds them and not the vehicle.
 */
public interface VehiclePart {
    /** Returns the vehicle, or null while it is not known or when it is gone. */
    @Nullable
    ParkVehicle vehicle();
}
