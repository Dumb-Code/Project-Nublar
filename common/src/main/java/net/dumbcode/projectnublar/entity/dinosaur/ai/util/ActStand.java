package net.dumbcode.projectnublar.entity.dinosaur.ai.util;

import java.util.Arrays;
import java.util.function.Predicate;
import net.dumbcode.projectnublar.entity.dinosaur.ActReach;
import net.dumbcode.projectnublar.entity.dinosaur.ActReach.Aim;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.CurveStep.Limits;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.CurveStep.Pose;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Where the walk to an act ends (F2.2, "Arrived means"): the animal stands in the reach of the act
 * and faces what it came for. {@link AnimalWalk} gives this place to the planner in place of the
 * last one of the path.
 *
 * <ul>
 *   <li><b>Straight in.</b> A walk from outside the reach goes toward the aim itself and stops
 *       before it.
 *   <li><b>In again.</b> An animal in the reach that faces wrong walks one curve onto a line to its
 *       aim. The line begins at one of {@value #POSES} poses on a ring round the aim: the one with
 *       the shortest way first, and the next one when that way is not free. Only when no way leads
 *       forward to any of them, it tries them once more and may go backward first.
 * </ul>
 *
 * <p>Both stop at {@value #REACH_SHARE} of the reach. Made once per animal; a ring costs some sums
 * for each pose and no object.
 */
final class ActStand {
    /** The animal stops at this share of its reach, so a small push does not end its meal. */
    static final double REACH_SHARE = 0.8;

    /** The poses on the ring (a guess): 22.5 degrees apart. */
    static final int POSES = 16;

    /** No act reaches farther than this, in blocks (a guess). */
    private static final double MOST_REACH = 16;

    /** Halvings in the search for the reach: to a sixteenth of a block. */
    private static final int REACH_HALVINGS = 8;

    private enum Kind {
        NONE,
        STRAIGHT_IN,
        IN_AGAIN
    }

    private final Dinosaur animal;
    private final Predicate<Pose> hasRoomFor;
    private Kind kind = Kind.NONE;

    /** What the animal comes for; it may move while the animal walks. */
    private @Nullable Aim aim;

    private @Nullable BlockPos solidGoal;

    /** How far from the aim the animal stops, in blocks. */
    private double stopBlocks;

    /** The yaw of the line of each pose, in radians, and the way to it; infinite for none. */
    private final double[] yaws = new double[POSES];

    private final double[] ways = new double[POSES];
    private final boolean[] isTried = new boolean[POSES];

    /** Whether the poses are tried for the second time. */
    private boolean mayGoBack;

    /** The pose that is walked to. */
    private double x;

    private double z;
    private double yaw;

    /**
     * Makes the stand of an animal.
     *
     * @param animal the animal
     * @param hasRoomFor whether the body has room at a pose, to spare the look for a way to a pose
     *     in a wall or over water
     */
    ActStand(Dinosaur animal, Predicate<Pose> hasRoomFor) {
        this.animal = animal;
        this.hasRoomFor = hasRoomFor;
    }

    /** Forgets the act: the path ends as any other. */
    void clear() {
        this.kind = Kind.NONE;
        this.aim = null;
        this.solidGoal = null;
    }

    boolean isNone() {
        return this.kind == Kind.NONE;
    }

    boolean comesInAgain() {
        return this.kind == Kind.IN_AGAIN;
    }

    /** Goes back to the walk straight in, after no pose of the ring had a way. */
    void goStraightIn() {
        this.kind = Kind.STRAIGHT_IN;
    }

    /** Returns the block that the animal comes for and must not climb: a feeder. Null for none. */
    @Nullable
    BlockPos solidGoal() {
        return this.solidGoal;
    }

    private static @Nullable BlockPos solidBlock(Dinosaur animal, Aim aim) {
        BlockPos pos = BlockPos.containing(aim.place());
        BlockGetter level = animal.level();
        return level.getBlockState(pos).getCollisionShape(level, pos).isEmpty() ? null : pos;
    }

    /** Returns whether the animal can act where it stands. */
    boolean canAct() {
        return this.aim != null && ActReach.canAct(this.animal, this.aim);
    }

    /** Returns whether the animal could act from a place if it faced its aim. */
    boolean canActFrom(Vec3 feet) {
        return ActReach.canActFrom(this.animal, this.aim, feet);
    }

    /**
     * Lets the walk go straight in, if a place of the path is near enough to the aim for that.
     *
     * @param aim what the animal comes for
     * @param feet the feet of the animal at that place
     * @param isLast whether the path ends there: then its whole reach counts
     * @return whether the walk ends there
     */
    boolean goesStraightIn(Aim aim, Vec3 feet, boolean isLast) {
        if (!aim.reach().holds(this.animal, feet)) {
            return false;
        }
        double blocks = this.stopBlocksOf(aim, feet.y);
        double way = Mth.length(aim.place().x - feet.x, aim.place().z - feet.z);
        if ((way > blocks && !isLast) || !ActReach.canActFrom(this.animal, aim, feet)) {
            return false;
        }
        this.kind = Kind.STRAIGHT_IN;
        this.aim = aim;
        this.solidGoal = solidBlock(this.animal, aim);
        this.stopBlocks = blocks;
        return true;
    }

    /** Returns how far from the aim an animal stops whose feet are at a height, in blocks. */
    private double stopBlocksOf(Aim aim, double feetY) {
        Vec3 place = aim.place();
        double near = 0;
        double far = MOST_REACH;
        for (int i = 0; i < REACH_HALVINGS; i++) {
            double middle = (near + far) / 2;
            // Along an axis, where the reach from the side of a body box is shortest.
            if (aim.reach().holds(this.animal, new Vec3(place.x + middle, feetY, place.z))) {
                near = middle;
            } else {
                far = middle;
            }
        }
        return near * REACH_SHARE;
    }

    /**
     * Lets a standing animal come in again, by the shortest curve from where it is.
     *
     * @param aim what the animal comes for
     * @param pose the pose of the body
     * @param limits what the body can do
     * @param pace its pace on the curve, in blocks per tick
     * @return whether it can act from any pose of the ring
     */
    boolean comeInAgain(Aim aim, Pose pose, Limits limits, double pace) {
        this.kind = Kind.IN_AGAIN;
        this.mayGoBack = false;
        this.aim = aim;
        this.solidGoal = solidBlock(this.animal, aim);
        this.stopBlocks = this.stopBlocksOf(aim, this.animal.getY());
        double toAim = Math.atan2(pose.x() - aim.place().x, aim.place().z - pose.z());
        for (int i = 0; i < POSES; i++) {
            this.yaws[i] = toAim + i * 2 * Math.PI / POSES;
            this.stand(i);
            this.ways[i] = CurveStep.wayOntoLine(pose, this.x, this.z, this.yaw, pace, limits);
        }
        Arrays.fill(this.isTried, false);
        return this.takeNext();
    }

    /**
     * Takes the pose with the shortest way of those that are left.
     *
     * @return false when none is left
     */
    boolean takeNext() {
        if (this.takeNearest()) {
            return true;
        }
        if (this.mayGoBack) {
            return false;
        }
        this.mayGoBack = true;
        Arrays.fill(this.isTried, false);
        return this.takeNearest();
    }

    private boolean takeNearest() {
        while (true) {
            int next = -1;
            double least = Double.POSITIVE_INFINITY;
            for (int i = 0; i < POSES; i++) {
                if (!this.isTried[i] && this.ways[i] < least) {
                    next = i;
                    least = this.ways[i];
                }
            }
            if (next < 0) {
                return false;
            }
            this.isTried[next] = true;
            this.stand(next);
            if (this.canActFrom(new Vec3(this.x, this.animal.getY(), this.z))
                    && this.hasRoomFor.test(new Pose(this.x, this.z, this.yaw, 0, 0))) {
                return true;
            }
        }
    }

    /** Returns whether the body may go backward before its curve. */
    boolean mayGoBack() {
        return this.kind != Kind.IN_AGAIN || this.mayGoBack;
    }

    /** Sets the pose that is walked to. */
    private void stand(int pose) {
        this.yaw = this.yaws[pose];
        this.x = this.aim.place().x + this.stopBlocks * Math.sin(this.yaw);
        this.z = this.aim.place().z - this.stopBlocks * Math.cos(this.yaw);
    }

    /** Returns the place that the planner walks to: the aim itself, or the pose on the ring. */
    double x() {
        return this.kind == Kind.IN_AGAIN ? this.x : this.aim.place().x;
    }

    double z() {
        return this.kind == Kind.IN_AGAIN ? this.z : this.aim.place().z;
    }

    /** Returns the yaw of the line to the aim at that pose, in radians; NaN straight in. */
    double lineYaw() {
        return this.kind == Kind.IN_AGAIN ? this.yaw : Double.NaN;
    }

    /** Returns how far before that place the animal stops, in blocks. */
    double stopDistance() {
        return this.kind == Kind.STRAIGHT_IN ? this.stopBlocks : 0;
    }
}
