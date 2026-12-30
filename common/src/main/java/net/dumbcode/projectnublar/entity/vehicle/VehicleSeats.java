package net.dumbcode.projectnublar.entity.vehicle;

import java.util.List;
import java.util.Objects;
import java.util.UUID;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Who sits where: getting in and out, changing the seat, the place of a rider and how he turns with
 * the vehicle. The server decides who sits where; the rest runs on both sides. The synced seats and
 * the methods that everybody calls are in {@link VehicleEntity}.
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
        int seat = firstFreeSeat(vehicle);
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

    /** Tells every client that the door beside a seat moves. With no door there, nothing moves. */
    static void slamDoor(VehicleEntity vehicle, int seat) {
        VehicleSpec spec = vehicle.spec();
        if (vehicle.hasPart(spec.doorBit(isOnTheLeft(spec, seat)))) {
            VehicleDriverLink.tell(vehicle, doorEvent(spec, seat));
        }
    }

    /**
     * Returns the event of the door that a seat uses. A rear seat uses the door of its own side.
     *
     * @param spec the measures of the vehicle
     * @param seat the seat, from 0
     */
    public static byte doorEvent(VehicleSpec spec, int seat) {
        return isOnTheLeft(spec, seat)
                ? VehicleEntity.EVENT_DOOR_LEFT
                : VehicleEntity.EVENT_DOOR_RIGHT;
    }

    private static boolean isOnTheLeft(VehicleSpec spec, int seat) {
        return spec.seats().get(seat).left() >= 0.0;
    }

    /**
     * Returns the top of a rider's seat cushion, seen from the vehicle's place. It goes along with
     * the body on a slope and in the air ({@link RiderSeats}).
     */
    static Vec3 seatPoint(VehicleEntity vehicle, Entity rider) {
        boolean client = vehicle.level().isClientSide();
        return RiderSeats.cushion(
                vehicle, rider, client ? VehicleClientHooks.body : vehicle.riderSeats);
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

    // ---- Who sits on which seat ----

    /** Returns the rider on a seat, or null: {@link VehicleEntity#rider}. */
    static @Nullable Entity rider(VehicleEntity vehicle, int seat) {
        int id = vehicle.riderId(seat);
        if (id == VehicleEntity.NO_RIDER) {
            return null;
        }
        List<Entity> passengers = vehicle.getPassengers();
        for (int i = 0; i < passengers.size(); i++) {
            Entity passenger = passengers.get(i);
            if (passenger.getId() == id) {
                return passenger;
            }
        }
        return null;
    }

    /** Returns the seat of a rider, or -1 when he has none here: {@link VehicleEntity#seatOf}. */
    static int seatOf(VehicleEntity vehicle, Entity rider) {
        for (int seat = 0; seat < vehicle.seatCount(); seat++) {
            if (vehicle.riderId(seat) == rider.getId()) {
                return seat;
            }
        }
        return SavedSeats.NONE;
    }

    /** Returns the first seat with nobody on it, the driver's seat first, or -1. */
    static int firstFreeSeat(VehicleEntity vehicle) {
        for (int seat = 0; seat < vehicle.seatCount(); seat++) {
            if (vehicle.riderId(seat) == VehicleEntity.NO_RIDER) {
                return seat;
            }
        }
        return SavedSeats.NONE;
    }

    /** Puts a rider on a seat, or empties it: {@link VehicleEntity#setRider}. */
    static void setRider(VehicleEntity vehicle, int seat, @Nullable Entity rider) {
        Objects.checkIndex(seat, vehicle.seatCount());
        if (vehicle.level().isClientSide()) {
            return;
        }

        Entity before = vehicle.rider(seat);
        if (before != null && before == rider) {
            return;
        }
        if (rider == null) {
            if (before != null) {
                before.stopRiding();
            }
            writeSeat(vehicle, seat, VehicleEntity.NO_RIDER);
            return;
        }

        int oldSeat = vehicle.seatOf(rider);
        int idBefore = vehicle.riderId(seat);
        writeSeat(vehicle, seat, rider.getId());
        if (rider.getVehicle() != vehicle && !getsIn(vehicle, rider, before != null)) {
            writeSeat(vehicle, seat, idBefore);
            return;
        }
        if (oldSeat != SavedSeats.NONE && oldSeat != seat) {
            writeSeat(vehicle, oldSeat, VehicleEntity.NO_RIDER);
        }
        if (before != null) {
            vehicle.savedSeats.forget(before.getUUID());
            // The seat has the new rider's name already, so nobody can look the old one up.
            vehicle.riders.lastSeat = seat;
            before.stopRiding();
        }
        saveSeat(vehicle, rider.getUUID(), seat);
    }

    /** Saves the seat of a player with the vehicle. No rider loses his own saved seat by it. */
    static void saveSeat(VehicleEntity vehicle, UUID player, int seat) {
        vehicle.savedSeats.put(
                player,
                seat,
                other -> vehicle.hasPassenger(rider -> rider.getUUID().equals(other)));
    }

    /**
     * Lets somebody get in who does not ride yet.
     *
     * @param forAnother whether the one before him still sits on his seat
     */
    private static boolean getsIn(VehicleEntity vehicle, Entity rider, boolean forAnother) {
        vehicle.seats.changesHands = forAnother;
        try {
            return rider.startRiding(vehicle);
        } finally {
            vehicle.seats.changesHands = false;
        }
    }

    /** Writes who sits on a seat. When the driver leaves the wheel, the server runs the car on. */
    private static void writeSeat(VehicleEntity vehicle, int seat, int riderId) {
        int before = vehicle.riderId(seat);
        if (before == riderId) {
            return;
        }
        vehicle.writeRiderId(seat, riderId);
        if (seat == 0 && !vehicle.level().isClientSide()) {
            // The next driver can sit there in the same tick, and he never let go of the key.
            VehicleNoise.hornOff(vehicle);
        }
        if (seat == 0 && riderId == VehicleEntity.NO_RIDER && !vehicle.isRemoved()) {
            VehicleDrive.takeOver(vehicle);
        }
    }

    /**
     * Seats a player who is among the passengers now and came in by another way than {@link
     * #setRider}: after a trip to another dimension, or by a command. He gets his saved seat, else
     * the first free one. On the client it does nothing.
     */
    static void gotIn(VehicleEntity vehicle, Entity passenger) {
        if (vehicle.level().isClientSide()) {
            return;
        }
        VehicleRiders.gotIn(vehicle, passenger);
        if (!(passenger instanceof Player) || vehicle.seatOf(passenger) != SavedSeats.NONE) {
            return;
        }

        int seat = vehicle.savedSeats.seatOf(passenger.getUUID());
        if (seat == SavedSeats.NONE || vehicle.riderId(seat) != VehicleEntity.NO_RIDER) {
            seat = firstFreeSeat(vehicle);
        }
        if (seat != SavedSeats.NONE) {
            writeSeat(vehicle, seat, passenger.getId());
            saveSeat(vehicle, passenger.getUUID(), seat);
        }
    }

    /**
     * Frees the seat of a rider who has got out, in whatever way. The client changes nothing: it
     * puts every rider out and in again with each packet about the riders. Nothing changes either
     * while the vehicle goes to another level with its riders.
     */
    static void gotOut(VehicleEntity vehicle, Entity passenger) {
        if (vehicle.level().isClientSide() || vehicle.travelling) {
            return;
        }

        int seat = vehicle.seatOf(passenger);
        VehicleRiders.gotOut(vehicle, passenger, seat);
        if (seat != SavedSeats.NONE) {
            vehicle.savedSeats.forget(passenger.getUUID());
            writeSeat(vehicle, seat, VehicleEntity.NO_RIDER);
            if (!vehicle.isRemoved()) {
                slamDoor(vehicle, seat);
            }
        }
    }

    /**
     * Returns whether somebody may get in: players only, never an animal, and only into a finished
     * vehicle with a free seat. Who takes the seat of another one gets in before that one gets out.
     */
    static boolean takes(VehicleEntity vehicle, Entity passenger) {
        int seats = vehicle.seatCount();
        int places = vehicle.seats.changesHands ? seats + 1 : seats;
        return passenger instanceof Player
                && vehicle.isComplete()
                && vehicle.getPassengers().size() < places;
    }

    /** What this class keeps for one vehicle, in the field {@code seats} of the vehicle. */
    static final class State {
        /** True while a new rider gets in before the old one on his seat gets out. */
        private boolean changesHands;
    }
}
