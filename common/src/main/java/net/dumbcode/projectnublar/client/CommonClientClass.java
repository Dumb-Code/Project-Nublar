package net.dumbcode.projectnublar.client;

import dev.architectury.event.events.client.ClientTooltipEvent;
import net.dumbcode.projectnublar.TooltipFamily;
import net.dumbcode.projectnublar.client.renderer.layer.DinoLayer;
import net.dumbcode.projectnublar.entity.dinosaur.DinoLayerLists;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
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
    /**
     * The layer that shows only while the animal rests: resting is the one sleep-like state synced
     * to the client.
     */
    private static final String EYELIDS = "eyelids";

    /** Fills the client registries: the texture layers of each species. Once, at client start. */
    public static void initClient() {
        registerLayerNames();
        ClientTooltipEvent.ITEM.register(TooltipFamily::colourTooltip);
    }

    /**
     * Fills the layer lists of each dinosaur of the mod from the layer table, and gives the layers
     * the tests that the table does not hold ({@link DinoLayer#isVisibleFor}): the eyelids show
     * while the animal rests, and each Triceratops horn layer shows on the animals that have its
     * horns. A layer of one sex is in the list of that sex only, so no layer needs a gender test.
     */
    public static void registerLayerNames() {
        for (var dinosaur : EntityInit.DINOSAURS) {
            DinoLayerLists.BySex lists = DinoLayerLists.bySex(dinosaur.getId());
            addTests(lists.female());
            addTests(lists.male());
            LAYERS.put(dinosaur.get(), lists);
        }
    }

    /** Gives the eyelids and the horn layers of {@code layers} their tests. */
    private static void addTests(List<DinoLayer> layers) {
        for (DinoLayer layer : layers) {
            if (EYELIDS.equals(layer.getLayerName())) {
                layer.visibleWhen(Dinosaur::isResting);
            }
        }
        addHornTests(layers);
    }

    /**
     * Gives each of the twelve Triceratops horn layers in {@code layers}, one per horn set and horn
     * colour, its test: a horn layer is fixed (no tint) and draws only on the animals that have its
     * horns ({@link Dinosaur#hornSet} and {@link Dinosaur#hornColour}), so each animal shows one
     * horn set in one colour. A list with no horn layer is left as it is.
     */
    private static void addHornTests(List<DinoLayer> layers) {
        for (int set = 1; set <= TriceratopsHorns.SETS; set++) {
            for (int colour = 0; colour < TriceratopsHorns.COLOURS.size(); colour++) {
                TriceratopsHorns horns = new TriceratopsHorns(set, colour);
                for (DinoLayer layer : layers) {
                    if (layer.getLayerName().equals(horns.layerName())) {
                        layer.visibleWhen(dino -> horns.areOn(dino.hornSet(), dino.hornColour()));
                    }
                }
            }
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
