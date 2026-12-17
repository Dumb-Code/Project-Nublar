package net.dumbcode.projectnublar.worldgen;

import it.unimi.dsi.fastutil.HashCommon;
import it.unimi.dsi.fastutil.longs.LongSet;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.dumbcode.projectnublar.api.fossil.Band;
import net.dumbcode.projectnublar.api.fossil.BiomeGroup;
import net.dumbcode.projectnublar.api.fossil.DepthBand;
import net.dumbcode.projectnublar.api.fossil.FossilBase;
import net.dumbcode.projectnublar.api.fossil.FossilTable;
import net.dumbcode.projectnublar.block.AmberOreBlock;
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
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import org.jetbrains.annotations.Nullable;

/**
 * Stateless, thread-safe Amber Ore generation. A buried vein can move to the nearest cave wall
 * in its chunk and period band (D591). Each block records its final layer and biome group.
 * Blocks without room at the wall keep their original positions. {@link StructureGuard} reads
 * every block, so no ore lies in a structure and no vein moves to a structure's air (D929).
 */
public final class AmberOreFeature extends Feature<NoneFeatureConfiguration> {
    private static final String AMBER = "amber";

    /** Creates the amber feature with an empty data configuration. */
    public AmberOreFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        var origin = context.origin();
        var group = BiomeGroup.of(context.level().getBiome(origin));
        return group != null && placeVein(context.level(), context.random(), origin,
                FossilTable.current(), NublarConfig.fossilExposedVeinChance());
    }

    /** Places a vein without moving it, treating every build layer as the supplied period. */
    public boolean tryVein(WorldGenLevel level, RandomSource random, BlockPos origin,
                           DepthBand band) {
        var layers = new Band(level.getMinY(), level.getMaxY());
        return tryVein(level, random, origin, band, layers, 0.0);
    }

    /**
     * Tries a vein in the supplied period layers with the given chance of seeking a cave wall.
     * Returns true if any host changed. Only the original shape draws from {@code random}.
     */
    public boolean tryVein(WorldGenLevel level, RandomSource random, BlockPos origin,
                           DepthBand band, Band layers, double exposedVeinChance) {
        var table = new FossilTable(List.of(), Map.of(band, layers), 0);
        return placeVein(level, random, origin, table, exposedVeinChance);
    }

    private static boolean placeVein(WorldGenLevel level, RandomSource random, BlockPos origin,
                                     FossilTable table, double exposedVeinChance) {
        var period = table.depthBandAt(origin.getY());
        if (period == null || level.isOutsideBuildHeight(origin)) {
            return false;
        }
        var guard = StructureGuard.of(level, origin);
        var positions = VeinShape.positions(origin, NublarConfig.veinSize(AMBER), random);
        var own = new ArrayList<BlockPos>(positions.size());
        for (var pos : positions) {
            // The original shape can straddle periods. Only the move is limited to one.
            if (table.depthBandAt(pos.getY()) != null && hostGroup(level, guard, pos) != null) {
                own.add(pos);
            }
        }
        if (own.isEmpty()) {
            return false;
        }

        var targets = cavePositions(level, guard, origin, table.bands().get(period), own,
                exposedVeinChance);
        boolean placed = false;
        for (int i = 0; i < own.size(); i++) {
            var pos = i < targets.size() ? targets.get(i) : own.get(i);
            var host = FossilBase.hostOf(guard.stateAt(pos));
            var state = FossilBlocks.amber(host).defaultBlockState()
                    .setValue(AmberOreBlock.DEPTH_BAND, table.depthBandAt(pos.getY()))
                    .setValue(AmberOreBlock.BIOME_GROUP, BiomeGroup.of(level.getBiome(pos)));
            placed |= level.setBlock(pos, state, Block.UPDATE_CLIENTS);
        }
        return placed;
    }

    private static List<BlockPos> cavePositions(WorldGenLevel level, StructureGuard guard,
                                                BlockPos origin, Band layers,
                                                List<BlockPos> own, double chance) {
        if (chance <= 0) {
            return List.of();
        }
        var random = RandomSource.create(level.getSeed()
                ^ HashCommon.mix(origin.asLong() + AMBER.hashCode()));
        if (random.nextDouble() >= chance) {
            return List.of();
        }

        var positions = new long[own.size()];
        for (int i = 0; i < own.size(); i++) {
            positions[i] = own.get(i).asLong();
        }
        var ground = new LevelGround(level, guard, null, LongSet.of(positions));
        if (ground.touchesCaveAir()) {
            return List.of();
        }
        int minY = Math.max(layers.minY(), level.getMinY());
        int maxY = Math.min(layers.maxY(), level.getMaxY());
        var start = AirSeek.find(ground, AirSeek.area(origin, minY, maxY), origin);
        if (start == null) {
            return List.of();
        }
        return VeinShape.positions(start, own.size(), random,
                packed -> BlockPos.getY(packed) >= minY && BlockPos.getY(packed) <= maxY
                        && ground.isSite(BlockPos.of(packed)));
    }

    /** Returns the group of a writable host, or null where neither ore can start. */
    private static @Nullable BiomeGroup hostGroup(WorldGenLevel level, StructureGuard guard,
                                                  BlockPos pos) {
        if (level.isOutsideBuildHeight(pos) || !level.ensureCanWrite(pos)
                || FossilBase.hostOf(guard.stateAt(pos)) == null) {
            return null;
        }
        return BiomeGroup.of(level.getBiome(pos));
    }

    /**
     * Ground for both ores. Fossils require their own group, amber accepts any fossil group. The
     * guard reads its blocks: a structure has no site and no cave air.
     */
    record LevelGround(WorldGenLevel level, StructureGuard guard,
                       @Nullable BiomeGroup requiredGroup, LongSet rolled)
            implements AirSeek.Ground {
        @Override
        public boolean isCaveAir(BlockPos pos) {
            // Feature generation primes WORLD_SURFACE and loaded chunks keep it current too.
            return !level.isOutsideBuildHeight(pos) && guard.stateAt(pos).isAir()
                    && pos.getY() < level.getHeight(Heightmap.Types.WORLD_SURFACE, pos);
        }

        @Override
        public boolean isSite(BlockPos pos) {
            if (rolled.contains(pos.asLong())) {
                return false;
            }
            var group = hostGroup(level, guard, pos);
            return group != null && (requiredGroup == null || group == requiredGroup);
        }

        boolean touchesCaveAir() {
            var faces = Direction.values();
            var neighbor = new BlockPos.MutableBlockPos();
            for (var places = rolled.iterator(); places.hasNext();) {
                var pos = BlockPos.of(places.nextLong());
                for (var face : faces) {
                    if (isCaveAir(neighbor.setWithOffset(pos, face))) {
                        return true;
                    }
                }
            }
            return false;
        }
    }
}
