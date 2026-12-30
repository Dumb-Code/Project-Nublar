package net.dumbcode.projectnublar.api.fossil;

import java.util.Arrays;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import net.minecraft.util.StringRepresentable;
import org.jetbrains.annotations.Nullable;

/** A fossil bone, its stable saved name and its overlay art. */
public enum FossilPiece implements StringRepresentable {
    BIPEDAL_LEG("bipedal_leg", "common/biped", "leg"),
    BIPEDAL_CLAW_LEG("bipedal_claw_leg", "common/biped", "claw_leg"),
    BIPEDAL_ARM("bipedal_arm", "common/biped", "arm"),
    QUADRUPED_LEG("quadruped_leg", "common/quadruped", "leg"),
    NECK("neck", "common/generic", "neck"),
    RIBCAGE("ribcage", "common/generic", "ribcage"),
    TAIL("tail", "common/generic", "tail"),
    SAUROPOD_NECK("sauropod_neck", "common/sauropod", "neck"),
    TYRANNOSAURUS_FOOT("tyrannosaurus_foot", "tyrannosaurus_rex", "foot"),
    TYRANNOSAURUS_HAND("tyrannosaurus_hand", "tyrannosaurus_rex", "hand"),
    TYRANNOSAURUS_PELVIS("tyrannosaurus_pelvis", "tyrannosaurus_rex", "pelvis"),
    TYRANNOSAURUS_SKULL("tyrannosaurus_skull", "tyrannosaurus_rex", "skull"),
    PELVIS("pelvis", "common/generic", "pelvis"),
    VELOCIRAPTOR_SKULL("velociraptor_skull", "velociraptor", "skull"),
    DILOPHOSAURUS_SKULL("dilophosaurus_skull", "dilophosaurus", "skull"),
    TRICERATOPS_SKULL("triceratops_skull", "triceratops", "skull"),
    BRACHIOSAURUS_SKULL("brachiosaurus_skull", "brachiosaurus", "skull"),
    GALLIMIMUS_SKULL("gallimimus_skull", "gallimimus", "skull"),
    PARASAUROLOPHUS_SKULL("parasaurolophus_skull", "parasaurolophus", "skull");

    private static final Map<String, FossilPiece> BY_NAME = Arrays.stream(values())
            .collect(Collectors.toUnmodifiableMap(FossilPiece::getSerializedName,
                    Function.identity()));
    private static final Set<FossilPiece> SPECIAL = Set.of(TYRANNOSAURUS_SKULL, VELOCIRAPTOR_SKULL,
            DILOPHOSAURUS_SKULL, TRICERATOPS_SKULL, BRACHIOSAURUS_SKULL, GALLIMIMUS_SKULL,
            PARASAUROLOPHUS_SKULL);

    private final String serializedName;
    private final String folder;
    private final String displayName;

    FossilPiece(String serializedName, String folder, String displayName) {
        this.serializedName = serializedName;
        this.folder = folder;
        this.displayName = displayName;
    }

    @Override
    public String getSerializedName() {
        return serializedName;
    }

    /** Returns the piece's folder under the fossil overlay texture directory. */
    public String folder() {
        return folder;
    }

    /** Returns the readable name used to generate the English translation. */
    public String displayName() {
        return displayName;
    }

    /** Returns whether this bone is a special piece. */
    public boolean special() {
        return SPECIAL.contains(this);
    }

    /** Returns the overlay texture path for the given quality. */
    public String texturePath(Quality quality) {
        return "block/fossil_overlay/" + folder + "/" + quality.artFolder() + "/" + serializedName;
    }

    /** Returns the piece with this saved name, or null for an unknown or removed name. */
    public static @Nullable FossilPiece byName(String name) {
        return name == null ? null : BY_NAME.get(name);
    }
}
