package net.dumbcode.projectnublar.api.fossil;

import net.dumbcode.projectnublar.registry.TagInit;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/** The host stones a fossil ore is made in; each fossil block copies its stone's properties. */
public enum FossilBase implements StringRepresentable {
    STONE("stone", Blocks.STONE),
    SANDSTONE("sandstone", Blocks.SANDSTONE),
    DEEPSLATE("deepslate", Blocks.DEEPSLATE);

    private final String name;
    private final Block block;

    FossilBase(String name, Block block) {
        this.name = name;
        this.block = block;
    }

    /** Returns the ore host for a replaceable block, or null for any other state. */
    public static @Nullable FossilBase hostOf(BlockState state) {
        if (state.is(BlockTags.STONE_ORE_REPLACEABLES)) {
            return STONE;
        }
        if (state.is(BlockTags.DEEPSLATE_ORE_REPLACEABLES)) {
            return DEEPSLATE;
        }
        return state.is(TagInit.SANDSTONE_ORE_REPLACEABLES) ? SANDSTONE : null;
    }

    public String getName() {
        return name;
    }

    public Block getBlock() {
        return block;
    }

    @Override
    public String getSerializedName() {
        return name;
    }
}
