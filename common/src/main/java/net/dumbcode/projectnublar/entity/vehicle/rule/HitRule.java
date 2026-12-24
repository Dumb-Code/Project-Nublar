package net.dumbcode.projectnublar.entity.vehicle.rule;

/**
 * What a moving vehicle does to a creature that it meets: how much the hit hurts and how much of
 * the vehicle's own step the creature takes.
 */
public final class HitRule {
    /** How fast a slow vehicle moves a creature out of its lane, in blocks per tick. */
    public static final double SIDE_PUSH = 0.1;

    /**
     * The server takes the speed from two places in the world. Far from the middle of the world
     * their difference is a hair too small, by less than this, in blocks per second.
     */
    private static final double ROUNDING = 1.0E-6;

    private HitRule() {
        throw new AssertionError("No instances");
    }

    /**
     * Returns whether a vehicle is fast enough to hurt. A slower one only pushes aside.
     *
     * @param speed the speed in blocks per second; forward and reverse count the same
     * @param topSpeed the top speed of the vehicle, in blocks per second
     * @param hits the values of the vehicle
     */
    public static boolean hurts(double speed, double topSpeed, VehicleHandling.Hits hits) {
        return Math.abs(speed) >= hits.hurtSpeed() * topSpeed - ROUNDING;
    }

    /**
     * Returns the damage of a hit. It rises in a straight line from the speed at which a hit starts
     * to hurt up to the top speed, and no boost gives more.
     *
     * @param speed the speed in blocks per second; forward and reverse count the same
     * @param topSpeed the top speed of the vehicle, in blocks per second
     * @param hits the values of the vehicle
     * @return the damage in half hearts; 0 for a slower vehicle
     */
    public static double damage(double speed, double topSpeed, VehicleHandling.Hits hits) {
        if (!hurts(speed, topSpeed, hits)) {
            return 0.0;
        }
        double above = Math.abs(speed) / topSpeed - hits.hurtSpeed();
        double room = 1.0 - hits.hurtSpeed();
        double share = room > 0.0 ? Math.clamp(above / room, 0.0, 1.0) : 1.0;
        return hits.hurtDamageMin() + share * (hits.hurtDamageMax() - hits.hurtDamageMin());
    }

    /**
     * Returns the share of the vehicle's step that a creature takes. A creature that stands like a
     * wall takes none.
     *
     * @param resistance the knockback resistance of the creature
     * @param fullResistance the resistance from which a creature stands like a wall
     */
    public static double shove(double resistance, double fullResistance) {
        return resistance >= fullResistance ? 0.0 : 1.0 - resistance;
    }
}
