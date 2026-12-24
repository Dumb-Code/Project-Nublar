package net.dumbcode.projectnublar.client.renderer.mask;

/**
 * The chance behind a patch layout: numbers that depend only on the seed of the animal and a place
 * on its body, so an animal has the same patches after every load and on every computer.
 *
 * <p>All of it is whole-number maths on 64 bits, so another program can give the same numbers.
 */
final class PatchNoise {
    /** The noise runs from -RANGE to RANGE. */
    static final int RANGE = 512;

    private static final long STEP = 0x9E37_79B9_7F4A_7C15L;
    private static final int ONE = 256;

    private final long seed;

    /**
     * Makes one field of noise.
     *
     * @param seed the seed of the animal
     * @param field which of the fields of this animal it is; two fields have nothing in common
     */
    PatchNoise(long seed, int field) {
        this.seed = mix(seed + field * STEP);
    }

    /** Returns 32 random bits for a place. */
    int hash(int x, int y, int z) {
        long value = mix(seed + x * STEP);
        value = mix(value + y * STEP);
        value = mix(value + z * STEP);
        return (int) (value >>> 32);
    }

    /** Returns a random whole number from 0 up to, but not with, {@code bound} for a place. */
    int below(int bound, int x, int y) {
        return (int) ((hash(x, y, 0) & 0xFFFF_FFFFL) * bound >>> 32);
    }

    /**
     * Returns a smooth random value: it changes little between neighbour cells and has no link
     * between cells that are 2 × {@code size} or more apart.
     *
     * @param x the cell on x; a cell is one unit of the model wide
     * @param y the cell on y
     * @param z the cell on z
     * @param size the width of one hill of the noise in cells, 1 or more
     * @return a value from -{@link #RANGE} to {@link #RANGE}
     */
    int smooth(int x, int y, int z, int size) {
        int cornerX = Math.floorDiv(x, size);
        int cornerY = Math.floorDiv(y, size);
        int cornerZ = Math.floorDiv(z, size);
        int partX = eased(Math.floorMod(x, size), size);
        int partY = eased(Math.floorMod(y, size), size);
        int partZ = eased(Math.floorMod(z, size), size);

        int near = side(cornerX, cornerY, cornerZ, partX, partY);
        int far = side(cornerX, cornerY, cornerZ + 1, partX, partY);
        return between(near, far, partZ) - RANGE;
    }

    private int side(int x, int y, int z, int partX, int partY) {
        int top = between(corner(x, y, z), corner(x + 1, y, z), partX);
        int bottom = between(corner(x, y + 1, z), corner(x + 1, y + 1, z), partX);
        return between(top, bottom, partY);
    }

    private int corner(int x, int y, int z) {
        return (hash(x, y, z) >>> 1) % (2 * RANGE + 1);
    }

    private static int between(int from, int to, int part) {
        return from + ((to - from) * part >> 8);
    }

    /** The way from one corner to the next as 0 to 256, slow at both ends. */
    private static int eased(int cell, int size) {
        int part = cell * ONE / size;
        return part * part * (3 * ONE - 2 * part) >> 16;
    }

    private static long mix(long value) {
        long mixed = (value ^ value >>> 30) * 0xBF58_476D_1CE4_E5B9L;
        mixed = (mixed ^ mixed >>> 27) * 0x94D0_49BB_1331_11EBL;
        return mixed ^ mixed >>> 31;
    }
}
