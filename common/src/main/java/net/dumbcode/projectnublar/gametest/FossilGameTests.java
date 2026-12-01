package net.dumbcode.projectnublar.gametest;

import java.util.List;
import net.dumbcode.projectnublar.api.fossil.AmberOrigin;
import net.dumbcode.projectnublar.api.fossil.BiomeGroup;
import net.dumbcode.projectnublar.api.fossil.DepthBand;
import net.dumbcode.projectnublar.api.fossil.FossilBase;
import net.dumbcode.projectnublar.block.AmberOreBlock;
import net.dumbcode.projectnublar.registry.DataComponentInit;
import net.dumbcode.projectnublar.registry.FossilBlocks;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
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

    /** Checks ordinary amber loot and the block state preserved by Silk Touch. */
    public static void amberOreDropsAmberWithItsOrigin(GameTestHelper helper) {
        for (FossilBase base : FossilBase.values()) {
            Block ore = FossilBlocks.amber(base);
            helper.assertTrue(ore.getStateDefinition().getPossibleStates().size() == 27,
                    "Expected 27 amber states for " + base);
        }
        ItemStack pick = new ItemStack(Items.IRON_PICKAXE);
        ItemStack amber = mineAmber(helper, pick);
        helper.assertTrue(amber.getItem() == ItemInit.AMBER_ITEM.get(), "Expected amber");
        var origin = new AmberOrigin(DepthBand.JURASSIC, BiomeGroup.RIVER);
        helper.assertTrue(origin.equals(amber.get(DataComponentInit.AMBER_ORIGIN.get())),
                "Amber lost its Jurassic river origin");
        helper.assertTrue(!amber.has(DataComponentInit.DNA_DATA.get()), "Amber already has DNA");

        pick.enchant(helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
                .getOrThrow(Enchantments.SILK_TOUCH), 1);
        ItemStack silkDrop = mineAmber(helper, pick);
        helper.assertTrue(silkDrop.getItem() == FossilBlocks.amber(FossilBase.STONE).asItem(),
                "Silk Touch should give stone amber ore");
        var state = silkDrop.get(DataComponents.BLOCK_STATE);
        helper.assertTrue(state != null && state.get(AmberOreBlock.DEPTH_BAND) == DepthBand.JURASSIC
                        && state.get(AmberOreBlock.BIOME_GROUP) == BiomeGroup.RIVER,
                "Silk Touch lost the ore's depth band or biome group");
        helper.succeed();
    }

    /** Checks every normal tooltip line of mined amber, including the item's name. */
    public static void amberTooltipHidesTheSpecies(GameTestHelper helper) {
        ItemStack amber = mineAmber(helper, new ItemStack(Items.IRON_PICKAXE));
        var lines = amber.getTooltipLines(Item.TooltipContext.of(helper.getLevel()), null,
                TooltipFlag.NORMAL);
        helper.assertTrue(lines.size() == 3
                        && lines.getFirst().getString().equals(
                                Component.translatable("item.projectnublar.amber").getString())
                        && lines.get(1).equals(Component.translatable(
                                "tooltip.projectnublar.unknown_species"))
                        && lines.get(2).equals(Component.translatable(
                                "biome_group.projectnublar.river")),
                "Expected only Amber, Unknown species and River, got " + lines);
        helper.succeed();
    }

    private static ItemStack mineAmber(GameTestHelper helper, ItemStack pick) {
        var state = FossilBlocks.amber(FossilBase.STONE).defaultBlockState()
                .setValue(AmberOreBlock.DEPTH_BAND, DepthBand.JURASSIC)
                .setValue(AmberOreBlock.BIOME_GROUP, BiomeGroup.RIVER);
        List<ItemStack> drops = Block.getDrops(state, helper.getLevel(),
                helper.absolutePos(BlockPos.ZERO), null, null, pick);
        helper.assertTrue(drops.size() == 1 && drops.getFirst().getCount() == 1,
                "Expected exactly one drop, got " + drops);
        return drops.getFirst();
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
