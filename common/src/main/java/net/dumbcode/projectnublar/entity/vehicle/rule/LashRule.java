package net.dumbcode.projectnublar.entity.vehicle.rule;

/**
 * When a vehicle that stands on the deck of another one is lashed to it, and where it is while the
 * other one drives. The one below is the carrier, the one on top is the load. Lengths are blocks
 * and angles are degrees, as the game counts them: a yaw of 0 looks to the south, one of 90 to the
 * west.
 */
public final class LashRule {
    /** A vehicle that has stood still on a deck for so many ticks is lashed (guess). */
    public static final int REST_TICKS = 20;

    /**
     * After somebody has freed a vehicle it is lashed again only when it has stood for so long, or
     * when it has moved. His first move can need more than a second on a slow connection (guess).
     */
    public static final int REST_TICKS_AFTER_RELEASE = 100;

    /**
     * After a load a vehicle waits for its carrier for so many ticks in which the carrier could be
     * there. Then it is set down.
     */
    public static final int WAIT_TICKS = 100;

    /** A vehicle stands on a deck when its place is this near to the top of it, in blocks. */
    private static final double ON_TOP_WITHIN = 0.1;

    private LashRule() {
        throw new AssertionError("No instances");
    }

    /**
     * The flat top of a carrier, in the frame of the carrier.
     *
     * @param front the front end, in blocks ahead of the carrier's place
     * @param rear the rear end, in blocks ahead of it; mostly below 0
     * @param halfWidth how far it goes to each side
     * @param top its height above the carrier's place
     */
    public record Deck(double front, double rear, double halfWidth, double top) {
        private boolean holds(double forward, double left) {
            return forward <= front && forward >= rear && Math.abs(left) <= halfWidth;
        }
    }

    /**
     * Where a load stands, in the frame of its carrier. The numbers are floats, because they travel
     * to every client and into the save file: so each side works out the same place in the level.
     *
     * @param forward blocks ahead of the carrier's place
     * @param left blocks to the left of it
     * @param up blocks above it
     * @param yaw the yaw of the load against that of the carrier, in degrees
     */
    public record Place(float forward, float left, float up, float yaw) {
        /** The place of the carrier itself. */
        public static final Place NONE = new Place(0.0F, 0.0F, 0.0F, 0.0F);

        /**
         * Returns the place of a load now.
         *
         * @param carrier the flat place of the carrier
         * @param carrierY its height
         * @param load the flat place of the load
         * @param loadY its height
         */
        public static Place of(
                DeckCarry.Pose carrier, double carrierY, DeckCarry.Pose load, double loadY) {
            double east = load.x() - carrier.x();
            double south = load.z() - carrier.z();
            double sin = Math.sin(Math.toRadians(carrier.yawDegrees()));
            double cos = Math.cos(Math.toRadians(carrier.yawDegrees()));
            return new Place(
                    (float) (south * cos - east * sin),
                    (float) (east * cos + south * sin),
                    (float) (loadY - carrierY),
                    (float) Math.IEEEremainder(load.yawDegrees() - carrier.yawDegrees(), 360.0));
        }

        /**
         * Returns where the load is in the level, to the east.
         *
         * @param carrierX the place of the carrier
         * @param carrierYaw the yaw of the carrier
         */
        public double x(double carrierX, double carrierYaw) {
            double yawOfCarrier = Math.toRadians(carrierYaw);
            return carrierX + left * Math.cos(yawOfCarrier) - forward * Math.sin(yawOfCarrier);
        }

        /** Returns where the load is in the level, to the south; as {@link #x}. */
        public double z(double carrierZ, double carrierYaw) {
            double yawOfCarrier = Math.toRadians(carrierYaw);
            return carrierZ + left * Math.sin(yawOfCarrier) + forward * Math.cos(yawOfCarrier);
        }

        /** Returns whether each of the four is a number: a damaged save can hold another one. */
        public boolean isFinite() {
            return Float.isFinite(forward)
                    && Float.isFinite(left)
                    && Float.isFinite(up)
                    && Float.isFinite(yaw);
        }
    }

    /**
     * Returns whether a vehicle stands on a deck with all its wheels, so that it can be lashed.
     *
     * @param place where it stands
     * @param wheelForward its wheels, in blocks ahead of its own place, in any order
     * @param wheelLeft its wheels, in blocks to the left of it; same order
     * @param deck the deck of the other vehicle
     */
    public static boolean isOnDeck(
            Place place, double[] wheelForward, double[] wheelLeft, Deck deck) {
        if (Math.abs(place.up() - deck.top()) > ON_TOP_WITHIN) {
            return false;
        }
        double sin = Math.sin(Math.toRadians(place.yaw()));
        double cos = Math.cos(Math.toRadians(place.yaw()));
        for (int wheel = 0; wheel < wheelForward.length; wheel++) {
            double forward = wheelForward[wheel] * cos + wheelLeft[wheel] * sin;
            double left = wheelLeft[wheel] * cos - wheelForward[wheel] * sin;
            if (!deck.holds(place.forward() + forward, place.left() + left)) {
                return false;
            }
        }
        return true;
    }
}
