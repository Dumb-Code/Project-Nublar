package net.dumbcode.projectnublar.api.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.IntBinaryOperator;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.PigmentTable.Bend;
import net.dumbcode.projectnublar.api.dinosaur.PigmentTable.Curve;
import net.dumbcode.projectnublar.api.dinosaur.PigmentTable.Darkest;
import net.dumbcode.projectnublar.api.dinosaur.PigmentTable.Gamut;
import net.dumbcode.projectnublar.api.dinosaur.PigmentTable.Hue;
import net.dumbcode.projectnublar.api.dinosaur.PigmentTable.Layer;
import net.dumbcode.projectnublar.api.dinosaur.PigmentTable.Lightest;
import net.dumbcode.projectnublar.api.dinosaur.PigmentTable.Lightness;
import net.dumbcode.projectnublar.api.dinosaur.PigmentTable.Limits;
import net.dumbcode.projectnublar.api.dinosaur.PigmentTable.Nearest;
import net.dumbcode.projectnublar.api.dinosaur.PigmentTable.Paint;
import net.dumbcode.projectnublar.api.dinosaur.PigmentTable.PaintTest;
import net.dumbcode.projectnublar.api.dinosaur.PigmentTable.Part;
import net.dumbcode.projectnublar.api.dinosaur.PigmentTable.Skin;
import net.minecraft.util.ARGB;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * The pigment step of a layer. The expected texels come from a script with the functions of {@code
 * tools/pigment}, not from the code under test.
 */
class PigmentTintTest {
    private static final String BASE = "base";
    private static final String EYES = "eyes";
    private static final String FRILL = "frill";
    private static final int NO_PATCH = 0;
    private static final int FULL_PATCH = 255;

    /** The painted colours of the layer {@code base}: its middle, and lighter and darker shades. */
    private static final int MIDDLE = 0xFF7A6A50;

    private static final int LIGHT = 0xFF9A8A70;
    private static final int LIGHTER = 0xFFAA9A80;
    private static final int DARK = 0xFF4A3A28;

    private static final int PUPIL = 0xFF000000;
    private static final int IRIS = 0xFFDEA430;
    private static final int LIGHT_IRIS = 0xFFF2BE57;
    private static final int HIGHLIGHT = 0xFFFFFFFF;

    /** The two paints of the layer {@code frill}. */
    private static final int ORANGE = 0xFFA03020;

    private static final int BLACK = 0xFF2B2B30;

    /** Packed colours: a picked blue, and a natural roll close to the paint of {@code base}. */
    private static final int BLUE = 0xFFAB7F7F;

    private static final int NATURAL = 0xFF1C8282;

    private static final List<PigmentCondition> PALE =
            List.of(PigmentCondition.HYPOMELANISTIC, PigmentCondition.ISABELLINE);

    private static final Map<String, Curve> CURVES =
            Map.of(
                    "albino", curve(0.18, 0.152),
                    "melanistic", curve(0.30, 0.08),
                    "leucistic", curve(0.18, 0.152));

    /** No curve, and the lightness rule. */
    private static final Skin SKIN = skin(Gamut.LIGHTNESS, Map.of(), List.of());

    /** No curve, and the chroma rule. */
    private static final Skin CHROMA_SKIN = skin(Gamut.CHROMA, Map.of(), List.of());

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    /** The same bend near white and near black. */
    private static Curve curve(double knee, double width) {
        var bend = Optional.of(new Bend(knee, width));
        return new Curve(bend, bend);
    }

    private static Skin skin(Gamut gamut, Map<String, Curve> curves, List<String> straight) {
        return new Skin(
                VariantLayer.OWN_SET,
                Gender.MALE,
                Map.of(
                        BASE,
                        new Layer(paint("base", MIDDLE), List.of()),
                        EYES,
                        eyes(IRIS),
                        FRILL,
                        new Layer(
                                paint("frill", ORANGE),
                                List.of(part("frill_black", BLACK, new Nearest())))),
                Map.of(
                        "albino",
                        Map.of(
                                "base", OkLab.of(0xF9E9E3),
                                "pupil", OkLab.of(0x55142B),
                                "eyes", OkLab.of(0xF34861),
                                "frill", OkLab.of(0xE5B7B0),
                                "frill_black", OkLab.of(0xF3F3EC)),
                        "hypomelanistic",
                        Map.of(
                                "base", OkLab.of(0xB5A890),
                                "frill", OkLab.of(0xD8A090),
                                "eyes", OkLab.of(0xCFAF68)),
                        "isabelline",
                        Map.of("base", OkLab.of(0xC8B088)),
                        "melanistic",
                        Map.of("base", OkLab.of(0x292D32)),
                        "axanthic",
                        Map.of("base", OkLab.of(0x767C82), "eyes", OkLab.of(0xA7D7EE)),
                        "xanthic",
                        Map.of("base", OkLab.of(0xD7A523)),
                        "anerythristic",
                        Map.of("base", OkLab.of(0x507842)),
                        "leucistic",
                        Map.of("base", OkLab.of(0xD5DDE2), "eyes", OkLab.of(0x714428)),
                        PigmentTable.VITILIGO,
                        Map.of("eyes", OkLab.of(0xD38A2B))),
                List.of(),
                List.of(EYES),
                new Limits(gamut, curves, straight));
    }

