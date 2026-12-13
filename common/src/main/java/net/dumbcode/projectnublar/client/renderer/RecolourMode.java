package net.dumbcode.projectnublar.client.renderer;

import net.dumbcode.projectnublar.client.renderer.layer.LayerVertexColours;
import net.dumbcode.projectnublar.client.renderer.layer.RecolourMask;
import org.jetbrains.annotations.Nullable;

/**
 * How a dinosaur's coloured layers draw this frame (F1.5 Task 8c): with the recolour shader, with
 * the grey mask and tint of {@link RecolourMask} for a shader pack, or as before Task 8c (the last
 * resort only). The lead's rule for shader packs is "try Iris's own hook" ({@link IrisHook}): the
 * hook hands both recolour pipelines to Iris's entity programs, and a pack's entity program
 * multiplies the texture by the vertex colour.
 */
public enum RecolourMode {
    /** The recolour shader draws each coloured layer from its packed vertex colour. */
    RECOLOUR(LayerVertexColours::shaderColour),
    /**
     * A shader pack is in use and Iris draws the recolour pipelines with the pack's entity
     * programs: each coloured layer draws its grey mask, with the tint of {@link RecolourMask} as
     * its vertex colour.
     */
    PACK_TINT(LayerVertexColours::packColour),
    /**
     * Iris is loaded but its hook failed: every layer draws as before Task 8c, so no layer is ever
     * invisible.
     */
    VANILLA((colours, index) -> null);

    /** Picks the vertex colour of one index in this mode. */
    private final ColourPick pick;

    RecolourMode(ColourPick pick) {
        this.pick = pick;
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
     * Returns the vertex colour that the base pass or a layer draws with in this mode, or null when
     * it draws as before Task 8c: it has no colour, or the mode is {@link #VANILLA}.
     *
     * @param colours the animal's vertex colours ({@code Dinosaur.layerVertexColours})
     * @param index 0 for the base pass, a layer's index plus 1 for a layer
     * @return the boxed vertex colour, or null
     */
    @Nullable
    Integer vertexColour(LayerVertexColours colours, int index) {
        return this.pick.at(colours, index);
    }

    /** The vertex colour of one index of an animal's colours, or null. */
    @FunctionalInterface
    private interface ColourPick {
        @Nullable
        Integer at(LayerVertexColours colours, int index);
    }
}
