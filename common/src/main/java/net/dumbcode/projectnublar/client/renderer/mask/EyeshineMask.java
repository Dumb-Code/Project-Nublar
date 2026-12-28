package net.dumbcode.projectnublar.client.renderer.mask;

import java.util.BitSet;
import java.util.HashSet;
import java.util.Set;
import java.util.function.IntPredicate;

/**
 * The eyeshine of one model and sex: the eyes of the animal in the shine colour of its species,
 * with a darker pupil and a white highlight, and the bones that carry the eyes.
 *
 * <p>The eyeshine pass draws the eye bones only: other bones can have faces on the same texels (the
 * forehead of the Velociraptor). Paint of the eyes layer that is no eye does not shine: texels on
 * no face of the model, and a patch on a bone that has little of the iris. Immutable.
 */
public final class EyeshineMask {
    /** An eye bone starts with this word, in a model that has bones of their own for the eyes. */
    private static final String EYE_BONE = "eye";

    /**
     * In a model with no such bone, a bone carries an eye when at least one part in this many of
     * the iris texels lies on it (guess). Two eyes on two bones have a half each. The patch on the
     * jaw of the Sorna Brachiosaurus has one part in 17.
     */
    private static final int IRIS_PARTS = 4;

    /**
     * A painted texel is pupil when its brightest channel is no higher than this, as in the pigment
     * tables. A pupil need not be black: that of the male Dilophosaurus is a dark violet.
     */
    private static final int PUPIL_MAX = 44;

    /** A painted texel is highlight when its darkest channel is no lower than this. */
    private static final int HIGHLIGHT_MIN = 220;

    private static final int OPAQUE = 0xFF << 24;
    private static final int WHITE = 0xFFFFFFFF;

    private final SparseLayer texels;
    private final Set<String> bones;
    private final Occupancy leftEye;
    private final Occupancy rightEye;

    private EyeshineMask(
            SparseLayer texels, Set<String> bones, Occupancy leftEye, Occupancy rightEye) {
        this.texels = texels;
        this.bones = bones;
        this.leftEye = leftEye;
        this.rightEye = rightEye;
    }

    /**
     * Makes the eyeshine from the eyes layer of a model.
     *
     * @param eyes the texels of the eyes layer
     * @param surface the faces of the model that the layer is painted for, with a skin of its size
     * @param colour the shine colour of the species as RGB
     * @param pupil how bright the pupil shines, as a part of the colour from 0 to 1
     * @return the eyeshine
     * @throws IllegalArgumentException if the layer has another size than the skin of the model, or
     *     {@code pupil} is outside 0 to 1
     */
    public static EyeshineMask eyeshine(
            SparseLayer eyes, ModelSurface surface, int colour, double pupil) {
        int size = surface.textureSize();
        if (eyes.width() != size || eyes.height() != size) {
            throw new IllegalArgumentException(
                    "An eyes layer of %d x %d texels does not fit a skin of %d x %d"
                            .formatted(eyes.width(), eyes.height(), size, size));
        }
        if (!(pupil >= 0 && pupil <= 1)) {
            throw new IllegalArgumentException("The pupil is " + pupil + ", not 0 to 1");
        }

        int[] shine = new int[size * size];
        int iris = OPAQUE | colour;
        int dark = OPAQUE | darker(colour, pupil);
        for (int i = 0; i < eyes.size(); i++) {
            int painted = eyes.argb(i);
            shine[eyes.index(i)] = isPupil(painted) ? dark : isHighlight(painted) ? WHITE : iris;
        }

        Occupancy painted = Occupancy.of(shine, size, size);
        Set<String> bones = eyeBones(surface, eyes, painted);
        // With eye bones only paint off the model goes: the pass draws no other bone anyway.
        boolean hasEyeBones = bones.stream().anyMatch(EyeshineMask::isEyeBone);
        IntPredicate shines =
                hasEyeBones ? surface::covers : Occupancy.ofBones(surface, bones)::contains;
        for (int i = 0; i < eyes.size(); i++) {
            if (!shines.test(eyes.index(i))) {
                shine[eyes.index(i)] = 0;
            }
        }
        return new EyeshineMask(
                SparseLayer.of(shine, size, size),
                bones,
                side(surface, painted, bones, true),
                side(surface, painted, bones, false));
    }

