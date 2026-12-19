package net.dumbcode.projectnublar.api.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.dumbcode.projectnublar.api.dinosaur.ColourDistance.Lab;
import org.junit.jupiter.api.Test;

/** CIEDE2000 against the published test pairs of Sharma, Wu and Dalal (2005), and its inputs. */
class ColourDistanceTest {
    private static final double SHARMA_TOLERANCE = 1e-4;
    private static final int WHITE = 0xFFFFFF;

    @Test
    void theSharmaPairsGiveTheirPublishedDistance() {
        // Pair 1: the blue region, where the formula turns the chroma and hue axes.
        assertSharma(2.0425, new Lab(50, 2.6772, -79.7751), new Lab(50, 0, -82.7485));
        // Pair 7: a grey has no hue.
        assertSharma(2.3669, new Lab(50, 0, 0), new Lab(50, -1, 2));
        // Pairs 9 and 11: the mean hue changes its side between them.
        assertSharma(7.1792, new Lab(50, 2.49, -0.001), new Lab(50, -2.49, 0.0009));
        assertSharma(7.2195, new Lab(50, 2.49, -0.001), new Lab(50, -2.49, 0.0011));
        // Pair 17: a large distance.
        assertSharma(27.1492, new Lab(50, 2.5, 0), new Lab(73, 25, -18));
    }

    private static void assertSharma(double expected, Lab first, Lab second) {
        assertEquals(expected, ColourDistance.deltaE00(first, second), SHARMA_TOLERANCE);
        assertEquals(expected, ColourDistance.deltaE00(second, first), SHARMA_TOLERANCE);
    }

    /** The published CIELAB values of the sRGB primaries under D65. */
    @Test
    void anSrgbColourGivesItsLabColour() {
        assertLab(100, 0, 0, ColourDistance.labOf(WHITE));
        assertLab(0, 0, 0, ColourDistance.labOf(0x000000));
        assertLab(53.24, 80.09, 67.20, ColourDistance.labOf(0xFF0000));
        assertLab(32.30, 79.19, -107.86, ColourDistance.labOf(0x0000FF));
    }

    private static void assertLab(double lightness, double a, double b, Lab lab) {
        assertEquals(lightness, lab.lightness(), 0.01, lab::toString);
        assertEquals(a, lab.a(), 0.02, lab::toString);
        assertEquals(b, lab.b(), 0.02, lab::toString);
    }

    @Test
    void theSameColourIsAtZeroAndAnAlphaByteIsIgnored() {
        assertEquals(0, ColourDistance.deltaE00(0x3A5F2B, 0xFF3A5F2B));
        assertEquals(100, ColourDistance.deltaE00(WHITE, 0x000000), 0.001);
        assertTrue(ColourDistance.deltaE00(0x3A5F2B, 0x3A602B) > 0);
    }

    @Test
    void theLightnessIsTheMiddleOfTheLargestAndTheSmallestChannel() {
        assertEquals(26.08, ColourDistance.hslLightness(0x503550), 0.005);
        assertEquals(26.08, ColourDistance.hslLightness(0xFF503550), 0.005);
        assertEquals(100, ColourDistance.hslLightness(WHITE));
        assertEquals(0, ColourDistance.hslLightness(0x000000));
    }
}
