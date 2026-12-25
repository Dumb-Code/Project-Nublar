package net.dumbcode.projectnublar.entity.vehicle.rule;

/**
 * Tells whether a part of a vehicle's body met a creature on its way, seen from above. The part is
 * a square that is turned with the vehicle, as its model is; the box of a creature never turns. So
 * a creature is as near to the vehicle as it looks, at any yaw.
 *
 * <p>Two such shapes meet when they overlap along the sides of both. A part goes straight from its
 * old place to its new one, and each direction gives the share of that way on which the two
 * overlap: 0 is the new place and 1 the old one.
 *
 * <p>One object is reused: {@link #start}, then {@link #part} for each part, then {@link #meets}
 * for each creature. Not safe for more than one thread.
 */
public final class HitSweep {
    private double sin;
    private double cos;
    private double around;
    private double ahead;

    private double half;
    private double backX;
    private double backZ;

    /** The share of the way on which the two overlap in every direction so far. */
    private double first;

    private double last;

    /**
     * Starts a move.
     *
     * @param yawDegrees the yaw of the vehicle, as the game counts it: 0 is south, 90 is west
     * @param around how far beside a part a creature still meets it, in blocks
     * @param ahead how far ahead of a part, along its way, a creature still meets it, in blocks
     */
    public void start(float yawDegrees, double around, double ahead) {
        double yaw = Math.toRadians(yawDegrees);
        sin = Math.sin(yaw);
        cos = Math.cos(yaw);
        this.around = around;
        this.ahead = ahead;
    }

    /**
     * Takes the next part of the body.
     *
     * @param size the side of the square, in blocks
     * @param backX the way from its place now to where it came from, to the east
     * @param backZ the same to the south
     */
    public void part(double size, double backX, double backZ) {
        half = size / 2.0;
        this.backX = backX;
        this.backZ = backZ;
    }

    /**
     * Returns whether the part met a creature.
     *
     * @param toX the way from the middle of the part, where it is now, to the middle of the
     *     creature, to the east in blocks
     * @param toZ the same to the south
     * @param width the width of the box of the creature
     */
    public boolean meets(double toX, double toZ, double width) {
        double way = Math.sqrt(backX * backX + backZ * backZ);
        first = way > 0.0 ? -ahead / way : 0.0;
        last = 1.0;
        double halfBox = width / 2.0;
        // The corners of a turned square stand out along the sides of the other one.
        double turned = Math.abs(sin) + Math.abs(cos);
        double alongSides = half + halfBox * turned + around;
        double alongAxes = halfBox + half * turned + around;
        overlap(toX * cos + toZ * sin, backX * cos + backZ * sin, alongSides);
        overlap(toZ * cos - toX * sin, backZ * cos - backX * sin, alongSides);
        overlap(toX, backX, alongAxes);
        overlap(toZ, backZ, alongAxes);
        return first < last;
    }

    /**
     * Keeps only the share of the way on which the two overlap along one direction.
     *
     * @param to the way to the creature along it, when the part is at its new place
     * @param back the way back to the old place along it
     * @param reach how far apart their middles are when they just touch
     */
    private void overlap(double to, double back, double reach) {
        if (back == 0.0) {
            if (Math.abs(to) >= reach) {
                last = Double.NEGATIVE_INFINITY;
            }
            return;
        }
        double one = (to - reach) / back;
        double other = (to + reach) / back;
        first = Math.max(first, Math.min(one, other));
        last = Math.min(last, Math.max(one, other));
    }
}
