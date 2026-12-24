package net.dumbcode.projectnublar.client.renderer.mask;

import java.util.Arrays;
import java.util.Locale;
import org.jspecify.annotations.Nullable;

/**
 * Spreads the paint of one pattern layer over the body of an abundant animal, so its stripes grow
 * together. Each block beside the paint takes the paint of the nearest painted block, but none on a
 * bone that the animal does not draw. One object grows one layer once; not thread-safe.
 */
final class PatternGrowth {
    /** Grown stripes: how far paint spreads across, down and along the body, as 256 ÷ the reach. */
    private static final int[] growthCost = {217, 165, 244};

    private static final int GROWTH_ONE = 256;

    /** Grown stripes: the reach changes by up to 17 % from place to place, so some gaps stay. */
    private static final int GROWTH_RIPPLE = 44;

    /** Grown stripes: on the small cubes of the head the paint reaches a third less far. */
    private static final int GROWTH_HEAD_COST = 384;

    private static final int NOT_FOUND = -1;
    private static final int STEPS = ModelSurface.STEPS_PER_UNIT;

    /** The field of noise that parts the paint of one animal from that of another. */
    private static final int RIPPLE_NOISE = 8;

    /** The width of one hill of that noise. */
    private static final int RIPPLE_UNITS = 4;

    private static final String HEAD = "head";

    private final ModelSurface surface;
    private final SparseLayer pattern;
    private final PatchNoise ripple;

    /** The texels on the bones that no layer of the look paints. */
    private final Occupancy bare;

    private final int[] argb;
    private final int[] free;
    private final int[] sources;
    private final int[] sourceZ;
    private final boolean[] isHead;
    private int painted;

    /** {@code look}: the painted texels of every layer of the look. */
    PatternGrowth(ModelSurface surface, SparseLayer pattern, Occupancy look, long seed) {
        this.surface = surface;
        this.pattern = pattern;
        this.ripple = new PatchNoise(seed, RIPPLE_NOISE);
        int size = surface.textureSize();
        BoneMask drawn = BoneMask.scan(surface, look);
        this.bare = Occupancy.onFaces(surface, size, size, bone -> !drawn.draws(bone));
        this.argb = new int[size * size];
        for (int i = 0; i < pattern.size(); i++) {
            argb[pattern.index(i)] = pattern.argb(i);
        }

        String head = firstHead();
        this.isHead = new boolean[surface.size()];
        for (int i = 0; i < isHead.length; i++) {
            isHead[i] = isUnder(surface.boneOf(i), head);
        }
        this.free = new int[surface.size()];
        this.sources = sourcesByZ();
        this.sourceZ = Arrays.stream(sources).map(i -> surface.point(2, i)).toArray();
    }