    private static Layer eyes(int iris) {
        return new Layer(
                paint("eyes", iris),
                List.of(
                        part("pupil", PUPIL, new Darkest(8)),
                        part("highlight", HIGHLIGHT, new Lightest(250))));
    }

    private static Paint paint(String role, int middle) {
        return new Paint(role, OkLab.of(middle));
    }

    private static Part part(String role, int middle, PaintTest test) {
        return new Part(paint(role, middle), test);
    }

    private static IntBinaryOperator tint(
            @Nullable Skin skin, String layer, double strength, PigmentCondition... shown) {
        return PigmentTint.forLayer(
                skin, layer, LayerTint.NONE, List.of(shown), false, strength, 1, 0);
    }

    /** Checks a texel against its expected colour, within one level per channel. */
    private static void assertTexel(int expected, int actual) {
        String message =
                "expected "
                        + Integer.toHexString(expected)
                        + " but was "
                        + Integer.toHexString(actual);
        assertEquals(ARGB.alpha(expected), ARGB.alpha(actual), message);
        assertEquals(ARGB.red(expected), ARGB.red(actual), 1, message);
        assertEquals(ARGB.green(expected), ARGB.green(actual), 1, message);
        assertEquals(ARGB.blue(expected), ARGB.blue(actual), 1, message);
    }

    private static int packed(int rgb) {
        return LayerTint.pack(LayerColour.of(rgb), new Palette.Median(21F, 40F), true);
    }

    @Test
    void aNonWhiteFixedDetailKeepsItsPaintedTexels() {
        IntBinaryOperator plain = PigmentTint.plain(LayerTint.NONE);

        assertEquals(IRIS, plain.applyAsInt(IRIS, NO_PATCH));
        assertEquals(0x801A2B3C, plain.applyAsInt(0x801A2B3C, FULL_PATCH));
        assertEquals(IRIS, tint(SKIN, EYES, 1).applyAsInt(IRIS, NO_PATCH));
    }

    @Test
    void aColourLayerWithNoColourKeepsItsPaintedTexels() {
        IntBinaryOperator tint = tint(SKIN, BASE, 1);

        assertEquals(MIDDLE, tint.applyAsInt(MIDDLE, NO_PATCH));
        assertEquals(LIGHT, tint.applyAsInt(LIGHT, NO_PATCH));
        assertEquals(DARK, tint.applyAsInt(DARK, NO_PATCH));
    }

    @Test
    void aDetailOfAnotherSetTakesThatSetsMiddleColourAndKeepsItsShading() {
        int own = OkLab.middleOf(new int[] {LIGHT, 0x00FF0000, MIDDLE, 0x19FF0000, DARK});
        int source = OkLab.middleOf(new int[] {0xFF2B2B30, 0xFF2B2B30, 0xFFFFFFFF});
        IntBinaryOperator moved = PigmentTint.movedTo(own, source);

        // The middle is one median per value: the b of the middle shade, not a colour of the file.
        assertTexel(0xFF7A6A51, own);
        assertEquals(0xFF2B2B30, source);
        assertTexel(0xFF2B2B30, moved.applyAsInt(MIDDLE, NO_PATCH));
        assertTexel(0xFF46474D, moved.applyAsInt(LIGHT, NO_PATCH));
        assertTexel(0x8006050C, moved.applyAsInt(0x804A3A28, NO_PATCH));
        int clearFile = OkLab.middleOf(new int[4]);
        assertEquals(LIGHT, PigmentTint.movedTo(own, clearFile).applyAsInt(LIGHT, NO_PATCH));
    }

    @Test
    void atStrengthOneTheMiddleColourIsTheLooksColour() {
        assertTexel(
                0xFFF9E9E3,
                tint(SKIN, BASE, 1, PigmentCondition.ALBINO).applyAsInt(MIDDLE, NO_PATCH));

        IntBinaryOperator coloured =
                PigmentTint.forLayer(
                        SKIN,
                        BASE,
                        packed(0x3355AA),
                        List.of(PigmentCondition.ALBINO),
                        false,
                        1,
                        1, 0);
        assertTexel(0xFFF9E9E3, coloured.applyAsInt(MIDDLE, NO_PATCH));
    }

