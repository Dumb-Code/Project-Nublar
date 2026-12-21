package net.dumbcode.projectnublar.api.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import net.minecraft.util.ARGB;
import net.minecraft.util.InclusiveRange;
import org.junit.jupiter.api.Test;

/**
 * The colour maths of a dinosaur's layer (D587, D920): the packed vertex colour, and {@link
 * LayerTint#apply}, the CPU form of the shader {@code dino_recolour.fsh}. A texel takes the
 * colour's hue, its saturation and lightness move by the packed shifts, the lightness with a soft
 * shoulder at black and white, the tint strength mixes it with the painted texel, and the opacity
 * scales its alpha.
 */
class LayerTintTest {
    private static final int ZERO_SHIFT = 127;
    private static final int RED = 0xFF0000;
    private static final int GREEN = 0x00FF00;
    private static final int BLUE = 0x0000FF;

    /** HSL 19 degrees, 37 %, 20 %. */
    private static final int DARK_BROWN = 0x462C20;

    /** HSL 30 degrees, 50 %, 40 %: a texel, and the median of a texture that is all this texel. */
    private static final int MID_BROWN = 0xFF996633;

    private static final Palette.Median MID_BROWN_MEDIAN = new Palette.Median(50F, 40F);

    /** One step of a byte, the rounding of the maths. */
    private static final int BYTE_TOLERANCE = 1;

    /** The lightness range at each end that has the soft shoulder. */
    private static final float SHOULDER = 0.15F;

    /** One step of the packed shift. */
    private static final float SHIFT_STEP = 1F / 127;

    private static int hueOnly(int rgb) {
        return LayerTint.pack(LayerColour.of(rgb), null, false);
    }

    private static int packed(int rgb, float medianSaturation, float medianLightness) {
        Palette.Median median = new Palette.Median(medianSaturation, medianLightness);
        return LayerTint.pack(LayerColour.of(rgb), median, false);
    }

    @Test
    void theHueTakesTheRedByteInStepsOf1Over256OfATurn() {
        assertEquals(0, ARGB.red(hueOnly(RED)));
        assertEquals(85, ARGB.red(hueOnly(GREEN)), "a third of a turn");
        assertEquals(171, ARGB.red(hueOnly(BLUE)), "two thirds of a turn");
        assertEquals(255, ARGB.alpha(hueOnly(BLUE)), "full tint strength and opacity");
    }

    @Test
    void aColourAtTheLayersMedianShiftsNothing() {
        // Pure red: saturation 100 %, lightness 50 %.
        int packed = packed(RED, 100F, 50F);

        assertEquals(ZERO_SHIFT, ARGB.green(packed));
        assertEquals(ZERO_SHIFT, ARGB.blue(packed));
        assertEquals(hueOnly(RED), packed);
    }

    @Test
    void theShiftIsTheColourMinusTheMedianClampedTo1() {
        // DARK_BROWN against a median of 30 % and 40 %: shifts of +0.07 and -0.2.
        int packed = packed(DARK_BROWN, 30F, 40F);
        // White against a median lightness of 0 %, black against 100 %: 96 % and 4 % of the range.
        int lighter = packed(0xFFFFFF, 0F, 0F);
        int darker = packed(0x000000, 0F, 100F);

        assertEquals(ZERO_SHIFT + 9, ARGB.green(packed), 1);
        assertEquals(ZERO_SHIFT - 25, ARGB.blue(packed), 1);
        assertEquals(249, ARGB.blue(lighter));
        assertEquals(5, ARGB.blue(darker));
    }

    @Test
    void noPackedValueIsNone() {
        for (int rgb = 0; rgb <= 0xFFFFFF; rgb += 0x0F0F0F) {
            for (float median = 0F; median <= 100F; median += 25F) {
                int packed = packed(rgb, median, 100F - median);
                assertNotEquals(LayerTint.NONE, packed);
                assertTrue(ARGB.green(packed) <= 254 && ARGB.blue(packed) <= 254);
            }
        }
        assertNotEquals(LayerTint.NONE, hueOnly(0xFFFFFF));
    }

    @Test
    void aLayerWithNoColourPacksNone() {
        assertEquals(LayerTint.NONE, LayerTint.pack(LayerColour.UNSET, MID_BROWN_MEDIAN, false));
        assertEquals(LayerTint.NONE, LayerTint.pack(LayerColour.UNSET, null, true));
    }

