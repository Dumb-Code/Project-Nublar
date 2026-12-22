package net.dumbcode.projectnublar.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.netty.buffer.Unpooled;
import io.netty.handler.codec.DecoderException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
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
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * The client half of {@link SpeciesRegistry} (engineering backlog M0.B00 "Species data"): the
 * projections that a client keeps from the server's {@link SpeciesSyncPayload}, and the payload
 * that the server builds from its current load. Each test puts back the static state it changed.
 * No field reads {@code EntityTypes}: that class needs the bootstrap of {@link #bootstrap()}.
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
        NublarFeatures.acceptServerValue(true);
        try {
            SpeciesRegistry.replace(Map.of(EntityTypes.COW, record(1.4, "jurassic"),
                    EntityTypes.SHEEP, record(1.3, "triassic")));

            SpeciesSyncPayload payload = SpeciesRegistry.syncPayload();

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
            NublarFeatures.clearServerValue();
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
        NublarFeatures.acceptServerValue(true);
        try {
            SpeciesRegistry.replace(Map.of(EntityTypes.COW, coloured));

            SpeciesProjection projection = SpeciesRegistry.syncPayload().species().get(0);

            assertEquals(List.of(new SpeciesProjection.LayerMedian(VariantLayer.ownSet("base"),
                    Gender.MALE, baseMedian, 0x6D553C)), projection.medians());
            assertEquals(2, projection.layers().size());
            assertEquals(VariantLayer.ownSet("belly"), projection.layers().getLast().layer());
            assertNull(projection.layers().getLast().median());
        } finally {
            SpeciesRegistry.replace(recordsBefore);
            NublarFeatures.clearServerValue();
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
        NublarFeatures.acceptServerValue(true);
        try {
            SpeciesRegistry.replace(Map.of(EntityTypes.COW, withPalettes(record(1.4, "jurassic"),
                    List.of(femaleOutline, maleBase, femaleBase, maleOutline, lost))));

            List<SpeciesProjection.LayerMedian> layers =
                    SpeciesRegistry.syncPayload().species().getFirst().layers();

            assertEquals(List.of(0x46332A, 0x6D553C, 0x5F4C39, 0x523A2D, LayerColour.MAX_RGB),
                    layers.stream().map(SpeciesProjection.LayerMedian::paintedRgb).toList());
        } finally {
            SpeciesRegistry.replace(recordsBefore);
            NublarFeatures.clearServerValue();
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
        NublarFeatures.acceptServerValue(true);
        try {
            SpeciesRegistry.replace(records);

            SpeciesSyncPayload payload = SpeciesRegistry.syncPayload();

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
            NublarFeatures.clearServerValue();
        }
    }

    /** Eleven legal UTF-8 strings of 96,000 bytes exceed the byte budget alone. */
    @Test
    void theByteBudgetStopsBeforeTheFirstSpeciesThatDoesNotFit() {
        String period = "\u754C".repeat(32_000);
        SpeciesData large = withMedians(record(1.4, period), 1);
        Map<EntityType<?>, SpeciesData> records = new HashMap<>();
        for (var type : List.of(EntityTypes.COW, EntityTypes.SHEEP, EntityTypes.PIG,
                EntityTypes.CHICKEN, EntityTypes.GOAT, EntityTypes.FOX, EntityTypes.WOLF,
                EntityTypes.CAT, EntityTypes.RABBIT, EntityTypes.LLAMA, EntityTypes.HORSE)) {
            records.put(type, large);
        }
        Map<EntityType<?>, SpeciesData> before = SpeciesRegistry.records();
        NublarFeatures.acceptServerValue(true);
        try {
            SpeciesRegistry.replace(records);
            List<SpeciesProjection> sent = SpeciesRegistry.syncPayload().species();
            assertEquals(10, sent.size());
            var types = SpeciesRegistry.records().keySet().iterator();
            for (SpeciesProjection projection : sent) {
                assertEquals(EntityType.getKey(types.next()), projection.entityType());
                assertEquals(period, projection.period());
                assertEquals(1, projection.layers().size());
                assertEquals(
                        VariantLayer.ownSet("layer_0"), projection.layers().getFirst().layer());
            }
            List<SpeciesProjection> over = new ArrayList<>(sent);
            over.add(new SpeciesProjection(EntityType.getKey(types.next()), 1.4F, period,
                    sent.getFirst().layers()));
            assertThrows(IllegalArgumentException.class, () -> new SpeciesSyncPayload(true, over));
            assertOverBudgetDecodeFails(over);
        } finally {
            SpeciesRegistry.replace(before);
            NublarFeatures.clearServerValue();
        }
    }

    /** Bypass the sending constructor to exercise the receiving limit on complete wire data. */
    private static void assertOverBudgetDecodeFails(List<SpeciesProjection> over) {
        var buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), RegistryAccess.EMPTY);
        try {
            buf.writeBoolean(true);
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
                growth.genderSizeWeights());
        SpeciesData.Fossil fossil = base.fossil();
        SpeciesData.Fossil dated = new SpeciesData.Fossil(period, fossil.depthMin(),
                fossil.depthMax(), fossil.biomes(), fossil.fossilSet(), fossil.amberWeight());
        return new SpeciesData(base.entityType(), base.clade(), base.stats(), base.group(),
                base.breeding(), tall, base.behaviour(), base.diet(), dated,
                base.movement(), base.look(), base.carriedOver(), base.body(), base.mouth(),
                base.bodyProfile());
    }
}
