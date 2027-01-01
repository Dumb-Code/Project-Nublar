package net.dumbcode.projectnublar.entity.dinosaur.behaviour;

/**
 * How stressed a dinosaur is. A band rises at its edge and falls only some way below that edge, so
 * that a stress which hovers at an edge does not change the band again and again. Until F2.5
 * nothing calls it.
 */
public final class StressBands {
    private StressBands() {
        throw new AssertionError("No StressBands instances");
    }

    /** A band of stress, from the best to the worst. */
    public enum Band {
        /** Below the uneasy edge. */
        CALM(0),
        /** From the uneasy edge, which is some way below the threshold. */
        UNEASY(1),
        /** From the threshold. */
        STRESSED(2);

        private final byte id;

        Band(int id) {
            this.id = (byte) id;
        }

        /** Returns the number that stands for this band in synced data, 0 to 2. */
        public byte id() {
            return this.id;
        }
    }

    /**
     * Returns the band that follows the band of now. The stress, the threshold, the margin and the
     * hysteresis have one unit.
     *
     * @param now the band of now
     * @param stress the stress of now
     * @param threshold the stress from which the animal is {@link Band#STRESSED}
     * @param uneasyMargin how far below the threshold {@link Band#UNEASY} starts, 0 or more
     * @param hysteresis how far below the edge of a band the stress must fall to leave it, 0 or
     *     more
     */
    public static Band next(
            Band now, double stress, double threshold, double uneasyMargin, double hysteresis) {
        if (isIn(now == Band.STRESSED, stress, threshold, hysteresis)) {
            return Band.STRESSED;
        }
        boolean wasUneasy = now != Band.CALM;
        return isIn(wasUneasy, stress, threshold - uneasyMargin, hysteresis)
                ? Band.UNEASY
                : Band.CALM;
    }

    private static boolean isIn(boolean wasIn, double stress, double edge, double hysteresis) {
        return stress >= edge || (wasIn && stress > edge - hysteresis);
    }
}
