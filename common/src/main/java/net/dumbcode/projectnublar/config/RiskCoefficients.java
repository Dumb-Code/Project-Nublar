package net.dumbcode.projectnublar.config;

/**
 * The risk numbers of the server file's {@code editing} block: an immutable snapshot that the pure
 * risk rule reads, so a test needs no loaded file. {@link EditingConfig#risk()} makes one from the
 * file, and {@link #DEFAULTS} holds the defaults of the keys. With s = the donor share ÷ 50, the
 * failure chance is {@code failurePerShareSquared} × s² + {@code failurePerEdit} per edit, the
 * abnormal chance the same with its own two numbers, and the trade-off strength {@code
 * tradeOffBase} + {@code tradeOffPerShareSquared} × s² + {@code tradeOffPerEdit} per edit. Each
 * risk number is in percent points.
 *
 * @param failurePerShareSquared the failure chance at full donor share, before edits
 * @param failurePerEdit the failure chance that each edit adds
 * @param abnormalPerShareSquared the abnormal behaviour chance at full donor share, before edits
 * @param abnormalPerEdit the abnormal behaviour chance that each edit adds
 * @param tradeOffBase the trade-off strength with no donor and no edit
 * @param tradeOffPerShareSquared the trade-off strength that full donor share adds
 * @param tradeOffPerEdit the trade-off strength that each edit adds
 * @param stressThreshold the stress threshold change of the "stresses easily" risk behaviour
 * @param lonerGroupMax the largest group of the "loner" risk behaviour
 * @param aggressionPercent the aggression that the "more aggressive" risk behaviour adds, in
 *     percent
 */
public record RiskCoefficients(
        double failurePerShareSquared,
        double failurePerEdit,
        double abnormalPerShareSquared,
        double abnormalPerEdit,
        double tradeOffBase,
        double tradeOffPerShareSquared,
        double tradeOffPerEdit,
        int stressThreshold,
        int lonerGroupMax,
        int aggressionPercent) {

    /** The defaults of the risk keys; {@link EditingConfig} defines each key with them. */
    public static final RiskCoefficients DEFAULTS =
            new RiskCoefficients(25.0, 2.0, 10.0, 1.0, 20.0, 60.0, 5.0, -20, 1, 30);
}
