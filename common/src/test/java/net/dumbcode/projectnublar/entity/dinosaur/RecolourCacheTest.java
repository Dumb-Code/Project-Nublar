package net.dumbcode.projectnublar.entity.dinosaur;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.List;
import java.util.Map;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.Gender;
import net.dumbcode.projectnublar.api.dinosaur.LayerColour;
import net.dumbcode.projectnublar.api.dinosaur.LayerTint;
import net.dumbcode.projectnublar.api.dinosaur.Palette;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesProjection;
import net.dumbcode.projectnublar.api.dinosaur.VariantLayer;
import net.dumbcode.projectnublar.client.renderer.layer.DinoLayer;
import net.dumbcode.projectnublar.client.renderer.layer.LayerVertexColours;
import net.dumbcode.projectnublar.client.renderer.layer.RecolourMask;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * Each layer of an animal gets its packed recolour once per change (F1.5 Task 8c, D587): only a
 * coloured, tinted layer gets one; it shifts from the median of the animal's sex, or takes the hue
 * only when the client has no median; each coloured layer carries its vertex colours, boxed once,
 * with its tint strength and opacity, and the base is always solid (D920); and a frame with no
 * change gets the same object.
 */
class RecolourCacheTest {
    private static final int BROWN = 0x462C20;
    private static final int GREEN = 0x3A5F2B;
    private static final int PAINTED_BASE = 0x6D553C;
    private static final Palette.Median FEMALE_BASE = new Palette.Median(29.9F, 37.8F);
    private static final List<DinoLayer> LAYERS =
            List.of(new DinoLayer("base", 0), new DinoLayer("belly", 2), new DinoLayer("eyes", -1));

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    private static DinoData coloured(Map<VariantLayer, LayerColour> colours) {
        return new DinoData().withLayerColours(colours);
    }

    private static SpeciesProjection projection() {
        return new SpeciesProjection(
                Identifier.fromNamespaceAndPath("projectnublar", "raptor"),
                2.1F,
                "cretaceous",
                List.of(
                        new SpeciesProjection.LayerMedian(
                                VariantLayer.ownSet("base"),
                                Gender.FEMALE,
                                FEMALE_BASE,
                                PAINTED_BASE)));
    }

    @Test
    void onlyAColouredTintedLayerGetsARecolourShiftedFromItsMedian() {
        DinoData data =
                coloured(
                        Map.of(
                                VariantLayer.ownSet("base"), LayerColour.of(BROWN),
                                VariantLayer.ownSet("eyes"), LayerColour.of(GREEN)));

        LayerVertexColours colours = new RecolourCache().colours(data, projection(), LAYERS);

        int base = LayerTint.pack(LayerColour.of(BROWN), FEMALE_BASE, true);
        assertArrayEquals(
                new int[] {base, base, LayerTint.NONE, LayerTint.NONE},
                packed(colours),
                "base pass, base layer, belly with no colour, fixed eyes");
    }

    /**
     * Each coloured index carries its vertex colour for the recolour shader and for a shader pack,
     * boxed once; an index with no colour carries none.
     */
    @Test
    void eachColouredIndexCarriesItsBoxedShaderAndPackColour() {
        DinoData data = coloured(Map.of(VariantLayer.ownSet("base"), LayerColour.of(BROWN)));

        LayerVertexColours colours = new RecolourCache().colours(data, projection(), LAYERS);

        assertEquals(colours.packed(0), colours.shaderColour(0));
        assertEquals(RecolourMask.tint(ARGB.opaque(BROWN)), colours.packColour(0));
        assertSame(colours.shaderColour(0), colours.shaderColour(0));
        assertNull(colours.shaderColour(2));
        assertNull(colours.packColour(3));
    }

    @Test
    void aLayerWithNoMedianOnTheClientTakesTheHueOnly() {
        DinoData data = coloured(Map.of(VariantLayer.ownSet("belly"), LayerColour.of(GREEN)));

        int hueOnly = LayerTint.pack(LayerColour.of(GREEN), null, false);
        assertEquals(hueOnly, new RecolourCache().colours(data, projection(), LAYERS).packed(2));
        assertEquals(hueOnly, new RecolourCache().colours(data, null, LAYERS).packed(2));
    }

    /** The sliders of a layer reach its vertex colours: here 60 % tint and 40 % opacity. */
    @Test
    void aLayerPacksItsTintAndOpacity() {
        LayerColour belly = new LayerColour(GREEN, 100, 40, 60);
        DinoData data = coloured(Map.of(VariantLayer.ownSet("belly"), belly));

        LayerVertexColours colours = new RecolourCache().colours(data, projection(), LAYERS);

        assertEquals(0x96, ARGB.alpha(colours.packed(2)), "9 of 15 tint, 6 of 15 opacity");
        assertEquals(LayerTint.pack(belly, null, false), colours.shaderColour(2));
        assertEquals(RecolourMask.tint(belly.argb()), colours.packColour(2));
        assertEquals(102, ARGB.alpha(colours.packColour(2)));
    }

