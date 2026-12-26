package net.dumbcode.projectnublar.client.renderer.detail;

import com.geckolib.animation.state.BoneSnapshot;
import java.util.Arrays;
import org.jspecify.annotations.Nullable;

/**
 * The last pose of one animal, so a far animal can hold it for a few frames.
 *
 * <p>It keeps nine numbers for each bone of one model, by the bone's index: scale, translation and
 * rotation. It copies values and never keeps a {@link BoneSnapshot}, because all animals of a model
 * share its bones. Not thread-safe: one thread at a time uses an instance.
 */
public final class PoseStore {
    /** Scale, translation and rotation, each on three axes. */
    private static final int VALUES_PER_BONE = 9;

    private @Nullable Object model;
    private float[] values = {};
    private boolean[] stored = {};
    private boolean empty = true;

    /** Creates a store with no pose. */
    public PoseStore() {}

    /**
     * Gets the store ready for a model. The pose stays when the model and its bone count are those
     * of the last call; otherwise it is cleared. Call it before {@link #store} and {@link #load}.
     *
     * @param model the baked model that the animal draws. It is compared by identity, so the new
     *     model of a resource reload also clears the pose
     * @param bones the number of bones of the model
     */
    public void begin(Object model, int bones) {
        if (model == this.model && bones == stored.length) {
            return;
        }
        if (bones == stored.length) {
            Arrays.fill(stored, false);
        } else {
            values = new float[bones * VALUES_PER_BONE];
            stored = new boolean[bones];
        }
        this.model = model;
        empty = true;
    }

    /**
     * Copies the values of a bone into the store.
     *
     * @param bone the bone's index in the model of the last {@link #begin}
     * @param from the bone's present values
     * @throws IndexOutOfBoundsException if the model has no bone of this index
     */
    public void store(int bone, BoneSnapshot from) {
        stored[bone] = true;
        empty = false;
        int first = bone * VALUES_PER_BONE;
        values[first] = from.getScaleX();
        values[first + 1] = from.getScaleY();
        values[first + 2] = from.getScaleZ();
        values[first + 3] = from.getTranslateX();
        values[first + 4] = from.getTranslateY();
        values[first + 5] = from.getTranslateZ();
        values[first + 6] = from.getRotX();
        values[first + 7] = from.getRotY();
        values[first + 8] = from.getRotZ();
    }

    /**
     * Tells if a pose is stored for a bone.
     *
     * @param bone the bone's index in the model of the last {@link #begin}
     */
    public boolean has(int bone) {
        return bone < stored.length && stored[bone];
    }

    /**
     * Copies the stored values of a bone into a snapshot.
     *
     * @param bone the bone's index in the model of the last {@link #begin}
     * @param into the snapshot that takes the values; it stays as it is when nothing is stored
     * @return {@code false} when nothing is stored for this bone
     */
    public boolean load(int bone, BoneSnapshot into) {
        if (!has(bone)) {
            return false;
        }
        int first = bone * VALUES_PER_BONE;
        into.setScale(values[first], values[first + 1], values[first + 2]);
        into.setTranslation(values[first + 3], values[first + 4], values[first + 5]);
        into.setRotation(values[first + 6], values[first + 7], values[first + 8]);
        return true;
    }

    /** Tells if no bone is stored for the present model. */
    public boolean isEmpty() {
        return empty;
    }
}
