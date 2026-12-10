package net.dumbcode.projectnublar.worldgen;

import com.mojang.serialization.Codec;
import java.util.List;
import java.util.function.Function;
import net.dumbcode.projectnublar.api.fossil.BiomeGroup;
import net.dumbcode.projectnublar.api.fossil.FossilBase;
import net.dumbcode.projectnublar.api.fossil.FossilRarity;
import net.dumbcode.projectnublar.api.fossil.FossilRolls;
import net.dumbcode.projectnublar.api.fossil.FossilSet;
import net.dumbcode.projectnublar.api.fossil.FossilTable;
import net.dumbcode.projectnublar.api.fossil.Quality;
import net.dumbcode.projectnublar.api.fossil.QualitySpread;
import net.dumbcode.projectnublar.api.fossil.SkeletonPieces;
import net.dumbcode.projectnublar.api.fossil.VeinPick;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.registry.FossilBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import org.jetbrains.annotations.Nullable;

/** Stateless fossil generation from one snapshot and one species per vein. */
public final class FossilFeature extends Feature<FossilConfiguration> {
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
     * Runs one fossil try with the supplied table, returning true if any host block changed.
     * {@code group} is the biome group at {@code origin}, the try's column height: the try picks
     * its period and species there ({@link VeinPick}, D542). The vein goes to the picked height in
     * the column of {@code origin} and takes the biome group of that height for its vein chance
     * and its blocks. A height in no fossil group places nothing.
     */
    public boolean tryVein(WorldGenLevel level, RandomSource random, BlockPos origin,
                           BiomeGroup group, FossilTable table, FossilConfiguration config) {
        var pick = VeinPick.roll(table, group, random);
        if (pick == null) {
            return false;
        }
        var veinOrigin = origin.atY(pick.y());
        // Biomes are 3D: a cave biome can lie under a desert, so read the vein's own height.
        var veinGroup = BiomeGroup.of(level.getBiome(veinOrigin));
        return veinGroup != null && placeVein(level, random, veinOrigin, veinGroup,
                pick.species(), table.maxPeriodRarity(), config);
    }

    /**
     * Places one vein of {@code species} at {@code origin} if its vein chance passes, returning
     * true if any host block changed. The vein chance is the species' period rarity over
     * {@code maxPeriodRarity}, times its percentage in {@code group}. For a skeleton cluster,
     * positions past the skeleton plan stay host stone.
     */
    public boolean placeVein(WorldGenLevel level, RandomSource random, BlockPos origin,
                             BiomeGroup group, FossilTable.Entry species, double maxPeriodRarity,
                             FossilConfiguration config) {
        var form = config.form();
        int size = NublarConfig.veinSize(form.configKey());
        if (size <= 0 || level.isOutsideBuildHeight(origin)) {
            return false;
        }
        double chance = FossilRarity.veinChance(species.periodRarity(), maxPeriodRarity,
                species.biomePercent().getInt(group));
        if (random.nextDouble() >= chance) {
            return false;
        }
        var quality = VeinQuality.pick(random);
        return quality != null && placeBlocks(level, random, config,
                new Vein(origin, group, species, size, quality));
    }

    private record VeinQuality(Quality base, double same, double up, double down) {
        private static @Nullable VeinQuality pick(RandomSource random) {
            var base = QualitySpread.base(
                    q -> NublarConfig.getQuality(q.getName()).weight().getAsInt(), random);
            double same = NublarConfig.qualitySpreadSame();
            double up = NublarConfig.qualitySpreadUp();
            double down = NublarConfig.qualitySpreadDown();
            if (base == null || same + up + down == 0) {
                return null;
            }
            return new VeinQuality(base, same, up, down);
        }

        private Quality forBlock(FossilForm form, RandomSource random) {
            return form == FossilForm.SINGLE_ORE ? base
                    : QualitySpread.near(base, random.nextDouble(), same, up, down);
        }
    }

    private record Vein(BlockPos origin, BiomeGroup group, FossilTable.Entry species, int size,
                        VeinQuality quality) {}

    private static boolean placeBlocks(WorldGenLevel level, RandomSource random,
            FossilConfiguration config, Vein vein) {
        var form = config.form();
        var species = vein.species();
        var set = species.set();
        int total = set.totalWeight();
        if (total <= 0) {
            return false;
        }
        var positions = VeinShape.positions(vein.origin(), vein.size(), random);
        var plan = form.skeleton() ? SkeletonPieces.plan(set, vein.size(),
                NublarConfig.fossilOverMaxChance(), random) : List.<FossilSet.Entry>of();
        int limit = form.skeleton() ? plan.size() : positions.size();
        float discard = config.discardChanceOnAirExposure();
        Function<BlockPos, BlockState> adjacent = discard > 0 ? level::getBlockState : null;
        boolean placed = false;
        for (int i = 0; i < limit; i++) {
            var pos = positions.get(i);
            if (level.isOutsideBuildHeight(pos) || !level.ensureCanWrite(pos)
                    || pos.getY() < species.depth().minY() || pos.getY() > species.depth().maxY()) {
                continue;
            }
            var host = FossilBase.hostOf(level.getBlockState(pos));
            if (host == null) {
                continue;
            }
            var destination = BiomeGroup.of(level.getBiome(pos));
            if (destination == null || species.biomePercent().getInt(destination) <= 0) {
                continue;
            }
            var piece = form.skeleton() ? plan.get(i) : FossilRolls.pickWeighted(
                    random.nextInt(total), set.pieces(), FossilSet.Entry::weight);
            var state = FossilBlocks.state(species.species(), host, piece.piece(),
                    vein.quality().forBlock(form, random), vein.group());
            if (state != null && (adjacent == null || random.nextFloat() >= discard
                    || !isAdjacentToAir(adjacent, pos))) {
                placed |= level.setBlock(pos, state, Block.UPDATE_CLIENTS);
            }
        }
        return placed;
    }
}
