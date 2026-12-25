package net.dumbcode.projectnublar.client.renderer.bake;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.IntBinaryOperator;
import net.dumbcode.projectnublar.api.dinosaur.LayerColour;
import net.dumbcode.projectnublar.api.dinosaur.LayerTint;
import net.dumbcode.projectnublar.api.dinosaur.Palette;
import net.dumbcode.projectnublar.client.renderer.bake.LayerCompositor.Half;
import net.dumbcode.projectnublar.client.renderer.bake.LayerCompositor.Source;
import net.dumbcode.projectnublar.client.renderer.mask.ModelSurface;
import net.dumbcode.projectnublar.client.renderer.mask.Occupancy;
import net.dumbcode.projectnublar.client.renderer.mask.PatchKind;
import net.dumbcode.projectnublar.client.renderer.mask.PatchMask;
import net.dumbcode.projectnublar.client.renderer.mask.SparseLayer;
import org.junit.jupiter.api.Test;

/** A baked skin has the texels that the player saw when each layer was drawn over the others. */
class LayerCompositorTest {
    /** The recolour of a layer with no colour: the painted texel. */
    private static final IntBinaryOperator PAINTED = (argb, strength) -> argb;

    /** The side of the skin that the patch tests lay on one flat face. */
    private static final int SKIN = 64;

    private static Source layer(int passes, IntBinaryOperator recolour, int... argb) {
        return new Source(
                new Half(SparseLayer.of(argb, argb.length, 1), recolour, passes, null), null, null);
    }

    private static Source painted(int passes, int... argb) {
        return layer(passes, PAINTED, argb);
    }

    private static int[] baked(Source... sources) {
        int texels = sources[0].main().texels().width() * sources[0].main().texels().height();
        int[] out = new int[texels];
        Arrays.fill(out, 0x7F123456);
        LayerCompositor.composite(out, List.of(sources));
        return out;
    }

    private static void assertTexels(int[] expected, int[] actual) {
        assertArrayEquals(expected, actual, () -> "baked " + hex(actual));
    }

    private static String hex(int[] argb) {
        return Arrays.toString(
                Arrays.stream(argb).mapToObj("0x%08X"::formatted).toArray(String[]::new));
    }

    @Test
    void anOpaqueLayerOverAnOpaqueBase() {
        assertTexels(
                new int[] {0xFF405060, 0xFF102030},
                baked(painted(1, 0xFF102030, 0xFF102030), painted(1, 0xFF405060, 0x00000000)));
    }

    @Test
    void alphaTwentyFiveIsSkippedAndTwentySixIsDrawn() {
        // 255 x 26 / 255 = 26 over black.
        assertTexels(
                new int[] {0xFF000000, 0xFF1A1A1A},
                baked(painted(1, 0xFF000000, 0xFF000000), painted(1, 0x19FFFFFF, 0x1AFFFFFF)));
    }

    @Test
    void aSolidColouredLayerLaidTwiceEqualsTwoPassesOfToday() {
        // First (200 x 128 + 100 x 127) / 255 = 150.2, then (200 x 128 + 150 x 127) / 255 = 175.1.
        assertTexels(
                new int[] {0xFFAFAFAF},
                baked(
                        painted(1, 0xFF646464),
                        layer(2, (argb, strength) -> 0x80C8C8C8, 0x80102030)));
    }

    @Test
    void aSeeThroughLayerIsLaidOnce() {
        // 40 % of 200 over 60 % of 100 is 140; a second pass would give 164.
        assertTexels(
                new int[] {0xFF8C8C8C},
                baked(
                        painted(1, 0xFF646464),
                        layer(1, (argb, strength) -> 0x66C8C8C8, 0xFF102030)));
    }

    @Test
    void aLayerAtFivePercentOpacityStillShows() {
        int packed = LayerTint.pack(new LayerColour(0xFFFFFF, 100, 5, 100), null, false);

        // One fifteenth of 255 is 17, below the cut of 26, which is for painted texels only.
        assertTexels(
                new int[] {0xFF111111},
                baked(
                        painted(1, 0xFF000000),
                        layer(1, (argb, strength) -> LayerTint.apply(argb, packed), 0xFFFFFFFF)));
    }