    @Test
    void twoPaintsOfOneLayerEachMoveToTheirOwnColour() {
        IntBinaryOperator tint = tint(SKIN, FRILL, 1, PigmentCondition.ALBINO);

        assertTexel(0xFFE5B7B0, tint.applyAsInt(ORANGE, NO_PATCH));
        assertTexel(0xFFF5C7C0, tint.applyAsInt(0xFFB04030, NO_PATCH));
        assertTexel(0xFFF3F3EC, tint.applyAsInt(BLACK, NO_PATCH));
    }

    @Test
    void anEditedColourLeavesATexelInItsPaint() {
        // A near black layer colour: every drawn texel is closest to the black paint.
        int packed = LayerTint.pack(LayerColour.of(0x101010), new Palette.Median(67F, 38F), true);
        IntBinaryOperator tint =
                PigmentTint.forLayer(
                        SKIN, FRILL, packed, List.of(PigmentCondition.ALBINO), false, 1, 1, 0);

        assertTexel(0xFFE5B7B0, tint.applyAsInt(ORANGE, NO_PATCH));
        assertTexel(0xFFF3F3EC, tint.applyAsInt(BLACK, NO_PATCH));
    }

    @Test
    void aBlueAnimalWithAPaleConditionIsAPalerBlueInEveryLayer() {
        IntBinaryOperator base =
                coat(BASE, BLUE, 1, 1, PigmentCondition.HYPOMELANISTIC);
        IntBinaryOperator frill =
                coat(FRILL, BLUE, 1, 1, PigmentCondition.HYPOMELANISTIC);

        // With no condition: 50507A, 70709A, 28284A, and the frill 2120A0.
        assertTexel(0xFF8B8CB3, base.applyAsInt(MIDDLE, NO_PATCH));
        assertTexel(0xFFAEAFD5, base.applyAsInt(LIGHT, NO_PATCH));
        assertTexel(0xFF5E607F, base.applyAsInt(DARK, NO_PATCH));
        assertTexel(0xFF7688C3, frill.applyAsInt(ORANGE, NO_PATCH));
        assertTexel(
                0xFF7878A5,
                coat(BASE, BLUE, 0.6, 1, PigmentCondition.ISABELLINE)
                        .applyAsInt(MIDDLE, NO_PATCH));
        assertTexel(
                0xFF938E96,
                coat(BASE, BLUE, 1, 0.5, PigmentCondition.HYPOMELANISTIC)
                        .applyAsInt(MIDDLE, NO_PATCH));
    }

    @Test
    void aPaleConditionNeverMakesAPickedColourMoreColourful() {
        for (PigmentCondition pale : PALE) {
            for (int packed : new int[] {BLUE, 0xFF557F7F, 0xFFD5A07F}) {
                OkLab picked =
                        OkLab.of(PigmentTint.plain(packed).applyAsInt(MIDDLE, NO_PATCH));
                OkLab softened =
                        OkLab.of(coat(BASE, packed, 1, 1, pale).applyAsInt(MIDDLE, NO_PATCH));

                assertTrue(softened.chroma() <= picked.chroma() + 0.002, pale + " " + softened);
                assertTrue(softened.lightness() > picked.lightness() + 0.1);
            }
        }
    }

    @Test
    void aNaturalRollWithAPaleConditionLooksAsOnTheSheet() {
        IntBinaryOperator tint =
                coat(BASE, NATURAL, 1, 0, PigmentCondition.HYPOMELANISTIC);

        // The roll is a trace lighter than the paint; the sheet has B5A890, D7CAB3, 817363.
        assertTexel(0xFFBFB299, tint.applyAsInt(MIDDLE, NO_PATCH));
        assertTexel(0xFFDFD3BE, tint.applyAsInt(LIGHT, NO_PATCH));
        assertTexel(0xFF8A7F6E, tint.applyAsInt(DARK, NO_PATCH));
    }

    @Test
    void ownColourIsZeroForANaturalRollAndOneForBlue() {
        assertEquals(0.00918, PigmentTint.coatShift(SKIN, BASE, NATURAL), 0.0005);
        assertEquals(0.10931, PigmentTint.coatShift(SKIN, BASE, BLUE), 0.0005);
        assertEquals(0.30015, PigmentTint.coatShift(SKIN, FRILL, BLUE), 0.0005);
        assertEquals(0, PigmentTint.coatShift(SKIN, FRILL, LayerTint.NONE));
        assertEquals(0, PigmentTint.coatShift(SKIN, "belly", BLUE));

        assertEquals(0, PigmentTint.ownColour(0.00918));
        assertEquals(0, PigmentTint.ownColour(0.10));
        assertEquals(0.5, PigmentTint.ownColour(0.125), 1e-9);
        assertEquals(1, PigmentTint.ownColour(0.30015));
    }

