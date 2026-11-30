package net.dumbcode.projectnublar.machine;

import java.util.function.Supplier;
import net.minecraft.sounds.SoundEvent;
import org.jetbrains.annotations.Nullable;

/**
 * The sounds of one machine's work loop. A null sound plays nothing. The suppliers are read when
 * a sound plays, after registration.
 *
 * @param start     plays when the machine starts to work
 * @param loop      plays on the client, again and again, while the machine works
 * @param finished  plays each time a task finishes
 * @param powerDown plays when the machine loses power
 */
public record MachineSounds(@Nullable Supplier<SoundEvent> start,
        @Nullable Supplier<SoundEvent> loop, @Nullable Supplier<SoundEvent> finished,
        @Nullable Supplier<SoundEvent> powerDown) {
    /** A machine that plays no work sounds. */
    public static final MachineSounds NONE = new MachineSounds(null, null, null, null);
}
