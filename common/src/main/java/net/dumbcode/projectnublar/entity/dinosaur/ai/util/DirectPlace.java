package net.dumbcode.projectnublar.entity.dinosaur.ai.util;

import net.dumbcode.projectnublar.entity.dinosaur.ai.util.CurveStep.Pose;
import net.minecraft.util.Mth;

/**
 * The one place of a direct request to {@link WalkPlanner}: a walk with no path.
 *
 * @param placeX the place, in blocks
 * @param placeZ the place, in blocks
 * @param speedModifier the speed modifier of the walk
 * @param moveX how far the place moved since the request of the tick before, in blocks
 * @param moveZ how far the place moved since the request of the tick before, in blocks
 */
record DirectPlace(double placeX, double placeZ, double speedModifier, double moveX, double moveZ)
        implements CurveLook.Places {

    /** A body this near the place is there, in blocks. */
    private static final double THERE_BLOCKS = 0.25;

    /** A place that moves is planned anew when it is so far from the planned one (a guess). */
    private static final double SAME_PLACE_BLOCKS = 1;

    /** The same as a share of the way to it, when that is more (a guess). */
    private static final double SAME_PLACE_SHARE = 0.25;

    boolean isReached(Pose pose) {
        return this.isNear(pose.x(), pose.z(), THERE_BLOCKS);
    }

    boolean isNear(double x, double z, double blocks) {
        return Mth.length(this.placeX - x, this.placeZ - z) <= blocks;
    }

    /**
     * Whether the planned place still serves a request: one that stands must be it exactly, for
     * there the animal comes to its rest.
     */
    boolean isStillMeantBy(DirectPlace request, Pose pose, boolean isExact) {
        if (isExact) {
            return this.isNear(request.placeX, request.placeZ, 0);
        }
        double way = Mth.length(request.placeX - pose.x(), request.placeZ - pose.z());
        double blocks = Math.max(SAME_PLACE_BLOCKS, SAME_PLACE_SHARE * way);
        return this.isNear(request.placeX, request.placeZ, blocks);
    }

    /** Returns a standing place on the straight way from a body to this one. */
    DirectPlace onTheWay(Pose pose, double share) {
        return new DirectPlace(
                pose.x() + share * (this.placeX - pose.x()),
                pose.z() + share * (this.placeZ - pose.z()),
                this.speedModifier,
                0,
                0);
    }

    boolean isStanding() {
        return this.moveX == 0 && this.moveZ == 0;
    }

    @Override
    public int count() {
        return 1;
    }

    @Override
    public double x(int index) {
        return this.placeX;
    }

    @Override
    public double z(int index) {
        return this.placeZ;
    }

    @Override
    public double lineYaw(int index) {
        return Double.NaN;
    }

    /** The caller gives no height that counts. */
    @Override
    public boolean isLevel(int from, int to) {
        return false;
    }

    @Override
    public double stopDistance() {
        return 0;
    }

    @Override
    public double goalSpeedX() {
        return this.moveX;
    }

    @Override
    public double goalSpeedZ() {
        return this.moveZ;
    }
}