    @Test
    void aBlueAnimalWithAlbinismGoesToTheColourOfTheSheet() {
        IntBinaryOperator tint = coat(BASE, BLUE, 1, 1, PigmentCondition.ALBINO);

        assertTexel(0xFFF9E9E3, tint.applyAsInt(MIDDLE, NO_PATCH));
        assertTexel(0xFFC6B8AD, tint.applyAsInt(DARK, NO_PATCH));
        assertTexel(
                0xFFE5B7B0,
                coat(FRILL, BLUE, 1, 1, PigmentCondition.ALBINO).applyAsInt(ORANGE, NO_PATCH));
    }

    @Test
    void aPaleConditionOnAPaintedColourGivesTheColourOfTheSheet() {
        IntBinaryOperator tint = tint(SKIN, BASE, 1, PigmentCondition.HYPOMELANISTIC);

        assertTexel(0xFFB5A890, tint.applyAsInt(MIDDLE, NO_PATCH));
        assertTexel(0xFFD7CAB3, tint.applyAsInt(LIGHT, NO_PATCH));
        assertTexel(0xFF817363, tint.applyAsInt(DARK, NO_PATCH));
    }

    @Test
    void aMovedDetailWithAPaleConditionGoesToTheColourOfTheSheet() {
        assertTexel(
                0xFFCFAF68,
                movedEye(null, PigmentCondition.HYPOMELANISTIC).applyAsInt(IRIS, NO_PATCH));
    }

    /** A layer with a rolled or picked colour. */
    private static IntBinaryOperator coat(
            String layer, int packed, double strength, double own, PigmentCondition shown) {
        return PigmentTint.forLayer(
                SKIN, layer, packed, List.of(shown), false, strength, 1, own);
    }

    @Test
    void aTexelGoesToTheFirstPartThatItFits() {
        var layer =
                new Layer(
                        paint("rest", MIDDLE),
                        List.of(
                                part("dark", PUPIL, new Darkest(40)),
                                part("light", HIGHLIGHT, new Lightest(220)),
                                part("yellow", IRIS, new Hue(62, 180)),
                                part("dim", BLACK, new Lightness(0.20, 0.35))));

        assertEquals(0, layer.paintOf(0xFF705040), "hue 47.6, lightness 0.46");
        assertEquals(1, layer.paintOf(0xFF202828));
        assertEquals(1, layer.paintOf(0xFF28281A), "yellow and dim fit too");
        assertEquals(0, layer.paintOf(0xFF2848A0), "blue is above 40; lightness 0.43");
        assertEquals(2, layer.paintOf(0xFFE8E4DC));
        assertEquals(3, layer.paintOf(0xFFE8E4C0), "hue 102; blue is below 220");
        assertEquals(3, layer.paintOf(0xFFC09040), "hue 77.6");
        assertEquals(4, layer.paintOf(0xFF402020), "hue 20.6, lightness 0.29");
    }

    @Test
    void aTexelGoesToTheNearestPaint() {
        var layer =
                new Layer(
                        paint("orange", ORANGE),
                        List.of(
                                part("black", BLACK, new Nearest()),
                                part("pale", 0xFFE8E4C0, new Nearest())));

        assertEquals(0, layer.paintOf(0xFFB04030));
        assertEquals(1, layer.paintOf(0xFF3B3B40));
        assertEquals(2, layer.paintOf(0xFFC8C4A0));
    }

    @Test
    void aCurveKeepsTheShadingOfAPaleBelly() {
        IntBinaryOperator curved =
                tint(skin(Gamut.CHROMA, CURVES, List.of()), BASE, 1, PigmentCondition.ALBINO);
        IntBinaryOperator hard = tint(CHROMA_SKIN, BASE, 1, PigmentCondition.ALBINO);

        assertEquals(HIGHLIGHT, hard.applyAsInt(LIGHT, NO_PATCH));
        assertEquals(HIGHLIGHT, hard.applyAsInt(LIGHTER, NO_PATCH));
        assertTexel(0xFFEFE0DA, curved.applyAsInt(MIDDLE, NO_PATCH));
        assertTexel(0xFFF9EAE5, curved.applyAsInt(LIGHT, NO_PATCH));
        assertTexel(0xFFFBECE8, curved.applyAsInt(LIGHTER, NO_PATCH));
        assertTexel(0xFFC2B0B1, curved.applyAsInt(DARK, NO_PATCH));
    }

    @Test
    void aCurveNearBlackActsByTheStrengthOfTheLook() {
        Skin curved = skin(Gamut.CHROMA, CURVES, List.of());

        assertTexel(
                0xFF1A1C25,
                tint(curved, BASE, 1, PigmentCondition.MELANISTIC).applyAsInt(DARK, NO_PATCH));
        assertTexel(
                0xFFF3E3D5,
                tint(curved, BASE, 0.6, PigmentCondition.ALBINO).applyAsInt(LIGHTER, NO_PATCH));
    }

