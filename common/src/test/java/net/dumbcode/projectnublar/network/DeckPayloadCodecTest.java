package net.dumbcode.projectnublar.network;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.netty.buffer.Unpooled;
import java.util.HashSet;
import java.util.Set;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.network.c2s.DeckPlacePayload;
import net.dumbcode.projectnublar.network.s2c.DeckRiderPayload;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The two payloads of a player on a deck read back what they wrote. */
class DeckPayloadCodecTest {
    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @Test
    void thePlaceOfAPlayerRoundTrips() {
        DeckPlacePayload place = new DeckPlacePayload(70_000, true, -9.9F, 0.6F, 1.94F);
        DeckPlacePayload read = roundTrip(DeckPlacePayload.STREAM_CODEC, place);
        assertEquals(70_000, read.vehicleId());
        assertTrue(read.rides());
        assertEquals(-9.9F, read.forward());
        assertEquals(0.6F, read.left());
        assertEquals(1.94F, read.up());
    }

    @Test
    void theWordAboutARiderRoundTrips() {
        DeckRiderPayload rider = new DeckRiderPayload(12, 70_000, false, 1.0F, -2.0F, 3.0F, 45.0F);
        DeckRiderPayload read = roundTrip(DeckRiderPayload.STREAM_CODEC, rider);
        assertEquals(12, read.riderId());
        assertEquals(70_000, read.vehicleId());
        assertEquals(rider, read);
    }

    /** NeoForge stops the game at its start when one id stands in the lists twice. */
    @Test
    void noPayloadIdIsThereTwice() {
        Set<Identifier> ids = new HashSet<>();
        NublarPayloads.SERVERBOUND.forEach(
                entry -> assertTrue(ids.add(entry.type().id()), entry.type().id() + " twice"));
        NublarPayloads.CLIENTBOUND.forEach(
                entry -> assertTrue(ids.add(entry.type().id()), entry.type().id() + " twice"));
        assertTrue(ids.contains(DeckPlacePayload.TYPE.id()));
        assertTrue(ids.contains(DeckRiderPayload.TYPE.id()));
    }

    private static <T> T roundTrip(StreamCodec<RegistryFriendlyByteBuf, T> codec, T payload) {
        RegistryFriendlyByteBuf buffer =
                new RegistryFriendlyByteBuf(Unpooled.buffer(), RegistryAccess.EMPTY);
        codec.encode(buffer, payload);
        T read = codec.decode(buffer);
        assertEquals(0, buffer.readableBytes(), "the decoder must read every byte");
        return read;
    }
}
