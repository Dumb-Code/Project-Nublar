package net.dumbcode.projectnublar.client.renderer;

import java.util.function.IntBinaryOperator;
import net.dumbcode.projectnublar.client.renderer.layer.LayerRecolour;
import net.dumbcode.projectnublar.client.renderer.layer.RecolourMask;

/**
 * How a dinosaur's coloured layers draw this frame (F1.5 Task 8c): with the recolour shader, with
 * the grey mask and tint of {@link RecolourMask} for a shader pack, or as before Task 8c (the last
 * resort only). The lead's rule for shader packs is "try Iris's own hook" ({@link IrisHook}): the
 * hook hands both recolour pipelines to Iris's entity programs, and a pack's entity program
 * multiplies the texture by the vertex colour.
 */
public enum RecolourMode {
    /** The recolour shader draws each coloured layer from its packed vertex colour. */
    RECOLOUR((recolour, colour) -> recolour),
    /**
     * A shader pack is in use and Iris draws the recolour pipelines with the pack's entity
     * programs: each coloured layer draws its grey mask, with the tint of {@link RecolourMask} as
     * its vertex colour.
     */
    PACK_TINT((recolour, colour) -> RecolourMask.tint(colour)),
    /**
     * Iris is loaded but its hook failed: every layer draws as before Task 8c, so no layer is ever
     * invisible.
     */
    VANILLA((recolour, colour) -> LayerRecolour.NONE);

    /** The vertex colour of a coloured layer, from its packed recolour and its ARGB colour. */
    private final IntBinaryOperator colouredLayer;

    RecolourMode(IntBinaryOperator colouredLayer) {
        this.colouredLayer = colouredLayer;
    }

    /**
     * Chooses the mode.
     *
     * @param irisLoaded true when the mod {@code iris} is loaded
     * @param hookReady true when every step of {@link IrisHook} worked, the hand-over of both
     *     recolour pipelines included
     * @param packInUse true when Iris draws with a shader pack; read only when the hook is ready
     * @return the mode
     */
    static RecolourMode choose(boolean irisLoaded, boolean hookReady, boolean packInUse) {
        if (!irisLoaded) {
            return RECOLOUR;
        }
        if (!hookReady) {
            return VANILLA;
        }
        return packInUse ? PACK_TINT : RECOLOUR;
    }

    /**
     * Returns the vertex colour that a layer draws with in this mode, or {@link LayerRecolour#NONE}
     * when the layer draws as before Task 8c.
     *
     * @param recolour the layer's packed recolour, or {@link LayerRecolour#NONE} for a layer with
     *     no colour
     * @param colour the layer's ARGB colour ({@code Dinosaur.layerColor})
     * @return the vertex colour, or {@link LayerRecolour#NONE}
     */
    int vertexColour(int recolour, int colour) {
        if (recolour == LayerRecolour.NONE) {
            return LayerRecolour.NONE;
        }
        return this.colouredLayer.applyAsInt(recolour, colour);
    }
}
