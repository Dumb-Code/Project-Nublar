package net.dumbcode.projectnublar.api.dinosaur;

import java.util.Locale;
import java.util.Set;
import net.minecraft.util.StringRepresentable;

/**
 * A kind of biome that favours some pigment conditions: a clone with DNA from its fossils shows
 * them more often ({@link PigmentPull}). No condition is favoured by two classes.
 */
public enum PigmentClass implements StringRepresentable {
    /** Snowy places favour white animals. */
    WHITE(PigmentCondition.LEUCISTIC, PigmentCondition.ALBINO),
    /** Deep forests favour dark animals. */
    DARK(PigmentCondition.MELANISTIC, PigmentCondition.ABUNDANT),
    /** Red earth favours red animals. */
    RED(PigmentCondition.ERYTHRISTIC),
    /** Sand favours pale animals. */
    PALE(PigmentCondition.ISABELLINE, PigmentCondition.HYPOMELANISTIC),
    /** Wet places favour yellow and blue shifts. */
    SHIFTS(PigmentCondition.XANTHIC, PigmentCondition.AXANTHIC, PigmentCondition.CYAN);

    /** The saved form: the lower-case name. */
    public static final EnumCodec<PigmentClass> CODEC =
            StringRepresentable.fromEnum(PigmentClass::values);

    private final String serializedName = name().toLowerCase(Locale.ROOT);
    private final Set<PigmentCondition> favoured;

    PigmentClass(PigmentCondition... favoured) {
        this.favoured = Set.of(favoured);
    }

    /** Returns true if DNA from these biomes raises the chance of {@code condition}. */
    boolean favours(PigmentCondition condition) {
        return favoured.contains(condition);
    }

    @Override
    public String getSerializedName() {
        return serializedName;
    }
}
