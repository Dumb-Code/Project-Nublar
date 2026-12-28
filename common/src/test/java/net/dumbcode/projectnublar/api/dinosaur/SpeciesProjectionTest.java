package net.dumbcode.projectnublar.api.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.handler.codec.DecoderException;
import io.netty.handler.codec.EncoderException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.animation.IdleHabits;
import net.dumbcode.projectnublar.data.SpeciesRegistry;
import net.dumbcode.projectnublar.network.s2c.SpeciesSyncPayload;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.Identifier;
import net.minecraft.util.InclusiveRange;
import net.minecraft.world.entity.EntityTypes;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * {@link SpeciesProjection} carries the median of each colour layer (F1.5 Task 8c) and its painted
 * colour (F1.5b) to a client: a client of a dedicated server has no species record, and the
 * recolour of a clone's layers needs both. They read back as written, and the list stays bounded.
 */
class SpeciesProjectionTest {
    private static final Identifier REX = Identifier.fromNamespaceAndPath("projectnublar", "rex");
    private static final VariantLayer BASE = VariantLayer.ownSet("base");

    /**
     * The idle habits of {@link #wireBytes}: 3 for the calm time, 1 for the count, 10 for an act.
     */
    private static final int IDLE_BYTES = 14;

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    private static SpeciesProjection.LayerMedian median(String layer, Gender sex, float lightness) {
        return new SpeciesProjection.LayerMedian(
                VariantLayer.ownSet(layer), sex, new Palette.Median(28.7F, lightness));
    }

    @Test
    void theEggModelTintAndLabRateCrossTheWire() {
        var before = SpeciesRegistry.records();
        ByteBuf buf = Unpooled.buffer();
        // The sync sends the breeding switch too, and the unit tests load no file to read it from.
        SpeciesRegistry.acceptSync(
                new SpeciesSyncPayload(true, new SpeciesSyncPayload.Chunk(1, 0, 1), List.of()));
        try {
            SpeciesRegistry.replace(Map.of(EntityTypes.PIG, SpeciesDataCodecTest.full()));
            var projection = SpeciesRegistry.syncPayloads().getFirst().species().getFirst();
            SpeciesProjection.STREAM_CODEC.encode(buf, projection);
            SpeciesProjection decoded = SpeciesProjection.STREAM_CODEC.decode(buf);
            assertEquals(Optional.of(EggModels.TYRANNOSAURUS), decoded.eggModel());
            assertEquals(0xE8D8C0, decoded.eggTint());
            assertEquals(1.5F, decoded.eggScale());
            assertEquals(0.75, decoded.labHatchSuccess(), 1e-9);
            assertEquals(0, buf.readableBytes());
        } finally {
            buf.release();
            SpeciesRegistry.replace(before);
            SpeciesRegistry.clearProjections();
        }
    }

    @Test
    void layersWithoutAMedianKeepTheirPlaceAndDoNotHideTheSharedMedian() {
        var first =
                new SpeciesProjection.LayerMedian(VariantLayer.ownSet("base"), Gender.MALE, null);
        var shared = median("base", null, 41F);
        var last =
                new SpeciesProjection.LayerMedian(
                        new VariantLayer("sorna", "stripes"), Gender.FEMALE, null);
        var projection = new SpeciesProjection(REX, 4F, "cretaceous", List.of(first, shared, last));
        ByteBuf buf = Unpooled.buffer();
        try {
            SpeciesProjection.STREAM_CODEC.encode(buf, projection);
            SpeciesProjection decoded = SpeciesProjection.STREAM_CODEC.decode(buf);
            assertEquals(projection, decoded);
            assertEquals(List.of(first, shared, last), decoded.layers());
            assertEquals(shared.median(), decoded.medianOf(BASE, Gender.MALE));
            assertEquals(0, buf.readableBytes());
        } finally {
            buf.release();
        }
    }

    @Test
    void theMediansReadBackAsWritten() {
        SpeciesProjection projection =
                new SpeciesProjection(
                        REX,
                        4.0F,
                        "cretaceous",
                        List.of(
                                median("base", Gender.MALE, 33.5F),
                                median("belly", null, 69.2F),
                                new SpeciesProjection.LayerMedian(
                                        new VariantLayer("sorna", "back"),
                                        Gender.FEMALE,
                                        new Palette.Median(0F, 100F))));
        ByteBuf buf = Unpooled.buffer();

        SpeciesProjection.STREAM_CODEC.encode(buf, projection);

        assertEquals(projection, SpeciesProjection.STREAM_CODEC.decode(buf));
        assertEquals(0, buf.readableBytes(), "the decode must read every byte that was written");
    }

