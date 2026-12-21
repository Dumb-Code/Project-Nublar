package net.dumbcode.projectnublar.entity.dinosaur;

import java.util.List;
import java.util.Map;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.Gender;
import net.dumbcode.projectnublar.api.dinosaur.LayerColour;
import net.dumbcode.projectnublar.api.dinosaur.LayerTint;
import net.dumbcode.projectnublar.api.dinosaur.Palette;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesProjection;
import net.dumbcode.projectnublar.api.dinosaur.VariantLayer;
import net.dumbcode.projectnublar.client.renderer.layer.DinoLayer;
import net.dumbcode.projectnublar.client.renderer.layer.LayerVertexColours;
import net.minecraft.util.ARGB;
import org.jetbrains.annotations.Nullable;

/**
 * The vertex colours ({@link LayerVertexColours}) of each layer of one animal (F1.5 Task 8c, D587),
 * made again only when the genome's colour map ({@link DinoData#modelColours}), its sex, the
 * species projection or the layer list changes. The colour map is a new object after each change,
 * also when the legacy Edit page changes a genome in place, so it is compared by identity. The
 * renderer reads it every frame, so a frame with no change allocates nothing.
 *
 * <p>A layer gets a recolour only when the player or the hatch coloured it ({@link
 * DinoData#colourOf}); a fixed layer (basic layer -1) and a layer with no colour get {@link
 * LayerTint#NONE} and draw as before. The shifts take the median of the layer's texture for the
 * animal's sex to the colour's saturation and lightness; the server sends the median in the species
 * projection. A layer whose median the client does not have takes the hue only. The tint for a
 * shader pack goes back to the layer's painted colour at a low tint strength, which the projection
 * holds too. The layer {@code base} is always solid: nothing is under it (D920).
 *
 * <p>Client render thread only; not thread-safe.
 */
final class RecolourCache {
    /** The name of the base pass's colour, as {@link Dinosaur#layerColor} reads it. */
    private static final String BASE_LAYER = "base";

    private @Nullable Map<String, LayerColour> colours;
    private @Nullable Gender sex;
    private @Nullable SpeciesProjection projection;
    private @Nullable List<DinoLayer> layers;
    private @Nullable LayerVertexColours colourCache;

    /**
     * Returns the vertex colours of the base pass at index 0 and of each layer of {@code layers} at
     * its index plus 1.
     *
     * @param data the animal's genome
     * @param projection the client's projection of the animal's species, or null for none
     * @param layers the animal's layers ({@code Dinosaur.getLayers()})
     * @return the vertex colours
     */
    LayerVertexColours colours(
            DinoData data, @Nullable SpeciesProjection projection, List<DinoLayer> layers) {
        Map<String, LayerColour> currentColours = data.modelColours();
        Gender currentSex = data.gender();
        LayerVertexColours cached = this.colourCache;
        if (cached == null
                || currentColours != this.colours
                || currentSex != this.sex
                || projection != this.projection
                || layers != this.layers) {
            cached = build(data, projection, layers);
            this.colourCache = cached;
            this.colours = currentColours;
            this.sex = currentSex;
            this.projection = projection;
            this.layers = layers;
        }
        return cached;
    }

    private static LayerVertexColours build(
            DinoData data, @Nullable SpeciesProjection projection, List<DinoLayer> layers) {
        Gender sex = data.gender();
        int[] packed = new int[layers.size() + 1];
        int[] colours = new int[layers.size() + 1];
        boolean[] solid = new boolean[layers.size() + 1];
        packed[0] = recolourOf(data, projection, BASE_LAYER, sex);
        colours[0] = maskColourOf(data, projection, BASE_LAYER, sex);
        solid[0] = LayerTint.isSolid(packed[0]);
        for (int i = 0; i < layers.size(); i++) {
            DinoLayer layer = layers.get(i);
            if (layer.getBasicLayer() == -1) {
                packed[i + 1] = LayerTint.NONE;
            } else {
                packed[i + 1] = recolourOf(data, projection, layer.getLayerName(), sex);
                colours[i + 1] = maskColourOf(data, projection, layer.getLayerName(), sex);
            }
            solid[i + 1] = LayerTint.isSolid(packed[i + 1]);
        }
        return LayerVertexColours.of(packed, colours, solid);
    }

    /**
     * Returns the colour that tints one layer's grey mask while a shader pack draws: its alpha is
     * the opacity, and 255 for the base. With no projection a low tint strength goes to white.
     */
    private static int maskColourOf(
            DinoData data, @Nullable SpeciesProjection projection, String layer, Gender sex) {
        int painted =
                projection == null
                        ? LayerColour.MAX_RGB
                        : projection.paintedOf(VariantLayer.ownSet(layer), sex);
        int colour = data.colourOf(layer).argb(painted);
        return BASE_LAYER.equals(layer) ? ARGB.opaque(colour) : colour;
    }

    /** Returns the packed colour of one layer, or {@link LayerTint#NONE} when it has no colour. */
    static int recolourOf(
            DinoData data, @Nullable SpeciesProjection projection, String layer, Gender sex) {
        Palette.Median median = projection == null ? null : projection.medianOf(layer, sex);
        return LayerTint.pack(data.colourOf(layer), median, BASE_LAYER.equals(layer));
    }
}
