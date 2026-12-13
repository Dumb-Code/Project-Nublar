package net.dumbcode.projectnublar.api.dinosaur;

import java.util.Objects;
import net.dumbcode.projectnublar.config.RiskCoefficients;

/**
 * The risk of an edited genome, from the total share of its donors and its edit count (D225, D570).
 * With s = the donor share ÷ 50 %:
 *
 * <ul>
 *   <li>incubation failure = 25 % × s² + 2 % per edit;
 *   <li>abnormal behaviour = 10 % × s² + 1 % per edit;
 *   <li>trade-off strength = 20 % + 60 % × s² + 5 % per edit.
 * </ul>
 *
 * <p>Each value stops at 100 %. The numbers are the defaults of {@link RiskCoefficients}, tuned in
 * playtest; every number but the 50 % of s comes from the argument. The Edit tab and the hatch use
 * the same method, so the risk that the screen shows is the risk that the egg rolls. Pure and
 * thread-safe.
 */
public final class GenomeRisk {
    /** The donor share, in percent, at which s is 1: the "÷ 50 %" of the risk formula. */
    private static final double SHARE_AT_S_ONE = 50.0;

    private static final double PERCENT = 100.0;

    private GenomeRisk() {
        throw new AssertionError("No GenomeRisk instances");
    }

    /**
     * Returns the risk of a genome with the given donor share and edit count.
     *
     * @param donorSharePercent the share of all donors together, in percent, 0 or more
     * @param edits the edits of the genome, 0 or more
     * @param coefficients the risk numbers
     * @return the failure chance, the abnormal behaviour chance and the trade-off strength
     * @throws IllegalArgumentException if the share is below 0 or not finite, or the edit count is
     *     below 0
     * @throws NullPointerException if {@code coefficients} is null
     */
    public static Risk evaluate(
            double donorSharePercent, int edits, RiskCoefficients coefficients) {
        Objects.requireNonNull(coefficients, "coefficients");
        if (!(donorSharePercent >= 0.0) || Double.isInfinite(donorSharePercent)) {
            throw new IllegalArgumentException(
                    "donor share " + donorSharePercent + " is not a finite percent of 0 or more");
        }
        if (edits < 0) {
            throw new IllegalArgumentException("edit count " + edits + " is below 0");
        }

        double s = donorSharePercent / SHARE_AT_S_ONE;
        double shareSquared = s * s;
        return new Risk(
                fraction(
                        0.0,
                        coefficients.failurePerShareSquared(),
                        coefficients.failurePerEdit(),
                        shareSquared,
                        edits),
                fraction(
                        0.0,
                        coefficients.abnormalPerShareSquared(),
                        coefficients.abnormalPerEdit(),
                        shareSquared,
                        edits),
                fraction(
                        coefficients.tradeOffBase(),
                        coefficients.tradeOffPerShareSquared(),
                        coefficients.tradeOffPerEdit(),
                        shareSquared,
                        edits));
    }

    /**
     * Returns the risk of a genome: its donor share ({@link DinoData#donorSharePercent()}) and its
     * edit count ({@link DinoData#editCount()}).
     *
     * @param genome the genome
     * @param coefficients the risk numbers
     * @return the failure chance, the abnormal behaviour chance and the trade-off strength
     * @throws IllegalArgumentException if the genome's donor share is below 0 or not finite
     * @throws NullPointerException if an argument is null
     */
    public static Risk evaluate(DinoData genome, RiskCoefficients coefficients) {
        Objects.requireNonNull(genome, "genome");
        return evaluate(genome.donorSharePercent(), genome.editCount(), coefficients);
    }

    /** Returns base + perShareSquared × s² + perEdit × edits, from percent points to 0 to 1. */
    private static double fraction(
            double basePoints,
            double perShareSquaredPoints,
            double perEditPoints,
            double shareSquared,
            int edits) {
        double points = basePoints + perShareSquaredPoints * shareSquared + perEditPoints * edits;
        return Math.clamp(points / PERCENT, 0.0, 1.0);
    }
}
