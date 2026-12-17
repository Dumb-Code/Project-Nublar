package net.dumbcode.projectnublar.api.dinosaur;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.axolotl.Axolotl;
import net.minecraft.world.entity.animal.cow.MushroomCow;
import net.minecraft.world.entity.animal.equine.Horse;
import net.minecraft.world.entity.animal.equine.Llama;
import net.minecraft.world.entity.animal.equine.Markings;
import net.minecraft.world.entity.animal.equine.Variant;
import net.minecraft.world.entity.animal.parrot.Parrot;
import net.minecraft.world.entity.animal.rabbit.Rabbit;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.component.TypedEntityData;
import org.jetbrains.annotations.Nullable;

/**
 * The variants of the thirteen vanilla animals whose DNA is kept apart by variant.
 *
 * <p>A variant id is saved on samples, drives and genomes. Its form depends on the animal:
 *
 * <ul>
 *   <li>A registry id ({@code minecraft:pale}), so a data pack's own variants count too: the wolf
 *       ({@code WolfVariants}), cat ({@code CatVariants}), cow ({@code CowVariants}), pig ({@code
 *       PigVariants}), chicken ({@code ChickenVariants}) and frog ({@code FrogVariants}).
 *   <li>A serialized name ({@code red_blue}): the parrot ({@code Parrot.Variant}), axolotl ({@code
 *       Axolotl.Variant}), rabbit ({@code Rabbit.Variant}), mooshroom ({@code
 *       MushroomCow.Variant}), llama ({@code Llama.Variant}) and sheep (the {@code DyeColor} of its
 *       wool, only for {@link #NATURAL_WOOL}).
 *   <li>A coat ({@code chestnut}), or a coat and a marking ({@code chestnut.white_dots}): the horse
 *       ({@code equine.Variant} and {@code equine.Markings}).
 * </ul>
 *
 * <p>A chest, a carpet, armour and a shorn coat are never part of a variant.
 */
public final class AnimalVariants {
    /**
     * The wool colours that a sheep spawns with, in the game's order. Any other colour is a dye, so
     * it is no variant. The game has them only as code, in {@code SheepColorSpawnRules}.
     */
    public static final List<DyeColor> NATURAL_WOOL =
            List.of(
                    DyeColor.WHITE,
                    DyeColor.PINK,
                    DyeColor.GRAY,
                    DyeColor.LIGHT_GRAY,
                    DyeColor.BROWN,
                    DyeColor.BLACK);

    private static final char MARKING_SEPARATOR = '.';

    private static final Map<EntityType<?>, Source> SOURCES =
            Map.ofEntries(
                    Map.entry(
                            EntityTypes.WOLF,
                            new Registered<>(Registries.WOLF_VARIANT, DataComponents.WOLF_VARIANT)),
                    Map.entry(
                            EntityTypes.CAT,
                            new Registered<>(Registries.CAT_VARIANT, DataComponents.CAT_VARIANT)),
                    Map.entry(
                            EntityTypes.COW,
                            new Registered<>(Registries.COW_VARIANT, DataComponents.COW_VARIANT)),
                    Map.entry(
                            EntityTypes.PIG,
                            new Registered<>(Registries.PIG_VARIANT, DataComponents.PIG_VARIANT)),
                    Map.entry(
                            EntityTypes.CHICKEN,
                            new Registered<>(
                                    Registries.CHICKEN_VARIANT, DataComponents.CHICKEN_VARIANT)),
                    Map.entry(
                            EntityTypes.FROG,
                            new Registered<>(Registries.FROG_VARIANT, DataComponents.FROG_VARIANT)),
                    Map.entry(
                            EntityTypes.PARROT,
                            new Named<>(
                                    DataComponents.PARROT_VARIANT,
                                    List.of(Parrot.Variant.values()))),
                    Map.entry(
                            EntityTypes.AXOLOTL,
                            new Named<>(
                                    DataComponents.AXOLOTL_VARIANT,
                                    List.of(Axolotl.Variant.values()))),
                    Map.entry(
                            EntityTypes.RABBIT,
                            new Named<>(
                                    DataComponents.RABBIT_VARIANT,
                                    List.of(Rabbit.Variant.values()))),
                    Map.entry(
                            EntityTypes.MOOSHROOM,
                            new Named<>(
                                    DataComponents.MOOSHROOM_VARIANT,
                                    List.of(MushroomCow.Variant.values()))),
                    Map.entry(
                            EntityTypes.LLAMA,
                            new Named<>(
                                    DataComponents.LLAMA_VARIANT, List.of(Llama.Variant.values()))),
                    Map.entry(
                            EntityTypes.SHEEP,
                            new Named<>(DataComponents.SHEEP_COLOR, NATURAL_WOOL)),
                    Map.entry(EntityTypes.HORSE, new HorseCoats()));

    private AnimalVariants() {
        throw new AssertionError("No instances");
    }

    /**
     * Returns the variant id of the animal, or null for an animal with no variant and for a sheep
     * with dyed wool. A trader llama has the coat of a llama.
     */
    public static @Nullable String of(Entity animal) {
        Source source = sourceOf(animal);
        return source == null ? null : source.of(animal);
    }

