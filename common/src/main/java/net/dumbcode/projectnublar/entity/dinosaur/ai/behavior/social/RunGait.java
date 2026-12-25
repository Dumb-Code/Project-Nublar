package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

/**
 * Walk or run animation from the real ground speed (fix P10). Pure; it lives here because it reads the ground
 * speed law in {@link GroundSpeed}.
 * <p>
 * Ground speed is quadratic in the speed setting, so the threshold is a ground speed: the one of setting 1.0,
 * between the herd's walks (graze 0.6, roaming journey 0.8) and its runs (urgent trips and catch-up 1.2,
 * chases 1.5 to 1.85, by species). Hysteresis: a walker starts to run above the speed of
 * {@link #ENTER_MODIFIER}, a runner walks again below the speed of {@link #EXIT_MODIFIER}, so the animation does
 * not flicker at the threshold.
 * <p>
 * The leg cycle rate that keeps the feet in pace with this speed is the client's ({@code MovementGait}, fix P12a).
 * <p>
 * P13b: the stamina a walk or a run costs ({@link #staminaDrain}).
 */
public final class RunGait {
    /** A walker runs above the ground speed of this setting. */
    static final double ENTER_MODIFIER = 1.05D;
    /** A runner walks below the ground speed of this setting. */
    static final double EXIT_MODIFIER = 0.95D;
    /**
     * No animal runs at this ground speed or below it, however slow its own pace is: the walk floor
     * ({@link GroundSpeed#MIN_WALK_BLOCKS_PER_TICK}) with the margin of {@link #ENTER_MODIFIER}, because the smoothed
     * speed of the client reads up to a tenth more than the walk.
     */
    static final double SLOWEST_RUN = GroundSpeed.MIN_WALK_BLOCKS_PER_TICK * ENTER_MODIFIER * ENTER_MODIFIER;
    /**
     * A walk drains this fraction of the species' stamina drain (P13b, ruling Q3: 25 % less than before, so a
     * Gallimimus on a roaming journey walks about 82 blocks from the start minimum of 150 to tired, 80; 62 before).
     */
    static final double WALK_DRAIN_FACTOR = 0.75D;
    /** A run drains this multiple of the species' stamina drain (as before P13b). */
    static final double RUN_DRAIN_FACTOR = 2D;
    /** Below this share of its stamina an animal is tired and does not begin to run (D525, D969). */
    static final double TIRED_SHARE = 1D / 3D;
    /** The setting at which each species walks: a wanted pace up to it is no run. */
    static final double WALK_MODIFIER = 1D;
    /**
     * The walk of a tired animal that wants to run. It is below {@link #EXIT_MODIFIER}, so an animal that ran a moment
     * ago shows a walk too, and not a run in slow motion.
     */
    static final double TIRED_MODIFIER = 0.9D;

    private RunGait() {
    }

    /**
     * @param wasRunning  the run animation played on the previous tick
     * @param groundSpeed horizontal blocks per tick (the client animation passes its smoothed speed, P12a)
     * @param attribute   the animal's {@code MOVEMENT_SPEED} attribute
     */
    public static boolean running(boolean wasRunning, double groundSpeed, double attribute) {
        if (groundSpeed <= SLOWEST_RUN) {
            return false;
        }
        if (wasRunning) {
            return groundSpeed >= GroundSpeed.groundSpeed(EXIT_MODIFIER, attribute);
        }
        return groundSpeed > GroundSpeed.groundSpeed(ENTER_MODIFIER, attribute);
    }

    /**
     * The stamina one second of self-propelled movement costs (P13b, ruling Q3): a walk {@link #WALK_DRAIN_FACTOR}
     * of the species' drain, a run {@link #RUN_DRAIN_FACTOR} of it (unchanged). Every species, through
     * {@code DinoNeedsUtils.tickStamina}.
     *
     * @param perSecond the species' {@code stamina_drain_per_second}
     * @param running   {@link #running} for the tick the drain is taken (it is taken once a second)
     */
    public static double staminaDrain(double perSecond, boolean running) {
        return perSecond * (running ? RUN_DRAIN_FACTOR : WALK_DRAIN_FACTOR);
    }

    /**
     * Returns the pace that the stamina of an animal allows (D525, D969): a tired one walks, whatever pace it wants, also
     * to catch up with its herd. Only a chase that has started goes on at a run, and it ends with the stamina.
     *
     * @param modifier     the wanted speed modifier
     * @param staminaShare the stamina, as a share of its maximum
     * @param runsInChase  {@link #runsInChase} for this tick
     * @return the wanted modifier, or the walk of a tired animal
     */
    public static double allowedPace(double modifier, double staminaShare, boolean runsInChase) {
        boolean mayRun = staminaShare >= TIRED_SHARE || runsInChase && staminaShare > 0D;
        return mayRun || modifier <= WALK_MODIFIER ? modifier : TIRED_MODIFIER;
    }

    /**
     * Returns whether an animal is in a chase that tiredness does not slow: it has an attack target, and it was not
     * tired in at least one tick since it got one. A tired animal does not begin a chase at a run.
     *
     * @param ranBefore    the answer of the last tick
     * @param hasTarget    the animal has an attack target now
     * @param staminaShare the stamina, as a share of its maximum
     */
    public static boolean runsInChase(boolean ranBefore, boolean hasTarget, double staminaShare) {
        return hasTarget && (ranBefore || staminaShare >= TIRED_SHARE);
    }
}
