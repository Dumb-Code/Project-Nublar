package net.dumbcode.projectnublar.api.dinosaur;

import java.util.Locale;
import net.minecraft.util.StringRepresentable;

/** The colour morph that a hatch rolled: it replaces the palette roll of the layer colours. */
public enum Morph implements StringRepresentable {
    /** No morph: the layers keep their palette colours. */
    NONE,
    /** A white animal with no dark pigment. */
    ALBINO,
    /** A dark animal. */
    MELANISTIC;

    /** The saved form: the lower-case name. */
    public static final EnumCodec<Morph> CODEC = StringRepresentable.fromEnum(Morph::values);

    private final String serializedName = name().toLowerCase(Locale.ROOT);

    @Override
    public String getSerializedName() {
        return serializedName;
    }
}
