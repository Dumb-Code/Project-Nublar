package net.dumbcode.projectnublar.api.dinosaur;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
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
 * entry, so they are not colour layers; they come from the layer table that the client draws from
 * ({@link SpeciesLayers}), by variant and sex.
 *
 * @param dinosaur whether the species is a dinosaur of the mod; false for no species
 * @param noDonorJump whether the species takes no jump ({@link DonorEffects#NO_DONOR_JUMP}, D575)
 * @param hornLists whether the species has the horn set and horn colour lists: the Triceratops
 *     (D571)
 * @param variants the species' variant ids ({@code look.variants}); {@link VariantLayer#OWN_SET}
 *     alone for a species that lists none
 * @param colourLayers the species' colour layers with their sex, in the order of its file
 * @param lookLists the ids that the horn and special gene lists offer ({@link
 *     EditRules#lookEntries}): the horn sets and horn colours of {@link HornLook} for the
 *     Triceratops, and no special gene until F2.7 fills that list (decision 12)
 * @param detailLayers the species' detail layers by variant and sex ({@link
 *     SpeciesLayers.Kind#DETAIL}): the layers that keep the artist's colour, horn layers too
 * @param colourUnits the colour units of each sex ({@link ColourUnits#of}), of every variant, in
 *     roll order: the rules of two layers of one shade and of linked layers read them ({@link
 *     ApplyColours}). None on a client, which has no palettes: the server decides there
 * @param namedVariants the species' named variants ({@code look.named_variants}, D800), in file
 *     order. The server has their genes as written; a client has them as the animal gets them, from
 *     the Edit tab's view
 * @param variantData the species' {@code look.variants} entries, in file order; empty for a species
 *     that lists none
 */
public record BaseSpecies(
        boolean dinosaur,
        boolean noDonorJump,
        boolean hornLists,
        List<String> variants,
        List<ColourLayer> colourLayers,
        LookLists lookLists,
        List<DetailLayer> detailLayers,
        Map<Gender, List<ColourUnits.Unit>> colourUnits,
        List<NamedVariant> namedVariants,
        List<SpeciesData.Variant> variantData) {
    /** No species, or one that is not a dinosaur of the mod: the check refuses its wish. */
    public static final BaseSpecies NOT_A_DINOSAUR =
            new BaseSpecies(false, false, false, List.of(VariantLayer.OWN_SET), List.of());

    /** The layer name of the base pass, the first layer of every variant. */
    public static final String BASE_LAYER = "base";

    /**
     * Copies the lists and the map, and checks them.
     *
     * @throws NullPointerException if a list, the map, an entry or the look lists are null
     * @throws IllegalArgumentException if there is no variant
     */
    public BaseSpecies {
        variants = List.copyOf(variants);
        colourLayers = List.copyOf(colourLayers);
        Objects.requireNonNull(lookLists, "lookLists");
        detailLayers = List.copyOf(detailLayers);
        colourUnits =
                colourUnits.entrySet().stream()
                        .collect(
                                Collectors.toUnmodifiableMap(
                                        Map.Entry::getKey, units -> List.copyOf(units.getValue())));
        namedVariants = List.copyOf(namedVariants);
        variantData = List.copyOf(variantData);
        if (variants.isEmpty()) {
            throw new IllegalArgumentException("a species has at least its own set as a variant");
        }
    }

    /**
     * Makes the facts of a species with no named variant and no {@code look.variants} entry.
     *
     * @param dinosaur whether the species is a dinosaur of the mod
     * @param noDonorJump whether the species takes no jump
     * @param hornLists whether the species has the horn set and horn colour lists
     * @param variants the species' variant ids
     * @param colourLayers the species' colour layers with their sex
     * @param lookLists the ids that the horn and special gene lists offer
     * @param detailLayers the species' detail layers by variant and sex
     * @param colourUnits the colour units of each sex
     * @throws NullPointerException if a list, the map, an entry or the look lists are null
     * @throws IllegalArgumentException if there is no variant
     */
    public BaseSpecies(
            boolean dinosaur,
            boolean noDonorJump,
            boolean hornLists,
            List<String> variants,
            List<ColourLayer> colourLayers,
            LookLists lookLists,
            List<DetailLayer> detailLayers,
            Map<Gender, List<ColourUnits.Unit>> colourUnits) {
        this(
                dinosaur,
                noDonorJump,
                hornLists,
                variants,
                colourLayers,
                lookLists,
                detailLayers,
                colourUnits,
                List.of(),
                List.of());
    }

    /**
     * Makes the facts of a species with no colour unit, as a client knows it.
     *
     * @param dinosaur whether the species is a dinosaur of the mod
     * @param noDonorJump whether the species takes no jump
     * @param hornLists whether the species has the horn set and horn colour lists
     * @param variants the species' variant ids
     * @param colourLayers the species' colour layers with their sex
     * @param lookLists the ids that the horn and special gene lists offer
     * @param detailLayers the species' detail layers by variant and sex
     * @throws NullPointerException if a list, an entry or the look lists are null
     * @throws IllegalArgumentException if there is no variant
     */
    public BaseSpecies(
            boolean dinosaur,
            boolean noDonorJump,
            boolean hornLists,
            List<String> variants,
            List<ColourLayer> colourLayers,
            LookLists lookLists,
            List<DetailLayer> detailLayers) {
        this(
                dinosaur,
                noDonorJump,
                hornLists,
                variants,
                colourLayers,
                lookLists,
                detailLayers,
                Map.of());
    }

    /**
     * Makes the facts of a species with no detail layer.
     *
     * @param dinosaur whether the species is a dinosaur of the mod
     * @param noDonorJump whether the species takes no jump
     * @param hornLists whether the species has the horn set and horn colour lists
     * @param variants the species' variant ids
     * @param colourLayers the species' colour layers with their sex
     * @param lookLists the ids that the horn and special gene lists offer
     * @throws NullPointerException if a list, an entry or the look lists are null
     * @throws IllegalArgumentException if there is no variant
     */
    public BaseSpecies(
            boolean dinosaur,
            boolean noDonorJump,
            boolean hornLists,
            List<String> variants,
            List<ColourLayer> colourLayers,
            LookLists lookLists) {
        this(dinosaur, noDonorJump, hornLists, variants, colourLayers, lookLists, List.of());
    }

    /**
     * Makes the facts of a species whose horn and special gene lists offer nothing ({@link
     * LookLists#NONE}) and that has no detail layer.
     *
     * @param dinosaur whether the species is a dinosaur of the mod
     * @param noDonorJump whether the species takes no jump
     * @param hornLists whether the species has the horn set and horn colour lists
     * @param variants the species' variant ids
     * @param colourLayers the species' colour layers with their sex
     * @throws NullPointerException if a list or an entry is null
     * @throws IllegalArgumentException if there is no variant
     */
    public BaseSpecies(
            boolean dinosaur,
            boolean noDonorJump,
            boolean hornLists,
            List<String> variants,
            List<ColourLayer> colourLayers) {
        this(dinosaur, noDonorJump, hornLists, variants, colourLayers, LookLists.NONE);
    }

    /**
     * Returns the facts of {@code type}: whether it is a dinosaur of the mod, the {@code
     * no_donor_jump} tag, the horn lists and, for a dinosaur, the variants, named variants, colour
     * layers and colour units of its species record and the detail layers of those variants in the
     * layer table. Needs the loaded tags and, for a dinosaur, the loaded species records.
     *
     * @param type the base species; null for a wish with none
     * @param species the species record of a dinosaur, as the server holds it
     * @return the facts; {@link #NOT_A_DINOSAUR} for no species or one that is not a dinosaur, and
     *     then {@code species} is not called
     */
    public static BaseSpecies of(
            @Nullable EntityType<?> type, Function<EntityType<?>, SpeciesData> species) {
        Objects.requireNonNull(species, "species");
        if (!DefaultBase.isDinosaur(type)) {
            return NOT_A_DINOSAUR;
        }
        return ofLook(
                BuiltInRegistries.ENTITY_TYPE.getKey(type),
                DonorEffects.noDonorJump(type),
                species.apply(type).look());
    }

    /**
     * Returns the facts that the server has of a dinosaur.
     *
     * @param id the species' entity type id
     * @param noDonorJump whether the species takes no jump
     * @param look the species record's look
     */
    static BaseSpecies ofLook(Identifier id, boolean noDonorJump, SpeciesData.Look look) {
        boolean horns = hasHorns(id);
        List<String> variants = idsOf(look.variants());
        return new BaseSpecies(
                true,
                noDonorJump,
                horns,
                variants,
                colourLayersOf(look),
                lookListsOf(horns),
                detailLayersOf(id, variants),
                colourUnitsOf(look),
                look.namedVariants(),
                look.variants());
    }

    /**
     * Returns the facts on a client that has no view of the Edit tab: the species has only its own
     * set and no named variant.
     *
     * @param type the base type or null when none is picked
     * @param projection the server projection or null before sync or for a missing record
     * @return the facts for the screen's check
     */
    public static BaseSpecies of(
            @Nullable EntityType<?> type, @Nullable SpeciesProjection projection) {
        return of(type, projection, List.of(), List.of());
    }

    /**
     * Returns the same facts on a client, using the synced palettes, tag and entity id, the detail
     * layers of the layer table, and the variants that the Edit tab's view gives.
     *
     * @param type the base type or null when none is picked
     * @param projection the server projection or null before sync or for a missing record
     * @param variants the species' {@code look.variants} entries; empty for only the own set
     * @param namedVariants the species' named variants
     * @return the facts for the screen's check
     */
    public static BaseSpecies of(
            @Nullable EntityType<?> type,
            @Nullable SpeciesProjection projection,
            List<SpeciesData.Variant> variants,
            List<NamedVariant> namedVariants) {
        if (!DefaultBase.isDinosaur(type)) {
            return NOT_A_DINOSAUR;
        }
        return ofProjection(
                EntityType.getKey(type),
                DonorEffects.noDonorJump(type),
                projection,
                variants,
                namedVariants);
    }

    /**
     * Returns the facts that a client has of a dinosaur.
     *
     * @param id the species' entity type id
     * @param noDonorJump whether the species takes no jump
     * @param projection the server projection or null before sync or for a missing record
     * @param variants the species' {@code look.variants} entries
     * @param namedVariants the species' named variants
     */
    static BaseSpecies ofProjection(
            Identifier id,
            boolean noDonorJump,
            @Nullable SpeciesProjection projection,
            List<SpeciesData.Variant> variants,
            List<NamedVariant> namedVariants) {
        List<ColourLayer> layers = new ArrayList<>();
        if (projection != null) {
            for (SpeciesProjection.LayerMedian layer : projection.layers()) {
                layers.add(new ColourLayer(layer.layer(), layer.sex()));
            }
        }
        boolean horns = hasHorns(id);
        List<String> variantIds = idsOf(variants);
        return new BaseSpecies(
                true,
                noDonorJump,
                horns,
                variantIds,
                layers,
                lookListsOf(horns),
                detailLayersOf(id, variantIds),
                Map.of(),
                namedVariants,
                variants);
    }

    /**
     * Returns whether the id names a dinosaur registration. Unlike the live type check this also
     * works before the loader binds the suppliers, including in unit tests.
     *
     * @param id an entity type id
     */
    static boolean isDinosaurId(Identifier id) {
        for (var entry : EntityInit.DINOSAURS) {
            if (entry.getId().equals(id)) {
                return true;
            }
        }
        return false;
    }

    /** Returns whether the species has horn sets and horn colours: the Triceratops (D571). */
    private static boolean hasHorns(Identifier species) {
        return EntityInit.TRICERATOPS.getId().equals(species);
    }

    private static LookLists lookListsOf(boolean horns) {
        return horns ? HornLook.lookLists() : LookLists.NONE;
    }

    /** Returns the ids of the variants; the own set alone for a species that lists none. */
    private static List<String> idsOf(List<SpeciesData.Variant> variants) {
        if (variants.isEmpty()) {
            return List.of(VariantLayer.OWN_SET);
        }
        List<String> ids = new ArrayList<>(variants.size());
        for (SpeciesData.Variant variant : variants) {
            ids.add(variant.id());
        }
        return ids;
    }

    /**
     * Returns the colour layers of a species record: its {@code look.palettes} entries, each with
     * its sex, in the order of its file.
     *
     * @param look the species record's look
     * @return the layers, a new list
     */
    static List<ColourLayer> colourLayersOf(SpeciesData.Look look) {
        List<ColourLayer> layers = new ArrayList<>(look.palettes().size());
        for (Palette.Layer layer : look.palettes()) {
            layers.add(new ColourLayer(layer.key(), layer.sex().orElse(null)));
        }
        return layers;
    }

    /**
     * Returns the detail layers of the variants of a species in the layer table ({@link
     * SpeciesLayers}), variant by variant and sex by sex.
     *
     * @param species the species' entity type id
     * @param variants the species' variant ids
     * @return the layers, a new list; empty for a species or variant that the table does not hold
     */
    static List<DetailLayer> detailLayersOf(Identifier species, List<String> variants) {
        List<DetailLayer> layers = new ArrayList<>();
        for (String variant : variants) {
            for (Gender sex : Gender.values()) {
                for (SpeciesLayers.Layer layer : SpeciesLayers.of(species, variant, sex)) {
                    if (layer.kind() == SpeciesLayers.Kind.DETAIL) {
                        layers.add(new DetailLayer(new VariantLayer(variant, layer.name()), sex));
                    }
                }
            }
        }
        return layers;
    }

    /**
     * Returns the colour units of a species record for each sex: those of each variant that its
     * {@code look.palettes} name, variant by variant.
     *
     * @param look the species record's look; it breaks no rule of {@link SpeciesValidation}
     * @return the units of each sex, a new map
     */
    static Map<Gender, List<ColourUnits.Unit>> colourUnitsOf(SpeciesData.Look look) {
        Set<String> variants = new LinkedHashSet<>();
        for (Palette.Layer layer : look.palettes()) {
            variants.add(layer.key().variant());
        }
        Map<Gender, List<ColourUnits.Unit>> units = new EnumMap<>(Gender.class);
        for (Gender sex : Gender.values()) {
            List<ColourUnits.Unit> ofSex = new ArrayList<>();
            for (String variant : variants) {
                ofSex.addAll(ColourUnits.of(look, variant, sex));
            }
            units.put(sex, ofSex);
        }
        return units;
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
     * Returns true when {@code key} is a detail layer of the species for an animal of the gender
     * choice; for Random, of either sex.
     *
     * @param key the variant and layer
     * @param choice the genome's gender choice
     */
    public boolean isDetailLayer(VariantLayer key, GenderChoice choice) {
        for (DetailLayer layer : this.detailLayers) {
            if (layer.key().equals(key) && isFor(layer.sex(), choice)) {
                return true;
            }
        }
        return false;
    }

    /** Returns true when an animal of the gender choice has a layer of {@code sex}; null: both. */
    private static boolean isFor(@Nullable Gender sex, GenderChoice choice) {
        return switch (choice) {
            case RANDOM -> true;
            case MALE -> sex == null || sex == Gender.MALE;
            case FEMALE -> sex == null || sex == Gender.FEMALE;
        };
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
            return BaseSpecies.isFor(sex, choice);
        }
    }

    /**
     * One detail layer of the species: a layer that keeps the artist's colour, such as the eyes or
     * a horn layer.
     *
     * @param key the variant and layer
     * @param sex the sex whose animals have the layer
     */
    public record DetailLayer(VariantLayer key, Gender sex) {
        /**
         * Checks the layer.
         *
         * @throws NullPointerException if the key or the sex is null
         */
        public DetailLayer {
            Objects.requireNonNull(key, "key");
            Objects.requireNonNull(sex, "sex");
        }
    }

    /**
     * The ids that the Edit tab's horn set, horn colour and special gene lists offer for the
     * species; the screen lists them and the check refuses any other pick ({@link
     * EditRules#lookEntries}).
     *
     * @param hornSets the Triceratops horn sets (D571)
     * @param hornColours the Triceratops horn colours (D571)
     * @param specialGenes the special genes
     */
    public record LookLists(
            List<String> hornSets, List<String> hornColours, List<String> specialGenes) {
        /** No list offers anything: the lists of a species with no horns, until F2.7. */
        public static final LookLists NONE = new LookLists(List.of(), List.of(), List.of());

        /**
         * Copies the lists.
         *
         * @throws NullPointerException if a list or an entry is null
         */
        public LookLists {
            hornSets = List.copyOf(hornSets);
            hornColours = List.copyOf(hornColours);
            specialGenes = List.copyOf(specialGenes);
        }
    }
}
