package net.dumbcode.projectnublar.entity.vehicle;

import net.minecraft.server.level.ServerPlayer;

/** The extras of a vehicle: the winch, the car radio and the soft top key. */
public final class VehicleExtras {
    private VehicleExtras() {
        throw new AssertionError("No instances");
    }

    /**
     * Runs the winch and the radio. Server side, once per tick.
     *
     * @param vehicle the vehicle
     */
    public static void tick(VehicleEntity vehicle) {}

    /**
     * Acts on the soft top key or the winch key of a rider.
     *
     * @param vehicle the vehicle that he rides
     * @param player the rider; behind the wheel for the winch
     * @param action {@code VehicleActionPayload.ROOF} or {@code VehicleActionPayload.WINCH}
     */
    public static void action(VehicleEntity vehicle, ServerPlayer player, int action) {}

    /** What this class keeps for one vehicle, in the field {@code extras} of the vehicle. */
    static final class State {}
}
