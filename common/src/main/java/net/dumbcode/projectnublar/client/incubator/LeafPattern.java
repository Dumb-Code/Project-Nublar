package net.dumbcode.projectnublar.client.incubator;

import static net.dumbcode.projectnublar.incubator.rule.IncubatorRules.PANE_HEIGHT;
import static net.dumbcode.projectnublar.incubator.rule.IncubatorRules.PANE_WIDTH;

import it.unimi.dsi.fastutil.HashCommon;
import net.minecraft.core.BlockPos;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

/**
 * The plants of one Incubator's bed, by the formula of the original mod's bed shader. Bare wood,
 * dark green and leaves each come up at their own fill, pixel by pixel. The noise is worked out
 * once, so a picture of any fill is a comparison per pixel.
 */
final class LeafPattern {
    private static final int BARE = 0;
    private static final int OFFSETS = 10_000;
    private static final float NEVER = Float.POSITIVE_INFINITY;

    /** The noise repeats after this many cells. */
    private static final int PERIOD = 289;

    private static final double SHADE_WIDTH = 12;

    private static final int LEAF_MIDDLE = 0x33_6D_27;
    private static final int LEAF_EDGE = 0x55_80_30;
    private static final int DARK_GREEN = 0x43_75_30;
    private static final int WOOD = 0x6E_53_24;
    private static final int DARK_WOOD = 0x54_33_18;
    private static final int VERY_DARK_WOOD = 0x36_17_0D;

    private final int[] leafColour = new int[PANE_WIDTH * PANE_HEIGHT];
    private final int[] greenColour = new int[PANE_WIDTH * PANE_HEIGHT];
    private final int[] woodColour = new int[PANE_WIDTH * PANE_HEIGHT];

    /** The fill above which each kind shows, from 0 to 1, or {@link #NEVER}. */
    private final float[] leafFrom = new float[PANE_WIDTH * PANE_HEIGHT];

    private final float[] greenFrom = new float[PANE_WIDTH * PANE_HEIGHT];
    private final float[] woodFrom = new float[PANE_WIDTH * PANE_HEIGHT];

    /** The distances to the nearest and the second nearest point of {@link #findCells}. */
    private double nearest;

    private double second;

    LeafPattern(double offsetX, double offsetY) {
        for (int y = 0; y < PANE_HEIGHT; y++) {
            for (int x = 0; x < PANE_WIDTH; x++) {
                grow(
                        y * PANE_WIDTH + x,
                        offsetX + (double) x / PANE_WIDTH,
                        offsetY + (double) y / PANE_HEIGHT,
                        edgeShade(x, y));
            }
        }
    }

    /** Returns the pattern of the Incubator at a place; the same place gives the same pattern. */
    static LeafPattern of(BlockPos incubator) {
        // Mixed, because near seeds start with near numbers.
        RandomSource random = RandomSource.create(HashCommon.mix(incubator.asLong()));
        return new LeafPattern(random.nextDouble() * OFFSETS, random.nextDouble() * OFFSETS);
    }

    /**
     * Returns the plant colour of a pane pixel, or 0 where the bed is bare.
     *
     * @param share the plant matter as a share of the limit, 0 to 1
     */
    int colour(int x, int y, float share) {
        int pixel = y * PANE_WIDTH + x;
        if (share > leafFrom[pixel]) {
            return leafColour[pixel];
        }
        if (share > greenFrom[pixel]) {
            return greenColour[pixel];
        }
        return share > woodFrom[pixel] ? woodColour[pixel] : BARE;
    }

    private void grow(int pixel, double x, double y, double edge) {
        findCells(x * 20, y * 20, true);
        double leaf = nearest;
        double shade = (nearest * second * 0.5 + 0.5) * edge;
        leafColour[pixel] = shaded(leaf < 0.3 ? LEAF_MIDDLE : LEAF_EDGE, shade);
        double leafNeed = Math.sqrt(leaf / 0.6);
        leafFrom[pixel] =
                leafNeed >= 1
                        ? NEVER
                        : plantFill((leafNeed + 0.5 - perlin(x * 4, y * 4)) / 2 + 0.25);

        findCells(x * 51, y * 51, true);
        double steps = Math.ceil(Mth.clamp(nearest * second, 0.0001, 1) * 3) / 3;
        greenColour[pixel] = shaded(DARK_GREEN, 0.6 * steps * shade);
        findCells(x * 21.5, y * 21.5, true);
        double greenNeed = 2 - second;
        double greenNoise = perlin((x + 512.051) * 4, (y + 512.051) * 4);
        greenFrom[pixel] = greenNeed >= 1 ? NEVER : plantFill((greenNeed + 0.5 - greenNoise) / 2);

        woodColour[pixel] = shaded(woodAt(x, y), shade);
        findCells((x - 671.51) * 4, (y - 671.51) * 4, false);
        double woodNoise = perlin((x - 671.51) * 20, (y - 671.51) * 20) - 0.5 - nearest;
        double woodNeed = (0.65 - woodNoise) / 2.25;
        woodFrom[pixel] = woodNeed > 1 ? NEVER : (float) Math.max(0, woodNeed * 0.6 - 0.05);
    }