    @Test
    void aStraightRoleIsNotBent() {
        IntBinaryOperator straight =
                tint(skin(Gamut.CHROMA, CURVES, List.of("base")), BASE, 1, PigmentCondition.ALBINO);

        assertTexel(0xFFF9E9E3, straight.applyAsInt(MIDDLE, NO_PATCH));
        assertEquals(HIGHLIGHT, straight.applyAsInt(LIGHT, NO_PATCH));
    }

    @Test
    void atStrengthSixTenthsItIsSixTenthsOfTheWay() {
        IntBinaryOperator tint = tint(SKIN, BASE, 0.6, PigmentCondition.ALBINO);

        assertTexel(0xFFC4B4A6, tint.applyAsInt(MIDDLE, NO_PATCH));
        assertTexel(0xFFE7D7C9, tint.applyAsInt(LIGHT, NO_PATCH));
    }

    @Test
    void everyTexelKeepsItsDifferenceFromTheMiddleColour() {
        IntBinaryOperator tint = tint(SKIN, BASE, 1, PigmentCondition.MELANISTIC);

        OkLab middle = OkLab.of(tint.applyAsInt(MIDDLE, NO_PATCH));
        OkLab light = OkLab.of(tint.applyAsInt(LIGHT, NO_PATCH));
        assertTexel(0xFF292D32, tint.applyAsInt(MIDDLE, NO_PATCH));
        assertTexel(0xFF44494F, tint.applyAsInt(LIGHT, NO_PATCH));
        assertTexel(0xFF05060D, tint.applyAsInt(DARK, NO_PATCH));
        // The painted light shade is 0.1083 lighter than the middle.
        assertEquals(0.1083, light.lightness() - middle.lightness(), 0.004);
        assertEquals(-0.0004, light.a() - middle.a(), 0.004);
        assertEquals(-0.0015, light.b() - middle.b(), 0.004);
    }

    @Test
    void theLightnessRuleKeepsAAndBAndTheChromaRuleKeepsLightnessAndHue() {
        // The moved light shade is (1.0534, 0.0140, 0.0114): past white.
        int byLightness = tint(SKIN, BASE, 1, PigmentCondition.ALBINO).applyAsInt(LIGHT, NO_PATCH);
        assertTexel(0xFFFFF0EB, byLightness);
        assertEquals(0.0140, OkLab.of(byLightness).a(), 0.002);
        assertEquals(0.0114, OkLab.of(byLightness).b(), 0.002);

        // A red that is too strong for its lightness; its hue is 30 degrees.
        OkLab strong = new OkLab(0.7, 0.26, 0.15);
        OkLab byChroma = OkLab.of(strong.fittedChroma().toArgb(FULL_PATCH));
        assertEquals(0.7, byChroma.lightness(), 0.003);
        assertEquals(29.98, byChroma.hueDegrees(), 0.7);
        OkLab kept = OkLab.of(new OkLab(0.7, 0.2, 0.03).fittedLightness().toArgb(FULL_PATCH));
        assertEquals(0.2, kept.a(), 0.003);
        assertEquals(0.03, kept.b(), 0.003);
    }

    @Test
    void axanthicOnAlbinoNeverGivesANegativeB() {
        IntBinaryOperator tint =
                tint(SKIN, BASE, 1, PigmentCondition.ALBINO, PigmentCondition.AXANTHIC);

        for (int texel : new int[] {MIDDLE, LIGHT, DARK}) {
            assertEquals(0, OkLab.of(tint.applyAsInt(texel, NO_PATCH)).b(), 0.002);
        }
        assertTexel(0xFFF6E9EC, tint.applyAsInt(MIDDLE, NO_PATCH));
        assertTexel(0xFFC1B0B5, tint.applyAsInt(DARK, NO_PATCH));
    }

    @Test
    void anerythristicStopsAtNeutral() {
        IntBinaryOperator tint =
                tint(SKIN, BASE, 1, PigmentCondition.ALBINO, PigmentCondition.ANERYTHRISTIC);

        for (int texel : new int[] {MIDDLE, LIGHT, DARK}) {
            assertEquals(0, OkLab.of(tint.applyAsInt(texel, NO_PATCH)).a(), 0.002);
        }
        assertTexel(0xFFF0EDE3, tint.applyAsInt(MIDDLE, NO_PATCH));
        assertTexel(0xFFB6B5B2, tint.applyAsInt(DARK, NO_PATCH));
    }

