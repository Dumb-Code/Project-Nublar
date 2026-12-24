package net.dumbcode.projectnublar.client.renderer.mask;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.IntConsumer;
import org.jspecify.annotations.Nullable;

/**
 * Where the patches of one animal lie: the white of a piebald animal or of vitiligo, or the second
 * half of a chimera. Each block of the skin has one strength from 0 to 255, so a patch always ends
 * on the block grid of the skin; a graded pattern has pale blocks between its white and its coat.
 *
 * <p>The patches grow over the body in 3D, so they run across the joins of the cubes. The same
 * animal always has the same mask, and two seeds give two layouts. All maths on places is done in
 * whole numbers. A model with none of the bones of a body region has no such region. Immutable.
 */
public final class PatchMask {
    private static final int FULL = 255;
    private static final int STEPS = ModelSurface.STEPS_PER_UNIT;

    /** Each field of noise and each draw has a number of its own. */
    private static final int SEEDS = 1;

    private static final int SIZES = 2;
    private static final int DIRECTIONS = 3;
    private static final int WIDE_NOISE = 4;
    private static final int FINE_NOISE = 5;
    private static final int FRECKLES = 6;
    private static final int HALVES = 7;

    /** How many places are tried for a seed point; the one farthest from the others is taken. */
    private static final int TRIES = 8;

    /** Splashes: a splash is this much longer than wide. */
    private static final int SPLASH_STRETCH = 3;

    private static final int SPLASH_RING = 140;
    private static final int SPLASH_STREAK = 70;

    /** Frosting: the strengths of the light field, the strongest first. All are 20 to 50 %. */
    private static final int[] frost = {128, 102, 77, 51};

    /** Frosting: how much of the field's noise lies between two strengths. */
    private static final int FROST_BAND = 150;

    /** Frosting: this share of the white is in the full clusters. */
    private static final double CLUSTER_SHARE = 0.2;

    /** Face first: the white ring reaches this far from an eye, so it is a block wide at least. */
    private static final int EYE_RING = 2 * STEPS;

    /** Face first: one place in this many keeps a dark freckle. */
    private static final int FRECKLE_ODDS = 14;

    /** A patchwork has about this many cubes along the longest side of the body. */
    private static final int PATCHWORK_CUBES = 10;

    private static final int ANGLE_ONE = 1 << 14;

    /** Below every score that a pattern gives. */
    private static final int ALWAYS = -(1 << 28);

    private final int textureSize;
    private final int grid;
    private final byte[] strengths;
    private final int[] spread;

    /** {@code spread}: the places of the blocks with a strength, the first to turn pale first. */
    private PatchMask(int textureSize, int grid, byte[] strengths, int[] spread) {
        this.textureSize = textureSize;
        this.grid = grid;
        this.strengths = strengths;
        this.spread = spread;
    }

