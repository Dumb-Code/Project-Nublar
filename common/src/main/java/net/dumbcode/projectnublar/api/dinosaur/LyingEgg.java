package net.dumbcode.projectnublar.api.dinosaur;

import java.util.UUID;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityDimensions;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;

/**
 * The box and the pose of a placed egg that lies on its side, the tip that takes it there and the
 * way in which it opens. {@link LyingEggOpening} has the motion of the opening. Stateless. Each
 * pose follows from synced values and the game time alone, so all players see the same. The motion
 * is that of the approved page {@code lying-egg}.
 */
public final class LyingEgg {
    /** Duration of the tip in game ticks, with the short rock before the egg settles. */
    public static final int TIP_TICKS = 32;

    /** Duration of the opening in game ticks, from the hatch until the hatchling is free. */
    public static final int OPEN_TICKS = EggOpening.OPEN_TICKS;

    /** The angle of the long axis of an egg that lies. */
    public static final float LYING_DEGREES = 90F;

    /** At this turn about the long axis the front of the shell looks to the left of its top. */
    private static final float SIDE_DEGREES = 90F;

    private static final int TICKS_PER_SECOND = 20;
    private static final double FALL_SECONDS = 0.68;

    // The rock of the page, over the two bounces of EggOpening.settle. Ticks, then degrees.
    private static final Swing FIRST_SWING = new Swing(13.6, 15, 16.6, 8);
    private static final Swing SECOND_SWING = new Swing(17.12, 18, 19, 2);

    /** Fine enough that the way over the heel is right to a thousandth of a block. */
    private static final int HEEL_STEPS = 32;

    private LyingEgg() {
        throw new AssertionError("No LyingEgg instances");
    }

    /** The two ways in which a lying egg opens. The id goes to the clients: it is fixed. */
    public enum Opening {
        /** The top end comes off, and the hatchling crawls out along the ground. */
        THROUGH_END(1),
        /** The upper side breaks away, and the hatchling climbs over the rim of the lower one. */
        OVER_RIM(2);

        private static final Opening[] openings = values();

        private final byte id;

        Opening(int id) {
            this.id = (byte) id;
        }

        /** Returns the synced form, which is never 0. */
        public byte id() {
            return id;
        }

        /** Returns the way with this id, or null for another id, as that of a standing egg. */
        public static @Nullable Opening byId(byte id) {
            for (Opening opening : openings) {
                if (opening.id == id) {
                    return opening;
                }
            }
            return null;
        }
    }

    /** Returns the way in which the egg with this id opens: one bit of the id. */
    public static Opening opening(UUID eggId) {
        return (eggId.getLeastSignificantBits() & 1) == 0 ? Opening.THROUGH_END : Opening.OVER_RIM;
    }

    /**
     * Returns the angle of the long axis of an egg that tips: 0 = upright, 90 = lying. It falls in
     * 14 ticks, rocks by less than 4 degrees and lies still from {@link #TIP_TICKS} on.
     *
     * @param tipGameTime the game time at which the tip began
     * @param gameTime the game time now
     * @param partialTick the part of the tick for this frame
     */
    public static float tipDegrees(long tipGameTime, long gameTime, float partialTick) {
        float ticks = gameTime - tipGameTime + partialTick;
        if (ticks <= 0) {
            return 0;
        }
        if (ticks >= TIP_TICKS) {
            return LYING_DEGREES;
        }
        double fallen = EggOpening.settle(ticks / TICKS_PER_SECOND, 0, FALL_SECONDS);
        return (float)
                (LYING_DEGREES * fallen + FIRST_SWING.degrees(ticks) + SECOND_SWING.degrees(ticks));
    }

    /**
     * Returns the box of an egg. A box is square from above, so that of a lying egg is as wide as
     * the shell is long, and as high as the shell is thick.
     *
     * @param eggModel the shell's resolved model
     * @param scale the shell's scale in the world
     * @param lying whether the egg lies
     * @param base the registered box, which a standing egg has at least
     * @throws IllegalArgumentException if the model is unknown
     */
    public static EntityDimensions box(
            Identifier eggModel, float scale, boolean lying, EntityDimensions base) {
        return lying
                ? EntityDimensions.scalable(
                        EggOpening.height(eggModel, scale), EggOpening.width(eggModel, scale))
                : EggOpening.hitBox(eggModel, scale, base);
    }

    /**
     * Returns the pose of a tipping or lying shell. It takes points in blocks from the bottom
     * centre of the upright shell, before its scale, as {@link EggOpening#piecePose} does. The top
     * falls toward negative Z, the middle of the shell stays above the origin and its lowest point
     * touches the ground. The matrix belongs to the caller.
     *
     * @param eggModel the shell's resolved model
     * @param scale the shell's scale in the world
     * @param tipDegrees the angle of the long axis, from {@link #tipDegrees}
     * @param rollDegrees how far the egg has rolled about its long axis
     * @param rockDegrees the angle of a rock, for which the shell rolls to the side and back
     * @throws IllegalArgumentException if the model is unknown
     */
    public static Matrix4f pose(
            Identifier eggModel,
            float scale,
            float tipDegrees,
            float rollDegrees,
            float rockDegrees) {
        Matrix4f turn = turn(tipDegrees, SIDE_DEGREES + rollDegrees - rockDegrees);
        double halfThickness = EggOpening.width(eggModel, 1) / 2;
        double rolled = -halfThickness * Math.sin(Math.toRadians(rockDegrees));
        return EggOpening.rest(eggModel, turn, rolled).scaleLocal(scale);
    }

    /**
     * Returns the way in blocks that the middle of the shell still has to go toward the top while
     * the egg rolls over its heel: 0 when it lies.
     *
     * @throws IllegalArgumentException if the model is unknown
     */
    public static float heelWay(Identifier eggModel, float scale, float tipDegrees) {
        float step = (LYING_DEGREES - tipDegrees) / HEEL_STEPS;
        if (step == 0) {
            return 0;
        }
        // A body that rolls on the ground moves by the height of its middle for each radian.
        double height = 0;
        for (int i = 0; i < HEEL_STEPS; i++) {
            Matrix4f turn = turn(tipDegrees + (i + 0.5F) * step, SIDE_DEGREES);
            height += EggOpening.restHeight(eggModel, turn);
        }
        return (float) (height * Math.toRadians(step) * scale);
    }

    private static Matrix4f turn(float tipDegrees, float spinDegrees) {
        return new Matrix4f()
                .rotationX((float) -Math.toRadians(tipDegrees))
                .rotateY((float) Math.toRadians(spinDegrees));
    }

    /** One swing to the far side and back, with its times in ticks. */
    private record Swing(double start, double peak, double end, double angle) {
        double degrees(double ticks) {
            return angle * EggOpening.pulse(ticks, start, peak, end);
        }
    }
}
