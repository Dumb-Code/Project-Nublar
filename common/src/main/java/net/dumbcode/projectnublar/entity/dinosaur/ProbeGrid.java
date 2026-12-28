package net.dumbcode.projectnublar.entity.dinosaur;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;

/**
 * The places at which {@link BodyFit} tests a body: a grid of a quarter of a block, so that two
 * tests of nearly one place share the answer. And the one answer to where a body stands at a place
 * of its path ({@link #nodeCentre}). Pure.
 */
public final class ProbeGrid {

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
     * Returns where the middle of a body stands at a path node, on one axis: the node plus half its
     * footprint in whole blocks ({@link BlockReads#cells}). A body of 2 columns stands a whole
     * block past the node, so its box lies inside the columns that the search tested. Every reader
     * of a path asks this. Vanilla's {@code Path.getEntityPosAtNode} counts one column more for a
     * body of exactly 1, 2 or 3 blocks, and so its place lies half a block beside this one.
     *
     * @param node the place of the node on the axis: the lowest column of the footprint
     * @param width the width of the movement box, in blocks
     */
    public static double nodeCentre(int node, double width) {
        return node + BlockReads.cells((float) width) * 0.5D;
    }

    /**
     * Returns where a body stands at a place of its path ({@link #nodeCentre}), with the height of
     * the node.
     *
     * @param path the path
     * @param index the number of the place
     * @param body the body that walks the path
     */
    public static Vec3 placeOnPath(Path path, int index, Entity body) {
        Node node = path.getNode(index);
        double width = body.getBbWidth();
        return new Vec3(nodeCentre(node.x, width), node.y, nodeCentre(node.z, width));
    }

    /** Returns where a body stands at the next place of its path, as {@link #placeOnPath}. */
    public static Vec3 nextOnPath(Path path, Entity body) {
        return placeOnPath(path, path.getNextNodeIndex(), body);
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
     * each of x and z (they repeat every 262144 blocks, far beyond the probes of one animal), 12
     * bits of feet height and 12 bits for the body.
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
