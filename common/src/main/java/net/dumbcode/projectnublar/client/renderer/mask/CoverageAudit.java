package net.dumbcode.projectnublar.client.renderer.mask;

/**
 * Finds paint that never shows on the animal: texels of a layer that no cube face of the model
 * covers. A check for the people who make the textures; it changes nothing in play.
 */
public final class CoverageAudit {
    private CoverageAudit() {
        throw new AssertionError("No CoverageAudit instances");
    }

    /**
     * Returns how many painted texels of a layer lie outside every UV box of the model.
     *
     * @param surface the faces of the model
     * @param texels the texels of the layer that a cutout pass draws
     * @return the count of texels that show on no face
     */
    public static int strayTexels(ModelSurface surface, SparseLayer texels) {
        Occupancy covered = Occupancy.onFaces(surface, texels.width(), texels.height(), _ -> true);
        int stray = 0;
        for (int i = 0; i < texels.size(); i++) {
            if (!covered.contains(texels.index(i))) {
                stray++;
            }
        }
        return stray;
    }
}
