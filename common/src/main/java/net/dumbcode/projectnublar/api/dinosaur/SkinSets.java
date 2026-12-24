package net.dumbcode.projectnublar.api.dinosaur;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import net.dumbcode.projectnublar.api.fossil.BiomeGroup;

/**
 * The skin sets of a species, and the one that an animal wears. Every reader asks here, so the
 * server and the clients agree on the look and the size of an animal.
 *
 * <p>A species has its base set, always the first, and the sets of {@code look.variants} in its
 * file. The answers are made one time for each species record ({@link SpeciesData#skins()}), so a
 * question in each tick makes no object.
 */
public final class SkinSets {
    /** The id of the base set. */
    public static final String BASE = VariantLayer.OWN_SET;

    private SkinSets() {
        throw new AssertionError("No SkinSets instances");
    }

    /**
     * Returns the skin sets of a species: the base set, then the sets of its file in file order.
     *
     * @param species the species record
     * @return the sets, at least one; unmodifiable
     */
    public static List<SkinSet> of(SpeciesData species) {
        return species.skins().sets();
    }

    /**
     * Returns the skin sets of a species on a client: the same list that the server has. It makes a
     * new list, so a caller in each frame or tick keeps the answer.
     *
     * @param skins the skin data of the species, as the server sent it
     * @return the sets, at least one; unmodifiable
     */
    public static List<SkinSet> of(SkinData skins) {
        return skins.sets().stream().map(SkinData.Entry::set).toList();
    }

    /**
     * Returns the skin set of an animal. An id that is not in the list, such as one of a data pack
     * that is gone, gives the base set.
     *
     * @param sets the skin sets of the species, the base set first
     * @param variantId the id that the genome of the animal holds; {@link #BASE} for none
     * @throws NullPointerException if an argument is null
     * @throws IndexOutOfBoundsException if the list is empty
     */
    public static SkinSet resolve(List<SkinSet> sets, String variantId) {
        return sets.get(indexOf(sets, variantId));
    }

    /**
     * Returns the size, movement and body values of an animal. An id that the species does not list
     * gives those of the species.
     *
     * @param species the species record
     * @param variantId the id that the genome of the animal holds; {@link #BASE} for none
     * @throws NullPointerException if an argument is null
     */
    public static SkinProfile profile(SpeciesData species, String variantId) {
        Resolved skins = species.skins();
        return skins.profiles().get(indexOf(skins.sets(), variantId));
    }

    /** The place of a set in the list; the base set's for an unknown id. */
    private static int indexOf(List<SkinSet> sets, String variantId) {
        Objects.requireNonNull(variantId, "variantId");
        for (int i = 0; i < sets.size(); i++) {
            if (sets.get(i).id().equals(variantId)) {
                return i;
            }
        }
        return 0;
    }

    /**
     * Makes the skin sets of a species. A biome group that two entries name goes to the first one,
     * and every group that is left goes to the base set. A name that is no biome group counts for
     * nothing here: the species load refuses it.
     *
     * @param growth the {@code growth} block of the species
     * @param movement the {@code movement} block of the species
     * @param body the body values of the species
     * @param variants the {@code look.variants} entries, in file order
     */
    static Resolved resolved(
            SpeciesData.Growth growth,
            SpeciesData.Movement movement,
            BodyProfile body,
            List<SpeciesData.Variant> variants) {
        Set<BiomeGroup> free = EnumSet.allOf(BiomeGroup.class);
        List<SkinSet> sets = new ArrayList<>(variants.size() + 1);
        List<SkinProfile> profiles = new ArrayList<>(variants.size() + 1);
        for (SpeciesData.Variant variant : variants) {
            SkinProfile profile = variant.overrides().over(growth, movement, body);
            profiles.add(profile);
            sets.add(
                    new SkinSet(
                            variant.id(),
                            variant.textureSet(),
                            takeGroups(variant, free),
                            variant.model(),
                            SkinNumbers.of(profile.growth(), profile.movement()),
                            variant.maleColourStrength()));
        }
        // Last, because the base set has the groups that no entry took.
        profiles.addFirst(new SkinProfile(growth, movement, body));
        sets.addFirst(
                new SkinSet(
                        BASE,
                        "",
                        List.copyOf(free),
                        Optional.empty(),
                        SkinNumbers.of(growth, movement),
                        SkinSet.FULL_COLOUR_STRENGTH));
        return new Resolved(sets, profiles);
    }

    /** The groups that the entry names and that are still free; they leave {@code free}. */
    private static List<BiomeGroup> takeGroups(SpeciesData.Variant variant, Set<BiomeGroup> free) {
        List<BiomeGroup> groups = new ArrayList<>(variant.biomeGroups().size());
        for (String name : variant.biomeGroups()) {
            BiomeGroup group = BiomeGroup.byName(name);
            if (group != null && free.remove(group)) {
                groups.add(group);
            }
        }
        return groups;
    }

    /**
     * The skin sets of one species and the values of their animals, the base set first. Immutable.
     *
     * @param sets the sets, at least one
     * @param profiles the profile of the set at the same place of {@code sets}
     */
    public record Resolved(List<SkinSet> sets, List<SkinProfile> profiles) {
        /**
         * Copies the lists and checks them.
         *
         * @throws NullPointerException if a list or an entry is null
         * @throws IllegalArgumentException if there is no set, or not one profile for each set
         */
        public Resolved {
            sets = List.copyOf(sets);
            profiles = List.copyOf(profiles);
            if (sets.isEmpty() || sets.size() != profiles.size()) {
                throw new IllegalArgumentException(
                        "Each skin set needs a profile: "
                                + sets.size()
                                + " sets, "
                                + profiles.size()
                                + " profiles");
            }
        }
    }
}
