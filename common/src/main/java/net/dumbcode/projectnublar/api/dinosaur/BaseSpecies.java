package net.dumbcode.projectnublar.api.dinosaur;

import dev.architectury.registry.registries.RegistrySupplier;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;
import net.dumbcode.projectnublar.api.gene.DonorEffects;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import org.jetbrains.annotations.Nullable;

/**
 * What the game knows of the base species of an edit wish, as values: the edit check ({@link
 * EditRules#check}) reads no registry, tag or species file itself, so a test can give it any
 * species. The server makes it with {@link #of}. Immutable.
 *
 * <p>The colour layers are the species file's {@code look.palettes} entries: Base, Belly and the
 * pattern layers of each variant and sex. The detail layers (eyes, teeth and the like) have no
 * entry, so they are not colour layers; their names are not checked until both sides have one layer
 * table (F2.2).
 *
 * @param dinosaur whether the species is a dinosaur of the mod; false for no species
 * @param noDonorJump whether the species takes no jump ({@link DonorEffects#NO_DONOR_JUMP}, D575)
 * @param hornLists whether the species has the horn set and horn colour lists: the Triceratops
 *     (D571)
 * @param variants the species' variant ids ({@code look.variants}); {@link VariantLayer#OWN_SET}
 *     alone for a species that lists none
 * @param colourLayers the species' colour layers with their sex, in the order of its file
 */
