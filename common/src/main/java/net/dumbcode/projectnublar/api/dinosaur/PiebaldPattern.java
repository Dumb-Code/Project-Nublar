package net.dumbcode.projectnublar.api.dinosaur;

import java.util.Locale;
import net.minecraft.util.StringRepresentable;

/** The shape of the white patches of a piebald animal. Each animal rolls one. */
public enum PiebaldPattern implements StringRepresentable {
    /** White feet, belly, face and tail tip; dark islands stay on the back and the flanks. */
    EXTREMITIES(PatchRanges.EXTREMITIES),
    /** Sharp white splashes and streaks on a dark body, with a half-pale ring round each. */
    SPLASHES(PatchRanges.SPLASHES),
    /** A mostly white body with round dark spots. */
    ROUNDED_SPOTS(PatchRanges.ROUNDED_SPOTS),
    /** White that many small dark marks break up. */
    MOTTLED(PatchRanges.MOTTLED);

    /** The saved form: the lower-case name. */
    public static final EnumCodec<PiebaldPattern> CODEC =
            StringRepresentable.fromEnum(PiebaldPattern::values);

    private final String serializedName = name().toLowerCase(Locale.ROOT);
    private final PatchRanges ranges;

    PiebaldPattern(PatchRanges ranges) {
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