    @Test
    void aPercentTakesTheNearestOf16Steps() {
        assertEquals(0, LayerTint.sixteenth(0));
        assertEquals(8, LayerTint.sixteenth(50));
        assertEquals(15, LayerTint.sixteenth(100));
    }

    /** The alpha byte of the shader: the tint strength in its high half, the opacity in its low. */
    @Test
    void theAlphaByteHoldsTheTintStrengthOverTheOpacity() {
        int layer = LayerTint.pack(new LayerColour(GREEN, 100, 20, 60), null, false);
        int base = LayerTint.pack(new LayerColour(GREEN, 100, 20, 60), null, true);

        assertEquals(0x93, ARGB.alpha(layer), "9 of 15 tint, 3 of 15 opacity");
        assertEquals(3, LayerTint.opacitySixteenth(layer));
        assertFalse(LayerTint.isSolid(layer));
        assertEquals(0x9F, ARGB.alpha(base), "the base pass is solid");
        assertTrue(LayerTint.isSolid(base));
    }

    @Test
    void withNoShiftATexelTakesTheHueAndKeepsItsSaturationAndLightness() {
        // Recoloured to blue with no shift: HSL 240, 50 %, 40 %.
        assertColour(0xFF333399, LayerTint.apply(MID_BROWN, hueOnly(BLUE)));
    }

    @Test
    void theShiftMovesEveryTexelByTheSameAmountSoTheDetailStays() {
        int packed = ARGB.color(255, 0, ZERO_SHIFT, ZERO_SHIFT - 25);
        // Two greys 20 % apart in lightness (40 % and 60 %), with no saturation to move.
        int dark = LayerTint.apply(0xFF666666, packed);
        int light = LayerTint.apply(0xFF999999, packed);

        assertColour(0xFF343434, dark);
        assertColour(0xFF676767, light);
        assertEquals(51, ARGB.red(light) - ARGB.red(dark), BYTE_TOLERANCE, "20 % apart still");
    }

    @Test
    void aSaturationShiftPastTheEndIsClampedTo0Or1() {
        int grey = ARGB.color(255, 0, 0, ZERO_SHIFT);
        int full = ARGB.color(255, 0, 254, ZERO_SHIFT);

        assertColour(0xFF666666, LayerTint.apply(MID_BROWN, grey));
        assertColour(0xFFCC0000, LayerTint.apply(MID_BROWN, full));
    }

    private static float lightnessOf(int rgb) {
        return (float) (ColourDistance.hslLightness(rgb) / 100);
    }

    /** The lightness that the median of a layer draws for a pick: 4 % to 96 %. */
    private static float targetOf(int picked) {
        return Math.clamp(picked / 255F, 0.04F, 0.96F);
    }

    private static int grey(int value) {
        return ARGB.color(255, value, value, value);
    }

    /** The female Velociraptor's pale belly in a dark colour: its shaded texels turned black. */
    @Test
    void aDarkColourOnAPaleLayerLeavesNoTexelBlackAndKeepsTheirOrder() {
        for (int target : new int[] {0x0D0D0D, 0x1A1A1A, 0x333333}) {
            int packed = packed(target, 0F, 77F);
            int last = 0;
            for (int value = 13; value <= 255; value++) {
                int drawn = ARGB.red(LayerTint.apply(grey(value), packed));
                assertTrue(drawn > 0, value + " is black at " + Integer.toHexString(target));
                assertTrue(drawn >= last, value + " is darker than the texel below it");
                last = drawn;
            }
            assertEquals(0, ARGB.red(LayerTint.apply(grey(0), packed)), "black stays black");
        }
    }

    @Test
    void aPaleColourOnADarkLayerLeavesNoTexelWhiteAndKeepsTheirOrder() {
        for (int target : new int[] {0xF2F2F2, 0xE5E5E5, 0xCCCCCC}) {
            int packed = packed(target, 0F, 23F);
            int last = 255;
            for (int value = 242; value >= 0; value--) {
                int drawn = ARGB.red(LayerTint.apply(grey(value), packed));
                assertTrue(drawn < 255, value + " is white at " + Integer.toHexString(target));
                assertTrue(drawn <= last, value + " is lighter than the texel above it");
                last = drawn;
            }
            assertEquals(255, ARGB.red(LayerTint.apply(grey(255), packed)), "white stays white");
        }
    }

