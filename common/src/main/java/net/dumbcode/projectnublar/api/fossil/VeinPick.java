package net.dumbcode.projectnublar.api.fossil;

import java.util.List;
import java.util.Objects;
import net.minecraft.util.RandomSource;
import org.jetbrains.annotations.Nullable;

/**
 * The species and height of one fossil vein try (D542). Immutable.
 *
 * <p>A try first picks a period, with a chance in proportion to its period rarity, among the
 * periods that have a species listed for the try's biome group. It then picks one species of that
 * period with equal chance, and then a height inside that species' depth band. No share is fixed:
 * the shares follow the species list, so a new species changes them with no code change.
 *
 * @param species the picked species
 * @param y the vein's height, inside the species' depth band
 */
public record VeinPick(FossilTable.Entry species, int y) {
    /** Requires the species. */
    public VeinPick {
        Objects.requireNonNull(species);
    }

    /**
     * Rolls one try. Thread-safe: it reads only the immutable table and the try's own random
     * source, so worldgen workers can call it. A period's rarity is that of its first species in
     * the table that lists the group; the table gives all species of a period the same rarity.
     *
     * @param table the fossil table snapshot
     * @param group the biome group at the try's place
     * @param random the try's own random source
     * @return the pick, or null when no period with a positive rarity has a species listed for the
     *     group
     */
    public static @Nullable VeinPick roll(
            FossilTable table, BiomeGroup group, RandomSource random) {
        List<FossilTable.Entry> species = table.species();
        double total = 0;
        for (int i = 0; i < species.size(); i++) {
            if (opensPeriod(species, i, group)) {
                total += weight(species.get(i));
            }
        }
        if (total <= 0) {
            return null;
        }
        String period = pickPeriod(species, group, random.nextDouble() * total);
        FossilTable.Entry picked = pickSpecies(species, group, period, random);
        return new VeinPick(picked, heightIn(picked.depth(), random));
    }

    /** Whether the entry is the first one of its period that lists the group. */
    private static boolean opensPeriod(
            List<FossilTable.Entry> species, int index, BiomeGroup group) {
        FossilTable.Entry entry = species.get(index);
        if (!isListed(entry, group)) {
            return false;
        }
        for (int i = 0; i < index; i++) {
            FossilTable.Entry earlier = species.get(i);
            if (earlier.period().equals(entry.period()) && isListed(earlier, group)) {
                return false;
            }
        }
        return true;
    }

    private static boolean isListed(FossilTable.Entry entry, BiomeGroup group) {
        return entry.biomePercent().getOrDefault(group, 0) > 0;
    }

    private static double weight(FossilTable.Entry entry) {
        return Math.max(0, entry.periodRarity());
    }

    private static String pickPeriod(
            List<FossilTable.Entry> species, BiomeGroup group, double target) {
        String last = null;
        double cumulative = 0;
        for (int i = 0; i < species.size(); i++) {
            FossilTable.Entry entry = species.get(i);
            if (opensPeriod(species, i, group) && weight(entry) > 0) {
                last = entry.period();
                cumulative += weight(entry);
                if (target < cumulative) {
                    return last;
                }
            }
        }
        // Reached only by rounding in the sum: the caller checked that a positive weight exists.
        return Objects.requireNonNull(last);
    }

    private static FossilTable.Entry pickSpecies(
            List<FossilTable.Entry> species, BiomeGroup group, String period, RandomSource random) {
        int count = 0;
        for (int i = 0; i < species.size(); i++) {
            if (isOfPeriod(species.get(i), group, period)) {
                count++;
            }
        }
        int remaining = random.nextInt(count);
        for (int i = 0; i < species.size(); i++) {
            FossilTable.Entry entry = species.get(i);
            if (!isOfPeriod(entry, group, period)) {
                continue;
            }
            if (remaining == 0) {
                return entry;
            }
            remaining--;
        }
        throw new IllegalStateException("No species of period " + period + " lists " + group);
    }

    private static boolean isOfPeriod(FossilTable.Entry entry, BiomeGroup group, String period) {
        return entry.period().equals(period) && isListed(entry, group);
    }

    /** A long span keeps a data pack band wider than the int range from overflowing. */
    private static int heightIn(Band depth, RandomSource random) {
        long layers = (long) depth.maxY() - depth.minY() + 1;
        return (int) (depth.minY() + (long) (random.nextDouble() * layers));
    }
}
