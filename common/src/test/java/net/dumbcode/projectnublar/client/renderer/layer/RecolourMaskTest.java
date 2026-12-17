package net.dumbcode.projectnublar.client.renderer.layer;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.dumbcode.projectnublar.api.dinosaur.LayerColour;
import net.dumbcode.projectnublar.api.dinosaur.LayerTint;
import net.minecraft.util.ARGB;
import org.junit.jupiter.api.Test;

/**
 * The look of a coloured layer while a shader pack draws (F1.5 Task 8c): the pack multiplies the
 * grey mask by the tint, so the texture's median texel draws the layer's colour, every texel takes
 * its hue, and the texture's light and dark detail stays.
 */
class RecolourMaskTest {
    /** HSL 200 degrees, 50 %, 40 %. */
    private static final int BLUE = 0x337799;

    @Test
    void theMedianTexelTimesTheTintIsTheLayersColour() {
        int median = 0x99;
        int mask = RecolourMask.maskTexel(0xFF996633, median);
        int tint = RecolourMask.tint(BLUE);

        assertEquals(Math.round(RecolourMask.MASK_MEDIAN * 255), ARGB.red(mask));
        int drawn = ARGB.multiply(mask, tint);
        assertEquals(ARGB.red(BLUE), ARGB.red(drawn), 1);
        assertEquals(ARGB.green(BLUE), ARGB.green(drawn), 1);
        assertEquals(ARGB.blue(BLUE), ARGB.blue(drawn), 1);
    }

    @Test
    void theMaskIsGreyKeepsTheAlphaAndClampsAt1() {
        int dark = RecolourMask.maskTexel(0x80332211, 0x66);
        int bright = RecolourMask.maskTexel(0xFFFFEEDD, 0x66);

        assertEquals(ARGB.red(dark), ARGB.green(dark));
        assertEquals(ARGB.red(dark), ARGB.blue(dark));
        assertEquals(0x80, ARGB.alpha(dark));
        assertEquals(Math.round(RecolourMask.MASK_MEDIAN * 0x33 / 0x66 * 255), ARGB.red(dark));
        assertEquals(255, ARGB.red(bright));
    }

    @Test
    void aTintPast255IsScaledDownAsAWholeSoTheHueStays() {
        int tint = RecolourMask.tint(0xFFF08040);

        assertEquals(255, ARGB.red(tint));
        assertEquals(255, ARGB.alpha(tint));
        assertEquals(LayerTint.hueOf(0xF08040), LayerTint.hueOf(tint), 1F / 360);
    }

    /** A pack multiplies the mask's alpha by the tint's, so the tint carries the opacity (D920). */
    @Test
    void theTintKeepsTheOpacity() {
        int half = RecolourMask.tint(new LayerColour(BLUE, 100, 50, 100).argb());

        assertEquals(127, ARGB.alpha(half), "the floor of 127.5");
        assertEquals(ARGB.transparent(RecolourMask.tint(BLUE)), ARGB.transparent(half));
        assertEquals(0, ARGB.alpha(RecolourMask.tint(new LayerColour(BLUE, 100, 0, 100).argb())));
        assertEquals(255, ARGB.alpha(RecolourMask.tint(LayerColour.of(BLUE).argb())));
    }

    @Test
    void theMedianOfAHistogramIsItsMiddleValue() {
        int[] histogram = new int[RecolourMask.HISTOGRAM_BINS];
        histogram[10] = 3;
        histogram[200] = 2;
        int[] even = new int[RecolourMask.HISTOGRAM_BINS];
        even[40] = 2;
        even[90] = 2;

        assertEquals(10, RecolourMask.medianOf(histogram));
        assertEquals(40, RecolourMask.medianOf(even));
        assertEquals(0, RecolourMask.medianOf(new int[RecolourMask.HISTOGRAM_BINS]));
    }
}
