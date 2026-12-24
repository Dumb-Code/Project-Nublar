package net.dumbcode.projectnublar.entity.vehicle.rule;

/**
 * Carries a point on a vehicle along with it: a player who stands on the truck's deck keeps his
 * place there while the truck drives and turns under him. The numbers are flat, in blocks to the
 * east (x) and to the south (z).
 */
public final class DeckCarry {
    /** No jump on foot is faster than this, in blocks per tick, not even a sprinting one. */
    private static final double FASTER_THAN_A_JUMP = 0.45;

    /** From this share of the vehicle's own way on, somebody counts as flying along with it. */
    private static final double SAME_WAY_SHARE = 0.8;

    private DeckCarry() {
        throw new AssertionError("No instances");
    }

    /**
     * Where a vehicle is and which way it looks.
     *
     * @param x the vehicle's place
     * @param z the vehicle's place
     * @param yawDegrees its yaw, as the game has it: 0 is the south, 90 the west
     */
    public record Pose(double x, double z, double yawDegrees) {}

    /**
     * A flat way.
     *
     * @param x blocks to the east
     * @param z blocks to the south
     */
    public record Step(double x, double z) {}

    /**
     * Returns the way that a point goes when the vehicle under it moves and turns.
     *
     * @param before the vehicle before the move
     * @param after the vehicle after it
     * @param x the point before the move
     * @param z the point before the move
     */
    public static Step of(Pose before, Pose after, double x, double z) {
        double turn = Math.toRadians(after.yawDegrees() - before.yawDegrees());
        double sin = Math.sin(turn);
        double cos = Math.cos(turn);
        double east = x - before.x();
        double south = z - before.z();
        return new Step(
                after.x() + east * cos - south * sin - x, after.z() + east * sin + south * cos - z);
    }

    /**
     * Returns whether somebody in the air above a vehicle has its motion already, as one whom the
     * vehicle has thrown off. Carrying him too would move him twice as fast as the vehicle.
     *
     * @param ownX his own motion in one tick
     * @param ownZ his own motion in one tick
     * @param step the way of the vehicle under him in that tick
     */
    public static boolean fliesAlong(double ownX, double ownZ, Step step) {
        double ownSquared = ownX * ownX + ownZ * ownZ;
        double stepSquared = step.x() * step.x() + step.z() * step.z();
        double sameWay = ownX * step.x() + ownZ * step.z();
        return ownSquared > FASTER_THAN_A_JUMP * FASTER_THAN_A_JUMP
                && sameWay >= SAME_WAY_SHARE * stepSquared;
    }
}
