package net.dumbcode.projectnublar.machine.rule;

import net.minecraft.util.Ease;

/**
 * The swing of a machine door that opens while a player has the machine's screen open. A full swing
 * from shut to open or back takes 10 ticks. The door eases out when it opens (fast at the start,
 * slow into the open end) and eases in when it closes (slow at the start, fast into the shut end).
 *
 * <p>Both directions follow one curve: a swing position from 0 (shut) to 1 (open) moves a tenth per
 * tick, up while the door opens and down while it closes, and the angle is 90 degrees times {@link
 * Ease#outQuad} of the position. Run backward, the opening ease-out is the closing ease-in. A flip
 * in the middle of a swing finds the position of the angle at the flip and turns back along the
 * same curve from there, so the door never jumps, and the swing back takes the share of a full
 * swing that the door had already moved.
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

    /** The ticks of a full swing from shut to open or back (spec: 10 ticks). */
    private static final int FULL_SWING_TICKS = 10;

    /**
     * The swing position this close to an end counts as that end. The position at a flip comes back
     * from the angle through a square root, and its float rounding can leave a door a hair short of
     * its end, which would keep it moving. At the shut end this snaps at most 0.002 degrees.
     */
    private static final float END_SNAP_POSITION = 1.0E-5F;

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
        float start = swingPosition(Math.clamp(angleAtFlip, CLOSED_ANGLE, OPEN_ANGLE));
        float elapsedTicks = Math.max(0.0F, (gameTime - flipGameTime) + partialTick);
        float travel = elapsedTicks / FULL_SWING_TICKS;
        float position = open ? start + travel : start - travel;
        if (position <= END_SNAP_POSITION) {
            return CLOSED_ANGLE;
        }
        if (position >= 1.0F - END_SNAP_POSITION) {
            return OPEN_ANGLE;
        }
        return OPEN_ANGLE * Ease.outQuad(position);
    }

    /**
     * Returns the swing position, 0 (shut) to 1 (open), at which the curve gives {@code angle}
     * degrees: the inverse of {@link Ease#outQuad}.
     */
    private static float swingPosition(float angle) {
        return 1.0F - (float) Math.sqrt(1.0F - angle / OPEN_ANGLE);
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