    @Test
    void theMedianDrawsThePickedLightnessFromFourToNinetySixPercent() {
        for (int picked : new int[] {0, 5, 13, 26, 51, 128, 204, 230, 242, 250, 255}) {
            for (int median = 1; median < 255; median++) {
                int packed = packed(grey(picked) & 0xFFFFFF, 0F, median / 2.55F);
                assertEquals(
                        targetOf(picked) * 255,
                        ARGB.red(LayerTint.apply(grey(median), packed)),
                        SHIFT_STEP * 255,
                        picked + " on a median of " + median);
            }
        }
    }

    /** The medians of a dark and of a pale layer, such as the Velociraptor's back and belly. */
    @Test
    void aNearBlackOrNearWhitePickLandsWithinOneByteOnAPaleAndADarkMedian() {
        for (float target : new float[] {0F, 0.02F, 0.05F, 0.95F, 0.98F, 1F}) {
            for (float median : new float[] {0.23F, 0.77F}) {
                int picked = Math.round(target * 255);
                int packed = packed(grey(picked) & 0xFFFFFF, 0F, median * 100);
                assertEquals(
                        targetOf(picked),
                        LayerTint.movedLightness(median, ARGB.blue(packed)),
                        1.05F / 255,
                        target + " on a median of " + median);
            }
        }
    }

    @Test
    void blackAndNearBlackDifferOnTheRaptorsBelly() {
        int texel = grey(197);
        int black = LayerTint.apply(texel, packed(0x000000, 29.8F, 77.3F));
        int nearBlack = LayerTint.apply(texel, packed(0x0D0D0D, 29.8F, 77.3F));

        assertEquals(10, ARGB.red(black), BYTE_TOLERANCE);
        assertEquals(13, ARGB.red(nearBlack), BYTE_TOLERANCE);
        assertNotEquals(black, nearBlack);
    }

    /** The shipped base has texels well above its median: they stay visible under a black pick. */
    @Test
    void aBlackPickKeepsThePatternOfTheRaptorsBase() throws IOException {
        int packed = packed(0x000000, 47.3F, 39F);
        int[] lightness =
                Arrays.stream(LayerTextures.read("velociraptor", Gender.FEMALE, "base").argb())
                        .filter(texel -> ARGB.alpha(texel) >= 26)
                        .distinct()
                        .map(texel -> Math.round(lightnessOf(LayerTint.apply(texel, packed)) * 255))
                        .distinct()
                        .sorted()
                        .toArray();
        int median = Math.round(LayerTint.movedLightness(0.39F, ARGB.blue(packed)) * 255);

        assertTrue(lightness.length >= 3, "only " + lightness.length + " shades");
        assertTrue(
                lightness[lightness.length - 1] >= median + 5,
                "the lightest is " + lightness[lightness.length - 1] + " over " + median);
    }

    @Test
    void aHigherLightnessByteNeverDrawsATexelDarker() {
        for (int value = 0; value <= 255; value++) {
            float last = 0;
            for (int lightnessByte = 0; lightnessByte <= 254; lightnessByte++) {
                float moved = LayerTint.movedLightness(value / 255F, lightnessByte);
                assertTrue(moved >= last, value + " falls at byte " + lightnessByte);
                last = moved;
            }
            assertEquals(1F, last, "byte 254 is white");
        }
    }

    @Test
    void aBlackOrWhiteMedianMovesToTheEndOfTheTargets() {
        int black = LayerTint.apply(grey(0), packed(0x000000, 0F, 0F));
        int white = LayerTint.apply(grey(255), packed(0xFFFFFF, 0F, 100F));

        assertEquals(10, ARGB.red(black), BYTE_TOLERANCE);
        assertEquals(245, ARGB.red(white), BYTE_TOLERANCE);
    }

    /** Outside the shoulders a texel moves by the shift alone, and the two parts meet. */
    @Test
    void outsideTheShouldersTheLightnessIsThePlainShift() {
        for (int shiftStep = -127; shiftStep <= 127; shiftStep++) {
            float shift = shiftStep / 127F;
            for (int step = 0; step <= 255; step++) {
                float lightness = step / 255F;
                float plain = lightness + shift;
                float moved = LayerTint.movedLightness(lightness, shiftStep + ZERO_SHIFT);
                assertTrue(moved >= 0 && moved <= 1, lightness + " by " + shift + ": " + moved);
                if (plain >= SHOULDER && plain <= 1 - SHOULDER) {
                    assertEquals(plain, moved, 1e-6, lightness + " by " + shift);
                }
            }
        }
        // A shift of 51/127, 0.4016: the texels just inside the shoulders.
        assertEquals(SHOULDER, LayerTint.movedLightness(0.5515F, ZERO_SHIFT - 51), 1e-3);
        assertEquals(1 - SHOULDER, LayerTint.movedLightness(0.4485F, ZERO_SHIFT + 51), 1e-3);
    }

