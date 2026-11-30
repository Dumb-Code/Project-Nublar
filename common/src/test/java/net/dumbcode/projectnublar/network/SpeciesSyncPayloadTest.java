package net.dumbcode.projectnublar.network;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.netty.buffer.Unpooled;
import io.netty.handler.codec.DecoderException;
import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesProjection;
import net.dumbcode.projectnublar.network.s2c.SpeciesSyncPayload;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * The species sync payload must read back exactly what it wrote, refuse a list longer than
 * {@link SpeciesSyncPayload#MAX_SPECIES} before it allocates, and stay small for the six Beta
 * species.
 */
class SpeciesSyncPayloadTest {

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @Test
    void roundTrip() {
        SpeciesSyncPayload payload = new SpeciesSyncPayload(false, List.of(
                projection("tyrannosaurus_rex", 4.0F),
                projection("velociraptor", 2.1F)));
        RegistryFriendlyByteBuf buf = newBuffer();
        SpeciesSyncPayload.STREAM_CODEC.encode(buf, payload);
        SpeciesSyncPayload decoded = SpeciesSyncPayload.STREAM_CODEC.decode(buf);
        assertEquals(payload, decoded);
        assertEquals(0, buf.readableBytes(),
                "the decoder must consume every byte the encoder wrote");
    }

    /**
     * The wire bytes of 257 valid projections fail the decode with a {@link DecoderException},
     * which the list bound throws after it reads the count and before it reads or allocates
     * anything; 256 decode. The constructor refuses 257 on the sending side as well.
     */
    @Test
    void aListAbove256IsRejected() {
        int max = SpeciesSyncPayload.MAX_SPECIES;
        assertEquals(256, max);
        assertEquals(max, SpeciesSyncPayload.STREAM_CODEC.decode(wireBytes(max)).species().size());

        RegistryFriendlyByteBuf tooMany = wireBytes(max + 1);
        assertThrows(DecoderException.class, () -> SpeciesSyncPayload.STREAM_CODEC.decode(tooMany));
        assertThrows(IllegalArgumentException.class,
                () -> new SpeciesSyncPayload(true, projections(max + 1)));
    }

    @Test
    void sixSpeciesStayUnder1Kilobyte() {
        SpeciesSyncPayload payload = new SpeciesSyncPayload(true, List.of(
                projection("brachiosaurus", 12.43F),
                projection("dilophosaurus", 3.01F),
                projection("gallimimus", 3.3F),
                projection("triceratops", 3.0F),
                projection("tyrannosaurus_rex", 4.0F),
                projection("velociraptor", 2.1F)));
        RegistryFriendlyByteBuf buf = newBuffer();
        SpeciesSyncPayload.STREAM_CODEC.encode(buf, payload);
        int bytes = buf.readableBytes();
        assertTrue(bytes < 1024, "six species took " + bytes + " bytes");
    }

    /** The wire format written by hand: the switch, the count, then {@code count} projections. */
    private static RegistryFriendlyByteBuf wireBytes(int count) {
        RegistryFriendlyByteBuf buf = newBuffer();
        buf.writeBoolean(true);
        buf.writeVarInt(count);
        for (SpeciesProjection projection : projections(count)) {
            SpeciesProjection.STREAM_CODEC.encode(buf, projection);
        }
        return buf;
    }

    private static List<SpeciesProjection> projections(int count) {
        List<SpeciesProjection> projections = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            projections.add(projection("species_" + i, 1.0F + i));
        }
        return projections;
    }

    private static SpeciesProjection projection(String path, float baseHeightBlocks) {
        return new SpeciesProjection(Identifier.fromNamespaceAndPath("projectnublar", path),
                baseHeightBlocks);
    }

    private static RegistryFriendlyByteBuf newBuffer() {
        return RegistryFriendlyByteBuf.decorator(RegistryAccess.EMPTY)
                .apply(new FriendlyByteBuf(Unpooled.buffer()));
    }
}
