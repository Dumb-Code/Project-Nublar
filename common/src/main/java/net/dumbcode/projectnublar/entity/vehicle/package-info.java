/**
 * The park vehicles: the Jeep and the FMTV truck, from the first placed part to the parked car.
 *
 * <p>{@code VehicleEntity} (with {@code TruckEntity} for the goods) holds what a vehicle is and
 * calls one class per job in a fixed order; {@code VehicleSectionEntity} is its solid body for
 * everybody else. {@code VehicleKind} and {@code VehicleSpec} hold what differs between the kinds.
 * The pure maths is in the package {@code rule}. {@code VehicleInit} registers everything and
 * {@code VehicleHooks} is the way in for the loader entry points and the packets.
 *
 * <p>The client of the driver runs the car, the server guards it ({@code VehicleMoveCheck}). This
 * package names no client class: {@code VehicleClientHooks} holds the calls to the client side.
 *
 * <p>Only the client vehicle package, the vehicle GameTests and the loader modules name a class of
 * this package. Every other package reaches a vehicle through {@code entity.api.ParkVehicle}.
 */
package net.dumbcode.projectnublar.entity.vehicle;
