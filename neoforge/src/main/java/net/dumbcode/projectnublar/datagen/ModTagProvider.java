package net.dumbcode.projectnublar.datagen;

import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.PigmentClass;
import net.dumbcode.projectnublar.api.fossil.BiomeGroup;
import net.dumbcode.projectnublar.api.fossil.PigmentBiomes;
import net.dumbcode.projectnublar.api.gene.DonorEffects;
import net.dumbcode.projectnublar.entity.vehicle.VehicleInit;
import net.dumbcode.projectnublar.gametest.machine.TestMachineInit;
import net.dumbcode.projectnublar.machine.MachineDefinitions;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.FossilBlocks;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.dumbcode.projectnublar.registry.TagInit;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.PackOutput;
import net.minecraft.data.tags.TagsProvider;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ComposterBlock;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.neoforged.neoforge.common.Tags;

import java.util.Comparator;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;

/** The item, block, biome, entity type and damage type tags of the mod. */
public class ModTagProvider {

    /**
     * The item tags: sugar, bone matter, feeder meat, plant matter, the dinosaur meats and light
     * blocks, plus every amber and fossil ore.
     */
    public static class ItemTag extends TagsProvider<Item>{

        public ItemTag(PackOutput output, CompletableFuture<HolderLookup.Provider> lookupProvider) {
            super(output, Registries.ITEM, lookupProvider, Constants.MODID);
        }

        @Override
        protected void addTags(HolderLookup.Provider pProvider) {
            populateTag(TagInit.SUGAR, Items.SUGAR);
            populateTag(TagInit.BONE_MATTER, Items.BONE_MEAL);
            for (Block ore : FossilBlocks.amberOres()) {
                populateTag(Tags.Items.ORES, ore);
            }
            for (Block ore : FossilBlocks.fossilOres()) {
                populateTag(Tags.Items.ORES, ore);
            }
            populateTag(TagInit.FEEDER_MEAT, Items.PORKCHOP,Items.BEEF,Items.CHICKEN,Items.MUTTON,Items.COOKED_PORKCHOP,Items.COOKED_BEEF,Items.COOKED_MUTTON,Items.COOKED_CHICKEN);
            tag(TagInit.PLANT_MATTER).addTag(ItemTags.LEAVES);
            // COMPOSTABLES is a hash map of item objects, so its order changes from run to run.
            // Sorted by the id text (namespace:path), two datagen runs write the same file.
            // Identifier's own order is not used: it compares the path before the namespace.
            populateTag(TagInit.PLANT_MATTER, ComposterBlock.COMPOSTABLES.keySet().stream()
                    .filter(item -> !(item instanceof LeavesBlock))
                    .sorted(Comparator.comparing(
                            item -> BuiltInRegistries.ITEM.getKey(item.asItem()).toString()))
                    .toArray(ItemLike[]::new));
            for (ItemInit.Meat meat : ItemInit.MEATS) {
                Item raw = meat.raw().get();
                Item cooked = meat.cooked().get();
                populateTag(Tags.Items.FOODS_RAW_MEAT, raw);
                populateTag(Tags.Items.FOODS_COOKED_MEAT, cooked);
                populateTag(ItemTags.MEAT, raw, cooked);
            }

            populateTag(TagInit.LIGHT_BLOCKS, Items.LANTERN, Items.SOUL_LANTERN,
                    Items.REDSTONE_LAMP, Items.GLOWSTONE, Items.OCHRE_FROGLIGHT,
                    Items.VERDANT_FROGLIGHT, Items.PEARLESCENT_FROGLIGHT,
                    Items.SEA_LANTERN, Items.SHROOMLIGHT);
            populateTag(TagInit.LIGHT_BLOCKS, Items.COPPER_LANTERN.asList().toArray(Item[]::new));
            populateTag(TagInit.LIGHT_BLOCKS, Items.COPPER_BULB.asList().toArray(Item[]::new));
        }

