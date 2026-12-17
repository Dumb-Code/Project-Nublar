package net.dumbcode.projectnublar.api.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import java.util.List;
import java.util.Optional;
import net.minecraft.util.InclusiveRange;
import net.minecraft.util.RandomSource;
import org.junit.jupiter.api.Test;

/**
 * {@link Palette}: one natural colour range of a colour layer, and the {@code look.palettes} entry
 * of a species file that holds a layer's palettes or its offset from another layer. A species'
 * colour range scales a rolled colour's distance from the layer's centre.
 */
class PaletteTest {
    private static final float HSL_TOLERANCE = 0.001F;

    private static final int ROLLS = 1000;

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

    private static Palette.HslPoint hsl(float hue, float saturation, float lightness) {
        return new Palette.HslPoint(hue, saturation, lightness);
    }

    private static void assertHsl(Palette.HslPoint expected, Palette.HslPoint actual) {
        assertEquals(expected.hue(), actual.hue(), HSL_TOLERANCE, "hue");
        assertEquals(expected.saturation(), actual.saturation(), HSL_TOLERANCE, "saturation");
        assertEquals(expected.lightness(), actual.lightness(), HSL_TOLERANCE, "lightness");
    }

    /** A layer with palettes and no median. */
    private static Palette.Layer layer(Palette... palettes) {
        return new Palette.Layer(VariantLayer.ownSet("body"), List.of(palettes), Optional.empty());
    }

    @Test
    void aRangeOfOneKeepsTheRolledColour() {
        Palette wide =
                new Palette(
                        new InclusiveRange<>(0, 359),
                        new InclusiveRange<>(0, 100),
                        new InclusiveRange<>(0, 100),
                        10);
        Palette.HslPoint centre = hsl(82.5F, 28.7F, 33.1F);
        RandomSource unscaled = RandomSource.create(1);
        RandomSource scaled = RandomSource.create(1);

        for (int i = 0; i < ROLLS; i++) {
            assertEquals(wide.roll(unscaled), wide.roll(scaled, centre, 1.0), "roll " + i);
        }
    }

    @Test
    void aRangeOfZeroGivesTheCentre() {
        Palette.HslPoint centre = hsl(82.5F, 28.7F, 33.1F);

        assertEquals(centre, Palette.scaled(hsl(200, 90, 5), centre, 0));
    }

    @Test
    void aRangeOfTwoDoublesTheDistanceAndStaysInBounds() {
        assertHsl(hsl(60, 70, 35), Palette.scaled(hsl(50, 60, 40), hsl(40, 50, 45), 2));
        assertHsl(hsl(60, 100, 0), Palette.scaled(hsl(50, 90, 5), hsl(40, 40, 60), 2));
        assertHsl(hsl(60, 0, 100), Palette.scaled(hsl(50, 5, 90), hsl(40, 60, 40), 2));
    }

    @Test
    void theHueWrapsAtTheTurn() {
        // From 359 to 1 is 2 degrees up, not 358 down.
        assertHsl(hsl(359, 50, 50), Palette.scaled(hsl(1, 50, 50), hsl(359, 50, 50), 0));
        assertHsl(hsl(0, 50, 50), Palette.scaled(hsl(1, 50, 50), hsl(359, 50, 50), 0.5));
        assertHsl(hsl(1, 50, 50), Palette.scaled(hsl(1, 50, 50), hsl(359, 50, 50), 1));
        assertHsl(hsl(3, 50, 50), Palette.scaled(hsl(1, 50, 50), hsl(359, 50, 50), 2));
        assertHsl(hsl(357, 50, 50), Palette.scaled(hsl(359, 50, 50), hsl(1, 50, 50), 2));
    }

    /** Most Tyrannosaurus rolls lie within 1 percent of the centre: rounding would undo them. */
    @Test
    void aScaledMoveBelowOnePercentStillChangesTheColour() {
        Palette one =
                new Palette(
                        new InclusiveRange<>(83, 83),
                        new InclusiveRange<>(28, 28),
                        new InclusiveRange<>(33, 33),
                        10);
        Palette.HslPoint centre = hsl(83, 28.7F, 33.5F);

        assertNotEquals(
                one.roll(RandomSource.create(1)), one.roll(RandomSource.create(1), centre, 1.6));
    }

