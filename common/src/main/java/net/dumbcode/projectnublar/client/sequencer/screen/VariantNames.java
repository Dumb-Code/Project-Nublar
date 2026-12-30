package net.dumbcode.projectnublar.client.sequencer.screen;

import net.dumbcode.projectnublar.api.dinosaur.VariantLayer;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import org.jetbrains.annotations.Nullable;

/**
 * The names of a species' variants on the Edit tab. A variant can have a name of its own for each
 * species: the set {@code sorna} is "Galtuul" for the Velociraptor and "Brancai" for the
 * Brachiosaurus (D1241).
 */
final class VariantNames {
    /** The end of the key of the base set, whose id is empty. */
    private static final String BASE = "base";

    private VariantNames() {
        throw new AssertionError("No VariantNames instances");
    }

    /**
     * Returns the name of a variant: the text of {@code phenotype.<namespace>.<species>.<id>}, else
     * the name that the id has for every species, else the id with a capital letter.
     *
     * @param species the species that has the variant, or null for none
     * @param id the variant id; {@link VariantLayer#OWN_SET} for the base set
     */
    static Component of(@Nullable EntityType<?> species, String id) {
        Component own = species == null ? null : ownName(species, id);
        if (own != null) {
            return own;
        }
        if (id.isEmpty()) {
            return Component.translatable(GeneGrid.KEY + "own");
        }
        return Component.translatableWithFallback(
                GeneGrid.KEY + "id." + id,
                Character.toUpperCase(id.charAt(0)) + id.substring(1).replace('_', ' '));
    }

    /**
     * Returns the name of a variant in "Hatch a ...": as {@link #of}, but a base set with no name
     * of its own is the species.
     *
     * @param species the species that has the variant
     * @param id the variant id; {@link VariantLayer#OWN_SET} for the base set
     */
    static Component toHatch(EntityType<?> species, String id) {
        return id.isEmpty() && ownName(species, id) == null
                ? species.getDescription()
                : of(species, id);
    }

    private static @Nullable Component ownName(EntityType<?> species, String id) {
        String key =
                EntityType.getKey(species).toLanguageKey("phenotype", id.isEmpty() ? BASE : id);
        return Language.getInstance().has(key) ? Component.translatable(key) : null;
    }
}
