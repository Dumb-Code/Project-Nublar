package net.dumbcode.projectnublar.api.dinosaur;

import java.util.Locale;
import net.minecraft.util.StringRepresentable;
import org.jetbrains.annotations.Nullable;

/** The origin of a DNA sample. */
public enum DnaSource implements StringRepresentable {
    FOSSIL, AMBER, SYRINGE, REMAINS, EGG;

    private static final EnumCodec<DnaSource> NAMES =
            StringRepresentable.fromEnum(DnaSource::values);

    private final String serializedName = name().toLowerCase(Locale.ROOT);

    @Override
    public String getSerializedName() {
        return serializedName;
    }

    /** Returns the source, or null for an unknown name. */
    public static @Nullable DnaSource byName(String name) {
        return NAMES.byName(name);
    }
}
