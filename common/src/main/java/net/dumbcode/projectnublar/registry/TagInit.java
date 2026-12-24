package net.dumbcode.projectnublar.registry;

import net.dumbcode.projectnublar.Constants;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

/** Item, entity and block tags used by machines, dinosaur AI and fossil worldgen. The tag paths are frozen contracts. */
public class TagInit {
    public static TagKey<Item> BONE_MATTER = TagKey.create(BuiltInRegistries.ITEM.key(), Constants.modLoc("bone_matter"));
    public static TagKey<Item> FEEDER_MEAT = TagKey.create(BuiltInRegistries.ITEM.key(), Constants.modLoc("feeder_meat"));
    /** The light blocks that can go in an Incubator Lid recipe. */
    public static final TagKey<Item> LIGHT_BLOCKS =
            TagKey.create(BuiltInRegistries.ITEM.key(), Constants.modLoc("light_blocks"));
    public static TagKey<Item> PLANT_MATTER = TagKey.create(BuiltInRegistries.ITEM.key(), Constants.modLoc("plant_matter"));
    public static TagKey<Item> SUGAR = TagKey.create(BuiltInRegistries.ITEM.key(), Constants.modLoc("sugar"));
    public static TagKey<EntityType<?>> EMBRYO_ENTITY = TagKey.create(BuiltInRegistries.ENTITY_TYPE.key(), Constants.modLoc("embryo_entity"));
    public static TagKey<EntityType<?>> LAND_FOOD_SOURCE = TagKey.create(BuiltInRegistries.ENTITY_TYPE.key(), Constants.modLoc("land_food_source"));
    public static TagKey<EntityType<?>> AQUATIC_FOOD_SOURCE = TagKey.create(BuiltInRegistries.ENTITY_TYPE.key(), Constants.modLoc("aquatic_food_source"));
    /** The blocks that sandstone fossil veins replace. */
    public static TagKey<Block> SANDSTONE_ORE_REPLACEABLES = TagKey.create(BuiltInRegistries.BLOCK.key(), Constants.modLoc("sandstone_ore_replaceables"));
    /** Thin things that lie on water, for pack authors: a dinosaur in water breaks them. */
    public static TagKey<Block> THIN_WATER_COVER = TagKey.create(BuiltInRegistries.BLOCK.key(), Constants.modLoc("thin_water_cover"));
    /**
     * The gates that a dinosaur lines up with when they are open, so that it walks square through
     * the gap, for pack authors: the fence gates. A block counts only when it has the properties
     * {@code open} and {@code facing} (to a side).
     */
    public static final TagKey<Block> ALIGNED_PASSAGES =
            TagKey.create(BuiltInRegistries.BLOCK.key(), Constants.modLoc("aligned_passages"));
    /** The blocks that a charge of a big dinosaur breaks, for pack authors: the logs. */
    public static final TagKey<Block> CHARGE_BREAKABLE =
            TagKey.create(BuiltInRegistries.BLOCK.key(), Constants.modLoc("charge_breakable"));
    /**
     * The leaves that a big dinosaur breaks when it runs through them, for pack authors. It goes
     * through other leaves too, and they stay.
     */
    public static final TagKey<Block> DINOSAUR_BREAKABLE_LEAVES =
            TagKey.create(
                    BuiltInRegistries.BLOCK.key(), Constants.modLoc("dinosaur_breakable_leaves"));
}
