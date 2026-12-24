package net.dumbcode.projectnublar.clientgametest;

import java.util.LinkedHashSet;
import java.util.Set;
import net.dumbcode.projectnublar.Constants;
import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import net.minecraft.resources.Identifier;

/** The faults of textures that one scene found. Each goes to the log once and fails nothing. */
final class TextureFindings {
    /** The names in {@code ItemLookGameTests.WITHOUT_ART}, which is private: it is known. */
    private static final Set<String> WITHOUT_ART =
            Set.of("dev_bulb", "dev_filter", "dev_ssd", "electric_fence");

    /** The blocks and items that only the GameTests have begin with this. */
    private static final String TEST_PREFIX = "gametest_";

    private final Set<String> lines = new LinkedHashSet<>();

    /** Logs a finding once. */
    void add(Identifier id, String where) {
        String known = WITHOUT_ART.contains(id.getPath()) ? " (known: no art yet)" : "";
        String line = id + " " + where + known;
        if (lines.add(line)) {
            Constants.LOG.warn("[X13] FINDING {}", line);
        }
    }

    /** Returns the count of different findings. */
    int count() {
        return lines.size();
    }

    /** Returns whether an id is a block or an item that a player of the mod can have. */
    static boolean isShipped(Identifier id) {
        return id.getNamespace().equals(Constants.MODID) && !id.getPath().startsWith(TEST_PREFIX);
    }

    /** Returns whether a sprite is the magenta and black one. */
    static boolean isMissing(Identifier sprite) {
        return sprite.equals(MissingTextureAtlasSprite.getLocation());
    }
}
