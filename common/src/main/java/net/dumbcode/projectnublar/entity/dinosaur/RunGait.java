package net.dumbcode.projectnublar.entity.dinosaur;

/**
 * Who may sprint, and the stamina that a walk or a sprint costs ({@link #staminaDrain}). Pure.
 *
 * <p>The legs that a client draws do not read this: they mix both clips by the speed ({@link
 * GaitMix}).
 */
public final class RunGait {
    /**
     * A walk drains this fraction of the species' stamina drain (P13b, ruling Q3: 25 % less than
     * before).
     */
    static final double WALK_DRAIN_FACTOR = 0.75D;

    /** A run drains this multiple of the species' stamina drain (as before P13b). */
    static final double RUN_DRAIN_FACTOR = 2D;

    /**
     * Below this share of its stamina an animal is tired and does not begin to run (D525, D969).
     */
    static final double TIRED_SHARE = 1D / 3D;

    private RunGait() {}

    /**
     * The stamina one second of self-propelled movement costs (P13b, ruling Q3): a walk {@link
     * #WALK_DRAIN_FACTOR} of the species' drain, a sprint {@link #RUN_DRAIN_FACTOR} of it
     * (unchanged). A brisk walk is a walk, whatever clip shows. Every species, through {@code
     * DinoNeedsUtils.tickStamina}.
     *
     * @param perSecond the species' {@code stamina_drain_per_second}
     * @param sprints {@code Dinosaur.sprints} in the tick in which the drain is taken, once a
     *     second
     */
    public static double staminaDrain(double perSecond, boolean sprints) {
        return perSecond * (sprints ? RUN_DRAIN_FACTOR : WALK_DRAIN_FACTOR);
    }

    /**
     * Returns whether the stamina of an animal lets it sprint (D525, D969): not a tired one. Only a
     * chase that has started goes on, and it ends with the stamina.
     *
     * @param staminaShare the stamina, as a share of its maximum
     * @param runsInChase {@link #runsInChase} for this tick
     */
    public static boolean maySprint(double staminaShare, boolean runsInChase) {
        return staminaShare >= TIRED_SHARE || runsInChase && staminaShare > 0D;
    }

    /**
     * Returns whether an animal is in a chase that tiredness does not slow: it has an attack
     * target, and it was not tired in at least one tick since it got one. A tired animal does not
     * begin a chase at a run.
     *
     * @param ranBefore the answer of the last tick
     * @param hasTarget the animal has an attack target now
     * @param staminaShare the stamina, as a share of its maximum
     */
    public static boolean runsInChase(boolean ranBefore, boolean hasTarget, double staminaShare) {
        return hasTarget && (ranBefore || staminaShare >= TIRED_SHARE);
    }
}
