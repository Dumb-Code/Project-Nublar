package net.dumbcode.projectnublar.client;

import dev.architectury.event.events.client.ClientTooltipEvent;
import net.dumbcode.projectnublar.TooltipFamily;
import net.dumbcode.projectnublar.client.renderer.layer.DinoLayer;
import net.dumbcode.projectnublar.entity.dinosaur.DinoLayerLists;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.minecraft.world.entity.EntityType;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Client-only registries: the texture layers that the base skin set of each species has for each
 * sex, from the layer table ({@code SpeciesLayers}, through {@link DinoLayerLists}). The Edit page
 * of the Sequencer lists its detail layers from them; the skin of an animal comes from its genome
 * ({@code SkinLooks}). The layer names are frozen texture-path contracts ({@code
 * textures/entity/{path}/{male|female}/{layerName}.png}).
 */
public class CommonClientClass {

    /** The layers of each species, one list per sex. */
    private static final Map<EntityType<?>, DinoLayerLists.BySex> LAYERS = new HashMap<>();

    /** Fills the client registries: the texture layers of each species. Once, at client start. */
    public static void initClient() {
        registerLayerNames();
        ClientTooltipEvent.ITEM.register(TooltipFamily::colourTooltip);
    }

    /**
     * Fills the layer lists of each dinosaur of the mod from the layer table. A layer of one sex is
     * in the list of that sex only.
     */
    public static void registerLayerNames() {
        for (var dinosaur : EntityInit.DINOSAURS) {
            LAYERS.put(dinosaur.get(), DinoLayerLists.bySex(dinosaur.getId()));
        }
    }

    /**
     * Returns the layer list for one gender of a species: the layer table's list of that sex
     * ({@link DinoLayerLists.BySex#forAnimal}). A type with no list has only {@code base}.
     */
    public static List<DinoLayer> getDinoLayers(EntityType<?> type, boolean male){
        DinoLayerLists.BySex lists = LAYERS.get(type);
        if (lists == null) {
            return List.of(new DinoLayer("base", 0));
        }
        return lists.forAnimal(male);
    }

}
