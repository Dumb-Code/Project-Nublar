package net.dumbcode.projectnublar.api.dinosaur;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.dumbcode.projectnublar.api.util.WholeNumber;

/**
 * One daily sleep window in day ticks. A window never crosses 24,000; none of the backlog's
 * windows needs it.
 *
 * @param start the first day tick asleep
 * @param end   the first day tick awake again
 */
public record SleepWindow(int start, int end) {
    /** Ticks in one Minecraft day. */
    public static final int DAY_TICKS = 24000;
    /** Backlog F2.0: a diurnal species sleeps 16,000 to 24,000. */
    public static final SleepWindow DIURNAL = new SleepWindow(16000, DAY_TICKS);
    /** Backlog F2.0: a nocturnal species sleeps 4,000 to 12,000 (10:00 to 18:00, 8 hours). */
    public static final SleepWindow NOCTURNAL = new SleepWindow(4000, 12000);

    /**
     * A day tick from 0 to {@link #DAY_TICKS}: a whole number, so {@code 12.5} is an error that
     * names it, not 12 ({@code Codec.intRange} would cut it).
     */
    private static final Codec<Integer> DAY_TICK = WholeNumber.CODEC.validate(
            tick -> tick >= 0 && tick <= DAY_TICKS
                    ? DataResult.success(tick)
                    : DataResult.error(
                            () -> "Not a day tick from 0 to " + DAY_TICKS + ": " + tick));

    /**
     * The keys of one window, with no check of the order of its ends. For
     * {@link SpeciesData#NESTED_CODECS} and {@link #CODEC}.
     */
    static final MapCodec<SleepWindow> MAP_CODEC = RecordCodecBuilder.mapCodec(
            instance -> instance.group(
                    DAY_TICK.fieldOf("start").forGetter(SleepWindow::start),
                    DAY_TICK.fieldOf("end").forGetter(SleepWindow::end)
            ).apply(instance, SleepWindow::new));

    /**
     * The config and save form, {@code {"start": 16000, "end": 21000}}; a window must not be
     * empty.
     */
    public static final Codec<SleepWindow> CODEC = MAP_CODEC.codec().validate(
            window -> window.start < window.end
                    ? DataResult.success(window)
                    : DataResult.error(
                            () -> "A sleep window must start before it ends: " + window));

    boolean contains(int dayTick) {
        return this.start <= dayTick && dayTick < this.end;
    }
}
