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
 * Client-to-server: how the car looks that this player drives, so that every other player sees its
 * lamps, wheels, drift and tilt as the driver has them. As with the paddles of a boat, the driver's
 * client owns these looks. Field order on the wire: the vehicle's entity id and the bits as
 * var-ints, the roll as a float, the landing as a byte.
 *
 * <p>The values are bounded here, so no handler ever sees a wrong one: a bit that no driver may
 * write is dropped, the roll stays inside its limits, and an unknown landing counts as none.
 *
 * @param vehicleId the entity id of the vehicle
 * @param bits the driver bits, named in {@code CarModel}
 * @param roll the roll in the air in degrees, at most {@link #MAX_ROLL_DEGREES} to each side
 * @param landing {@link #NO_LANDING}, {@link #GOOD_LANDING} or {@link #BAD_LANDING}
 */
public record VehicleStatePayload(int vehicleId, int bits, float roll, byte landing)
        implements CustomPacketPayload {
    /**
     * All bits that a driver may write: the lowest fifteen, and the nineteenth. The three between
     * them are the server's own.
     */
    public static final int DRIVER_BITS = 0x4_7FFF;

    /** The largest roll in the air, in degrees. */
    public static final float MAX_ROLL_DEGREES = 32.0F;

    /** The car has not landed since the last packet. */
    public static final byte NO_LANDING = 0;

    /** The car has come down on its wheels. */
    public static final byte GOOD_LANDING = 1;

    /** The car has come down on its nose, its tail or a side. */
    public static final byte BAD_LANDING = 2;

    /** The payload id, {@code projectnublar:vehicle_state}. */
    public static final Type<VehicleStatePayload> TYPE =
            new Type<>(Constants.modLoc("vehicle_state"));

    /** The vehicle, the bits, the roll, then the landing. */
    public static final StreamCodec<RegistryFriendlyByteBuf, VehicleStatePayload> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.VAR_INT,
                    VehicleStatePayload::vehicleId,
                    ByteBufCodecs.VAR_INT,
                    VehicleStatePayload::bits,
                    ByteBufCodecs.FLOAT,
                    VehicleStatePayload::roll,
                    ByteBufCodecs.BYTE,
                    VehicleStatePayload::landing,
                    VehicleStatePayload::new);

    /** What the server does with the payload: nothing until the loader's set-up sets it. */
    private static BiConsumer<VehicleStatePayload, ServerPlayer> handler = (payload, sender) -> {};

    /** Brings every value inside its bounds. */
    public VehicleStatePayload {
        bits &= DRIVER_BITS;
        roll = Float.isNaN(roll) ? 0.0F : Math.clamp(roll, -MAX_ROLL_DEGREES, MAX_ROLL_DEGREES);
        if (landing != GOOD_LANDING && landing != BAD_LANDING) {
            landing = NO_LANDING;
        }
    }

    /**
     * Sets what the server does with the payload. The vehicles set it once during common
     * initialisation, so this package names no vehicle class.
     *
     * @param newHandler runs on the server thread with the payload and its sender
     */
    public static void setHandler(BiConsumer<VehicleStatePayload, ServerPlayer> newHandler) {
        handler = Objects.requireNonNull(newHandler, "newHandler");
    }

    @Override
    public Type<VehicleStatePayload> type() {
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
