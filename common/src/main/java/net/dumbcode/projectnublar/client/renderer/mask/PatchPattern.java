package net.dumbcode.projectnublar.client.renderer.mask;

import it.unimi.dsi.fastutil.doubles.DoubleArrays;
import java.util.Arrays;
import java.util.function.IntToDoubleFunction;

/**
 * The six patterns of piebald and vitiligo on one animal: in which order the blocks of its skin
 * turn white. The order does not depend on the coverage, so a mask only grows with it.
 *
 * <p>This is {@code tools/pigment/patterns.py} in Java, step for step: that tool made the approved
 * pictures, and the numbers here are its numbers. A block with a higher score turns white earlier.
 */
final class PatchPattern {
    /** The fields of chance of one animal: the places and shapes of the seeds, and two noises. */
    private static final int PLACES = 1;

    private static final int SHAPES = 2;
    private static final int WIDE = 3;
    private static final int FINE = 4;
    private static final int FRECKLE_PLACES = 5;
    private static final int FRECKLE_SHAPES = 6;
    private static final int RING = 7;

    /** How many places are tried for a seed; the one farthest from the others is taken. */
    private static final int TRIES = 12;

    /** A place that a pattern should not start from has this weight. */
    private static final double HARDLY = 1e-4;

    private static final double NONE = -1e9;

    private final PatchBody body;
    private final long seed;
    private final int seeds;
    private final double scale;

    PatchPattern(PatchBody body, long seed, int seeds) {
        this.body = body;
        this.seed = seed;
        this.seeds = seeds;
        this.scale = body.scale;
    }

    /** Returns the numbers of all blocks, the first to turn white first. */
    int[] order(PatchKind kind) {
        if (body.size == 0) {
            return new int[0];
        }
        double[] scores = scores(kind);
        for (int i = 0; i < scores.length; i++) {
            scores[i] = -scores[i];
        }
        return sorted(scores);
    }

    /** Returns the numbers 0 to n - 1, the lowest value first; equal values keep their order. */
    static int[] sorted(double[] values) {
        int[] order = new int[values.length];
        double[] keys = new double[values.length];
        for (int i = 0; i < order.length; i++) {
            order[i] = i;
            // The sum makes one zero of the two that a double has.
            keys[i] = values[i] + 0.0;
        }
        DoubleArrays.radixSortIndirect(order, keys, true);
        return order;
    }

    private double[] scores(PatchKind kind) {
        return switch (kind) {
            case EXTREMITIES -> extremities();
            case SPLASHES -> splashes();
            case ROUNDED_SPOTS -> roundedSpots();
            case MOTTLED -> mottled();
            case FROSTING -> frosting();
            case FACE_FIRST -> faceFirst();
            case SPLIT_LENGTH, SPLIT_ACROSS, SPLIT_SLANTED, PATCHWORK ->
                    throw new IllegalArgumentException(kind + " does not grow from seeds");
        };
    }

    /** White from feet, belly, face and tail tip; the seeds are dark islands on back and flanks. */
    private double[] extremities() {
        double[] weights = weights(i -> 0.05 + body.core[i] * body.core[i]);
        double[] islands = spots(seeds, weights, new Shape(9, 17, 1.6));
        double[] wide = noise(9, WIDE);
        double[] fine = noise(3.2, FINE);
        double[] scores = new double[body.size];
        for (int i = 0; i < scores.length; i++) {
            double dark = 1.05 * body.core[i] + 0.55 * Math.max(islands[i], -0.6);
            scores[i] = -(dark + 0.26 * wide[i] + 0.14 * fine[i]);
        }
        return scores;
    }

    /** Long white splashes on a dark body. */
    private double[] splashes() {
        double[] weights =
                weights(i -> 0.3 + 0.7 * Math.max(body.core[i], body.isHead[i] ? 0.6 : 0));
        double[] marks = spots(seeds, weights, new Shape(4, 7, 2.4));
        double[] wide = noise(6, WIDE);
        double[] fine = noise(3, FINE);
        double[] scores = new double[body.size];
        for (int i = 0; i < scores.length; i++) {
            double white = Math.max(marks[i], -1.5) + 0.28 * wide[i] + 0.14 * fine[i];
            scores[i] = white + 0.7 * body.tip[i];
        }
        return scores;
    }

