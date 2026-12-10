package net.dumbcode.projectnublar.worldgen;

import com.mojang.serialization.Codec;
import it.unimi.dsi.fastutil.HashCommon;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import net.dumbcode.projectnublar.api.fossil.Band;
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
    /** The exposed-vein chance of a vein that never moves. */
    private static final double NO_EXPOSED_VEIN = 0.0;

    /** Creates the registered fossil feature. */
    public FossilFeature(Codec<FossilConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<FossilConfiguration> context) {
        var group = BiomeGroup.of(context.level().getBiome(context.origin()));
        return group != null && tryVein(context.level(), context.random(), context.origin(),
                group, FossilTable.current(), context.config(),
                NublarConfig.fossilExposedVeinChance());
    }

    /**
     * Runs one fossil try with the supplied table, returning true if any host block changed.
     * {@code group} is the biome group at {@code origin}, the try's column height: the try picks
     * its period and species there ({@link VeinPick}, D542). The vein goes to the picked height in
     * the column of {@code origin} and takes the biome group of that height for its vein chance
     * and its blocks. A height in no fossil group places nothing.
     *
     * <p>With the chance {@code exposedVeinChance}, the vein then moves to a block that touches
     * air (D553): a host block of its biome group, inside its species' depth band, that
     * {@link AirSeek} finds near the vein. The vein places there the blocks it would have placed
     * at its own place, with the same pieces and qualities, grown through host blocks of its band.
     * So the move changes no block count, species, piece, quality or biome group. The move draws
     * from its own random source, made from the world seed and the vein's place, so every later
     * roll of {@code random} is the same as with no move. At 0 no vein moves.
     */
    public boolean tryVein(WorldGenLevel level, RandomSource random, BlockPos origin,
                           BiomeGroup group, FossilTable table, FossilConfiguration config,
                           double exposedVeinChance) {
        var pick = VeinPick.roll(table, group, random);
        if (pick == null) {
            return false;
        }
        var veinOrigin = origin.atY(pick.y());
        // Biomes are 3D: a cave biome can lie under a desert, so read the vein's own height.
        var veinGroup = BiomeGroup.of(level.getBiome(veinOrigin));
        return veinGroup != null && placeVein(level, random,
                new Site(veinOrigin, veinGroup, exposedVeinChance), pick.species(),
                table.maxPeriodRarity(), config);
    }

    /**
     * Places one vein of {@code species} at {@code origin} if its vein chance passes, returning
     * true if any host block changed. The vein chance is the species' period rarity over
     * {@code maxPeriodRarity}, times its percentage in {@code group}. For a skeleton cluster,
     * positions past the skeleton plan stay host stone. The vein never moves to touch air.
     */
    public boolean placeVein(WorldGenLevel level, RandomSource random, BlockPos origin,
                             BiomeGroup group, FossilTable.Entry species, double maxPeriodRarity,
                             FossilConfiguration config) {
        return placeVein(level, random, new Site(origin, group, NO_EXPOSED_VEIN), species,
                maxPeriodRarity, config);
    }

    private boolean placeVein(WorldGenLevel level, RandomSource random, Site site,
                              FossilTable.Entry species, double maxPeriodRarity,
                              FossilConfiguration config) {
        var form = config.form();
        int size = NublarConfig.veinSize(form.configKey());
        if (size <= 0 || level.isOutsideBuildHeight(site.origin())) {
            return false;
        }
        double chance = FossilRarity.veinChance(species.periodRarity(), maxPeriodRarity,
                species.biomePercent().getInt(site.group()));
        if (random.nextDouble() >= chance) {
            return false;
        }
        var quality = VeinQuality.pick(random);
        return quality != null && placeBlocks(level, random, config,
                new Vein(site, species, size, quality));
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

    /**
     * The place picked for a vein, the biome group it takes there, and the chance that it moves
     * to a block that touches air.
     */
    private record Site(BlockPos origin, BiomeGroup group, double exposedVeinChance) {}

    private record Vein(Site site, FossilTable.Entry species, int size, VeinQuality quality) {}

    /** One block that a vein places: its place, piece, quality and state at that place. */
    private record VeinBlock(BlockPos pos, String piece, Quality quality, BlockState state) {}

    /** A start that touches air for a vein that moves, and the move's own random source. */
    private record Exposure(BlockPos start, RandomSource random) {}

    /** The world blocks that the air search reads, for a vein of one biome group. */
    private record LevelGround(WorldGenLevel level, BiomeGroup group) implements AirSeek.Ground {
        @Override
        public boolean isAir(BlockPos pos) {
            return level.getBlockState(pos).isAir();
        }

        @Override
        public boolean isSite(BlockPos pos) {
            return FossilBase.hostOf(level.getBlockState(pos)) != null
                    && BiomeGroup.of(level.getBiome(pos)) == group;
        }
    }

    /**
     * Rolls the vein's blocks at its own place, as with no move, then places them there or, if
     * the vein moves, at its start that touches air.
     */
    private static boolean placeBlocks(WorldGenLevel level, RandomSource random,
            FossilConfiguration config, Vein vein) {
        var form = config.form();
        var species = vein.species();
        var set = species.set();
        int total = set.totalWeight();
        if (total <= 0) {
            return false;
        }
        var site = vein.site();
        var positions = VeinShape.positions(site.origin(), vein.size(), random);
        var plan = form.skeleton() ? SkeletonPieces.plan(set, vein.size(),
                NublarConfig.fossilOverMaxChance(), random) : List.<FossilSet.Entry>of();
        int limit = form.skeleton() ? plan.size() : positions.size();
        float discard = config.discardChanceOnAirExposure();
        Function<BlockPos, BlockState> adjacent = discard > 0 ? level::getBlockState : null;
        var blocks = new ArrayList<VeinBlock>(limit);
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
            var blockQuality = vein.quality().forBlock(form, random);
            var state = FossilBlocks.state(species.species(), host, piece.piece(), blockQuality,
                    site.group());
            if (state != null && (adjacent == null || random.nextFloat() >= discard
                    || !isAdjacentToAir(adjacent, pos))) {
                blocks.add(new VeinBlock(pos, piece.piece(), blockQuality, state));
            }
        }
        if (blocks.isEmpty()) {
            return false;
        }
        var exposure = findExposure(level, site, species.depth(), form);
        return exposure == null ? setBlocks(level, blocks)
                : moveBlocks(level, vein, blocks, exposure);
    }

    private static boolean setBlocks(WorldGenLevel level, List<VeinBlock> blocks) {
        boolean placed = false;
        for (var block : blocks) {
            placed |= level.setBlock(block.pos(), block.state(), Block.UPDATE_CLIENTS);
        }
        return placed;
    }

    /**
     * Returns where the vein moves to touch air, or null when it stays: the chance fails, or the
     * search finds no host block of the vein's group in its band that touches air.
     */
    private static @Nullable Exposure findExposure(WorldGenLevel level, Site site, Band depth,
                                                   FossilForm form) {
        if (site.exposedVeinChance() <= 0) {
            return null;
        }
        // Mixed with the form, so veins of two forms at one place decide apart.
        var random = RandomSource.create(level.getSeed()
                ^ HashCommon.mix(site.origin().asLong() + form.configKey().hashCode()));
        int minY = Math.max(depth.minY(), level.getMinY());
        int maxY = Math.min(depth.maxY(), level.getMaxY());
        if (random.nextDouble() >= site.exposedVeinChance() || minY > maxY) {
            return null;
        }
        var start = AirSeek.find(new LevelGround(level, site.group()),
                AirSeek.area(site.origin(), minY, maxY), random);
        return start == null ? null : new Exposure(start, random);
    }

    /**
     * Places the vein's blocks, in order, on host blocks of its band grown from the start: the
     * same pieces and qualities, each with the host it lands on. A block that finds no room there
     * is dropped.
     */
    private static boolean moveBlocks(WorldGenLevel level, Vein vein, List<VeinBlock> blocks,
                                      Exposure exposure) {
        var species = vein.species();
        var positions = VeinShape.positions(exposure.start(), blocks.size(), exposure.random(),
                packed -> isFillable(level, species.depth(), packed));
        boolean placed = false;
        for (int i = 0; i < positions.size(); i++) {
            var pos = positions.get(i);
            if (!level.ensureCanWrite(pos)) {
                continue;
            }
            var host = FossilBase.hostOf(level.getBlockState(pos));
            var destination = BiomeGroup.of(level.getBiome(pos));
            if (host == null || destination == null
                    || species.biomePercent().getInt(destination) <= 0) {
                continue;
            }
            var block = blocks.get(i);
            var state = FossilBlocks.state(species.species(), host, block.piece(),
                    block.quality(), vein.site().group());
            if (state != null) {
                placed |= level.setBlock(pos, state, Block.UPDATE_CLIENTS);
            }
        }
        return placed;
    }

    /**
     * Whether the packed position is a host block inside the band: where a vein that moved to
     * touch air may grow.
     */
    private static boolean isFillable(WorldGenLevel level, Band depth, long packed) {
        int y = BlockPos.getY(packed);
        return y >= depth.minY() && y <= depth.maxY()
                && FossilBase.hostOf(level.getBlockState(BlockPos.of(packed))) != null;
    }
}
