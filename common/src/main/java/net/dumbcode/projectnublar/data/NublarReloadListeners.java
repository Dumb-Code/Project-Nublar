package net.dumbcode.projectnublar.data;

import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.machine.MachineLookupCache;
import net.dumbcode.projectnublar.platform.Services;

/**
 * Registers the mod's three server data reload listeners with the loader: first the two left of
 * the 1.20.1 Forge event, in its order (gene data, diets), then the species files (engineering
 * backlog M0.B00), which replace the 1.20.1 behaviour data. Each listener reads its own data pack
 * folder on every load and reload. The fossil generation settings are in {@code NublarConfig}.
 */
public final class NublarReloadListeners {

    /** Registers the three listeners; {@code ProjectNublar.init} calls it once on each loader. */
    public static void register() {
        Services.PLATFORM.registerServerReloadListener(Constants.modLoc("gene_data"), new GeneDataReloadListener());
        Services.PLATFORM.registerServerReloadListener(Constants.modLoc("diet"), new DietReloadListener());
        Services.PLATFORM.registerServerReloadListener(Constants.modLoc("species"),
                new SpeciesReloadListener());
        Services.PLATFORM.registerServerReloadListener(Constants.modLoc("machine_lookup_cache"),
                MachineLookupCache.reloadListener());
    }

    private NublarReloadListeners() {
    }
}
