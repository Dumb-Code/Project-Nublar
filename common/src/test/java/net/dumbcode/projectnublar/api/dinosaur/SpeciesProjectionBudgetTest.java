package net.dumbcode.projectnublar.api.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.handler.codec.DecoderException;
import io.netty.handler.codec.EncoderException;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.animation.IdleHabits;
import net.dumbcode.projectnublar.api.fossil.BiomeGroup;
import net.dumbcode.projectnublar.data.SpeciesRegistry;
import net.dumbcode.projectnublar.network.s2c.SpeciesSyncPayload;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.Identifier;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.InclusiveRange;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * The size of the species sync: the largest projection that the byte bounds allow, 256 of them in
 * chunks that each stay inside the budget of one payload, and the seven shipped species.
 */
class SpeciesProjectionBudgetTest {
    private static final int BUDGET = 524_288;

    /** The shipped species, each under a vanilla type that stands in for it. */
    private static final List<String> SHIPPED =
            List.of(
                    "tyrannosaurus_rex",
                    "velociraptor",
                    "dilophosaurus",
                    "gallimimus",
                    "triceratops",
                    "brachiosaurus",
                    "parasaurolophus");

    /** Every biome group, by its name in a species file. */
    private static final List<String> GROUPS =
            List.of(
                    "desert",
                    "badlands",
                    "plains",
                    "forest",
                    "taiga",
                    "hills",
                    "swamp",
                    "river",
                    "caves");

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    /**
     * 10,186 bytes without the skin data; then 1 for the count of the sets, 190 for the base set,
     * 222 for each of the 16 others, 93 for the gait of the species, 1,257 for those of eight more
     * models (65 for each name and 92 for each gait) and 13 for the eyeshine; 17 for the size
     * weights of the two sexes; and 821 for the idle habits: 34 for each of 24 acts, 2 for each
     * calm number and 1 for the count. The medians are not in it: 8 bytes each, and all species
     * together have at most 1,024.
     */
    @Test
    void oneBoundSizedProjectionWithSeventeenSetsHasTheWorstCaseSize() {
        SpeciesProjection projection = boundSized(0, 0);
        ByteBuf buf = Unpooled.buffer();

        SpeciesProjection.STREAM_CODEC.encode(buf, projection);

        assertEquals(17, projection.skins().sets().size());
        assertEquals(16_283, buf.readableBytes());
        assertEquals(16_283, projection.encodedBytes());
        assertEquals(16_267, projection.withSizeWeights(Optional.empty()).encodedBytes());
        assertEquals(projection, SpeciesProjection.STREAM_CODEC.decode(buf));
    }

    /**
     * The largest species that a species file can make: 96 palette entries with a median, 16 skin
     * sets with a model of their own, each biome group in one set, and a gait for each of nine
     * models. It takes one chunk.
     */
    @Test
    void theLargestSpeciesWithSeventeenEntriesStaysInsideItsChunks() {
        List<SpeciesData.Variant> variants = new ArrayList<>();
        for (int i = 0; i < 16; i++) {
            variants.add(
                    new SpeciesData.Variant(
                            "v".repeat(30) + (10 + i),
                            "t".repeat(32),
                            i < 9 ? List.of(GROUPS.get(i)) : List.of(),
                            Optional.of(new SkinModel(id("m", 64), 4.1, 6.7, 5.3)),
                            0.65,
                            SkinProfile.Overrides.NONE));
        }
        JsonObject json = SpeciesDataCodecTest.toJson(SpeciesDataCodecTest.full());
        JsonObject movement = json.getAsJsonObject("movement");
        JsonElement gait =
                SpeciesGait.CODEC.encodeStart(JsonOps.INSTANCE, boundSizedGait()).getOrThrow();
        JsonObject gaitByModel = new JsonObject();
        boundSizedModels().keySet().forEach(model -> gaitByModel.add(model, gait));
        movement.add("gait", gait);
        movement.add("gait_by_model", gaitByModel);
        SpeciesData species = SpeciesDataCodecTest.parse(json).getOrThrow();
        assertEquals(List.of(), SpeciesValidation.ruleBreaks(species));
        SkinData skins = SkinData.of(species.withLook(species.look().withVariants(variants)));
        SpeciesProjection largest = boundSized(0, 96, skins);

        List<SpeciesSyncPayload> payloads =
                SpeciesSyncPayload.ofSnapshot(true, Integer.MAX_VALUE, List.of(largest));

        assertEquals(17, skins.sets().size());
        assertEquals(16_786, largest.encodedBytes());
        assertEquals(1, payloads.size());
        RegistryFriendlyByteBuf buf = encoded(payloads.getFirst());
        assertTrue(buf.readableBytes() <= BUDGET, "one species: " + buf.readableBytes());
        assertEquals(List.of(largest), SpeciesSyncPayload.STREAM_CODEC.decode(buf).species());
    }

