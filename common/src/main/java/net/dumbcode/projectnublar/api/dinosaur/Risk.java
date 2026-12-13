package net.dumbcode.projectnublar.api.dinosaur;

/**
 * What a genome risks: three values from 0 to 1 that {@link GenomeRisk} works out from the donor
 * share and the edit count. Immutable.
 *
 * @param failureChance the chance that the egg fails in incubation
 * @param abnormalChance the chance that the animal hatches with a {@link RiskBehaviour}
 * @param tradeOffStrength the share of a stat gain that its paired stat loses ({@link
 *     TradeOffPairs})
 */
public record Risk(double failureChance, double abnormalChance, double tradeOffStrength) {

    /**
     * Checks that each value is from 0 to 1.
     *
     * @throws IllegalArgumentException if a value is below 0, above 1 or not a number
     */
    public Risk {
        checkFraction("failureChance", failureChance);
        checkFraction("abnormalChance", abnormalChance);
        checkFraction("tradeOffStrength", tradeOffStrength);
    }

    private static void checkFraction(String name, double value) {
        if (!(value >= 0.0 && value <= 1.0)) {
            throw new IllegalArgumentException(name + " " + value + " is not from 0 to 1");
        }
    }
}
