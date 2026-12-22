package net.dumbcode.projectnublar.api.dinosaur;

import java.util.Optional;
import java.util.Set;
import net.dumbcode.projectnublar.Constants;
import net.minecraft.resources.Identifier;

/** The five shared shell shapes and their item definitions. Immutable. */
public final class EggModels {
    /** The Brachiosaurus shell. */
    public static final Identifier ROUND = Constants.modLoc("round");

    /** The Tyrannosaurus shell. */
    public static final Identifier TYRANNOSAURUS = Constants.modLoc("tyrannosaurus");

    /** The Triceratops shell. */
    public static final Identifier TALL_3 = Constants.modLoc("tall_3");

    /** The Gallimimus shell and the default for an unnamed model. */
    public static final Identifier NORMAL = Constants.modLoc("normal");

    /** The shared Velociraptor and Dilophosaurus shell. */
    public static final Identifier VELOCIRAPTOR = Constants.modLoc("velociraptor");

    private static final Set<Identifier> MODELS =
            Set.of(ROUND, TYRANNOSAURUS, TALL_3, NORMAL, VELOCIRAPTOR);

    private EggModels() {
        throw new AssertionError("No EggModels instances");
    }

    /** Returns the model ids accepted in species files. */
    public static Set<Identifier> all() {
        return MODELS;
    }

    /** Returns the named model or the normal shell when the key is absent. */
    public static Identifier orDefault(Optional<Identifier> named) {
        return named.orElse(NORMAL);
    }

    /**
     * Returns the height of the complete shell in model pixels, before the printer scales it.
     *
     * @throws IllegalArgumentException if the model is unknown
     */
    public static float heightPx(Identifier eggModel) {
        if (ROUND.equals(eggModel)) {
            return 6.4F;
        }
        if (TALL_3.equals(eggModel)) {
            return 9.9F;
        }
        if (NORMAL.equals(eggModel) || VELOCIRAPTOR.equals(eggModel)) {
            return 10.1F;
        }
        if (TYRANNOSAURUS.equals(eggModel)) {
            return 12.6F;
        }
        throw new IllegalArgumentException("Unknown egg model " + eggModel);
    }

    /** Returns the item definition that selects the stamp, cracks and broken shell. */
    public static Identifier itemModel(Identifier eggModel) {
        return Constants.modLoc("egg/" + eggModel.getPath());
    }

    /** Returns the shell-only item definition for particles. */
    public static Identifier shellItemModel(Identifier eggModel) {
        return Constants.modLoc("egg/" + eggModel.getPath() + "_shell");
    }
}