    /**
     * Lays out the patches of one animal.
     *
     * <p>The coverage is the mean strength over the blocks of the body: the white share of a
     * pattern with full blocks only, and in a graded pattern a half-pale block counts as half. The
     * splits and the patchwork have no use for {@code seeds} and {@code coverage}: they cut the
     * body in halves, and the seed says which half is the second animal.
     *
     * @param surface the model that the animal draws
     * @param eyes the texels of the eyes layer of that model; only {@link PatchKind#FACE_FIRST}
     *     reads it
     * @param kind the pattern
     * @param seed the patch seed of the animal
     * @param seeds how many spots the pattern grows from: the white patches, or the dark islands,
     *     spots and mottles of a pattern that is mostly white
     * @param coverage how much of the body is white, from 0 to 1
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
        Layout layout = new Layout(surface, seed);
        return switch (kind) {
            case SPLIT_LENGTH -> layout.split(0);
            case SPLIT_ACROSS -> layout.split(90);
            case SPLIT_SLANTED -> layout.split(angleDegrees);
            case PATCHWORK -> layout.patchwork();
            case EXTREMITIES -> layout.checked(seeds, coverage).extremities(seeds, coverage);
            case SPLASHES -> layout.checked(seeds, coverage).splashes(seeds, coverage);
            case ROUNDED_SPOTS -> layout.checked(seeds, coverage).roundedSpots(seeds, coverage);
            case MOTTLED -> layout.checked(seeds, coverage).mottled(seeds, coverage);
            case FROSTING -> layout.checked(seeds, coverage).frosting(seeds, coverage);
            case FACE_FIRST -> {
                checkFile(surface, eyes.width(), eyes.height());
                yield layout.checked(seeds, coverage).faceFirst(eyes, seeds, coverage);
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
     * and spreads from there. Every block of a step is in all later steps, at the same strength.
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
        int[] shown = Arrays.copyOf(spread, Math.ceilDiv(spread.length * step, steps));
        byte[] part = new byte[strengths.length];
        for (int block : shown) {
            part[block] = strengths[block];
        }
        return new PatchMask(textureSize, grid, part, shown);
    }

    /**
     * Spreads the paint of a pattern layer over the body, so the stripes of an abundant animal grow
     * together. The painted texels stay as they are; a block beside them takes the paint of the
     * nearest painted block.
     *
     * @param surface the model that the animal draws
     * @param pattern the pattern layer, a file of the size of the skin
     * @param growth 0 for no change, up to 1.0 for half its own area on the body more; it stops
     *     when the body is full
     * @param seed the patch seed of the animal
     * @return the grown layer
     * @throws IllegalArgumentException if the layer has another size than the skin, or the growth
     *     is negative
     */
    public static SparseLayer grown(
            ModelSurface surface, SparseLayer pattern, double growth, long seed) {
        checkFile(surface, pattern.width(), pattern.height());
        if (!(growth >= 0)) {
            throw new IllegalArgumentException("The growth is " + growth);
        }
        return new PatternGrowth(surface, pattern, seed).by(growth / 2);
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
     * The parts of a body that the patterns know, by how the names of their bones start. Upper and
     * lower case are the same. {@link #HEAD} holds every bone below its first one too.
     */
    enum Region {
        HEAD("head"),
        MUZZLE("snout", "jaw"),
        NECK("neck"),
        CHEST("chest"),
        UNDERSIDE("throat", "belly", "chest"),
        FEET("foot", "toe", "ankle"),
        ARMS("bicep", "forearm", "arm"),
        TAIL("tail");

        private final String[] prefixes;

        Region(String... prefixes) {
            this.prefixes = prefixes;
        }

        private boolean names(String bone) {
            String lower = bone.toLowerCase(Locale.ROOT);
            for (String prefix : prefixes) {
                if (lower.startsWith(prefix)) {
                    return true;
                }
            }
            return false;
        }
    }

    /** Which blocks of a model belong to which part of the body. */
    static final class Body {
        private final ModelSurface surface;
        private final int size;

        Body(ModelSurface surface) {
            this.surface = surface;
            this.size = surface.size();
        }

        /** The bones of a region. Empty when the model has none. */
        Set<String> bones(Region region) {
            Set<String> found = new HashSet<>();
            String head = region == Region.HEAD ? firstHead() : null;
            for (ModelSurface.Face face : surface.faces()) {
                String bone = face.bone();
                if (region == Region.HEAD ? isUnder(bone, head) : region.names(bone)) {
                    found.add(bone);
                }
            }
            return found;
        }

        /** The top head bone above the first face that has one, or null. */
        private @Nullable String firstHead() {
            for (ModelSurface.Face face : surface.faces()) {
                String top = null;
                for (String bone = face.bone(); bone != null; bone = parent(bone)) {
                    if (Region.HEAD.names(bone)) {
                        top = bone;
                    }
                }
                if (top != null) {
                    return top;
                }
            }
            return null;
        }

        private boolean isUnder(String bone, @Nullable String top) {
            for (String next = bone; next != null && top != null; next = parent(next)) {
                if (next.equals(top)) {
                    return true;
                }
            }
            return false;
        }

        private @Nullable String parent(String bone) {
            return surface.parentOfBone().get(bone);
        }

        /** The last bone of the longest chain of tail bones. Empty when the model has no tail. */
        private Set<String> tailTip() {
            String tip = null;
            int longest = 0;
            for (ModelSurface.Face face : surface.faces()) {
                int chain = 0;
                for (String bone = face.bone(); bone != null; bone = parent(bone)) {
                    chain += Region.TAIL.names(bone) ? 1 : 0;
                }
                if (chain > longest && Region.TAIL.names(face.bone())) {
                    longest = chain;
                    tip = face.bone();
                }
            }
            return tip == null ? Set.of() : Set.of(tip);
        }

        boolean[] blocksOf(Set<String> bones) {
            boolean[] inside = new boolean[size];
            for (int i = 0; i < size; i++) {
                inside[i] = bones.contains(surface.boneOf(i));
            }
            return inside;
        }

        /** The numbers of the blocks of some bones, or of all blocks when these have none. */
        private int[] candidates(Set<String> bones) {
            int[] found = new int[size];
            int count = 0;
            for (int i = 0; i < size; i++) {
                if (bones.contains(surface.boneOf(i))) {
                    found[count++] = i;
                }
            }
            if (count > 0) {
                return Arrays.copyOf(found, count);
            }
            Arrays.setAll(found, i -> i);
            return found;
        }

        /** The box round the blocks of one bone: the lowest corner, then the highest. */
        private int[][] box(String bone) {
            int[][] box = emptyBox();
            for (int i = 0; i < size; i++) {
                if (bone.equals(surface.boneOf(i))) {
                    for (int axis = 0; axis < 3; axis++) {
                        stretch(box, axis, surface.point(axis, i));
                    }
                }
            }
            return box;
        }

        /** The box round the whole body. */
        int[][] box() {
            int[][] box = emptyBox();
            for (int i = 0; i < size; i++) {
                for (int axis = 0; axis < 3; axis++) {
                    stretch(box, axis, surface.point(axis, i));
                }
            }
            return box;
        }

        private static int[][] emptyBox() {
            int[][] box = new int[2][3];
            Arrays.fill(box[0], Integer.MAX_VALUE);
            Arrays.fill(box[1], Integer.MIN_VALUE);
            return box;
        }

        private static void stretch(int[][] box, int axis, int value) {
            box[0][axis] = Math.min(box[0][axis], value);
            box[1][axis] = Math.max(box[1][axis], value);
        }

        /** Lowers each distance to the one from the box, where that is less. */
        private void nearer(int[] distances, int[][] box) {
            if (box[0][0] > box[1][0]) {
                return;
            }
            for (int i = 0; i < size; i++) {
                long sum = 0;
                for (int axis = 0; axis < 3; axis++) {
                    int value = surface.point(axis, i);
                    sum += squared(value - Math.clamp(value, box[0][axis], box[1][axis]));
                }
                distances[i] = Math.min(distances[i], length(sum));
            }
        }

        /**
         * How far each block is from the nearest of some bones, or {@code far} with no such bone.
         */
        private int[] distances(Set<String> bones, int far) {
            int[] distances = new int[size];
            Arrays.fill(distances, far);
            for (String bone : bones) {
                nearer(distances, box(bone));
            }
            return distances;
        }
    }

    /** Makes the masks of one animal. A block with a low score turns first. */
    private static final class Layout {
        /** Farther than any two places of a body, and small enough to add up. */
        private static final int FAR = 1 << 24;

        private final ModelSurface surface;
        private final Body body;
        private final int size;
        private final long seed;
        private final PatchNoise wide;
        private final PatchNoise fine;

        private Layout(ModelSurface surface, long seed) {
            this.surface = surface;
            this.body = new Body(surface);
            this.size = surface.size();
            this.seed = seed;
            this.wide = new PatchNoise(seed, WIDE_NOISE);
            this.fine = new PatchNoise(seed, FINE_NOISE);
        }

        private Layout checked(int seeds, double coverage) {
            if (seeds < 1 || !(coverage >= 0 && coverage <= 1)) {
                throw new IllegalArgumentException(
                        "A pattern of %d seeds and a coverage of %s".formatted(seeds, coverage));
            }
            return this;
        }

        /**
         * White comes from feet, underside, muzzle and tail tip; the seeds are the dark islands.
         */
        private PatchMask extremities(int islands, double coverage) {
            Set<String> pale = body.bones(Region.FEET);
            pale.addAll(body.bones(Region.UNDERSIDE));
            pale.addAll(body.bones(Region.MUZZLE));
            pale.addAll(body.tailTip());
            int[] fromPale = body.distances(pale, FAR);
            boolean[] isPale = body.blocksOf(pale);

            int radius = radius(1 - coverage, islands);
            int[] farHalf = Arrays.copyOfRange(sorted(fromPale), size / 2, size);
            int[] dark = spots(points(islands, farHalf), radius);
            for (int i = 0; i < size; i++) {
                // The islands stay clear of the pale parts, so no edge follows the join of a cube.
                int edge = 2 * Math.max(0, radius / 2 - fromPale[i]);
                dark[i] += ragged(i, radius / 3) + (isPale[i] ? FAR / 4 : edge);
            }
            return whiteAfter(dark, coverage);
        }

        /** Dark spots that stay round, and dark lower legs. */
        private PatchMask roundedSpots(int spots, double coverage) {
            int radius = radius(1 - coverage, spots);
            int[] dark = spots(points(spots, body.candidates(Set.of())), radius);
            int[] fromFeet = body.distances(body.bones(Region.FEET), FAR);
            for (int i = 0; i < size; i++) {
                dark[i] = Math.min(dark[i], fromFeet[i] - radius) + ragged(i, radius / 6);
            }
            return whiteAfter(dark, coverage);
        }

        /** Many dark mottles that touch; they last on the chest, the tail top and the arm backs. */
        private PatchMask mottled(int mottles, double coverage) {
            int radius = radius(1 - coverage, mottles);
            int[] dark = spots(points(mottles, body.candidates(Set.of())), radius);
            boolean[] keepsDark = body.blocksOf(body.bones(Region.CHEST));
            markBeyondMiddle(keepsDark, Region.TAIL, 1);
            markBeyondMiddle(keepsDark, Region.ARMS, 2);
            for (int i = 0; i < size; i++) {
                dark[i] += ragged(i, radius / 2) - (keepsDark[i] ? radius * 3 / 4 : 0);
            }
            return whiteAfter(dark, coverage);
        }

        /** Marks the blocks in the upper half (axis 1) or the rear half (axis 2) of each bone. */
        private void markBeyondMiddle(boolean[] marked, Region region, int axis) {
            for (String bone : body.bones(region)) {
                int[][] box = body.box(bone);
                int twiceMiddle = box[0][axis] + box[1][axis];
                for (int i = 0; i < size; i++) {
                    if (bone.equals(surface.boneOf(i))
                            && 2 * surface.point(axis, i) > twiceMiddle) {
                        marked[i] = true;
                    }
                }
            }
        }

        /** White cores that are longer than wide, a half-pale ring, and thin pale streaks. */
        private PatchMask splashes(int splashes, double coverage) {
            int radius = radius(coverage, splashes);
            int[] scores = longSpots(points(splashes, body.candidates(Set.of())), radius);
            int[] streaks = new int[size];
            for (int i = 0; i < size; i++) {
                scores[i] += ragged(i, radius / 3);
                int along = Math.floorDiv(cell(2, i), 2 * SPLASH_STRETCH);
                boolean isStreak =
                        fine.smooth(cell(0, i), cell(1, i), along, 2) > PatchNoise.RANGE / 3;
                streaks[i] = isStreak ? scores[i] : FAR;
            }
            int ring = Math.max(STEPS * 3 / 2, radius / 3);
            return graded(
                    scores,
                    coverage,
                    (i, level) -> {
                        if (scores[i] <= level) {
                            return FULL;
                        }
                        if (scores[i] <= level + ring) {
                            return SPLASH_RING;
                        }
                        return streaks[i] <= level + 3 * ring ? SPLASH_STREAK : 0;
                    });
        }

        /** Full clusters, most of them on head and neck, in a wide field of light frosting. */
        private PatchMask frosting(int clusters, double coverage) {
            Set<String> front = body.bones(Region.HEAD);
            front.addAll(body.bones(Region.NECK));
            int onFront = Math.ceilDiv(clusters * 2, 3);
            double share = coverage * CLUSTER_SHARE;
            int radius = radius(share, clusters);
            int[] points = Arrays.copyOf(points(onFront, body.candidates(front)), clusters);
            int[] others = points(clusters, body.candidates(Set.of()));
            System.arraycopy(others, onFront, points, onFront, clusters - onFront);

            int[] cluster = spots(points, radius);
            int[] field = new int[size];
            boolean[] isFront = body.blocksOf(front);
            for (int i = 0; i < size; i++) {
                cluster[i] += ragged(i, radius / 2);
                field[i] =
                        wide.smooth(cell(0, i), cell(1, i), cell(2, i), 6)
                                + fine.smooth(cell(0, i), cell(1, i), cell(2, i), 3) / 3
                                - (isFront[i] ? FROST_BAND : 0);
            }

            boolean[] isFull = new boolean[size];
            int[] spread = sorted(cluster);
            for (int rank = 0; rank < Math.round(share * size); rank++) {
                isFull[spread[rank]] = true;
            }
            return graded(
                    field,
                    spread,
                    coverage,
                    (i, level) -> isFull[i] ? FULL : frostOf(level - field[i]));
        }

        private static int frostOf(int depth) {
            for (int band = 0; band < frost.length; band++) {
                if (depth >= -band * FROST_BAND) {
                    return frost[band];
                }
            }
            return 0;
        }

        /** Rings round the eyes and a white muzzle tip, with patches that thin out backward. */
        private PatchMask faceFirst(Occupancy eyes, int patches, double coverage) {
            Set<String> front = body.bones(Region.HEAD);
            boolean[] ring = new boolean[size];
            int[] fromFace = new int[size];
            Arrays.fill(fromFace, FAR);
            for (int[][] eye : eyeBoxes(eyes, front, ring)) {
                body.nearer(fromFace, eye);
            }
            addMuzzle(fromFace);

            front.addAll(body.bones(Region.NECK));
            int radius = radius(coverage, patches + 3);
            int[] white = spots(points(patches, body.candidates(front)), radius);
            PatchNoise freckles = new PatchNoise(seed, FRECKLES);
            for (int i = 0; i < size; i++) {
                int back = Math.min(fromFace[i], FAR / 4);
                white[i] = Math.min(white[i] + back / 3, back - radius) + ragged(i, radius / 3);
                int freckle =
                        freckles.hash(cell(0, i) >> 1, cell(1, i) >> 1, cell(2, i) >> 1) >>> 1;
                boolean isFreckle = freckle % FRECKLE_ODDS == 0;
                white[i] = ring[i] ? ALWAYS : white[i] + (isFreckle ? 2 * radius : 0);
            }
            return whiteFirst(white, coverage);
        }

        /** Brings the blocks near the front end of the muzzle near to the face. */
        private void addMuzzle(int[] fromFace) {
            Set<String> bones = body.bones(Region.MUZZLE);
            int tip = Integer.MAX_VALUE;
            for (String bone : bones) {
                tip = Math.min(tip, body.box(bone)[0][2]);
            }
            int[] fromMuzzle = body.distances(bones, FAR);
            for (int i = 0; i < size && !bones.isEmpty(); i++) {
                int behindTip = Math.max(0, surface.point(2, i) - tip);
                fromFace[i] = Math.min(fromFace[i], fromMuzzle[i] + behindTip);
            }
        }

        /**
         * The boxes round the left and the right eye, and in {@code ring} every block that shows an
         * eye or lies beside one, on any face of the head. An eye bone is the eye when the model
         * has one that shows it: other bones can have faces on the same texels.
         */
        private int[][][] eyeBoxes(Occupancy eyes, Set<String> head, boolean[] ring) {
            int[][][] boxes = {Body.emptyBox(), Body.emptyBox()};
            int[][] eyePoints = eyePoints(eyes, eyeBones(eyes, head));
            for (int[] eye : eyePoints) {
                for (int axis = 0; axis < 3; axis++) {
                    Body.stretch(boxes[eye[0] < 0 ? 0 : 1], axis, eye[axis]);
                }
            }
            if (eyePoints.length > 0) {
                for (ModelSurface.Face face : surface.faces()) {
                    if (head.isEmpty() || head.contains(face.bone())) {
                        forBlocks(face, block -> markRing(face, block, eyePoints, ring));
                    }
                }
            }
            return boxes;
        }

        private void markRing(
                ModelSurface.Face face, int block, int[][] eyePoints, boolean[] ring) {
            int x = surface.pointOn(face, block, 0);
            int y = surface.pointOn(face, block, 1);
            int z = surface.pointOn(face, block, 2);
            for (int[] eye : eyePoints) {
                if (squared(x - eye[0]) + squared(y - eye[1]) + squared(z - eye[2])
                        <= squared(EYE_RING)) {
                    ring[surface.find(block)] = true;
                    return;
                }
            }
        }

        private Set<String> eyeBones(Occupancy eyes, Set<String> head) {
            Set<String> all = new HashSet<>();
            Set<String> named = new HashSet<>();
            for (ModelSurface.Face face : surface.faces()) {
                String bone = face.bone();
                if ((head.isEmpty() || head.contains(bone))
                        && eyes.anyOn(face, surface.textureSize())) {
                    all.add(bone);
                    if (bone.startsWith("eye")) {
                        named.add(bone);
                    }
                }
            }
            return named.isEmpty() ? all : named;
        }

        /** The 3D points of the blocks that hold an eye texel, on the faces of the eye bones. */
        private int[][] eyePoints(Occupancy eyes, Set<String> bones) {
            List<int[]> points = new ArrayList<>();
            for (ModelSurface.Face face : surface.faces()) {
                if (bones.contains(face.bone())) {
                    forBlocks(
                            face,
                            block -> {
                                if (showsEye(eyes, face, block)) {
                                    points.add(
                                            new int[] {
                                                surface.pointOn(face, block, 0),
                                                surface.pointOn(face, block, 1),
                                                surface.pointOn(face, block, 2)
                                            });
                                }
                            });
                }
            }
            return points.toArray(new int[0][]);
        }

        private boolean showsEye(Occupancy eyes, ModelSurface.Face face, int block) {
            int grid = surface.grid();
            int left = block % surface.columns() * grid;
            int top = block / surface.columns() * grid;
            for (int v = Math.max(top, face.top()); v < Math.min(top + grid, face.bottom()); v++) {
                for (int u = Math.max(left, face.left());
                        u < Math.min(left + grid, face.right());
                        u++) {
                    if (eyes.contains(v * surface.textureSize() + u)) {
                        return true;
                    }
                }
            }
            return false;
        }

        private void forBlocks(ModelSurface.Face face, IntConsumer use) {
            int grid = surface.grid();
            int size = surface.textureSize();
            int right = Math.min(size, face.right());
            int bottom = Math.min(size, face.bottom());
            if (face.left() == face.right()) {
                return;
            }
            for (int row = Math.max(0, face.top()) / grid; row * grid < bottom; row++) {
                for (int column = Math.max(0, face.left()) / grid;
                        column * grid < right;
                        column++) {
                    use.accept(row * surface.columns() + column);
                }
            }
        }

        /**
         * Cuts the body in two with an upright plane through its middle: x = 0, and the place with
         * as much skin in front of it as behind it. A long tail so does not make one half small.
         */
        private PatchMask split(double angleDegrees) {
            // Math may differ in the last bit between machines; StrictMath gives one cut on all.
            double angle = StrictMath.toRadians(angleDegrees);
            long across = Math.round(StrictMath.cos(angle) * ANGLE_ONE);
            long along = Math.round(StrictMath.sin(angle) * ANGLE_ONE);
            int[] z = new int[size];
            Arrays.setAll(z, i -> surface.point(2, i));
            Arrays.sort(z);
            int middle = size == 0 ? 0 : z[size / 2];
            int side = new PatchNoise(seed, HALVES).below(2, 0, 0) == 0 ? 1 : -1;
            boolean[] second = new boolean[size];
            for (int i = 0; i < size; i++) {
                long behind = along * (surface.point(2, i) - middle);
                second[i] = side * (across * surface.point(0, i) + behind) > 0;
            }
            return filled(second);
        }

        /** Cuts the body in large cubes and gives whole cubes to the second animal, up to half. */
        private PatchMask patchwork() {
            int[][] box = body.box();
            int longest = 0;
            for (int axis = 0; axis < 3 && size > 0; axis++) {
                longest = Math.max(longest, box[1][axis] - box[0][axis]);
            }
            int side = Math.max(4 * STEPS, longest / PATCHWORK_CUBES);
            PatchNoise halves = new PatchNoise(seed, HALVES);
            int[] cubes = new int[size];
            for (int i = 0; i < size; i++) {
                cubes[i] =
                        halves.hash(
                                Math.floorDiv(surface.point(0, i) - box[0][0], side),
                                Math.floorDiv(surface.point(1, i) - box[0][1], side),
                                Math.floorDiv(surface.point(2, i) - box[0][2], side));
            }

            boolean[] second = new boolean[size];
            int[] order = sorted(cubes);
            for (int rank = 0; rank < size; rank++) {
                boolean sameCube = rank > 0 && cubes[order[rank]] == cubes[order[rank - 1]];
                second[order[rank]] = sameCube ? second[order[rank - 1]] : 2 * rank < size;
            }
            return filled(second);
        }

        private int cell(int axis, int i) {
            return Math.floorDiv(surface.point(axis, i), STEPS);
        }

        /** The radius of a spot when some spots of one size cover a share of the body. */
        private int radius(double share, int spots) {
            double units = Math.sqrt(share * size / (Math.PI * spots));
            return Math.max(STEPS * 3 / 2, (int) (units * STEPS));
        }

        /** Noise for the edge of a patch, up to {@code reach} steps to each side. */
        private int ragged(int i, int reach) {
            int hill = Math.max(4, reach / STEPS * 2);
            int x = cell(0, i);
            int y = cell(1, i);
            int z = cell(2, i);
            int noise = (2 * wide.smooth(x, y, z, hill) + fine.smooth(x, y, z, 3)) / 3;
            return noise * reach / PatchNoise.RANGE;
        }

        /** Picks blocks at random, each well away from the ones before it. */
        private int[] points(int count, int[] from) {
            PatchNoise draw = new PatchNoise(seed, SEEDS);
            int[] picked = new int[count];
            for (int number = 0; number < count && from.length > 0; number++) {
                long farthest = -1;
                for (int attempt = 0; attempt < TRIES; attempt++) {
                    int candidate = from[draw.below(from.length, number, attempt)];
                    long nearest = Long.MAX_VALUE;
                    for (int other = 0; other < number; other++) {
                        nearest = Math.min(nearest, squaredDistance(candidate, picked[other]));
                    }
                    if (nearest > farthest) {
                        farthest = nearest;
                        picked[number] = candidate;
                    }
                }
            }
            return picked;
        }

        private long squaredDistance(int i, int other) {
            return squared(surface.point(0, i) - surface.point(0, other))
                    + squared(surface.point(1, i) - surface.point(1, other))
                    + squared(surface.point(2, i) - surface.point(2, other));
        }

        /** The radius of one spot: 60 to 140 % of the middle one. */
        private int ownRadius(int number, int radius) {
            return radius * (60 + new PatchNoise(seed, SIZES).below(81, number, 0)) / 100;
        }

        /** For each block, how far it is outside the nearest spot; below 0 inside. */
        private int[] spots(int[] centres, int radius) {
            int[] outside = new int[size];
            Arrays.fill(outside, FAR);
            for (int number = 0; number < centres.length; number++) {
                int own = ownRadius(number, radius);
                for (int i = 0; i < size; i++) {
                    int distance = length(squaredDistance(i, centres[number])) - own;
                    outside[i] = Math.min(outside[i], distance);
                }
            }
            return outside;
        }

        /**
         * As {@link #spots}, with each spot drawn out along a line of its own, mostly nose to tail.
         */
        private int[] longSpots(int[] centres, int radius) {
            PatchNoise lines = new PatchNoise(seed, DIRECTIONS);
            int[] outside = new int[size];
            Arrays.fill(outside, FAR);
            for (int number = 0; number < centres.length; number++) {
                int own = ownRadius(number, radius);
                long lineX = lines.below(257, number, 0) - 128;
                long lineY = lines.below(257, number, 1) - 128;
                long lineZ = 256;
                long line = squared(lineX) + squared(lineY) + squared(lineZ);
                int centre = centres[number];
                for (int i = 0; i < size; i++) {
                    long dot =
                            lineX * (surface.point(0, i) - surface.point(0, centre))
                                    + lineY * (surface.point(1, i) - surface.point(1, centre))
                                    + lineZ * (surface.point(2, i) - surface.point(2, centre));
                    long along = squared(dot) / line;
                    long beside = squaredDistance(i, centre) - along;
                    int distance = length(beside + along / (SPLASH_STRETCH * SPLASH_STRETCH)) - own;
                    outside[i] = Math.min(outside[i], distance);
                }
            }
            return outside;
        }

        /** White where the score is lowest. */
        private PatchMask whiteFirst(int[] scores, double coverage) {
            return firstOf(sorted(scores), coverage);
        }

        /** White where the dark ends: the lowest scores stay dark. */
        private PatchMask whiteAfter(int[] darkScores, double coverage) {
            int[] order = sorted(darkScores);
            for (int low = 0, high = order.length - 1; low < high; low++, high--) {
                int kept = order[low];
                order[low] = order[high];
                order[high] = kept;
            }
            return firstOf(order, coverage);
        }

        private PatchMask firstOf(int[] order, double coverage) {
            byte[] strengths = new byte[surface.columns() * surface.columns()];
            int[] spread = new int[(int) Math.round(coverage * size)];
            for (int rank = 0; rank < spread.length; rank++) {
                spread[rank] = surface.block(order[rank]);
                strengths[spread[rank]] = (byte) FULL;
            }
            return new PatchMask(surface.textureSize(), surface.grid(), strengths, spread);
        }

        private PatchMask filled(boolean[] second) {
            byte[] strengths = new byte[surface.columns() * surface.columns()];
            int[] spread = new int[size];
            int count = 0;
            for (int i = 0; i < size; i++) {
                if (second[i]) {
                    spread[count++] = surface.block(i);
                    strengths[surface.block(i)] = (byte) FULL;
                }
            }
            return new PatchMask(
                    surface.textureSize(), surface.grid(), strengths, Arrays.copyOf(spread, count));
        }

        private PatchMask graded(int[] scores, double coverage, Grade grade) {
            return graded(scores, sorted(scores), coverage, grade);
        }

        /** Raises the level until the strengths add up to the coverage. */
        private PatchMask graded(int[] scores, int[] order, double coverage, Grade grade) {
            long wanted = Math.round(coverage * size * FULL);
            int low = Arrays.stream(scores).min().orElse(0) - FAR / 8;
            int high = Arrays.stream(scores).max().orElse(0) + FAR / 8;
            while (low < high) {
                int middle = Math.floorDiv(low + high, 2);
                if (total(grade, middle) >= wanted) {
                    high = middle;
                } else {
                    low = middle + 1;
                }
            }
            int level = low;
            if (total(grade, level) - wanted > wanted - total(grade, level - 1)) {
                level--;
            }

            byte[] strengths = new byte[surface.columns() * surface.columns()];
            int[] spread = new int[size];
            int count = 0;
            for (int i : order) {
                int strength = grade.of(i, level);
                if (strength > 0) {
                    spread[count++] = surface.block(i);
                    strengths[surface.block(i)] = (byte) strength;
                }
            }
            return new PatchMask(
                    surface.textureSize(), surface.grid(), strengths, Arrays.copyOf(spread, count));
        }

        private long total(Grade grade, int level) {
            long total = 0;
            for (int i = 0; i < size; i++) {
                total += grade.of(i, level);
            }
            return total;
        }
    }

    /**
     * The strength of a block when the pattern has grown to a level; it never falls as that rises.
     */
    @FunctionalInterface
    private interface Grade {
        int of(int i, int level);
    }
}