    /** Black has no hue and no saturation: a roll that became RGB first would lose both. */
    @Test
    void theScalingRunsBeforeTheRgbConversion() {
        Palette black =
                new Palette(
                        new InclusiveRange<>(120, 120),
                        new InclusiveRange<>(100, 100),
                        new InclusiveRange<>(0, 0),
                        10);

        assertEquals(
                LayerColour.of(0xFFFF00),
                black.roll(RandomSource.create(1), hsl(0, 100, 100), 0.5));
    }

    @Test
    void theCentreIsTheMedianAndTheMiddleHueOfTheHeaviestPalettes() {
        Palette.Layer layer =
                new Palette.Layer(
                        VariantLayer.ownSet("body"),
                        Optional.empty(),
                        List.of(palette(82, 83, 40), palette(83, 86, 40), palette(100, 200, 3)),
                        Optional.empty(),
                        Optional.of(new Palette.Median(28.7F, 33.5F)));

        assertEquals(hsl(84, 28.7F, 33.5F), layer.centre());
    }

    @Test
    void aLayerWithoutAMedianCentresOnItsHeaviestPalettes() {
        Palette rare =
                new Palette(
                        new InclusiveRange<>(100, 200),
                        new InclusiveRange<>(80, 90),
                        new InclusiveRange<>(5, 10),
                        3);

        assertEquals(hsl(30, 25, 30), layer(palette(20, 40, 40), rare).centre());
    }

    @Test
    void theCentreOfHuesOnBothSidesOfZeroLiesBetweenThem() {
        Palette below = palette(350, 359, 40);
        Palette above = palette(0, 10, 40);

        assertEquals(hsl(0, 25, 30), layer(below, above).centre());
        assertEquals(hsl(0, 25, 30), layer(above, below).centre());
    }

    /** 200 to 299 is the one wide gap, so the covered arc runs from 300 over 0 to 199. */
    @Test
    void theHueCentreDoesNotDependOnThePaletteOrder() {
        Palette top = palette(300, 359, 40);
        Palette low = palette(0, 139, 40);
        Palette middle = palette(140, 199, 40);

        assertEquals(hsl(69.5F, 25, 30), layer(top, low, middle).centre());
        assertEquals(hsl(69.5F, 25, 30), layer(low, top, middle).centre());
        assertEquals(hsl(69.5F, 25, 30), layer(middle, low, top).centre());
    }

    /** D924: the painted colour is the centre; an offset layer has its offset on that. */
    @Test
    void thePaintedColourIsTheCentreOrTheOffsetOnTheSourcesCentre() {
        Palette.Layer body = layer(palette(20, 40, 10));
        Palette.Layer outline = offsetLayer(new Palette.Offset("body", -10, 0, -8));

        // HSL 30, 25 %, 30 %, then 20, 25 %, 22 %.
        assertEquals(0x5F4C39, body.paintedRgb(null));
        assertEquals(0x46332A, outline.paintedRgb(body));
    }

    @Test
    void aLayerWithNoPalettesAndNoSourceHasNoPaintedColour() {
        Palette.Layer outline = offsetLayer(new Palette.Offset("body", -10, 0, -8));

        assertThrows(IllegalArgumentException.class, () -> outline.paintedRgb(null));
        assertThrows(IllegalArgumentException.class, () -> outline.paintedRgb(outline));
        assertThrows(IllegalArgumentException.class, () -> layer().paintedRgb(null));
    }

    private static Palette.Layer offsetLayer(Palette.Offset offset) {
        return new Palette.Layer(VariantLayer.ownSet("outline"), List.of(), Optional.of(offset));
    }

    @Test
    void aLayerWithoutPalettesHasNoCentre() {
        assertThrows(IllegalStateException.class, () -> layer().centre());
    }
}
