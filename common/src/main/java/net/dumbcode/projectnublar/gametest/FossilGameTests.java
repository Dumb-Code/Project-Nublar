package net.dumbcode.projectnublar.gametest;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.DNAData;
import net.dumbcode.projectnublar.api.dinosaur.DnaSource;
import net.dumbcode.projectnublar.api.dinosaur.DnaState;
import net.dumbcode.projectnublar.api.fossil.AmberOrigin;
import net.dumbcode.projectnublar.api.fossil.BiomeGroup;
import net.dumbcode.projectnublar.api.fossil.DepthBand;
import net.dumbcode.projectnublar.api.fossil.FossilBase;
import net.dumbcode.projectnublar.api.fossil.FossilPiece;
import net.dumbcode.projectnublar.api.fossil.Quality;
import net.dumbcode.projectnublar.api.fossil.SpeciesPieces;
import net.dumbcode.projectnublar.api.loot.functions.AmberItemFunction;
import net.dumbcode.projectnublar.block.AmberOreBlock;
import net.dumbcode.projectnublar.block.FossilBlock;
import net.dumbcode.projectnublar.item.FossilItem;
import net.dumbcode.projectnublar.registry.DataComponentInit;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.FossilBlocks;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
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
        assertStoneLeavesAmberUnchanged(helper, amber, pick);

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

    private static void assertStoneLeavesAmberUnchanged(GameTestHelper helper, ItemStack amber,
                                                       ItemStack pick) {
        var params = new LootParams.Builder(helper.getLevel())
                .withParameter(LootContextParams.BLOCK_STATE, Blocks.STONE.defaultBlockState())
                .withParameter(LootContextParams.ORIGIN, Vec3.ZERO)
                .withParameter(LootContextParams.TOOL, pick)
                .create(LootContextParamSets.BLOCK);
        var context = new LootContext.Builder(params).create(Optional.empty());
        ItemStack before = amber.copy();
        ItemStack result = AmberItemFunction.amberItem().build().apply(amber, context);
        helper.assertTrue(result == amber && ItemStack.matches(result, before),
                "Applying the amber loot function to ordinary stone changed the stack");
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

    /** Checks the registered species-specific state definitions across all three host stones. */
    public static void everySpeciesHasABlockForItsPiecesOnly(GameTestHelper helper) {
        int total = 0;
        for (Identifier species : SpeciesPieces.species()) {
            for (FossilBase base : FossilBase.values()) {
                FossilBlock ore = FossilBlocks.fossil(species, base);
                helper.assertTrue(ore != null, "Missing ore for " + species + " in " + base);
                var definition = ore.getStateDefinition();
                helper.assertTrue(definition.getProperty("piece") == ore.piece()
                        && ore.piece().getPossibleValues()
                        .equals(SpeciesPieces.of(species)), "Wrong pieces for " + ore);
                var defaults = ore.defaultBlockState();
                helper.assertTrue(defaults.getValue(ore.piece()) == SpeciesPieces.of(species).getFirst()
                                && defaults.getValue(FossilBlock.QUALITY) == Quality.COMMON
                                && defaults.getValue(FossilBlock.BIOME_GROUP) == BiomeGroup.DESERT,
                        "Wrong default state for " + ore);
                int count = definition.getPossibleStates().size();
                helper.assertTrue(count == SpeciesPieces.statesPerBlock(species),
                        "Wrong state count for " + ore + ": " + count);
                total += count;
            }
        }
        helper.assertTrue(FossilBlocks.fossilOres().size() == 18 && total == 4536,
                "Expected 18 fossil ores with 4536 states, got " + total + " states");
        helper.succeed();
    }

    /** Checks the Silk Touch item's copied properties and its actual placement in the level. */
    public static void silkTouchDropsTheOreWithItsState(GameTestHelper helper) {
        BlockState ore = velociraptorOre();
        ItemStack pick = new ItemStack(Items.IRON_PICKAXE);
        pick.enchant(helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
                .getOrThrow(Enchantments.SILK_TOUCH), 1);
        ItemStack drop = mineFossil(helper, ore, pick);
        helper.assertTrue(drop.getItem() == ore.getBlock().asItem(), "Expected the ore item");
        var copied = drop.get(DataComponents.BLOCK_STATE);
        helper.assertTrue(copied != null && copied.properties().equals(Map.of(
                "piece", "velociraptor_skull", "quality", "pristine", "biome_group", "badlands")),
                "Wrong Silk Touch state: " + copied);
        BlockPos pos = helper.absolutePos(new BlockPos(1, 2, 1));
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        var hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
        var context = new BlockPlaceContext(player, InteractionHand.MAIN_HAND, drop, hit);
        ((BlockItem) drop.getItem()).place(context);
        helper.assertTrue(helper.getLevel().getBlockState(pos).equals(ore),
                "Placing the Silk Touch drop lost its state");
        helper.succeed();
    }

    /** Checks that normal mining yields one fossil with the mined skull's identity. */
    public static void aMinedOreGivesItsFossil(GameTestHelper helper) {
        ItemStack drop = mineFossil(helper, velociraptorOre(), new ItemStack(Items.IRON_PICKAXE));
        var dna = drop.get(DataComponentInit.DNA_DATA.get());
        helper.assertTrue(drop.getItem() == ItemInit.FOSSIL_ITEM.get() && dna != null
                        && dna.getEntityType() == EntityInit.VELOCIRAPTOR.get()
                        && dna.getFossilPiece() == FossilPiece.VELOCIRAPTOR_SKULL
                        && dna.getQuality() == Quality.PRISTINE,
                "Expected a pristine Velociraptor skull, got " + drop);
        helper.succeed();
    }

    /** Checks the species, decimal percentage and identification state on a fossil tube. */
    public static void aFossilTubeShowsSpeciesPercentAndState(GameTestHelper helper) {
        DNAData sample = new DNAData();
        sample.setEntityType(EntityInit.TYRANNOSAURUS_REX.get());
        sample.setDnaPercentage(0.345);
        sample.setSource(DnaSource.FOSSIL);
        sample.setState(DnaState.IDENTIFIED);
        ItemStack tube = new ItemStack(ItemInit.TEST_TUBE_ITEM.get());
        sample.saveTo(tube);
        var lines = tube.getTooltipLines(Item.TooltipContext.of(helper.getLevel()), null,
                TooltipFlag.NORMAL);
        String species = EntityInit.TYRANNOSAURUS_REX.get().getDescription().getString();
        helper.assertTrue(lines.size() == 4 && lines.get(1).getString().equals(species)
                        && lines.get(2).equals(Component.translatable(
                                "tooltip.projectnublar.dna_percent", "34.5"))
                        && lines.get(3).equals(Component.translatable(
                                "dna_state.projectnublar.identified")),
                "Unexpected fossil tube tooltip " + lines);
        helper.succeed();
    }

    /** Checks that even a species-bearing variant cannot reveal an unidentified amber sample. */
    public static void anAmberTubeHidesItsSpecies(GameTestHelper helper) {
        DNAData sample = new DNAData();
        sample.setEntityType(EntityInit.VELOCIRAPTOR.get());
        sample.setVariant("velociraptor");
        sample.setDnaPercentage(0.5175);
        sample.setSource(DnaSource.AMBER);
        sample.setState(DnaState.UNIDENTIFIED);
        ItemStack tube = new ItemStack(ItemInit.TEST_TUBE_ITEM.get());
        sample.saveTo(tube);
        var name = Component.translatable("item.projectnublar.test_tube_unidentified");
        var lines = tube.getTooltipLines(Item.TooltipContext.of(helper.getLevel()), null,
                TooltipFlag.NORMAL);
        helper.assertTrue(tube.getHoverName().equals(name) && lines.size() == 4
                        && lines.getFirst().getString().equals(name.getString())
                        && lines.get(1).equals(Component.translatable(
                                "tooltip.projectnublar.unknown_species"))
                        && lines.get(2).equals(Component.translatable(
                                "tooltip.projectnublar.dna_percent", "51.75"))
                        && lines.get(3).equals(Component.translatable(
                                "dna_state.projectnublar.unidentified")),
                "Unexpected unidentified tube name or tooltip " + lines);
        helper.succeed();
    }

    /** Mines 200 skulls of each quality with each tool and checks every single drop. */
    public static void fossilDropsFollowToolAndQuality(GameTestHelper helper) {
        var enchantments = helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        var pick = new ItemStack(Items.IRON_PICKAXE);
        var silk = new ItemStack(Items.IRON_PICKAXE);
        silk.enchant(enchantments.getOrThrow(Enchantments.SILK_TOUCH), 1);
        var fortune = new ItemStack(Items.IRON_PICKAXE);
        fortune.enchant(enchantments.getOrThrow(Enchantments.FORTUNE), 3);
        for (Quality quality : Quality.values()) {
            var ore = rexOre(FossilPiece.TYRANNOSAURUS_SKULL, quality);
            int raised = 0;
            for (int roll = 0; roll < 200; roll++) {
                Quality normal = checkSkullDrop(helper, mineFossil(helper, ore, pick));
                helper.assertTrue(normal == quality, "Plain pick changed " + quality);
                ItemStack oreItem = mineFossil(helper, ore, silk);
                var copied = oreItem.get(DataComponents.BLOCK_STATE);
                helper.assertTrue(oreItem.getItem() == ore.getBlock().asItem() && copied != null
                                && copied.get(((FossilBlock) ore.getBlock()).piece())
                                        == FossilPiece.TYRANNOSAURUS_SKULL
                                && copied.get(FossilBlock.BIOME_GROUP) == BiomeGroup.DESERT
                                && copied.get(FossilBlock.QUALITY) == quality,
                        "Silk Touch lost the skull state: " + copied);
                Quality result = checkSkullDrop(helper, mineFossil(helper, ore, fortune));
                helper.assertTrue(result == quality || result == quality.up(),
                        "Fortune changed " + quality + " to " + result);
                if (result != quality) {
                    raised++;
                }
            }
            boolean inRange = quality == Quality.PRISTINE ? raised == 0
                    : raised >= 27 && raised <= 63;
            helper.assertTrue(inRange,
                    "Fortune III raised " + raised + " of 200 " + quality + " skulls");
        }
        helper.succeed();
    }

    private static Quality checkSkullDrop(GameTestHelper helper, ItemStack drop) {
        var data = drop.get(DataComponentInit.DNA_DATA.get());
        helper.assertTrue(drop.getItem() == ItemInit.FOSSIL_ITEM.get() && data != null
                        && data.getEntityType() == EntityInit.TYRANNOSAURUS_REX.get()
                        && data.getFossilPiece() == FossilPiece.TYRANNOSAURUS_SKULL
                        && data.getBiomeGroup() == BiomeGroup.DESERT
                        && data.getSource() == DnaSource.FOSSIL
                        && data.getState() == DnaState.IDENTIFIED,
                "Expected an identified desert T. rex skull fossil, got " + drop);
        return data.getQuality();
    }

    /** Compares mined skull and neck yields and checks the complete skull tooltip. */
    public static void aSpecialPieceYieldsOneAndAHalfTimes(GameTestHelper helper) {
        var pick = new ItemStack(Items.IRON_PICKAXE);
        var skull = mineFossil(helper, rexOre(FossilPiece.TYRANNOSAURUS_SKULL, Quality.PRISTINE),
                pick);
        var neck = mineFossil(helper, rexOre(FossilPiece.NECK, Quality.PRISTINE), pick);
        double skullYield = DNAData.fromStack(skull).getDnaPercentage();
        double neckYield = DNAData.fromStack(neck).getDnaPercentage();
        helper.assertTrue(Math.abs(skullYield - 0.45) <= 0.0001
                        && Math.abs(neckYield - 0.30) <= 0.0001,
                "Expected skull 0.45 and neck 0.30, got " + skullYield + " and " + neckYield);
        var lines = skull.getTooltipLines(Item.TooltipContext.of(helper.getLevel()), null,
                TooltipFlag.NORMAL);
        helper.assertTrue(lines.subList(1, lines.size()).equals(List.of(
                        EntityInit.TYRANNOSAURUS_REX.get().getDescription(),
                        Component.translatable("piece.projectnublar.tyrannosaurus_skull"),
                        Component.translatable("quality.projectnublar.pristine"),
                        Component.translatable("biome_group.projectnublar.desert"),
                        Component.translatable("tooltip.projectnublar.dna_yield", "45"))),
                "Unexpected pristine skull tooltip " + lines);
        helper.succeed();
    }

    /** Checks every displayed fossil in order, followed by the single amber stack. */
    public static void theFossilItemsTabHoldsEveryFossilInFourQualities(GameTestHelper helper) {
        var tab = BuiltInRegistries.CREATIVE_MODE_TAB.getValue(
                Constants.modLoc("projectnublar_fossil_items"));
        helper.assertTrue(tab != null, "Missing Fossil Items tab");
        var level = helper.getLevel();
        tab.buildContents(new CreativeModeTab.ItemDisplayParameters(level.enabledFeatures(), false,
                level.registryAccess()));
        var stacks = tab.getDisplayItems();
        helper.assertTrue(stacks.size() == 169, "Expected 169 tab entries, got " + stacks.size());
        var entries = stacks.iterator();
        for (Identifier species : SpeciesPieces.species()) {
            for (FossilPiece piece : SpeciesPieces.of(species)) {
                for (Quality quality : Quality.values()) {
                    var stack = entries.next();
                    var type = BuiltInRegistries.ENTITY_TYPE.getValue(species);
                    helper.assertTrue(stack.getItem() == ItemInit.FOSSIL_ITEM.get()
                                    && FossilItem.species(stack) == type
                                    && FossilItem.piece(stack) == piece
                                    && FossilItem.quality(stack) == quality
                                    && FossilItem.biomeGroup(stack) == null,
                            "Expected tab entry " + species + " " + piece + " " + quality);
                }
            }
        }
        var last = entries.next();
        helper.assertTrue(last.getItem() == ItemInit.AMBER_ITEM.get() && !entries.hasNext(),
                "Expected amber as the final entry");
        checkInvalidFossilInputs(helper);
        helper.succeed();
    }

    private static void checkInvalidFossilInputs(GameTestHelper helper) {
        var unknown = Constants.modLoc("no_such_species");
        try {
            FossilItem.create(unknown, FossilPiece.NECK, Quality.COMMON, null);
            helper.fail("Created a fossil for " + unknown);
        } catch (IllegalArgumentException expected) {
            helper.assertTrue(expected.getMessage().contains(unknown.toString()),
                    "Missing species ID in error: " + expected);
        }
        var rex = EntityInit.TYRANNOSAURUS_REX.getId();
        try {
            FossilItem.create(rex, null, Quality.COMMON, null);
            helper.fail("Created a fossil without a piece");
        } catch (NullPointerException expected) {
            helper.assertTrue("piece".equals(expected.getMessage()), "Wrong error: " + expected);
        }
        try {
            FossilItem.create(rex, FossilPiece.NECK, null, null);
            helper.fail("Created a fossil without a quality");
        } catch (NullPointerException expected) {
            helper.assertTrue("quality".equals(expected.getMessage()), "Wrong error: " + expected);
        }
    }

    /** Checks the translated name and tooltip of a skull decoded from pre-F1.1 sample data. */
    public static void aFossilNamesQualitySpeciesAndPiece(GameTestHelper helper) {
        var saved = new CompoundTag();
        saved.putString("entityType", "projectnublar:tyrannosaurus_rex");
        saved.putString("fossilPiece", "tyrannosaurus_skull");
        saved.putString("quality", "common");
        var stack = new ItemStack(ItemInit.FOSSIL_ITEM.get());
        DNAData.CODEC.parse(NbtOps.INSTANCE, saved).getOrThrow().saveTo(stack);
        var quality = Component.translatable("quality.projectnublar.common");
        var species = EntityInit.TYRANNOSAURUS_REX.get().getDescription();
        var piece = Component.translatable("piece.projectnublar.tyrannosaurus_skull");
        var name = Component.translatable("item.projectnublar.fossil", quality, species, piece)
                .withStyle(Quality.COMMON.getColor());
        helper.assertTrue(stack.getHoverName().equals(name),
                "Expected quality, species and saved piece in the common colour: "
                        + stack.getHoverName());
        var lines = stack.getTooltipLines(Item.TooltipContext.of(helper.getLevel()), null,
                TooltipFlag.NORMAL);
        helper.assertTrue(lines.subList(1, lines.size()).equals(List.of(
                        species, piece, quality,
                        Component.translatable("tooltip.projectnublar.dna_yield", "15"))),
                "Unexpected legacy skull tooltip " + lines);

        saved.putString("quality", "removed_quality");
        DNAData.CODEC.parse(NbtOps.INSTANCE, saved).getOrThrow().saveTo(stack);
        lines = stack.getTooltipLines(Item.TooltipContext.of(helper.getLevel()), null,
                TooltipFlag.NORMAL);
        helper.assertTrue(lines.subList(1, lines.size()).equals(List.of(species, piece)),
                "Unexpected tooltip for a skull with an unknown quality " + lines);

        var plain = new ItemStack(ItemInit.FOSSIL_ITEM.get());
        checkPlainFossil(helper, plain);
        DNAData.CODEC.parse(NbtOps.INSTANCE, new CompoundTag()).getOrThrow().saveTo(plain);
        checkPlainFossil(helper, plain);
        helper.succeed();
    }

    private static void checkPlainFossil(GameTestHelper helper, ItemStack stack) {
        var name = Component.translatable("item.projectnublar.fossil_plain");
        var lines = stack.getTooltipLines(Item.TooltipContext.of(helper.getLevel()), null,
                TooltipFlag.NORMAL);
        helper.assertTrue(stack.getHoverName().equals(name) && lines.size() == 1
                        && lines.getFirst().getString().equals(name.getString()),
                "Expected only the plain fossil name, got " + lines);
    }

    private static BlockState rexOre(FossilPiece piece, Quality quality) {
        return FossilBlocks.state(EntityInit.TYRANNOSAURUS_REX.getId(), FossilBase.STONE,
                piece.getSerializedName(), quality, BiomeGroup.DESERT);
    }

    private static BlockState velociraptorOre() {
        return FossilBlocks.state(EntityInit.VELOCIRAPTOR.getId(), FossilBase.STONE,
                FossilPiece.VELOCIRAPTOR_SKULL.getSerializedName(), Quality.PRISTINE,
                BiomeGroup.BADLANDS);
    }

    private static ItemStack mineFossil(GameTestHelper helper, BlockState ore, ItemStack pick) {
        var drops = Block.getDrops(ore, helper.getLevel(), helper.absolutePos(BlockPos.ZERO),
                null, null, pick);
        helper.assertTrue(drops.size() == 1 && drops.getFirst().getCount() == 1,
                "Expected exactly one drop, got " + drops);
        return drops.getFirst();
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
