package net.dumbcode.projectnublar.entity.dinosaur.ai.util;

import net.minecraft.util.Mth;

/**
 * Which rises the path search of a dinosaur may plan (row B23a): only those that the body can step.
 *
 * <p>Vanilla tries the whole blocks of the step height, so it never finds a bank of 2.5 blocks for
 * a step of 2.5. It also accepts a rise of 1.125 for each body, which a step of 1.0 cannot take.
 */
public final class StepRule {

    /** Rounding of a floor height: two heights this close are equal. In blocks. */
    private static final double TOLERANCE = 0.001;

    private StepRule() {
        throw new AssertionError("No StepRule instances");
    }

    /**
     * Returns how many cells above its own the search tries for a neighbour.
     *
     * @param step the step height of the body, in blocks
     * @return the step height rounded up, at least 1
     */
    public static int riseCells(double step) {
        return Mth.ceil(Math.max(1, step));
    }

    /**
     * Returns whether a body can step up a rise.
     *
     * @param rise the height of the new floor above the old one, in blocks; a drop is negative
     * @param step the step height of the body, in blocks
     */
    public static boolean allowed(double rise, double step) {
        return rise <= step + TOLERANCE;
    }
}