    /**
     * The first 1,024 layer entries have a median: 10 whole species and 64 entries of the 11th.
     * With their 8,192 bytes the first 32 species need 524,352 bytes: 64 more than a chunk has.
     */
    @Test
    void twoHundredFiftySixBoundSizedProjectionsGoOutInChunksOfAtMost524288Bytes() {
        List<SpeciesProjection> species = new ArrayList<>();
        for (int i = 0; i < 256; i++) {
            species.add(boundSized(i, Math.clamp(1_024 - 96 * i, 0, 96)));
        }

        // A generation of five bytes, the largest header.
        List<SpeciesSyncPayload> payloads =
                SpeciesSyncPayload.ofSnapshot(true, Integer.MAX_VALUE, species);

        assertEquals(9, payloads.size());
        List<SpeciesProjection> received = new ArrayList<>();
        int total = 0;
        for (int i = 0; i < 9; i++) {
            RegistryFriendlyByteBuf buf = encoded(payloads.get(i));
            assertTrue(buf.readableBytes() <= BUDGET, "chunk " + i + ": " + buf.readableBytes());
            total += buf.readableBytes();
            SpeciesSyncPayload decoded = SpeciesSyncPayload.STREAM_CODEC.decode(buf);
            assertEquals(new SpeciesSyncPayload.Chunk(Integer.MAX_VALUE, i, 9), decoded.chunk());
            received.addAll(decoded.species());
        }
        assertEquals(species, received);
        assertEquals(1_024, SpeciesSyncPayload.medianCount(received));
        Constants.LOG.info("256 bound-sized species projections take {} bytes in 9 chunks", total);
    }

    @Test
    void theShippedSpeciesAreOneChunk() throws IOException {
        List<EntityType<?>> standIns =
                List.of(
                        EntityTypes.COW,
                        EntityTypes.SHEEP,
                        EntityTypes.PIG,
                        EntityTypes.CHICKEN,
                        EntityTypes.GOAT,
                        EntityTypes.FOX,
                        EntityTypes.WOLF);
        Map<EntityType<?>, SpeciesData> records = new HashMap<>();
        for (int i = 0; i < SHIPPED.size(); i++) {
            records.put(standIns.get(i), shippedWithSentHabits(SHIPPED.get(i)));
        }
        Map<EntityType<?>, SpeciesData> before = SpeciesRegistry.records();
        // The sync sends the breeding switch too, and the unit tests load no file to read it from.
        SpeciesRegistry.acceptSync(
                new SpeciesSyncPayload(true, new SpeciesSyncPayload.Chunk(1, 0, 1), List.of()));
        try {
            SpeciesRegistry.replace(records);

            List<SpeciesSyncPayload> payloads = SpeciesRegistry.syncPayloads();

            assertEquals(1, payloads.size());
            assertEquals(7, payloads.getFirst().species().size());
            assertEquals(1, payloads.getFirst().chunk().count());
            RegistryFriendlyByteBuf buf = encoded(payloads.getFirst());
            Constants.LOG.info(
                    "The species sync of the 7 shipped species takes {} bytes",
                    buf.readableBytes());
            assertEquals(payloads.getFirst(), SpeciesSyncPayload.STREAM_CODEC.decode(buf));
        } finally {
            SpeciesRegistry.replace(before);
            SpeciesRegistry.clearProjections();
        }
    }

    /** A shipped file without the idle keys that no client gets, so the sync reads back equal. */
    private static SpeciesData shippedWithSentHabits(String species) throws IOException {
        JsonObject json = SpeciesDataCodecTest.toJson(shipped(species));
        json.getAsJsonObject("behaviour")
                .getAsJsonObject("idle")
                .keySet()
                .retainAll(List.of("calm_ticks", "acts"));
        return SpeciesDataCodecTest.parse(json).getOrThrow();
    }