    @Test
    void aColourLayerWithNoColourIsLaidTwiceAndAFixedLayerOnce() {
        // As the solid and the see-through layer above, but with alpha 128 in both.
        assertTexels(
                new int[] {0xFFAFAFAF, 0xFF646464},
                baked(painted(1, 0xFF646464, 0xFF646464), painted(2, 0x80C8C8C8, 0)));
        assertTexels(
                new int[] {0xFF969696, 0xFF646464},
                baked(painted(1, 0xFF646464, 0xFF646464), painted(1, 0x80C8C8C8, 0)));
    }

    @Test
    void aBrightYellowBodyBakesToYellowNotOlive() {
        int packed = LayerTint.pack(LayerColour.of(0xF2DC1E), new Palette.Median(28F, 33F), true);
        IntBinaryOperator yellow = (argb, strength) -> LayerTint.apply(argb, packed);

        int[] skin =
                baked(
                        layer(2, yellow, 0xFF6B5A3C, 0xFF4A3E29, 0xFF8C7850),
                        layer(2, yellow, 0, 0, 0x806B5A3C));

        // LayerTint.apply makes FFF3DB1D, FFD1BB0B and FFF5E350 of the three body texels, and
        // 80F3DB1D of the layer's texel, which is then laid twice over the last one.
        assertTexels(new int[] {0xFFF3DB1D, 0xFFD1BB0B, 0xFFF3DD29}, skin);
        for (int texel : skin) {
            assertTrue((texel >> 16 & 0xFF) > 200 && (texel >> 8 & 0xFF) > 180, hex(skin));
        }
    }

    @Test
    void theFinalAlphaIsZeroOrTwoHundredFiftyFive() {
        // Beside the base: one pass of alpha 17 is 17, two are 33; a painted alpha of 26 is 26.
        IntBinaryOperator faint = (argb, strength) -> 0x11FF0000;

        assertTexels(
                new int[] {0xFF102030, 0, 0, 0xFF00FF00},
                baked(
                        painted(1, 0x80102030, 0, 0, 0),
                        layer(1, faint, 0, 0xFFFFFFFF, 0, 0),
                        painted(1, 0, 0, 0x19FFFFFF, 0x1A00FF00)));
        assertTexels(
                new int[] {0, 0xFFFF0000}, baked(painted(1, 0, 0), layer(2, faint, 0, 0xFFFFFFFF)));
    }

    @Test
    void aMixedLookTakesEachLayerFromItsOwnFile() {
        Source nublarBody = painted(1, 0xFF111111, 0xFF222222, 0xFF333333);
        Source nublarStripes = painted(1, 0xFF444444, 0, 0);
        Source sornaStripes = painted(1, 0, 0xFF555555, 0);

        assertTexels(
                new int[] {0xFF111111, 0xFF555555, 0xFF333333}, baked(nublarBody, sornaStripes));
        assertTexels(
                new int[] {0xFF444444, 0xFF222222, 0xFF333333}, baked(nublarBody, nublarStripes));
    }

    /** The expected texels are the frame buffer's, worked out pass by pass outside the game. */
    @Test
    void clearHalfClearDarkAndStrongTexelsEqualTheLayeredStack() {
        int body = 0xFF64503C;
        Source base = painted(1, body, body, body, body, body, body);
        Source top = painted(1, 0x000ADCFA, 0x190ADCFA, 0, 0x1A0ADCFA, 0x800ADCFA, 0xFF0ADCFA);

        assertTexels(
                new int[] {0xFF64503C, 0xFF64503C, 0xFF774438, 0xFF9E3642, 0xFF697891, 0xFF0ADCFA},
                baked(
                        base,
                        painted(
                                2,
                                0x00C81428,
                                0x19C81428,
                                0x1AC81428,
                                0x80C81428,
                                0xFFC81428,
                                0x80C81428),
                        top));
        assertTexels(
                new int[] {0xFF64503C, 0xFF64503C, 0xFF514131, 0xFF1A292B, 0xFF076F80, 0xFF0ADCFA},
                baked(
                        base,
                        painted(
                                2,
                                0x00040206,
                                0x19040206,
                                0x1A040206,
                                0x80040206,
                                0xFF040206,
                                0x80040206),
                        top));
    }

