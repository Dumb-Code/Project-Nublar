package net.dumbcode.projectnublar.entity.dinosaur.animation;

/**
 * The timed one-shot actions that the client plays (fix P10). {@link DinoOneShots} starts them. One synced byte
 * carries the current one ({@link #id}); the server clears it after the animation length ({@link OneShotState}).
 * Pure.
 * <p>
 * Priority is the declaration order: a playing action is replaced only by a later one ({@link #mayReplace}).
 */
public enum OneShotAction {
    NONE(null),
    /**
     * It lasts as long as its clip alone. The blend into the clip is a part of that time, so the
     * last 5 ticks of the clip do not play.
     */
    STARTLED(AnimationChoice.STARTLED);

    /** Startled length when the server cannot read the file: the Gallimimus startled, 3.71 s. */
    public static final int STARTLED_FALLBACK_TICKS = 74;

    private static final OneShotAction[] BY_ID = values();

    private final AnimationChoice choice;

    OneShotAction(AnimationChoice choice) {
        this.choice = choice;
    }

    /** The animation state this action plays; {@code null} for {@link #NONE}. */
    public AnimationChoice choice() {
        return this.choice;
    }

    public byte id() {
        return (byte) ordinal();
    }

    /** The action for a synced id; {@link #NONE} for an unknown id. */
    public static OneShotAction byId(byte id) {
        return id >= 0 && id < BY_ID.length ? BY_ID[id] : NONE;
    }

    /** Whether {@code next} may start while {@code current} plays. */
    public static boolean mayReplace(OneShotAction current, OneShotAction next) {
        return next != NONE && next.ordinal() > current.ordinal();
    }

    /**
     * How long the action plays, in ticks, or 0 when it does not play.
     *
     * @param known the length from the species' file, {@link AnimationChoice#LENGTH_NOT_DEFINED} or
     *              {@link AnimationChoice#LENGTH_UNKNOWN}
     */
    public int lengthTicks(int known) {
        if (this == NONE || known == AnimationChoice.LENGTH_NOT_DEFINED) {
            return 0;
        }
        return known == AnimationChoice.LENGTH_UNKNOWN ? STARTLED_FALLBACK_TICKS : known;
    }
}
