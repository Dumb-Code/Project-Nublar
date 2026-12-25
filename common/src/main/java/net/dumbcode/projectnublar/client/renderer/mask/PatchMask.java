package net.dumbcode.projectnublar.client.renderer.mask;

import java.util.Arrays;

/**
 * Where the patches of one animal lie: the white of a piebald animal or of vitiligo, or the second
 * half of a chimera. Each block of the skin has one strength from 0 to 255, so a patch always ends
 * on the block grid of the skin; a graded pattern has pale blocks between its white and its coat.
 *
 * <p>The patches grow over the body in 3D, so they run across the joins of the cubes. The same
 * animal always has the same mask, and two seeds give two layouts. A model with none of the bones
 * of a body region has no such region. Immutable.
 */
public final class PatchMask {
    private static final int FULL = 255;
    private static final int STEPS = ModelSurface.STEPS_PER_UNIT;

    /** The field of chance that picks the second half of a chimera. */
    private static final int HALVES = 9;

    /** A patchwork has about this many cubes along the longest side of the body. */
    private static final int PATCHWORK_CUBES = 10;

    private static final int ANGLE_ONE = 1 << 14;

    private final int textureSize;
    private final int grid;
    private final int[] order;
    private final double coverage;
    private final Grades grades;
    private final byte[] strengths;

    /** {@code numbers}: the blocks of the surface, the first to turn pale first. */
    private PatchMask(ModelSurface surface, int[] numbers, double coverage, Grades grades) {
        this(
                surface.textureSize(),
                surface.grid(),
                Arrays.stream(numbers).map(surface::block).toArray(),
                coverage,
                grades);
    }

    /** {@code order}: the places of all blocks in the skin, the first to turn pale first. */
    private PatchMask(int textureSize, int grid, int[] order, double coverage, Grades grades) {
        this.textureSize = textureSize;
        this.grid = grid;
        this.order = order;
        this.coverage = coverage;
        this.grades = grades;
        this.strengths = new byte[(textureSize / grid) * (textureSize / grid)];
        grades.lay(strengths, order, coverage);
    }

    /**
     * Lays out the patches of one animal.
     *
     * <p>The coverage is the share of the body's blocks that the pattern touches, however pale they
     * are; for {@link PatchKind#FROSTING}, which touches nearly all of them, it is the mean
     * strength over the body. The splits and the patchwork have no use for {@code seeds} and {@code
     * coverage}: they cut the body in halves, and the seed says which half is the second animal.
     *
     * @param surface the model that the animal draws
     * @param eyes the texels of the eyes layer of that model; only {@link PatchKind#FACE_FIRST}
     *     reads it
     * @param kind the pattern
     * @param seed the patch seed of the animal
     * @param seeds how many spots the pattern grows from: the white patches, or the dark islands,
     *     spots and mottles of a pattern that is mostly white
     * @param coverage how much of the body the pattern has, from 0 to 1
     * @param angleDegrees only for {@link PatchKind#SPLIT_SLANTED}: the turn of the upright plane,
     *     0 for nose to tail and 90 for across
     * @return the mask
     * @throws IllegalArgumentException if a pattern has no seed or a coverage outside 0 to 1, or
     *     the eyes layer has another size than the skin
     */
    public static PatchMask of(
            ModelSurface surface,
            Occupancy eyes,
            PatchKind kind,
            long seed,
            int seeds,
            double coverage,
            double angleDegrees) {
        return switch (kind) {
            case SPLIT_LENGTH -> split(surface, seed, 0);
            case SPLIT_ACROSS -> split(surface, seed, 90);
            case SPLIT_SLANTED -> split(surface, seed, angleDegrees);
            case PATCHWORK -> patchwork(surface, seed);
            case EXTREMITIES, SPLASHES, ROUNDED_SPOTS, MOTTLED, FROSTING, FACE_FIRST -> {
                if (seeds < 1 || !(coverage >= 0 && coverage <= 1)) {
                    throw new IllegalArgumentException(
                            "A pattern of %d seeds and a coverage of %s"
                                    .formatted(seeds, coverage));
                }
                checkFile(surface, eyes.width(), eyes.height());
                PatchPattern pattern = new PatchPattern(new PatchBody(surface, eyes), seed, seeds);
                yield new PatchMask(surface, pattern.order(kind), coverage, Grades.of(kind));
            }
        };
    }