    /**
     * Returns every variant id of the type, in the game's order. The list is empty for a type with
     * no variant, and for the trader llama: its samples are llama samples.
     */
    public static List<String> all(EntityType<?> type, HolderLookup.Provider registries) {
        Source source = SOURCES.get(type);
        return source == null ? List.of() : source.all(registries);
    }

    /**
     * Gives the animal the variant. An id that the animal's type does not have changes nothing. A
     * horse without a marking in its id loses the marking that it had.
     */
    public static void apply(
            LivingEntity animal, String variant, HolderLookup.Provider registries) {
        Source source = sourceOf(animal);
        if (source != null) {
            source.apply(animal, variant, registries);
        }
    }

    /**
     * Returns the gene-data coat of a variant id: the path of a registry id, also when a data pack
     * has a dot in it, and for a horse the part before the dot.
     */
    public static String coatKey(String variant) {
        int namespace = variant.indexOf(Identifier.NAMESPACE_SEPARATOR);
        if (namespace >= 0) {
            return variant.substring(namespace + 1);
        }
        int marking = variant.indexOf(MARKING_SEPARATOR);
        return marking < 0 ? variant : variant.substring(0, marking);
    }

    private static @Nullable Source sourceOf(Entity animal) {
        EntityType<?> type = animal.getType();
        return SOURCES.get(type == EntityTypes.TRADER_LLAMA ? EntityTypes.LLAMA : type);
    }

    /** Where the game keeps the variants of one animal. */
    private sealed interface Source {
        @Nullable
        String of(Entity animal);

        List<String> all(HolderLookup.Provider registries);

        void apply(LivingEntity animal, String variant, HolderLookup.Provider registries);
    }

    /** Variants that data packs define: the id is the registry id. */
    private record Registered<T>(
            ResourceKey<Registry<T>> registry, DataComponentType<Holder<T>> component)
            implements Source {
        @Override
        public @Nullable String of(Entity animal) {
            Holder<T> variant = animal.get(component);
            return variant == null ? null : variant.getRegisteredName();
        }

        @Override
        public List<String> all(HolderLookup.Provider registries) {
            return registries
                    .lookupOrThrow(registry)
                    .listElementIds()
                    .map(key -> key.identifier().toString())
                    .toList();
        }

        @Override
        public void apply(LivingEntity animal, String variant, HolderLookup.Provider registries) {
            Identifier id = Identifier.tryParse(variant);
            if (id != null) {
                registries
                        .lookupOrThrow(registry)
                        .get(ResourceKey.create(registry, id))
                        .ifPresent(holder -> animal.setComponent(component, holder));
            }
        }
    }

    /**
     * Variants that the game's code lists: the id is the serialized name. A look outside the list
     * is no variant.
     */
    private record Named<T extends StringRepresentable>(
            DataComponentType<T> component, List<T> variants) implements Source {
        @Override
        public @Nullable String of(Entity animal) {
            T variant = animal.get(component);
            return variant != null && variants.contains(variant)
                    ? variant.getSerializedName()
                    : null;
        }

        @Override
        public List<String> all(HolderLookup.Provider registries) {
            return variants.stream().map(StringRepresentable::getSerializedName).toList();
        }

        @Override
        public void apply(LivingEntity animal, String variant, HolderLookup.Provider registries) {
            for (T candidate : variants) {
                if (candidate.getSerializedName().equals(variant)) {
                    animal.setComponent(component, candidate);
                }
            }
        }
    }

    /** The coats of a horse, each with every marking; a horse with no marking has the coat only. */
    private record HorseCoats() implements Source {
        /** The horse's saved number: the coat in the low byte, the marking in the next one. */
        private static final String SAVED_LOOK = "Variant";

        private static final int MARKING_SHIFT = 8;

        @Override
        public @Nullable String of(Entity animal) {
            return animal instanceof Horse horse
                    ? id(horse.getVariant(), horse.getMarkings())
                    : null;
        }

        @Override
        public List<String> all(HolderLookup.Provider registries) {
            List<String> ids = new ArrayList<>();
            for (Variant coat : Variant.values()) {
                for (Markings marking : Markings.values()) {
                    ids.add(id(coat, marking));
                }
            }
            return List.copyOf(ids);
        }

        @Override
        public void apply(LivingEntity animal, String variant, HolderLookup.Provider registries) {
            for (Variant coat : Variant.values()) {
                for (Markings marking : Markings.values()) {
                    if (id(coat, marking).equals(variant)) {
                        wear(animal, coat, marking);
                    }
                }
            }
        }

        /**
         * Loads the look into the horse as a spawn egg's entity data does: the game has no public
         * setter for a marking.
         */
        private static void wear(LivingEntity horse, Variant coat, Markings marking) {
            CompoundTag look = new CompoundTag();
            look.putInt(SAVED_LOOK, coat.getId() | marking.getId() << MARKING_SHIFT);
            TypedEntityData.of(horse.getType(), look).loadInto(horse);
        }

        private static String id(Variant coat, Markings marking) {
            return marking == Markings.NONE
                    ? coat.getSerializedName()
                    : coat.getSerializedName()
                            + MARKING_SEPARATOR
                            + marking.name().toLowerCase(Locale.ROOT);
        }
    }
}