    @Test
    void theDarkGeneActsFirst() {
        IntBinaryOperator tint =
                tint(SKIN, BASE, 1, PigmentCondition.AXANTHIC, PigmentCondition.MELANISTIC);

        assertTexel(0xFF2B2D2D, tint.applyAsInt(MIDDLE, NO_PATCH));
        assertTexel(0xFF474949, tint.applyAsInt(LIGHT, NO_PATCH));
    }

    @Test
    void aLaterConditionKeepsTheLightnessOfTheFirst() {
        IntBinaryOperator tint =
                tint(SKIN, BASE, 1, PigmentCondition.MELANISTIC, PigmentCondition.XANTHIC);

        // The xanthic colour itself is far lighter, D7A523.
        assertTexel(0xFF392B00, tint.applyAsInt(MIDDLE, NO_PATCH));
        assertTexel(0xFF5A4600, tint.applyAsInt(LIGHT, NO_PATCH));
        assertTexel(0xFF0A0600, tint.applyAsInt(DARK, NO_PATCH));
    }

    @Test
    void leucisticAsALaterConditionGivesItsOwnWhite() {
        // The stack is the leucistic look itself, near white too.
        for (var first : List.of(PigmentCondition.ALBINO, PigmentCondition.MELANISTIC)) {
            IntBinaryOperator tint = tint(SKIN, BASE, 1, first, PigmentCondition.LEUCISTIC);
            assertTexel(0xFFD5DDE2, tint.applyAsInt(MIDDLE, NO_PATCH));
            assertTexel(0xFFF0F9FF, tint.applyAsInt(LIGHT, NO_PATCH));
            assertTexel(0xFFA0A5B0, tint.applyAsInt(DARK, NO_PATCH));
        }

        IntBinaryOperator weak =
                tint(SKIN, BASE, 0.6, PigmentCondition.MELANISTIC, PigmentCondition.LEUCISTIC);
        assertTexel(0xFF999C9C, weak.applyAsInt(MIDDLE, NO_PATCH));
        assertTexel(0xFF68686E, weak.applyAsInt(DARK, NO_PATCH));
        IntBinaryOperator third =
                tint(
                        SKIN,
                        BASE,
                        0.6,
                        PigmentCondition.MELANISTIC,
                        PigmentCondition.AXANTHIC,
                        PigmentCondition.LEUCISTIC);
        assertTexel(0xFF999C9E, third.applyAsInt(MIDDLE, NO_PATCH));
        assertTexel(0xFFBABEC1, third.applyAsInt(LIGHT, NO_PATCH));
    }

    @Test
    void leucisticAsALaterConditionBendsWithItsOwnCurve() {
        IntBinaryOperator tint =
                tint(
                        skin(Gamut.CHROMA, CURVES, List.of()),
                        BASE,
                        1,
                        PigmentCondition.MELANISTIC,
                        PigmentCondition.LEUCISTIC);

        assertTexel(0xFFD3DBE0, tint.applyAsInt(MIDDLE, NO_PATCH));
        assertTexel(0xFFE3EBF1, tint.applyAsInt(LIGHT, NO_PATCH));
        assertTexel(0xFFC0C6D1, tint.applyAsInt(DARK, NO_PATCH));
    }

    @Test
    void aSecondConditionWithNoCoatColourLeavesTheCoatOfTheFirst() {
        IntBinaryOperator tint =
                tint(SKIN, BASE, 1, PigmentCondition.ALBINO, PigmentCondition.PIEBALD);

        assertTexel(0xFFF9E9E3, tint.applyAsInt(MIDDLE, NO_PATCH));
        assertTexel(0xFFFFF0EB, tint.applyAsInt(LIGHT, NO_PATCH));
    }

    @Test
    void anEyeTakesOnlyTheFirstCondition() {
        IntBinaryOperator both =
                tint(SKIN, EYES, 1, PigmentCondition.ALBINO, PigmentCondition.AXANTHIC);
        IntBinaryOperator white =
                tint(SKIN, EYES, 1, PigmentCondition.ALBINO, PigmentCondition.LEUCISTIC);
        IntBinaryOperator second =
                tint(SKIN, EYES, 1, PigmentCondition.MELANISTIC, PigmentCondition.AXANTHIC);

        assertTexel(0xFFF34861, both.applyAsInt(IRIS, NO_PATCH));
        assertTexel(0xFFF34861, white.applyAsInt(IRIS, NO_PATCH));
        assertTexel(0xFF55142B, both.applyAsInt(PUPIL, NO_PATCH));
        assertEquals(HIGHLIGHT, both.applyAsInt(HIGHLIGHT, NO_PATCH));
        assertTexel(0xFFA7D7EE, second.applyAsInt(IRIS, NO_PATCH));
    }