        /** Adds the items to the tag. */
        public void populateTag(TagKey<Item> tag, ItemLike... items){
            for (ItemLike item : items) {
                tag(tag).add(BuiltInRegistries.ITEM.getResourceKey(item.asItem()).orElseThrow());
            }
        }
    }

    /**
     * The block tags: sandstone ore replaceables, thin water covers, the gates that a dinosaur
     * lines up with, the logs and the leaves that a big dinosaur breaks, ores, mining, relocation,
     * the ground kinds and plants of the vehicles, and the plants that each plant eater eats.
     */
    public static class BlockTag extends TagsProvider<Block>{

        public BlockTag(PackOutput output, CompletableFuture<HolderLookup.Provider> lookupProvider) {
            super(output, Registries.BLOCK, lookupProvider, Constants.MODID);
        }

        @Override
        protected void addTags(HolderLookup.Provider pProvider) {
            populateTag(TagInit.SANDSTONE_ORE_REPLACEABLES, () -> Blocks.SANDSTONE);
            populateTag(TagInit.THIN_WATER_COVER, () -> Blocks.LILY_PAD);
            tag(TagInit.ALIGNED_PASSAGES).addTag(BlockTags.FENCE_GATES);
            tag(TagInit.CHARGE_BREAKABLE).addTag(BlockTags.LOGS);
            tag(TagInit.DINOSAUR_BREAKABLE_LEAVES).addTag(BlockTags.LEAVES);
            for (Block ore : FossilBlocks.amberOres()) {
                addOre(ore);
            }
            for (Block ore : FossilBlocks.fossilOres()) {
                addOre(ore);
            }
            // Moving one cell can lose parts or upgrades. Some blocks have separate registers.
            var protectedBlocks = tag(Tags.Blocks.RELOCATION_NOT_SUPPORTED);
            BuiltInRegistries.BLOCK.entrySet().stream()
                    .filter(entry -> entry.getValue() instanceof EntityBlock)
                    .map(entry -> entry.getKey())
                    .filter(key -> Constants.MODID.equals(key.identifier().getNamespace()))
                    .sorted(Comparator.comparing(key -> key.identifier().getPath()))
                    .forEach(key -> protectedBlocks.add(key));
            for (var machine : MachineDefinitions.all()) {
                if (machine != TestMachineInit.MACHINE) {
                    populateTag(BlockTags.MINEABLE_WITH_PICKAXE,
                            machine.block(), machine.partBlock());
                }
            }
            populateTag(BlockTags.MINEABLE_WITH_PICKAXE,
                    BlockInit.BASIC_GENERATOR, BlockInit.CREATIVE_GENERATOR,
                    BlockInit.ADVANCED_GENERATOR, BlockInit.POWER_CONDUIT,
                    BlockInit.GOLD_POWER_CONDUIT);
            addVehicleGround();
            addBlocks(VehicleInit.VEHICLE_BREAKABLE, Blocks.VINE, Blocks.GLOW_LICHEN);
            addPlantDiets();
            tag(VehicleInit.WINCH_ANCHOR).addTag(BlockTags.LOGS).addTag(BlockTags.FENCES)
                    .addTag(BlockTags.WALLS);
            addBlocks(VehicleInit.WINCH_ANCHOR,
                    BlockInit.LOW_SECURITY_ELECTRIC_FENCE_POST.get(),
                    BlockInit.HIGH_SECURITY_ELECTRIC_FENCE_POST.get());
        }

