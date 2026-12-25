package net.dumbcode.projectnublar.entity.vehicle.rule;

/** Where a wheel goes on: the free wheel place that is nearest to the click. */
public final class WheelPick {

    /** The answer when every wheel is on. */
    public static final int NONE = -1;

    /** The part bit of the first wheel; bit 0 is the body, and the other wheels follow. */
    private static final int FIRST_WHEEL_BIT = 1;

    private WheelPick() {
        throw new AssertionError("No instances");
    }

    /**
     * Returns the free wheel place that is nearest to a click, seen from above.
     *
     * @param hitForward the clicked place, in blocks ahead of the vehicle's place
     * @param hitLeft the clicked place, in blocks to the left of it
     * @param wheelForward the wheel places along the vehicle, in the order of the part bits
     * @param wheelLeft the wheel places across the vehicle, in the same order
     * @param parts the parts that are on, one bit per part
     * @return the index of the wheel in the two arrays, not its part bit; {@link #NONE} when every
     *     wheel is on
     */
    public static int nearestFree(
            double hitForward,
            double hitLeft,
            double[] wheelForward,
            double[] wheelLeft,
            int parts) {
        int nearest = NONE;
        double nearestSquare = Double.POSITIVE_INFINITY;
        for (int wheel = 0; wheel < wheelForward.length; wheel++) {
            if ((parts & (1 << (FIRST_WHEEL_BIT + wheel))) != 0) {
                continue;
            }
            double forward = wheelForward[wheel] - hitForward;
            double left = wheelLeft[wheel] - hitLeft;
            double square = forward * forward + left * left;
            if (square < nearestSquare) {
                nearestSquare = square;
                nearest = wheel;
            }
        }
        return nearest;
    }
}
