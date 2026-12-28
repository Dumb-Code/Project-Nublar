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

    /** The song of the car radio. */
    public final CarRadio radio = new CarRadio();

    /** The smoke, sparks and tyre marks. */
    public final EffectState effects = new EffectState();

    /** The wipers and the doors. */
    public final WiperAndDoorBones wipers = new WiperAndDoorBones();

    /** The light of the lamps on the road and the halo of the rear lamps. */
    public final GroundLight ground = new GroundLight();

    /** The light of the world on the body, without that of any headlight. */
    final BodyLight.Held bodyLight = new BodyLight.Held();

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
        // Drawn before its first tick, a vehicle on a slope would else be level for a moment.
        created.body.tick(vehicle);
        return created;
    }

    /** Passes one client tick on to every part. */
    void tick(VehicleEntity vehicle) {
        // The body looked at the ground one tick ago, so the wheels need no search of their own.
        wheels.tick(vehicle, body.seenGround());
        body.tick(vehicle);
        loops.tick(vehicle);
        radio.tick(vehicle);
        effects.tick(vehicle);
        wipers.tick(vehicle);
        // The light lies on the plane of the drawn vehicle, so the body has to have its tick first.
        ground.tick(vehicle);
    }

    /** Passes a door or a landing event on to every part that shows or plays it. */
    void event(VehicleEntity vehicle, byte id) {
        body.event(vehicle, id);
        loops.event(vehicle, id);
        effects.event(vehicle, id);
        wipers.event(vehicle, id);
    }
}
