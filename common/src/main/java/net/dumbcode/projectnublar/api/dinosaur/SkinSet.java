package net.dumbcode.projectnublar.api.dinosaur;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import net.dumbcode.projectnublar.api.fossil.BiomeGroup;

/**
 * One skin set of a species, ready for use: how its animals look, which fossils give it, and how
 * large and fast its animals are. {@link SkinSets} makes the sets of a species. Immutable.
 *
 * @param id the id of the set; {@link SkinSets#BASE} for the base set
 * @param textureSet the texture folder of the set inside the folder of the species; empty for the
 *     base set, whose textures lie in the folder of the species itself
 * @param biomeGroups the biome groups whose fossils give the set. No group is in two sets of a
 *     species. The base set has every group that no other set has
 * @param model the model of the set; empty when it draws on the model of the species
 * @param numbers the size and the movement of its animals
 * @param maleColourStrength how strong the colours of a male are, 0.1 to 1: at 0.65 they have 65 %
 *     of the chroma of a female's
 */
public record SkinSet(
        String id,
        String textureSet,
        List<BiomeGroup> biomeGroups,
        Optional<SkinModel> model,
        SkinNumbers numbers,
        double maleColourStrength) {
    /** The most UTF-8 bytes of the texture folder: the clients get it with the species. */
    public static final int MAX_TEXTURE_SET_BYTES = 32;

    /** The colour strength of a set that names none: a male is as colourful as a female. */
    public static final double FULL_COLOUR_STRENGTH = 1;

    /**
     * Copies the biome groups and checks the components.
     *
     * @throws NullPointerException if a component or a biome group is null
     */
    public SkinSet {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(textureSet, "textureSet");
        biomeGroups = List.copyOf(biomeGroups);
        Objects.requireNonNull(model, "model");
        Objects.requireNonNull(numbers, "numbers");
    }
}
