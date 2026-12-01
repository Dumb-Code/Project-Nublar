package net.dumbcode.projectnublar.block;

import net.dumbcode.projectnublar.api.fossil.BiomeGroup;
import net.dumbcode.projectnublar.api.fossil.DepthBand;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;

/** Amber in a host stone, with the geological period and biome group of its deposit. */
public final class AmberOreBlock extends Block {
    public static final EnumProperty<DepthBand> DEPTH_BAND =
            EnumProperty.create("depth_band", DepthBand.class);
    public static final EnumProperty<BiomeGroup> BIOME_GROUP =
            EnumProperty.create("biome_group", BiomeGroup.class);

    /** Creates an ore with its host stone's properties and the default Cretaceous desert origin. */
    public AmberOreBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(DEPTH_BAND, DepthBand.CRETACEOUS)
                .setValue(BIOME_GROUP, BiomeGroup.DESERT));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(DEPTH_BAND, BIOME_GROUP);
    }
}