    private int woodAt(double x, double y) {
        findCells(x * 15, y * 15, true);
        boolean twig = nearest < 0.8;
        if (!twig) {
            findCells(x * 50, y * 50, true);
            twig = nearest < 0.65;
        }
        if (!twig) {
            return WOOD;
        }
        findCells(x * 52.2, y * 52.2, true);
        return nearest * second > 0.7 ? DARK_WOOD : VERY_DARK_WOOD;
    }

    /** Returns the fill at which the plants, which start at a tenth of the bed, reach a growth. */
    private static float plantFill(double growth) {
        if (growth > 1) {
            return NEVER;
        }
        return growth <= 0 ? 0 : (float) (0.1 + 0.9 * growth);
    }

    private static double edgeShade(int x, int y) {
        return edgeShade(x) * edgeShade(y) * edgeShade(PANE_WIDTH - x) * edgeShade(PANE_HEIGHT - y);
    }

    private static double edgeShade(int distance) {
        return Math.min(1, distance / SHADE_WIDTH * 0.7 + 0.3);
    }

    private static int shaded(int colour, double shade) {
        return ARGB.color(
                shadedPart(ARGB.red(colour), shade),
                shadedPart(ARGB.green(colour), shade),
                shadedPart(ARGB.blue(colour), shade));
    }

    private static int shadedPart(int part, double shade) {
        return (int) Math.clamp(Math.round(part * shade), 0, 255);
    }

    // The noise.

    private static int permute(int value) {
        return (value * 34 + 1) * value % PERIOD;
    }

    /** Finds the two nearest points of the cell noise. */
    private void findCells(double x, double y, boolean manhattan) {
        int cellX = Mth.floor(x);
        int cellY = Mth.floor(y);
        int hashX = Math.floorMod(cellX, PERIOD);
        int hashY = Math.floorMod(cellY, PERIOD);
        nearest = Double.MAX_VALUE;
        second = Double.MAX_VALUE;
        for (int corner = 0; corner < 4; corner++) {
            int right = corner & 1;
            int down = corner >> 1;
            int hash = permute(permute(hashX + right) + hashY + down);
            double dx = x - cellX - 0.5 - right + (hash % 7) / 7.0 + 1 / 14.0;
            double dy = y - cellY - 0.5 - down + (hash / 7 % 7) / 7.0 + 1 / 14.0;
            double distance = manhattan ? Math.abs(dx) + Math.abs(dy) : dx * dx + dy * dy;
            if (distance < nearest) {
                second = nearest;
                nearest = distance;
            } else if (distance < second) {
                second = distance;
            }
        }
        nearest = Math.sqrt(nearest);
        second = Math.sqrt(second);
    }

    /** Returns Perlin noise, about 0 to 1. */
    private static double perlin(double x, double y) {
        int cellX = Mth.floor(x);
        int cellY = Mth.floor(y);
        double partX = x - cellX;
        double partY = y - cellY;
        double fadeX = Mth.smoothstep(partX);
        double low =
                Mth.lerp(
                        fadeX,
                        slope(cellX, cellY, partX, partY),
                        slope(cellX + 1, cellY, partX - 1, partY));
        double high =
                Mth.lerp(
                        fadeX,
                        slope(cellX, cellY + 1, partX, partY - 1),
                        slope(cellX + 1, cellY + 1, partX - 1, partY - 1));
        return (2.3 * Mth.lerp(Mth.smoothstep(partY), low, high) + 1) / 2;
    }

    private static double slope(int cellX, int cellY, double dx, double dy) {
        int hash = permute(permute(Math.floorMod(cellX, PERIOD)) + Math.floorMod(cellY, PERIOD));
        double gradientX = Mth.frac(hash * 0.0243902439) * 2 - 1;
        double gradientY = Math.abs(gradientX) - 0.5;
        gradientX -= Math.floor(gradientX + 0.5);
        double norm =
                1.79284291400159
                        - 0.85373472095314 * (gradientX * gradientX + gradientY * gradientY);
        return norm * (gradientX * dx + gradientY * dy);
    }
}