    /** The shipped belly in the lead's dark brown: 5.7 % of its texels were black. */
    @Test
    void theRaptorsBellyKeepsItsShadeInADarkBrown() throws IOException {
        int brown = 0x542614;
        int packed = packed(brown, 29.8F, 77.3F);
        int[] texels =
                Arrays.stream(LayerTextures.read("velociraptor", Gender.FEMALE, "belly").argb())
                        .filter(texel -> ARGB.alpha(texel) >= 26)
                        .distinct()
                        .toArray();
        assertTrue(texels.length > 10, "only " + texels.length + " colours");

        float darkest = 1;
        float lightest = 0;
        for (int texel : texels) {
            float drawn = lightnessOf(LayerTint.apply(texel, packed));
            assertTrue(drawn > 0.05F, Integer.toHexString(texel) + " draws at " + drawn);
            darkest = Math.min(darkest, drawn);
            lightest = Math.max(lightest, drawn);
        }
        assertTrue(lightest - darkest > 0.1F, "the shade is gone: " + darkest + "-" + lightest);
        int median = Palette.rgbOf(30, 29.8F, 77.3F);
        assertEquals(
                lightnessOf(brown),
                lightnessOf(LayerTint.apply(ARGB.opaque(median), packed)),
                SHIFT_STEP);
    }

    @Test
    void atFullOpacityTheAlphaOfTheTexelIsKept() {
        int packed = packed(DARK_BROWN, 30F, 40F);

        for (int alpha = 0; alpha <= 255; alpha++) {
            int texel = ARGB.color(alpha, MID_BROWN);
            assertEquals(alpha, ARGB.alpha(LayerTint.apply(texel, packed)));
        }
    }

    /** One pass at 50 %: 8 of 15 steps. */
    @Test
    void theOpacityScalesTheAlphaOfTheTexel() {
        int half = LayerTint.pack(new LayerColour(GREEN, 100, 50, 100), null, false);
        int clear = LayerTint.pack(new LayerColour(GREEN, 100, 0, 100), null, false);

        assertEquals(136, ARGB.alpha(LayerTint.apply(MID_BROWN, half)));
        assertEquals(0, ARGB.alpha(LayerTint.apply(MID_BROWN, clear)));
        assertEquals(
                ARGB.transparent(LayerTint.apply(MID_BROWN, hueOnly(GREEN))),
                ARGB.transparent(LayerTint.apply(MID_BROWN, half)),
                "the opacity changes no colour");
    }

    @Test
    void withNoTintStrengthEveryTexelKeepsItsPaintedColour() {
        LayerColour noTint = new LayerColour(GREEN, 100, 100, 0);
        int packed = LayerTint.pack(noTint, new Palette.Median(20F, 70F), false);

        for (int value = 0; value <= 255; value++) {
            int texel = ARGB.color(255, value, 255 - value, value / 2);
            assertEquals(texel, LayerTint.apply(texel, packed));
        }
    }

    /** At 60 % (9 of 15 steps) a channel is 9 parts of the recoloured one and 6 of the painted. */
    @Test
    void theTintStrengthMixesThePaintedWithTheRecolouredTexel() {
        int full = LayerTint.apply(MID_BROWN, hueOnly(BLUE));
        int packed = LayerTint.pack(new LayerColour(BLUE, 100, 100, 60), null, false);
        int mixed = LayerTint.apply(MID_BROWN, packed);

        assertEquals(
                (9 * ARGB.red(full) + 6 * ARGB.red(MID_BROWN)) / 15F,
                ARGB.red(mixed),
                BYTE_TOLERANCE);
        assertEquals(
                (9 * ARGB.blue(full) + 6 * ARGB.blue(MID_BROWN)) / 15F,
                ARGB.blue(mixed),
                BYTE_TOLERANCE);
    }

    /** A shift byte is a step of 1/127: the shift at 0 % rounds down, so that no colour is left. */
    @Test
    void withNoSaturationATexelOfTheMedianTakesAGrey() {
        assertGreyAtNoSaturation(MID_BROWN, MID_BROWN_MEDIAN);
        assertGreyAtNoSaturation(0xFF9A6633, new Palette.Median(50.24F, 40.2F));
        assertGreyAtNoSaturation(0xFF804040, new Palette.Median(33.3333F, 37.647F));
        assertGreyAtNoSaturation(0xFFFF0000, new Palette.Median(100F, 50F));
    }

