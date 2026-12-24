package net.dumbcode.projectnublar.api.dinosaur;

import java.util.Locale;
import net.minecraft.util.StringRepresentable;

/**
 * How often a pigment condition comes in a lab clone. The constants stand from the most common one
 * to the rarest one. The config holds the chances of each tier.
 */
public enum PigmentTier implements StringRepresentable {
    /** The conditions that a park sees first. */
    COMMON,
    /** Less often than a common condition. */
    UNCOMMON,
    /** Seldom. */
    RARE,
    /** The rarest condition. */
    VERY_RARE;

    /** The saved form: the lower-case name. */
    public static final EnumCodec<PigmentTier> CODEC =
            StringRepresentable.fromEnum(PigmentTier::values);

    private final String serializedName = name().toLowerCase(Locale.ROOT);

    /** Returns true if a condition of this tier comes less often than one of {@code other}. */
    boolean isRarerThan(PigmentTier other) {
        return compareTo(other) > 0;
    }

    @Override
    public String getSerializedName() {
        return serializedName;
    }
}
