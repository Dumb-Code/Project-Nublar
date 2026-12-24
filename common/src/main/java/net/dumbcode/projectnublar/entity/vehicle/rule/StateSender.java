package net.dumbcode.projectnublar.entity.vehicle.rule;

/**
 * Decides when the client of a driver tells the server how his car looks: the lamps, the wheels,
 * the drift and the tilt that every other player sees. A car whose looks do not change costs no
 * packet. One object per vehicle; not thread-safe.
 */
public final class StateSender {
    /** The roll in the air goes out again when it has changed by this much, in degrees. */
    private static final double ROLL_STEP = 1.0;

    /** A changed roll waits until the last packet is this many ticks old. */
    private static final int ROLL_WAIT_TICKS = 2;

    private boolean told;
    private int lastDriver;
    private int lastBits;
    private float lastRoll;
    private int ticksSinceLast;

    /** Makes a sender that has told nothing yet. */
    public StateSender() {}

    /**
     * Returns whether the state must go to the server now, and takes it as told when it must. Call
     * it once in each tick of a driven car.
     *
     * @param driverId the entity id of the driver
     * @param bits the driver bits of {@link CarModel}
     * @param roll the roll in the air, in degrees
     * @param landed whether the car has landed in this tick
     */
    public boolean isDue(int driverId, int bits, float roll, boolean landed) {
        ticksSinceLast++;
        boolean rolled =
                Math.abs(roll - lastRoll) >= ROLL_STEP && ticksSinceLast >= ROLL_WAIT_TICKS;
        if (told && driverId == lastDriver && bits == lastBits && !rolled && !landed) {
            return false;
        }

        told = true;
        lastDriver = driverId;
        lastBits = bits;
        lastRoll = roll;
        ticksSinceLast = 0;
        return true;
    }

    /**
     * Forgets what was told, so that the next state goes out in any case. Call it when the player
     * takes the wheel: until then somebody else has told the looks of this car.
     */
    public void forget() {
        told = false;
    }
}
