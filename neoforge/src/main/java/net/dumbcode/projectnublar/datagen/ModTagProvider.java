package net.dumbcode.projectnublar.datagen;

import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.fossil.BiomeGroup;
import net.dumbcode.projectnublar.api.gene.DonorEffects;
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
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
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
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;

/** The item, block, biome and entity type tags of the mod. */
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
     * Block tags for sandstone ore replacement, thin water covers, ores, mining and relocation.
     */
    public static class BlockTag extends TagsProvider<Block>{

        public BlockTag(PackOutput output, CompletableFuture<HolderLookup.Provider> lookupProvider) {
            super(output, Registries.BLOCK, lookupProvider, Constants.MODID);
        }

        @Override
        protected void addTags(HolderLookup.Provider pProvider) {
            populateTag(TagInit.SANDSTONE_ORE_REPLACEABLES, () -> Blocks.SANDSTONE);
            populateTag(TagInit.THIN_WATER_COVER, () -> Blocks.LILY_PAD);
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
                    BlockInit.LARGE_GENERATOR, BlockInit.POWER_CONDUIT,
                    BlockInit.GOLD_POWER_CONDUIT);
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

    /** Fossil biome groups and their shared exclusions. */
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
        }
    }

    /**
     * The entity type tags: the vanilla animals that give an embryo, the base species that take no
     * jump from a donor, the donors whose genes are rolled at hatch, and the donors whose DNA counts
     * for less in the genome risk.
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
}
