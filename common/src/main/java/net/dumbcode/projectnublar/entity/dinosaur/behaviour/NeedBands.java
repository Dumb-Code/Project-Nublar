package net.dumbcode.projectnublar.entity.dinosaur.behaviour;

/**
 * How pressing a need of a dinosaur is: hunger, thirst or stamina, by how full its bar is. The
 * bands have no hysteresis. They stand beside the memories for hungry, thirsty and tired, which
 * have their own lines, and do not replace them.
 */
public final class NeedBands {
    private NeedBands() {
        throw new AssertionError("No NeedBands instances");
    }

    /** A band of a need, from the best to the worst. */
    public enum Band {
        /** At or above the wants line. */
        SATISFIED(0),
        /** Below the wants line. */
        WANTS(1),
        /** Below the urgent line. */
        URGENT(2),
        /** The bar is empty. */
        HARMFUL(3);

        private final byte id;

        Band(int id) {
            this.id = (byte) id;
        }

        /** Returns the number that stands for this band in synced data, 0 to 3. */
        public byte id() {
            return this.id;
        }
    }

    /**
     * Returns the band of a need. A share that is equal to a line is in the better band of the two.
     *
     * @param value what is left in the bar
     * @param maximum the full bar. At 0 or less the need is {@link Band#HARMFUL}
     * @param wantsLine the share of the full bar below which the animal wants to fill it
     * @param urgentLine the share below which that is urgent. Above the wants line it counts as
     *     equal to it
     */
    public static Band of(double value, double maximum, double wantsLine, double urgentLine) {
        if (maximum <= 0 || value <= 0) {
            return Band.HARMFUL;
        }

        double share = value / maximum;
        if (share >= wantsLine) {
            return Band.SATISFIED;
        }
        return share < urgentLine ? Band.URGENT : Band.WANTS;
    }
}
