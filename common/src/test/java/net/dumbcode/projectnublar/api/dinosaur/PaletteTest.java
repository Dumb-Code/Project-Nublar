package net.dumbcode.projectnublar.api.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import java.util.List;
import java.util.Optional;
import net.minecraft.util.InclusiveRange;
import org.junit.jupiter.api.Test;

/**
 * {@link Palette}: one natural colour range of a colour layer, and the {@code look.palettes} entry
 * of a species file that holds a layer's palettes or its offset from another layer.
 */
class PaletteTest {
    private static Palette palette(int hueMin, int hueMax, int weight) {
        return new Palette(
                new InclusiveRange<>(hueMin, hueMax),
                new InclusiveRange<>(20, 30),
                new InclusiveRange<>(26, 34),
                weight);
    }

    private static DataResult<Palette> parse(String json) {
        return Palette.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString(json));
    }

    private static DataResult<Palette.Layer> parseLayer(String json) {
        return Palette.Layer.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString(json));
    }

    @Test
    void aPaletteRoundTripsAndItsWeightDefaultsToTen() {
        Palette palette = palette(20, 40, 7);
        JsonObject json =
                Palette.CODEC.encodeStart(JsonOps.INSTANCE, palette).getOrThrow().getAsJsonObject();

        assertEquals(palette, Palette.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow());
        Palette unweighted =
                parse("{\"hue\": [20, 40], \"saturation\": [20, 30], \"lightness\": [26, 34]}")
                        .getOrThrow();
        assertEquals(Palette.DEFAULT_WEIGHT, unweighted.weight());
        assertEquals(10, Palette.DEFAULT_WEIGHT);
    }

    @Test
    void aHueAbove359IsRefused() {
        DataResult<Palette> result =
                parse("{\"hue\": [300, 360], \"saturation\": [20, 30], \"lightness\": [26, 34]}");

        assertTrue(result.isError(), "a hue of 360 must not load");
        assertThrows(IllegalArgumentException.class, () -> palette(300, 360, 10));
    }

    @Test
    void aRangeWhoseStartIsAboveItsEndIsRefused() {
        DataResult<Palette> result =
                parse("{\"hue\": [40, 20], \"saturation\": [20, 30], \"lightness\": [26, 34]}");

        assertTrue(result.isError(), "a hue range from 40 down to 20 must not load");
        assertTrue(
                parse("{\"hue\": [20, 40], \"saturation\": [30, 20], \"lightness\": [26, 34]}")
                        .isError(),
                "a saturation range from 30 down to 20 must not load");
    }

    @Test
    void aPercentAbove100AFractionOrANegativeWeightIsRefused() {
        assertTrue(
                parse("{\"hue\": [20, 40], \"saturation\": [20, 30], \"lightness\": [26, 101]}")
                        .isError());
        assertTrue(
                parse("{\"hue\": [20.5, 40], \"saturation\": [20, 30], \"lightness\": [26, 34]}")
                        .isError());
        assertTrue(
                parse(
                                "{\"hue\": [20, 40], \"saturation\": [20, 30], \"lightness\": [26, 34],"
                                        + " \"weight\": -1}")
                        .isError());
        assertThrows(IllegalArgumentException.class, () -> palette(20, 40, -1));
    }

    @Test
    void aLayerEntryRoundTripsWithItsPalettesOrItsOffset() {
        Palette.Layer body =
                new Palette.Layer(
                        VariantLayer.ownSet("body"),
                        List.of(palette(20, 40, 10)),
                        Optional.empty());
        Palette.Layer outline =
                new Palette.Layer(
                        new VariantLayer("sorna", "outline"),
                        List.of(),
                        Optional.of(new Palette.Offset("body", -10, 0, -8)));

        Palette.Layer maleBody =
                new Palette.Layer(
                        VariantLayer.ownSet("body"),
                        Optional.of(Gender.MALE),
                        List.of(palette(20, 40, 10)),
                        Optional.empty());

        for (Palette.Layer layer : List.of(body, outline, maleBody)) {
            JsonObject json =
                    Palette.Layer.CODEC
                            .encodeStart(JsonOps.INSTANCE, layer)
                            .getOrThrow()
                            .getAsJsonObject();
            assertEquals(layer, Palette.Layer.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow());
        }
        assertEquals(
                new VariantLayer("sorna", "body"),
                outline.offset().orElseThrow().source(outline.key()));
    }

    @Test
    void aLayerEntryKeepsItsMedianAndAnEntryWithoutOneStillLoads() {
        Palette.Layer layer =
                new Palette.Layer(
                        VariantLayer.ownSet("body"),
                        Optional.of(Gender.MALE),
                        List.of(palette(20, 40, 10)),
                        Optional.empty(),
                        Optional.of(new Palette.Median(28.7F, 33.5F)));
        JsonObject json =
                Palette.Layer.CODEC
                        .encodeStart(JsonOps.INSTANCE, layer)
                        .getOrThrow()
                        .getAsJsonObject();

        assertEquals(layer, Palette.Layer.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow());
        assertEquals(28.7F, json.getAsJsonObject("median").get("saturation").getAsFloat());
        assertEquals(33.5F, json.getAsJsonObject("median").get("lightness").getAsFloat());
        Palette.Layer saved =
                parseLayer(
                                "{\"layer\": \"body\", \"palettes\": [{\"hue\": [20, 40],"
                                        + " \"saturation\": [20, 30], \"lightness\": [26, 34]}]}")
                        .getOrThrow();
        assertEquals(Optional.empty(), saved.median());
    }

    @Test
    void aMedianOutside0To100IsRefused() {
        String entry =
                "{\"layer\": \"body\", \"palettes\": [{\"hue\": [20, 40], \"saturation\": [20, 30],"
                        + " \"lightness\": [26, 34]}], \"median\": ";

        assertTrue(
                parseLayer(entry + "{\"saturation\": 20, \"lightness\": 100.5}}").isError(),
                "a median lightness above 100 must not load");
        assertTrue(
                parseLayer(entry + "{\"saturation\": -1, \"lightness\": 30}}").isError(),
                "a median saturation below 0 must not load");
        assertThrows(IllegalArgumentException.class, () -> new Palette.Median(101F, 20F));
        assertThrows(IllegalArgumentException.class, () -> new Palette.Median(20F, Float.NaN));
    }

    @Test
    void anOffsetOutsideItsRangeIsRefused() {
        assertTrue(
                Palette.Offset.CODEC
                        .parse(
                                JsonOps.INSTANCE,
                                JsonParser.parseString(
                                        "{\"from\": \"body\", \"hue\": 181, \"saturation\": 0,"
                                                + " \"lightness\": 0}"))
                        .isError());
        assertThrows(IllegalArgumentException.class, () -> new Palette.Offset("body", 0, 101, 0));
    }
}
