package net.dumbcode.projectnublar.machine.rule;

/**
 * The swing of a machine door that opens while a player has the machine's screen open. The door
 * turns linearly at 9 degrees per tick, so a full swing from shut to open or back takes 10 ticks. A
 * flip in the middle of a swing starts from the angle the door had at the flip, so the door never
 * jumps.
 *
 * <p>The angle is a pure function of three synced values (the open flag, the game time of the last
 * flip and the angle at that flip) and the game time, so two clients show the same angle at the
 * same tick.
 */
public final class DoorSwing {

    /** The angle of a fully open door, in degrees. */
    public static final float OPEN_ANGLE = 90.0F;

    /** The angle of a shut door, in degrees. */
    public static final float CLOSED_ANGLE = 0.0F;

    /** The ticks of a full swing from shut to open or back (spec: 10 ticks, linear). */
    private static final int FULL_SWING_TICKS = 10;

    /** The turn per tick, in degrees. */
    private static final float DEGREES_PER_TICK = OPEN_ANGLE / FULL_SWING_TICKS;

    private DoorSwing() {
        throw new AssertionError("No instances");
    }

    /**
     * Returns the door angle at a moment between two ticks. A game time before the flip counts as
     * the flip, so a client whose clock is behind shows the angle at the flip.
     *
     * @param open whether the door swings toward open; {@code false} swings it shut
     * @param flipGameTime the game time of the last flip of {@code open}
     * @param angleAtFlip the door angle at that flip, in degrees; a value outside 0 to 90 counts as
     *     the nearest end
     * @param gameTime the current game time
     * @param partialTick the fraction of the current tick that has passed, 0 to 1
     * @return the angle in degrees, 0 (shut) to 90 (open)
     */
    public static float angle(
            boolean open, long flipGameTime, float angleAtFlip, long gameTime, float partialTick) {
        float start = Math.clamp(angleAtFlip, CLOSED_ANGLE, OPEN_ANGLE);
        float elapsedTicks = Math.max(0.0F, (gameTime - flipGameTime) + partialTick);
        float turn = elapsedTicks * DEGREES_PER_TICK;
        return open ? Math.min(OPEN_ANGLE, start + turn) : Math.max(CLOSED_ANGLE, start - turn);
    }

    /**
     * Whether the door has not yet reached the end it swings toward, with the same values as {@link
     * #angle}.
     *
     * @param open whether the door swings toward open
     * @param flipGameTime the game time of the last flip of {@code open}
     * @param angleAtFlip the door angle at that flip, in degrees
     * @param gameTime the current game time
     * @param partialTick the fraction of the current tick that has passed, 0 to 1
     * @return {@code true} while the door moves; {@code false} for a door at rest
     */
    public static boolean moving(
            boolean open, long flipGameTime, float angleAtFlip, long gameTime, float partialTick) {
        float angle = angle(open, flipGameTime, angleAtFlip, gameTime, partialTick);
        return open ? angle < OPEN_ANGLE : angle > CLOSED_ANGLE;
    }
}
