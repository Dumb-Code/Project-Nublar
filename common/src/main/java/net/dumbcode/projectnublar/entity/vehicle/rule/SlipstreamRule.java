package net.dumbcode.projectnublar.entity.vehicle.rule;

/** Whether a car is close enough behind another one to feel its slipstream. */
public final class SlipstreamRule {

    /** A car that rolls forward no faster than this feels nothing, in blocks per second. */
    private static final double MIN_SPEED = 1.0;

    private SlipstreamRule() {
        throw new AssertionError("No instances");
    }

    /**
     * Returns whether the tail of a leader is near enough in front of a car.
     *
     * @param gapAlong the way from the nose of the car to the tail of the leader along the car's
     *     heading, in blocks; below 0 when the tail is behind the nose
     * @param gapSide the way of the tail to either side of that line, in blocks
     * @param ownSpeed the speed of the car, in blocks per second
     * @param handling the handling values of the car
     */
    public static boolean follows(
            double gapAlong, double gapSide, double ownSpeed, VehicleHandling handling) {
        VehicleHandling.Slipstream slipstream = handling.slipstream();
        return ownSpeed > MIN_SPEED
                && gapAlong >= 0.0
                && gapAlong <= slipstream.slipstreamRange()
                && Math.abs(gapSide) < slipstream.slipstreamHalfWidth();
    }
}
