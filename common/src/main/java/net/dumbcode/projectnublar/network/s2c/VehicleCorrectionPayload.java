package net.dumbcode.projectnublar.network.s2c;

import java.util.Objects;
import java.util.function.Consumer;
import net.dumbcode.projectnublar.Constants;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Server-to-client: the server has refused a move of the car that this player drives, and says
 * where the car really stands. The car jumps back there and stops. Vanilla's own packet cannot do
 * this: the client takes that one only when the place differs, never for a yaw alone.
 *
 * <p>Field order on the wire: the vehicle's entity id as a var-int, the place as three doubles, the
 * yaw and the pitch as floats.
 *
 * @param vehicleId the entity id of the vehicle
 * @param x the place on the server
 * @param y the place on the server
 * @param z the place on the server
 * @param yaw the yaw on the server, in degrees
 * @param pitch the pitch on the server, in degrees
 */
public record VehicleCorrectionPayload(
        int vehicleId, double x, double y, double z, float yaw, float pitch)
        implements CustomPacketPayload {
    /** The payload id, {@code projectnublar:vehicle_correction}. */
    public static final Type<VehicleCorrectionPayload> TYPE =
            new Type<>(Constants.modLoc("vehicle_correction"));

    /** The vehicle, its place, its yaw, then its pitch. */
    public static final StreamCodec<RegistryFriendlyByteBuf, VehicleCorrectionPayload>
            STREAM_CODEC =
                    StreamCodec.composite(
                            ByteBufCodecs.VAR_INT,
                            VehicleCorrectionPayload::vehicleId,
                            ByteBufCodecs.DOUBLE,
                            VehicleCorrectionPayload::x,
                            ByteBufCodecs.DOUBLE,
                            VehicleCorrectionPayload::y,
                            ByteBufCodecs.DOUBLE,
                            VehicleCorrectionPayload::z,
                            ByteBufCodecs.FLOAT,
                            VehicleCorrectionPayload::yaw,
                            ByteBufCodecs.FLOAT,
                            VehicleCorrectionPayload::pitch,
                            VehicleCorrectionPayload::new);

    /** What the client does with the payload: nothing until the client set-up sets it. */
    private static Consumer<VehicleCorrectionPayload> handler = payload -> {};

    /**
     * Sets what the client does with the payload. The vehicles' client set-up sets it once, so this
     * package names no vehicle class.
     *
     * @param newHandler runs on the client thread
     */
    public static void setHandler(Consumer<VehicleCorrectionPayload> newHandler) {
        handler = Objects.requireNonNull(newHandler, "newHandler");
    }

    @Override
    public Type<VehicleCorrectionPayload> type() {
        return TYPE;
    }

    /** Hands the payload to the vehicles, on the client thread. */
    public void handle() {
        handler.accept(this);
    }
}
