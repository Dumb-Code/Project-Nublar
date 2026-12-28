package net.dumbcode.projectnublar.network.c2s;

import java.util.Objects;
import java.util.function.BiConsumer;
import net.dumbcode.projectnublar.Constants;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

/**
 * Client-to-server: one press of a vehicle key by a rider, or the release of the horn key. The
 * driving keys that a player holds down never travel: his own client drives. Only the first press
 * in a vehicle that is fixed on another one does. Field order on the wire: the vehicle's entity id
 * as a var-int, then the action as a byte.
 *
 * <p>The server ignores an action that it does not know and one of a player who does not ride that
 * vehicle.
 *
 * @param vehicleId the entity id of the vehicle
 * @param action one of the constants here
 */
public record VehicleActionPayload(int vehicleId, byte action) implements CustomPacketPayload {
    /** Moves to the next free seat. */
    public static final byte SEAT = 0;

    /** Switches the lights. */
    public static final byte LIGHTS = 1;

    /** Opens or closes the Jeep's soft top. */
    public static final byte ROOF = 2;

    /** Takes the hook of the winch off what holds it. */
    public static final byte WINCH = 3;

    /** Sounds the horn. It goes on until {@link #HORN_OFF}. */
    public static final byte HORN = 4;

    /** Ends the horn: the driver has let its key go. */
    public static final byte HORN_OFF = 5;

    /**
     * Frees a vehicle that is fixed on another one: its driver has pressed the gas or the brake.
     */
    public static final byte UNLASH = 6;

    /** The payload id, {@code projectnublar:vehicle_action}. */
    public static final Type<VehicleActionPayload> TYPE =
            new Type<>(Constants.modLoc("vehicle_action"));

    /** The vehicle, then the action. */
    public static final StreamCodec<RegistryFriendlyByteBuf, VehicleActionPayload> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.VAR_INT,
                    VehicleActionPayload::vehicleId,
                    ByteBufCodecs.BYTE,
                    VehicleActionPayload::action,
                    VehicleActionPayload::new);

    /** What the server does with the payload: nothing until the loader's set-up sets it. */
    private static BiConsumer<VehicleActionPayload, ServerPlayer> handler = (payload, sender) -> {};

    /**
     * Sets what the server does with the payload. The vehicles set it once during common
     * initialisation, so this package names no vehicle class.
     *
     * @param newHandler runs on the server thread with the payload and its sender
     */
    public static void setHandler(BiConsumer<VehicleActionPayload, ServerPlayer> newHandler) {
        handler = Objects.requireNonNull(newHandler, "newHandler");
    }

    @Override
    public Type<VehicleActionPayload> type() {
        return TYPE;
    }

    /**
     * Hands the payload to the vehicles, on the server thread (the loader adapter enqueues it).
     *
     * @param sender the player who sent it; he may ride no vehicle at all
     */
    public void handle(ServerPlayer sender) {
        handler.accept(this, sender);
    }
}
