package net.dumbcode.projectnublar.gametest;

import net.dumbcode.projectnublar.api.fossil.BiomeGroup;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.biome.Biome;
import org.jetbrains.annotations.Nullable;

/** Server tests for fossil data and placement. */
public final class FossilGameTests {
    private FossilGameTests() {
        throw new AssertionError("No instances");
    }

    /** Checks that the server loaded at least one biome into each fossil group. */
    public static void everyBiomeGroupHoldsABiome(GameTestHelper helper) {
        var biomes = helper.getLevel().registryAccess().lookupOrThrow(Registries.BIOME);
        for (BiomeGroup group : BiomeGroup.values()) {
            helper.assertTrue(biomes.getTagOrEmpty(group.tag()).iterator().hasNext(),
                    "Empty fossil biome tag " + group.tag().location());
        }
        helper.succeed();
    }

    /** Checks the required vanilla members, the exclusions and an unlisted biome. */
    public static void vanillaBiomesResolveToTheSpecGroups(GameTestHelper helper) {
        var biomes = helper.getLevel().registryAccess().lookupOrThrow(Registries.BIOME);
        assertGroup(helper, biomes, BiomeGroup.DESERT, "desert");
        assertGroup(helper, biomes, BiomeGroup.BADLANDS, "badlands", "eroded_badlands",
                "wooded_badlands");
        assertGroup(helper, biomes, BiomeGroup.PLAINS, "plains", "sunflower_plains");
        assertGroup(helper, biomes, BiomeGroup.FOREST, "forest", "flower_forest", "birch_forest",
                "old_growth_birch_forest", "dark_forest", "pale_garden");
        assertGroup(helper, biomes, BiomeGroup.TAIGA, "taiga", "old_growth_pine_taiga",
                "old_growth_spruce_taiga");
        assertGroup(helper, biomes, BiomeGroup.HILLS, "windswept_hills", "windswept_gravelly_hills",
                "windswept_forest", "meadow", "cherry_grove", "stony_peaks");
        assertGroup(helper, biomes, BiomeGroup.SWAMP, "swamp", "mangrove_swamp");
        assertGroup(helper, biomes, BiomeGroup.RIVER, "river");
        assertGroup(helper, biomes, BiomeGroup.CAVES, "dripstone_caves", "lush_caves");
        assertGroup(helper, biomes, null, "jungle", "savanna", "ocean", "beach", "snowy_plains",
                "ice_spikes", "snowy_taiga", "grove", "snowy_slopes", "jagged_peaks",
                "frozen_peaks", "frozen_river", "stony_shore", "mushroom_fields", "deep_dark",
                "sulfur_caves", "the_void");
        helper.succeed();
    }

    private static void assertGroup(GameTestHelper helper, Registry<Biome> biomes,
                                    @Nullable BiomeGroup expected, String... names) {
        for (String name : names) {
            Identifier id = Identifier.withDefaultNamespace(name);
            var biome = biomes.get(id).orElseThrow(
                    () -> new IllegalStateException("Missing biome " + id));
            BiomeGroup actual = BiomeGroup.of(biome);
            helper.assertTrue(actual == expected,
                    name + ": expected " + expected + ", got " + actual);
        }
    }
}
