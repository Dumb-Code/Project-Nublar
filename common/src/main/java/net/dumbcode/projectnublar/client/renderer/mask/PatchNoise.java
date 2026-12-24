package net.dumbcode.projectnublar.client.renderer.mask;

/**
 * The chance behind a patch layout: numbers that depend only on the seed of the animal and a place
 * on its body, so an animal has the same patches after every load and on every computer.
 *
 * <p>The hash is splitmix64 on 64-bit whole numbers. The rest is plain sums on doubles, in a fixed
 * order, as in {@code tools/pigment/patterns.py}: both give the same blocks.
 */
final class PatchNoise {
    private static final long STEP = 0x9E37_79B9_7F4A_7C15L;
    private static final double TWO_TO_53 = 9_007_199_254_740_992.0;

    private final long start;

    /**
     * Makes one field of chance.
     *
     * @param seed the patch seed of the animal
     * @param salt which of the fields of this animal it is; two fields have nothing in common
     */
    PatchNoise(long seed, int salt) {
        this.start = mix(mix(seed) ^ salt);
    }

    /** Returns 64 random bits for three whole numbers. */
    long bits(long x, long y, long z) {
        return mix(mix(mix(start ^ x) ^ y) ^ z);
    }

    /** Returns a random value for three whole numbers: 0 or more, and less than 1. */
    double value(long x, long y, long z) {
        return (bits(x, y, z) >>> 11) / TWO_TO_53;
    }

    /**
     * Returns a smooth random value: it changes little between two near places and has no link
     * between places that are 2 × {@code cell} or more apart.
     *
     * @param x the place on x
     * @param y the place on y
     * @param z the place on z
     * @param cell the width of one hill of the noise, in the unit of the place
     * @return a value from -1 to 1
     */
    double smooth(double x, double y, double z, double cell) {
        double cornerX = Math.floor(x / cell);
        double cornerY = Math.floor(y / cell);
        double cornerZ = Math.floor(z / cell);
        double partX = eased(x / cell - cornerX);
        double partY = eased(y / cell - cornerY);
        double partZ = eased(z / cell - cornerZ);

        double total = 0;
        for (int i = 0; i < 2; i++) {
            for (int j = 0; j < 2; j++) {
                for (int k = 0; k < 2; k++) {
                    double weight = share(i, partX) * share(j, partY) * share(k, partZ);
                    total +=
                            weight
                                    * value(
                                            (long) cornerX + i,
                                            (long) cornerY + j,
                                            (long) cornerZ + k);
                }
            }
        }
        return 2 * total - 1;
    }

    private static double share(int corner, double part) {
        return corner == 1 ? part : 1 - part;
    }

    /** The way from one corner to the next as 0 to 1, slow at both ends. */
    private static double eased(double part) {
        return part * part * (3 - 2 * part);
    }

    private static long mix(long value) {
        long mixed = value + STEP;
        mixed = (mixed ^ mixed >>> 30) * 0xBF58_476D_1CE4_E5B9L;
        mixed = (mixed ^ mixed >>> 27) * 0x94D0_49BB_1331_11EBL;
        return mixed ^ mixed >>> 31;
    }
}
