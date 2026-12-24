package net.dumbcode.projectnublar.api.dinosaur;

/** The experience that a dead animal gives. */
public final class DeathRules {
    private static final double XP_PER_BLOCK_AND_DAY = 6.0;
    private static final double CARNIVORE_FACTOR = 2.0;

    private DeathRules() {
        throw new AssertionError();
    }

    /**
     * Returns the death experience: 6 × box width × growth fraction × growth days, twice that for a
     * carnivore, rounded to the nearest whole number and then held at the limit.
     *
     * @param boxWidth the width of the animal's box in use, in blocks
     * @param fraction the growth fraction, 0 to 1
     * @param growthDays the species' days from birth to adult
     * @param carnivore whether the animal is a carnivore
     * @param cap the most experience that one animal gives; 0 gives none
     * @return the experience points
     */
    public static int deathXp(
            double boxWidth, double fraction, int growthDays, boolean carnivore, int cap) {
        double dietFactor = carnivore ? CARNIVORE_FACTOR : 1.0;
        double points = XP_PER_BLOCK_AND_DAY * boxWidth * fraction * growthDays * dietFactor;
        return (int) Math.min(cap, Math.round(points));
    }
}
