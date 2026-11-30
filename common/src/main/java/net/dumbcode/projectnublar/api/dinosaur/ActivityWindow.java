package net.dumbcode.projectnublar.api.dinosaur;

import com.mojang.serialization.Codec;
import net.minecraft.util.StringRepresentable;

/**
 * When in the day a species sleeps (engineering backlog F2.4 {@code activity_window}, F2.0 "Sleep
 * windows"). It replaces the old {@code nocturnal} flag.
 */
public enum ActivityWindow implements StringRepresentable {
    /** Sleeps 16,000 to 24,000 (22:00 to 06:00). */
    DIURNAL("diurnal"),
    /** Sleeps 4,000 to 12,000 (10:00 to 18:00). */
    NOCTURNAL("nocturnal"),
    /** Sleeps in the species' own {@code sleep_windows}, several short sleeps a day. */
    CATHEMERAL("cathemeral");

    /** The config and save form: the lower-case name. */
    public static final Codec<ActivityWindow> CODEC =
            StringRepresentable.fromEnum(ActivityWindow::values);

    private final String name;

    ActivityWindow(String name) {
        this.name = name;
    }

    @Override
    public String getSerializedName() {
        return this.name;
    }
}