public record BaseSpecies(
        boolean dinosaur,
        boolean noDonorJump,
        boolean hornLists,
        List<String> variants,
        List<ColourLayer> colourLayers) {
    /** No species, or one that is not a dinosaur of the mod: the check refuses its wish. */
    public static final BaseSpecies NOT_A_DINOSAUR =
            new BaseSpecies(false, false, false, List.of(VariantLayer.OWN_SET), List.of());

    /** The layer name of the base pass, the first layer of every variant. */
    public static final String BASE_LAYER = "base";

    /**
     * Copies the lists and checks them.
     *
     * @throws NullPointerException if a list or an entry is null
     * @throws IllegalArgumentException if there is no variant
     */
    public BaseSpecies {
        variants = List.copyOf(variants);
        colourLayers = List.copyOf(colourLayers);
        if (variants.isEmpty()) {
            throw new IllegalArgumentException("a species has at least its own set as a variant");
        }
    }

    /**
     * Returns the facts of {@code type}: whether it is a dinosaur of the mod, the {@code
     * no_donor_jump} tag, the horn lists and, for a dinosaur, the variants and colour layers of its
     * species record. Needs the loaded tags and, for a dinosaur, the loaded species records.
     *
     * @param type the base species; null for a wish with none
     * @param species the species record of a dinosaur, as the server holds it
     * @return the facts; {@link #NOT_A_DINOSAUR} for no species or one that is not a dinosaur, and
     *     then {@code species} is not called
     */
    public static BaseSpecies of(
            @Nullable EntityType<?> type, Function<EntityType<?>, SpeciesData> species) {
        Objects.requireNonNull(species, "species");
        if (type == null) {
            return NOT_A_DINOSAUR;
        }
        Identifier id = BuiltInRegistries.ENTITY_TYPE.getKey(type);
        if (!isDinosaurId(id)) {
            return NOT_A_DINOSAUR;
        }
        SpeciesData.Look look = species.apply(type).look();
        return new BaseSpecies(
                true,
                DonorEffects.noDonorJump(type),
                EntityInit.TRICERATOPS.getId().equals(id),
                variantsOf(look),
                colourLayersOf(look));
    }

    /**
     * Returns the same facts on a client, using the synced palettes, tag and entity id. Until F2.2
     * supplies variant definitions each species has only its own set.
     *
     * @param type the base type or null when none is picked
     * @param projection the server projection or null before sync or for a missing record
     * @return the facts for the screen's check
     */
    public static BaseSpecies of(
            @Nullable EntityType<?> type, @Nullable SpeciesProjection projection) {
        if (type == null || !isDinosaurId(EntityType.getKey(type))) {
            return NOT_A_DINOSAUR;
        }
        List<ColourLayer> layers = new ArrayList<>();
        if (projection != null) {
            for (SpeciesProjection.LayerMedian layer : projection.layers()) {
                layers.add(new ColourLayer(layer.layer(), layer.sex()));
            }
        }
        return new BaseSpecies(
                true,
                DonorEffects.noDonorJump(type),
                EntityInit.TRICERATOPS.getId().equals(EntityType.getKey(type)),
                List.of(VariantLayer.OWN_SET),
                layers);
    }

    /**
     * Returns true when {@code id} names one of the mod's dinosaur entity types: every entity type
     * that {@link EntityInit} registers but {@link EntityInit#DINOSAUR_PART}, the hitbox helper. An
     * incubated egg spawns its base species and casts it to {@code Dinosaur}, so any other base
     * would throw on the server. It reads the ids only, so a unit test can call it.
     *
     * @param id an entity type id
     */
    static boolean isDinosaurId(Identifier id) {
        if (id.equals(EntityInit.DINOSAUR_PART.getId())) {
            return false;
        }
        for (RegistrySupplier<EntityType<?>> entry : EntityInit.ENTITIES) {
            if (entry.getId().equals(id)) {
                return true;
            }
        }
        return false;
    }

    private static List<String> variantsOf(SpeciesData.Look look) {
        if (look.variants().isEmpty()) {
            return List.of(VariantLayer.OWN_SET);
        }
        List<String> ids = new ArrayList<>(look.variants().size());
        for (SpeciesData.Variant variant : look.variants()) {
            ids.add(variant.id());
        }
        return ids;
    }

    private static List<ColourLayer> colourLayersOf(SpeciesData.Look look) {
        List<ColourLayer> layers = new ArrayList<>(look.palettes().size());
        for (Palette.Layer layer : look.palettes()) {
            layers.add(new ColourLayer(layer.key(), layer.sex().orElse(null)));
        }
        return layers;
    }

    /**
     * Returns true when {@code id} is a variant of the species: one of {@link #variants}. The own
     * set ({@link VariantLayer#OWN_SET}) is one only for a species that lists no variant.
     *
     * @param id a variant id
     */
    public boolean hasVariant(String id) {
        return this.variants.contains(id);
    }

    /**
     * Returns true when {@code key} is a colour layer of the species for an animal of the gender
     * choice; for Random, of either sex.
     *
     * @param key the variant and layer
     * @param choice the genome's gender choice
     */
    public boolean isColourLayer(VariantLayer key, GenderChoice choice) {
        for (ColourLayer layer : this.colourLayers) {
            if (layer.key().equals(key) && layer.isFor(choice)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Returns the first colour layer of {@code variant} for {@code sex} in the order of the species
     * file that is not the base: the second layer of the donor swatches when the genome has no
     * layer picks ({@link EditRules#donorSwatchLayers}).
     *
     * @param variant the variant id
     * @param sex the sex
     * @return the layer, or null when the variant has no colour layer but the base for that sex
     */
    public @Nullable VariantLayer firstLayerAfterBase(String variant, Gender sex) {
        for (ColourLayer layer : this.colourLayers) {
            VariantLayer key = layer.key();
            if (key.variant().equals(variant)
                    && !BASE_LAYER.equals(key.layer())
                    && (layer.sex() == null || layer.sex() == sex)) {
                return key;
            }
        }
        return null;
    }

    /**
     * One colour layer of the species.
     *
     * @param key the variant and layer
     * @param sex the sex whose animals have the layer; null for both
     */
    public record ColourLayer(VariantLayer key, @Nullable Gender sex) {
        /**
         * Checks the key.
         *
         * @throws NullPointerException if the key is null
         */
        public ColourLayer {
            Objects.requireNonNull(key, "key");
        }

        /** Returns true when an animal of the gender choice has the layer; Random: either sex. */
        boolean isFor(GenderChoice choice) {
            return switch (choice) {
                case RANDOM -> true;
                case MALE -> sex == null || sex == Gender.MALE;
                case FEMALE -> sex == null || sex == Gender.FEMALE;
            };
        }
    }
}