    /** The seeds are rounded dark spots; the lower legs stay dark. */
    private double[] roundedSpots() {
        double[] weights = weights(i -> 1 - 0.4 * body.feet[i]);
        double[] spots = spots(seeds, weights, new Shape(4.5, 8.5, 1.15));
        double[] fine = noise(3.4, FINE);
        double[] scores = new double[body.size];
        for (int i = 0; i < scores.length; i++) {
            scores[i] = -(Math.max(spots[i], -3) + 0.14 * fine[i] + 1.6 * body.feet[i]);
        }
        return scores;
    }

    /** The seeds are dark mottles; the top of body and tail and the chest stay dark longest. */
    private double[] mottled() {
        double[] weights = weights(i -> 0.5 + 0.5 * body.top[i]);
        double[] spots = spots(seeds, weights, new Shape(4, 8.5, 1.35));
        double[] wide = noise(6.5, WIDE);
        double[] fine = noise(3.2, FINE);
        double[] scores = new double[body.size];
        for (int i = 0; i < scores.length; i++) {
            double dark = Math.max(spots[i], -2) + 0.55 * wide[i] + 0.15 * fine[i];
            scores[i] = -(dark + 0.75 * body.top[i] + (body.isChest[i] ? 0.35 : 0));
        }
        return scores;
    }

    /** Many small pale marks, most of them on head and neck. */
    private double[] frosting() {
        double[] weights = weights(i -> 0.6 + 0.4 * body.nearHead[i]);
        double[] marks = spots(seeds, weights, new Shape(2.6, 6, 1.5));
        double[] wide = noise(10, WIDE);
        double[] fine = noise(5, FINE);
        double[] scores = new double[body.size];
        for (int i = 0; i < scores.length; i++) {
            double white = 0.45 * Math.max(marks[i], -1.5) + 0.42 * wide[i] + 0.30 * fine[i];
            scores[i] = white + 0.75 * body.nearHead[i];
        }
        return scores;
    }

    /** White from the eyes and the muzzle backward, with dark freckles left. */
    private double[] faceFirst() {
        double[] away = body.away;
        double[] weights = weights(i -> away[i] < 1.8 ? 1 / (0.4 + away[i]) : HARDLY);
        double[] patches = spots(seeds, weights, new Shape(4, 8, 1.3));
        double[] freckles =
                spots(
                        places(6 + seeds, FRECKLE_PLACES, weights(i -> away[i] < 1.3 ? 1 : HARDLY)),
                        FRECKLE_SHAPES,
                        new Shape(1.2, 2.2, 1));
        double[] wide = noise(6, WIDE);
        double[] fine = noise(3, FINE);
        double[] scores = new double[body.size];
        for (int i = 0; i < scores.length; i++) {
            double white = patches[i] - 0.55 * away[i] + 0.30 * wide[i] + 0.22 * fine[i];
            white = freckles[i] > 0 ? white - 2.5 : white;
            white = body.isLimb[i] ? white - 5 : white;
            double tip = body.tip[i];
            scores[i] = tip > 0 ? Math.max(white, (tip > 0.35 ? 3 : 0) + 2 * tip - 1) : white;
        }
        addEyeRings(scores);
        return scores;
    }

    /** Puts a ring round each eye before all else. */
    private void addEyeRings(double[] scores) {
        double[] edge = noise(3, RING);
        for (double[] eye : body.eyes) {
            for (int i = 0; i < scores.length; i++) {
                double far = Math.sqrt(body.squaredTo(i, eye[0], eye[1], eye[2]));
                double ring = 1 - far / (4.8 * scale);
                if (ring > 0.12 + 0.3 * edge[i]) {
                    scores[i] = 6 + ring;
                }
            }
        }
    }

