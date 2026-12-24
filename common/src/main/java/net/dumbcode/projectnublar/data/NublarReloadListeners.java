package net.dumbcode.projectnublar.data;

import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.machine.MachineLookupCache;
import net.dumbcode.projectnublar.platform.Services;

/**
 * Registers the server data listeners for gene data, diets, fossil sets, weight classes, species
 * records and animal cards, and the listener that clears the machine lookup caches
 * ({@link MachineLookupCache}) on each data pack load.
 */
public final class NublarReloadListeners {

    /** Registers the listeners once during common initialization on each loader. */
    public static void register() {
        Services.PLATFORM.registerServerReloadListener(Constants.modLoc("gene_data"), new GeneDataReloadListener());
        Services.PLATFORM.registerServerReloadListener(Constants.modLoc("diet"), new DietReloadListener());
        Services.PLATFORM.registerServerReloadListener(Constants.modLoc("fossil_sets"),
                new FossilSetReloadListener());
        // Before the species, which name a weight class: NeoForge keeps this order. Fabric needs
        // the ordering line in ProjectNublarFabric.
        Services.PLATFORM.registerServerReloadListener(Constants.modLoc("weight_classes"),
                new WeightClassReloadListener());
        Services.PLATFORM.registerServerReloadListener(Constants.modLoc("species"),
                new SpeciesReloadListener());
        Services.PLATFORM.registerServerReloadListener(Constants.modLoc("animal_card"),
                new AnimalCardReloadListener());
        Services.PLATFORM.registerServerReloadListener(Constants.modLoc("machine_lookup_cache"),
                MachineLookupCache.reloadListener());
    }

    private NublarReloadListeners() {
    }
}
