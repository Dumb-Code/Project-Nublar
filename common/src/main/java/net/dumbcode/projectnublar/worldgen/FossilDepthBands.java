package net.dumbcode.projectnublar.worldgen;

import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * The split of the fossil column into one depth band per geological period (engineering backlog
 * M0.B00 "Fossil depth"). A species with no depth pair of its own takes its period's band.
 *
 * <p>Pure and stateless: safe on any thread. It has no Minecraft import, so unit tests pin the
 * exact layers.
 */
public final class FossilDepthBands {

    private FossilDepthBands() {
        throw new AssertionError("No instances");
    }

    /**
     * Splits the layers {@code bottomY} to {@code topY}, both included, into one band per period,
     * by period length. The bands touch with no gap and no overlap, so every layer belongs to
     * exactly one band; the oldest period is at the bottom and the youngest on top.
     *
     * <p>Each period first gets 1 layer. The rest of the layers are split by largest remainder:
     * each period gets the whole part of its share (rest × length ÷ total length), and the layers
     * still left go one each to the periods with the largest fractional parts; on a tie the older
     * period comes first.
     *
     * @param bottomY            the lowest layer of the column
     * @param topY               the highest layer of the column
     * @param periodsOldestFirst each period's name and length (any unit, for example million
     *                           years), oldest first
     * @return the band of each period, in the order of {@code periodsOldestFirst}; unmodifiable
     * @throws IllegalArgumentException if the column has fewer layers than there are periods, the
     *                                  list is empty, a length is less than 1, or a name repeats
     * @throws NullPointerException     if the list, an entry, a name or a length is null
     */
    public static Map<String, Band> split(int bottomY, int topY,
                                          List<Map.Entry<String, Integer>> periodsOldestFirst) {
        long[] lengths = checkedLengths(periodsOldestFirst);
        long layers = (long) topY - bottomY + 1;
        if (layers < lengths.length) {
            throw new IllegalArgumentException("The fossil column y " + bottomY + " to " + topY
                    + " has " + Math.max(layers, 0) + " layers, fewer than the " + lengths.length
                    + " periods");
        }
        long[] sizes = layerCounts(layers, lengths);
        Map<String, Band> bands = new LinkedHashMap<>();
        long minY = bottomY;
        for (int i = 0; i < sizes.length; i++) {
            long maxY = minY + sizes[i] - 1;
            bands.put(periodsOldestFirst.get(i).getKey(), new Band((int) minY, (int) maxY));
            minY = maxY + 1;
        }
        return Collections.unmodifiableMap(bands);
    }

    /** Returns the lengths in list order, after the checks that {@link #split} documents. */
    private static long[] checkedLengths(List<Map.Entry<String, Integer>> periods) {
        Objects.requireNonNull(periods, "periodsOldestFirst");
        if (periods.isEmpty()) {
            throw new IllegalArgumentException("No period to split the fossil column into");
        }
        long[] lengths = new long[periods.size()];
        Set<String> names = new HashSet<>();
        for (int i = 0; i < lengths.length; i++) {
            Map.Entry<String, Integer> period = Objects.requireNonNull(periods.get(i), "period");
            String name = Objects.requireNonNull(period.getKey(), "period name");
            int length = Objects.requireNonNull(period.getValue(), "period length");
            if (length < 1) {
                throw new IllegalArgumentException("Period " + name + " has length " + length
                        + "; a length is at least 1");
            }
            if (!names.add(name)) {
                throw new IllegalArgumentException("Period " + name + " is in the list twice");
            }
            lengths[i] = length;
        }
        return lengths;
    }

    /**
     * Returns the layers of each period: 1 each, plus a largest-remainder share of the rest. Long
     * arithmetic: rest × length stays below 2^63 for every pair of {@code int} y values and
     * {@code int} lengths.
     */
    private static long[] layerCounts(long layers, long[] lengths) {
        long totalLength = 0;
        for (long length : lengths) {
            totalLength += length;
        }
        long rest = layers - lengths.length;
        long[] sizes = new long[lengths.length];
        long[] remainders = new long[lengths.length];
        long left = rest;
        for (int i = 0; i < lengths.length; i++) {
            long share = rest * lengths[i];
            sizes[i] = 1 + share / totalLength;
            remainders[i] = share % totalLength;
            left -= share / totalLength;
        }
        // Fewer layers are left than there are periods, since each fractional part is below 1.
        for (; left > 0; left--) {
            int largest = 0;
            for (int i = 1; i < remainders.length; i++) {
                if (remainders[i] > remainders[largest]) {
                    largest = i;
                }
            }
            sizes[largest]++;
            remainders[largest] = -1;
        }
        return sizes;
    }

    /**
     * One period's band of the fossil column: the layers {@code minY} to {@code maxY}, both
     * included. Immutable.
     *
     * @param minY the lowest layer of the band
     * @param maxY the highest layer of the band, at least {@code minY}
     */
    public record Band(int minY, int maxY) {
        /**
         * Checks that the band holds at least one layer.
         *
         * @throws IllegalArgumentException if {@code minY} is above {@code maxY}
         */
        public Band {
            if (minY > maxY) {
                throw new IllegalArgumentException(
                        "Band min y " + minY + " is above max y " + maxY);
            }
        }
    }
}
