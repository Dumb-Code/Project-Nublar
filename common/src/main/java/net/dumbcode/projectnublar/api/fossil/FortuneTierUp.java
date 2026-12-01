package net.dumbcode.projectnublar.api.fossil;

/** Stateless Fortune roll for a mined fossil. */
public final class FortuneTierUp {
    private FortuneTierUp() {
        throw new AssertionError("No instances");
    }

    /** Raises the quality by one tier when the roll falls below the combined Fortune chance. */
    public static Quality apply(Quality quality, int fortuneLevel, double chancePerLevel,
                                double roll) {
        return roll < fortuneLevel * chancePerLevel ? quality.up() : quality;
    }
}