    /**
     * Returns how strong the patch is on a texel.
     *
     * @param index the index of the texel in the skin: y × width + x
     * @return 0 for no patch, up to 255 for a full one; 0 where no face of the model lies
     */
    public int strengthAt(int index) {
        int row = index / textureSize / grid;
        int column = index % textureSize / grid;
        return strengths[row * (textureSize / grid) + column] & 0xFF;
    }

    /**
     * Returns the part of a spreading mask that shows at a step: vitiligo starts at a few places
     * and spreads from there. It is the same pattern with less coverage, so every block of a step
     * is in all later steps, at the same strength or a stronger one.
     *
     * @param step the step, from 0 for nothing to {@code steps} for the whole mask
     * @param steps how many steps the whole spread has
     * @return the mask of that step
     * @throws IllegalArgumentException if the step is not from 0 to {@code steps}
     */
    public PatchMask atStep(int step, int steps) {
        if (steps <= 0 || step < 0 || step > steps) {
            throw new IllegalArgumentException("Step " + step + " of " + steps);
        }
        return new PatchMask(textureSize, grid, order, coverage * step / steps, grades);
    }

    /**
     * Spreads the paint of a pattern layer over the body, so the stripes of an abundant animal grow
     * together. The painted texels stay as they are; a block beside them takes the paint of the
     * nearest painted block. No paint goes onto a bone that the look does not draw, such as the
     * quills of an animal that has none: paint there would show the bone.
     *
     * @param surface the model that the animal draws
     * @param pattern the pattern layer, a file of the size of the skin
     * @param look the painted texels of every layer of the look, this one too: a bone with none of
     *     them is not drawn
     * @param growth 0 for no change, up to 1.0 for half its own area on the body more; it stops
     *     when the body is full
     * @param seed the patch seed of the animal
     * @return the grown layer
     * @throws IllegalArgumentException if the layer or the look has another size than the skin, or
     *     the growth is negative
     */
    public static SparseLayer grown(
            ModelSurface surface, SparseLayer pattern, Occupancy look, double growth, long seed) {
        checkFile(surface, pattern.width(), pattern.height());
        checkFile(surface, look.width(), look.height());
        if (!(growth >= 0)) {
            throw new IllegalArgumentException("The growth is " + growth);
        }
        return new PatternGrowth(surface, pattern, look, seed).by(growth / 2);
    }

    private static void checkFile(ModelSurface surface, int width, int height) {
        int size = surface.textureSize();
        if (width != size || height != size) {
            throw new IllegalArgumentException(
                    "A layer of %d x %d texels does not fit a skin of %d x %d"
                            .formatted(width, height, size, size));
        }
    }

    /** The length of a line, rounded down. The square root of Java is exact enough for this. */
    static int length(long squared) {
        return (int) Math.sqrt((double) squared);
    }

    static long squared(long value) {
        return value * value;
    }

    /**
     * The numbers 0 to n - 1 with the lowest score first; equal scores keep the order of the skin.
     */
    static int[] sorted(int[] scores) {
        long[] keys = new long[scores.length];
        for (int i = 0; i < keys.length; i++) {
            keys[i] = ((long) scores[i] << 32) | i;
        }
        Arrays.sort(keys);
        int[] order = new int[keys.length];
        for (int i = 0; i < order.length; i++) {
            order[i] = (int) keys[i];
        }
        return order;
    }

    /**
     * Cuts the body in two with an upright plane through its middle: x = 0, and the place with as
     * much skin in front of it as behind it. A long tail so does not make one half small.
     */
    private static PatchMask split(ModelSurface surface, long seed, double angleDegrees) {
        // Math may differ in the last bit between machines; StrictMath gives one cut on all.
        double angle = StrictMath.toRadians(angleDegrees);
        long across = Math.round(StrictMath.cos(angle) * ANGLE_ONE);
        long along = Math.round(StrictMath.sin(angle) * ANGLE_ONE);
        int size = surface.size();
        int[] z = new int[size];
        Arrays.setAll(z, i -> surface.point(2, i));
        Arrays.sort(z);
        int middle = size == 0 ? 0 : z[size / 2];
        int side = new PatchNoise(seed, HALVES).value(0, 0, 0) < 0.5 ? 1 : -1;
        boolean[] second = new boolean[size];
        for (int i = 0; i < size; i++) {
            long behind = along * (surface.point(2, i) - middle);
            second[i] = side * (across * surface.point(0, i) + behind) > 0;
        }
        return half(surface, second);
    }

