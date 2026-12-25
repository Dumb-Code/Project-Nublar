package net.dumbcode.projectnublar.api.dinosaur;

import java.util.Locale;
import net.minecraft.util.StringRepresentable;

/** One of the two eyes of an animal, seen from the animal itself. */
public enum EyeSide implements StringRepresentable {
    /** The animal's left eye. */
    LEFT,
    /** The animal's right eye. */
    RIGHT;

    /** The saved form: the lower-case name. */
    public static final EnumCodec<EyeSide> CODEC = StringRepresentable.fromEnum(EyeSide::values);

    private final String serializedName = name().toLowerCase(Locale.ROOT);

    @Override
    public String getSerializedName() {
        return serializedName;
    }
}
