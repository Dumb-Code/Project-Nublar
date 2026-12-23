package net.dumbcode.projectnublar.client.incubator;

import net.dumbcode.projectnublar.gui.motion.MotionSettings;

/**
 * Fills the bed of the screen by one unit of plant matter per tick, the pace at which the original
 * mod's Incubator took its plants. A lower gauge, the first gauge after the screen opens and
 * reduced motion show at once.
 */
final class BedFill {
    static final double UNITS_PER_SECOND = 20;

    private static final int NO_READING = -1;

    private int shownUnits = NO_READING;
    private double shownSince;

    /**
     * Returns the units that the bed shows now. Call it once per frame.
     *
     * @param gauge the present plant matter
     * @param nowSeconds the frame time in seconds
     */
    int shown(int gauge, double nowSeconds) {
        if (shownUnits == NO_READING || gauge <= shownUnits || MotionSettings.reducedMotion()) {
            shownUnits = gauge;
            shownSince = nowSeconds;
            return gauge;
        }
        int more = (int) ((nowSeconds - shownSince) * UNITS_PER_SECOND);
        shownUnits = Math.min(gauge, shownUnits + more);
        shownSince += more / UNITS_PER_SECOND;
        return shownUnits;
    }
}
