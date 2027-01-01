package net.dumbcode.projectnublar.api.dinosaur;

import java.util.Locale;
import net.minecraft.util.StringRepresentable;

/**
 * The odd behaviour that a risky genome can give an animal at hatch. F1.5 stores and names it. F2.3
 * gives a flipped day and night and a more aggressive animal their effects; those of the other two
 * land with F2.5 and F2.10.
 */
public enum RiskBehaviour implements StringRepresentable {
    /** No odd behaviour. */
    NONE,
    /** The animal stresses more easily. */
    STRESSES_EASILY,
    /** The animal is awake at night and sleeps by day. */
    FLIPPED_DAY_NIGHT,
    /** The animal keeps away from a group. */
    LONER,
    /** The animal is more aggressive. */
    MORE_AGGRESSIVE;

    /** The saved form: the lower-case name. */
    public static final EnumCodec<RiskBehaviour> CODEC =
            StringRepresentable.fromEnum(RiskBehaviour::values);

    private final String serializedName = name().toLowerCase(Locale.ROOT);

    @Override
    public String getSerializedName() {
        return serializedName;
    }
}