    /**
     * A shader pack draws a grey mask, which has lost the painted colour: at 0 % tint strength the
     * layer turned white. It goes back to its painted colour, and at 100 % it has its own.
     */
    @Test
    void aShaderPackDrawsThePaintedColourAtNoTintStrength() {
        SpeciesProjection projection = projection();

        assertEquals(RecolourMask.tint(ARGB.opaque(PAINTED_BASE)), basePackColour(0, projection));
        assertEquals(RecolourMask.tint(ARGB.opaque(GREEN)), basePackColour(100, projection));
        assertEquals(0xFFFFFFFF, basePackColour(0, null), "no painted colour before the sync");
    }

    private static int basePackColour(int tintStrength, SpeciesProjection projection) {
        LayerColour colour = new LayerColour(GREEN, 100, 100, tintStrength);
        DinoData data = coloured(Map.of(VariantLayer.ownSet("base"), colour));
        LayerVertexColours colours = new RecolourCache().colours(data, projection, LAYERS);
        assertEquals(colours.packColour(0), colours.packColour(1), "base pass and base layer");
        return colours.packColour(0);
    }

    /** Nothing is under the base, so its opacity never draws, in the base pass and as a layer. */
    @Test
    void theBasePassIsAlwaysSolid() {
        LayerColour clear = new LayerColour(BROWN, 100, 0, 60);
        DinoData data = coloured(Map.of(VariantLayer.ownSet("base"), clear));

        LayerVertexColours colours = new RecolourCache().colours(data, projection(), LAYERS);

        for (int index = 0; index <= 1; index++) {
            assertEquals(0x9F, ARGB.alpha(colours.packed(index)), "its tint strength stays");
            assertEquals(255, ARGB.alpha(colours.packColour(index)));
            assertEquals(2, colours.passes(index, false));
            assertEquals(2, colours.passes(index, true));
        }
    }

    /**
     * The renderer submits a solid layer two times and a see-through one once, so a layer covers
     * what its opacity says. The shader has 16 steps and a shader pack 256, so 98 % is solid only
     * in the shader.
     */
    @Test
    void aSeeThroughLayerIsNotSolid() {
        assertArrayEquals(new int[] {2, 2}, bellyPasses(100));
        assertArrayEquals(new int[] {2, 1}, bellyPasses(98));
        assertArrayEquals(new int[] {1, 1}, bellyPasses(50));
        assertArrayEquals(new int[] {1, 1}, bellyPasses(0));
    }

    /** The submissions of the belly with the recolour shader and with a shader pack. */
    private static int[] bellyPasses(int opacityPercent) {
        LayerColour belly = new LayerColour(GREEN, 100, opacityPercent, 100);
        DinoData data = coloured(Map.of(VariantLayer.ownSet("belly"), belly));
        LayerVertexColours colours = new RecolourCache().colours(data, projection(), LAYERS);
        return new int[] {colours.passes(2, false), colours.passes(2, true)};
    }

    @Test
    void anUneditedAnimalGetsNoRecolour() {
        LayerVertexColours colours =
                new RecolourCache().colours(new DinoData(), projection(), LAYERS);

        for (int recolour : packed(colours)) {
            assertEquals(LayerTint.NONE, recolour);
        }
    }

    @Test
    void theColoursAreMadeAgainOnlyWhenTheGenomeChanges() {
        RecolourCache cache = new RecolourCache();
        DinoData data = coloured(Map.of(VariantLayer.ownSet("base"), LayerColour.of(BROWN)));
        SpeciesProjection projection = projection();

        LayerVertexColours first = cache.colours(data, projection, LAYERS);
        LayerVertexColours again = cache.colours(data, projection, LAYERS);
        LayerVertexColours changed =
                cache.colours(
                        coloured(Map.of(VariantLayer.ownSet("base"), LayerColour.of(GREEN))),
                        projection,
                        LAYERS);

        assertSame(first, again);
        assertNotSame(first, changed);
        assertEquals(LayerTint.pack(LayerColour.of(GREEN), FEMALE_BASE, true), changed.packed(0));
    }

    /** The legacy Edit page changes the Sequencer's genome in place; its preview must follow. */
    @Test
    void aGenomeColouredAgainInPlaceGetsItsNewRecolour() {
        RecolourCache cache = new RecolourCache();
        DinoData data = coloured(Map.of(VariantLayer.ownSet("base"), LayerColour.of(BROWN)));
        SpeciesProjection projection = projection();
        cache.colours(data, projection, LAYERS);

        data.setLayerColours(Map.of(VariantLayer.ownSet("base"), LayerColour.of(GREEN)));

        assertEquals(
                LayerTint.pack(LayerColour.of(GREEN), FEMALE_BASE, true),
                cache.colours(data, projection, LAYERS).packed(0));
    }

    private static int[] packed(LayerVertexColours colours) {
        int[] packed = new int[colours.size()];
        for (int i = 0; i < packed.length; i++) {
            packed[i] = colours.packed(i);
        }
        return packed;
    }
}
