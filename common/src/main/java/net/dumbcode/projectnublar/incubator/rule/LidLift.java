package net.dumbcode.projectnublar.incubator.rule;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * The lift of the glass lid. The lid has a count from 0 (closed) to 20 (up) that moves by 1 per
 * tick, so a lid that turns back in the middle goes from where it is. Immutable.
 *
 * @param up whether the lid moves up or is up
 * @param flipGameTime the game tick of the last change of {@code up}
 * @param ticksAtFlip the count at that tick, 0 to 20
 */
public record LidLift(boolean up, long flipGameTime, float ticksAtFlip) {
    /** The ticks of a full move, up or down. */
    public static final int TICKS = 20;

    /** The height of the lid that is fully up, in model pixels. */
    public static final float LIFT_PX = 16.0F;

    /** A lid that is closed and at rest. */
    public static final LidLift DOWN = settled(false);

    /** The three values that the server sends at a change. A count outside 0 to 20 is an error. */
    public static final Codec<LidLift> CODEC =
            RecordCodecBuilder.create(instance ->
                    instance.group(
                                    Codec.BOOL.fieldOf("up").forGetter(LidLift::up),
                                    Codec.LONG
                                            .fieldOf("flip_game_time")
                                            .forGetter(LidLift::flipGameTime),
                                    Codec.floatRange(0, TICKS)
                                            .fieldOf("ticks_at_flip")
                                            .forGetter(LidLift::ticksAtFlip))
                            .apply(instance, LidLift::new));

    /**
     * Checks the count.
     *
     * @throws IllegalArgumentException if {@code ticksAtFlip} is outside 0 to 20
     */
    public LidLift {
        // Written as "not inside" so that NaN fails too.
        if (!(ticksAtFlip >= 0 && ticksAtFlip <= TICKS)) {
            throw new IllegalArgumentException("lid count " + ticksAtFlip + " is outside 0 to 20");
        }
    }

    /** Returns a lid at rest at its upper or lower end. */
    public static LidLift settled(boolean up) {
        return new LidLift(up, 0, up ? TICKS : 0);
    }

    /**
     * Returns the count at this frame, 0 to 20. A time before the change counts as the change, so a
     * client whose clock is behind sees the lid where it started.
     */
    public float ticks(long gameTime, float partialTick) {
        float elapsed = gameTime < flipGameTime ? 0 : (gameTime - flipGameTime) + partialTick;
        return Math.clamp(up ? ticksAtFlip + elapsed : ticksAtFlip - elapsed, 0.0F, (float) TICKS);
    }

    /** Returns the height of the lid at this frame in model pixels: slow at both ends. */
    public float heightPx(long gameTime, float partialTick) {
        double share = ticks(gameTime, partialTick) / TICKS;
        return (float) ((Math.sin(Math.PI * (share - 0.5)) * 0.5 + 0.5) * LIFT_PX);
    }

    /** Turns the lid from where it is at this tick. The same direction gives the same object. */
    public LidLift flipped(boolean nowUp, long gameTime) {
        return nowUp == up ? this : new LidLift(nowUp, gameTime, ticks(gameTime, 0));
    }

    /** Returns the same move with a later start. */
    public LidLift delayed(long ticks) {
        return new LidLift(up, flipGameTime + ticks, ticksAtFlip);
    }

    /** Returns whether the lid has not reached its end at this tick. */
    public boolean moving(long gameTime) {
        return ticks(gameTime, 0) != (up ? TICKS : 0);
    }
}
