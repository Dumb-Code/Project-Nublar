package net.dumbcode.projectnublar.client.renderer.detail;

/**
 * How often a far animal takes a new pose. Its seen distance is cut into bands of one step; the
 * number of the band is the number of frames that the animal skips after each new pose. A larger
 * animal has a longer step, because its motion shows from farther away.
 */
public final class DetailBands {
    /** The step of a small animal, in blocks of seen distance (start value). */
    private static final double BASE_STEP_BLOCKS = 20;

    /** The step grows for an animal with a box side above this, in blocks (start value). */
    private static final double BASE_BOX_SIDE_BLOCKS = 2;

    /** A larger change between two samples is a jump and has no margin, in blocks (start value). */
    private static final double JUMP_BLOCKS = 16;

    private DetailBands() {
        throw new AssertionError();
    }

    /**
     * Returns the width of one band for an animal.
     *
     * @param largestBoxSide the largest side of the animal's body box, in blocks
     * @return the step in blocks of seen distance
     */
    public static double stepBlocks(double largestBoxSide) {
        return BASE_STEP_BLOCKS * Math.max(1, largestBoxSide / BASE_BOX_SIDE_BLOCKS);
    }

    /**
     * Returns the band of an animal, with a margin on each side of a line, so an animal that stands
     * near a line does not change its band again and again. A first sample and a jump of more than
     * 16 blocks (a teleport, a spyglass) take the band of the distance at once.
     *
     * @param seenDistance the present seen distance, in blocks
     * @param seenBefore the seen distance of the sample before, or NaN for the first sample
     * @param step the width of one band, in blocks
     * @param gap how far past a line the band changes, in blocks; 0 for no margin
     * @param bandBefore the band of the sample before
     * @return the band; 0 is the nearest one
     */
    public static int band(
            double seenDistance, double seenBefore, double step, double gap, int bandBefore) {
        int plain = bandAt(seenDistance, step);
        if (Double.isNaN(seenBefore) || Math.abs(seenDistance - seenBefore) > JUMP_BLOCKS) {
            return plain;
        }

        if (plain > bandBefore) {
            return Math.max(bandBefore, bandAt(seenDistance - gap, step));
        }
        if (plain < bandBefore) {
            // The far side of a line, so the band also changes at exactly the gap before the line.
            int margined = (int) Math.ceil((seenDistance + gap) / step) - 1;
            return Math.min(bandBefore, Math.max(plain, margined));
        }
        return bandBefore;
    }

    /**
     * Returns how many frames an animal skips after each new pose, with no margin.
     *
     * @param seenDistance the seen distance, in blocks
     * @param largestBoxSide the largest side of the animal's body box, in blocks
     * @return the number of skipped frames; 0 for a new pose in every frame
     */
    public static int skip(double seenDistance, double largestBoxSide) {
        return bandAt(seenDistance, stepBlocks(largestBoxSide));
    }

    /**
     * Tells if an animal takes a new pose in a frame. The entity id spreads the animals of a herd
     * over the frames.
     *
     * @param frame the number of the frame
     * @param entityId the animal's entity id
     * @param skip how many frames the animal skips after each new pose
     */
    public static boolean samples(long frame, int entityId, int skip) {
        return (frame + entityId) % (skip + 1) == 0;
    }

    private static int bandAt(double seenDistance, double step) {
        return (int) Math.floor(seenDistance / step);
    }
}
