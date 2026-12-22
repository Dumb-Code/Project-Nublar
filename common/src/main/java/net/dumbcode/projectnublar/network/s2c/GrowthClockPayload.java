package net.dumbcode.projectnublar.network.s2c;

import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.GrowthClock;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;

/**
 * Server-to-client: the ticks that the world's day time skipped ({@link GrowthClock}). The server
 * sends it to a joining player, and to every player when the value changes. Wire format: the value
 * as one fixed number of 8 bytes.
 *
 * <p>Unlike the other payloads of this package it holds its handler and its send too. The two sides
 * cannot name each other: {@code NublarPayloads} may not name {@link GrowthClock}, and {@link
 * GrowthClock} may not name a payload or the platform service, because each would close a new
 * package cycle. This package names the species package already.
 *
 * @param skippedTicks the ticks that the day time skipped since the world was made
 */
public record GrowthClockPayload(long skippedTicks) implements CustomPacketPayload {
    /** The payload id, {@code projectnublar:growth_clock}. */
    public static final Type<GrowthClockPayload> TYPE =
            new Type<>(Constants.modLoc("growth_clock"));

    /** The skipped ticks as a fixed 8-byte number. */
    public static final StreamCodec<RegistryFriendlyByteBuf, GrowthClockPayload> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.LONG, GrowthClockPayload::skippedTicks, GrowthClockPayload::new);

    /**
     * Makes this payload the way in which the growth clock sends its value ({@link
     * GrowthClock#setSender}). {@code NublarPayloads} calls it once, when the loader registers the
     * payloads.
     */
    public static void installSender() {
        GrowthClock.setSender(GrowthClockPayload::sendToEveryPlayer);
    }

    /** Keeps the value for the animals of this client. Runs on the client thread. */
    public void handle() {
        GrowthClock.acceptSynced(this.skippedTicks);
    }

    @Override
    public Type<GrowthClockPayload> type() {
        return TYPE;
    }

    /** Both loaders send a payload to a player as this same vanilla packet. */
    private static void sendToEveryPlayer(MinecraftServer server, long skippedTicks) {
        server.getPlayerList()
                .broadcastAll(
                        new ClientboundCustomPayloadPacket(new GrowthClockPayload(skippedTicks)));
    }
}