    /** Cuts the body in large cubes and gives whole cubes to the second animal, up to half. */
    private static PatchMask patchwork(ModelSurface surface, long seed) {
        int[][] box = surface.box();
        int size = surface.size();
        int longest = 0;
        for (int axis = 0; axis < 3 && size > 0; axis++) {
            longest = Math.max(longest, box[1][axis] - box[0][axis]);
        }
        int side = Math.max(4 * STEPS, longest / PATCHWORK_CUBES);
        PatchNoise halves = new PatchNoise(seed, HALVES);
        int[] cubes = new int[size];
        for (int i = 0; i < size; i++) {
            long cube =
                    halves.bits(
                            Math.floorDiv(surface.point(0, i) - box[0][0], side),
                            Math.floorDiv(surface.point(1, i) - box[0][1], side),
                            Math.floorDiv(surface.point(2, i) - box[0][2], side));
            cubes[i] = (int) (cube >>> 32);
        }

        boolean[] second = new boolean[size];
        int[] order = sorted(cubes);
        for (int rank = 0; rank < size; rank++) {
            boolean sameCube = rank > 0 && cubes[order[rank]] == cubes[order[rank - 1]];
            second[order[rank]] = sameCube ? second[order[rank - 1]] : 2 * rank < size;
        }
        return half(surface, second);
    }

    /** Makes the mask of the blocks of the second animal, all of them full. */
    private static PatchMask half(ModelSurface surface, boolean[] second) {
        int[] first = new int[second.length];
        Arrays.setAll(first, i -> second[i] ? 0 : 1);
        long count = Arrays.stream(first).filter(rank -> rank == 0).count();
        double share = second.length == 0 ? 0 : (double) count / second.length;
        return new PatchMask(surface, sorted(first), share, Grades.SOLID);
    }

    /**
     * How strong the touched blocks of a pattern are: the first ones to turn have the last step.
     * The shares and steps are those of the approved pictures.
     */
    private enum Grades {
        /** Every touched block is full. */
        SOLID(new double[] {1}, new int[] {FULL}),
        /** Small white cores with a half-pale ring. */
        SPLASHES(new double[] {0.44, 0.22, 0.20, 0.14}, new int[] {64, 102, 128, FULL}),
        /** A wide light field with a few white clusters. */
        FROSTING(
                new double[] {0.16, 0.17, 0.20, 0.34, 0.10, 0.03},
                new int[] {51, 77, 102, 128, 191, FULL});

        /** The share of the touched blocks that has each strength, the weakest first. */
        private final double[] shares;

        private final int[] strengths;

        Grades(double[] shares, int[] strengths) {
            this.shares = shares;
            this.strengths = strengths;
        }

        private static Grades of(PatchKind kind) {
            return switch (kind) {
                case SPLASHES -> SPLASHES;
                case FROSTING -> FROSTING;
                case EXTREMITIES, ROUNDED_SPOTS, MOTTLED, FACE_FIRST -> SOLID;
                case SPLIT_LENGTH, SPLIT_ACROSS, SPLIT_SLANTED, PATCHWORK -> SOLID;
            };
        }

        /** The share of the blocks that a coverage touches. */
        private double touched(double coverage) {
            if (this != FROSTING) {
                return coverage;
            }
            double sum = 0;
            for (int step = 0; step < shares.length; step++) {
                sum += shares[step] * strengths[step];
            }
            return Math.min(1, coverage / (sum / FULL));
        }

        private void lay(byte[] out, int[] order, double coverage) {
            int touched = (int) Math.floor(touched(coverage) * order.length + 0.5);
            int start = 0;
            double done = 0;
            for (int step = shares.length - 1; step >= 0; step--) {
                done += shares[step];
                int end = Math.min(touched, (int) Math.floor(done * touched + 0.5));
                end = step == 0 ? touched : end;
                for (; start < end; start++) {
                    out[order[start]] = (byte) strengths[step];
                }
            }
        }
    }
}
