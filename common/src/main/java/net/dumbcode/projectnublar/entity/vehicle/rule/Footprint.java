package net.dumbcode.projectnublar.entity.vehicle.rule;

/**
 * The boxes with which a car meets walls and other cars. The game knows only boxes that do not
 * turn, so a turned car is covered by a grid of small ones: boxes of 1 block whose middles turn
 * with the car. They overlap at every yaw, so nothing passes between them.
 */
public final class Footprint {

    /** The width and length of one box, in blocks. */
    public static final double BOX_SIZE = 1.0;

    /** The middles are at most this far apart, so that the boxes leave no hole at 45 degrees. */
    private static final double MAX_GAP = 0.7;

    /** Rounding this small does not add a row. */
    private static final double ROUNDING = 1.0E-9;

    private Footprint() {
        throw new AssertionError("No instances");
    }

    /**
     * Returns how many boxes stand side by side along one edge of a car. The number of all boxes is
     * this number for the length times this number for the width.
     *
     * @param edge the length or the width of the car, in blocks; more than 1
     */
    public static int boxesAlong(double edge) {
        return (int) Math.ceil((edge - BOX_SIZE) / MAX_GAP - ROUNDING) + 1;
    }

    /**
     * Writes the middle of each box for one yaw, in blocks east and south of the vehicle's place.
     * The boxes come row by row from the nose to the tail, and in a row from left to right.
     *
     * @param length the length of the car, in blocks; more than 1
     * @param width the width of the car without its mirrors, in blocks; more than 1
     * @param noseForward the nose, in blocks ahead of the vehicle's place
     * @param yawDegrees the yaw of the car, as the game counts it: 0 is south, 90 is west
     * @param xOut takes the x of each middle; as long as the number of boxes or longer
     * @param zOut takes the z of each middle; the same
     * @return the number of boxes
     */
    public static int boxes(
            double length,
            double width,
            double noseForward,
            double yawDegrees,
            double[] xOut,
            double[] zOut) {
        int rows = boxesAlong(length);
        int columns = boxesAlong(width);
        double sin = Math.sin(Math.toRadians(yawDegrees));
        double cos = Math.cos(Math.toRadians(yawDegrees));

        int count = 0;
        for (int row = 0; row < rows; row++) {
            double forward = noseForward - length / 2.0 - middle(row, rows, length);
            for (int column = 0; column < columns; column++) {
                double left = -middle(column, columns, width);
                xOut[count] = left * cos - forward * sin;
                zOut[count] = left * sin + forward * cos;
                count++;
            }
        }
        return count;
    }

    /** Returns the middle of one box on an edge, measured from the middle of that edge. */
    private static double middle(int index, int count, double edge) {
        double span = edge - BOX_SIZE;
        return span * index / (count - 1) - span / 2.0;
    }
}
