package net.dumbcode.projectnublar.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import io.netty.buffer.Unpooled;
import io.netty.handler.codec.DecoderException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.Gender;
import net.dumbcode.projectnublar.api.dinosaur.LayerColour;
import net.dumbcode.projectnublar.api.dinosaur.Palette;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesProjection;
import net.dumbcode.projectnublar.api.dinosaur.VariantLayer;
import net.dumbcode.projectnublar.config.NublarFeatures;
import net.dumbcode.projectnublar.network.s2c.SpeciesSyncPayload;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.Identifier;
import net.minecraft.util.InclusiveRange;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.Logger;
import org.apache.logging.log4j.core.appender.AbstractAppender;
import org.apache.logging.log4j.core.config.Property;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * The client half of {@link SpeciesRegistry} (engineering backlog M0.B00 "Species data"): the
 * snapshot that a client installs from the server's {@link SpeciesSyncPayload} chunks, and the
 * payloads that the server builds from its current load. Each test puts back the static state it
 * changed. No field reads {@code EntityTypes}: that class needs the bootstrap of
 * {@link #bootstrap()}.
 */
class SpeciesRegistryTest {
    private static final double DELTA = 1e-6;
    /** An entity id that no registry of the unit tests holds, as a server mod the client lacks. */
    private static final Identifier ABSENT_TYPE =
            Identifier.fromNamespaceAndPath("othermod", "raptor");

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    /**
     * A projection of a type the client has is kept; one it does not have is left out, not filed
     * under the entity registry's default type (the pig).
     */
    @Test
    void acceptProjectionsKeepsKnownTypesAndSkipsTheRest() {
        assertTrue(BuiltInRegistries.ENTITY_TYPE.getOptional(ABSENT_TYPE).isEmpty());
        SpeciesProjection cow =
                new SpeciesProjection(EntityType.getKey(EntityTypes.COW), 1.4F, "cretaceous");
        try {
            SpeciesRegistry.acceptProjections(
                    List.of(cow, new SpeciesProjection(ABSENT_TYPE, 9F, "jurassic")));

            assertEquals(cow, SpeciesRegistry.projection(EntityTypes.COW));
            assertNull(SpeciesRegistry.projection(EntityTypes.PIG), "the absent id is left out");
            assertNull(SpeciesRegistry.projection(EntityTypes.SHEEP), "no projection came for it");
        } finally {
            SpeciesRegistry.clearProjections();
        }
    }

    @Test
    void clearProjectionsRemovesWhatTheServerSent() {
        SpeciesRegistry.acceptProjections(
                List.of(new SpeciesProjection(EntityType.getKey(EntityTypes.COW), 1.4F,
                        "cretaceous")));

        SpeciesRegistry.clearProjections();

        assertNull(SpeciesRegistry.projection(EntityTypes.COW));
    }

    @Test
    void theSyncPayloadCarriesOneProjectionPerRecordWithItsBaseHeightAndPeriod() {
        Identifier cow = EntityType.getKey(EntityTypes.COW);
        Identifier sheep = EntityType.getKey(EntityTypes.SHEEP);
        Map<EntityType<?>, SpeciesData> recordsBefore = SpeciesRegistry.records();
        giveBreedingSwitch(true);
        try {
            SpeciesRegistry.replace(Map.of(EntityTypes.COW, record(1.4, "jurassic"),
                    EntityTypes.SHEEP, record(1.3, "triassic")));

            SpeciesSyncPayload payload = onlyPayload();

            assertTrue(payload.breedingEnabled());
            assertEquals(2, payload.species().size(), payload.species().toString());
            Set<Identifier> types = new HashSet<>();
            for (SpeciesProjection projection : payload.species()) {
                types.add(projection.entityType());
                boolean isCow = projection.entityType().equals(cow);
                assertEquals(isCow ? 1.4 : 1.3, projection.baseHeightBlocks(), DELTA,
                        projection.toString());
                assertEquals(isCow ? "jurassic" : "triassic", projection.period(),
                        projection.toString());
            }
            assertEquals(Set.of(cow, sheep), types);
        } finally {
            SpeciesRegistry.replace(recordsBefore);
            SpeciesRegistry.clearProjections();
        }
    }

    /**
     * A client of a dedicated server has no species record, so the sync carries the median of
     * each palette entry that names one (F1.5 Task 8c): with its layer and sex, and none for an
     * entry without one.
     */
    @Test
    void theSyncPayloadCarriesTheMedianOfEachPaletteEntryThatNamesOne() {
        Palette palette = new Palette(new InclusiveRange<>(20, 40), new InclusiveRange<>(20, 30),
                new InclusiveRange<>(26, 34), 10);
        Palette.Median baseMedian = new Palette.Median(28.7F, 33.5F);
        List<Palette.Layer> palettes = List.of(
                new Palette.Layer(VariantLayer.ownSet("base"), Optional.of(Gender.MALE),
                        List.of(palette), Optional.empty(), Optional.of(baseMedian)),
                new Palette.Layer(VariantLayer.ownSet("belly"), List.of(palette),
                        Optional.empty()));
        SpeciesData coloured = withPalettes(record(1.4, "jurassic"), palettes);
        Map<EntityType<?>, SpeciesData> recordsBefore = SpeciesRegistry.records();
        giveBreedingSwitch(true);
        try {
            SpeciesRegistry.replace(Map.of(EntityTypes.COW, coloured));

            SpeciesProjection projection = onlyPayload().species().get(0);

            assertEquals(List.of(new SpeciesProjection.LayerMedian(VariantLayer.ownSet("base"),
                    Gender.MALE, baseMedian, 0x6D553C)), projection.medians());
            assertEquals(2, projection.layers().size());
            assertEquals(VariantLayer.ownSet("belly"), projection.layers().getLast().layer());
            assertNull(projection.layers().getLast().median());
        } finally {
            SpeciesRegistry.replace(recordsBefore);
            SpeciesRegistry.clearProjections();
        }
    }

    /**
     * Each entry carries the colour that its layer is painted in (F1.5b, D924): the centre of its
     * palettes, for an offset layer the offset on its source of the same sex, and white for an
     * entry that names no layer with palettes.
     */
    @Test
    void theSyncPayloadCarriesThePaintedColourOfEachPaletteEntry() {
        Palette palette = new Palette(new InclusiveRange<>(20, 40), new InclusiveRange<>(20, 30),
                new InclusiveRange<>(26, 34), 10);
        Palette.Layer maleBase = new Palette.Layer(VariantLayer.ownSet("base"),
                Optional.of(Gender.MALE), List.of(palette), Optional.empty(),
                Optional.of(new Palette.Median(28.7F, 33.5F)));
        Palette.Layer femaleBase = new Palette.Layer(VariantLayer.ownSet("base"),
                Optional.of(Gender.FEMALE), List.of(palette), Optional.empty());
        Palette.Layer maleOutline = outline(Gender.MALE, "base");
        Palette.Layer femaleOutline = outline(Gender.FEMALE, "base");
        Palette.Layer lost = outline(Gender.MALE, "back");
        Map<EntityType<?>, SpeciesData> recordsBefore = SpeciesRegistry.records();
        giveBreedingSwitch(true);
        try {
            SpeciesRegistry.replace(Map.of(EntityTypes.COW, withPalettes(record(1.4, "jurassic"),
                    List.of(femaleOutline, maleBase, femaleBase, maleOutline, lost))));

            List<SpeciesProjection.LayerMedian> layers =
                    onlyPayload().species().getFirst().layers();

            assertEquals(List.of(0x46332A, 0x6D553C, 0x5F4C39, 0x523A2D, LayerColour.MAX_RGB),
                    layers.stream().map(SpeciesProjection.LayerMedian::paintedRgb).toList());
        } finally {
            SpeciesRegistry.replace(recordsBefore);
            SpeciesRegistry.clearProjections();
        }
    }

    private static Palette.Layer outline(Gender sex, String from) {
        return new Palette.Layer(VariantLayer.ownSet("outline_" + from), Optional.of(sex),
                List.of(), Optional.of(new Palette.Offset(from, -10, 0, -8)));
    }

    /**
     * The medians stop at the payload's limit (F1.5 Task 8c): eleven species with 96 medians each
     * would be 1056; the first ten fit, the last is sent without its medians, and the payload
     * builds.
     */
    @Test
    void theSyncStopsTheMediansAtThePayloadsLimit() {
        List<EntityType<?>> types = List.of(EntityTypes.COW, EntityTypes.SHEEP, EntityTypes.PIG,
                EntityTypes.CHICKEN, EntityTypes.GOAT, EntityTypes.FOX, EntityTypes.WOLF,
                EntityTypes.CAT, EntityTypes.RABBIT, EntityTypes.LLAMA, EntityTypes.HORSE);
        Map<EntityType<?>, SpeciesData> records = new HashMap<>();
        for (EntityType<?> type : types) {
            records.put(type, withMedians(record(1.4, "jurassic"), SpeciesProjection.MAX_MEDIANS));
        }
        Map<EntityType<?>, SpeciesData> recordsBefore = SpeciesRegistry.records();
        giveBreedingSwitch(true);
        try {
            SpeciesRegistry.replace(records);

            SpeciesSyncPayload payload = onlyPayload();

            assertEquals(types.size(), payload.species().size());
            assertEquals(10 * SpeciesProjection.MAX_MEDIANS,
                    SpeciesSyncPayload.medianCount(payload.species()));
            for (SpeciesProjection projection : payload.species()) {
                assertEquals(SpeciesProjection.MAX_MEDIANS, projection.layers().size());
                assertEquals(
                        VariantLayer.ownSet("layer_95"), projection.layers().getLast().layer());
                assertEquals(Gender.MALE, projection.layers().getLast().sex());
            }
        } finally {
            SpeciesRegistry.replace(recordsBefore);
            SpeciesRegistry.clearProjections();
        }
    }

    /** The build took its load, then a reload published another one before the build ended. */
    @Test
    void aPayloadBuiltDuringAReloadCarriesTheGenerationOfItsOwnRecords() {
        var taken = new SpeciesRegistry.Snapshot(
                Map.of(EntityTypes.COW, record(1.4, "jurassic")), 7_000);
        Map<EntityType<?>, SpeciesData> recordsBefore = SpeciesRegistry.records();
        try {
            SpeciesRegistry.replace(Map.of(EntityTypes.COW, record(2.8, "triassic")));

            SpeciesSyncPayload payload = taken.payloads(true).getFirst();

            assertEquals(7_000, payload.chunk().generation());
            assertEquals("jurassic", payload.species().getFirst().period());
            giveBreedingSwitch(true);
            assertEquals(SpeciesRegistry.generation(), onlyPayload().chunk().generation());
            assertEquals("triassic", onlyPayload().species().getFirst().period());
        } finally {
            SpeciesRegistry.replace(recordsBefore);
            SpeciesRegistry.clearProjections();
        }
    }

    /**
     * The byte budget stops a payload before the first species that does not fit, and the next
     * payload starts with that species, so every species goes out, in order.
     */
    @Test
    void theByteBudgetStopsBeforeTheFirstSpeciesThatDoesNotFit() {
        SpeciesData large = withLongLayers(record(1.4, "p".repeat(32)));
        Map<EntityType<?>, SpeciesData> records = new HashMap<>();
        BuiltInRegistries.ENTITY_TYPE.stream().limit(60).forEach(type -> records.put(type, large));
        Map<EntityType<?>, SpeciesData> before = SpeciesRegistry.records();
        giveBreedingSwitch(true);
        try {
            SpeciesRegistry.replace(records);

            List<SpeciesSyncPayload> payloads = SpeciesRegistry.syncPayloads();

            assertEquals(2, payloads.size());
            List<Identifier> sent = new ArrayList<>();
            for (SpeciesSyncPayload payload : payloads) {
                payload.species().forEach(projection -> sent.add(projection.entityType()));
            }
            assertEquals(SpeciesRegistry.records().keySet().stream()
                    .map(EntityType::getKey).toList(), sent);
            List<SpeciesProjection> over = new ArrayList<>(payloads.getFirst().species());
            over.add(payloads.getLast().species().getFirst());
            assertThrows(IllegalArgumentException.class, () -> new SpeciesSyncPayload(
                    true, new SpeciesSyncPayload.Chunk(1, 0, 1), over));
            assertOverBudgetDecodeFails(over);
        } finally {
            SpeciesRegistry.replace(before);
            SpeciesRegistry.clearProjections();
        }
    }

    /** Bypass the sending constructor to exercise the receiving limit on complete wire data. */
    private static void assertOverBudgetDecodeFails(List<SpeciesProjection> over) {
        var buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), RegistryAccess.EMPTY);
        try {
            buf.writeBoolean(true);
            SpeciesSyncPayload.Chunk.STREAM_CODEC.encode(
                    buf, new SpeciesSyncPayload.Chunk(1, 0, 1));
            buf.writeVarInt(over.size());
            for (SpeciesProjection projection : over) {
                SpeciesProjection.STREAM_CODEC.encode(buf, projection);
            }
            DecoderException error = assertThrows(DecoderException.class,
                    () -> SpeciesSyncPayload.STREAM_CODEC.decode(buf));
            assertTrue(error.getMessage().contains("bytes"), error.getMessage());
        } finally {
            buf.release();
        }
    }

    /** {@code base} with 96 palette entries whose two names are as long as the sync allows. */
    private static SpeciesData withLongLayers(SpeciesData base) {
        List<Palette.Layer> palettes = new ArrayList<>();
        for (int i = 0; i < 96; i++) {
            palettes.add(new Palette.Layer(
                    new VariantLayer("v".repeat(32), "l".repeat(62) + (10 + i % 90)),
                    Optional.of(i < 90 ? Gender.MALE : Gender.FEMALE), List.of(),
                    Optional.empty(), Optional.empty()));
        }
        return withPalettes(base, palettes);
    }

    /** The six files as the game loads them, each under a vanilla type that stands in for it. */
    @Test
    void theGrowthTurnAndMassValuesOfEachShippedSpeciesReachTheProjection() {
        Map<Identifier, EntityType<?>> standIns = Map.of(
                Constants.modLoc("tyrannosaurus_rex"), EntityTypes.COW,
                Constants.modLoc("velociraptor"), EntityTypes.SHEEP,
                Constants.modLoc("dilophosaurus"), EntityTypes.PIG,
                Constants.modLoc("gallimimus"), EntityTypes.CHICKEN,
                Constants.modLoc("triceratops"), EntityTypes.GOAT,
                Constants.modLoc("brachiosaurus"), EntityTypes.FOX,
                Constants.modLoc("parasaurolophus"), EntityTypes.WOLF);
        Map<Identifier, JsonElement> files = new HashMap<>();
        for (Identifier file : standIns.keySet()) {
            files.put(file, SpeciesReloadListener.builtInFile(file).orElseThrow());
        }
        Map<EntityType<?>, SpeciesData> recordsBefore = SpeciesRegistry.records();
        giveBreedingSwitch(true);
        try {
            SpeciesRegistry.replace(SpeciesReloadListener.decodeAll(files,
                    SpeciesReloadListener::builtInFile,
                    id -> Optional.ofNullable(standIns.get(id)), Assertions::fail));

            SpeciesRegistry.acceptSync(onlyPayload());

            assertGrowthTurnAndMass(EntityTypes.COW, 45, 15F, 3_820F);
            assertGrowthTurnAndMass(EntityTypes.SHEEP, 29, 20F, 425F);
            assertGrowthTurnAndMass(EntityTypes.PIG, 31, 18F, 400F);
            assertGrowthTurnAndMass(EntityTypes.CHICKEN, 31, 20F, 600F);
            assertGrowthTurnAndMass(EntityTypes.GOAT, 47, 15F, 6_940F);
            assertGrowthTurnAndMass(EntityTypes.FOX, 57, 12F, 56_400F);
        } finally {
            SpeciesRegistry.replace(recordsBefore);
            SpeciesRegistry.clearProjections();
        }
    }

    /** The adult turn rate is 10 degrees per tick in each of the six files. */
    private static void assertGrowthTurnAndMass(
            EntityType<?> standIn, int growthDays, float hatchlingTurnRate, float adultMassKg) {
        SpeciesProjection projection = SpeciesRegistry.projection(standIn);
        assertEquals(growthDays, projection.growthDays(), standIn.toString());
        assertEquals(10F, projection.turnRateDegPerTick(), DELTA, standIn.toString());
        assertEquals(hatchlingTurnRate, projection.hatchlingTurnRateDegPerTick(), DELTA,
                standIn.toString());
        assertEquals(adultMassKg, projection.adultMassKg(), DELTA, standIn.toString());
    }

    @Test
    void theClientInstallsOnlyWhenEveryChunkIsThere() {
        try {
            SpeciesRegistry.acceptSync(chunk(5, 2, 3, EntityTypes.PIG));
            SpeciesRegistry.acceptSync(chunk(5, 0, 3, EntityTypes.COW));

            assertEquals(Map.of(), SpeciesRegistry.projections());
            assertEquals(0, SpeciesRegistry.projectionGeneration());

            SpeciesRegistry.acceptSync(chunk(5, 1, 3, EntityTypes.SHEEP));

            assertEquals(Set.of(EntityTypes.COW, EntityTypes.SHEEP, EntityTypes.PIG),
                    SpeciesRegistry.projections().keySet());
            assertEquals(5, SpeciesRegistry.projectionGeneration());
        } finally {
            SpeciesRegistry.clearProjections();
        }
    }

    @Test
    void aChunkOfANewGenerationDiscardsTheStaging() {
        try {
            SpeciesRegistry.acceptSync(chunk(5, 0, 2, EntityTypes.COW));
            SpeciesRegistry.acceptSync(chunk(6, 1, 2, EntityTypes.SHEEP));

            assertEquals(Map.of(), SpeciesRegistry.projections(), "two halves of two loads");

            SpeciesRegistry.acceptSync(chunk(6, 0, 2, EntityTypes.PIG));

            assertEquals(Set.of(EntityTypes.SHEEP, EntityTypes.PIG),
                    SpeciesRegistry.projections().keySet());
            assertEquals(6, SpeciesRegistry.projectionGeneration());
        } finally {
            SpeciesRegistry.clearProjections();
        }
    }

    @Test
    void aSecondChunkWithTheSameIndexIsRefused() {
        try {
            SpeciesRegistry.acceptSync(chunk(5, 0, 2, EntityTypes.COW));
            SpeciesRegistry.acceptSync(chunk(5, 0, 2, EntityTypes.SHEEP));

            assertEquals(Map.of(), SpeciesRegistry.projections(), "chunk 1 is not there yet");

            SpeciesRegistry.acceptSync(chunk(5, 1, 2, EntityTypes.PIG));

            assertEquals(Set.of(EntityTypes.COW, EntityTypes.PIG),
                    SpeciesRegistry.projections().keySet(), "the first chunk 0 stays");
        } finally {
            SpeciesRegistry.clearProjections();
        }
    }

    @Test
    void aChunkWithAnotherCountDiscardsTheStaging() {
        try {
            SpeciesRegistry.acceptSync(chunk(5, 0, 3, EntityTypes.COW));
            SpeciesRegistry.acceptSync(chunk(5, 1, 2, EntityTypes.SHEEP));
            SpeciesRegistry.acceptSync(chunk(5, 0, 2, EntityTypes.PIG));

            assertEquals(Set.of(EntityTypes.SHEEP, EntityTypes.PIG),
                    SpeciesRegistry.projections().keySet());
        } finally {
            SpeciesRegistry.clearProjections();
        }
    }

    /** Each chunk is within the limit of one payload, so only the receiver can refuse them. */
    @Test
    void sixteenChunksOf256SpeciesEachAreRefusedAtThe257thSpecies() {
        SpeciesProjection cow = projection(EntityTypes.COW);
        try {
            for (int i = 0; i < 16; i++) {
                SpeciesRegistry.acceptSync(new SpeciesSyncPayload(true,
                        new SpeciesSyncPayload.Chunk(5, i, 16), Collections.nCopies(256, cow)));
            }
            assertEquals(Map.of(), SpeciesRegistry.projections());

            SpeciesRegistry.acceptSync(new SpeciesSyncPayload(true,
                    new SpeciesSyncPayload.Chunk(6, 0, 2), Collections.nCopies(256, cow)));
            SpeciesRegistry.acceptSync(chunk(6, 1, 2, EntityTypes.COW));
            assertEquals(Map.of(), SpeciesRegistry.projections(), "257 species");

            SpeciesRegistry.acceptSync(new SpeciesSyncPayload(true,
                    new SpeciesSyncPayload.Chunk(7, 0, 2), Collections.nCopies(255, cow)));
            SpeciesRegistry.acceptSync(chunk(7, 1, 2, EntityTypes.COW));
            assertEquals(7, SpeciesRegistry.projectionGeneration(), "256 species");
        } finally {
            SpeciesRegistry.clearProjections();
        }
    }

    @Test
    void theStagedMediansStopAt1024() {
        List<SpeciesProjection> fullSpecies = new ArrayList<>(
                Collections.nCopies(10, withMedianLayers(EntityTypes.COW, 96)));
        fullSpecies.add(withMedianLayers(EntityTypes.SHEEP, 64));
        SpeciesProjection oneMedian = withMedianLayers(EntityTypes.PIG, 1);
        try {
            SpeciesRegistry.acceptSync(new SpeciesSyncPayload(true,
                    new SpeciesSyncPayload.Chunk(5, 0, 2), fullSpecies));
            SpeciesRegistry.acceptSync(new SpeciesSyncPayload(true,
                    new SpeciesSyncPayload.Chunk(5, 1, 2), List.of(oneMedian)));
            assertEquals(Map.of(), SpeciesRegistry.projections(), "1,025 medians");

            SpeciesRegistry.acceptSync(new SpeciesSyncPayload(true,
                    new SpeciesSyncPayload.Chunk(6, 0, 2), fullSpecies));
            SpeciesRegistry.acceptSync(chunk(6, 1, 2, EntityTypes.PIG));
            assertEquals(6, SpeciesRegistry.projectionGeneration(), "1,024 medians");
        } finally {
            SpeciesRegistry.clearProjections();
        }
    }

    @Test
    void theClientSwapsTheProjectionsTheGenerationAndTheBreedingSwitchInOneStep() {
        try {
            SpeciesRegistry.acceptSync(new SpeciesSyncPayload(true,
                    new SpeciesSyncPayload.Chunk(5, 0, 1),
                    List.of(projection(EntityTypes.COW))));
            assertClientHas(5, true, EntityTypes.COW);

            SpeciesRegistry.acceptSync(new SpeciesSyncPayload(false,
                    new SpeciesSyncPayload.Chunk(6, 0, 2),
                    List.of(projection(EntityTypes.SHEEP))));
            assertClientHas(5, true, EntityTypes.COW);

            SpeciesRegistry.acceptSync(new SpeciesSyncPayload(false,
                    new SpeciesSyncPayload.Chunk(6, 1, 2), List.of()));
            assertClientHas(6, false, EntityTypes.SHEEP);
        } finally {
            SpeciesRegistry.clearProjections();
        }
    }

    private static void assertClientHas(int generation, boolean breeding, EntityType<?> only) {
        assertEquals(generation, SpeciesRegistry.projectionGeneration());
        assertEquals(breeding, NublarFeatures.breeding());
        assertEquals(Set.of(only), SpeciesRegistry.projections().keySet());
    }

    @Test
    void beforeTheLastChunkTheClientStillReadsTheOldBreedingSwitch() {
        try {
            giveBreedingSwitch(false);

            SpeciesRegistry.acceptSync(chunk(2, 0, 3, EntityTypes.COW));
            SpeciesRegistry.acceptSync(chunk(2, 1, 3, EntityTypes.SHEEP));
            assertFalse(NublarFeatures.breeding(), "chunk 2 is not there yet");

            SpeciesRegistry.acceptSync(chunk(2, 2, 3, EntityTypes.PIG));
            assertTrue(NublarFeatures.breeding());
        } finally {
            SpeciesRegistry.clearProjections();
        }
    }

    /** A new server can count its loads as the old one did, so its chunks must not meet these. */
    @Test
    void aLogOutDropsTheChunksThatWait() {
        try {
            SpeciesRegistry.acceptSync(chunk(1, 0, 2, EntityTypes.COW));

            SpeciesRegistry.clearProjections();
            SpeciesRegistry.acceptSync(chunk(1, 1, 2, EntityTypes.SHEEP));

            assertEquals(Map.of(), SpeciesRegistry.projections());
        } finally {
            SpeciesRegistry.clearProjections();
        }
    }

    /**
     * A log appender takes locks of its own, so a line under the lock of the client snapshot could
     * stop the game when Fabric logs out on a network thread. At each line this test logs out on
     * another thread and waits for it, which ends only when the line holds no lock.
     */
    @Test
    void theSyncLogsNoLineUnderTheLockOfTheClientSnapshot() {
        LogOutAppender appender = new LogOutAppender();
        var logger = (Logger) LogManager.getLogger(Constants.LOG.getName());
        SpeciesProjection absent = new SpeciesProjection(ABSENT_TYPE, 9F, "jurassic");
        appender.start();
        logger.addAppender(appender);
        try {
            SpeciesRegistry.acceptProjections(List.of(absent));
            SpeciesRegistry.acceptSync(new SpeciesSyncPayload(
                    true, new SpeciesSyncPayload.Chunk(4, 0, 1), List.of(absent)));

            SpeciesRegistry.acceptSync(chunk(5, 0, 2, EntityTypes.COW));
            SpeciesRegistry.acceptSync(chunk(5, 0, 2, EntityTypes.COW));

            SpeciesRegistry.acceptSync(new SpeciesSyncPayload(true,
                    new SpeciesSyncPayload.Chunk(6, 0, 2),
                    Collections.nCopies(256, projection(EntityTypes.COW))));
            SpeciesRegistry.acceptSync(chunk(6, 1, 2, EntityTypes.COW));
        } finally {
            logger.removeAppender(appender);
            appender.stop();
            SpeciesRegistry.clearProjections();
        }

        assertEquals(List.of(), appender.underTheLock);
        assertEquals(4, appender.withNoLock.size(), appender.withNoLock.toString());
    }

    /** Logs out on another thread at each log line, and notes if that thread could do it. */
    private static final class LogOutAppender extends AbstractAppender {
        /** Only a line under the lock waits this long; then the test fails. */
        private static final int WAIT_SECONDS = 10;

        private final List<String> withNoLock = new ArrayList<>();
        private final List<String> underTheLock = new ArrayList<>();

        LogOutAppender() {
            super("log-out-test", null, null, true, Property.EMPTY_ARRAY);
        }

        @Override
        public void append(LogEvent event) {
            String line = event.getMessage().getFormattedMessage();
            try {
                CompletableFuture.runAsync(SpeciesRegistry::clearProjections)
                        .get(WAIT_SECONDS, TimeUnit.SECONDS);
                this.withNoLock.add(line);
            } catch (TimeoutException _) {
                // The other thread still waits for the lock that this thread holds.
                this.underTheLock.add(line);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } catch (ExecutionException e) {
                throw new IllegalStateException("The log-out failed", e);
            }
        }
    }

    /** Chunk {@code index} of {@code count} with breeding on and one species. */
    private static SpeciesSyncPayload chunk(
            int generation, int index, int count, EntityType<?> type) {
        return new SpeciesSyncPayload(true,
                new SpeciesSyncPayload.Chunk(generation, index, count), List.of(projection(type)));
    }

    private static SpeciesProjection projection(EntityType<?> type) {
        return new SpeciesProjection(EntityType.getKey(type), 1.4F, "cretaceous");
    }

    private static SpeciesProjection withMedianLayers(EntityType<?> type, int medians) {
        List<SpeciesProjection.LayerMedian> layers = new ArrayList<>(medians);
        for (int i = 0; i < medians; i++) {
            layers.add(new SpeciesProjection.LayerMedian(VariantLayer.ownSet("layer_" + i), null,
                    new Palette.Median(28.7F, 33.5F)));
        }
        return new SpeciesProjection(EntityType.getKey(type), 1.4F, "cretaceous", layers);
    }

    /**
     * Gives the switch that the sync sends: the unit tests load no common file to read it from.
     * {@code clearProjections} takes it away again.
     */
    private static void giveBreedingSwitch(boolean breeding) {
        SpeciesRegistry.acceptSync(new SpeciesSyncPayload(
                breeding, new SpeciesSyncPayload.Chunk(1, 0, 1), List.of()));
    }

    /** The one payload of a small load. */
    private static SpeciesSyncPayload onlyPayload() {
        List<SpeciesSyncPayload> payloads = SpeciesRegistry.syncPayloads();
        assertEquals(1, payloads.size());
        return payloads.getFirst();
    }

    /** {@code base} with {@code count} palette entries, each naming a median. */
    private static SpeciesData withMedians(SpeciesData base, int count) {
        Palette palette = new Palette(new InclusiveRange<>(20, 40), new InclusiveRange<>(20, 30),
                new InclusiveRange<>(26, 34), 10);
        List<Palette.Layer> palettes = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            palettes.add(new Palette.Layer(VariantLayer.ownSet("layer_" + i),
                    Optional.of(Gender.MALE), List.of(palette), Optional.empty(),
                    Optional.of(new Palette.Median(28.7F, 33.5F))));
        }
        return withPalettes(base, palettes);
    }

    private static SpeciesData withPalettes(SpeciesData base, List<Palette.Layer> palettes) {
        return new SpeciesData(base.entityType(), base.clade(), base.stats(), base.group(),
                base.breeding(), base.growth(), base.behaviour(), base.diet(), base.fossil(),
                base.movement(), new SpeciesData.Look(Optional.empty(), List.of(), palettes),
                base.carriedOver(), base.body(), base.mouth(), base.bodyProfile());
    }

    /**
     * The fallback record with {@code baseHeightBlocks} as its adult height and {@code period} as
     * its fossil period.
     */
    private static SpeciesData record(double baseHeightBlocks, String period) {
        SpeciesData base = SpeciesData.FALLBACK;
        SpeciesData.Growth growth = base.growth();
        SpeciesData.Growth tall = new SpeciesData.Growth(growth.growthDays(), baseHeightBlocks,
                growth.heightRangeMin(), growth.heightRangeMax(), growth.youngSizeRatios(),
                growth.genderSizeWeights(), growth.sizeVariationPercent());
        SpeciesData.Fossil fossil = base.fossil();
        SpeciesData.Fossil dated = new SpeciesData.Fossil(period, fossil.depthMin(),
                fossil.depthMax(), fossil.biomes(), fossil.fossilSet(), fossil.amberWeight());
        return new SpeciesData(base.entityType(), base.clade(), base.stats(), base.group(),
                base.breeding(), tall, base.behaviour(), base.diet(), dated,
                base.movement(), base.look(), base.carriedOver(), base.body(), base.mouth(),
                base.bodyProfile());
    }
}
