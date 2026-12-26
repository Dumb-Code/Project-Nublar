package net.dumbcode.projectnublar.client.renderer.bake;

import java.util.BitSet;
import java.util.Objects;
import net.dumbcode.projectnublar.client.renderer.mask.Occupancy;
import org.jetbrains.annotations.Nullable;

/**
 * Where a finished skin is clear, for the one question that the renderer has: through which sides
 * of the model can a player see. The answer stays; the texels go after the first question, as they
 * take 128 KB for a large skin.
 *
 * <p>Render thread only.
 */
public final class SkinHoles {
    private @Nullable Occupancy clear;
    private @Nullable Model model;
    private @Nullable BitSet solid;

    /**
     * Creates the holes of a skin that no model has asked for.
     *
     * @param clear the clear texels of the skin
     */
    public SkinHoles(Occupancy clear) {
        this.clear = Objects.requireNonNull(clear, "clear");
    }

    /** A model that wears the skin. */
    public interface Model {
        /**
         * Finds the sides of the model that show no hole of a skin.
         *
         * @param clear the clear texels of the skin
         * @return the numbers of the sides
         */
        BitSet solidSides(Occupancy clear);
    }

    /**
     * Returns the sides of a model that show no hole.
     *
     * @param model the model, compared by identity
     * @return the numbers of the sides, not to be changed; null when another model asked first, so
     *     that any side can have a hole
     */
    public @Nullable BitSet solidSidesOf(Model model) {
        if (this.clear != null) {
            this.solid = model.solidSides(this.clear);
            this.model = model;
            this.clear = null;
        }
        return this.model == model ? this.solid : null;
    }
}
