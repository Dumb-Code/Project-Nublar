package net.dumbcode.projectnublar.worldgen;

import com.mojang.serialization.Codec;
import it.unimi.dsi.fastutil.HashCommon;
import it.unimi.dsi.fastutil.longs.LongSet;
import java.util.ArrayList;
import java.util.List;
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
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import org.jetbrains.annotations.Nullable;

/** Stateless, thread-safe fossil generation from one snapshot and one species per vein. */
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
     * <p>With probability {@code exposedVeinChance}, a buried vein seeks the nearest cave wall
     * in its chunk, depth band and biome group (D591). A vein already touching cave air, or
     * without a suitable wall, stays in place. At zero no vein moves.
     *
     * <p>The move uses its own random source and preserves the rolled species, pieces and
     * qualities. Each block without room at the cave keeps its original position. The configured
     * discard chance still applies to blocks exposed to air.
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
     * to a cave wall.
     */
    private record Site(BlockPos origin, BiomeGroup group, double exposedVeinChance) {}

    private record Vein(Site site, FossilTable.Entry species, int size, VeinQuality quality) {}

    /** One block that a vein rolled at its own place: that place, its piece and its quality. */
    private record BlockRoll(BlockPos pos, String piece, Quality quality) {}

    /** The search area already limits sites to the build height and the species' depth band. */
    private record LevelGround(WorldGenLevel level, BiomeGroup group, LongSet rolled)
            implements AirSeek.Ground {
        @Override
        public boolean isCaveAir(BlockPos pos) {
            // Feature generation primes WORLD_SURFACE and loaded chunks keep it current too.
            return !level.isOutsideBuildHeight(pos) && level.getBlockState(pos).isAir()
                    && pos.getY() < level.getHeight(Heightmap.Types.WORLD_SURFACE, pos);
        }

        @Override
        public boolean isSite(BlockPos pos) {
            return !rolled.contains(pos.asLong()) && level.ensureCanWrite(pos)
                    && FossilBase.hostOf(level.getBlockState(pos)) != null
                    && BiomeGroup.of(level.getBiome(pos)) == group;
        }
    }

    /** Places each roll at the matching cave position or, when those run out, at home. */
    private static boolean placeBlocks(WorldGenLevel level, RandomSource random,
            FossilConfiguration config, Vein vein) {
        var rolls = rollBlocks(level, random, config.form(), vein);
        if (rolls.isEmpty()) {
            return false;
        }
        var targets = cavePositions(level, vein, config.form(), rolls);
        boolean placed = false;
        for (int i = 0; i < rolls.size(); i++) {
            var roll = rolls.get(i);
            var pos = i < targets.size() ? targets.get(i) : roll.pos();
            placed |= placeBlock(level, random, config, vein, pos, roll);
        }
        return placed;
    }

    /**
     * Returns the blocks that the vein places at its own place, in order: each position that can
     * hold a fossil of the species and gets a piece with a block. A skeleton cluster's positions
     * past its plan stay host stone.
     */
    private static List<BlockRoll> rollBlocks(WorldGenLevel level, RandomSource random,
                                              FossilForm form, Vein vein) {
        var species = vein.species();
        var set = species.set();
        int total = set.totalWeight();
        if (total <= 0) {
            return List.of();
        }
        var positions = VeinShape.positions(vein.site().origin(), vein.size(), random);
        var plan = form.skeleton() ? SkeletonPieces.plan(set, vein.size(),
                NublarConfig.fossilOverMaxChance(), random) : List.<FossilSet.Entry>of();
        int limit = form.skeleton() ? plan.size() : positions.size();
        var rolls = new ArrayList<BlockRoll>(limit);
        for (int i = 0; i < limit; i++) {
            var pos = positions.get(i);
            var host = hostAt(level, species, pos);
            if (host == null) {
                continue;
            }
            var piece = form.skeleton() ? plan.get(i) : FossilRolls.pickWeighted(
                    random.nextInt(total), set.pieces(), FossilSet.Entry::weight);
            var quality = vein.quality().forBlock(form, random);
            if (FossilBlocks.state(species.species(), host, piece.piece(), quality,
                    vein.site().group()) != null) {
                rolls.add(new BlockRoll(pos, piece.piece(), quality));
            }
        }
        return rolls;
    }

    /**
     * Places one rolled block at {@code pos}, the same check for a vein that stays and one that
     * moved: the position must hold a fossil of the species, and a block that touches air is
     * thrown away with the configured discard chance.
     */
    private static boolean placeBlock(WorldGenLevel level, RandomSource random,
            FossilConfiguration config, Vein vein, BlockPos pos, BlockRoll roll) {
        var species = vein.species();
        var host = hostAt(level, species, pos);
        if (host == null) {
            return false;
        }
        var state = FossilBlocks.state(species.species(), host, roll.piece(), roll.quality(),
                vein.site().group());
        float discard = config.discardChanceOnAirExposure();
        if (state == null || (discard > 0 && random.nextFloat() < discard
                && isAdjacentToAir(level::getBlockState, pos))) {
            return false;
        }
        return level.setBlock(pos, state, Block.UPDATE_CLIENTS);
    }

    /**
     * The host stone at {@code pos}, or null when the position cannot hold a fossil of the
     * species: outside the build height or the writable region, outside the species' depth
     * band, not host stone, or in a biome group that the species does not list.
     */
    private static @Nullable FossilBase hostAt(WorldGenLevel level, FossilTable.Entry species,
                                               BlockPos pos) {
        if (level.isOutsideBuildHeight(pos) || !level.ensureCanWrite(pos)
                || pos.getY() < species.depth().minY() || pos.getY() > species.depth().maxY()) {
            return null;
        }
        var host = FossilBase.hostOf(level.getBlockState(pos));
        if (host == null) {
            return null;
        }
        var group = BiomeGroup.of(level.getBiome(pos));
        return group == null || species.biomePercent().getInt(group) <= 0 ? null : host;
    }

    /** Returns the positions grown from a cave wall, or an empty list when the vein stays. */
    private static List<BlockPos> cavePositions(WorldGenLevel level, Vein vein, FossilForm form,
                                                 List<BlockRoll> rolls) {
        var site = vein.site();
        if (site.exposedVeinChance() <= 0) {
            return List.of();
        }
        // Mixed with the form, so veins of two forms at one place decide apart.
        var random = RandomSource.create(level.getSeed()
                ^ HashCommon.mix(site.origin().asLong() + form.configKey().hashCode()));
        if (random.nextDouble() >= site.exposedVeinChance()) {
            return List.of();
        }

        var positions = new long[rolls.size()];
        for (int i = 0; i < rolls.size(); i++) {
            positions[i] = rolls.get(i).pos().asLong();
        }
        var rolled = LongSet.of(positions);
        var ground = new LevelGround(level, site.group(), rolled);
        var faces = Direction.values();
        var neighbor = new BlockPos.MutableBlockPos();
        for (var roll : rolls) {
            for (var face : faces) {
                if (ground.isCaveAir(neighbor.setWithOffset(roll.pos(), face))) {
                    return List.of();
                }
            }
        }

        var depth = vein.species().depth();
        int minY = Math.max(depth.minY(), level.getMinY());
        int maxY = Math.min(depth.maxY(), level.getMaxY());
        var start = AirSeek.find(ground, AirSeek.area(site.origin(), minY, maxY), site.origin());
        if (start == null) {
            return List.of();
        }
        // Keep every original position free until we know how many blocks fit at the cave.
        return VeinShape.positions(start, rolls.size(), random,
                packed -> !rolled.contains(packed)
                        && hostAt(level, vein.species(), BlockPos.of(packed)) != null);
    }
}