    /**
     * What the clients get of the two sexes: only the female Dilophosaurus is larger than its male.
     * An average Triceratops or Tyrannosaurus is larger than the base height of its species.
     */
    @Test
    void theSyncCarriesTheSizeOfEachSexOfTheShippedSpecies() throws IOException {
        Map<EntityType<?>, SpeciesData> before = SpeciesRegistry.records();
        try {
            for (String species : SHIPPED) {
                SpeciesRegistry.replace(Map.of(EntityTypes.COW, shipped(species)));
                SpeciesProjection sent = sentAndRead();

                double male =
                        switch (species) {
                            case "triceratops" -> 1.1667;
                            case "tyrannosaurus_rex" -> 1.25;
                            case "brachiosaurus" -> 1.0861;
                            default -> 1.0;
                        };
                assertEquals(male, sent.sizeWeightOf(Gender.MALE), species);
                double female = species.equals("dilophosaurus") ? 1.1 : male;
                assertEquals(female, sent.sizeWeightOf(Gender.FEMALE), species);
            }
        } finally {
            SpeciesRegistry.replace(before);
            SpeciesRegistry.clearProjections();
        }
    }

    /**
     * Each client picks the acts of the animals itself, by the two parts of the habits that it
     * gets. The strolls and the looks are the work of the server, so they are not sent.
     */
    @Test
    void theSyncCarriesTheIdleHabitsOfTheShippedSpecies() throws IOException {
        Map<EntityType<?>, SpeciesData> before = SpeciesRegistry.records();
        try {
            for (String species : SHIPPED) {
                SpeciesData file = shipped(species);
                SpeciesRegistry.replace(Map.of(EntityTypes.COW, file));

                IdleHabits ofFile = file.behaviour().idle();
                IdleHabits read = sentAndRead().idle();
                assertEquals(ofFile.calmTicks(), read.calmTicks(), species);
                assertEquals(ofFile.actWeights(), read.actWeights(), species);
                assertNotEquals(IdleHabits.DEFAULT.strolls(), ofFile.strolls(), species);
                assertEquals(IdleHabits.DEFAULT.strolls(), read.strolls(), species);
                assertEquals(IdleHabits.DEFAULT.looks(), read.looks(), species);
            }
        } finally {
            SpeciesRegistry.replace(before);
            SpeciesRegistry.clearProjections();
        }
    }

    /** The one loaded species, as a client reads it. */
    private static SpeciesProjection sentAndRead() {
        SpeciesRegistry.acceptSync(
                new SpeciesSyncPayload(true, new SpeciesSyncPayload.Chunk(1, 0, 1), List.of()));
        RegistryFriendlyByteBuf buf = encoded(SpeciesRegistry.syncPayloads().getFirst());
        return SpeciesSyncPayload.STREAM_CODEC.decode(buf).species().getFirst();
    }

    @Test
    void anEntityTypeIdOf65BytesIsRefused() {
        Identifier id = id("t", 65);
        assertThrows(
                EncoderException.class,
                () -> new SpeciesProjection(id, 1F, "cretaceous").encodedBytes());

        ByteBuf forged = Unpooled.buffer();
        Identifier.STREAM_CODEC.encode(forged, id);
        assertBoundRefuses(forged, "at most 64");
    }

    @Test
    void aPeriodOf33BytesIsRefused() {
        String period = "p".repeat(33);
        assertThrows(
                EncoderException.class,
                () -> new SpeciesProjection(id("t", 64), 1F, period).encodedBytes());

        ByteBuf forged = Unpooled.buffer();
        Identifier.STREAM_CODEC.encode(forged, id("t", 64));
        forged.writeFloat(1F);
        ByteBufCodecs.STRING_UTF8.encode(forged, period);
        assertBoundRefuses(forged, "at most 32");
    }

    @Test
    void anEggModelAVariantAndALayerOverTheirBoundsAreRefused() {
        SpeciesProjection good = boundSized(0, 0);
        SpeciesProjection longEggModel =
                new SpeciesProjection(
                        good.entityType(),
                        1F,
                        "cretaceous",
                        List.of(),
                        Optional.of(id("e", 65)),
                        0,
                        1,
                        1,
                        1F,
                        1F,
                        1F);
        assertThrows(EncoderException.class, longEggModel::encodedBytes);

        ByteBuf longVariant = Unpooled.buffer();
        ByteBufCodecs.STRING_UTF8.encode(longVariant, "v".repeat(33));
        assertThrows(
                DecoderException.class,
                () -> SpeciesProjection.LayerMedian.STREAM_CODEC.decode(longVariant));

        ByteBuf longLayer = Unpooled.buffer();
        ByteBufCodecs.STRING_UTF8.encode(longLayer, "");
        ByteBufCodecs.STRING_UTF8.encode(longLayer, "€".repeat(22));
        assertThrows(
                DecoderException.class,
                () -> SpeciesProjection.LayerMedian.STREAM_CODEC.decode(longLayer));
    }

    private static void assertBoundRefuses(ByteBuf forged, String bound) {
        DecoderException refused =
                assertThrows(
                        DecoderException.class,
                        () -> SpeciesProjection.STREAM_CODEC.decode(forged));
        assertTrue(refused.getMessage().contains(bound), refused.getMessage());
    }

