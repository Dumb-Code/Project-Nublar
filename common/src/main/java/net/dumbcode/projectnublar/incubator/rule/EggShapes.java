package net.dumbcode.projectnublar.incubator.rule;

/**
 * The five egg models as they lie in the nest, at {@link IncubatorRules#EGG_SCALE}. An egg has its
 * own space: its base centre is at 0 and its long axis is +y. All sizes are in model pixels.
 */
public final class EggShapes {
    /** The index of the model {@code round}. */
    public static final int ROUND = 0;

    /** The index of the model {@code tall_3}. */
    public static final int TALL_3 = 1;

    /** The index of the model {@code normal}. */
    public static final int NORMAL = 2;

    /** The index of the model {@code velociraptor}. */
    public static final int VELOCIRAPTOR = 3;

    /** The index of the model {@code tyrannosaurus}. */
    public static final int TYRANNOSAURUS = 4;

    /** The number of egg models. */
    public static final int COUNT = 5;

    /** The boxes of the normal and of the velociraptor model, which differ only in texture. */
    private static final float[][] normalBoxes = {
        {1.9F, 0, 1.8F}, {2.5F, 0.8F, 5.8F}, {2.1F, 4.6F, 8.8F}, {1.2F, 7.7F, 10.1F}
    };

    /**
     * The boxes of each model at the size of its file: half the width, the bottom and the top. Each
     * box is square and centred on the long axis.
     */
    private static final float[][][] boxesByShape = {
        {{1.9F, 0, 1.8F}, {2.5F, 0.4F, 5.4F}, {2.1F, 1.9F, 6.1F}, {1.2F, 4, 6.4F}},
        {{1.5F, 0, 1}, {2, 0.7F, 7.7F}, {1.5F, 7.2F, 9.2F}, {1, 7.9F, 9.9F}},
        normalBoxes,
        normalBoxes,
        {{1.5F, 0, 1}, {2, 1, 9}, {1.5F, 8.5F, 11.5F}, {1, 10.6F, 12.6F}}
    };

    /**
     * The smallest opening at which no drawn finger cuts the egg, rounded up to a hundredth. The
     * texture draws only the outer face of a finger's cube. The invisible rest reaches into the
     * egg.
     */
    private static final float[] gripDegreesByShape = {-4.77F, -9.59F, -8.62F, -8.62F, -14.46F};

    /** As above, for the whole cubes of the fingers. */
    private static final float[] fitDegreesByShape = {23.41F, 11.9F, 15.99F, 15.99F, 7.91F};

    private EggShapes() {
        throw new AssertionError("No instances");
    }

    /** Returns the index of an egg model by the path of its id, or -1 for an unknown model. */
    public static int byModelPath(String eggModelPath) {
        return switch (eggModelPath) {
            case "round" -> ROUND;
            case "tall_3" -> TALL_3;
            case "normal" -> NORMAL;
            case "velociraptor" -> VELOCIRAPTOR;
            case "tyrannosaurus" -> TYRANNOSAURUS;
            default -> -1;
        };
    }

    /**
     * Returns the length of the egg along its long axis.
     *
     * @throws IndexOutOfBoundsException if no model has this index
     */
    public static float lengthPx(int shape) {
        float top = 0;
        for (float[] box : boxesByShape[shape]) {
            top = Math.max(top, box[2]);
        }
        return top * IncubatorRules.EGG_SCALE;
    }

    /**
     * Returns the width of the widest box of the egg.
     *
     * @throws IndexOutOfBoundsException if no model has this index
     */
    public static float widthPx(int shape) {
        float half = 0;
        for (float[] box : boxesByShape[shape]) {
            half = Math.max(half, box[0]);
        }
        return 2 * half * IncubatorRules.EGG_SCALE;
    }

    /**
     * Returns the opening of each finger at which the claw touches the egg, with the finger tips
     * 1.5 px below the egg's top end. It is below 0, because the fingers lean in to the egg.
     *
     * @throws IndexOutOfBoundsException if no model has this index
     */
    public static float gripDegrees(int shape) {
        return gripDegreesByShape[shape];
    }

    /**
     * Returns the opening of each finger with which the fit rule tests a closed claw. There the
     * whole cubes of the fingers touch the egg, so the rule keeps a little more room beside the
     * claw than the drawn fingers need.
     */
    static float fitDegrees(int shape) {
        return fitDegreesByShape[shape];
    }

    /**
     * Returns the number of boxes of the egg.
     *
     * @throws IndexOutOfBoundsException if no model has this index
     */
    public static int boxCount(int shape) {
        return boxesByShape[shape].length;
    }

    /**
     * Writes one box of the egg.
     *
     * @param shape the index of the egg model
     * @param index the box, from 0 to {@link #boxCount} - 1
     * @param out6 gets the centre x, y and z, then half the size on x, y and z
     * @throws IndexOutOfBoundsException if no model has this index or the model has no such box
     */
    public static void box(int shape, int index, float[] out6) {
        float[] box = boxesByShape[shape][index];
        float halfWidth = box[0] * IncubatorRules.EGG_SCALE;
        float bottom = box[1] * IncubatorRules.EGG_SCALE;
        float top = box[2] * IncubatorRules.EGG_SCALE;
        out6[0] = 0;
        out6[1] = (bottom + top) / 2;
        out6[2] = 0;
        out6[3] = halfWidth;
        out6[4] = (top - bottom) / 2;
        out6[5] = halfWidth;
    }
}