    /**
     * Returns whether a painted texel of an eyes layer is iris: the part of an eye that takes
     * another colour, while the pupil and the highlight stay.
     *
     * @param argb the painted texel as ARGB
     * @return whether it is neither pupil nor highlight
     */
    public static boolean isIris(int argb) {
        return !isPupil(argb) && !isHighlight(argb);
    }

    /**
     * Returns the texels that shine, all opaque. Every other texel of the texture is fully clear.
     *
     * @return the texels in their shine colours
     */
    public SparseLayer texels() {
        return texels;
    }

    /**
     * Returns the bones that the eyeshine pass draws: those whose name starts with {@code eye} and
     * that show an eye texel, or, in a model with none, every bone that shows at least a quarter of
     * the iris.
     *
     * @return the names of the bones, unmodifiable; empty when no face shows an eye texel
     */
    public Set<String> bones() {
        return bones;
    }

    /**
     * Returns the eye texels of one side of the animal, by their place on the faces of the eye
     * bones. So it also parts the eyes of a model with no bone per eye.
     *
     * @param left whether to return the animal's own left eye, else its right eye
     * @return the texels of that eye
     */
    public Occupancy eyeTexels(boolean left) {
        return left ? leftEye : rightEye;
    }

    private static Set<String> eyeBones(ModelSurface surface, SparseLayer eyes, Occupancy painted) {
        Set<String> all = new HashSet<>();
        Set<String> named = new HashSet<>();
        for (ModelSurface.Face face : surface.faces()) {
            if (painted.anyOn(face, surface.textureSize())) {
                all.add(face.bone());
                if (isEyeBone(face.bone())) {
                    named.add(face.bone());
                }
            }
        }
        if (!named.isEmpty()) {
            return Set.copyOf(named);
        }
        int iris = irisOn(eyes, surface::covers);
        all.removeIf(bone ->
                IRIS_PARTS * irisOn(eyes, Occupancy.ofBones(surface, Set.of(bone))::contains)
                        < iris);
        return Set.copyOf(all);
    }

    private static boolean isEyeBone(String bone) {
        return bone.startsWith(EYE_BONE);
    }

    /** Counts the iris texels of an eyes layer that lie on some faces. */
    private static int irisOn(SparseLayer eyes, IntPredicate faces) {
        int count = 0;
        for (int i = 0; i < eyes.size(); i++) {
            if (isIris(eyes.argb(i)) && faces.test(eyes.index(i))) {
                count++;
            }
        }
        return count;
    }

    /** The painted texels whose place on a face of the eye bones is on one side of the animal. */
    private static Occupancy side(
            ModelSurface surface, Occupancy painted, Set<String> bones, boolean left) {
        int size = surface.textureSize();
        BitSet found = new BitSet(size * size);
        for (ModelSurface.Face face : surface.faces()) {
            if (!bones.contains(face.bone())) {
                continue;
            }
            int firstColumn = Math.max(0, face.left());
            int endColumn = Math.min(size, face.right());
            int endRow = Math.min(size, face.bottom());
            for (int v = Math.max(0, face.top()); v < endRow; v++) {
                for (int u = firstColumn; u < endColumn; u++) {
                    int index = v * size + u;
                    if (painted.contains(index) && isLeft(face, u, v) == left) {
                        found.set(index);
                    }
                }
            }
        }
        return new Occupancy(size, size, found);
    }

    /**
     * Whether the middle of a texel of a face lies left of the model's middle plane, x = 0. The
     * animal looks toward -z, so its left is -x.
     */
    private static boolean isLeft(ModelSurface.Face face, int u, int v) {
        return face.at(0, u + 0.5, v + 0.5) < 0;
    }

    private static boolean isPupil(int argb) {
        return Math.max(red(argb), Math.max(green(argb), blue(argb))) <= PUPIL_MAX;
    }

    private static boolean isHighlight(int argb) {
        return Math.min(red(argb), Math.min(green(argb), blue(argb))) >= HIGHLIGHT_MIN;
    }

    private static int darker(int colour, double part) {
        return (int) Math.round(red(colour) * part) << 16
                | (int) Math.round(green(colour) * part) << 8
                | (int) Math.round(blue(colour) * part);
    }

    private static int red(int argb) {
        return argb >> 16 & 0xFF;
    }

    private static int green(int argb) {
        return argb >> 8 & 0xFF;
    }

    private static int blue(int argb) {
        return argb & 0xFF;
    }
}
