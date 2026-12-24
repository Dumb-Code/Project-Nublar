package net.dumbcode.projectnublar.entity.vehicle;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * Who sits where: getting in, changing the seat, the place of a rider and how he turns with the
 * vehicle. The server decides who sits where; the rest runs on both sides.
 */
public final class VehicleSeats {
    private VehicleSeats() {
        throw new AssertionError("No instances");
    }

    /**
     * Seats a player on the first free seat, the driver's seat first. He stays outside when the
     * vehicle is full or not finished. Server side.
     *
     * @param vehicle the vehicle
     * @param player the player who gets in
     */
    public static void board(VehicleEntity vehicle, Player player) {
        int seat = vehicle.firstFreeSeat();
        if (seat == SavedSeats.NONE || !vehicle.isComplete() || player.getVehicle() == vehicle) {
            return;
        }
        vehicle.setRider(seat, player);
        if (vehicle.seatOf(player) == seat) {
            slamDoor(vehicle, seat);
        }
    }

    /**
     * Moves a rider to the next free seat after his own, round all seats, also behind the wheel. He
     * does not get out. With no free seat nothing changes. Server side.
     *
     * @param vehicle the vehicle
     * @param player the rider
     */
    public static void next(VehicleEntity vehicle, Player player) {
        int own = vehicle.seatOf(player);
        if (own == SavedSeats.NONE) {
            return;
        }
        int count = vehicle.seatCount();
        for (int step = 1; step < count; step++) {
            int seat = (own + step) % count;
            if (vehicle.riderId(seat) == VehicleEntity.NO_RIDER) {
                vehicle.setRider(seat, player);
                return;
            }
        }
    }

    /**
     * Tells every client that the door beside a seat moves. The middle seat in the rear uses the
     * left door.
     */
    static void slamDoor(VehicleEntity vehicle, int seat) {
        boolean right = vehicle.spec().seats().get(seat).left() < 0.0;
        VehicleDriverLink.tell(
                vehicle, right ? VehicleEntity.EVENT_DOOR_RIGHT : VehicleEntity.EVENT_DOOR_LEFT);
    }

    /**
     * Returns the top of a rider's seat cushion, seen from the vehicle's place. A client can know a
     * rider some moments before it knows his seat; until then he sits on the driver's seat.
     */
    static Vec3 seatPoint(VehicleEntity vehicle, Entity rider) {
        int seat = Math.max(0, vehicle.seatOf(rider));
        VehicleSpec.Point point = vehicle.spec().seats().get(seat);
        float yaw = vehicle.getYRot();
        return new Vec3(
                VehicleSpec.offsetX(point.forward(), point.left(), yaw),
                vehicle.spec().seatUp(seat, vehicle.variation()),
                VehicleSpec.offsetZ(point.forward(), point.left(), yaw));
    }

    /**
     * Turns a rider's view by the turn of the vehicle in this tick. Only the side that owns his
     * view does it: his own client, or the server for a player with no client. The others get his
     * view by packets.
     */
    static void turnAlong(VehicleEntity vehicle, Entity rider) {
        if (rider.isLocalInstanceAuthoritative()) {
            rider.setYRot(rider.getYRot() + VehicleDrive.turnOfThisTick(vehicle));
        }
        sitStraight(vehicle, rider);
    }

    /**
     * Turns a rider's body to the front of the vehicle, as a boat does, so nobody sits backward on
     * his seat. His view has no limit, unlike in a boat: he can look straight back. The head goes
     * where he looks, because the game takes a rider's camera and aim from his head.
     */
    static void sitStraight(VehicleEntity vehicle, Entity rider) {
        rider.setYBodyRot(vehicle.getYRot());
        rider.setYHeadRot(rider.getYRot());
    }
}