    private static void assertGreyAtNoSaturation(int texel, Palette.Median median) {
        LayerColour grey = new LayerColour(GREEN, 0, 100, 100);
        int drawn = LayerTint.apply(texel, LayerTint.pack(grey, median, false));
        String message = Integer.toHexString(texel) + " drawn as " + Integer.toHexString(drawn);

        assertEquals(ARGB.red(drawn), ARGB.green(drawn), message);
        assertEquals(ARGB.red(drawn), ARGB.blue(drawn), message);
    }

    /**
     * The saturation of this colour is a rounding above 1: the shift byte at 0 % wrapped round from
     * 0 to 255, so the layer got the most colour in place of none.
     */
    @Test
    void withNoMedianAFullySaturatedColourStillGoesToGrey() {
        int packed = LayerTint.pack(new LayerColour(0x400000, 0, 100, 100), null, false);
        int drawn = LayerTint.apply(0xFFC02020, packed);

        assertEquals(0, ARGB.green(packed));
        assertEquals(ARGB.red(drawn), ARGB.green(drawn));
        assertEquals(ARGB.red(drawn), ARGB.blue(drawn));
    }

    /** The client may lack a layer's median: the saturation still makes the layer more grey. */
    @Test
    void withNoMedianTheSaturationStillTakesTheColourOutOfTheLayer() {
        int texel = 0xFF80603C;
        int spread = 255;
        for (int saturation = 100; saturation >= 0; saturation -= 25) {
            LayerColour colour = new LayerColour(0x3A5F2B, saturation, 100, 100);
            int packed = LayerTint.pack(colour, null, false);
            int drawn = LayerTint.apply(texel, packed);
            int nextSpread = ARGB.green(drawn) - ARGB.blue(drawn);

            assertEquals(ZERO_SHIFT, ARGB.blue(packed), "the lightness stays");
            assertTrue(nextSpread < spread, saturation + " %: " + nextSpread + " of " + spread);
            spread = nextSpread;
        }
        assertEquals(0, spread, "this texel is less saturated than the colour: grey at 0 %");
    }

    /**
     * A grey has no hue, and a nearly grey colour a rounded one: a layer whose hue came from the
     * saturated colour turned red at 0 %.
     */
    @Test
    void theSaturationNeverMovesTheHue() {
        int hue = ARGB.red(hueOnly(0x3A5F2B));

        for (int saturation = 0; saturation <= 100; saturation++) {
            LayerColour colour = new LayerColour(0x3A5F2B, saturation, 100, 100);
            assertEquals(
                    hue,
                    ARGB.red(LayerTint.pack(colour, MID_BROWN_MEDIAN, false)),
                    saturation + " %");
        }
    }

    @Test
    void theHueOfAColourIsInTurns() {
        assertEquals(0F, LayerTint.hueOf(RED));
        assertEquals(1F / 3, LayerTint.hueOf(GREEN), 1e-6);
        assertEquals(2F / 3, LayerTint.hueOf(BLUE), 1e-6);
        assertEquals(19F / 360, LayerTint.hueOf(DARK_BROWN), 1F / 360);
        assertEquals(0F, LayerTint.hueOf(0x808080), "a grey has hue 0");
        assertEquals(330F / 360, LayerTint.hueOf(0xFF0080), 1F / 360, "below red wraps");
    }

    private static Palette.Layer layerOf(String name, int hue, int saturation, int lightness) {
        return new Palette.Layer(
                VariantLayer.ownSet(name),
                Optional.empty(),
                List.of(
                        new Palette(
                                new InclusiveRange<>(hue, hue),
                                new InclusiveRange<>(saturation, saturation),
                                new InclusiveRange<>(lightness, lightness),
                                1)),
                Optional.empty(),
                Optional.of(new Palette.Median(saturation, lightness)));
    }

    private static final Palette.Layer BROWN_LAYER = layerOf("base", 30, 50, 40);

    /** The layer {@code outline}: the brown layer's hue plus 60, 10 points darker. */
    private static final Palette.Layer OUTLINE =
            new Palette.Layer(
                    VariantLayer.ownSet("outline"),
                    List.of(),
                    Optional.of(new Palette.Offset("base", 60, 0, -10)));