    /** A projection whose every text and number takes the most bytes that it can. */
    private static SpeciesProjection boundSized(int species, int medians) {
        return boundSized(species, medians, boundSizedSkins());
    }

    /**
     * 17 sets, each with a folder, a model and all nine biome groups: more than a species record
     * can give, because its base set has no folder and no model, and each group is in one set. The
     * species has a gait on four legs, and one for each of eight more models.
     */
    private static SkinData boundSizedSkins() {
        Optional<SpeciesGait> gait = Optional.of(boundSizedGait());
        Map<String, SpeciesGait> gaitByModel = boundSizedModels();
        List<SkinData.Entry> sets = new ArrayList<>();
        for (int i = 0; i < 17; i++) {
            sets.add(
                    new SkinData.Entry(
                            new SkinSet(
                                    i == 0 ? "" : "v".repeat(30) + (10 + i),
                                    "t".repeat(32),
                                    List.of(BiomeGroup.values()),
                                    Optional.of(new SkinModel(id("m", 64), 4.1, 6.7, 5.3)),
                                    new SkinNumbers(
                                            4.2, 2.1, 6.4, 1.9, 9.1, 14.3, gait, gaitByModel),
                                    0.65)));
        }
        return new SkinData(sets, Optional.of(new SpeciesData.Eyeshine(0xC8F03C, 0.4)));
    }

    private static Map<String, SpeciesGait> boundSizedModels() {
        Map<String, SpeciesGait> gaits = new HashMap<>();
        for (int i = 0; i < 8; i++) {
            gaits.put("m".repeat(62) + (10 + i), boundSizedGait());
        }
        return gaits;
    }

    private static SpeciesGait boundSizedGait() {
        return new SpeciesGait(
                Optional.of(1.5),
                0.84,
                3.89,
                2.51,
                3.56,
                0.01,
                new SpeciesGait.LegShifts(-0.034, 0.084, Optional.of(-0.18), Optional.of(0.14)),
                Optional.of(5.95),
                Optional.of(new SpeciesGait.UprightWalk(3.1, 6.4)));
    }

    private static SpeciesProjection boundSized(int species, int medians, SkinData skins) {
        List<SpeciesProjection.LayerMedian> layers = new ArrayList<>();
        for (int i = 0; i < 96; i++) {
            layers.add(
                    new SpeciesProjection.LayerMedian(
                            new VariantLayer("v".repeat(32), "l".repeat(62) + (10 + i % 90)),
                            i < 90 ? Gender.MALE : Gender.FEMALE,
                            i < medians ? new Palette.Median(28.7F, 33.5F) : null,
                            0x6D553C));
        }
        return new SpeciesProjection(
                id("t" + (1_000 + species), 64),
                4F,
                "p".repeat(32),
                layers,
                Optional.of(id("e", 64)),
                0xE8D8C0,
                0.75,
                Integer.MAX_VALUE,
                10F,
                15F,
                3_820F,
                1.5F,
                skins,
                Optional.of(new SpeciesData.GenderSizeWeights(1.0, 1.1)),
                boundSizedIdle());
    }

    private static IdleHabits boundSizedIdle() {
        Map<String, Integer> acts = new HashMap<>();
        for (int i = 0; i < 24; i++) {
            acts.put("a".repeat(30) + (10 + i), 100);
        }
        return new IdleHabits(new InclusiveRange<>(200, 600), acts);
    }

    /** An id of {@code bytes} bytes that starts with {@code start}. */
    private static Identifier id(String start, int bytes) {
        String path = start + "x".repeat(bytes - "projectnublar:".length() - start.length());
        return Constants.modLoc(path);
    }

    private static RegistryFriendlyByteBuf encoded(SpeciesSyncPayload payload) {
        RegistryFriendlyByteBuf buf =
                new RegistryFriendlyByteBuf(Unpooled.buffer(), RegistryAccess.EMPTY);
        SpeciesSyncPayload.STREAM_CODEC.encode(buf, payload);
        return buf;
    }

    private static SpeciesData shipped(String species) throws IOException {
        String path = "/data/projectnublar/species/" + species + ".json";
        try (InputStream stream = SpeciesProjectionBudgetTest.class.getResourceAsStream(path)) {
            assertNotNull(stream, path + " is not on the test class path");
            Reader reader = new InputStreamReader(stream, StandardCharsets.UTF_8);
            return SpeciesData.CODEC.parse(JsonOps.INSTANCE, GsonHelper.parse(reader)).getOrThrow();
        }
    }
}
