package net.dumbcode.projectnublar.client.renderer;

import net.dumbcode.projectnublar.client.renderer.layer.LayerRecolour;
import net.minecraft.util.ARGB;

/**
 * How a dinosaur's coloured layers draw this frame (F1.5 Task 8c): with the recolour shader, with a
 * plain tint for a shader pack, or as before Task 8c. The lead's rule for shader packs is "try
 * Iris's own hook" ({@link IrisHook}): Iris draws a mod's own pipeline only when the mod hands it
 * to one of Iris's programs, and that program reads the vertex colour as a plain tint.
 */
enum RecolourMode {
    /** The recolour shader draws each coloured layer from its packed vertex colour. */
    RECOLOUR,
    /**
     * A shader pack is in use and Iris draws the recolour pipelines with its own program: each
     * coloured layer gets the plain colour as its vertex colour.
     */
    PLAIN_TINT,
    /**
     * Iris is loaded but its hook failed: every layer draws as before Task 8c, so no layer is ever
     * invisible.
     */
    VANILLA;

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
        return packInUse ? PLAIN_TINT : RECOLOUR;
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
        return switch (this) {
            case RECOLOUR -> recolour;
            case PLAIN_TINT -> ARGB.opaque(colour);
            case VANILLA -> LayerRecolour.NONE;
        };
    }
}
