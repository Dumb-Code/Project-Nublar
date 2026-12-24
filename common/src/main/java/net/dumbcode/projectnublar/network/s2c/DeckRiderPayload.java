package net.dumbcode.projectnublar.network.s2c;

import java.util.Objects;
import java.util.function.Consumer;
import net.dumbcode.projectnublar.Constants;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Server-to-client: where another player stands on the truck's deck or on a roof, as his own client
 * has told it ({@code DeckPlacePayload}) and the server has checked it. It goes to every player who
 * sees him, at most once per tick.
 *
 * @param playerId the entity id of the player on top
 * @param vehicleId the entity id of the vehicle
 * @param rides true while he rides along on it; false once, when he has left it
 * @param forward blocks ahead of the vehicle's place
 * @param left blocks to the left of it
 * @param up blocks above it
 */
public record DeckRiderPayload(
        int playerId, int vehicleId, boolean rides, float forward, float left, float up)
        implements CustomPacketPayload {
    /** The payload id, {@code projectnublar:deck_rider}. */
    public static final Type<DeckRiderPayload> TYPE = new Type<>(Constants.modLoc("deck_rider"));

    /** The player, the vehicle, whether he rides, then his place. */
    public static final StreamCodec<RegistryFriendlyByteBuf, DeckRiderPayload> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.VAR_INT,
                    DeckRiderPayload::playerId,
                    ByteBufCodecs.VAR_INT,
                    DeckRiderPayload::vehicleId,
                    ByteBufCodecs.BOOL,
                    DeckRiderPayload::rides,
                    ByteBufCodecs.FLOAT,
                    DeckRiderPayload::forward,
                    ByteBufCodecs.FLOAT,
                    DeckRiderPayload::left,
                    ByteBufCodecs.FLOAT,
                    DeckRiderPayload::up,
                    DeckRiderPayload::new);

    /** What the client does with the payload: nothing until the client set-up sets it. */
    private static Consumer<DeckRiderPayload> handler = payload -> {};

    /**
     * Sets what the client does with the payload. The vehicles' client set-up sets it once, so this
     * package names no vehicle class.
     *
     * @param newHandler runs on the client thread
     */
    public static void setHandler(Consumer<DeckRiderPayload> newHandler) {
        handler = Objects.requireNonNull(newHandler, "newHandler");
    }

    @Override
    public Type<DeckRiderPayload> type() {
        return TYPE;
    }

    /** Hands the payload to the vehicles, on the client thread. */
    public void handle() {
        handler.accept(this);
    }
}
