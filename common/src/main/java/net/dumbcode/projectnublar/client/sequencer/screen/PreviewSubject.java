package net.dumbcode.projectnublar.client.sequencer.screen;

import net.minecraft.world.entity.EntityType;
import org.jetbrains.annotations.Nullable;

/**
 * What the Edit tab's preview ({@link EditPreview}, F1.5 Task 17) shows, and when it must show
 * again: the model, the drive and the censor value of its last show, the base dinosaur of the
 * animal that it made, and the animal's scale at its last fit. The preview starts a new subject
 * when the page hides and frees the animal, so the next show makes the animal again. Allocates
 * nothing. Client thread only.
 */
final class PreviewSubject {
    /** No censor value shown yet: every real value, 0 to 100, differs from it. */
    private static final int NO_CENSOR_VALUE = -1;

    private @Nullable Object model;
    private @Nullable Object drive;
    private int censorBelow = NO_CENSOR_VALUE;
    private @Nullable EntityType<?> base;
    private float scale = Float.NaN;

    /**
     * Returns true when the preview shows again, and keeps the values: a new model, a new drive or
     * a new censor value, also one that the server's config changes while the page is open. The
     * page makes a new model and the menu a new drive at each change, so they compare by identity.
     *
     * @param model the page's model of the candidate
     * @param drive the drive in the slot
     * @param censorBelow the value of {@code editing.preview_censor_below}
     */
    boolean showsAgain(Object model, Object drive, int censorBelow) {
        if (model == this.model && drive == this.drive && censorBelow == this.censorBelow) {
            return false;
        }
        this.model = model;
        this.drive = drive;
        this.censorBelow = censorBelow;
        return true;
    }

    /**
     * Returns true when the preview makes a new animal, and keeps the base: a base other than the
     * one of the animal that it made. The new animal needs a fit at any scale.
     *
     * @param base the candidate's base dinosaur, or null with none
     */
    boolean makesNewAnimal(@Nullable EntityType<?> base) {
        if (base == this.base) {
            return false;
        }
        this.base = base;
        this.scale = Float.NaN;
        return true;
    }

    /**
     * Returns true when the animal's scale differs from the one of the last fit, and keeps it: a
     * new genome, or a new gene table (a {@code /reload}) with the same genome.
     *
     * @param scale the animal's scale factor
     */
    boolean fitsAgain(float scale) {
        if (Float.compare(scale, this.scale) == 0) {
            return false;
        }
        this.scale = scale;
        return true;
    }

    /** Returns the base dinosaur of the animal that the preview made, or null with none. */
    @Nullable
    EntityType<?> base() {
        return this.base;
    }
}
