package net.dumbcode.projectnublar.client.renderer.mask;

import java.util.Arrays;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * What the patch patterns ask of the body of an animal: which part of it each block of the skin is,
 * how far a block lies from the ends that turn white first, and where the eyes are.
 *
 * <p>The blocks go by their number on the {@link ModelSurface}. The sums are done in the order of
 * {@code tools/pigment/patterns.py}, so both give the same blocks. Immutable.
 */
final class PatchBody {
    /**
     * The blocks of the male Tyrannosaurus, on which the pictures of the patterns were approved.
     */
    private static final double APPROVED_BLOCKS = 28_149;

    /** The body is measured in slices of this many units from nose to tail. */
    private static final double SLICE = 4;

    /** A face looks down or to the front when its direction is this far to that side. */
    private static final double FACING = -0.5;

    /** The tip of the muzzle is this share of the head. */
    private static final double TIP = 0.28;

    /** The share of the skin nearest to the muzzle that counts as near it. */
    private static final double NEAR_SHARE = 0.174;

    final int size;

    /** 1 on the Tyrannosaurus: the patches of a smaller animal are smaller. */
    final double scale;

    /** 0 at the feet, the belly, the face and the tail tip, up to 1 along the back. */
    final double[] core;

    /** Above 0 on the lower legs and the feet. */
    final double[] feet;

    /** 0 on the lower side of body, tail and neck, up to 1 on their top. */
    final double[] top;

    /** 0 at the muzzle, 1 where a sixth of the skin lies nearer to it, and so on. */
    final double[] away;

    /** 1 at the tip of the muzzle, 0 from a quarter of the head on. */
    final double[] tip;

    /** 1 on the head, down to 0 behind the neck of most animals. */
    final double[] nearHead;

    final boolean[] isHead;
    final boolean[] isLimb;
    final boolean[] isChest;

    /**
     * The middle of the right eye and of the left one; an eye that the model does not have is out.
     */
    final List<double[]> eyes;

    private final double[][] places;
    private final Region[] regions;

    PatchBody(ModelSurface surface, Occupancy eyes) {
        this.size = surface.size();
        this.scale = Math.sqrt(size / APPROVED_BLOCKS);
        this.places = new double[3][size];
        for (int axis = 0; axis < 3; axis++) {
            for (int i = 0; i < size; i++) {
                places[axis][i] = surface.place(axis, i);
            }
        }
        this.regions = regions(surface);
        this.isHead = in(Region.HEAD);
        this.isLimb = in(Region.FOOT, Region.LOWER, Region.UPPER);

        boolean[] down = facing(surface, 1);
        boolean[] front = facing(surface, 2);
        double[] height = heights(in(Region.TORSO, Region.TAIL));
        Head head = new Head();
        this.core = cores(height, down, front, head);
        this.feet = new double[size];
        this.top = new double[size];
        for (int i = 0; i < size; i++) {
            feet[i] = regions[i] == Region.FOOT ? 1.4 : regions[i] == Region.LOWER ? 1 : 0;
            if (!down[i] && !front[i]) {
                top[i] = isTrunk(i) ? height[i] : regions[i] == Region.NECK ? 0.6 : 0;
            }
        }
        this.isChest = chest(front);
        this.away = head.away();
        this.tip = head.tip();
        this.nearHead = head.near();
        this.eyes = eyes(surface, eyes);
    }

    /**
     * Returns one coordinate of every block: 0 = x, 1 = y, 2 = z. The array is not to be changed.
     */
    double[] places(int axis) {
        return places[axis];
    }

    /** Returns the square of the way from a block to a place. */
    double squaredTo(int i, double x, double y, double z) {
        double partX = places[0][i] - x;
        double partY = places[1][i] - y;
        double partZ = places[2][i] - z;
        return partX * partX + partY * partY + partZ * partZ;
    }

    /**
     * The parts of a body, by how the names of their bones start. Upper and lower case are the
     * same, and the first part that fits wins. A bone with another name is of the part of its
     * parent.
     */
    private enum Region {
        HEAD(
                "head",
                "snout",
                "jaw",
                "lowerjaw",
                "forehead",
                "eye",
                "crest",
                "cheek",
                "teeth",
                "horn",
                "frill",
                "beak"),
        NECK("neck", "throat", "dewalp", "quills"),
        TAIL("tail", "undertail"),
        FOOT(
                "foot",
                "hand",
                "toe",
                "claw",
                "leftindex",
                "leftmiddle",
                "leftring",
                "rightindex",
                "rightmiddle",
                "rightring",
                "rightarm"),
        LOWER("calf", "ankle", "forearm", "legmiddle", "leglower", "armright2", "armleft2"),
        UPPER("thigh", "bicep", "delt", "legupper", "armright", "armleft"),
        TORSO("hips", "chest", "belly", "shoulder", "body", "pubis", "lowerbody");

