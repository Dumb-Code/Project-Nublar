package net.dumbcode.projectnublar.api.fossil;

import java.util.Locale;
import net.minecraft.util.StringRepresentable;

/** Geological periods of the configured fossil column, oldest first. */
public enum DepthBand implements StringRepresentable {
    CARBONIFEROUS, JURASSIC, CRETACEOUS;

    private final String serializedName = name().toLowerCase(Locale.ROOT);

    @Override
    public String getSerializedName() {
        return serializedName;
    }
}
