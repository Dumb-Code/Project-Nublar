package net.dumbcode.projectnublar.api.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.handler.codec.DecoderException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.config.NublarFeatures;
import net.dumbcode.projectnublar.data.SpeciesRegistry;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityTypes;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * {@link SpeciesProjection} carries the median of each colour layer to a client (F1.5 Task 8c): a
 * client of a dedicated server has no species record, and the recolour of a clone's layers needs
 * the median. The medians read back as written, and the list stays bounded.
 */
class SpeciesProjectionTest {
    private static final Identifier REX = Identifier.fromNamespaceAndPath("projectnublar", "rex");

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
        NublarFeatures.acceptServerValue(true);
        try {
            SpeciesRegistry.replace(Map.of(EntityTypes.PIG, SpeciesDataCodecTest.full()));
            var projection = SpeciesRegistry.syncPayload().species().getFirst();
            SpeciesProjection.STREAM_CODEC.encode(buf, projection);
            SpeciesProjection decoded = SpeciesProjection.STREAM_CODEC.decode(buf);
            assertEquals(Optional.of(EggModels.TYRANNOSAURUS), decoded.eggModel());
            assertEquals(0xE8D8C0, decoded.eggTint());
            assertEquals(0.75, decoded.labHatchSuccess(), 1e-9);
            assertEquals(0, buf.readableBytes());
        } finally {
            buf.release();
            SpeciesRegistry.replace(before);
            NublarFeatures.clearServerValue();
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
            assertEquals(shared.median(), decoded.medianOf("base", Gender.MALE));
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
    void aProjectionWithoutMediansNamesNone() {
        SpeciesProjection projection = new SpeciesProjection(REX, 4.0F, "cretaceous");

        assertEquals(List.of(), projection.medians());
        assertNull(projection.medianOf("base", Gender.MALE));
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

        assertEquals(max, SpeciesProjection.STREAM_CODEC.decode(wireBytes(max)).medians().size());
        assertThrows(
                DecoderException.class,
                () -> SpeciesProjection.STREAM_CODEC.decode(wireBytes(max + 1)));
        assertThrows(
                IllegalArgumentException.class,
                () -> new SpeciesProjection(REX, 4.0F, "cretaceous", medians(max + 1)));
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
        badLayer.writeBoolean(false);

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

        assertEquals(33.5F, projection.medianOf("base", Gender.MALE).lightness());
        assertEquals(40F, projection.medianOf("base", Gender.FEMALE).lightness());
        assertEquals(67.5F, projection.medianOf("belly", Gender.FEMALE).lightness());
        assertNull(projection.medianOf("belly", Gender.MALE));
        assertNull(projection.medianOf("pattern", Gender.MALE));
    }

    /** The wire form of a projection with {@code count} medians, written by hand. */
    private static ByteBuf wireBytes(int count) {
        ByteBuf buf = Unpooled.buffer();
        Identifier.STREAM_CODEC.encode(buf, REX);
        buf.writeFloat(4.0F);
        ByteBufCodecs.STRING_UTF8.encode(buf, "cretaceous");
        ByteBufCodecs.VAR_INT.encode(buf, count);
        for (SpeciesProjection.LayerMedian median : medians(count)) {
            SpeciesProjection.LayerMedian.STREAM_CODEC.encode(buf, median);
        }
        buf.writeBoolean(false).writeInt(0xFFFFFF).writeDouble(0.75);
        return buf;
    }

    private static List<SpeciesProjection.LayerMedian> medians(int count) {
        List<SpeciesProjection.LayerMedian> medians = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            medians.add(median("layer_" + i, Gender.MALE, 30F));
        }
        return medians;
    }
}
