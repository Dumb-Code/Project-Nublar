package net.dumbcode.projectnublar.entity.dinosaur;

/**
 * How long an animal gets to come on before it counts as stuck ({@link StuckDetector}): {@link
 * #WINDOW_TICKS}, longer for a slow animal. Pure.
 */
final class ProgressMonitor {

    /** The window of an animal at {@link #TUNED_ATTRIBUTE} or faster. */
    static final int WINDOW_TICKS = 40;

    /** The longest window, however slow the animal is. */
    static final int MAX_WINDOW_TICKS = 120;

    /** The {@code MOVEMENT_SPEED} that {@link #WINDOW_TICKS} is tuned for. */
    private static final double TUNED_ATTRIBUTE = 0.25D;

    private ProgressMonitor() {}

    /**
     * The window for an animal with this {@code MOVEMENT_SPEED}: as much longer than {@link
     * #WINDOW_TICKS} as the animal's own ground speed is slower than the one at {@link
     * #TUNED_ATTRIBUTE}, rounded up. A slow animal is then not called stuck on its way.
     */
    static int windowTicks(double attribute) {
        if (attribute >= TUNED_ATTRIBUTE) {
            return WINDOW_TICKS;
        }
        double slower =
                GroundSpeed.groundSpeed(1D, TUNED_ATTRIBUTE)
                        / GroundSpeed.groundSpeed(1D, attribute);
        return (int) Math.min(MAX_WINDOW_TICKS, Math.ceil(WINDOW_TICKS * slower));
    }
}