    @Test
    void thePaintedColourCrossesTheWireInFourBytes() {
        ByteBuf buf = Unpooled.buffer();
        for (int painted : new int[] {0, 0x6D553C, LayerColour.MAX_RGB}) {
            var entry =
                    new SpeciesProjection.LayerMedian(
                            VariantLayer.ownSet("base"), Gender.MALE, null, painted);

            SpeciesProjection.LayerMedian.STREAM_CODEC.encode(buf, entry);

            assertEquals(12, buf.readableBytes(), "1 variant, 5 layer, 1 sex, 1 no median, 4");
            assertEquals(entry, SpeciesProjection.LayerMedian.STREAM_CODEC.decode(buf));
        }
        assertEquals(LayerColour.MAX_RGB, median("base", null, 40F).paintedRgb());
    }

    @Test
    void aPaintedColourOutsideRgbIsRefused() {
        for (int painted : new int[] {-1, 0x1000000}) {
            ByteBuf buf = Unpooled.buffer();
            ByteBufCodecs.STRING_UTF8.encode(buf, "");
            ByteBufCodecs.STRING_UTF8.encode(buf, "base");
            ByteBufCodecs.VAR_INT.encode(buf, 0);
            buf.writeBoolean(false).writeInt(painted);

            assertThrows(
                    DecoderException.class,
                    () -> SpeciesProjection.LayerMedian.STREAM_CODEC.decode(buf));
        }
    }

    /** The Edit tab lists a male-only layer too while the sex is Random and the preview female. */
    @Test
    void thePaintedColourIsTheOneOfTheSexElseForBothElseOfTheOtherSex() {
        SpeciesProjection projection =
                new SpeciesProjection(
                        REX,
                        4.0F,
                        "cretaceous",
                        List.of(
                                painted("base", Gender.FEMALE, 1),
                                painted("base", Gender.MALE, 2),
                                painted("belly", Gender.MALE, 3),
                                painted("belly", null, 4),
                                painted("stripes", Gender.MALE, 5)));

        assertEquals(1, projection.paintedOf(VariantLayer.ownSet("base"), Gender.FEMALE));
        assertEquals(2, projection.paintedOf(VariantLayer.ownSet("base"), Gender.MALE));
        assertEquals(4, projection.paintedOf(VariantLayer.ownSet("belly"), Gender.FEMALE));
        assertEquals(5, projection.paintedOf(VariantLayer.ownSet("stripes"), Gender.FEMALE));
        assertEquals(
                LayerColour.MAX_RGB,
                projection.paintedOf(new VariantLayer("sorna", "base"), Gender.MALE));
    }

    private static SpeciesProjection.LayerMedian painted(String layer, Gender sex, int rgb) {
        return new SpeciesProjection.LayerMedian(VariantLayer.ownSet(layer), sex, null, rgb);
    }

    @Test
    void aProjectionWithoutMediansNamesNone() {
        SpeciesProjection projection = new SpeciesProjection(REX, 4.0F, "cretaceous");

        assertEquals(List.of(), projection.medians());
        assertNull(projection.medianOf(BASE, Gender.MALE));
    }

    /**
     * The wire bytes of one median more than {@link SpeciesProjection#MAX_MEDIANS} fail the decode
     * when the count is read, before any median is read; the most decode. The constructor refuses
     * one more on the sending side as well.
     */
    @Test
    void moreMediansThanASpeciesFileHoldsAreRefused() {
        int max = SpeciesProjection.MAX_MEDIANS;
        assertEquals(DinoData.MAX_LAYER_COLOURS, max);

        SpeciesProjection most = SpeciesProjection.STREAM_CODEC.decode(wireBytes(max));
        assertEquals(max, most.medians().size());
        assertEquals(
                new SkinNumbers(4, 2, 6, 10, 15), SkinSets.of(most.skins()).getFirst().numbers());
        assertEquals(Optional.of(new SpeciesData.Eyeshine(0xC8F03C, 0.4)), most.skins().eyeshine());
        assertEquals(1, most.sizeWeightOf(Gender.MALE));
        assertEquals(1.1, most.sizeWeightOf(Gender.FEMALE));
        assertThrows(
                DecoderException.class,
                () -> SpeciesProjection.STREAM_CODEC.decode(wireBytes(max + 1)));
        assertThrows(
                IllegalArgumentException.class,
                () -> new SpeciesProjection(REX, 4.0F, "cretaceous", medians(max + 1)));
    }

    /** A server never loads such weights. The previews would draw a dot, or no animal at all. */
    @Test
    void sizeWeightsThatNoSpeciesFileMayHaveAreRefused() {
        for (double weight : new double[] {0, -1, 1_000, Double.NaN, Double.POSITIVE_INFINITY}) {
            ByteBuf buf = wireBytes(1);
            // The weight of the female is the last double, before the idle habits.
            buf.setDouble(buf.writerIndex() - IDLE_BYTES - Double.BYTES, weight);

            DecoderException refused =
                    assertThrows(
                            DecoderException.class,
                            () -> SpeciesProjection.STREAM_CODEC.decode(buf),
                            "weight " + weight);
            assertTrue(
                    refused.getMessage().contains("gender_size_weights.female"),
                    refused.getMessage());
        }
    }

