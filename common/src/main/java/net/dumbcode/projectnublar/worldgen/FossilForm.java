package net.dumbcode.projectnublar.worldgen;

import com.mojang.serialization.Codec;
import java.util.Locale;
import net.minecraft.util.StringRepresentable;

/** The three fossil vein forms used by configured features and the common config. */
public enum FossilForm implements StringRepresentable {
    SINGLE_ORE, SMALL_CLUSTER, SKELETON_CLUSTER;

    public static final Codec<FossilForm> CODEC = StringRepresentable.fromEnum(FossilForm::values);
    private final String name = name().toLowerCase(Locale.ROOT);

    /** Returns whether a vein draws from one animal's limited piece counts. */
    public boolean skeleton() {
        return this == SKELETON_CLUSTER;
    }

    /** Returns this form's key in the vein size and ore rarity settings. */
    public String configKey() {
        return name;
    }

    @Override
    public String getSerializedName() {
        return name;
    }
}