    private double[] weights(IntToDoubleFunction weightOfBlock) {
        double[] weights = new double[body.size];
        Arrays.setAll(weights, weightOfBlock);
        return weights;
    }

    /** Smooth noise at every block; {@code units}: the width of a hill on the Tyrannosaurus. */
    private double[] noise(double units, int field) {
        PatchNoise noise = new PatchNoise(seed, field);
        double[] x = body.places(0);
        double[] y = body.places(1);
        double[] z = body.places(2);
        double cell = units * scale;
        double[] values = new double[body.size];
        for (int i = 0; i < values.length; i++) {
            values[i] = noise.smooth(x[i], y[i], z[i], cell);
        }
        return values;
    }

    /**
     * Picks blocks at random, each well away from the ones before it; a high weight is likelier.
     */
    private int[] places(int count, int field, double[] weights) {
        PatchNoise draw = new PatchNoise(seed, field);
        int[] chosen = new int[count];
        for (int number = 0; number < count; number++) {
            double best = Double.NEGATIVE_INFINITY;
            for (int attempt = 0; attempt < TRIES; attempt++) {
                int block = (int) (draw.value(number, attempt, 0) * body.size);
                block = Math.min(block, body.size - 1);
                double worth = farFrom(block, chosen, number) * weights[block];
                if (worth > best) {
                    best = worth;
                    chosen[number] = block;
                }
            }
        }
        return chosen;
    }

    /** How far a block is from the nearest of the first blocks of a list; 1 for an empty list. */
    private double farFrom(int block, int[] chosen, int count) {
        if (count == 0) {
            return 1;
        }
        double nearest = Double.POSITIVE_INFINITY;
        for (int other = 0; other < count; other++) {
            int at = chosen[other];
            nearest =
                    Math.min(
                            nearest,
                            body.squaredTo(
                                    block,
                                    body.places(0)[at],
                                    body.places(1)[at],
                                    body.places(2)[at]));
        }
        return Math.sqrt(nearest);
    }

    /**
     * The spots of a pattern, in units on the Tyrannosaurus.
     *
     * @param small the smallest radius
     * @param large the largest radius
     * @param stretch how much longer than wide a spot is
     */
    private record Shape(double small, double large, double stretch) {}

    private double[] spots(int count, double[] weights, Shape shape) {
        return spots(places(count, PLACES, weights), SHAPES, shape);
    }

    /** The strongest spot at each block: 1 at its middle, 0 at its edge, below 0 outside. */
    private double[] spots(int[] centres, int field, Shape shape) {
        PatchNoise draw = new PatchNoise(seed, field);
        double small = shape.small * scale;
        double large = shape.large * scale;
        double[] best = new double[body.size];
        Arrays.fill(best, NONE);
        for (int number = 0; number < centres.length; number++) {
            double radius = small + (large - small) * draw.value(number, 1, 0);
            double lineX = (2 * draw.value(number, 2, 0) - 1) * 0.5;
            double lineY = (2 * draw.value(number, 3, 0) - 1) * 0.6;
            double lineZ = 2 * draw.value(number, 4, 0) - 1 + 1e-6;
            double line = Math.sqrt(lineX * lineX + lineY * lineY + lineZ * lineZ);
            double[] along = {lineX / line, lineY / line, lineZ / line};
            addSpot(best, centres[number], radius, along, shape.stretch);
        }
        return best;
    }

    private void addSpot(double[] best, int centre, double radius, double[] line, double stretch) {
        double[] x = body.places(0);
        double[] y = body.places(1);
        double[] z = body.places(2);
        for (int i = 0; i < best.length; i++) {
            double partX = x[i] - x[centre];
            double partY = y[i] - y[centre];
            double partZ = z[i] - z[centre];
            double along = partX * line[0] + partY * line[1] + partZ * line[2];
            double square = partX * partX + partY * partY + partZ * partZ;
            double beside = Math.max(square - along * along, 0);
            double far = Math.sqrt(beside + (along / stretch) * (along / stretch));
            best[i] = Math.max(best[i], 1 - far / radius);
        }
    }
}
