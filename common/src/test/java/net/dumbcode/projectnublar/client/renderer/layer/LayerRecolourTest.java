package net.dumbcode.projectnublar.client.renderer.layer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.util.ARGB;
import org.junit.jupiter.api.Test;

/**
 * The colour maths of the layer recolour (F1.5 Task 8c, D587): the packed vertex colour, and {@link
 * LayerRecolour#apply}, the CPU form of the shader {@code dino_recolour.fsh}. A texel takes the
 * rolled hue, its saturation and lightness move by the packed shifts and are clamped, and its alpha
 * is kept.
 */
class LayerRecolourTest {
    private static final int ZERO_SHIFT = 127;
    private static final int RED = 0xFF0000;
    private static final int GREEN = 0x00FF00;
    private static final int BLUE = 0x0000FF;

    /** HSL 19 degrees, 37 %, 20 %. */
    private static final int DARK_BROWN = 0x462C20;

    /** One step of a byte, the rounding of the maths. */
    private static final int BYTE_TOLERANCE = 1;

    @Test
    void theHueTakesTheRedByteInStepsOf1Over256OfATurn() {
        assertEquals(0, ARGB.red(LayerRecolour.packHue(RED)));
        assertEquals(85, ARGB.red(LayerRecolour.packHue(GREEN)), "a third of a turn");
        assertEquals(171, ARGB.red(LayerRecolour.packHue(BLUE)), "two thirds of a turn");
        assertEquals(255, ARGB.alpha(LayerRecolour.packHue(BLUE)));
    }

    @Test
    void aColourAtTheLayersMedianShiftsNothing() {
        // Pure red: saturation 100 %, lightness 50 %.
        int packed = LayerRecolour.pack(RED, 100F, 50F);

        assertEquals(ZERO_SHIFT, ARGB.green(packed));
        assertEquals(ZERO_SHIFT, ARGB.blue(packed));
        assertEquals(LayerRecolour.packHue(RED), packed);
    }

    @Test
    void theShiftIsTheColourMinusTheMedianClampedTo1() {
        // DARK_BROWN against a median of 30 % and 40 %: shifts of +0.07 and -0.2.
        int packed = LayerRecolour.pack(DARK_BROWN, 30F, 40F);
        // White against a median lightness of 0 %, black against 100 %: shifts of +1 and -1.
        int lighter = LayerRecolour.pack(0xFFFFFF, 0F, 0F);
        int darker = LayerRecolour.pack(0x000000, 0F, 100F);

        assertEquals(ZERO_SHIFT + 9, ARGB.green(packed), 1);
        assertEquals(ZERO_SHIFT - 25, ARGB.blue(packed), 1);
        assertEquals(254, ARGB.blue(lighter));
        assertEquals(0, ARGB.blue(darker));
    }

    @Test
    void noPackedValueIsNone() {
        for (int rgb = 0; rgb <= 0xFFFFFF; rgb += 0x0F0F0F) {
            for (float median = 0F; median <= 100F; median += 25F) {
                int packed = LayerRecolour.pack(rgb, median, 100F - median);
                assertNotEquals(LayerRecolour.NONE, packed);
                assertTrue(ARGB.green(packed) <= 254 && ARGB.blue(packed) <= 254);
            }
        }
        assertNotEquals(LayerRecolour.NONE, LayerRecolour.packHue(0xFFFFFF));
    }

    @Test
    void withNoShiftATexelTakesTheHueAndKeepsItsSaturationAndLightness() {
        // A mid brown (HSL 30, 50 %, 40 %) recoloured to blue with no shift: HSL 240, 50 %, 40 %.
        int texel = 0xFF996633;
        int recoloured = LayerRecolour.apply(texel, LayerRecolour.packHue(BLUE));

        assertColour(0xFF333399, recoloured);
    }

    @Test
    void theShiftMovesEveryTexelByTheSameAmountSoTheDetailStays() {
        int packed = ARGB.color(255, 0, ZERO_SHIFT, ZERO_SHIFT - 25);
        // Two greys 20 % apart in lightness (40 % and 60 %), with no saturation to move.
        int dark = LayerRecolour.apply(0xFF666666, packed);
        int light = LayerRecolour.apply(0xFF999999, packed);

        assertColour(0xFF343434, dark);
        assertColour(0xFF676767, light);
        assertEquals(51, ARGB.red(light) - ARGB.red(dark), BYTE_TOLERANCE, "20 % apart still");
    }

    @Test
    void aShiftPastTheEndIsClampedTo0Or1() {
        int lighter = ARGB.color(255, 0, ZERO_SHIFT, 254);
        int darker = ARGB.color(255, 0, ZERO_SHIFT, 0);
        int grey = ARGB.color(255, 0, 0, ZERO_SHIFT);
        int full = ARGB.color(255, 0, 254, ZERO_SHIFT);

        assertColour(0xFFFFFFFF, LayerRecolour.apply(0xFF996633, lighter));
        assertColour(0xFF000000, LayerRecolour.apply(0xFF996633, darker));
        assertColour(0xFF666666, LayerRecolour.apply(0xFF996633, grey));
        assertColour(0xFFCC0000, LayerRecolour.apply(0xFF996633, full));
    }

    @Test
    void theAlphaOfTheTexelIsKept() {
        int packed = LayerRecolour.pack(DARK_BROWN, 30F, 40F);

        assertEquals(0x80, ARGB.alpha(LayerRecolour.apply(0x80996633, packed)));
        assertEquals(0x00, ARGB.alpha(LayerRecolour.apply(0x00996633, packed)));
    }

    @Test
    void theHueOfAColourIsInTurns() {
        assertEquals(0F, LayerRecolour.hueOf(RED));
        assertEquals(1F / 3, LayerRecolour.hueOf(GREEN), 1e-6);
        assertEquals(2F / 3, LayerRecolour.hueOf(BLUE), 1e-6);
        assertEquals(19F / 360, LayerRecolour.hueOf(DARK_BROWN), 1F / 360);
        assertEquals(0F, LayerRecolour.hueOf(0x808080), "a grey has hue 0");
        assertEquals(330F / 360, LayerRecolour.hueOf(0xFF0080), 1F / 360, "below red wraps");
    }

    private static void assertColour(int expected, int actual) {
        String message = Integer.toHexString(expected) + " vs " + Integer.toHexString(actual);
        assertEquals(ARGB.alpha(expected), ARGB.alpha(actual), message);
        assertEquals(ARGB.red(expected), ARGB.red(actual), BYTE_TOLERANCE, message);
        assertEquals(ARGB.green(expected), ARGB.green(actual), BYTE_TOLERANCE, message);
        assertEquals(ARGB.blue(expected), ARGB.blue(actual), BYTE_TOLERANCE, message);
    }
}
