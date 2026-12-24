package net.dumbcode.projectnublar.entity.vehicle.rule;

/**
 * The ground under the wheels of one car, twice: as the car drives on it, and as it is drawn.
 *
 * <p>On a long ramp of 45 degrees the rear wheels are far below the car's place, which is as high
 * as the block under its nose. The car drives and lands as if they had no ground there. The picture
 * and the seats look deeper: else the car would be drawn flat in the ramp, and its driver would
 * swing up at the top. The world is read once for both.
 *
 * <p>One object per vehicle and side. Not thread-safe.
 */
public final class WheelGrounds {
    /** The picture looks this far below the last axle of a car on a slope of 45 degrees. */
    private static final double BELOW_LAST_AXLE = 1.0;

    private final WheelGround driven;
    private final WheelGround drawn;
    private final double drivenReach;
    private final double drawnReach;

    /** The columns that {@link #drawn} has read, without those too deep for the car. */
    private final WheelGround.Columns lessDeep = this::topForTheCar;

    private double lowestForTheCar;

    /**
     * Creates the readers for one kind of car.
     *
     * @param nose the nose, in blocks ahead of the car's place
     * @param tail the tail, in blocks ahead of the car's place; below 0
     * @param wheelForward the wheels as {@link WheelGround} takes them
     * @param wheelLeft the wheels to the left of the car's place; the same order
     * @param drivenReach how far below its place the car finds ground to drive on, in blocks
     */
    public WheelGrounds(
            double nose,
            double tail,
            double[] wheelForward,
            double[] wheelLeft,
            double drivenReach) {
        driven = new WheelGround(nose, tail, wheelForward, wheelLeft);
        drawn = new WheelGround(nose, tail, wheelForward, wheelLeft);
        this.drivenReach = drivenReach;
        double last = wheelForward[wheelForward.length - 1];
        drawnReach = Math.max(drivenReach, nose - last + BELOW_LAST_AXLE);
    }

    /** Returns how far below the car's place {@link #read} needs the columns, in blocks. */
    public double reach() {
        return drawnReach;
    }

    /** Returns the ground that the car drives on. */
    public WheelGround driven() {
        return driven;
    }

    /** Returns the ground on which the car is drawn and its riders sit. */
    public WheelGround drawn() {
        return drawn;
    }

    /**
     * Reads the ground under a car that stands at a place.
     *
     * @param ground the world, down to {@link #reach} below the car's place
     * @param x the place of the car
     * @param y the height on which it stands
     * @param z the place of the car
     * @param yawDegrees the yaw of its body
     */
    public void read(WheelGround.Columns ground, double x, double y, double z, float yawDegrees) {
        if (driven.hasForgotten()) {
            // A car that lands forgets the wheels on which it drove.
            drawn.forget();
        }
        drawn.read(ground, x, y, z, yawDegrees);
        lowestForTheCar = y - drivenReach;
        driven.read(lessDeep, x, y, z, yawDegrees);
    }

    /** Forgets where the wheels were: the next read is that of a car that has just come here. */
    public void forget() {
        driven.forget();
        drawn.forget();
    }

    private double topForTheCar(int x, int z) {
        double top = drawn.columnTop(x, z);
        return top >= lowestForTheCar ? top : Double.NaN;
    }
}
