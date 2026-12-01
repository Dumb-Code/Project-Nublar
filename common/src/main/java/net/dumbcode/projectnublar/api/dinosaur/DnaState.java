package net.dumbcode.projectnublar.api.dinosaur;

import java.util.Locale;
import net.minecraft.util.StringRepresentable;

/** The identification or synthesis state of a DNA sample. */
public enum DnaState implements StringRepresentable {
    UNIDENTIFIED, IDENTIFIED, FULL;

    private static final EnumCodec<DnaState> NAMES = StringRepresentable.fromEnum(DnaState::values);

    private final String serializedName = name().toLowerCase(Locale.ROOT);

    @Override
    public String getSerializedName() {
        return serializedName;
    }

    /** Returns the state, defaulting to identified for an unknown name. */
    public static DnaState byName(String name) {
        return NAMES.byName(name, IDENTIFIED);
    }
}
