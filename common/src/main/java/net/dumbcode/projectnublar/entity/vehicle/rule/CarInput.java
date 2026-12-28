package net.dumbcode.projectnublar.entity.vehicle.rule;

/**
 * The driving keys that are held in one tick. Immutable.
 *
 * @param gas the gas key
 * @param brake the brake key, which also drives in reverse
 * @param steer +1 to the left, −1 to the right, 0 with no steering key or with both
 * @param handbrake the handbrake key
 */
public record CarInput(boolean gas, boolean brake, int steer, boolean handbrake) {

    /** The bit of the gas key in {@link #ofBits}. */
    public static final int GAS = 1;

    /** The bit of the brake key in {@link #ofBits}. */
    public static final int BRAKE = 2;

    /** The bit of the key that steers to the left in {@link #ofBits}. */
    public static final int LEFT = 4;

    /** The bit of the key that steers to the right in {@link #ofBits}. */
    public static final int RIGHT = 8;

    /** The bit of the handbrake key in {@link #ofBits}. */
    public static final int HANDBRAKE = 16;

    private static final int COMBINATIONS = 32;

    /** One input for each mix of held keys, so a car makes no new object in a tick. */
    private static final CarInput[] BY_BITS = new CarInput[COMBINATIONS];

    static {
        for (int held = 0; held < COMBINATIONS; held++) {
            int left = (held & LEFT) != 0 ? 1 : 0;
            int right = (held & RIGHT) != 0 ? 1 : 0;
            BY_BITS[held] =
                    new CarInput(
                            (held & GAS) != 0,
                            (held & BRAKE) != 0,
                            left - right,
                            (held & HANDBRAKE) != 0);
        }
    }

    /**
     * Checks the steering value.
     *
     * @throws IllegalArgumentException if {@code steer} is not −1, 0 or +1
     */
    public CarInput {
        if (steer < -1 || steer > 1) {
            throw new IllegalArgumentException("steer must be -1, 0 or 1, but is " + steer);
        }
    }

    /**
     * Returns the input for a set of held keys. It makes no new object.
     *
     * @param held the bits of the held keys; other bits are ignored
     */
    public static CarInput ofBits(int held) {
        return BY_BITS[held & (COMBINATIONS - 1)];
    }

    /**
     * Returns the same keys with neither the gas nor the brake: what is left to the driver of a car
     * whose engine has stalled. It makes no new object.
     */
    public CarInput withoutPedals() {
        int held = handbrake ? HANDBRAKE : 0;
        if (steer != 0) {
            held |= steer > 0 ? LEFT : RIGHT;
        }
        return ofBits(held);
    }
}
