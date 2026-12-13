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
import net.dumbcode.projectnublar.api.dinosaur.Palette;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesProjection;
import net.dumbcode.projectnublar.api.dinosaur.VariantLayer;
import net.dumbcode.projectnublar.client.renderer.layer.DinoLayer;
import net.dumbcode.projectnublar.client.renderer.layer.LayerRecolour;
import net.dumbcode.projectnublar.client.renderer.layer.LayerVertexColours;
import net.dumbcode.projectnublar.client.renderer.layer.RecolourMask;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * Each layer of an animal gets its packed recolour once per change (F1.5 Task 8c, D587): only a
 * coloured, tinted layer gets one; it shifts from the median of the animal's sex, or takes the hue
 * only when the client has no median; each coloured layer carries its vertex colours, boxed once;
 * and a frame with no change gets the same object.
 */
class RecolourCacheTest {
    private static final int BROWN = 0x462C20;
    private static final int GREEN = 0x3A5F2B;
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
                                VariantLayer.ownSet("base"), Gender.FEMALE, FEMALE_BASE)));
    }

    @Test
    void onlyAColouredTintedLayerGetsARecolourShiftedFromItsMedian() {
        DinoData data =
                coloured(
                        Map.of(
                                VariantLayer.ownSet("base"), LayerColour.of(BROWN),
                                VariantLayer.ownSet("eyes"), LayerColour.of(GREEN)));

        LayerVertexColours colours = new RecolourCache().colours(data, projection(), LAYERS);

        int base = LayerRecolour.pack(BROWN, FEMALE_BASE.saturation(), FEMALE_BASE.lightness());
        assertArrayEquals(
                new int[] {base, base, LayerRecolour.NONE, LayerRecolour.NONE},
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
        assertEquals(RecolourMask.tint(BROWN), colours.packColour(0));
        assertSame(colours.shaderColour(0), colours.shaderColour(0));
        assertNull(colours.shaderColour(2));
        assertNull(colours.packColour(3));
    }

    @Test
    void aLayerWithNoMedianOnTheClientTakesTheHueOnly() {
        DinoData data = coloured(Map.of(VariantLayer.ownSet("belly"), LayerColour.of(GREEN)));

        assertEquals(
                LayerRecolour.packHue(GREEN),
                new RecolourCache().colours(data, projection(), LAYERS).packed(2));
        assertEquals(
                LayerRecolour.packHue(GREEN),
                new RecolourCache().colours(data, null, LAYERS).packed(2));
    }

    @Test
    void anUneditedAnimalGetsNoRecolour() {
        LayerVertexColours colours =
                new RecolourCache().colours(new DinoData(), projection(), LAYERS);

        for (int recolour : packed(colours)) {
            assertEquals(LayerRecolour.NONE, recolour);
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
        assertEquals(
                LayerRecolour.pack(GREEN, FEMALE_BASE.saturation(), FEMALE_BASE.lightness()),
                changed.packed(0));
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
                LayerRecolour.pack(GREEN, FEMALE_BASE.saturation(), FEMALE_BASE.lightness()),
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
