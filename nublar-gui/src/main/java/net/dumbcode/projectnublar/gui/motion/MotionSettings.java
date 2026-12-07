package net.dumbcode.projectnublar.gui.motion;

import java.util.Objects;

/**
 * The two screen settings of the player (D313): reduced motion and the contrast level.
 *
 * <p>The settings come from one {@link Source}, which the mod sets once at client start-up. The
 * mod's source reads the client config file at each call, so a reload of the file reaches the next
 * frame. Until a source is set, the screens use {@link #DEFAULTS}: full motion and standard
 * contrast.
 *
 * <p>With reduced motion every {@link ExactSpring} snaps, every {@link Easing.Tween} ends at once
 * and every {@link Easing#pulse} holds its full value. Each change still shows at once. The source
 * may be set from any thread; screens read it on the client thread.
 */
public final class MotionSettings {
    /** Full motion and standard contrast: the defaults of the client file. */
    public static final Source DEFAULTS = new Fixed(false, ContrastLevel.STANDARD);

    private static volatile Source source = DEFAULTS;

    private MotionSettings() {
        throw new AssertionError("no instances");
    }

    /**
     * Sets where the settings come from.
     *
     * @param source the source, for example the client config file
     * @throws NullPointerException if {@code source} is null
     */
    public static void setSource(Source source) {
        MotionSettings.source = Objects.requireNonNull(source, "source");
    }

    /** Returns true when the player asked for reduced motion. */
    public static boolean reducedMotion() {
        return source.reducedMotion();
    }

    /** Returns the contrast level that the player chose. */
    public static ContrastLevel contrast() {
        return source.contrast();
    }

    /**
     * Where the screen settings come from. Each method is called in each frame, so it must be cheap
     * and make no allocation.
     */
    public interface Source {
        /** Returns true when the player asked for reduced motion. */
        boolean reducedMotion();

        /** Returns the contrast level that the player chose. */
        ContrastLevel contrast();
    }

    /**
     * Settings that do not change.
     *
     * @param reducedMotion true for reduced motion
     * @param contrast the contrast level
     */
    public record Fixed(boolean reducedMotion, ContrastLevel contrast) implements Source {
        /**
         * Checks the contrast level.
         *
         * @throws NullPointerException if {@code contrast} is null
         */
        public Fixed {
            Objects.requireNonNull(contrast, "contrast");
        }
    }
}
