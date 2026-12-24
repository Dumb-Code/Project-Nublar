package net.dumbcode.projectnublar.entity.vehicle;

import net.dumbcode.projectnublar.entity.vehicle.rule.CarModel;
import net.dumbcode.projectnublar.network.c2s.VehicleStatePayload;
import net.minecraft.server.level.ServerPlayer;

/**
 * Carries the state of a car from the side that runs it to everyone who sees the car: lamps,
 * wheels, drift, tilt and landings. These are looks and sounds only; damage, falls and hits use
 * what the server measures itself.
 */
public final class VehicleDriverLink {
    private VehicleDriverLink() {
        throw new AssertionError("No instances");
    }

    /**
     * Takes the state that a driver's client sent. Nothing happens when the sender does not sit
     * behind the wheel. Of several landings in one tick only the first one counts: each goes to
     * every player near at once, and an honest car lands once.
     *
     * @param vehicle the vehicle that the sender rides
     * @param sender the player who sent it; not yet known to sit behind the wheel
     * @param bits the driver bits ({@link VehicleEntity#DRIVER_BITS})
     * @param roll the roll in the air in degrees; the payload keeps it inside its limits
     * @param landing 0 none, 1 a good landing, 2 a bad one
     */
    public static void state(
            VehicleEntity vehicle, ServerPlayer sender, int bits, float roll, int landing) {
        if (vehicle.driver() != sender) {
            return;
        }
        boolean told =
                landing != VehicleStatePayload.NO_LANDING
                        && vehicle.link.takeLanding(vehicle.level().getGameTime());
        publish(
                vehicle,
                withoutAFallOnTheGround(bits),
                roll,
                told ? landing : VehicleStatePayload.NO_LANDING);
    }

    /** Takes the fall over a side out of the state of a car that is not in the air. */
    static int withoutAFallOnTheGround(int bits) {
        return (bits & CarModel.AIR) == 0 ? bits & ~CarModel.SIDE_FALL : bits;
    }

    /**
     * Writes the state of a car for everyone who sees it. The server's own bits stay as they are,
     * and a value that did not change goes to nobody.
     *
     * @param vehicle the vehicle, on the server
     * @param bits the driver bits ({@link VehicleEntity#DRIVER_BITS})
     * @param roll the roll in the air in degrees; it stays inside the limits of the payload
     * @param landing 0 none, 1 a good landing, 2 a bad one
     */
    public static void publish(VehicleEntity vehicle, int bits, float roll, int landing) {
        vehicle.setDriverBits(bits);
        vehicle.setRoll(
                Math.clamp(
                        roll,
                        -VehicleStatePayload.MAX_ROLL_DEGREES,
                        VehicleStatePayload.MAX_ROLL_DEGREES));
        if (landing == VehicleStatePayload.GOOD_LANDING) {
            tell(vehicle, VehicleEntity.EVENT_LANDING);
        } else if (landing == VehicleStatePayload.BAD_LANDING) {
            tell(vehicle, VehicleEntity.EVENT_BAD_LANDING);
        }
    }

    /** Sends an entity event of a vehicle to every player who sees it, the riders too. */
    static void tell(VehicleEntity vehicle, byte event) {
        vehicle.level().broadcastEntityEvent(vehicle, event);
    }

    /** What this class keeps for one vehicle, in the field {@code link} of the vehicle. */
    static final class State {
        /** The game time of the last landing that a client told; below 0 = none yet. */
        private long landedAt = -1L;

        /**
         * Counts a landing that a client tells, and returns whether everybody hears of it: only the
         * first one in a tick does.
         */
        boolean takeLanding(long gameTime) {
            boolean first = gameTime != landedAt;
            landedAt = gameTime;
            return first;
        }
    }
}
