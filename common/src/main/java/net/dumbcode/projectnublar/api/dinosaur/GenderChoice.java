package net.dumbcode.projectnublar.api.dinosaur;

import java.util.Locale;
import net.minecraft.util.StringRepresentable;

/**
 * The gender that the player picks for a genome in the Sequencer's Edit tab. The hatch roll turns
 * it into a {@link Gender}; whether the pick is sure depends on the drive's DNA of the base
 * dinosaur.
 */
public enum GenderChoice implements StringRepresentable {
    /** The player asks for a male. */
    MALE,
    /** The player asks for a female. */
    FEMALE,
    /** The player leaves the gender to chance. */
    RANDOM;

    /** The saved form: the lower-case name. */
    public static final EnumCodec<GenderChoice> CODEC =
            StringRepresentable.fromEnum(GenderChoice::values);

    private final String serializedName = name().toLowerCase(Locale.ROOT);

    @Override
    public String getSerializedName() {
        return serializedName;
    }
}
