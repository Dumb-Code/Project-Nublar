package net.dumbcode.projectnublar.printer.rule;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * The immutable start of a change in the platform drop, needle travel or lid angle.
 *
 * @param active whether the part moves toward its active target
 * @param flipGameTime the game tick when the change started
 * @param valueAtFlip the value at that tick, in the same units as the target
 */
public record Blend(boolean active, long flipGameTime, float valueAtFlip) {
    /** The duration of each change, including a reversal. */
    public static final int TICKS = 10;

    /** A part at rest at zero. */
    public static final Blend REST = settled(false, 0);

    /** The three values the server sends at the start of a change. */
    public static final Codec<Blend> CODEC =
            RecordCodecBuilder.create(instance ->
                    instance.group(
                                    Codec.BOOL.fieldOf("active").forGetter(Blend::active),
                                    Codec.LONG
                                            .fieldOf("flip_game_time")
                                            .forGetter(Blend::flipGameTime),
                                    Codec.FLOAT
                                            .fieldOf("value_at_flip")
                                            .forGetter(Blend::valueAtFlip))
                            .apply(instance, Blend::new));

    /** Returns a blend that already follows its target at game tick zero. */
    public static Blend settled(boolean active, float value) {
        return new Blend(active, -TICKS, value);
    }

    /**
     * Returns the value at this frame. A client behind the flip sees the starting value. After ten
     * ticks the part follows its target exactly, even when that target moves.
     */
    public float value(float target, long gameTime, float partialTick) {
        if (gameTime < flipGameTime) {
            return valueAtFlip;
        }
        float elapsed = (gameTime - flipGameTime) + partialTick;
        if (elapsed >= TICKS) {
            return target;
        }
        return valueAtFlip + (target - valueAtFlip) * (elapsed / TICKS);
    }

    /** Starts a change from the current value only if the active flag changes. */
    public Blend flipped(boolean nowActive, long gameTime, float valueNow) {
        return nowActive == active ? this : restarted(nowActive, gameTime, valueNow);
    }

    /** Starts a new change even if a new print keeps the platform active. */
    public Blend restarted(boolean nowActive, long gameTime, float valueNow) {
        return new Blend(nowActive, gameTime, valueNow);
    }

    /** Returns whether the current tick is one of the ten ticks of the change. */
    public boolean moving(long gameTime) {
        return gameTime >= flipGameTime && gameTime - flipGameTime < TICKS;
    }
}
