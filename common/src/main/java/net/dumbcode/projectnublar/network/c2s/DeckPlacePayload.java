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
 * Client-to-server: where this player stands on the truck's deck or on a roof. His place in the
 * world is some ticks old when others get it, and the vehicle has driven on. With his place on the
 * vehicle they can draw him where he is. It is a look only: the server uses it for nothing else,
 * and it checks it before it passes it on ({@code DeckRiderPayload}).
 *
 * @param vehicleId the entity id of the vehicle
 * @param rides true while he rides along on it; false once, when he has left it
 * @param forward blocks ahead of the vehicle's place
 * @param left blocks to the left of it
 * @param up blocks above it
 */
public record DeckPlacePayload(int vehicleId, boolean rides, float forward, float left, float up)
        implements CustomPacketPayload {
    /** The payload id, {@code projectnublar:deck_place}. */
    public static final Type<DeckPlacePayload> TYPE = new Type<>(Constants.modLoc("deck_place"));

    /** The vehicle, whether he rides, then his place. */
    public static final StreamCodec<RegistryFriendlyByteBuf, DeckPlacePayload> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.VAR_INT,
                    DeckPlacePayload::vehicleId,
                    ByteBufCodecs.BOOL,
                    DeckPlacePayload::rides,
                    ByteBufCodecs.FLOAT,
                    DeckPlacePayload::forward,
                    ByteBufCodecs.FLOAT,
                    DeckPlacePayload::left,
                    ByteBufCodecs.FLOAT,
                    DeckPlacePayload::up,
                    DeckPlacePayload::new);

    /** What the server does with the payload: nothing until the loader's set-up sets it. */
    private static BiConsumer<DeckPlacePayload, ServerPlayer> handler = (payload, sender) -> {};

    /**
     * Sets what the server does with the payload. The vehicles set it once during common
     * initialisation, so this package names no vehicle class.
     *
     * @param newHandler runs on the server thread with the payload and its sender
     */
    public static void setHandler(BiConsumer<DeckPlacePayload, ServerPlayer> newHandler) {
        handler = Objects.requireNonNull(newHandler, "newHandler");
    }

    @Override
    public Type<DeckPlacePayload> type() {
        return TYPE;
    }

    /**
     * Hands the payload to the vehicles, on the server thread (the loader adapter enqueues it).
     *
     * @param sender the player who sent it; he may stand on no vehicle at all
     */
    public void handle(ServerPlayer sender) {
        handler.accept(this, sender);
    }
}
