package net.dumbcode.projectnublar.worldgen;

import net.dumbcode.projectnublar.api.fossil.BiomeGroup;
import net.dumbcode.projectnublar.api.fossil.DepthBand;
import net.dumbcode.projectnublar.api.fossil.FossilBase;
import net.dumbcode.projectnublar.api.fossil.FossilTable;
import net.dumbcode.projectnublar.block.AmberOreBlock;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.registry.FossilBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import org.jetbrains.annotations.Nullable;

/** Stateless amber generation. Each host records its own layer and biome group. */
public final class AmberOreFeature extends Feature<NoneFeatureConfiguration> {
    /** Creates the amber feature with an empty data configuration. */
    public AmberOreFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        var origin = context.origin();
        var group = BiomeGroup.of(context.level().getBiome(origin));
        var table = FossilTable.current();
        var band = table.depthBandAt(origin.getY());
        return group != null && band != null && placeVein(context.level(), context.random(),
                origin, band, table);
    }

    /** Places a vein in the supplied depth band without consulting global species data. */
    public boolean tryVein(WorldGenLevel level, RandomSource random, BlockPos origin,
                           DepthBand band) {
        return placeVein(level, random, origin, band, null);
    }

    private boolean placeVein(WorldGenLevel level, RandomSource random, BlockPos origin,
                              DepthBand band, @Nullable FossilTable table) {
        if (level.isOutsideBuildHeight(origin)) {
            return false;
        }
        var positions = VeinShape.positions(origin, NublarConfig.veinSize("amber"), random);
        boolean placed = false;
        for (int i = 0; i < positions.size(); i++) {
            var pos = positions.get(i);
            if (level.isOutsideBuildHeight(pos) || !level.ensureCanWrite(pos)) {
                continue;
            }
            var layer = table == null ? band : table.depthBandAt(pos.getY());
            var host = FossilBase.hostOf(level.getBlockState(pos));
            if (host != null && layer != null) {
                var group = BiomeGroup.of(level.getBiome(pos));
                if (group == null) {
                    continue;
                }
                var state = FossilBlocks.amber(host).defaultBlockState()
                        .setValue(AmberOreBlock.DEPTH_BAND, layer)
                        .setValue(AmberOreBlock.BIOME_GROUP, group);
                placed |= level.setBlock(pos, state, Block.UPDATE_CLIENTS);
            }
        }
        return placed;
    }
}
