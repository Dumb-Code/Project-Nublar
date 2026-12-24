package net.dumbcode.projectnublar.api.dinosaur;

import java.util.Locale;
import net.minecraft.util.StringRepresentable;

/** The shape of the white that vitiligo spreads over an animal. Each animal gets one. */
public enum VitiligoPattern implements StringRepresentable {
    /** A wide field of light frosting, with a few white clusters on the head and the neck. */
    FROSTING(PatchRanges.FROSTING),
    /** White rings round the eyes and a white muzzle, with pale patches that spread backward. */
    FACE_FIRST(PatchRanges.FACE_FIRST);

    /** The saved form: the lower-case name. */
    public static final EnumCodec<VitiligoPattern> CODEC =
            StringRepresentable.fromEnum(VitiligoPattern::values);

    private final String serializedName = name().toLowerCase(Locale.ROOT);
    private final PatchRanges ranges;

    VitiligoPattern(PatchRanges ranges) {
        this.ranges = ranges;
    }

    /** Returns the ranges that an animal's seed count and coverage are rolled in. */
    public PatchRanges ranges() {
        return ranges;
    }

    @Override
    public String getSerializedName() {
        return serializedName;
    }
}
