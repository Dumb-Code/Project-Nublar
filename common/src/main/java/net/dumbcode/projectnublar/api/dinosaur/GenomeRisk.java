package net.dumbcode.projectnublar.api.dinosaur;

import java.util.Map;
import java.util.Objects;
import java.util.function.Predicate;
import net.dumbcode.projectnublar.api.gene.DonorEffects;
import net.dumbcode.projectnublar.config.RiskCoefficients;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EntityType;

/**
 * The risk of an edited genome, from the total share of its donors and its edit count (D225, D570).
 * Chicken and parrot DNA counts with half its share (D868, {@link #riskSharePercent}). With s = the
 * share that counts ÷ 50 %:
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
     * @param donorSharePercent the share that counts of all donors together, in percent, 0 or more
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
     * Returns the risk of a genome: the share of its donors that counts ({@link #riskSharePercent},
     * with {@link DonorEffects#LOW_RISK_DONORS}) and its edit count ({@link DinoData#editCount()}).
     * Needs the loaded tags: before they bind, every donor counts in full.
     *
     * @param genome the genome
     * @param coefficients the risk numbers
     * @return the failure chance, the abnormal behaviour chance and the trade-off strength
     * @throws IllegalArgumentException if the share that counts is below 0 or not finite
     * @throws NullPointerException if an argument is null
     */
    public static Risk evaluate(DinoData genome, RiskCoefficients coefficients) {
        return evaluate(genome, coefficients, GenomeRisk::isLowRiskDonor);
    }

    /**
     * {@link #evaluate(DinoData, RiskCoefficients)} with the test of a low-risk donor given: a unit
     * test has no bound entity tags.
     */
    static Risk evaluate(
            DinoData genome, RiskCoefficients coefficients, Predicate<EntityType<?>> lowRisk) {
        Objects.requireNonNull(genome, "genome");
        Objects.requireNonNull(coefficients, "coefficients");
        double share = riskSharePercent(genome, lowRisk, coefficients.lowRiskShareFactor());
        return evaluate(share, genome.editCount(), coefficients);
    }

    /**
     * Returns the share of a genome's donors that counts in the risk: each donor's share, and a
     * low-risk donor's share times a factor. A genome of the legacy Edit page holds its base
     * species among the donors (decision 8); that entry is no donor, as in {@link
     * DinoData#donorSharePercent()}. A donor gives its genes by its full share, not by this one.
     *
     * @param genome the genome
     * @param lowRisk whether a donor animal is a low-risk one
     * @param lowRiskFactor the part of its share that a low-risk donor counts, 0 to 1
     * @return the share in percent; not checked, so a broken save can give one below 0
     * @throws NullPointerException if {@code genome} or {@code lowRisk} is null
     */
    public static double riskSharePercent(
            DinoData genome, Predicate<EntityType<?>> lowRisk, double lowRiskFactor) {
        Objects.requireNonNull(genome, "genome");
        Objects.requireNonNull(lowRisk, "lowRisk");
        double share = 0;
        for (Map.Entry<DinoData.EntityInfo, Double> entry :
                genome.getEntityPercentages().entrySet()) {
            EntityType<?> donor = entry.getKey().type();
            if (donor == genome.getBaseDino()) {
                continue;
            }
            boolean countsLess = donor != null && lowRisk.test(donor);
            share += entry.getValue() * (countsLess ? lowRiskFactor : 1);
        }
        return share;
    }

    /** Whether an animal is in {@link DonorEffects#LOW_RISK_DONORS}; needs the bound tags. */
    private static boolean isLowRiskDonor(EntityType<?> type) {
        return BuiltInRegistries.ENTITY_TYPE.wrapAsHolder(type).is(DonorEffects.LOW_RISK_DONORS);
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