    @Test
    void theOrderOfTheLayersMatters() {
        Source base = painted(1, 0xFF000000);
        Source solid = painted(1, 0xFF646464);
        Source clear = painted(1, 0x80C8C8C8);

        // (200 x 128 + 100 x 127) / 255 = 150.
        assertTexels(new int[] {0xFF969696}, baked(base, solid, clear));
        assertTexels(new int[] {0xFF646464}, baked(base, clear, solid));
    }

    @Test
    void aLayerOfAnotherSizeIsRefused() {
        assertThrows(
                IllegalArgumentException.class,
                () -> baked(painted(1, 0xFF000000), painted(1, 0xFF000000, 0xFF000000)));
    }

    /** One flat face from above: x runs across the texture and z down it. */
    private static ModelSurface flatBody() {
        float[] corners = {-32, 0, -32, 32, 0, -32, 32, 0, 32, -32, 0, 32};
        return ModelSurface.of(
                List.of(new ModelSurface.Face("body", corners, 0, 0, SKIN, SKIN)),
                Map.of(),
                SKIN,
                4);
    }

    private static PatchMask mask(PatchKind kind, long seed) {
        Occupancy noEyes = Occupancy.of(new int[SKIN * SKIN], SKIN, SKIN);
        return PatchMask.of(flatBody(), noEyes, kind, seed, 40, 0.5, 0);
    }

    private static SparseLayer full(int argb) {
        int[] texels = new int[SKIN * SKIN];
        Arrays.fill(texels, argb);
        return SparseLayer.of(texels, SKIN, SKIN);
    }

    @Test
    void twoHalvesKeepTheirOwnPatchLayouts() {
        PatchMask split = mask(PatchKind.SPLIT_LENGTH, 1);
        PatchMask mainPatch = mask(PatchKind.MOTTLED, 11);
        PatchMask secondPatch = mask(PatchKind.MOTTLED, 12);
        // The red channel shows the half, and the blue one the patch strength that it was given.
        IntBinaryOperator mainTint = (argb, strength) -> 0xFF100000 | strength;
        IntBinaryOperator secondTint = (argb, strength) -> 0xFF200000 | strength;

        int[] skin =
                baked(
                        new Source(
                                new Half(full(0xFF000000), mainTint, 1, mainPatch),
                                new Half(full(0xFF000000), secondTint, 1, secondPatch),
                                split));

        int second = 0;
        int differing = 0;
        for (int texel = 0; texel < skin.length; texel++) {
            boolean isSecond = split.strengthAt(texel) != 0;
            second += isSecond ? 1 : 0;
            differing += mainPatch.strengthAt(texel) != secondPatch.strengthAt(texel) ? 1 : 0;
            assertEquals(
                    isSecond
                            ? 0xFF200000 | secondPatch.strengthAt(texel)
                            : 0xFF100000 | mainPatch.strengthAt(texel),
                    skin[texel],
                    "texel " + texel);
        }
        assertEquals(SKIN * SKIN / 2, second);
        assertNotEquals(0, differing);
    }

    @Test
    void aSecondHalfWithItsOwnTexelsShowsThemOnlyInsideTheSplit() {
        PatchMask split = mask(PatchKind.SPLIT_LENGTH, 1);
        int[] stripe = new int[SKIN * SKIN];
        Arrays.fill(stripe, 0, SKIN, 0x80FFFFFF);
        int[] grown = new int[SKIN * SKIN];
        Arrays.fill(grown, 0, 2 * SKIN, 0x80FFFFFF);
        Source base =
                new Source(
                        new Half(full(0xFF000000), PAINTED, 1, null),
                        new Half(full(0xFF640000), PAINTED, 1, null),
                        split);
        Source stripes =
                new Source(
                        new Half(SparseLayer.of(stripe, SKIN, SKIN), PAINTED, 1, null),
                        new Half(SparseLayer.of(grown, SKIN, SKIN), PAINTED, 2, null),
                        split);

        int[] skin = baked(base, stripes);

        for (int texel = 0; texel < skin.length; texel++) {
            int row = texel / SKIN;
            int expected;
            if (split.strengthAt(texel) == 0) {
                // One pass over black on the painted row only.
                expected = row == 0 ? 0xFF808080 : 0xFF000000;
            } else {
                // Two passes over (100, 0, 0) on both rows of the grown stripe.
                expected = row <= 1 ? 0xFFD9C0C0 : 0xFF640000;
            }
            assertEquals(expected, skin[texel], "texel " + texel);
        }
    }
}