    @Test
    void anAnimalWithVitiligoTakesOnlyItsIrisColour() {
        IntBinaryOperator tint =
                PigmentTint.forLayer(SKIN, EYES, LayerTint.NONE, List.of(), true, 1, 1, 0);

        assertTexel(0xFFD38A2B, tint.applyAsInt(IRIS, NO_PATCH));
        assertEquals(PUPIL, tint.applyAsInt(PUPIL, NO_PATCH));
        assertEquals(HIGHLIGHT, tint.applyAsInt(HIGHLIGHT, NO_PATCH));
    }

    @Test
    void aPatchOfHalfStrengthIsHalfWayToThePatchWhite() {
        IntBinaryOperator tint = tint(SKIN, BASE, 1, PigmentCondition.PIEBALD);

        assertEquals(MIDDLE, tint.applyAsInt(MIDDLE, NO_PATCH));
        assertTexel(0xFFAAA193, tint.applyAsInt(MIDDLE, 128));
        assertTexel(0xFF776D63, tint.applyAsInt(DARK, 128));
        assertTexel(0xFFDCDBD9, tint.applyAsInt(MIDDLE, FULL_PATCH));
        // The white is the one of full strength, whatever the strength of the animal.
        assertTexel(
                0xFFDCDBD9,
                tint(SKIN, BASE, 0.6, PigmentCondition.PIEBALD).applyAsInt(MIDDLE, FULL_PATCH));
    }

    @Test
    void thePatchWhiteIsNeverBlue() {
        IntBinaryOperator patch = tint(SKIN, BASE, 1, PigmentCondition.PIEBALD);

        for (int texel : new int[] {MIDDLE, LIGHT, LIGHTER, DARK}) {
            int white = patch.applyAsInt(texel, FULL_PATCH);
            assertTrue(ARGB.red(white) >= ARGB.blue(white), Integer.toHexString(white));
        }
        // The leucistic look itself keeps its approved, slightly blue white.
        assertTexel(
                0xFFD5DDE2,
                tint(SKIN, BASE, 1, PigmentCondition.LEUCISTIC).applyAsInt(MIDDLE, NO_PATCH));
    }

    @Test
    void aLayerInNoPatchIgnoresThePatch() {
        IntBinaryOperator tint = tint(SKIN, EYES, 1, PigmentCondition.PIEBALD);

        assertEquals(IRIS, tint.applyAsInt(IRIS, FULL_PATCH));
        assertEquals(PUPIL, tint.applyAsInt(PUPIL, FULL_PATCH));
    }

    @Test
    void aMovedEyeOfAnAlbinoKeepsItsPupilAndHighlight() {
        IntBinaryOperator albino = movedEye(namedSet(eyes(0xFF8FB040)), PigmentCondition.ALBINO);

        assertTexel(0xFF55142B, albino.applyAsInt(PUPIL, NO_PATCH));
        assertEquals(HIGHLIGHT, albino.applyAsInt(HIGHLIGHT, NO_PATCH));
        assertTexel(0xFFE05070, albino.applyAsInt(IRIS, NO_PATCH));
        assertTexel(0xFFF76C8B, albino.applyAsInt(LIGHT_IRIS, NO_PATCH));
    }

    @Test
    void aMovedEyeOfANormalAnimalKeepsItsPupilAndHighlight() {
        IntBinaryOperator normal = movedEye(namedSet(eyes(0xFF8FB040)));

        assertEquals(PUPIL, normal.applyAsInt(PUPIL, NO_PATCH));
        assertEquals(HIGHLIGHT, normal.applyAsInt(HIGHLIGHT, NO_PATCH));
        assertTexel(0xFF8FB040, normal.applyAsInt(IRIS, NO_PATCH));
        assertTexel(0xFF9FCA61, normal.applyAsInt(LIGHT_IRIS, NO_PATCH));
    }

    @Test
    void aMovedDetailWithNoTableMovesAsAWhole() {
        IntBinaryOperator moved =
                PigmentTint.forMovedDetail(
                        null,
                        null,
                        EYES,
                        IRIS,
                        0xFF8FB040,
                        List.of(PigmentCondition.ALBINO),
                        false,
                        1);

        assertTexel(0xFF8FB040, moved.applyAsInt(IRIS, NO_PATCH));
        assertTexel(0xFF009A96, moved.applyAsInt(PUPIL, NO_PATCH));
    }

