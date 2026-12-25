package net.dumbcode.projectnublar.entity.dinosaur;

import net.dumbcode.projectnublar.config.NublarConfig;

/**
 * What a player's own game spends on drawing dinosaurs: the keys of the client config for the
 * renderer, which must not name the config package. Each method reads the loaded value and gives
 * the default while no client file is loaded. Client only.
 */
public final class RenderKeys {
    private RenderKeys() {
        throw new AssertionError("No RenderKeys instances");
    }

    /** Returns how many baked skins the game keeps, 1 to 512. */
    public static int bakeCacheSize() {
        return NublarConfig.appearance().bakeCacheSize();
    }

    /**
     * Returns the number of baked skins up to which the cache grows for animals with edited colours
     * or a pigment condition, 1 to 512; never below {@link #bakeCacheSize()}.
     */
    public static int bakeEditedCeiling() {
        return NublarConfig.appearance().bakeEditedCeiling();
    }

    /**
     * Returns how far in blocks past a distance line an animal must be before its detail changes, 0
     * to 16.
     */
    public static double addedGapBlocks() {
        return NublarConfig.appearance().addedGapBlocks();
    }

    /** Returns whether the log gets the number of dinosaurs that the game draws. */
    public static boolean renderCounts() {
        return NublarConfig.appearance().renderCounts();
    }
}
