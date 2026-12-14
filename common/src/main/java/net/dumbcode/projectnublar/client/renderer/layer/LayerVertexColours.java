package net.dumbcode.projectnublar.client.renderer.layer;

import java.util.Arrays;
import net.minecraft.util.ARGB;
import org.jetbrains.annotations.Nullable;

/**
 * The vertex colours of one animal's base pass (index 0) and of each colour layer (its index plus
 * 1) for each way a coloured layer draws (F1.5 Task 8c): the packed recolour for the recolour
 * shader ({@link LayerRecolour}), and the tint of {@link RecolourMask} while a shader pack draws.
 * GeckoLib's data tickets hold objects, so the colours are boxed here once per change of the
 * animal's colours, and a frame allocates nothing.
 *
 * <p>Immutable.
 */
public final class LayerVertexColours {
    private final int[] packed;
    private final @Nullable Integer[] shaderColours;
    private final @Nullable Integer[] packColours;

    private LayerVertexColours(int[] packed, int[] colours) {
        this.packed = packed;
        this.shaderColours = new Integer[packed.length];
        this.packColours = new Integer[packed.length];
        for (int i = 0; i < packed.length; i++) {
            if (packed[i] != LayerRecolour.NONE) {
                this.shaderColours[i] = packed[i];
                this.packColours[i] = RecolourMask.tint(colours[i]);
            }
        }
    }

    /**
     * Boxes the vertex colours of each index once.
     *
     * @param packed the packed recolour of each index, or {@link LayerRecolour#NONE} where it has
     *     no colour; kept, so the caller must not change it
     * @param colours the ARGB colour of each index, read where {@code packed} is not NONE
     * @return the vertex colours
     * @throws IllegalArgumentException if the arrays differ in length
     */
    public static LayerVertexColours of(int[] packed, int[] colours) {
        if (packed.length != colours.length) {
            throw new IllegalArgumentException(
                    packed.length + " recolours but " + colours.length + " colours");
        }
        return new LayerVertexColours(packed, colours);
    }

    /**
     * Returns the packed recolour of one index.
     *
     * @param index 0 for the base pass, a layer's index plus 1 for a layer
     * @return the packed recolour, or {@link LayerRecolour#NONE} when it has no colour
     */
    public int packed(int index) {
        return this.packed[index];
    }

    /**
     * Returns the vertex colour of one index for the recolour shader: its packed recolour.
     *
     * @param index 0 for the base pass, a layer's index plus 1 for a layer
     * @return the boxed colour, or null when it draws as before Task 8c
     */
    public @Nullable Integer shaderColour(int index) {
        return this.shaderColours[index];
    }

    /**
     * Returns the vertex colour of one index while a shader pack draws: the tint of its grey mask.
     *
     * @param index 0 for the base pass, a layer's index plus 1 for a layer
     * @return the boxed colour, or null when it draws as before Task 8c
     */
    public @Nullable Integer packColour(int index) {
        return this.packColours[index];
    }

    /**
     * Returns the vertex colour of a base pass that has no recolour: the red, green and blue of the
     * base layer's colour, and the alpha of GeckoLib's colour, which is opaque, or faint for an
     * invisible animal that the player still sees. The layer colour's own alpha is its opacity,
     * which no pass draws yet ({@code DinoColourLayer} draws each tint opaque), and a layer with no
     * colour has the alpha 0. The world shows no alpha of an opaque pass, but a screen draws its
     * animal into a picture whose alpha it blends over the screen, so a base pass with the alpha 0
     * left the animal see-through wherever no colour layer covered it (lead, 2026-12-13).
     *
     * @param layerColour the base layer's colour ({@code Dinosaur.layerColor})
     * @param geckoLibColour GeckoLib's colour of the animal ({@code GeoEntityRenderer})
     * @return the ARGB colour
     */
    public static int baseColour(int layerColour, int geckoLibColour) {
        return ARGB.color(ARGB.alpha(geckoLibColour), layerColour);
    }

    /** Returns the number of indices: the layers plus 1. */
    public int size() {
        return this.packed.length;
    }

    @Override
    public String toString() {
        return "LayerVertexColours" + Arrays.toString(this.packed);
    }
}
