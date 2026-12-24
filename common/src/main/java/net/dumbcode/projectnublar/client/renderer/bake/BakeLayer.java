package net.dumbcode.projectnublar.client.renderer.bake;

import java.util.Objects;
import net.minecraft.resources.Identifier;

/**
 * One layer of a baked skin, as the {@link BakeKey} compares it. Immutable.
 *
 * @param texture the layer file
 * @param packedColour the packed colour of the layer, as the recolour reads it
 * @param passes how often the layer is laid, 1 or more
 * @param movesTo for a detail (eyes, mouth, claws) with the colour of another skin set: the middle
 *     colour of that detail there, opaque ARGB; else {@link #NO_MOVE}
 */
public record BakeLayer(Identifier texture, int packedColour, int passes, int movesTo) {
    /** The layer keeps its own middle colour. It is fully clear, so it is no middle colour. */
    public static final int NO_MOVE = 0;

    /**
     * Checks the layer.
     *
     * @throws IllegalArgumentException if {@code passes} is below 1
     */
    public BakeLayer {
        Objects.requireNonNull(texture, "texture");
        checkPasses(passes);
    }

    /** Refuses a layer that is never laid. */
    static void checkPasses(int passes) {
        if (passes < 1) {
            throw new IllegalArgumentException("A layer needs 1 pass or more, not " + passes);
        }
    }
}