        private final List<String> starts;

        Region(String... starts) {
            this.starts = List.of(starts);
        }

        private static Region of(String bone, Map<String, String> parentOfBone) {
            for (String next = bone; next != null; next = parentOfBone.get(next)) {
                String name = next.toLowerCase(Locale.ROOT);
                for (Region region : values()) {
                    if (region.starts.stream().anyMatch(name::startsWith)) {
                        return region;
                    }
                }
            }
            return TORSO;
        }
    }

    private static Region[] regions(ModelSurface surface) {
        Map<String, Region> ofBone = new HashMap<>();
        Region[] regions = new Region[surface.size()];
        for (int i = 0; i < regions.length; i++) {
            regions[i] =
                    ofBone.computeIfAbsent(
                            surface.boneOf(i), bone -> Region.of(bone, surface.parentOfBone()));
        }
        return regions;
    }

    private boolean[] in(Region... parts) {
        List<Region> wanted = List.of(parts);
        boolean[] inside = new boolean[size];
        for (int i = 0; i < size; i++) {
            inside[i] = wanted.contains(regions[i]);
        }
        return inside;
    }

    private boolean isTrunk(int i) {
        return regions[i] == Region.TORSO || regions[i] == Region.TAIL;
    }

    /**
     * The blocks on a face that looks to the low side of an axis: down for y, to the front for z.
     */
    private static boolean[] facing(ModelSurface surface, int axis) {
        boolean[] facing = new boolean[surface.size()];
        Map<ModelSurface.Face, Boolean> known = new IdentityHashMap<>();
        for (int i = 0; i < facing.length; i++) {
            facing[i] =
                    known.computeIfAbsent(surface.faceOf(i), face -> face.normal(axis) < FACING);
        }
        return facing;
    }

    /** How high each block of the trunk lies in its slice of the body, from 0 to nearly 1. */
    private double[] heights(boolean[] isTrunk) {
        Map<Integer, double[]> slices = new HashMap<>();
        for (int i = 0; i < size; i++) {
            if (isTrunk[i]) {
                double y = places[1][i];
                double[] ends = slices.computeIfAbsent(slice(i), _ -> new double[] {y, y});
                ends[0] = Math.min(ends[0], y);
                ends[1] = Math.max(ends[1], y);
            }
        }
        double[] heights = new double[size];
        for (int i = 0; i < size; i++) {
            if (isTrunk[i]) {
                double[] ends = slices.get(slice(i));
                heights[i] = (places[1][i] - ends[0]) / (ends[1] - ends[0] + 1);
            }
        }
        return heights;
    }

    private int slice(int i) {
        return (int) Math.floor(places[2][i] / SLICE);
    }

    private double[] cores(double[] height, boolean[] down, boolean[] front, Head head) {
        double[] tail = ends(2, in(Region.TAIL));
        double[] upper = ends(1, in(Region.UPPER));
        double[] cores = new double[size];
        for (int i = 0; i < size; i++) {
            double trunk = down[i] ? 0 : 0.25 + 0.75 * height[i];
            cores[i] =
                    switch (regions[i]) {
                        case TORSO -> trunk;
                        case TAIL -> trunk * (1 - Math.clamp(part(places[2][i], tail), 0, 1));
                        case NECK ->
                                (down[i] || front[i] ? 0.35 : 0.85) * (0.5 + 0.5 * head.behind(i));
                        case UPPER -> 0.15 + partOf(0.6, places[1][i], upper);
                        case LOWER -> 0.12;
                        case HEAD -> 0.45 * part(places[2][i], head.ends);
                        case FOOT -> 0;
                    };
        }
        return cores;
    }

    /** The front half of the torso, and the front of the neck. */
    private boolean[] chest(boolean[] front) {
        double[] z = new double[size];
        int count = 0;
        for (int i = 0; i < size; i++) {
            if (regions[i] == Region.TORSO) {
                z[count++] = places[2][i];
            }
        }
        Arrays.sort(z, 0, count);
        double middle = count == 0 ? 0 : (z[(count - 1) / 2] + z[count / 2]) / 2;

        boolean[] chest = new boolean[size];
        for (int i = 0; i < size; i++) {
            chest[i] =
                    regions[i] == Region.TORSO && places[2][i] < middle
                            || regions[i] == Region.NECK && front[i];
        }
        return chest;
    }