    @Test
    void aMovedPaintThatTheOtherSetLacksKeepsTheLookOfItsOwnSet() {
        // The entry of the other set has an iris only.
        Skin irisOnly = namedSet(new Layer(paint("eyes", 0xFF8FB040), List.of()));
        IntBinaryOperator normal = movedEye(irisOnly);
        IntBinaryOperator albino = movedEye(irisOnly, PigmentCondition.ALBINO);

        assertEquals(PUPIL, normal.applyAsInt(PUPIL, NO_PATCH));
        assertEquals(HIGHLIGHT, normal.applyAsInt(HIGHLIGHT, NO_PATCH));
        assertTexel(0xFF8FB040, normal.applyAsInt(IRIS, NO_PATCH));
        assertTexel(0xFF55142B, albino.applyAsInt(PUPIL, NO_PATCH));
        assertEquals(HIGHLIGHT, albino.applyAsInt(HIGHLIGHT, NO_PATCH));
        assertTexel(0xFFE05070, albino.applyAsInt(IRIS, NO_PATCH));
    }

    @Test
    void aMovedFileWithNoEntryInTheOtherSetStillEndsAtTheLookOfItsOwnSet() {
        Skin noEyes =
                new Skin(
                        "other",
                        Gender.MALE,
                        Map.of(),
                        Map.of(),
                        List.of(),
                        List.of(),
                        new Limits(Gamut.LIGHTNESS, Map.of(), List.of()));
        for (IntBinaryOperator albino :
                List.of(
                        movedEye(null, PigmentCondition.ALBINO),
                        movedEye(noEyes, PigmentCondition.ALBINO))) {
            assertTexel(0xFFF34861, albino.applyAsInt(IRIS, NO_PATCH));
            assertTexel(0xFF55142B, albino.applyAsInt(PUPIL, NO_PATCH));
        }

        assertTexel(
                0xFF714428, movedEye(null, PigmentCondition.LEUCISTIC).applyAsInt(IRIS, NO_PATCH));
        assertTexel(0xFF8FB040, movedEye(null).applyAsInt(IRIS, NO_PATCH));
        assertTexel(0xFF009A96, movedEye(null).applyAsInt(PUPIL, NO_PATCH));
    }

    /** Another set, with these eyes. */
    private static Skin namedSet(Layer eyes) {
        return new Skin(
                "other",
                Gender.MALE,
                Map.of(EYES, eyes),
                Map.of("albino", Map.of("pupil", OkLab.of(0x55142B), "eyes", OkLab.of(0xE05070))),
                List.of(),
                List.of(EYES),
                new Limits(Gamut.LIGHTNESS, Map.of(), List.of()));
    }

    /** The eyes of {@link #SKIN} in the green of another set. */
    private static IntBinaryOperator movedEye(@Nullable Skin named, PigmentCondition... shown) {
        return PigmentTint.forMovedDetail(
                SKIN, named, EYES, IRIS, 0xFF8FB040, List.of(shown), false, 1);
    }

    @Test
    void theMaleStrengthOfSixtyFivePercentKeepsTheLightness() {
        IntBinaryOperator male =
                PigmentTint.forLayer(SKIN, BASE, LayerTint.NONE, List.of(), false, 1, 0.65, 0);

        int texel = male.applyAsInt(0xFFA03020, NO_PATCH);
        assertTexel(0xFF8B4539, texel);
        assertEquals(0.4767, OkLab.of(texel).lightness(), 0.002);
        assertTexel(0xFF756B5A, male.applyAsInt(MIDDLE, NO_PATCH));
    }

    @Test
    void aLayerWithNoEntryIsNotChanged() {
        assertEquals(
                MIDDLE,
                tint(SKIN, "belly", 1, PigmentCondition.ALBINO).applyAsInt(MIDDLE, FULL_PATCH));
        assertEquals(
                MIDDLE,
                tint(null, BASE, 1, PigmentCondition.ALBINO).applyAsInt(MIDDLE, FULL_PATCH));
    }

    @Test
    void theChromaFactorWorksWithNoTable() {
        IntBinaryOperator male =
                PigmentTint.forLayer(null, BASE, LayerTint.NONE, List.of(), false, 1, 0.65, 0);

        assertTexel(0xFF486F93, male.applyAsInt(0xFF2E6FA8, NO_PATCH));
        assertTexel(0x40486F93, male.applyAsInt(0x402E6FA8, NO_PATCH));
    }

    @Test
    void aSavedColourIsNotChangedByTheStep() {
        var layer = new VariantLayer(VariantLayer.OWN_SET, BASE);
        DinoData genome = new DinoData().withLayerColours(Map.of(layer, LayerColour.of(0x3355AA)));
        int packed = packed(genome.layerColours().get(layer).rgb());
        IntBinaryOperator tint =
                PigmentTint.forLayer(
                        SKIN, BASE, packed, List.of(PigmentCondition.ALBINO), false, 1, 1, 0);

        assertNotEquals(LayerTint.apply(MIDDLE, packed), tint.applyAsInt(MIDDLE, NO_PATCH));
        assertEquals(Map.of(layer, LayerColour.of(0x3355AA)), genome.layerColours());
    }
}
