package net.dumbcode.projectnublar.api.dinosaur;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;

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
     * The config and save form, {@code {"start": 16000, "end": 21000}}; a window must not be
     * empty.
     */
    public static final Codec<SleepWindow> CODEC = RecordCodecBuilder.<SleepWindow>create(
            instance -> instance.group(
                    Codec.intRange(0, DAY_TICKS).fieldOf("start").forGetter(SleepWindow::start),
                    Codec.intRange(0, DAY_TICKS).fieldOf("end").forGetter(SleepWindow::end)
            ).apply(instance, SleepWindow::new)).validate(window -> window.start < window.end
                    ? DataResult.success(window)
                    : DataResult.error(
                            () -> "A sleep window must start before it ends: " + window));

    boolean contains(int dayTick) {
        return this.start <= dayTick && dayTick < this.end;
    }
}
