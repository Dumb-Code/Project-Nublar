package net.dumbcode.projectnublar.entity.vehicle.rule;

import java.util.Objects;

/**
 * How bright the lamps of a vehicle light each place of the road: the long warm light ahead of the
 * headlights, or the short red shine behind the rear lamps. It has no steps. {@link #pixel} gives
 * the same light as a picture, which the client lays on the road.
 *
 * <p>A place is given by its way along the light and by its way to the side. For the headlights the
 * way along counts in blocks ahead of the lamps. For the rear lamps it counts in lengths of the
 * shine ({@link #tailLength}) behind them, so one picture serves both lengths.
 *
 * <p>Immutable.
 */
public final class LightPool {
    /** The pixels of the picture across the light. */
    public static final int PICTURE_WIDTH = 64;

    /** The pixels of the picture along the light. */
    public static final int PICTURE_LENGTH = 128;

    private static final double HEADLIGHT_START = -2.0;
    private static final double HEADLIGHT_END = 36.0;
    private static final double HEADLIGHT_HALF_WIDTH = 8.0;

    private static final double TAIL_START = -0.3;
    private static final double TAIL_END = 1.1;

    /** The picture of the red shine reaches this far beside the outer lamp, in blocks. */
    private static final double TAIL_MARGIN = 1.5;

    /** The red shine ends this far beside the outer lamp, in blocks. */
    private static final double TAIL_SPREAD = 1.2;

    /** Under the car the red shine ends at this part of its length ahead of the lamps. */
    private static final double TAIL_UNDER_CAR = 0.23;

    private static final double TAIL_LENGTH = 3.5;
    private static final double BRAKING_TAIL_LENGTH = 5.0;

    /** The full strength in the numbers of the headlight rule, as a block light level. */
    private static final double FULL = 15.0;

    private final Rule rule;
    private final double lampLeft;
    private final double start;
    private final double end;
    private final double halfWidth;

    private LightPool(Rule rule, double lampLeft, double start, double end, double halfWidth) {
        this.rule = rule;
        this.lampLeft = lampLeft;
        this.start = start;
        this.end = end;
        this.halfWidth = halfWidth;
    }

    /** The strength at a place, from its way along the light and its way beside the outer lamp. */
    @FunctionalInterface
    private interface Rule {
        double at(double along, double beside);
    }

    /**
     * Returns the light ahead of a pair of headlights.
     *
     * @param lampLeft the left lamp, in blocks to the left of the middle of the vehicle
     */
    public static LightPool headlight(double lampLeft) {
        return new LightPool(
                LightPool::headlightAt,
                lampLeft,
                HEADLIGHT_START,
                HEADLIGHT_END,
                HEADLIGHT_HALF_WIDTH);
    }

    /**
     * Returns the red shine behind the rear lamps.
     *
     * @param lampLeft the outer left lamp, in blocks to the left of the middle of the vehicle
     */
    public static LightPool tail(double lampLeft) {
        return new LightPool(
                LightPool::tailAt, lampLeft, TAIL_START, TAIL_END, lampLeft + TAIL_MARGIN);
    }

    /**
     * Returns how far the red shine reaches behind the rear lamps, in blocks.
     *
     * @param braking 0 while the driver does not brake, 1 while he does, and between the two while
     *     the lamps change
     */
    public static double tailLength(double braking) {
        return TAIL_LENGTH + (BRAKING_TAIL_LENGTH - TAIL_LENGTH) * braking;
    }

    private static double headlightAt(double ahead, double beside) {
        double spread = beside / (1.5 + 0.19 * Math.max(ahead, 0.0));
        double level =
                16.0
                        - 0.72 * Math.max(ahead - 12.0, 0.0)
                        - 1.3 * Math.max(2.0 - ahead, 0.0)
                        - 7.0 * Math.max(-ahead, 0.0)
                        - 10.0 * spread * spread;
        return Math.clamp(level, 0.0, FULL) / FULL;
    }

    private static double tailAt(double behind, double beside) {
        double spread = beside / TAIL_SPREAD;
        return Math.clamp(1.0 - behind * behind, 0.0, 1.0)
                * Math.clamp(1.0 - spread * spread, 0.0, 1.0)
                * Math.clamp(1.0 + behind / TAIL_UNDER_CAR, 0.0, 1.0);
    }

    /**
     * Returns the strength of the light at a place, 0 to 1.
     *
     * @param along the way along the light: for the headlights the blocks ahead of the lamps, for
     *     the rear lamps the blocks behind them ÷ {@link #tailLength}
     * @param side blocks to the left of the middle of the vehicle; below 0 to the right
     */
    public double strength(double along, double side) {
        return rule.at(along, Math.max(Math.abs(side) - lampLeft, 0.0));
    }

    /** Returns the way along the light at which the picture starts; it is below 0. */
    public double start() {
        return start;
    }

    /** Returns the way along the light at which the picture ends. */
    public double end() {
        return end;
    }

    /** Returns how far the picture reaches to each side, in blocks. */
    public double halfWidth() {
        return halfWidth;
    }

    /**
     * Returns the strength in the middle of a pixel of the picture. The pixels at the four edges
     * are dark, so that the light goes on as nothing beyond the picture.
     *
     * @param column the pixel across the light, from 0 at the right side of the vehicle
     * @param row the pixel along the light, from 0 at {@link #start}
     */
    public double pixel(int column, int row) {
        Objects.checkIndex(column, PICTURE_WIDTH);
        Objects.checkIndex(row, PICTURE_LENGTH);
        boolean edge =
                column == 0 || column == PICTURE_WIDTH - 1 || row == 0 || row == PICTURE_LENGTH - 1;
        if (edge) {
            return 0.0;
        }
        double along = start + (end - start) * (row + 0.5) / PICTURE_LENGTH;
        double side = halfWidth * (2.0 * (column + 0.5) / PICTURE_WIDTH - 1.0);
        return strength(along, side);
    }
}
