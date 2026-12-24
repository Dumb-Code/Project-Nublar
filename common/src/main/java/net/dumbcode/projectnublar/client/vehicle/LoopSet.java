package net.dumbcode.projectnublar.client.vehicle;

import net.dumbcode.projectnublar.entity.vehicle.VehicleEntity;

/**
 * The sounds that follow one vehicle: its engine and the noise of its tyres. Client thread only.
 */
public final class LoopSet {
    /**
     * Runs at the end of each client tick of the vehicle.
     *
     * @param vehicle the vehicle
     */
    void tick(VehicleEntity vehicle) {}

    /**
     * Takes a door or a landing event of the vehicle.
     *
     * @param vehicle the vehicle
     * @param id {@link VehicleEntity#EVENT_LANDING} or one of the three beside it
     */
    void event(VehicleEntity vehicle, byte id) {}
}
