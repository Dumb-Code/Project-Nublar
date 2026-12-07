package net.dumbcode.projectnublar.network;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.netty.buffer.Unpooled;
import io.netty.handler.codec.DecoderException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.network.s2c.GeneDataSyncPayload;
import net.dumbcode.projectnublar.network.s2c.GeneDataSyncPayload.Animal;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.EntityTypes;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * The gene data sync must read back exactly what it wrote, with the coats in their order, refuse
 * each count above its most before it allocates, and stay under the clientbound payload limit with
 * the most animals. {@code GeneDataReloadListenerTest} sends the shipped data through it.
 */
class GeneDataSyncPayloadTest {
    /**
     * The cap on a mod payload that the server sends to a client: in 26.2, {@code
     * ClientboundCustomPayloadPacket.MAX_PAYLOAD_SIZE} (private there).
     */
    private static final int CLIENTBOUND_LIMIT_BYTES = 1_048_576;

    /** The var-int of an entity type's id, in a game with fewer than 16,384 of them. */
    private static final int MOST_TYPE_ID_BYTES = 2;

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @Test
    void aPayloadRoundTripsWithItsCoatsInTheirOrder() {
        Map<String, List<Integer>> coats = new LinkedHashMap<>();
        coats.put("yellow_blue", List.of(0x12CD7D, 0xE8C100));
        coats.put("green", List.of(0x9CDA00));
        coats.put("blue", List.of());
        GeneDataSyncPayload payload =
                new GeneDataSyncPayload(
                        Map.of(
                                EntityTypes.PARROT,
                                new Animal(Map.of("intelligence", 1.25, "jump", -0.1), coats),
                                EntityTypes.GOAT,
                                new Animal(Map.of(), Map.of())));
        RegistryFriendlyByteBuf buf = newBuffer();

        GeneDataSyncPayload.STREAM_CODEC.encode(buf, payload);
        GeneDataSyncPayload decoded = GeneDataSyncPayload.STREAM_CODEC.decode(buf);

        assertEquals(payload, decoded);
        assertEquals(
                List.of("yellow_blue", "green", "blue"),
                List.copyOf(decoded.animals().get(EntityTypes.PARROT).colours().keySet()));
        assertEquals(
                0, buf.readableBytes(), "the decoder must consume every byte the encoder wrote");
    }

    @Test
    void aPayloadDoesNotChange() {
        List<Integer> colours = new ArrayList<>(List.of(1));
        Map<String, List<Integer>> coats = new HashMap<>(Map.of("base", colours));
        Map<String, Double> genes = new HashMap<>(Map.of("jump", 1.0));
        Animal cow = new Animal(genes, coats);
        GeneDataSyncPayload payload = new GeneDataSyncPayload(Map.of(EntityTypes.COW, cow));

        colours.add(2);
        coats.clear();
        genes.clear();

        assertEquals(new Animal(Map.of("jump", 1.0), Map.of("base", List.of(1))), cow);
        assertThrows(UnsupportedOperationException.class, () -> payload.animals().clear());
        assertThrows(UnsupportedOperationException.class, () -> cow.genes().clear());
        assertThrows(UnsupportedOperationException.class, () -> cow.colours().clear());
    }

    /** One animal, gene, coat or colour too many fails the decode at its count. */
    @Test
    void eachCountAboveItsMostIsRejected() {
        int pig = BuiltInRegistries.ENTITY_TYPE.getId(EntityTypes.PIG);
        int tooManyParts = GeneDataSyncPayload.MAX_PARTS + 1;

        assertRejected(GeneDataSyncPayload.MAX_ANIMALS + 1);
        assertRejected(1, pig, tooManyParts);
        assertRejected(1, pig, 0, tooManyParts);
        // One coat, with a name of no letters.
        assertRejected(1, pig, 0, 1, 0, tooManyParts);
    }

    /** Checks that the decode of these var-ints, with nothing after them, refuses the last one. */
    private static void assertRejected(int... varInts) {
        RegistryFriendlyByteBuf buf = newBuffer();
        for (int value : varInts) {
            buf.writeVarInt(value);
        }

        DecoderException failure =
                assertThrows(
                        DecoderException.class, () -> GeneDataSyncPayload.STREAM_CODEC.decode(buf));

        String tooMany = Integer.toString(varInts[varInts.length - 1]);
        assertTrue(failure.getMessage().contains(tooMany), failure.getMessage());
    }

    /**
     * The most animals stay under the clientbound payload limit when each one has 32 genes, more
     * than the game has, and the 16 coats of the tropical fish with two colours each.
     */
    @Test
    void theMostAnimalsStayUnderTheClientboundLimit() {
        Map<String, Double> genes = new HashMap<>();
        for (int i = 10; i < 42; i++) {
            genes.put("underwater_capacity_" + i, 1.3);
        }
        Map<String, List<Integer>> coats = new HashMap<>();
        for (int i = 10; i < 26; i++) {
            coats.put("light_gray_" + i, List.of(0xABABAB, 0x224422));
        }
        RegistryFriendlyByteBuf buf = newBuffer();

        GeneDataSyncPayload.STREAM_CODEC.encode(
                buf, new GeneDataSyncPayload(Map.of(EntityTypes.PIG, new Animal(genes, coats))));

        int most = (buf.readableBytes() + MOST_TYPE_ID_BYTES) * GeneDataSyncPayload.MAX_ANIMALS;
        assertTrue(most < CLIENTBOUND_LIMIT_BYTES, "the most animals take " + most + " bytes");
    }

    private static RegistryFriendlyByteBuf newBuffer() {
        return RegistryFriendlyByteBuf.decorator(
                        RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY))
                .apply(Unpooled.buffer());
    }
}
