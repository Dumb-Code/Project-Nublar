/**
 * The client side of the park vehicles: the driving keys, the looks and sounds of each vehicle, the
 * driver's view and the HUD of a rider. Both loaders' client entry points call {@code
 * VehicleClientInit} and register the keys of {@code VehicleKeys}.
 *
 * <p>Each vehicle on the client has one {@code VehicleClientState}, which lives in a field of the
 * entity, so it goes when the entity goes. Its five parts get every client tick and every door and
 * landing event of that vehicle: {@code WheelSpin}, {@code BodyMotion}, {@code LoopSet}, {@code
 * EffectState} and {@code WiperAndDoorBones}.
 *
 * <p>Client thread only. No class outside this package and the loader client code names a class of
 * it.
 */
package net.dumbcode.projectnublar.client.vehicle;