    /** The top head bone above the first face that has one: all bones below it are the head. */
    private @Nullable String firstHead() {
        for (ModelSurface.Face face : surface.faces()) {
            String top = null;
            for (String bone = face.bone(); bone != null; bone = surface.parentOfBone().get(bone)) {
                if (bone.toLowerCase(Locale.ROOT).startsWith(HEAD)) {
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
        for (String next = bone; next != null; next = surface.parentOfBone().get(next)) {
            if (next.equals(top)) {
                return true;
            }
        }
        return false;
    }

    /** Counts the free texels of each block and returns the painted blocks from nose to tail. */
    private int[] sourcesByZ() {
        int[] z = new int[surface.size()];
        int count = 0;
        for (int i = 0; i < z.length; i++) {
            int drawn = 0;
            for (int place = 0; place < surface.grid() * surface.grid(); place++) {
                int texel = texel(i, place);
                if (argb[texel] != 0) {
                    drawn += surface.covers(texel) ? 1 : 0;
                } else {
                    free[i] += takesPaint(texel) ? 1 : 0;
                }
            }
            painted += drawn;
            count += drawn > 0 ? 1 : 0;
            z[i] = drawn > 0 ? surface.point(2, i) : Integer.MAX_VALUE;
        }
        return Arrays.copyOf(PatchMask.sorted(z), count);
    }

    /** Returns the layer with a share of its own area more, or the layer itself for no growth. */
    SparseLayer by(double share) {
        long wanted = Math.round(share * painted);
        if (wanted == 0) {
            return pattern;
        }

        int[] nearest = new int[surface.size()];
        int[] cost = new int[surface.size()];
        Arrays.fill(nearest, NOT_FOUND);
        Arrays.fill(cost, Integer.MAX_VALUE);
        int[][] box = surface.box();
        int farthest = box[1][0] - box[0][0] + box[1][1] - box[0][1] + box[1][2] - box[0][2];
        // A short reach first: a stripe seldom grows far, and a short search is a fast one.
        int reach = 2 * STEPS;
        search(nearest, cost, reach);
        while (gained(cost, reach) < wanted && reach <= farthest) {
            reach *= 2;
            search(nearest, cost, reach);
        }

        long gained = 0;
        for (int i : PatchMask.sorted(cost)) {
            if (gained >= wanted || nearest[i] == NOT_FOUND) {
                break;
            }
            gained += free[i];
            paint(i, nearest[i]);
        }
        return SparseLayer.of(argb, surface.textureSize(), surface.textureSize());
    }

    /** The free texels that no block still to be found can come before. */
    private long gained(int[] cost, int reach) {
        int sure = reach * GROWTH_ONE / (GROWTH_ONE + GROWTH_RIPPLE);
        long gained = 0;
        for (int i = 0; i < cost.length; i++) {
            gained += cost[i] < sure ? free[i] : 0;
        }
        return gained;
    }

    /** Finds the nearest painted block of each block that has none yet, up to a reach. */
    private void search(int[] nearest, int[] cost, int reach) {
        long limit = PatchMask.squared((long) reach * GROWTH_ONE);
        for (int i = 0; i < nearest.length; i++) {
            if (nearest[i] == NOT_FOUND && free[i] > 0) {
                nearest[i] = nearestSource(i, limit);
                if (nearest[i] != NOT_FOUND) {
                    long found = squaredCost(i, nearest[i]);
                    cost[i] = rippled(i, PatchMask.length(found) / GROWTH_ONE);
                }
            }
        }
    }

    /** Looks toward the tail and toward the nose, until the way along the body alone is longer. */
    private int nearestSource(int i, long limit) {
        int z = surface.point(2, i);
        int found = Arrays.binarySearch(sourceZ, z);
        int start = found < 0 ? -found - 1 : found;
        int nearest = NOT_FOUND;
        long best = limit;
        for (int at = start; at < sources.length && along(at, z) <= best; at++) {
            long distance = squaredCost(i, sources[at]);
            if (distance < best) {
                best = distance;
                nearest = sources[at];
            }
        }
        for (int at = start - 1; at >= 0 && along(at, z) <= best; at--) {
            long distance = squaredCost(i, sources[at]);
            if (distance < best) {
                best = distance;
                nearest = sources[at];
            }
        }
        return nearest;
    }

    private long along(int at, int z) {
        return PatchMask.squared((long) (sourceZ[at] - z) * growthCost[2]);
    }

    private long squaredCost(int i, int source) {
        long sum = 0;
        for (int axis = 0; axis < 3; axis++) {
            long part = surface.point(axis, i) - surface.point(axis, source);
            sum += PatchMask.squared(part * growthCost[axis]);
        }
        return sum;
    }

    private int rippled(int i, int distance) {
        double noise =
                ripple.smooth(
                        surface.place(0, i),
                        surface.place(1, i),
                        surface.place(2, i),
                        RIPPLE_UNITS);
        int reach = GROWTH_ONE + (int) (noise * GROWTH_RIPPLE);
        int cost = distance * GROWTH_ONE / reach;
        return isHead[i] ? cost * GROWTH_HEAD_COST / GROWTH_ONE : cost;
    }

    /** Fills the free texels of a block with the texels of the same places of another one. */
    private void paint(int i, int source) {
        int texels = surface.grid() * surface.grid();
        int first = 0;
        while (argb[texel(source, first)] == 0 || !surface.covers(texel(source, first))) {
            first++;
        }
        int spare = argb[texel(source, first)];
        for (int place = 0; place < texels; place++) {
            int texel = texel(i, place);
            if (argb[texel] == 0 && takesPaint(texel)) {
                int colour = argb[texel(source, place)];
                argb[texel] = colour != 0 ? colour : spare;
            }
        }
    }

    /** Whether paint can spread to a clear texel: only bones that the look draws show it. */
    private boolean takesPaint(int texel) {
        return surface.covers(texel) && !bare.contains(texel);
    }

    private int texel(int i, int place) {
        int block = surface.block(i);
        int column = block % surface.columns() * surface.grid() + place % surface.grid();
        int row = block / surface.columns() * surface.grid() + place / surface.grid();
        return row * surface.textureSize() + column;
    }
}
