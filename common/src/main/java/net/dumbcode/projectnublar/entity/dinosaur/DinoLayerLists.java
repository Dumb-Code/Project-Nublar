package net.dumbcode.projectnublar.entity.dinosaur;

import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.api.dinosaur.Gender;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesLayers;
import net.dumbcode.projectnublar.api.dinosaur.VariantLayer;
import net.dumbcode.projectnublar.client.renderer.layer.DinoLayer;
import net.minecraft.resources.Identifier;

/**
 * The renderer's layer lists of each species, made from the layer table ({@link SpeciesLayers}).
 * The packages {@code client} and {@code client.renderer.layer} may not name {@code api.dinosaur}
 * (a package cycle), and this package may name both. Each call makes new layers, so the caller may
 * give them its per-frame tests ({@link DinoLayer#visibleWhen}).
 */
public final class DinoLayerLists {
    private DinoLayerLists() {
        throw new AssertionError("No DinoLayerLists instances");
    }

    /**
     * Returns the layers of the own set of a species for one sex, in list order: each with its
     * colour index, and drawn below the layer that its row names.
     *
     * @param species the species' entity type id
     * @param sex the sex
     * @return new layers in an unmodifiable list; empty for a species that the table does not hold
     * @throws NullPointerException if an argument is null
     */
    public static List<DinoLayer> of(Identifier species, Gender sex) {
        List<SpeciesLayers.Layer> rows = SpeciesLayers.of(species, VariantLayer.OWN_SET, sex);
        List<DinoLayer> layers = new ArrayList<>(rows.size());
        for (SpeciesLayers.Layer row : rows) {
            DinoLayer layer = new DinoLayer(row.name(), row.colourIndex());
            layers.add(row.below() == null ? layer : layer.below(row.below()));
        }
        return List.copyOf(layers);
    }

    /**
     * Returns the renderer's two lists of a species, one per sex ({@link #of}): what the client
     * keeps for each species and picks from by the animal's sex.
     *
     * @param species the species' entity type id
     * @return the lists of new layers
     * @throws NullPointerException if {@code species} is null
     */
    public static BySex bySex(Identifier species) {
        return new BySex(of(species, Gender.FEMALE), of(species, Gender.MALE));
    }

    /**
     * The renderer's layer lists of one species, one per sex. Immutable lists; the layers in them
     * take per-frame tests once, while the client builds them.
     *
     * @param female the layers of a female animal
     * @param male the layers of a male animal
     */
    public record BySex(List<DinoLayer> female, List<DinoLayer> male) {
        /**
         * Copies the lists.
         *
         * @throws NullPointerException if a list or an entry is null
         */
        public BySex {
            female = List.copyOf(female);
            male = List.copyOf(male);
        }

        /**
         * Returns the layers that an animal draws: the male list for a male, else the female list.
         * The renderer calls it each frame; it returns the same list each time and allocates
         * nothing.
         *
         * @param male whether the animal is male ({@link Dinosaur#isMale()})
         * @return the list of the animal's sex
         */
        public List<DinoLayer> forAnimal(boolean male) {
            return male ? this.male : this.female;
        }
    }
}
