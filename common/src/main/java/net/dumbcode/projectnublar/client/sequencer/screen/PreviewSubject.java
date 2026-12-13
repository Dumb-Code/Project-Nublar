package net.dumbcode.projectnublar.client.sequencer.screen;

import java.util.Objects;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import org.jetbrains.annotations.Nullable;

/**
 * The animal of the Edit tab's preview ({@link EditPreview}, F1.5 Task 17), and when it changes:
 * the model, the drive and the censor value of the last show, the base dinosaur and its animal, and
 * the animal's scale and size at the last fit. The preview shows again for a new model, drive or
 * censor value, gets a new animal for a new base, and fits again for a new scale, also one that a
 * new gene table gives the same genome. Hiding frees the animal, so the next show makes it again.
 * Allocates nothing while nothing changes. Client thread only.
 *
 * @param <A> the animal: a dinosaur in the game, a stand-in in tests
 */
final class PreviewSubject<A> {
    /** No censor value shown yet: every real value, 0 to 100, differs from it. */
    private static final int NO_CENSOR_VALUE = -1;

    private final Animals<A> animals;
    private @Nullable Object model;
    private @Nullable Object drive;
    private int censorBelow = NO_CENSOR_VALUE;
    private @Nullable EntityType<?> base;
    private @Nullable A animal;
    private float scale = Float.NaN;
    private EntityDimensions size = EntityDimensions.fixed(1, 1);

    /**
     * Makes a subject that shows nothing yet.
     *
     * @param animals makes the animals and reads their gene table and size
     */
    PreviewSubject(Animals<A> animals) {
        this.animals = Objects.requireNonNull(animals, "animals");
    }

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
     * Returns true when the preview gets a new animal, and makes it: a base other than the one of
     * the animal that it shows. The new animal needs a fit at any scale.
     *
     * @param base the candidate's base dinosaur, or null with none
     */
    boolean makesNewAnimal(@Nullable EntityType<?> base) {
        if (base == this.base) {
            return false;
        }
        this.base = base;
        this.animal = base == null ? null : this.animals.make(base);
        this.scale = Float.NaN;
        return true;
    }

    /**
     * Follows the gene table for the animal, and returns true when its scale differs from the one
     * of the last fit, with the new size in {@link #size}: a new genome, or a new gene table (a
     * {@code /reload}) with the same genome, which no tick of the preview's animal follows.
     */
    boolean followsGeneTable() {
        A shown = this.animal;
        if (shown == null) {
            return false;
        }
        float now = this.animals.followGeneTable(shown);
        if (Float.compare(now, this.scale) == 0) {
            return false;
        }
        this.scale = now;
        this.size = this.animals.size(shown, now);
        return true;
    }

    /** Frees the animal and forgets the last show: the page hides, and its next show makes both. */
    void hide() {
        this.model = null;
        this.drive = null;
        this.censorBelow = NO_CENSOR_VALUE;
        this.base = null;
        this.animal = null;
        this.scale = Float.NaN;
    }

    /** Returns the base dinosaur of the animal, or null with none. */
    @Nullable
    EntityType<?> base() {
        return this.base;
    }

    /** Returns the animal, or null with none. */
    @Nullable
    A animal() {
        return this.animal;
    }

    /** Returns the animal's turning circle and height in blocks at the last fit. */
    EntityDimensions size() {
        return this.size;
    }

    /**
     * How the subject makes its animals and reads their gene table and size.
     *
     * @param <A> the animal
     */
    interface Animals<A> {
        /** Makes the animal of a base dinosaur on the client, or returns null with none. */
        @Nullable
        A make(EntityType<?> base);

        /** Rebuilds the animal's gene factors when the gene table changed; returns its scale. */
        float followGeneTable(A animal);

        /** Returns the animal's turning circle and height in blocks at a scale. */
        EntityDimensions size(A animal, float scale);
    }
}
