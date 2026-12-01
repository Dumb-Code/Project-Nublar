package net.dumbcode.projectnublar.worldgen;

import com.mojang.serialization.Codec;
import java.util.List;
import java.util.function.Function;
import net.dumbcode.projectnublar.api.fossil.BiomeGroup;
import net.dumbcode.projectnublar.api.fossil.FossilBase;
import net.dumbcode.projectnublar.api.fossil.FossilRarity;
import net.dumbcode.projectnublar.api.fossil.FossilSet;
import net.dumbcode.projectnublar.api.fossil.FossilTable;
import net.dumbcode.projectnublar.api.fossil.Quality;
import net.dumbcode.projectnublar.api.fossil.QualitySpread;
import net.dumbcode.projectnublar.api.fossil.SkeletonPieces;
import net.dumbcode.projectnublar.api.fossil.SpeciesSelector;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.registry.FossilBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;

/** Stateless fossil generation from one snapshot and one species per vein. */
public final class FossilFeature extends Feature<FossilConfiguration> {
    private static final List<Quality> QUALITY_ORDER = List.of(Quality.values());

    /** Creates the registered fossil feature. */
    public FossilFeature(Codec<FossilConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<FossilConfiguration> context) {
        var group = BiomeGroup.of(context.level().getBiome(context.origin()));
        return group != null && tryVein(context.level(), context.random(), context.origin(),
                group, FossilTable.current(), context.config());
    }

    /**
     * Places a vein using the supplied table, returning true if any host block changed.
     * For a skeleton cluster, positions past the skeleton plan stay host stone.
     */
    public boolean tryVein(WorldGenLevel level, RandomSource random, BlockPos origin,
                           BiomeGroup group, FossilTable table, FossilConfiguration config) {
        var form = config.form();
        int size = NublarConfig.veinSize(form.configKey());
        if (size <= 0 || level.isOutsideBuildHeight(origin)) {
            return false;
        }
        var species = SpeciesSelector.pick(level.getSeed(), origin, group, table);
        if (species == null) {
            return false;
        }
        double chance = FossilRarity.veinChance(species.periodRarity(), table.maxPeriodRarity(),
                species.biomePercent().get(group));
        if (random.nextDouble() >= chance) {
            return false;
        }

        // QualitySpread reads a weight more than once. Keep all reads in that roll consistent.
        int[] weights = new int[QUALITY_ORDER.size()];
        for (int i = 0; i < weights.length; i++) {
            weights[i] = NublarConfig.getQuality(QUALITY_ORDER.get(i).getName()).weight().getAsInt();
        }
        Quality base = QualitySpread.base(quality -> weights[quality.ordinal()], random);
        if (base == null) {
            return false;
        }
        double same = NublarConfig.qualitySpreadSame();
        double up = NublarConfig.qualitySpreadUp();
        double down = NublarConfig.qualitySpreadDown();
        if (same + up + down == 0) {
            return false;
        }
        var set = species.set();
        int total = set.totalWeight();
        if (total <= 0) {
            return false;
        }
        var positions = VeinShape.positions(origin, size, random);
        var plan = form.skeleton() ? SkeletonPieces.plan(set, size,
                NublarConfig.fossilOverMaxChance(), random) : List.<FossilSet.Entry>of();
        int limit = form.skeleton() ? plan.size() : positions.size();
        float discard = config.discardChanceOnAirExposure();
        Function<BlockPos, BlockState> adjacent = discard > 0 ? level::getBlockState : null;
        boolean placed = false;
        for (int i = 0; i < limit; i++) {
            var pos = positions.get(i);
            if (level.isOutsideBuildHeight(pos) || !level.ensureCanWrite(pos)) {
                continue;
            }
            var host = FossilBase.hostOf(level.getBlockState(pos));
            if (host == null) {
                continue;
            }
            var piece = form.skeleton() ? plan.get(i) : FossilRolls.pickWeighted(
                    random.nextInt(total), set.pieces(), FossilSet.Entry::weight);
            var quality = QualitySpread.near(base, random.nextDouble(), same, up, down);
            var state = FossilBlocks.state(species.species(), host, piece.piece(), quality, group);
            if (state != null && (adjacent == null || random.nextFloat() >= discard
                    || !isAdjacentToAir(adjacent, pos))) {
                placed |= level.setBlock(pos, state, Block.UPDATE_CLIENTS);
            }
        }
        return placed;
    }
}
