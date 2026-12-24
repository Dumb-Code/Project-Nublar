package net.dumbcode.projectnublar.client.vehicle;

import net.dumbcode.projectnublar.entity.vehicle.VehicleEntity;

/**
 * Everything that the client draws and plays for one vehicle. It lives in {@link
 * VehicleEntity#clientState}, so nothing has to be cleaned up when the vehicle goes. Client thread
 * only.
 */
public final class VehicleClientState {
    /** The turning wheels and the steering. */
    public final WheelSpin wheels = new WheelSpin();

    /** The body on its springs. */
    public final BodyMotion body = new BodyMotion();

    /** The engine and the other sounds. */
    public final LoopSet loops = new LoopSet();

    /** The smoke, sparks and tyre marks. */
    public final EffectState effects = new EffectState();

    /** The wipers and the doors. */
    public final WiperAndDoorBones wipers = new WiperAndDoorBones();

    private VehicleClientState() {}

    /**
     * Returns the state of a vehicle on the client; the first call makes it.
     *
     * @param vehicle the vehicle, of the client's level
     */
    public static VehicleClientState of(VehicleEntity vehicle) {
        if (vehicle.clientState instanceof VehicleClientState state) {
            return state;
        }
        VehicleClientState created = new VehicleClientState();
        vehicle.clientState = created;
        return created;
    }

    /** Passes one client tick on to every part. */
    void tick(VehicleEntity vehicle) {
        wheels.tick(vehicle);
        body.tick(vehicle);
        loops.tick(vehicle);
        effects.tick(vehicle);
        wipers.tick(vehicle);
    }

    /** Passes a door or a landing event on to every part. */
    void event(VehicleEntity vehicle, byte id) {
        wheels.event(vehicle, id);
        body.event(vehicle, id);
        loops.event(vehicle, id);
        effects.event(vehicle, id);
        wipers.event(vehicle, id);
    }
}
