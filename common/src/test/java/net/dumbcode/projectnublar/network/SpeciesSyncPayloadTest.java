package net.dumbcode.projectnublar.network;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.serialization.JsonOps;
import io.netty.buffer.Unpooled;
import io.netty.handler.codec.DecoderException;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.Gender;
import net.dumbcode.projectnublar.api.dinosaur.Palette;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesProjection;
import net.dumbcode.projectnublar.api.dinosaur.VariantLayer;
import net.dumbcode.projectnublar.network.s2c.SpeciesSyncPayload;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.Identifier;
import net.minecraft.util.GsonHelper;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * The species sync payload must read back exactly what it wrote, the time period of each species
 * included, refuse a list longer than {@link SpeciesSyncPayload#MAX_SPECIES} before it allocates
 * and more than {@link SpeciesSyncPayload#MAX_MEDIANS} layer medians in all,
 * and stay small for the seven Beta species, with the median of each of their colour layers (F1.5
 * Task 8c).
 */
class SpeciesSyncPayloadTest {
    /** The one chunk of a small snapshot. */
    private static final SpeciesSyncPayload.Chunk WHOLE = new SpeciesSyncPayload.Chunk(1, 0, 1);

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @Test
    void roundTripKeepsThePeriod() {
        SpeciesSyncPayload payload = new SpeciesSyncPayload(false, WHOLE, List.of(
                projection("tyrannosaurus_rex", 4.0F, "cretaceous"),
                projection("dilophosaurus", 3.01F, "jurassic")));
        RegistryFriendlyByteBuf buf = newBuffer();
        SpeciesSyncPayload.STREAM_CODEC.encode(buf, payload);
        SpeciesSyncPayload decoded = SpeciesSyncPayload.STREAM_CODEC.decode(buf);
        assertEquals(payload, decoded);
        assertEquals("cretaceous", decoded.species().get(0).period());
        assertEquals("jurassic", decoded.species().get(1).period());
        assertEquals(0, buf.readableBytes(),
                "the decoder must consume every byte the encoder wrote");
    }

    @Test
    void theGenerationAndTheChunkNumbersReadBack() {
        SpeciesSyncPayload payload = new SpeciesSyncPayload(true,
                new SpeciesSyncPayload.Chunk(70_000, 14, 16),
                List.of(projection("velociraptor", 2.1F, "cretaceous")));
        RegistryFriendlyByteBuf buf = newBuffer();

        SpeciesSyncPayload.STREAM_CODEC.encode(buf, payload);
        SpeciesSyncPayload decoded = SpeciesSyncPayload.STREAM_CODEC.decode(buf);

        assertEquals(70_000, decoded.chunk().generation());
        assertEquals(14, decoded.chunk().index());
        assertEquals(16, decoded.chunk().count());
        assertEquals(payload, decoded);
        assertEquals(0, buf.readableBytes());

        RegistryFriendlyByteBuf byHand = newBuffer();
        byHand.writeBoolean(true).writeVarInt(70_000).writeVarInt(14).writeVarInt(16);
        byHand.writeVarInt(0);
        assertEquals(new SpeciesSyncPayload.Chunk(70_000, 14, 16),
                SpeciesSyncPayload.STREAM_CODEC.decode(byHand).chunk());
    }

    @Test
    void aChunkCountOf17AndAnIndexAtTheCountAreRefused() {
        assertChunkRefused(0, 17);
        assertChunkRefused(16, 16);
        assertChunkRefused(3, 3);
        assertChunkRefused(0, 0);
        assertChunkRefused(-1, 3);
        assertEquals(15, new SpeciesSyncPayload.Chunk(1, 15, 16).index());
    }

    /** Refused by the constructor, and by the decode before it reads the species count. */
    private static void assertChunkRefused(int index, int count) {
        assertThrows(IllegalArgumentException.class,
                () -> new SpeciesSyncPayload.Chunk(1, index, count));
        RegistryFriendlyByteBuf buf = newBuffer();
        buf.writeBoolean(true).writeVarInt(1).writeVarInt(index).writeVarInt(count);
        DecoderException refused = assertThrows(DecoderException.class,
                () -> SpeciesSyncPayload.STREAM_CODEC.decode(buf));
        assertTrue(refused.getMessage().contains("chunk"), refused.getMessage());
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
                () -> new SpeciesSyncPayload(true, WHOLE, projections(max + 1)));
    }

    /** About 170 bytes for each species. */
    @Test
    void theSevenSpeciesStayUnder1200Bytes() {
        SpeciesSyncPayload payload = new SpeciesSyncPayload(true, WHOLE, List.of(
                projection("brachiosaurus", 12.43F, "jurassic"),
                projection("dilophosaurus", 3.01F, "jurassic"),
                projection("gallimimus", 3.3F, "cretaceous"),
                projection("parasaurolophus", 4.25F, "cretaceous"),
                projection("triceratops", 3.0F, "cretaceous"),
                projection("tyrannosaurus_rex", 4.0F, "cretaceous"),
                projection("velociraptor", 2.1F, "cretaceous")));
        RegistryFriendlyByteBuf buf = newBuffer();
        SpeciesSyncPayload.STREAM_CODEC.encode(buf, payload);
        int bytes = buf.readableBytes();
        assertTrue(bytes < 1200, "seven species took " + bytes + " bytes");
    }

    /**
     * The seven Beta species with as many medians as their shipped files name, each with a layer name
     * of eight characters: the medians add most of the bytes of the join sync.
     */
    @Test
    void theSpeciesWithTheirMediansStayUnderSixKilobytes() throws IOException {
        SpeciesSyncPayload payload = new SpeciesSyncPayload(true, WHOLE, List.of(
                withShippedMedians("brachiosaurus", 12.43F, "jurassic"),
                withShippedMedians("dilophosaurus", 3.01F, "jurassic"),
                withShippedMedians("gallimimus", 3.3F, "cretaceous"),
                withShippedMedians("parasaurolophus", 4.25F, "cretaceous"),
                withShippedMedians("triceratops", 3.0F, "cretaceous"),
                withShippedMedians("tyrannosaurus_rex", 4.0F, "cretaceous"),
                withShippedMedians("velociraptor", 2.1F, "cretaceous")));
        RegistryFriendlyByteBuf buf = newBuffer();
        SpeciesSyncPayload.STREAM_CODEC.encode(buf, payload);
        int bytes = buf.readableBytes();
        assertTrue(bytes < 6144, "seven species with their medians took " + bytes + " bytes");
        assertEquals(payload, SpeciesSyncPayload.STREAM_CODEC.decode(buf));
    }

    /**
     * More than {@link SpeciesSyncPayload#MAX_MEDIANS} layer medians in all are refused on both
     * sides (F1.5 Task 8c): the decode of eleven projections of 96 medians each fails with a
     * {@link DecoderException} at the eleventh, before it reads on (the count here promises 256
     * projections, so a check after the list would fail on the missing bytes instead), and the
     * constructor refuses them; ten decode.
     */
    @Test
    void moreThan1024MediansInAllAreRejected() {
        assertEquals(1024, SpeciesSyncPayload.MAX_MEDIANS);
        int full = SpeciesProjection.MAX_MEDIANS;
        List<SpeciesProjection> tooMany = new ArrayList<>();
        for (int i = 0; i < 11; i++) {
            tooMany.add(projection("species_" + i, 1.0F, "cretaceous", full));
        }
        List<SpeciesProjection> fit = tooMany.subList(0, 10);

        assertEquals(fit, SpeciesSyncPayload.STREAM_CODEC.decode(wireBytes(fit)).species());
        RegistryFriendlyByteBuf overLimit = newBuffer();
        overLimit.writeBoolean(true);
        SpeciesSyncPayload.Chunk.STREAM_CODEC.encode(overLimit, WHOLE);
        overLimit.writeVarInt(SpeciesSyncPayload.MAX_SPECIES);
        for (SpeciesProjection projection : tooMany) {
            SpeciesProjection.STREAM_CODEC.encode(overLimit, projection);
        }
        DecoderException refused = assertThrows(DecoderException.class,
                () -> SpeciesSyncPayload.STREAM_CODEC.decode(overLimit));
        assertTrue(refused.getMessage().contains("projection 11 of 256"), refused.getMessage());
        assertThrows(IllegalArgumentException.class,
                () -> new SpeciesSyncPayload(true, WHOLE, tooMany));
    }

    /** The wire format by hand: the switch, the chunk, the count, then the projections. */
    private static RegistryFriendlyByteBuf wireBytes(int count) {
        return wireBytes(projections(count));
    }

    /** The wire format written by hand for {@code projections}. */
    private static RegistryFriendlyByteBuf wireBytes(List<SpeciesProjection> projections) {
        RegistryFriendlyByteBuf buf = newBuffer();
        buf.writeBoolean(true);
        SpeciesSyncPayload.Chunk.STREAM_CODEC.encode(buf, WHOLE);
        buf.writeVarInt(projections.size());
        for (SpeciesProjection projection : projections) {
            SpeciesProjection.STREAM_CODEC.encode(buf, projection);
        }
        return buf;
    }

    private static List<SpeciesProjection> projections(int count) {
        List<SpeciesProjection> projections = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            projections.add(projection("species_" + i, 1.0F + i % 14, "cretaceous"));
        }
        return projections;
    }

    private static SpeciesProjection projection(String path, float baseHeightBlocks,
                                                String period) {
        return new SpeciesProjection(Identifier.fromNamespaceAndPath("projectnublar", path),
                baseHeightBlocks, period);
    }

    private static SpeciesProjection projection(String path, float baseHeightBlocks,
                                                String period, int medians) {
        List<SpeciesProjection.LayerMedian> list = new ArrayList<>(medians);
        for (int i = 0; i < medians; i++) {
            list.add(new SpeciesProjection.LayerMedian(VariantLayer.ownSet("layer_" + (10 + i)),
                    i % 2 == 0 ? Gender.MALE : Gender.FEMALE, new Palette.Median(28.7F, 33.5F)));
        }
        return new SpeciesProjection(Identifier.fromNamespaceAndPath("projectnublar", path),
                baseHeightBlocks, period, list);
    }

    /** A projection with as many medians as the shipped file of the species names. */
    private static SpeciesProjection withShippedMedians(
            String species, float baseHeightBlocks, String period) throws IOException {
        String path = "/data/projectnublar/species/" + species + ".json";
        try (InputStream stream = SpeciesSyncPayloadTest.class.getResourceAsStream(path)) {
            assertNotNull(stream, path + " is not on the test class path");
            Reader reader = new InputStreamReader(stream, StandardCharsets.UTF_8);
            SpeciesData data =
                    SpeciesData.CODEC
                            .parse(JsonOps.INSTANCE, GsonHelper.parse(reader))
                            .getOrThrow();
            int medians =
                    Math.toIntExact(
                            data.look().palettes().stream()
                                    .filter(layer -> layer.median().isPresent())
                                    .count());
            assertTrue(medians > 0, species + " names no median");
            return projection(species, baseHeightBlocks, period, medians);
        }
    }

    private static RegistryFriendlyByteBuf newBuffer() {
        return RegistryFriendlyByteBuf.decorator(RegistryAccess.EMPTY)
                .apply(new FriendlyByteBuf(Unpooled.buffer()));
    }
}
