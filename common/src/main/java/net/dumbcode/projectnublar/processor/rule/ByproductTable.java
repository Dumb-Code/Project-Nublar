package net.dumbcode.projectnublar.processor.rule;

/** Weighted selection from the Processor's five by-products. */
public final class ByproductTable {
    public static final int SAND = 0;
    public static final int GRAVEL = 1;
    public static final int IRON_NUGGET = 2;
    public static final int GOLD_NUGGET = 3;
    public static final int DIAMOND = 4;
    public static final int COUNT = 5;

    private ByproductTable() {
        throw new AssertionError();
    }

    /**
     * Returns the index selected by a roll in {@code [0, 1)}, or -1 when all weights are zero.
     *
     * @throws IllegalArgumentException if the table has the wrong length, a weight is negative, or
     *     the roll is outside its range
     */
    public static int pick(int[] weights, double roll) {
        if (weights.length != COUNT || !(roll >= 0.0 && roll < 1.0)) {
            throw new IllegalArgumentException(
                    "By-product count " + weights.length + ", roll " + roll);
        }
        long total = 0;
        for (int weight : weights) {
            if (weight < 0) {
                throw new IllegalArgumentException("Negative by-product weight " + weight);
            }
            total += weight;
        }
        long cumulative = 0;
        for (int index = 0; index < weights.length; index++) {
            cumulative += weights[index];
            if (total > 0 && roll < (double) cumulative / total) {
                return index;
            }
        }
        return -1;
    }
}
