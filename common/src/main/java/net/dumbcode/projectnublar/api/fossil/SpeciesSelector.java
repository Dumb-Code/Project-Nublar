package net.dumbcode.projectnublar.api.fossil;

import java.util.List;
import net.dumbcode.projectnublar.worldgen.FossilDepthBands.Band;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.RandomSupport;
import org.jetbrains.annotations.Nullable;

/** Stateless species selection from an immutable fossil table. */
public final class SpeciesSelector {
    private static final int CELL_SHIFT = 3;

    private SpeciesSelector() {
        throw new AssertionError("No instances");
    }

    /** Mixes the world seed and the three cell coordinates into a deterministic 64-bit seed. */
    public static long cellSeed(long worldSeed, int cellX, int cellY, int cellZ) {
        long seed = RandomSupport.mixStafford13(worldSeed ^ cellX);
        seed = RandomSupport.mixStafford13(seed ^ cellY);
        return RandomSupport.mixStafford13(seed ^ cellZ);
    }

    /** Selects among the species valid at the origin, using the seed of its eight-block cell. */
    public static @Nullable FossilTable.Entry pick(long worldSeed, BlockPos origin,
                                                  BiomeGroup group, FossilTable table) {
        var candidates = table.validAt(origin.getY(), group);
        if (candidates.isEmpty()) {
            return null;
        }
        long seed = cellSeed(worldSeed, origin.getX() >> CELL_SHIFT, origin.getY() >> CELL_SHIFT,
                origin.getZ() >> CELL_SHIFT);
        return candidates.get(Math.floorMod(seed, candidates.size()));
    }

    /** Rolls the amber species against the currently published server table. */
    public static @Nullable Identifier rollAmber(DepthBand depth, BiomeGroup biomeGroup,
                                                 RandomSource random) {
        return rollAmber(depth, biomeGroup, random.nextDouble(), FossilTable.current());
    }

    /**
     * Rolls by amber weight among species overlapping the band and listing the biome group.
     * With no positive candidate, returns the nearest species by depth, breaking ties by id.
     * An absent band leaves every species tied. An empty table gives null.
     */
    public static @Nullable Identifier rollAmber(DepthBand depth, BiomeGroup biomeGroup,
                                                 double roll, FossilTable table) {
        List<FossilTable.Entry> species = table.species();
        if (species.isEmpty()) {
            return null;
        }
        Band band = table.bands().get(depth);
        if (band == null) {
            return species.getFirst().species();
        }
        double largest = 0;
        long nearestDistance = Long.MAX_VALUE;
        FossilTable.Entry nearest = species.getFirst();
        for (int i = 0; i < species.size(); i++) {
            var entry = species.get(i);
            long distance = distance(band, entry.depth());
            if (distance < nearestDistance) {
                nearestDistance = distance;
                nearest = entry;
            }
            if (distance == 0 && entry.biomePercent().containsKey(biomeGroup)) {
                largest = Math.max(largest, entry.amberWeight());
            }
        }
        if (largest == 0) {
            return nearest.species();
        }

        // Scaling by the largest weight keeps finite data-pack weights summable.
        double total = 0;
        for (int i = 0; i < species.size(); i++) {
            total += amberWeight(species.get(i), band, biomeGroup) / largest;
        }
        double target = roll * total;
        double cumulative = 0;
        Identifier last = nearest.species();
        for (int i = 0; i < species.size(); i++) {
            var entry = species.get(i);
            double weight = amberWeight(entry, band, biomeGroup);
            if (weight > 0) {
                last = entry.species();
                cumulative += weight / largest;
                if (target < cumulative) {
                    return last;
                }
            }
        }
        return last;
    }

    private static double amberWeight(FossilTable.Entry entry, Band band, BiomeGroup biomeGroup) {
        return distance(band, entry.depth()) == 0 && entry.biomePercent().containsKey(biomeGroup)
                ? Math.max(0, entry.amberWeight()) : 0;
    }

    private static long distance(Band first, Band second) {
        return Math.max(0L, Math.max((long) first.minY() - second.maxY(),
                (long) second.minY() - first.maxY()));
    }
}
