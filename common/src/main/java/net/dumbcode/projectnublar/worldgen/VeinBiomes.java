package net.dumbcode.projectnublar.worldgen;

import net.dumbcode.projectnublar.api.fossil.BiomeGroup;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.Heightmap;
import org.jetbrains.annotations.Nullable;

/** Stateless fossil and amber biome rules for world generation workers. */
public final class VeinBiomes {
    private static final TagKey<Biome> IS_CAVE =
            TagKey.create(Registries.BIOME, Identifier.fromNamespaceAndPath("c", "is_cave"));

    private VeinBiomes() {
        throw new AssertionError("No instances");
    }

    /**
     * Returns the group for a try, vein or block, or null where neither ore can form. Excluded
     * biomes and fossil caves keep their own rules. Other caves take the group of the surface in
     * the same column, at most once.
     */
    public static @Nullable BiomeGroup groupAt(LevelReader level, BlockPos pos) {
        var biome = level.getBiome(pos);
        if (!followsSurface(biome)) {
            return BiomeGroup.of(biome);
        }

        var surface = level.getBiome(level.getHeightmapPos(Heightmap.Types.WORLD_SURFACE, pos));
        return followsSurface(surface) ? null : BiomeGroup.of(surface);
    }

    static boolean followsSurface(Holder<Biome> biome) {
        return !biome.is(BiomeGroup.NONE) && !biome.is(BiomeGroup.CAVES.tag()) && biome.is(IS_CAVE);
    }
}
