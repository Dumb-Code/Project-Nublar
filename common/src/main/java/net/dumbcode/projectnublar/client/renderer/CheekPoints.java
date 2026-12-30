package net.dumbcode.projectnublar.client.renderer;

import static java.util.Map.entry;

import java.util.Map;
import org.jetbrains.annotations.Nullable;

/**
 * Where the cheek skin of a model hangs ({@link CheekSkin}): four points, in units of the model
 * file. The lead set the ones of the shipped models by eye, so a change here is a change of the
 * approved look.
 *
 * <p>A new model needs no entry: {@link #forSize} gives it a cheek that fits the size of its mouth.
 * Add an entry when that one does not look right.
 *
 * @param jointIn how far inside the side of the jaw the skin starts, at the joint of the jaw
 * @param top where it ends on the upper lip
 * @param bottom where it ends on the lower lip
 * @param middle how far the middle of the open edge lies inside the straight line between the two
 *     lips, and how far before it; less than 0 for a bulge, and for an edge that is pulled back
 * @param lips how the edges meet the lips
 */
record CheekPoints(float jointIn, Point top, Point bottom, Point middle, Lips lips) {
    /**
     * By the name of the model file. The last three are not in the mod yet; a model that takes the
     * place of another one must bring its points along under the name that it gets.
     */
    private static final Map<String, CheekPoints> BY_MODEL =
            Map.ofEntries(
                    entry(
                            "tyrannosaurus_rex",
                            of(0.11F, 0.29F, 6.58F, 0, 6.88F, -0.1F, -0.92F, Lips.COVER)),
                    entry(
                            "tyrannosaurus_rex_male",
                            of(0.31F, 0.1F, 6.22F, 0.05F, 6.89F, -0.33F, -0.37F, Lips.COVER)),
                    entry("velociraptor", of(0, 0.29F, 3.87F, 0, 4.35F, 0, -0.46F, Lips.COVER)),
                    entry(
                            "velociraptor_sorna",
                            of(0, 0.19F, 4.55F, 0.19F, 4.55F, -0.13F, -0.5F, Lips.COVER)),
                    entry(
                            "dilophosaurus",
                            of(0.16F, 0.16F, 3.8F, 0.16F, 3.8F, 0, -0.42F, Lips.COVER)),
                    entry(
                            "triceratops",
                            of(0.23F, 0.23F, 9.91F, 0.23F, 9.45F, 0, -0.12F, Lips.COVER)),
                    entry("gallimimus", of(0, 0.14F, 0.96F, 0.1F, 0.99F, 0, -0.09F, Lips.MEET)),
                    entry(
                            "brachiosaurus",
                            of(0.22F, 0.21F, 1.72F, 0.23F, 1.88F, 0, -0.14F, Lips.MEET)),
                    entry(
                            "brachiosaurus_sorna",
                            of(0.14F, 0.14F, 1.8F, 0.09F, 1.95F, -0.06F, -0.11F, Lips.MEET)),
                    entry(
                            "parasaurolophus",
                            of(0.03F, 0.34F, 3.85F, 0.04F, 3.85F, 0, -0.3F, Lips.COVER)),
                    entry("brachiosaurus_v2", of(0, 0, 2.53F, 0, 2.48F, 0, -0.12F, Lips.MEET)),
                    entry(
                            "brachiosaurus_sorna_v2",
                            of(0.06F, 0.07F, 1.8F, 0.04F, 1.81F, 0, -0.12F, Lips.MEET)));

    /** The part of the mouth that the skin of a new model covers, from the joint to the snout. */
    private static final float DEFAULT_REACH = 0.36F;

    /** How far inside the jaw the skin of a new model hangs, as a part of the half width. */
    private static final float DEFAULT_IN = 0.05F;

    private static final float LEAST_IN = 0.03F;

    /** How far the open edge of a new model is pulled back, as a part of the length of the skin. */
    private static final float DEFAULT_NOTCH = 0.11F;

    /** How the edges of the skin meet the boxes of the lips. */
    enum Lips {
        /** The skin hangs inside the mouth, and the lips cover its edges. */
        COVER,

        /** The skin is the outer skin of the face, and ends where the lips begin. */
        MEET
    }

    /**
     * A point of the skin.
     *
     * @param in how far inside the side of the jaw
     * @param forward how far before the joint of the jaw
     */
    record Point(float in, float forward) {}

    private static CheekPoints of(
            float jointIn,
            float topIn,
            float topForward,
            float bottomIn,
            float bottomForward,
            float middleIn,
            float middleForward,
            Lips lips) {
        return new CheekPoints(
                jointIn,
                new Point(topIn, topForward),
                new Point(bottomIn, bottomForward),
                new Point(middleIn, middleForward),
                lips);
    }

    /**
     * Returns the points that were set for a model, or null for a model with none.
     *
     * @param model the name of the model file, such as {@code velociraptor}
     */
    static @Nullable CheekPoints of(String model) {
        return BY_MODEL.get(model);
    }

    /**
     * Returns the points for a model that has none of its own.
     *
     * @param halfWidth from the middle of the head to the side of the jaw, at the joint
     * @param mouthLength from the joint to the tip of the snout
     */
    static CheekPoints forSize(float halfWidth, float mouthLength) {
        float in = DEFAULT_IN * halfWidth + LEAST_IN;
        float reach = DEFAULT_REACH * mouthLength;
        return of(in, in, reach, in, reach, 0, -DEFAULT_NOTCH * reach, Lips.COVER);
    }

    /**
     * Returns the points for cheeks that the artist built as boxes: a skin with the same front
     * edge, which is straight.
     *
     * @param jointIn how far the boxes are inside the jaw at the joint
     * @param top where their front crosses the upper lip
     * @param bottom the lower corner of their front
     */
    static CheekPoints ofBoxes(float jointIn, Point top, Point bottom) {
        return of(
                Math.max(0, jointIn),
                Math.max(0, top.in()),
                top.forward(),
                Math.max(0, bottom.in()),
                bottom.forward(),
                0,
                0,
                Lips.COVER);
    }
}
