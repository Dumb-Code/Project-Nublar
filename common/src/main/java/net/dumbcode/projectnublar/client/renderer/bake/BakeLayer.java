package net.dumbcode.projectnublar.client.renderer.bake;

import java.util.Objects;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.Nullable;

/**
 * One layer of a baked skin, as the {@link BakeKey} compares it. Immutable.
 *
 * @param texture the layer file
 * @param packedColour the packed colour of the layer, as the recolour reads it
 * @param passes how often the layer is laid, 1 or more
 * @param movesTo for a detail (eyes, mouth, claws) with the colour of another skin set: the middle
 *     colour of that detail there, opaque ARGB; else {@link #NO_MOVE}
 * @param coloursOf the id of the skin set whose pigment table entry gives the colours of the layer,
 *     or null when the recolour reads none. The file does not tell it: a detail draws the file of
 *     one set in the colours of another
 */
public record BakeLayer(
        Identifier texture, int packedColour, int passes, int movesTo, @Nullable String coloursOf) {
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

    /**
     * Creates a layer whose recolour reads no pigment table.
     *
     * @param texture the layer file
     * @param packedColour the packed colour of the layer
     * @param passes how often the layer is laid, 1 or more
     * @param movesTo the middle colour that a detail moves to, or {@link #NO_MOVE}
     */
    public BakeLayer(Identifier texture, int packedColour, int passes, int movesTo) {
        this(texture, packedColour, passes, movesTo, null);
    }

    /** Refuses a layer that is never laid. */
    static void checkPasses(int passes) {
        if (passes < 1) {
            throw new IllegalArgumentException("A layer needs 1 pass or more, not " + passes);
        }
    }
}