        /**
         * What a vehicle feels under its wheels. The lists are start values, for pack authors to
         * change. A block with no kind counts as grass.
         */
        private void addVehicleGround() {
            tag(VehicleInit.GROUND_ROAD).addTag(BlockTags.BASE_STONE_OVERWORLD)
                    .addTag(BlockTags.STONE_BRICKS).addTag(BlockTags.PLANKS)
                    .addTag(BlockTags.CONCRETE).addTag(BlockTags.SLABS)
                    .addTag(BlockTags.STAIRS).addTag(BlockTags.TERRACOTTA)
                    .addTag(BlockTags.GLAZED_TERRACOTTA).addTag(BlockTags.COPPER);
            addBlocks(VehicleInit.GROUND_ROAD, Blocks.DIRT_PATH,
                    // Natural stone and cobblestone.
                    Blocks.COBBLESTONE, Blocks.MOSSY_COBBLESTONE, Blocks.COBBLED_DEEPSLATE,
                    Blocks.REINFORCED_DEEPSLATE, Blocks.CALCITE, Blocks.DRIPSTONE_BLOCK,
                    Blocks.SULFUR, Blocks.CINNABAR, Blocks.PRISMARINE, Blocks.BASALT,
                    Blocks.SMOOTH_BASALT, Blocks.BLACKSTONE, Blocks.GILDED_BLACKSTONE,
                    Blocks.END_STONE, Blocks.SANDSTONE, Blocks.RED_SANDSTONE,
                    // Smooth, polished and cut stone.
                    Blocks.SMOOTH_STONE, Blocks.POLISHED_GRANITE, Blocks.POLISHED_DIORITE,
                    Blocks.POLISHED_ANDESITE, Blocks.POLISHED_TUFF, Blocks.POLISHED_DEEPSLATE,
                    Blocks.POLISHED_SULFUR, Blocks.POLISHED_CINNABAR, Blocks.POLISHED_BASALT,
                    Blocks.POLISHED_BLACKSTONE, Blocks.CUT_SANDSTONE, Blocks.SMOOTH_SANDSTONE,
                    Blocks.CUT_RED_SANDSTONE, Blocks.SMOOTH_RED_SANDSTONE,
                    Blocks.DARK_PRISMARINE,
                    // Chiseled stone.
                    Blocks.CHISELED_TUFF, Blocks.CHISELED_DEEPSLATE, Blocks.CHISELED_SULFUR,
                    Blocks.CHISELED_CINNABAR, Blocks.CHISELED_POLISHED_BLACKSTONE,
                    Blocks.CHISELED_SANDSTONE, Blocks.CHISELED_RED_SANDSTONE,
                    // Bricks and tiles.
                    Blocks.BRICKS, Blocks.MUD_BRICKS, Blocks.RESIN_BRICKS,
                    Blocks.CHISELED_RESIN_BRICKS, Blocks.TUFF_BRICKS,
                    Blocks.CHISELED_TUFF_BRICKS, Blocks.DEEPSLATE_BRICKS,
                    Blocks.CRACKED_DEEPSLATE_BRICKS, Blocks.DEEPSLATE_TILES,
                    Blocks.CRACKED_DEEPSLATE_TILES, Blocks.POLISHED_BLACKSTONE_BRICKS,
                    Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS, Blocks.NETHER_BRICKS,
                    Blocks.CRACKED_NETHER_BRICKS, Blocks.CHISELED_NETHER_BRICKS,
                    Blocks.RED_NETHER_BRICKS, Blocks.END_STONE_BRICKS,
                    Blocks.PRISMARINE_BRICKS, Blocks.QUARTZ_BRICKS, Blocks.SULFUR_BRICKS,
                    Blocks.CINNABAR_BRICKS,
                    // The other blocks that have a slab or stairs, so a ramp and its road match.
                    Blocks.QUARTZ_BLOCK, Blocks.SMOOTH_QUARTZ, Blocks.PURPUR_BLOCK,
                    Blocks.BAMBOO_MOSAIC,
                    // Other blocks that players build roads of.
                    Blocks.NETHERRACK, Blocks.QUARTZ_PILLAR, Blocks.PURPUR_PILLAR);
            addBlocks(VehicleInit.GROUND_ROAD, Blocks.CUT_COPPER.asList().toArray(Block[]::new));
            tag(VehicleInit.GROUND_GRASS).addTag(BlockTags.GRASS_BLOCKS)
                    .addTag(BlockTags.MOSS_BLOCKS);
            tag(VehicleInit.GROUND_DIRT).addTag(BlockTags.DIRT);
            addBlocks(VehicleInit.GROUND_DIRT, Blocks.FARMLAND, Blocks.GRAVEL);
            tag(VehicleInit.GROUND_SAND).addTag(BlockTags.SAND).addTag(BlockTags.SNOW);
            addBlocks(VehicleInit.GROUND_SAND, Blocks.SOUL_SAND);
            tag(VehicleInit.GROUND_MUD).addTag(BlockTags.MUD);
            addBlocks(VehicleInit.GROUND_MUD, Blocks.CLAY);
            tag(VehicleInit.GROUND_ICE).addTag(BlockTags.ICE);
        }

