package net.dumbcode.projectnublar.client.ghost;

import net.minecraft.resources.Identifier;

/** Gives the mixed textures of {@link GhostTint} to tests of other packages. */
public final class GhostTextures {
    private GhostTextures() {
        throw new AssertionError("No instances");
    }

    /**
     * Returns the id of a mixed copy and loads nothing: a unit test has no texture manager. After
     * this call the code under test gets the same id from {@link GhostTint#texture}.
     *
     * @param texture the file of the texture
     * @param colourRgb the colour of the ghost
     */
    public static Identifier withNoGame(Identifier texture, int colourRgb) {
        return GhostTint.texture(texture, colourRgb, (_, _) -> {});
    }
}
