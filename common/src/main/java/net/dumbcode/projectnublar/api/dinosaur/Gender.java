package net.dumbcode.projectnublar.api.dinosaur;

import java.util.Locale;
import net.minecraft.util.StringRepresentable;

/** The gender of a hatched animal: the result of the gender rule at hatch. */
public enum Gender implements StringRepresentable {
    /** A male animal. */
    MALE,
    /** A female animal. */
    FEMALE;

    /** The saved form: the lower-case name. */
    public static final EnumCodec<Gender> CODEC = StringRepresentable.fromEnum(Gender::values);

    private final String serializedName = name().toLowerCase(Locale.ROOT);

    @Override
    public String getSerializedName() {
        return serializedName;
    }
}
