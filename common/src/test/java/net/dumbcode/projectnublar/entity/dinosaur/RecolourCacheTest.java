package net.dumbcode.projectnublar.entity.dinosaur;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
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
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * Each layer of an animal gets its packed recolour once per change (F1.5 Task 8c, D587): only a
 * coloured, tinted layer gets one; it shifts from the median of the animal's sex, or takes the hue
 * only when the client has no median; and a frame with no change gets the same array.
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

        int[] recolours = new RecolourCache().recolours(data, projection(), LAYERS);

        int base = LayerRecolour.pack(BROWN, FEMALE_BASE.saturation(), FEMALE_BASE.lightness());
        assertArrayEquals(
                new int[] {base, base, LayerRecolour.NONE, LayerRecolour.NONE},
                recolours,
                "base pass, base layer, belly with no colour, fixed eyes");
    }

    @Test
    void aLayerWithNoMedianOnTheClientTakesTheHueOnly() {
        DinoData data = coloured(Map.of(VariantLayer.ownSet("belly"), LayerColour.of(GREEN)));

        assertEquals(
                LayerRecolour.packHue(GREEN),
                new RecolourCache().recolours(data, projection(), LAYERS)[2]);
        assertEquals(
                LayerRecolour.packHue(GREEN), new RecolourCache().recolours(data, null, LAYERS)[2]);
    }

    @Test
    void anUneditedAnimalGetsNoRecolour() {
        int[] recolours = new RecolourCache().recolours(new DinoData(), projection(), LAYERS);

        for (int recolour : recolours) {
            assertEquals(LayerRecolour.NONE, recolour);
        }
    }

    @Test
    void theArrayIsMadeAgainOnlyWhenTheGenomeChanges() {
        RecolourCache cache = new RecolourCache();
        DinoData data = coloured(Map.of(VariantLayer.ownSet("base"), LayerColour.of(BROWN)));
        SpeciesProjection projection = projection();

        int[] first = cache.recolours(data, projection, LAYERS);
        int[] again = cache.recolours(data, projection, LAYERS);
        int[] changed =
                cache.recolours(
                        coloured(Map.of(VariantLayer.ownSet("base"), LayerColour.of(GREEN))),
                        projection,
                        LAYERS);

        assertSame(first, again);
        assertNotSame(first, changed);
        assertEquals(
                LayerRecolour.pack(GREEN, FEMALE_BASE.saturation(), FEMALE_BASE.lightness()),
                changed[0]);
    }

    /** The legacy Edit page changes the Sequencer's genome in place; its preview must follow. */
    @Test
    void aGenomeColouredAgainInPlaceGetsItsNewRecolour() {
        RecolourCache cache = new RecolourCache();
        DinoData data = coloured(Map.of(VariantLayer.ownSet("base"), LayerColour.of(BROWN)));
        SpeciesProjection projection = projection();
        cache.recolours(data, projection, LAYERS);

        data.setLayerColours(Map.of(VariantLayer.ownSet("base"), LayerColour.of(GREEN)));

        assertEquals(
                LayerRecolour.pack(GREEN, FEMALE_BASE.saturation(), FEMALE_BASE.lightness()),
                cache.recolours(data, projection, LAYERS)[0]);
    }
}
