package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;

/**
 * How near a young animal walks to its parent (F2.1) and to its companion (F2.2). The distances
 * come from the widths of the two bodies ({@code Dinosaur.spacingWidth}), so that the bodies do not
 * stand in each other. All values are start values. Pure.
 */
public final class CalfDistance {
    /** The least and the most distance at which a calf stops, in blocks. */
    private static final int MIN_STOP = 3;

    private static final int MAX_STOP = 12;

    /** The least half width of the box in which a calf looks for its parent, in blocks. */
    private static final int MIN_SEARCH = 8;

    /** The room that a calf leaves between the two bodies when it stops, in blocks. */
    private static final double CALF_GAP = 0.5;

    /** What a young adds to the hard minimum at the side of its companion, in blocks. */
    private static final double COMPANION_GAP = 0.5;

    private CalfDistance() {
        throw new AssertionError("No CalfDistance instances");
    }

    /**
     * Returns the distance from the parent at which a calf stops: both widths and one block, as
     * whole blocks. It is larger than half of both widths, because a walk ends on a block and
     * counts the steps along the axes.
     *
     * @param parentWidth the width of the parent's body in blocks
     * @param calfWidth the width of the calf's body in blocks
     * @return the distance in blocks, 3 to 12
     */
    public static int stop(double parentWidth, double calfWidth) {
        return Mth.clamp(Mth.ceil(parentWidth + calfWidth + 1), MIN_STOP, MAX_STOP);
    }

    /**
     * Returns the distance from the parent at which a calf that stands starts to walk.
     *
     * @param parentWidth the width of the parent's body in blocks
     * @param calfWidth the width of the calf's body in blocks
     * @return the distance in blocks, one more than {@link #stop}
     */
    public static int start(double parentWidth, double calfWidth) {
        return stop(parentWidth, calfWidth) + 1;
    }

    /**
     * Returns how far along each level axis a calf finds its parent. It is more than {@link
     * #start}, so that a parent that walks away is still found when the calf has to start.
     *
     * @param parentWidth the width of the parent's body in blocks
     * @param calfWidth the width of the calf's body in blocks
     * @return the half width of the search box in blocks, 8 or more
     */
    public static int search(double parentWidth, double calfWidth) {
        return Math.max(MIN_SEARCH, start(parentWidth, calfWidth) + 2);
    }

    /**
     * Returns the distance of the two middles at which a young walks or lies beside its companion:
     * the hard minimum of two bodies side by side, and half a block.
     *
     * @param width the width of the one body in blocks
     * @param otherWidth the width of the other body in blocks
     * @param isForRest whether it is the place where the young lies down
     * @return the distance in blocks
     */
    public static double beside(double width, double otherWidth, boolean isForRest) {
        return HerdSpacing.hardMinimum(width, otherWidth, isForRest, false) + COMPANION_GAP;
    }

    /**
     * Whether a calf is so near to its parent that one more step can bring it into the parent's
     * body. {@link #stop} alone does not prevent that: the walk counts the steps up and down too,
     * so a parent that stands higher lets the calf come nearer to its side.
     *
     * <p>A calf that stops still rolls on, a large one farther than half a block. So its way to
     * rest counts as a part of the room that it needs.
     *
     * @param calf the calf's box in the world; its middle and its height count
     * @param parent the parent's box in the world; its middle and its height count
     * @param parentWidth the width of the parent's body in blocks
     * @param calfWidth the width of the calf's body in blocks
     * @param rollBlocks how far the calf goes on when its walk ends now, in blocks, 0 or more
     * @return whether the room between the two sides is below half a block and the way to rest, and
     *     the heights overlap
     */
    public static boolean tooNear(
            AABB calf, AABB parent, double parentWidth, double calfWidth, double rollBlocks) {
        if (calf.minY >= parent.maxY || parent.minY >= calf.maxY) {
            return false;
        }
        double reach = (parentWidth + calfWidth) / 2 + CALF_GAP + rollBlocks;
        // Twice the distance of the two middles; no getCenter(), which makes a new object.
        double dx = Math.abs(calf.minX + calf.maxX - parent.minX - parent.maxX);
        double dz = Math.abs(calf.minZ + calf.maxZ - parent.minZ - parent.maxZ);
        return Math.max(dx, dz) < 2 * reach;
    }
}
