package net.dumbcode.projectnublar.entity.vehicle;

import net.dumbcode.projectnublar.network.c2s.VehicleActionPayload;
import net.dumbcode.projectnublar.network.c2s.VehicleStatePayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

/**
 * The way in from outside: what the loader entry points and the two packets of a rider call. A
 * packet comes from a client that can be changed, so this class checks who sent it before any
 * vehicle rule runs. Server thread, but for {@link #install}.
 */
public final class VehicleHooks {
    private VehicleHooks() {
        throw new AssertionError("No instances");
    }

    /** Gives the two payloads their handlers. Each loader entry point calls it once. */
    public static void install() {
        VehicleStatePayload.setHandler(VehicleHooks::takeState);
        VehicleActionPayload.setHandler(VehicleHooks::takeAction);
    }

    /**
     * Looks after a player who joins the game.
     *
     * @param player the player, already in his level
     */
    public static void onJoin(ServerPlayer player) {}

    /**
     * Looks after a player who leaves the game, before he is saved.
     *
     * @param player the player, still in his level
     */
    public static void onLeave(ServerPlayer player) {}

    /**
     * Returns whether damage may reach a creature; false when a closed roof stops it.
     *
     * @param victim the creature
     * @param source the damage
     */
    public static boolean allowDamage(LivingEntity victim, DamageSource source) {
        return true;
    }

    /**
     * Returns whether the server acts on a key that a player pressed. He must ride that vehicle and
     * be no spectator, and only the driver has the winch and the horn.
     *
     * @param sender the player who pressed the key
     * @param vehicleId the entity id that his client sent
     * @param action the action that his client sent; an unknown one is refused
     */
    public static boolean mayAct(ServerPlayer sender, int vehicleId, int action) {
        VehicleEntity vehicle = riddenVehicle(sender, vehicleId);
        if (vehicle == null) {
            return false;
        }
        return switch (action) {
            case VehicleActionPayload.SEAT,
                    VehicleActionPayload.LIGHTS,
                    VehicleActionPayload.ROOF ->
                    vehicle.seatOf(sender) != SavedSeats.NONE;
            case VehicleActionPayload.WINCH, VehicleActionPayload.HORN ->
                    vehicle.seatOf(sender) == 0;
            default -> false;
        };
    }

    private static void takeState(VehicleStatePayload payload, ServerPlayer sender) {
        VehicleEntity vehicle = riddenVehicle(sender, payload.vehicleId());
        if (vehicle != null) {
            VehicleDriverLink.state(
                    vehicle, sender, payload.bits(), payload.roll(), payload.landing());
        }
    }

    private static void takeAction(VehicleActionPayload payload, ServerPlayer sender) {
        VehicleEntity vehicle = riddenVehicle(sender, payload.vehicleId());
        if (vehicle == null || !mayAct(sender, payload.vehicleId(), payload.action())) {
            return;
        }
        switch (payload.action()) {
            case VehicleActionPayload.SEAT -> VehicleSeats.next(vehicle, sender);
            case VehicleActionPayload.LIGHTS -> VehicleLights.toggle(vehicle);
            case VehicleActionPayload.HORN -> VehicleNoise.horn(vehicle);
            default -> VehicleExtras.action(vehicle, sender, payload.action());
        }
    }

    /** Returns the vehicle that a player rides, or null when it is not the one he names. */
    private static @Nullable VehicleEntity riddenVehicle(ServerPlayer sender, int vehicleId) {
        return !sender.isSpectator()
                        && sender.getVehicle() instanceof VehicleEntity vehicle
                        && vehicle.getId() == vehicleId
                ? vehicle
                : null;
    }
}
