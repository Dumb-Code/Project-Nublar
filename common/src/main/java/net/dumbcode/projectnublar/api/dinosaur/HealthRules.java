package net.dumbcode.projectnublar.api.dinosaur;

/** The rule for the current health of an animal when its maximum health changes. */
public final class HealthRules {
    private static final float MIN_LIVING_HEALTH = 1.0F;

    private HealthRules() {
        throw new AssertionError();
    }

    /**
     * Returns the health that keeps the same number of missing points under a new maximum. A living
     * animal never drops below 1 or rises above the new maximum; a dead one stays dead.
     *
     * @param health the current health
     * @param oldMax the maximum health before the change
     * @param newMax the maximum health after the change, 1 or more
     * @return the new health; {@code health} itself when it is 0 or less
     */
    public static float keepMissing(float health, float oldMax, float newMax) {
        if (health <= 0) {
            return health;
        }
        float missing = oldMax - health;
        return Math.max(MIN_LIVING_HEALTH, Math.min(newMax, newMax - missing));
    }
}