        /**
         * The plants that each plant eater eats where they grow. The files in {@code
         * data/projectnublar/diet} name these tags. The lists are start values, for pack authors to
         * change.
         */
        private void addPlantDiets() {
            for (String species : List.of("triceratops", "gallimimus")) {
                TagKey<Block> diet = dietOf(species);
                addBlocks(diet, Blocks.SHORT_GRASS, Blocks.FERN, Blocks.TALL_GRASS,
                        Blocks.LARGE_FERN);
                tag(diet).addTag(BlockTags.SMALL_FLOWERS);
                addBlocks(diet, Blocks.GRASS_BLOCK);
            }
            tag(dietOf("brachiosaurus")).addTag(BlockTags.LEAVES);
        }

        private static TagKey<Block> dietOf(String species) {
            return TagKey.create(Registries.BLOCK, Constants.modLoc("diet/" + species));
        }

        private void addBlocks(TagKey<Block> tag, Block... blocks) {
            for (Block block : blocks) {
                tag(tag).add(BuiltInRegistries.BLOCK.getResourceKey(block).orElseThrow());
            }
        }

        private void addOre(Block ore) {
            var key = BuiltInRegistries.BLOCK.getResourceKey(ore).orElseThrow();
            tag(BlockTags.MINEABLE_WITH_PICKAXE).add(key);
            tag(Tags.Blocks.ORES).add(key);
        }

        /** Adds the blocks the suppliers give to the tag. */
        public  <T extends Block>void populateTag(TagKey<Block> tag, Supplier<?>... items){
            for (Supplier<?> item : items) {
                tag(tag).add(BuiltInRegistries.BLOCK.getResourceKey((Block)item.get()).orElseThrow());
            }
        }
    }

    /** Fossil biome groups with their shared exclusions, and the biomes of each pigment class. */
    public static final class BiomeTag extends TagsProvider<Biome> {
        /** Creates the provider for the shared biome data. */
        public BiomeTag(PackOutput output, CompletableFuture<HolderLookup.Provider> lookup) {
            super(output, Registries.BIOME, lookup, Constants.MODID);
        }

