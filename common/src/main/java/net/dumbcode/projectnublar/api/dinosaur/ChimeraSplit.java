package net.dumbcode.projectnublar.api.dinosaur;

import java.util.Locale;
import net.minecraft.util.StringRepresentable;

/** How the two halves of a chimera divide its body. */
public enum ChimeraSplit implements StringRepresentable {
    /** One half is the left side, the other one the right side. */
    NOSE_TO_TAIL,
    /** One half is the front, the other one the back. */
    ACROSS,
    /** The halves meet at a slant; the animal rolls the angle. */
    SLANTED,
    /** Large blocks of both halves all over the body. */
    PATCHWORK;

    /** The saved form: the lower-case name. */
    public static final EnumCodec<ChimeraSplit> CODEC =
            StringRepresentable.fromEnum(ChimeraSplit::values);

    private final String serializedName = name().toLowerCase(Locale.ROOT);

    @Override
    public String getSerializedName() {
        return serializedName;
    }
}
