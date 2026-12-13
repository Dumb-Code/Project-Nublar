package net.dumbcode.projectnublar.syringe.rule;

import net.dumbcode.projectnublar.api.util.NublarMath;

/** The DNA fraction obtained from a syringe draw. */
public final class DrawYield {

    private DrawYield() {
        throw new AssertionError("No instances");
    }

    /**
     * Rounds a draw to the nearest whole percent, rounding ties up.
     *
     * @param roll a random fraction from zero (inclusive) to one (exclusive)
     * @return the rounded fraction, from zero to one inclusive
     */
    public static double fraction(double roll) {
        return NublarMath.round(roll, 2);
    }
}