        @Override
        protected void addTags(HolderLookup.Provider lookup) {
            tag(BiomeGroup.DESERT.tag()).add(Biomes.DESERT).addOptionalTag(Tags.Biomes.IS_DESERT);
            tag(BiomeGroup.BADLANDS.tag()).add(Biomes.BADLANDS).add(Biomes.ERODED_BADLANDS)
                    .add(Biomes.WOODED_BADLANDS).addOptionalTag(Tags.Biomes.IS_BADLANDS);
            tag(BiomeGroup.PLAINS.tag()).add(Biomes.PLAINS).add(Biomes.SUNFLOWER_PLAINS)
                    .addOptionalTag(Tags.Biomes.IS_PLAINS);
            tag(BiomeGroup.FOREST.tag()).add(Biomes.FOREST).add(Biomes.FLOWER_FOREST)
                    .add(Biomes.BIRCH_FOREST).add(Biomes.OLD_GROWTH_BIRCH_FOREST)
                    .add(Biomes.DARK_FOREST).add(Biomes.PALE_GARDEN)
                    .addOptionalTag(Tags.Biomes.IS_FOREST);
            tag(BiomeGroup.TAIGA.tag()).add(Biomes.TAIGA).add(Biomes.OLD_GROWTH_PINE_TAIGA)
                    .add(Biomes.OLD_GROWTH_SPRUCE_TAIGA).addOptionalTag(Tags.Biomes.IS_TAIGA);
            tag(BiomeGroup.HILLS.tag()).add(Biomes.WINDSWEPT_HILLS)
                    .add(Biomes.WINDSWEPT_GRAVELLY_HILLS).add(Biomes.WINDSWEPT_FOREST)
                    .add(Biomes.MEADOW).add(Biomes.CHERRY_GROVE).add(Biomes.STONY_PEAKS)
                    .addOptionalTag(Tags.Biomes.IS_HILL);
            tag(BiomeGroup.SWAMP.tag()).add(Biomes.SWAMP).add(Biomes.MANGROVE_SWAMP)
                    .addOptionalTag(Tags.Biomes.IS_SWAMP);
            tag(BiomeGroup.RIVER.tag()).add(Biomes.RIVER).addOptionalTag(Tags.Biomes.IS_RIVER);
            tag(BiomeGroup.CAVES.tag()).add(Biomes.DRIPSTONE_CAVES).add(Biomes.LUSH_CAVES);
            tag(BiomeGroup.NONE).addTag(BiomeTags.IS_JUNGLE).addTag(BiomeTags.IS_SAVANNA)
                    .addTag(BiomeTags.IS_OCEAN).addTag(BiomeTags.IS_BEACH)
                    .add(Biomes.SNOWY_PLAINS).add(Biomes.ICE_SPIKES).add(Biomes.SNOWY_TAIGA)
                    .add(Biomes.GROVE).add(Biomes.SNOWY_SLOPES).add(Biomes.JAGGED_PEAKS)
                    .add(Biomes.FROZEN_PEAKS).add(Biomes.FROZEN_RIVER).add(Biomes.STONY_SHORE)
                    .add(Biomes.MUSHROOM_FIELDS).add(Biomes.DEEP_DARK).add(Biomes.SULFUR_CAVES)
                    .addOptionalTag(Tags.Biomes.IS_SNOWY);
            addPigmentTags();
        }

        /** A biome with two of these tags has the class of the first one here (a snowy beach). */
        private void addPigmentTags() {
            tag(PigmentBiomes.tag(PigmentClass.WHITE)).add(Biomes.SNOWY_PLAINS)
                    .add(Biomes.ICE_SPIKES).add(Biomes.SNOWY_TAIGA).add(Biomes.GROVE)
                    .add(Biomes.SNOWY_SLOPES).add(Biomes.JAGGED_PEAKS).add(Biomes.FROZEN_PEAKS)
                    .add(Biomes.FROZEN_RIVER).add(Biomes.SNOWY_BEACH)
                    .addOptionalTag(Tags.Biomes.IS_SNOWY);
            // The common tag of dark forests holds the pale garden too, so it is not used.
            tag(PigmentBiomes.tag(PigmentClass.DARK)).addTag(BiomeTags.IS_JUNGLE)
                    .add(Biomes.DARK_FOREST).addOptionalTag(Tags.Biomes.IS_JUNGLE);
            tag(PigmentBiomes.tag(PigmentClass.RED)).addTag(BiomeTags.IS_BADLANDS)
                    .addTag(BiomeTags.IS_SAVANNA).addOptionalTag(Tags.Biomes.IS_BADLANDS)
                    .addOptionalTag(Tags.Biomes.IS_SAVANNA);
            tag(PigmentBiomes.tag(PigmentClass.PALE)).add(Biomes.DESERT)
                    .addTag(BiomeTags.IS_BEACH).addOptionalTag(Tags.Biomes.IS_DESERT)
                    .addOptionalTag(Tags.Biomes.IS_BEACH);
            tag(PigmentBiomes.tag(PigmentClass.SHIFTS)).add(Biomes.SWAMP)
                    .add(Biomes.MANGROVE_SWAMP).add(Biomes.LUSH_CAVES)
                    .addOptionalTag(Tags.Biomes.IS_SWAMP);
        }
    }

