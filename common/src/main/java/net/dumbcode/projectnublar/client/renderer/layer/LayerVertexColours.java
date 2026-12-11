package net.dumbcode.projectnublar.client.renderer.layer;

import java.util.Arrays;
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

    /** Returns the number of indices: the layers plus 1. */
    public int size() {
        return this.packed.length;
    }

    @Override
    public String toString() {
        return "LayerVertexColours" + Arrays.toString(this.packed);
    }
}
