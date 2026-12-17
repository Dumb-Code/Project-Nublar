package net.dumbcode.projectnublar.gametest;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import net.dumbcode.projectnublar.api.dinosaur.AnimalVariants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BiomeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.axolotl.Axolotl;
import net.minecraft.world.entity.animal.cow.MushroomCow;
import net.minecraft.world.entity.animal.equine.Llama;
import net.minecraft.world.entity.animal.equine.Markings;
import net.minecraft.world.entity.animal.equine.Variant;
import net.minecraft.world.entity.animal.parrot.Parrot;
import net.minecraft.world.entity.animal.rabbit.Rabbit;
import net.minecraft.world.entity.animal.sheep.SheepColorSpawnRules;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;

/**
 * The variant lists of {@link AnimalVariants} against the game's own registries and constants. The
 * expected lists are built here, so a variant that an update adds or removes fails the counts.
 */
public final class AnimalVariantsGameTests {
    private static final BlockPos SPAWN_POS = new BlockPos(3, 2, 3);

    /** Enough sheep to meet a pink one, about 1 in 600. */
    private static final int SHEEP_PER_BIOME = 10_000;

    private static final long SPAWN_SEED = 1L;

    private AnimalVariantsGameTests() {
        throw new AssertionError("No instances");
    }

    /** Each animal lists every variant of the game once; other animals list none. */
    public static void theVariantListsMatchTheGame(GameTestHelper helper) {
        assertList(helper, EntityTypes.WOLF, 9, registered(helper, Registries.WOLF_VARIANT));
        assertList(helper, EntityTypes.CAT, 11, registered(helper, Registries.CAT_VARIANT));
        assertList(helper, EntityTypes.COW, 3, registered(helper, Registries.COW_VARIANT));
        assertList(helper, EntityTypes.PIG, 3, registered(helper, Registries.PIG_VARIANT));
        assertList(helper, EntityTypes.CHICKEN, 3, registered(helper, Registries.CHICKEN_VARIANT));
        assertList(helper, EntityTypes.FROG, 3, registered(helper, Registries.FROG_VARIANT));
        assertList(helper, EntityTypes.AXOLOTL, 5, named(Axolotl.Variant.values()));
        assertList(helper, EntityTypes.PARROT, 5, named(Parrot.Variant.values()));
        assertList(helper, EntityTypes.RABBIT, 7, named(Rabbit.Variant.values()));
        assertList(helper, EntityTypes.MOOSHROOM, 2, named(MushroomCow.Variant.values()));
        assertList(helper, EntityTypes.SHEEP, 6, spawnedWool(helper));
        assertList(helper, EntityTypes.LLAMA, 4, named(Llama.Variant.values()));

        List<String> horses = new ArrayList<>();
        for (String coat : named(Variant.values())) {
            for (Markings marking : Markings.values()) {
                horses.add(
                        marking == Markings.NONE
                                ? coat
                                : coat + "." + marking.name().toLowerCase(Locale.ROOT));
            }
        }
        assertList(helper, EntityTypes.HORSE, 35, horses);

        assertList(helper, EntityTypes.DONKEY, 0, List.of());
        assertList(helper, EntityTypes.TRADER_LLAMA, 0, List.of());
        assertList(helper, EntityTypes.TROPICAL_FISH, 0, List.of());
        helper.succeed();
    }

    private static void assertList(
            GameTestHelper helper, EntityType<?> type, int count, List<String> expected) {
        helper.assertValueEqual(expected.size(), count, "variants in the game of " + type);
        helper.assertValueEqual(
                AnimalVariants.all(type, helper.getLevel().registryAccess()),
                expected,
                "listed variants of " + type);
    }

    private static <T> List<String> registered(
            GameTestHelper helper, ResourceKey<Registry<T>> registry) {
        return helper.getLevel()
                .registryAccess()
                .lookupOrThrow(registry)
                .listElements()
                .map(variant -> variant.key().identifier().toString())
                .toList();
    }

    /** The wool colours of many sheep that spawn in a temperate, a warm and a cold biome. */
    private static List<String> spawnedWool(GameTestHelper helper) {
        var biomes = helper.getLevel().registryAccess().lookupOrThrow(Registries.BIOME);
        Holder<Biome> warm = biomes.getOrThrow(Biomes.DESERT);
        Holder<Biome> cold = biomes.getOrThrow(Biomes.SNOWY_PLAINS);
        helper.assertTrue(
                warm.is(BiomeTags.SPAWNS_WARM_VARIANT_FARM_ANIMALS), "the desert is not warm");
        helper.assertTrue(
                cold.is(BiomeTags.SPAWNS_COLD_VARIANT_FARM_ANIMALS), "snowy plains are not cold");

        RandomSource random = RandomSource.create(SPAWN_SEED);
        Set<DyeColor> wool = EnumSet.noneOf(DyeColor.class);
        for (Holder<Biome> biome : List.of(biomes.getOrThrow(Biomes.PLAINS), warm, cold)) {
            for (int sheep = 0; sheep < SHEEP_PER_BIOME; sheep++) {
                wool.add(SheepColorSpawnRules.getSheepColor(biome, random));
            }
        }
        return named(wool.toArray(DyeColor[]::new));
    }

    private static List<String> named(StringRepresentable[] variants) {
        return Arrays.stream(variants).map(StringRepresentable::getSerializedName).toList();
    }

    /** An animal wears each variant that it is given, and an unknown id leaves it as it is. */
    public static void anAnimalWearsTheVariantThatItIsGiven(GameTestHelper helper) {
        var registries = helper.getLevel().registryAccess();
        Map<EntityType<? extends LivingEntity>, String> last =
                Map.of(
                        EntityTypes.WOLF, "minecraft:striped",
                        EntityTypes.SHEEP, "black",
                        EntityTypes.HORSE, "dark_brown.black_dots",
                        EntityTypes.TRADER_LLAMA, "gray");
        last.forEach((type, variant) -> {
            LivingEntity animal = helper.spawn(type, SPAWN_POS);
            AnimalVariants.apply(animal, variant, registries);
            helper.assertValueEqual(AnimalVariants.of(animal), variant, "look of " + type);
            for (String unknown : List.of("minecraft:no_such_variant", "Not An Id", "", "blue")) {
                AnimalVariants.apply(animal, unknown, registries);
                helper.assertValueEqual(
                        AnimalVariants.of(animal), variant, type + " after " + unknown);
            }
        });
        helper.succeed();
    }
}
