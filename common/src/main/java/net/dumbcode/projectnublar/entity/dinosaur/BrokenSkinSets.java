package net.dumbcode.projectnublar.entity.dinosaur;

import java.util.Map;
import java.util.Set;
import net.dumbcode.projectnublar.api.dinosaur.Gender;
import net.minecraft.resources.Identifier;

/**
 * The skin sets with a model of their own that this client cannot draw, because its resource packs
 * lack a file of them. An animal of such a set wears the base set of its species, so it needs the
 * size, the space and the clips of the model of the species too. The client's file check finds the
 * sets and puts them here, because an animal must not name the renderer.
 *
 * <p>Client only: a server draws nothing. Safe on every thread.
 */
public final class BrokenSkinSets {
    /** The ids of the sets, by species and sex. */
    private static volatile Map<Identifier, Map<Gender, Set<String>>> broken = Map.of();

    private BrokenSkinSets() {
        throw new AssertionError("No BrokenSkinSets instances");
    }

    /**
     * Puts the sets of every species in place of those before.
     *
     * @param sets the ids of the sets, by the entity type id of the species and by sex; copied
     */
    public static void replace(Map<Identifier, Map<Gender, Set<String>>> sets) {
        broken = Map.copyOf(sets);
    }

    /** Whether an animal of a set draws the model of its species instead. Makes no object. */
    static boolean has(Identifier species, Gender sex, String setId) {
        Map<Gender, Set<String>> bySex = broken.get(species);
        return bySex != null && bySex.getOrDefault(sex, Set.of()).contains(setId);
    }
}
