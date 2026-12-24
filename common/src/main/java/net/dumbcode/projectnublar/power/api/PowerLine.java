package net.dumbcode.projectnublar.power.api;

import com.mojang.serialization.Codec;
import net.minecraft.util.StringRepresentable;

/** The combined state of the Nublar power lines at one endpoint. */
public enum PowerLine implements StringRepresentable {
    /** No Nublar line reaches the endpoint. Another cable can still supply it. */
    NONE("none"),
    /** At least one line reaches the endpoint and none gives power. */
    DARK("dark"),
    /** At least one line gives power. */
    LIT("lit");

    /** Saves the name of the last state that the networks reported. */
    public static final Codec<PowerLine> CODEC = StringRepresentable.fromEnum(PowerLine::values);

    private final String name;

    PowerLine(String name) {
        this.name = name;
    }

    @Override
    public String getSerializedName() {
        return name;
    }
}
