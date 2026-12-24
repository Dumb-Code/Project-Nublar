package net.dumbcode.projectnublar.entity.vehicle.rule;

/**
 * Where a new Jeep body or truck chassis stands: it begins at the clicked place and reaches away
 * from the player who places it, so no part of it stands on him.
 */
public final class BodyPlace {

    /** A vehicle begins at least this far ahead of the player, in blocks, also at his feet. */
    private static final double MIN_AHEAD = 1.0;

    private BodyPlace() {
        throw new AssertionError("No instances");
    }

    /**
     * Writes the place and the yaw of a new vehicle, seen from above. Its near end is the clicked
     * place; a click nearer than 1 block ahead counts as one that is 1 block ahead.
     *
     * @param clickX the clicked place
     * @param clickZ the clicked place
     * @param playerX the place of the player
     * @param playerZ the place of the player
     * @param playerYaw the yaw of the player, as the game counts it: 0 is south, 90 is west
     * @param nearEnd how far the end that is near the player lies from the vehicle's place, in
     *     blocks; more than 0
     * @param looksAway whether the vehicle looks the way that the player looks, with its tail near
     *     him; else it looks at him, with its nose near him
     * @param xzYawOut takes the x, the z and the yaw of the vehicle, at the indices 0 to 2. The yaw
     *     is that of the player as it is, or the opposite one, wrapped to -180 up to 180
     */
    public static void of(
            double clickX,
            double clickZ,
            double playerX,
            double playerZ,
            float playerYaw,
            double nearEnd,
            boolean looksAway,
            double[] xzYawOut) {
        double yaw = Math.toRadians(playerYaw);
        double aheadX = -Math.sin(yaw);
        double aheadZ = Math.cos(yaw);

        double along = (clickX - playerX) * aheadX + (clickZ - playerZ) * aheadZ;
        double clickToPlace = Math.max(along, MIN_AHEAD) - along + nearEnd;
        xzYawOut[0] = clickX + clickToPlace * aheadX;
        xzYawOut[1] = clickZ + clickToPlace * aheadZ;
        xzYawOut[2] = looksAway ? playerYaw : opposite(playerYaw);
    }

    /** Returns the yaw that looks back, from -180 up to 180, as the game wraps an angle. */
    private static double opposite(double yawDegrees) {
        double turns = Math.floor((yawDegrees + 360.0) / 360.0);
        return yawDegrees + 180.0 - 360.0 * turns;
    }
}
