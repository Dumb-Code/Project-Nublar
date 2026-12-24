package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

/**
 * How far an animal turns in one tick at its speed (D1100, D1111). A running animal swings wide, so
 * a player can step aside; at its walk and slower it turns at its top rate. Pure.
 *
 * <p>A body that moves {@code v} blocks and turns {@code w} radians per tick walks a circle with
 * the radius {@code v / w}. The species file gives the radius at the run.
 */
public final class TurnCircle {
    private TurnCircle() {
        throw new AssertionError("No TurnCircle instances");
    }

    /**
     * Returns the most that an animal turns in one tick. Up to the walk it is the top rate. From
     * the run on it is the rate that keeps the circle of the species. Between the two it changes in
     * a straight line. It is never above the top rate.
     *
     * @param groundSpeed how fast the animal moves now, in blocks per tick
     * @param walkSpeed its walk, in blocks per tick
     * @param runSpeed its run, in blocks per tick
     * @param radiusBlocks the radius of its smallest circle at the run; 0 for no limit
     * @param topRateDegrees its top turn rate, in degrees per tick
     */
    public static double allowedTurnDegrees(
            double groundSpeed,
            double walkSpeed,
            double runSpeed,
            double radiusBlocks,
            double topRateDegrees) {
        if (radiusBlocks <= 0 || groundSpeed <= walkSpeed) {
            return topRateDegrees;
        }
        if (groundSpeed >= runSpeed) {
            return onCircle(groundSpeed, radiusBlocks, topRateDegrees);
        }
        double atRun = onCircle(runSpeed, radiusBlocks, topRateDegrees);
        double share = (groundSpeed - walkSpeed) / (runSpeed - walkSpeed);
        return topRateDegrees + share * (atRun - topRateDegrees);
    }

    private static double onCircle(double groundSpeed, double radiusBlocks, double topRateDegrees) {
        return Math.min(topRateDegrees, Math.toDegrees(groundSpeed / radiusBlocks));
    }

    /**
     * Returns the radius of the circle that a body walks when it turns at a steady rate.
     *
     * @param groundSpeed its speed, in blocks per tick
     * @param allowedTurnDegrees its turn rate, in degrees per tick, above 0
     */
    static double radiusBlocks(double groundSpeed, double allowedTurnDegrees) {
        return groundSpeed / Math.toRadians(allowedTurnDegrees);
    }
}
