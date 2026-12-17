package net.dumbcode.projectnublar.api.dinosaur;

import java.util.List;
import java.util.Objects;
import java.util.function.ToDoubleFunction;
import net.dumbcode.projectnublar.api.gene.Genes;
import net.dumbcode.projectnublar.config.RiskCoefficients;

/**
 * The stat trade-offs of an edited genome, for six gains: a gain in one gene costs another. Speed
 * up lowers energy, the stamina maximum (D869); strength up raises hunger (stomach capacity); size
 * up lowers speed and raises hunger; defense up lowers speed; health up lowers health regeneration;
 * intelligence up lowers fertility, and stress tolerance by less (D867). The gene pairs are data in
 * code, as gene definitions are in Beta (D30). How strong a cost is comes from the trade-off
 * strength of {@link GenomeRisk} and the {@link Weight} of its row, both from config values.
 * Immutable.
 */
public final class TradeOffPairs {
    /**
     * The trade-offs, one row per gain and cost: the size gain and the intelligence gain have two
     * rows each. Immutable.
     */
    public static final List<TradeOff> ALL =
            List.of(
                    pair("speed", "energy", Direction.LOWERS),
                    pair("strength", "stomach_capacity", Direction.RAISES),
                    pair("size", "speed", Direction.LOWERS),
                    pair("size", "stomach_capacity", Direction.RAISES),
                    pair("defense", "speed", Direction.LOWERS),
                    pair("health", "health_regen", Direction.LOWERS),
                    pair("intelligence", "fertility", Direction.LOWERS),
                    new TradeOff(
                            registered("intelligence"),
                            registered("stress_tolerance"),
                            Direction.LOWERS,
                            Weight.INTELLIGENCE_STRESS));

    private TradeOffPairs() {
        throw new AssertionError("No TradeOffPairs instances");
    }

    /** A trade-off at the full trade-off strength. */
    private static TradeOff pair(String gain, String cost, Direction direction) {
        return new TradeOff(registered(gain), registered(cost), direction, Weight.FULL);
    }

    private static Genes.Gene registered(String name) {
        return Objects.requireNonNull(Genes.byName(name), () -> "no gene " + name);
    }

    /** Which way a gain moves its paired gene. */
    public enum Direction {
        /** The paired gene goes down by the cost. */
        LOWERS(-1),
        /** The paired gene goes up by the cost. */
        RAISES(1);

        private final int sign;

        Direction(int sign) {
            this.sign = sign;
        }

        /** Returns -1 for {@link #LOWERS} and 1 for {@link #RAISES}. */
        public int sign() {
            return this.sign;
        }
    }

    /** How much of the trade-off strength a trade-off costs. */
    public enum Weight {
        /** All of it. */
        FULL(coefficients -> 1.0),
        /** {@link RiskCoefficients#intelligenceStressWeight()} of it, a config value. */
        INTELLIGENCE_STRESS(RiskCoefficients::intelligenceStressWeight);

        private final ToDoubleFunction<RiskCoefficients> factor;

        Weight(ToDoubleFunction<RiskCoefficients> factor) {
            this.factor = factor;
        }

        /**
         * Returns the factor of the trade-off strength.
         *
         * @param coefficients the risk numbers
         * @return the factor, 0 to 1
         */
        public double factor(RiskCoefficients coefficients) {
            return this.factor.applyAsDouble(coefficients);
        }
    }

    /**
     * One trade-off: a gain in {@code gain} moves {@code cost} the way of {@code direction}.
     *
     * @param gain the gene whose gain has a cost
     * @param cost the gene that pays the cost
     * @param direction which way the cost moves the paired gene
     * @param weight how much of the trade-off strength the gain costs
     */
    public record TradeOff(Genes.Gene gain, Genes.Gene cost, Direction direction, Weight weight) {

        /**
         * Checks that no component is null.
         *
         * @throws NullPointerException if a component is null
         */
        public TradeOff {
            Objects.requireNonNull(gain, "gain");
            Objects.requireNonNull(cost, "cost");
            Objects.requireNonNull(direction, "direction");
            Objects.requireNonNull(weight, "weight");
        }

        /**
         * Returns what a gain costs the paired gene, as a percent delta: the trade-off strength
         * times the gain times the weight, signed by the direction. Only a gain (a percent above 0)
         * has a cost.
         *
         * @param gainPercent the gain gene's percent
         * @param tradeOffStrength the trade-off strength of the genome, 0 to 1
         * @param coefficients the risk numbers, for the weight
         * @return the percent delta of the paired gene; 0 for no gain
         * @throws IllegalArgumentException if {@code gainPercent} is NaN or infinite, or {@code
         *     tradeOffStrength} is not from 0 to 1
         * @throws NullPointerException if {@code coefficients} is null
         */
        public double cost(
                double gainPercent, double tradeOffStrength, RiskCoefficients coefficients) {
            Objects.requireNonNull(coefficients, "coefficients");
            if (!Double.isFinite(gainPercent)) {
                throw new IllegalArgumentException("gain " + gainPercent + " is not finite");
            }
            if (!(tradeOffStrength >= 0.0 && tradeOffStrength <= 1.0)) {
                throw new IllegalArgumentException(
                        "trade-off strength " + tradeOffStrength + " is not from 0 to 1");
            }
            if (gainPercent <= 0) {
                return 0;
            }
            return this.direction.sign()
                    * tradeOffStrength
                    * gainPercent
                    * this.weight.factor(coefficients);
        }
    }
}
