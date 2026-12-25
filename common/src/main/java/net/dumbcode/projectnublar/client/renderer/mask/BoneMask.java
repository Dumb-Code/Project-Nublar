package net.dumbcode.projectnublar.client.renderer.mask;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Which bones of a model a masked pass draws, so that a glow or an eyelid costs only the few cubes
 * that it shows on.
 *
 * <p>A pass goes down the bones by {@link #walks} and draws the cubes of a bone by {@link #draws}:
 * a clear bone with a drawing bone below it is passed through. A mask with no drawing bone {@link
 * #isBad() is bad}, and its pass draws the whole model. Both questions make no garbage. Immutable.
 */
public final class BoneMask {
    private final Set<String> drawn;
    private final Set<String> walked;

    private BoneMask(Set<String> drawn, Map<String, String> parentOfBone) {
        this.drawn = Set.copyOf(drawn);
        this.walked = Set.copyOf(withAncestors(this.drawn, parentOfBone));
    }

    /**
     * Returns the mask of a texture: every bone with a cube face that holds a texel of it.
     *
     * @param surface the faces of the model
     * @param texels the texels of the texture that are not fully clear
     * @return the mask; it {@link #isBad() is bad} when no face holds a texel
     */
    public static BoneMask scan(ModelSurface surface, Occupancy texels) {
        Set<String> drawn = new HashSet<>();
        for (ModelSurface.Face face : surface.faces()) {
            if (!drawn.contains(face.bone()) && texels.anyOn(face, surface.textureSize())) {
                drawn.add(face.bone());
            }
        }
        return new BoneMask(drawn, surface.parentOfBone());
    }

    /**
     * Returns the mask of some named bones: the way to draw an eye bone alone when a bone beside it
     * has faces on the same texels.
     *
     * @param surface the faces of the model
     * @param bones the names of the bones to draw; a name with no face in the model adds nothing
     * @return the mask; it {@link #isBad() is bad} when no named bone has a face
     */
    public static BoneMask ofBones(ModelSurface surface, Set<String> bones) {
        Set<String> drawn = new HashSet<>();
        for (ModelSurface.Face face : surface.faces()) {
            if (bones.contains(face.bone())) {
                drawn.add(face.bone());
            }
        }
        return new BoneMask(drawn, surface.parentOfBone());
    }

    /**
     * Returns whether the pass draws the cubes of a bone.
     *
     * @param bone the name of the bone
     * @return whether a cube of this bone itself shows the mask
     */
    public boolean draws(String bone) {
        return drawn.contains(bone);
    }

    /**
     * Returns whether the pass goes into a bone and on to its children.
     *
     * @param bone the name of the bone
     * @return whether this bone or a bone below it draws
     */
    public boolean walks(String bone) {
        return walked.contains(bone);
    }

    /**
     * Returns whether the mask fits no bone of the model. The pass then draws the whole model and
     * logs one notice.
     *
     * @return whether no bone draws
     */
    public boolean isBad() {
        return drawn.isEmpty();
    }

    /** The bones and all bones above them. A bone that is in already ends the climb. */
    private static Set<String> withAncestors(Set<String> bones, Map<String, String> parentOfBone) {
        Set<String> found = new HashSet<>();
        for (String bone : bones) {
            String next = bone;
            while (next != null && found.add(next)) {
                next = parentOfBone.get(next);
            }
        }
        return found;
    }
}