    /** At each tint strength: the shader's steps, and the opacity plays no part. */
    @Test
    void drawnIsApplyOfThePaintedTexel() {
        int texel = ARGB.opaque(BROWN_LAYER.paintedRgb(null));
        for (int tint = 0; tint <= 100; tint += 5) {
            LayerColour colour = new LayerColour(0x3A5F2B, 80, 40, tint);
            int packed = LayerTint.pack(colour, BROWN_LAYER.median().orElseThrow(), true);

            assertEquals(
                    ARGB.transparent(LayerTint.apply(texel, packed)),
                    LayerTint.drawn(colour, BROWN_LAYER, null),
                    tint + " %");
        }
        assertEquals(
                BROWN_LAYER.paintedRgb(null),
                LayerTint.drawn(LayerColour.UNSET, BROWN_LAYER, null),
                "a layer with no colour shows the artist's");
    }

    @Test
    void anOffsetLayerDrawsFromItsSourcesCentre() {
        LayerColour noTint = new LayerColour(BLUE, 100, 100, 0);
        LayerColour centre = LayerColour.of(BROWN_LAYER.paintedRgb(null));
        LayerColour offset = OUTLINE.offset().orElseThrow().apply(centre);

        assertEquals(offset.rgb(), LayerTint.drawn(noTint, OUTLINE, BROWN_LAYER));
        assertNotEquals(
                LayerTint.drawn(noTint, BROWN_LAYER, null),
                LayerTint.drawn(noTint, OUTLINE, BROWN_LAYER));
    }

    @Test
    void anOffsetLayerWithNoSourceIsRefused() {
        LayerColour blue = LayerColour.of(BLUE);
        assertThrows(IllegalArgumentException.class, () -> LayerTint.drawn(blue, OUTLINE, null));
    }

    /** 50 % is 8 of the shader's 15 steps, so the drawn tint is at 8/15, not at a half. */
    @Test
    void aTintOfFiftyPercentUsesEightFifteenthsInBoth() {
        int painted = LayerTint.drawn(new LayerColour(BLUE, 100, 100, 0), BROWN_LAYER, null);
        int full = LayerTint.drawn(LayerColour.of(BLUE), BROWN_LAYER, null);
        int half = LayerTint.drawn(new LayerColour(BLUE, 100, 100, 50), BROWN_LAYER, null);

        float step = (8 * ARGB.blue(full) + 7 * ARGB.blue(painted)) / 15F;
        assertEquals(step, ARGB.blue(half), BYTE_TOLERANCE);
        assertTrue(
                Math.abs((ARGB.blue(full) + ARGB.blue(painted)) / 2F - ARGB.blue(half)) > 5,
                "a half and 8/15 are not told apart");
    }

    /** Two layers painted in other hues with one saturation and lightness show the same tint. */
    @Test
    void atFullTintTheLayersOwnHueIsNotUsed() {
        Palette.Layer violet = layerOf("stripes", 280, 50, 40);
        LayerColour green = LayerColour.of(0x3A5F2B);
        LayerColour half = new LayerColour(0x3A5F2B, 100, 100, 50);

        assertColour(
                LayerTint.drawn(green, BROWN_LAYER, null), LayerTint.drawn(green, violet, null));
        assertTrue(
                ColourDistance.deltaE00(
                                LayerTint.drawn(half, BROWN_LAYER, null),
                                LayerTint.drawn(half, violet, null))
                        > 5);
    }

    @Test
    void opacityChangesNothing() {
        int solid = LayerTint.drawn(new LayerColour(BLUE, 70, 100, 60), BROWN_LAYER, null);
        for (int opacity = 0; opacity < 100; opacity += 20) {
            LayerColour colour = new LayerColour(BLUE, 70, opacity, 60);
            assertEquals(solid, LayerTint.drawn(colour, BROWN_LAYER, null), opacity + " %");
        }
    }

    private static void assertColour(int expected, int actual) {
        String message = Integer.toHexString(expected) + " vs " + Integer.toHexString(actual);
        assertEquals(ARGB.alpha(expected), ARGB.alpha(actual), message);
        assertEquals(ARGB.red(expected), ARGB.red(actual), BYTE_TOLERANCE, message);
        assertEquals(ARGB.green(expected), ARGB.green(actual), BYTE_TOLERANCE, message);
        assertEquals(ARGB.blue(expected), ARGB.blue(actual), BYTE_TOLERANCE, message);
    }
}
