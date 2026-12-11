package net.dumbcode.projectnublar.entity.dinosaur;

import java.util.List;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.Gender;
import net.dumbcode.projectnublar.api.dinosaur.LayerColour;
import net.dumbcode.projectnublar.api.dinosaur.Palette;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesProjection;
import net.dumbcode.projectnublar.client.renderer.layer.DinoLayer;
import net.dumbcode.projectnublar.client.renderer.layer.LayerRecolour;
import org.jetbrains.annotations.Nullable;

/**
 * The packed recolour ({@link LayerRecolour}) of each layer of one animal (F1.5 Task 8c, D587),
 * made again only when its genome, its species projection or its layer list is another object. The
 * renderer reads it every frame, so a frame with no change allocates nothing.
 *
 * <p>A layer gets a recolour only when the player or the hatch coloured it ({@link
 * DinoData#colourOf}); a fixed layer (basic layer -1) and a layer with no colour get {@link
 * LayerRecolour#NONE} and draw as before. The shift is the colour's saturation and lightness minus
 * the median of the layer's texture for the animal's sex, which the server sends in the species
 * projection. A layer whose median the client does not have takes the hue only.
 *
 * <p>Client render thread only; not thread-safe.
 */
final class RecolourCache {
    /** The name of the base pass's colour, as {@link Dinosaur#layerColor} reads it. */
    private static final String BASE_LAYER = "base";

    private static final int[] NO_LAYERS = {};

    private @Nullable DinoData data;
    private @Nullable SpeciesProjection projection;
    private @Nullable List<DinoLayer> layers;
    private int[] recolours = NO_LAYERS;

    /**
     * Returns the recolour of the base pass at index 0 and of each layer of {@code layers} at its
     * index plus 1. The array is shared: callers must not change it.
     *
     * @param data the animal's genome
     * @param projection the client's projection of the animal's species, or null for none
     * @param layers the animal's layers ({@code Dinosaur.getLayers()})
     * @return the recolours
     */
    int[] recolours(DinoData data, @Nullable SpeciesProjection projection, List<DinoLayer> layers) {
        if (data != this.data || projection != this.projection || layers != this.layers) {
            this.recolours = build(data, projection, layers);
            this.data = data;
            this.projection = projection;
            this.layers = layers;
        }
        return this.recolours;
    }

    private static int[] build(
            DinoData data, @Nullable SpeciesProjection projection, List<DinoLayer> layers) {
        Gender sex = data.gender();
        int[] built = new int[layers.size() + 1];
        built[0] = recolourOf(data, projection, BASE_LAYER, sex);
        for (int i = 0; i < layers.size(); i++) {
            DinoLayer layer = layers.get(i);
            built[i + 1] =
                    layer.getBasicLayer() == -1
                            ? LayerRecolour.NONE
                            : recolourOf(data, projection, layer.getLayerName(), sex);
        }
        return built;
    }

    /**
     * Returns the packed recolour of one layer, or {@link LayerRecolour#NONE} when it has no
     * colour.
     */
    static int recolourOf(
            DinoData data, @Nullable SpeciesProjection projection, String layer, Gender sex) {
        LayerColour colour = data.colourOf(layer);
        if (colour.isUnset()) {
            return LayerRecolour.NONE;
        }
        int rgb = colour.argb();
        Palette.Median median = projection == null ? null : projection.medianOf(layer, sex);
        return median == null
                ? LayerRecolour.packHue(rgb)
                : LayerRecolour.pack(rgb, median.saturation(), median.lightness());
    }
}
