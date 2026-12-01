package net.dumbcode.projectnublar.api.fossil;

/** Stateless rarity calculations shared by fossil generation and its odds display. */
public final class FossilRarity {
    private FossilRarity() {
        throw new AssertionError("No instances");
    }

    /** Returns a candidate's fraction of the total weight, or zero for a nonpositive total. */
    public static double share(int weight, int totalWeight) {
        return totalWeight > 0 ? (double) weight / totalWeight : 0;
    }

    /** Returns one species' equal share of the valid candidates. */
    public static double speciesShare(int validSpecies) {
        return share(1, validSpecies);
    }

    /** Combines the ore and period rarities with the species, piece and quality shares. */
    public static double rarity(double oreRarity, double periodRarity, double speciesShare,
                                double pieceShare, double qualityShare) {
        return oreRarity * periodRarity * speciesShare * pieceShare * qualityShare;
    }

    /** Returns the vein probability in this biome relative to the most common period. */
    public static double veinChance(double periodRarity, double maxPeriodRarity, int biomePercent) {
        if (maxPeriodRarity <= 0) {
            return 0;
        }
        return Math.clamp(periodRarity / maxPeriodRarity * (biomePercent / 100.0), 0.0, 1.0);
    }

    /** Rounds an expected attempt count up when the unit roll falls below its fractional part. */
    public static int wholeAttempts(double expected, double roll) {
        double whole = Math.floor(expected);
        return (int) (roll < expected - whole ? whole + 1 : whole);
    }
}