    @Test
    void anUnknownSexIdOrAMedianAbove100IsRefused() {
        ByteBuf badSex = Unpooled.buffer();
        ByteBufCodecs.STRING_UTF8.encode(badSex, "");
        ByteBufCodecs.STRING_UTF8.encode(badSex, "base");
        ByteBufCodecs.VAR_INT.encode(badSex, 3);
        badSex.writeBoolean(true).writeFloat(28.7F).writeFloat(33.5F);
        ByteBuf badMedian = Unpooled.buffer();
        ByteBufCodecs.STRING_UTF8.encode(badMedian, "");
        ByteBufCodecs.STRING_UTF8.encode(badMedian, "base");
        ByteBufCodecs.VAR_INT.encode(badMedian, 1);
        badMedian.writeBoolean(true).writeFloat(28.7F).writeFloat(100.5F);
        ByteBuf badLayer = Unpooled.buffer();
        ByteBufCodecs.STRING_UTF8.encode(badLayer, "");
        ByteBufCodecs.STRING_UTF8.encode(badLayer, "");
        ByteBufCodecs.VAR_INT.encode(badLayer, 0);
        badLayer.writeBoolean(false).writeInt(0);

        assertThrows(
                DecoderException.class,
                () -> SpeciesProjection.LayerMedian.STREAM_CODEC.decode(badLayer));
        assertThrows(
                DecoderException.class,
                () -> SpeciesProjection.LayerMedian.STREAM_CODEC.decode(badSex));
        assertThrows(
                DecoderException.class,
                () -> SpeciesProjection.LayerMedian.STREAM_CODEC.decode(badMedian));
    }

    @Test
    void theMedianOfALayerIsTheOneOfTheSexElseTheOneForBothSexes() {
        SpeciesProjection projection =
                new SpeciesProjection(
                        REX,
                        4.0F,
                        "cretaceous",
                        List.of(
                                median("base", null, 40F),
                                median("base", Gender.MALE, 33.5F),
                                median("belly", Gender.FEMALE, 67.5F)));

        VariantLayer belly = VariantLayer.ownSet("belly");
        assertEquals(33.5F, projection.medianOf(BASE, Gender.MALE).lightness());
        assertEquals(40F, projection.medianOf(BASE, Gender.FEMALE).lightness());
        assertEquals(67.5F, projection.medianOf(belly, Gender.FEMALE).lightness());
        assertNull(projection.medianOf(belly, Gender.MALE));
        assertNull(projection.medianOf(VariantLayer.ownSet("pattern"), Gender.MALE));
    }

    /** Two sets with a layer of one name each keep their own median. */
    @Test
    void theMedianOfALayerOfAnotherSetIsFound() {
        SpeciesProjection projection =
                new SpeciesProjection(
                        REX,
                        4.0F,
                        "cretaceous",
                        List.of(
                                median("base", null, 40F),
                                medianOfSorna("base", null, 21F),
                                medianOfSorna("base", Gender.MALE, 22.5F),
                                medianOfSorna("back", Gender.FEMALE, 61F)));
        VariantLayer sornaBase = new VariantLayer("sorna", "base");
        VariantLayer sornaBack = new VariantLayer("sorna", "back");

        assertEquals(22.5F, projection.medianOf(sornaBase, Gender.MALE).lightness());
        assertEquals(21F, projection.medianOf(sornaBase, Gender.FEMALE).lightness());
        assertEquals(61F, projection.medianOf(sornaBack, Gender.FEMALE).lightness());
        assertNull(projection.medianOf(sornaBack, Gender.MALE));
        assertNull(projection.medianOf(new VariantLayer("jw", "base"), Gender.MALE));
        assertEquals(40F, projection.medianOf(BASE, Gender.MALE).lightness());
        assertNull(projection.medianOf(VariantLayer.ownSet("back"), Gender.FEMALE));
    }

    private static SpeciesProjection.LayerMedian medianOfSorna(
            String layer, Gender sex, float lightness) {
        return new SpeciesProjection.LayerMedian(
                new VariantLayer("sorna", layer), sex, new Palette.Median(28.7F, lightness));
    }

    /** The wire form of a projection with {@code count} medians, written by hand. */
    private static ByteBuf wireBytes(int count) {
        ByteBuf buf = wireBytesWithNoIdle(count);
        writeIdle(buf, 120, 240, Map.of("lookleft", 3));
        return buf;
    }

