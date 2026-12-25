package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

/**
 * The places at which {@link BodyFit} tests a body: a grid of a quarter of a block, so that the
 * members of a herd that probe one place share the answer. Pure.
 */
final class ProbeGrid {

    /** The step of the grid, in blocks. */
    static final double QUANTUM = 0.25D;

    /** So many bodies of different size have a key of their own ({@link #probeKey}): 12 bits. */
    static final int MAX_BODIES = 1 << 12;

    /**
     * Feet at most this far above a step of the grid stand on it. A body that stepped up is a hair
     * higher than the block, because the game rounds its step. In blocks.
     */
    private static final double FEET_TOLERANCE = 1.0E-4D;

    private ProbeGrid() {
        throw new AssertionError("No ProbeGrid instances");
    }

    /** Returns the nearest multiple of {@link #QUANTUM}, for the middle of a body on one axis. */
    static double quantise(double value) {
        return Math.round(value / QUANTUM) * QUANTUM;
    }

    /**
     * Returns the height of the feet rounded up to a multiple of {@link #QUANTUM}. Rounded down,
     * the feet of a body on a carpet or on snow would lie in it, and no such place would be free.
     */
    static double quantiseFeet(double feetY) {
        return Math.ceil((feetY - FEET_TOLERANCE) / QUANTUM) * QUANTUM;
    }

    /**
     * Returns where a body with this hitbox width stands, on one axis, when vanilla walks it to a
     * path node: the node plus half its footprint in whole blocks ({@code Path.getEntityPosAtNode}:
     * node + floor(width + 1) / 2, the footprint that {@code NodeEvaluator.prepare} sizes). A body
     * of 2 columns stands a whole block past the node, so its box lies inside the columns that the
     * path checked.
     */
    static double nodeCentre(int node, double hitboxWidth) {
        return node + Math.floor(hitboxWidth + 1.0D) * 0.5D;
    }

    /**
     * Returns where the feet of a body rest in one footprint column at a path node, or NaN when
     * both cells are empty: a hole under this column. Vanilla's node is the lowest cell that the
     * body occupies, not its floor: slabs and stairs are not pathfindable, so the node lies above
     * them and the feet rest half a block (or less) under the node floor. A carpet or thin snow in
     * the cell raises the feet, at most {@link BodyFit#STEP_HEIGHT} (the body steps onto it). The
     * row below never lifts the feet above the node floor.
     *
     * @param nodeY the height of the node
     * @param cellTop the top of the collision shape in the node cell, 0 when it has none
     * @param belowTop the top of the collision shape in the row below, 0 when it has none
     */
    static double columnFeet(int nodeY, double cellTop, double belowTop) {
        if (cellTop > 0D) {
            return nodeY + Math.min(BodyFit.STEP_HEIGHT, cellTop);
        }
        if (belowTop > 0D) {
            return nodeY - 1 + Math.min(1D, belowTop);
        }
        return Double.NaN;
    }

    /**
     * Returns the cache key of a probe at (x, feetY, z), each rounded to {@link #QUANTUM}: 20 bits
     * each of x and z (they repeat every 262144 blocks, far beyond the probes of one herd), 12 bits
     * of feet height and 12 bits for the body.
     *
     * @param body the number of the exact size of the body ({@link BodyFit#bodyNumber}), 0 or more
     *     and below {@link #MAX_BODIES}
     */
    static long probeKey(double x, double feetY, double z, int body) {
        long qx = Math.round(x / QUANTUM) & 0xFFFFFL;
        long qz = Math.round(z / QUANTUM) & 0xFFFFFL;
        long qy = Math.round(feetY / QUANTUM) & 0xFFFL;
        return qx << 44 | qz << 24 | qy << 12 | body;
    }
}
