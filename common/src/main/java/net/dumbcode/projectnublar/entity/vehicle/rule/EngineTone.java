package net.dumbcode.projectnublar.entity.vehicle.rule;

/**
 * How the engine of a car sounds: louder and higher with the gas, higher with the speed, and higher
 * or lower while the car comes closer or drives away.
 */
public final class EngineTone {

    private static final double THROTTLE_UP_PER_TICK = 0.25;
    private static final double THROTTLE_DOWN_PER_TICK = 0.1;
    private static final double MIN_PITCH = 0.8;
    private static final double MAX_PITCH = 1.2;
    private static final double PITCH_PER_THROTTLE = 0.25;
    private static final double PITCH_PER_SPEED_SHARE = 0.15;

    /** The speed of sound, in blocks per tick. */
    private static final double SOUND_SPEED = 17.0;

    private static final double MIN_DOPPLER = 0.9;
    private static final double MAX_DOPPLER = 1.1;

    private EngineTone() {
        throw new AssertionError("No instances");
    }

    /**
     * Returns the throttle value one tick later. It is what the ear hears of the gas pedal: quick
     * up, slow down.
     *
     * @param throttle the value now, 0 to 1
     * @param gas whether the driver holds the gas
     */
    public static double throttle(double throttle, boolean gas) {
        return gas
                ? Math.min(1.0, throttle + THROTTLE_UP_PER_TICK)
                : Math.max(0.0, throttle - THROTTLE_DOWN_PER_TICK);
    }

    /**
     * Returns the volume of the idle loop, 0 to 1. The volume of the driving loop is the throttle
     * value itself, so the two always add up to one engine.
     *
     * @param throttle the throttle value, 0 to 1
     */
    public static double idleVolume(double throttle) {
        return 1.0 - throttle;
    }

    /**
     * Returns the pitch of both engine loops, 0.8 to 1.2.
     *
     * @param throttle the throttle value, 0 to 1
     * @param speedShare the speed as a share of the top speed, 0 or more, also in reverse
     */
    public static double pitch(double throttle, double speedShare) {
        double pitch =
                MIN_PITCH + PITCH_PER_THROTTLE * throttle + PITCH_PER_SPEED_SHARE * speedShare;
        return Math.clamp(pitch, MIN_PITCH, MAX_PITCH);
    }

    /**
     * Returns the factor on the pitch for a player who hears the car pass, 0.9 to 1.1.
     *
     * @param closingBlocksPerTick how fast the car comes closer, in blocks per tick; negative when
     *     it drives away
     */
    public static double doppler(double closingBlocksPerTick) {
        return Math.clamp(1.0 + closingBlocksPerTick / SOUND_SPEED, MIN_DOPPLER, MAX_DOPPLER);
    }
}
