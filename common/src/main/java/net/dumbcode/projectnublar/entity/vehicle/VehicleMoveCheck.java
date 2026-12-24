package net.dumbcode.projectnublar.entity.vehicle;

import net.minecraft.network.protocol.game.ServerboundMoveVehiclePacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The server's guard over a vehicle that a player's client drives: it takes a move that an honest
 * game can make and sets every other one back.
 */
public final class VehicleMoveCheck {
    private VehicleMoveCheck() {
        throw new AssertionError("No instances");
    }

    /**
     * Takes or refuses a move that the driver's client sent.
     *
     * @param vehicle the vehicle
     * @param driver the player behind the wheel
     * @param packet the wanted place; not checked yet
     * @return the way that the vehicle has moved, or null when the move was refused
     */
    public static @Nullable Vec3 handle(
            VehicleEntity vehicle, ServerPlayer driver, ServerboundMoveVehiclePacket packet) {
        return null;
    }

    /**
     * Fills the allowances of one server tick.
     *
     * @param vehicle the vehicle
     */
    public static void serverTick(VehicleEntity vehicle) {}

    /**
     * Returns the speed that the server measured at the last move it took, in blocks per second;
     * below 0 in reverse.
     *
     * @param vehicle the vehicle
     */
    public static double lastSpeed(VehicleEntity vehicle) {
        return 0.0;
    }

    /** What this class keeps for one vehicle, in the field {@code moveCheck} of the vehicle. */
    static final class State {}
}