    /** The lowest and the highest coordinate of some blocks; 0 and 0 for no block. */
    private double[] ends(int axis, boolean[] inside) {
        double[] ends = {Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY};
        for (int i = 0; i < size; i++) {
            if (inside[i]) {
                ends[0] = Math.min(ends[0], places[axis][i]);
                ends[1] = Math.max(ends[1], places[axis][i]);
            }
        }
        return ends[0] > ends[1] ? new double[2] : ends;
    }

    /** The way from the low end to the high end as 0 to 1; 0 when the ends are one place. */
    private static double part(double value, double[] ends) {
        return partOf(1, value, ends);
    }

    private static double partOf(double whole, double value, double[] ends) {
        double length = ends[1] - ends[0];
        return length == 0 ? 0 : whole * (value - ends[0]) / length;
    }

    /** The middle of some blocks, added up in the order of the skin. */
    private double[] middle(boolean[] inside) {
        double[] sum = new double[3];
        int count = 0;
        for (int i = 0; i < size; i++) {
            if (inside[i]) {
                count++;
                for (int axis = 0; axis < 3; axis++) {
                    sum[axis] += places[axis][i];
                }
            }
        }
        for (int axis = 0; axis < 3 && count > 0; axis++) {
            sum[axis] /= count;
        }
        return sum;
    }

    /** The eyes are the blocks with a texel of the eyes layer, parted at the middle of the body. */
    private List<double[]> eyes(ModelSurface surface, Occupancy eyes) {
        boolean[] right = new boolean[size];
        boolean[] left = new boolean[size];
        boolean hasRight = false;
        boolean hasLeft = false;
        for (int i = 0; i < size; i++) {
            if (showsEye(surface, eyes, i)) {
                boolean isRight = places[0][i] > 0;
                right[i] = isRight;
                left[i] = !isRight;
                hasRight |= isRight;
                hasLeft |= !isRight;
            }
        }
        if (hasRight && hasLeft) {
            return List.of(middle(right), middle(left));
        }
        return hasRight ? List.of(middle(right)) : hasLeft ? List.of(middle(left)) : List.of();
    }

    private static boolean showsEye(ModelSurface surface, Occupancy eyes, int i) {
        int grid = surface.grid();
        int left = surface.block(i) % surface.columns() * grid;
        int top = surface.block(i) / surface.columns() * grid;
        for (int v = top; v < top + grid; v++) {
            for (int u = left; u < left + grid; u++) {
                if (eyes.contains(v * surface.textureSize() + u)) {
                    return true;
                }
            }
        }
        return false;
    }

    /** The head of the animal. A model with no head has none of its values, only 0. */
    private final class Head {
        /** The front of the muzzle and the back of the head, on z. */
        private final double[] ends = ends(2, isHead);

        private final double length = ends[1] - ends[0];
        private final double[] middle = middle(isHead);

        private double headsFromMiddle(int i) {
            return Math.sqrt(squaredTo(i, middle[0], middle[1], middle[2])) / length;
        }

        /** 0 at the head, 1 a head length behind it. */
        private double behind(int i) {
            return length == 0 ? 0 : Math.clamp(headsFromMiddle(i) - 0.6, 0, 1);
        }

        private double[] near() {
            double[] near = new double[size];
            for (int i = 0; i < size && length > 0; i++) {
                near[i] = Math.clamp(1.6 - 0.8 * headsFromMiddle(i), 0, 1);
            }
            return near;
        }

        private double[] tip() {
            double reach = TIP * length;
            double[] tip = new double[size];
            for (int i = 0; i < size && length > 0; i++) {
                if (isHead[i]) {
                    tip[i] = Math.clamp(1 - (places[2][i] - ends[0]) / reach, 0, 1);
                }
            }
            return tip;
        }

        /**
         * Counted in skin and not in units, so a small head and a long neck are as near as they
         * look. A model with no head counts from its front end.
         */
        private double[] away() {
            double[] whole = {0, 0};
            if (length == 0) {
                boolean[] all = new boolean[size];
                Arrays.fill(all, true);
                whole = ends(2, all);
            }
            double start = length == 0 ? whole[0] : ends[0];
            double reach = TIP * (length == 0 ? whole[1] - whole[0] : length);
            boolean[] muzzle = new boolean[size];
            for (int i = 0; i < size; i++) {
                muzzle[i] = (length == 0 || isHead[i]) && places[2][i] < start + reach;
            }

            double[] middleOfMuzzle = middle(muzzle);
            double[] far = new double[size];
            for (int i = 0; i < size; i++) {
                far[i] = squaredTo(i, middleOfMuzzle[0], middleOfMuzzle[1], middleOfMuzzle[2]);
            }
            int[] order = PatchPattern.sorted(far);
            double[] away = new double[size];
            for (int rank = 0; rank < size; rank++) {
                away[order[rank]] = rank / (NEAR_SHARE * size);
            }
            return away;
        }
    }
}
