package net.dumbcode.projectnublar.client.vehicle;

import java.util.Arrays;

/**
 * The block columns that a light of a vehicle can reach, by their place: the pieces of their tops
 * that the player sees from above, how much light each piece has, and what of a column stands in
 * the way of the light.
 *
 * <p>The grid is a torus: it is larger than the light, so no two columns share a cell.
 *
 * <p>Client thread only.
 */
final class LitColumns {
    /** Stands for a cell with no column; no block has this place. */
    private static final long NONE = Long.MIN_VALUE;

    /** A top this far under the edge of a shade is still lit; at twice of it it is dark. */
    private static final double SHADE_EDGE = 0.5;

    final int mask;
    final int shift;
    private final long[] place;

    /** Per cell: its first quad and the number of its quads. */
    final int[] first;

    final int[] count;

    /** Per cell: the height of the road there. Beside a wall and a pit it is that before them. */
    final double[] road;

    /** Per cell: how high the part that stops light stands over the road, in blocks. */
    final double[] stands;

    /** Per cell: how high that part stands over all that the vehicle could stand on there. */
    final double[] over;

    int quads;
    final int[] quadX;
    final int[] quadZ;

    /** Per quad: its sides inside its block, 0 to 1. */
    final float[] west;

    final float[] east;
    final float[] north;
    final float[] south;
    final double[] top;

    /** Per quad: the share of light that it goes to, that it has, and that it had. */
    final double[] wanted;

    final double[] share;
    final double[] oldShare;

    /**
     * Makes an empty grid.
     *
     * @param size the side of the grid in blocks, a power of two
     * @param mostQuads the most pieces that it can hold
     */
    LitColumns(int size, int mostQuads) {
        mask = size - 1;
        shift = Integer.numberOfTrailingZeros(size);
        int cells = size * size;
        place = new long[cells];
        first = new int[cells];
        count = new int[cells];
        road = new double[cells];
        stands = new double[cells];
        over = new double[cells];
        quadX = new int[mostQuads];
        quadZ = new int[mostQuads];
        west = new float[mostQuads];
        east = new float[mostQuads];
        north = new float[mostQuads];
        south = new float[mostQuads];
        top = new double[mostQuads];
        wanted = new double[mostQuads];
        share = new double[mostQuads];
        oldShare = new double[mostQuads];
        clear();
    }

    void clear() {
        Arrays.fill(place, NONE);
        quads = 0;
    }

    private static long key(int x, int z) {
        return (long) x << 32 | z & 0xFFFFFFFFL;
    }

    /** Returns the cell that a column has in the grid, also when it was not read. */
    int cell(int x, int z) {
        return (z & mask) << shift | x & mask;
    }

    /** Adds a column with no quad. It is all road until its blocks say more. */
    void put(int x, int z, double roadHeight) {
        int cell = cell(x, z);
        place[cell] = key(x, z);
        first[cell] = quads;
        count[cell] = 0;
        road[cell] = roadHeight;
        stands[cell] = 0.0;
        over[cell] = 0.0;
    }

    /** Returns the cell of a column that was read, or −1. */
    int find(int x, int z) {
        int cell = cell(x, z);
        return place[cell] == key(x, z) ? cell : -1;
    }

    /** Returns the quad of a column whose top is the nearest to a height, or −1. */
    int nearest(int x, int z, double height) {
        int cell = find(x, z);
        int best = -1;
        if (cell >= 0) {
            for (int quad = first[cell]; quad < first[cell] + count[cell]; quad++) {
                if (best < 0 || Math.abs(top[quad] - height) < Math.abs(top[best] - height)) {
                    best = quad;
                }
            }
        }
        return best;
    }

    /** Returns whether a column can throw a shade: a part of it stands higher than the lamps. */
    boolean isHigh(int cell, double lampUp) {
        return Math.max(stands[cell], over[cell]) > lampUp;
    }

    /**
     * Returns how dark a top is behind what stands between the lamps and it, 0 to 1. A line goes
     * from the lamps over each thing that is higher than they are, and what lies well under that
     * line gets no light.
     *
     * <p>Heights count in two ways, and the darker answer holds. Over the road that leads there: so
     * a wall stays a wall while a kerb tilts the vehicle. And over all that the vehicle could stand
     * on there: so a hill throws a shade too, although the road goes up its steps.
     *
     * @param quad the top
     * @param ownOver how high it lies over all that the vehicle could stand on there
     * @param lampX the point between the lamps
     * @param lampZ the point between the lamps
     * @param lampUp the height of the lamps over the ground
     */
    double shade(int quad, double ownOver, double lampX, double lampZ, double lampUp) {
        int x = quadX[quad];
        int z = quadZ[quad];
        double wayX = lampX - (x + 0.5);
        double wayZ = lampZ - (z + 0.5);
        double way = Math.sqrt(wayX * wayX + wayZ * wayZ);
        if (way <= 1.0) {
            return 0.0;
        }
        double own = top[quad] - road[cell(x, z)];

        // The way from border to border of the columns, in blocks from the middle of this one.
        int stepX = wayX > 0.0 ? 1 : -1;
        int stepZ = wayZ > 0.0 ? 1 : -1;
        double perX = way / Math.abs(wayX);
        double perZ = way / Math.abs(wayZ);
        double nextX = 0.5 * perX;
        double nextZ = 0.5 * perZ;
        double dark = 0.0;
        while (Math.min(nextX, nextZ) < way) {
            double enters = Math.min(nextX, nextZ);
            if (nextX < nextZ) {
                x += stepX;
                nextX += perX;
            } else {
                z += stepZ;
                nextZ += perZ;
            }
            int between = find(x, z);
            if (between >= 0 && isHigh(between, lampUp)) {
                double leaves = Math.min(way, Math.min(nextX, nextZ));
                double spread = way / (way - (enters + leaves) / 2.0);
                dark = Math.max(dark, darkness(stands[between], lampUp, spread, own));
                dark = Math.max(dark, darkness(over[between], lampUp, spread, ownOver));
            }
        }
        return dark;
    }

    /**
     * Returns how dark a top is behind one thing.
     *
     * @param height how high the thing stands
     * @param lampUp how high the lamps are
     * @param spread the way from the lamps to the top ÷ the way from the lamps to the thing
     * @param own how high the top lies
     */
    private static double darkness(double height, double lampUp, double spread, double own) {
        if (height <= lampUp) {
            return 0.0;
        }
        double line = lampUp + (height - lampUp) * spread;
        return Math.clamp((line - own) / SHADE_EDGE - 1.0, 0.0, 1.0);
    }
}