    /**
     * The entity type tags: the vanilla animals that give an embryo, the base species that take no
     * jump from a donor, the donors whose genes are rolled at hatch, the donors whose DNA counts
     * for less in the genome risk, the animals that push a parked truck, and the entities that no
     * mod may pick up.
     */
    public static class EntityTypeTag extends TagsProvider<EntityType<?>>{

        public EntityTypeTag(PackOutput output, CompletableFuture<HolderLookup.Provider> lookupProvider) {
            super(output, Registries.ENTITY_TYPE, lookupProvider, Constants.MODID);
        }

        @Override
        protected void addTags(HolderLookup.Provider pProvider) {
            populateTag(TagInit.EMBRYO_ENTITY, EntityTypes.CHICKEN, EntityTypes.TURTLE);
            populateTag(DonorEffects.NO_DONOR_JUMP, EntityInit.TYRANNOSAURUS_REX.get(),
                    EntityInit.TRICERATOPS.get(), EntityInit.BRACHIOSAURUS.get());
            populateTag(DonorEffects.RANDOM_GENE_DONOR, EntityTypes.VILLAGER);
            populateTag(DonorEffects.LOW_RISK_DONORS, EntityTypes.CHICKEN, EntityTypes.PARROT);
            populateTag(VehicleInit.MOVES_PARKED_TRUCK, EntityInit.TYRANNOSAURUS_REX.get(),
                    EntityInit.BRACHIOSAURUS.get());
            // One that is carried away loses its body parts or its sections.
            for (EntityType<?> dinosaur : EntityInit.dinosaurTypes()) {
                populateTag(Tags.EntityTypes.CAPTURING_NOT_SUPPORTED, dinosaur);
            }
            populateTag(Tags.EntityTypes.CAPTURING_NOT_SUPPORTED, EntityInit.DINOSAUR_PART.get(),
                    VehicleInit.JEEP.get(), VehicleInit.TRUCK.get(), VehicleInit.SECTION.get());
        }

        /** Adds the entity types the suppliers give to the tag. */
        public  <T extends EntityType>void populateTag(TagKey<EntityType<?>> tag, Supplier<EntityType<?>>... items){
            for (Supplier<?> item : items) {
                tag(tag).add(BuiltInRegistries.ENTITY_TYPE.getResourceKey((EntityType<?>)item.get()).orElseThrow());
            }
        }

        /** Adds the entity types to the tag. */
        public  <T extends EntityType>void populateTag(TagKey<EntityType<?>> tag, EntityType<?>... items){
            for (EntityType<?> item : items) {
                tag(tag).add(BuiltInRegistries.ENTITY_TYPE.getResourceKey(item).orElseThrow());
            }
        }
    }

    /**
     * The damage type tags: what a closed roof stops, and the vehicle hit, which gives no shove and
     * makes an animal panic.
     */
    public static final class DamageTypeTag extends TagsProvider<DamageType> {
        /** Creates the provider for the damage types. */
        public DamageTypeTag(PackOutput output, CompletableFuture<HolderLookup.Provider> lookup) {
            super(output, Registries.DAMAGE_TYPE, lookup, Constants.MODID);
        }

        @Override
        protected void addTags(HolderLookup.Provider lookup) {
            // The vehicle pushes its target itself. The type is a hand-written data file that this
            // run does not load, so each entry is an optional one.
            tag(DamageTypeTags.NO_KNOCKBACK).addOptional(VehicleInit.VEHICLE_HIT);
            // An animal that a vehicle hurts runs about in panic.
            tag(DamageTypeTags.PANIC_CAUSES).addOptional(VehicleInit.VEHICLE_HIT);
            tag(VehicleInit.STOPPED_BY_ROOF).add(DamageTypes.MOB_ATTACK)
                    .add(DamageTypes.MOB_ATTACK_NO_AGGRO).add(DamageTypes.PLAYER_ATTACK)
                    .add(DamageTypes.STING).add(DamageTypes.SPEAR).add(DamageTypes.MACE_SMASH);
        }
    }
}