    private static ByteBuf wireBytesWithNoIdle(int count) {
        ByteBuf buf = Unpooled.buffer();
        Identifier.STREAM_CODEC.encode(buf, REX);
        buf.writeFloat(4.0F);
        ByteBufCodecs.STRING_UTF8.encode(buf, "cretaceous");
        ByteBufCodecs.VAR_INT.encode(buf, count);
        for (SpeciesProjection.LayerMedian median : medians(count)) {
            SpeciesProjection.LayerMedian.STREAM_CODEC.encode(buf, median);
        }
        buf.writeBoolean(false).writeInt(0xFFFFFF).writeDouble(0.75);
        ByteBufCodecs.VAR_INT.encode(buf, 45);
        buf.writeFloat(10F).writeFloat(15F).writeFloat(3_820F).writeFloat(1F);
        // One skin set: the base set with the first biome group, and no model.
        ByteBufCodecs.VAR_INT.encode(buf, 1);
        ByteBufCodecs.STRING_UTF8.encode(buf, "");
        ByteBufCodecs.STRING_UTF8.encode(buf, "");
        ByteBufCodecs.VAR_INT.encode(buf, 1);
        ByteBufCodecs.VAR_INT.encode(buf, 0);
        buf.writeBoolean(false);
        // The height, the walk, the run, the amble and the two turn rates.
        buf.writeDouble(4).writeDouble(2).writeDouble(6).writeDouble(2);
        buf.writeDouble(10).writeDouble(15);
        buf.writeDouble(1);
        // No gait, and none of another model.
        buf.writeBoolean(false);
        ByteBufCodecs.VAR_INT.encode(buf, 0);
        buf.writeBoolean(true).writeInt(0xC8F03C).writeDouble(0.4);
        // The size weights of the male and of the female.
        buf.writeBoolean(true).writeDouble(1).writeDouble(1.1);
        return buf;
    }

    private static void writeIdle(ByteBuf buf, int least, int most, Map<String, Integer> acts) {
        ByteBufCodecs.VAR_INT.encode(buf, least);
        ByteBufCodecs.VAR_INT.encode(buf, most);
        ByteBufCodecs.VAR_INT.encode(buf, acts.size());
        acts.forEach((name, weight) -> {
            ByteBufCodecs.STRING_UTF8.encode(buf, name);
            ByteBufCodecs.VAR_INT.encode(buf, weight);
        });
    }

    /** A client picks the acts of a standing animal by the numbers of the server. */
    @Test
    void theIdleHabitsReadBackAsWritten() {
        IdleHabits read = SpeciesProjection.STREAM_CODEC.decode(wireBytes(1)).idle();

        assertEquals(new IdleHabits(new InclusiveRange<>(120, 240), Map.of("lookleft", 3)), read);
        ByteBuf buf = Unpooled.buffer();
        IdleHabits.STREAM_CODEC.encode(buf, read);
        assertEquals(IDLE_BYTES, buf.readableBytes());
        assertEquals(read, IdleHabits.STREAM_CODEC.decode(buf));
    }

    /** A server never loads such habits: its file check has the same bounds. */
    @Test
    void idleHabitsThatNoSpeciesFileMayHaveAreRefused() {
        assertIdleRefused(120, 601, Map.of(), "behaviour.idle.calm_ticks");
        assertIdleRefused(-1, 240, Map.of(), "behaviour.idle.calm_ticks");
        assertIdleRefused(240, 120, Map.of(), "240 to 120");
        assertIdleRefused(120, 240, Map.of("yawn", -1), "behaviour.idle.acts.yawn");
        assertIdleRefused(120, 240, Map.of("a".repeat(33), 2), "at most 32");
        Map<String, Integer> many = new HashMap<>();
        for (int act = 0; act < 25; act++) {
            many.put("act" + act, 2);
        }
        assertIdleRefused(120, 240, many, "25");
        IdleHabits tooMany = new IdleHabits(new InclusiveRange<>(120, 240), many);
        assertThrows(
                EncoderException.class,
                () -> IdleHabits.STREAM_CODEC.encode(Unpooled.buffer(), tooMany));
    }

    private static void assertIdleRefused(
            int least, int most, Map<String, Integer> acts, String reason) {
        ByteBuf buf = wireBytesWithNoIdle(1);
        writeIdle(buf, least, most, acts);
        DecoderException refused =
                assertThrows(
                        DecoderException.class,
                        () -> SpeciesProjection.STREAM_CODEC.decode(buf),
                        reason);
        assertTrue(refused.getMessage().contains(reason), refused.getMessage());
    }

    private static List<SpeciesProjection.LayerMedian> medians(int count) {
        List<SpeciesProjection.LayerMedian> medians = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            medians.add(median("layer_" + i, Gender.MALE, 30F));
        }
        return medians;
    }
}
