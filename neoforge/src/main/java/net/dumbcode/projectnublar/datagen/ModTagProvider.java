package net.dumbcode.projectnublar.datagen;

import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.fossil.BiomeGroup;
import net.dumbcode.projectnublar.api.fossil.FossilCollection;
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
import net.minecraft.world.level.block.LeavesBlock;
import net.neoforged.neoforge.common.Tags;

import java.util.Comparator;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;

/** The item, block, biome and entity type tags of the mod. */
public class ModTagProvider {

    /** The item tags: sugar, bone matter, feeder meat and plant matter. */
    public static class ItemTag extends TagsProvider<Item>{

        public ItemTag(PackOutput output, CompletableFuture<HolderLookup.Provider> lookupProvider) {
            super(output, Registries.ITEM, lookupProvider, Constants.MODID);
        }

        @Override
        protected void addTags(HolderLookup.Provider pProvider) {
            populateTag(TagInit.SUGAR, Items.SUGAR);
            populateTag(TagInit.BONE_MATTER, Items.BONE_MEAL);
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

        }

        /** Adds the items to the tag. */
        public void populateTag(TagKey<Item> tag, ItemLike... items){
            for (ItemLike item : items) {
                tag(tag).add(BuiltInRegistries.ITEM.getResourceKey(item.asItem()).orElseThrow());
            }
        }
    }

    /** The block tags: sandstone ore replaceables, and every fossil block mineable with a pickaxe. */
    public static class BlockTag extends TagsProvider<Block>{

        public BlockTag(PackOutput output, CompletableFuture<HolderLookup.Provider> lookupProvider) {
            super(output, Registries.BLOCK, lookupProvider, Constants.MODID);
        }

        @Override
        protected void addTags(HolderLookup.Provider pProvider) {
            populateTag(TagInit.SANDSTONE_ORE_REPLACEABLES, () -> Blocks.SANDSTONE);
            populateTag(BlockTags.MINEABLE_WITH_PICKAXE, FossilCollection.COLLECTIONS.values().stream()
                    .flatMap(FossilCollection::blocks)
                    .toArray(Supplier<?>[]::new));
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
            tag(BiomeGroup.BADLANDS.tag()).add(Biomes.BADLANDS, Biomes.ERODED_BADLANDS,
                    Biomes.WOODED_BADLANDS).addOptionalTag(Tags.Biomes.IS_BADLANDS);
            tag(BiomeGroup.PLAINS.tag()).add(Biomes.PLAINS, Biomes.SUNFLOWER_PLAINS)
                    .addOptionalTag(Tags.Biomes.IS_PLAINS);
            tag(BiomeGroup.FOREST.tag()).add(Biomes.FOREST, Biomes.FLOWER_FOREST,
                    Biomes.BIRCH_FOREST, Biomes.OLD_GROWTH_BIRCH_FOREST, Biomes.DARK_FOREST,
                    Biomes.PALE_GARDEN).addOptionalTag(Tags.Biomes.IS_FOREST);
            tag(BiomeGroup.TAIGA.tag()).add(Biomes.TAIGA, Biomes.OLD_GROWTH_PINE_TAIGA,
                    Biomes.OLD_GROWTH_SPRUCE_TAIGA).addOptionalTag(Tags.Biomes.IS_TAIGA);
            tag(BiomeGroup.HILLS.tag()).add(Biomes.WINDSWEPT_HILLS, Biomes.WINDSWEPT_GRAVELLY_HILLS,
                    Biomes.WINDSWEPT_FOREST, Biomes.MEADOW, Biomes.CHERRY_GROVE, Biomes.STONY_PEAKS)
                    .addOptionalTag(Tags.Biomes.IS_HILL);
            tag(BiomeGroup.SWAMP.tag()).add(Biomes.SWAMP, Biomes.MANGROVE_SWAMP)
                    .addOptionalTag(Tags.Biomes.IS_SWAMP);
            tag(BiomeGroup.RIVER.tag()).add(Biomes.RIVER).addOptionalTag(Tags.Biomes.IS_RIVER);
            tag(BiomeGroup.CAVES.tag()).add(Biomes.DRIPSTONE_CAVES, Biomes.LUSH_CAVES)
                    .addOptionalTag(Tags.Biomes.IS_CAVE);
            tag(BiomeGroup.NONE).addTag(BiomeTags.IS_JUNGLE).addTag(BiomeTags.IS_SAVANNA)
                    .addTag(BiomeTags.IS_OCEAN).addTag(BiomeTags.IS_BEACH)
                    .add(Biomes.SNOWY_PLAINS, Biomes.ICE_SPIKES, Biomes.SNOWY_TAIGA, Biomes.GROVE,
                            Biomes.SNOWY_SLOPES, Biomes.JAGGED_PEAKS, Biomes.FROZEN_PEAKS,
                            Biomes.FROZEN_RIVER, Biomes.STONY_SHORE, Biomes.MUSHROOM_FIELDS,
                            Biomes.DEEP_DARK, Biomes.SULFUR_CAVES)
                    .addOptionalTag(Tags.Biomes.IS_SNOWY);
        }
    }

    /** The entity type tags: the vanilla animals that give an embryo. */
    public static class EntityTypeTag extends TagsProvider<EntityType<?>>{

        public EntityTypeTag(PackOutput output, CompletableFuture<HolderLookup.Provider> lookupProvider) {
            super(output, Registries.ENTITY_TYPE, lookupProvider, Constants.MODID);
        }

        @Override
        protected void addTags(HolderLookup.Provider pProvider) {
            populateTag(TagInit.EMBRYO_ENTITY, EntityTypes.PARROT,EntityTypes.CHICKEN);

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
