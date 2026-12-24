package net.dumbcode.projectnublar.entity.dinosaur.ai.util;

import java.util.List;
import net.dumbcode.projectnublar.entity.dinosaur.BlockFilter;
import net.dumbcode.projectnublar.entity.dinosaur.BodyMass;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.JumpRules;
import net.dumbcode.projectnublar.entity.dinosaur.LabHatchling;
import net.dumbcode.projectnublar.entity.dinosaur.ThinCover;
import net.dumbcode.projectnublar.entity.dinosaur.WaterNodes;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.BendBrake;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.BlockReads;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.GroundSpeed;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.HerdMoveControl;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.JumpFlight;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.MoveOperation;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The walk side of {@link FenceAwareNavigation}: how the body walks along the path that {@link
 * PathSearch} found.
 *
 * <ul>
 *   <li><b>No early end</b> ({@link #easeStuckDetection}): vanilla takes a wide, slow or swimming
 *       body for stuck that gets on well.
 *   <li><b>Two-block jump</b> (D754, {@link #walkToTakeOff}, {@link JumpEdge}): at the last place
 *       before a jump the animal tests the flight again from where it stands, and jumps. When it
 *       cannot jump there, it plans another way.
 *   <li><b>Open doors</b> (row B52b, {@link DoorAim}): the search marks each path node whose
 *       footprint holds an open door. From 3 blocks before such a node to 1 block past it the body
 *       walks on the middle line of the free part of the opening, beside the door's panel. The
 *       doors are read again in each of these ticks, so a door that closes ends this at once. A
 *       path with no marked node reads no block for it.
 *   <li><b>Places of the path</b> ({@link #followThePath}): a wide body reaches a path node where
 *       it walks to, and it walks on to the last one.
 *   <li><b>Straight run</b> ({@link #runStraight}): on open ground a hunter runs straight at a
 *       place farther on along its path, and not from block centre to block centre.
 *   <li><b>Turns</b> ({@link #aimIntoBend}, {@link BendBrake}): an animal slows down in time for a
 *       bend that is tighter than its turning circle. Before an edge or a hazard it turns on the
 *       spot, and at a run also before a wall. Without this a large hunter walks round the next
 *       place, also over an edge beside it.
 * </ul>
 */
final class PathFollow {
    /** How near a wide body comes to the end of its path, in blocks on each axis. */
    private static final float END_TOLERANCE = 0.5F;

    /**
     * The way that a body goes on in a turn is tested at places at most so far apart, in blocks.
     */
    private static final double LOOK_AHEAD_STEP = 1.0;

    /** The height of a fence, a wall and a closed gate, in blocks. */
    private static final double FENCE_BLOCKS = 1.5;

    /** A body this near a block does not lie in it, in blocks. */
    private static final double TOUCH_BLOCKS = 1.0E-4;

    /** The longest straight run of a hunter, in blocks. */
    private static final int STRAIGHT_BLOCKS = 4;

    /**
     * A place of the path this much higher or lower than the body can lie on another floor. In
     * blocks.
     */
    private static final double LEVEL_BLOCKS = 1.0;

    /**
     * An animal jumps from here to the middle of its take-off place, in blocks on each axis. The
     * guard of a herd stops a Velociraptor 0.5 blocks before the middle, because the fence is in
     * front of it.
     */
    private static final double TAKE_OFF_BLOCKS = 0.6;

    /**
     * An animal so near the middle of its take-off place gets no nearer. In blocks on each axis.
     */
    private static final double MIDDLE_BLOCKS = 0.1;

    /**
     * An animal that could not jump for so long at its take-off place takes another way. In ticks.
     */
    private static final int TAKE_OFF_TICKS = 20;

    /** So long after a jump that failed the animal does not jump from the same place. In ticks. */
    private static final int REFUSED_JUMP_TICKS = 100;

    /** The ticks between two looks of vanilla at how far the animal came. */
    private static final int STUCK_CHECK_TICKS = 100;

    /** An animal that made less than this part of its way is stuck, as in vanilla. */
    private static final double STUCK_WAY_SHARE = 0.25;

    /**
     * The speed of a swimmer in blocks per tick, for a movement speed of 1: vanilla adds 0.02 of
     * the movement speed in each tick, and the water leaves four fifths of the motion.
     */
    private static final double SWIM_SPEED = 0.1;

    private final FenceAwareNavigation navigation;
    private final Mob mob;
    private final Level level;
    private final FenceAwareNodeEvaluator evaluator;

    /** The place that a hunter last chose for a straight run, on the path of that time. */
    private @Nullable Node straightPlace;

    /** For how many ticks in a row the animal has been at a take-off place and could not jump. */
    private int takeOffTicks;

    /** Game time from which the next jump may start. */
    private long nextJumpTime;

    /**
     * Makes the walk side of a navigation.
     *
     * @param navigation the navigation, which keeps the path in use
     * @param mob the animal
     * @param level its level
     * @param evaluator the node evaluator of the path searches, which leaves out refused jumps
     */
    PathFollow(
            FenceAwareNavigation navigation,
            Mob mob,
            Level level,
            FenceAwareNodeEvaluator evaluator) {
        this.navigation = navigation;
        this.mob = mob;
        this.level = level;
        this.evaluator = evaluator;
    }

    /**
     * Vanilla's rule, with one change: each distance is measured from the place that the body walks
     * to ({@link Path#getEntityPosAtNode}). Vanilla measures from the middle of the node's own
     * block, half a block or more beside that place for a body wider than a block, so a wide body
     * can circle a node that it already stood on. NeoForge corrects one of the two tests, so
     * without this the loaders also walk differently.
     *
     * <p>A wide body walks on to {@link #END_TOLERANCE} from the last node; vanilla's half body
     * width would end the path of the widest species more than a block before it.
     *
     * <p>For a hunter the next place is the farthest one that it can run straight at. A swimmer has
     * its feet deep below the surface, where a swim node lies, so it reaches each place under the
     * surface that it swims over.
     *
     * <p>The place before a jump is reached only by the jump.
     */
    void followThePath() {
        Path path = this.navigation.getPath();
        if (isLandingAt(path, path.getNextNodeIndex() + 1)) {
            this.walkToTakeOff(path);
            return;
        }
        this.takeOffTicks = 0;
        if (this.mob.getTarget() != null) {
            this.runStraight(path);
        }
        Vec3 feet = this.feet();
        Vec3 place = path.getNextEntityPos(this.mob);
        float width = this.mob.getBbWidth();
        float reach = width > 0.75F ? width / 2.0F : 0.75F - width / 2.0F;
        if (width > 1.0F && path.getNextNodeIndex() == path.getNodeCount() - 1) {
            reach = END_TOLERANCE;
        }
        this.navigation.setMaxDistanceToWaypoint(reach);
        boolean isAtHeight =
                Math.abs(this.mob.getY() - place.y)
                                < this.navigation.getMaxVerticalDistanceToWaypoint()
                        || place.y <= this.swimRow();
        boolean isThere =
                isAtHeight
                        && Math.abs(this.mob.getX() - place.x) < reach
                        && Math.abs(this.mob.getZ() - place.z) < reach;
        if (isThere
                || (this.navigation.canCutCorner(path.getNextNode().type)
                        && this.isPast(path, feet, place))) {
            path.advance();
        } else if (isLandingAt(path, path.getNextNodeIndex()) && !this.isOver(place, reach)) {
            // Something stopped the jump beside its landing, and no step leads there.
            this.giveUpJump(path, path.getNextNodeIndex() - 1);
            return;
        }
        this.navigation.doStuckDetection(feet);
    }

    // The jump.

    private static boolean isLandingAt(Path path, int index) {
        return index < path.getNodeCount() && path.getNode(index) instanceof JumpEdge.Landing;
    }

    /**
     * Whether the body is in the air over the way to its take-off place, as after a step down. For
     * a body in the air vanilla takes the place below it for reached, and the path would go on to
     * the landing without a jump.
     */
    boolean isFallingToTakeOff() {
        if (this.navigation.isDone() || this.navigation.canPlanNow()) {
            return false;
        }
        Path path = this.navigation.getPath();
        return isLandingAt(path, path.getNextNodeIndex() + 1);
    }

    /** Aims at the next place of the path, with no test whether the body reached it. */
    void aimAtNextPlace() {
        Vec3 place = this.navigation.getPath().getNextEntityPos(this.mob);
        this.mob
                .getMoveControl()
                .setWantedPosition(
                        place.x,
                        this.navigation.groundYAt(place),
                        place.z,
                        this.navigation.speedModifier());
    }

    /** Whether the body is over a place, on its way down to it. */
    private boolean isOver(Vec3 place, double blocks) {
        return this.mob.getY() > place.y && this.isWithin(place, blocks);
    }

    private boolean isWithin(Vec3 place, double blocks) {
        return Math.abs(this.mob.getX() - place.x) <= blocks
                && Math.abs(this.mob.getZ() - place.z) <= blocks;
    }

    /**
     * Walks to the place from which the path jumps, and starts the jump there. It starts as soon as
     * the flight from where the body stands is free, and not before {@code movement.jump_gap_ticks}
     * after the last start. A flight that is still not free in the middle of the place, or after
     * {@value #TAKE_OFF_TICKS} ticks, is given up: the animal plans again and leaves out the jumps
     * from this place for {@value #REFUSED_JUMP_TICKS} ticks. While another operation has the body,
     * vanilla's next plan decides.
     */
    private void walkToTakeOff(Path path) {
        Vec3 place = path.getNextEntityPos(this.mob);
        boolean isThere =
                Math.abs(this.mob.getY() - place.y)
                                < this.navigation.getMaxVerticalDistanceToWaypoint()
                        && this.isWithin(place, TAKE_OFF_BLOCKS);
        if (isThere
                && this.mob.onGround()
                && this.level.getGameTime() >= this.nextJumpTime
                && this.mob.getMoveControl() instanceof HerdMoveControl control
                && this.mob instanceof Dinosaur dinosaur
                && !dinosaur.isSitting()
                && !dinosaur.isResting()) {
            if (control.moveOperation() != MoveOperation.NONE) {
                this.navigation.recomputePath();
                return;
            }
            if (this.startJump(path, dinosaur, control)) {
                path.advance();
                this.takeOffTicks = 0;
                return;
            }
            this.takeOffTicks++;
            if (this.takeOffTicks >= TAKE_OFF_TICKS || this.isWithin(place, MIDDLE_BLOCKS)) {
                this.giveUpJump(path, path.getNextNodeIndex());
                return;
            }
        }
        this.navigation.doStuckDetection(this.feet());
    }

    /** Starts the jump to the next but one place of the path when its flight is free now. */
    private boolean startJump(Path path, Dinosaur dinosaur, HerdMoveControl control) {
        int next = path.getNextNodeIndex();
        Vec3 aim = path.getEntityPosAtNode(this.mob, next + 1);
        JumpEdge.Jumper body = JumpEdge.Jumper.of(dinosaur);
        if (body == null || LabHatchling.blocksMove(dinosaur, aim.x, aim.z)) {
            return false;
        }
        JumpEdge edge =
                JumpEdge.findBetween(
                        this.level,
                        FenceJump.IN_WORLD,
                        body,
                        path.getNodePos(next),
                        dinosaur.getY(),
                        path.getNodePos(next + 1));
        if (edge == null) {
            return false;
        }
        List<AABB> plan = edge.plan(body, dinosaur.getBoundingBox());
        if (!JumpEdge.isWayFree(this.level, FenceJump.IN_WORLD, plan, body.filter())
                || !control.request(MoveOperation.JUMP, new JumpFlight(plan))) {
            return false;
        }
        this.nextJumpTime = this.level.getGameTime() + JumpRules.gapTicks();
        return true;
    }

    /**
     * Plans the path to the same goal again in this tick, with no jump from a place of the path.
     */
    private void giveUpJump(Path path, int takeOff) {
        this.takeOffTicks = 0;
        this.evaluator.refuseJumpsFrom(
                path.getNodePos(Math.max(takeOff, 0)),
                this.level.getGameTime() + REFUSED_JUMP_TICKS);
        this.navigation.recomputePathNow();
    }

    // Swimmers and turns.

    /**
     * Prepares vanilla's two checks that end the path of an animal that gets no further.
     *
     * <ul>
     *   <li><b>The time limit</b> starts again at each place, and it does not run while the animal
     *       turns on the spot or backs out of a lane. Vanilla counts the ticks of the whole path,
     *       but it takes the limit from the way to the middle of one node. For a body 3 blocks wide
     *       that way is a tenth of a block, so after some 100 ticks a Brachiosaurus stopped on its
     *       way.
     *   <li><b>The way of the last {@value #STUCK_CHECK_TICKS} ticks</b> is measured for a swimmer
     *       by its speed in water. Vanilla takes the speed on land, and so it also ended the path
     *       of a swimmer that got on well.
     * </ul>
     *
     * An animal that is stuck at a place still loses its path by both.
     */
    void easeStuckDetection(Vec3 feet) {
        if (!Double.isNaN(this.swimRow())) {
            this.measureWayInWater(feet);
        }
        Path path = this.navigation.getPath();
        if (path.isDone()) {
            return;
        }
        boolean turnsOnPurpose =
                this.mob.getMoveControl() instanceof HerdMoveControl control
                        && control.turnsOnPurpose();
        if (turnsOnPurpose || !this.navigation.isTimedNode(path.getNextNodePos())) {
            this.navigation.restartNodeTimeout();
        }
    }

    private void measureWayInWater(Vec3 feet) {
        if (this.navigation.ticksSinceStuckCheck() > STUCK_CHECK_TICKS) {
            double way = STUCK_CHECK_TICKS * SWIM_SPEED * this.mob.getSpeed();
            if (feet.distanceTo(this.navigation.stuckCheckPlace()) >= STUCK_WAY_SHARE * way) {
                this.navigation.restartStuckCheckTicks();
            }
            // Without a new start of the ticks, vanilla looks now, sees no way at all and ends the
            // path.
            this.navigation.setStuckCheckPlace(feet);
        }
    }

    /**
     * The row of the swim node in which the animal swims; NaN, which no place is below, while it
     * does not swim.
     */
    private double swimRow() {
        return this.mob instanceof Dinosaur dinosaur ? WaterNodes.swimRow(dinosaur) : Double.NaN;
    }

    /**
     * Returns vanilla's place of the animal on its path. A swimmer is at the surface, as the swim
     * nodes are.
     */
    Vec3 feet() {
        double row = this.swimRow();
        return Double.isNaN(row)
                ? this.navigation.feetAsVanilla()
                : new Vec3(this.mob.getX(), row, this.mob.getZ());
    }

    /**
     * Vanilla's test whether the body went past a place: the place lies behind it, on the way to
     * the one after.
     */
    private boolean isPast(Path path, Vec3 feet, Vec3 place) {
        int after = path.getNextNodeIndex() + 1;
        if (after >= path.getNodeCount() || !feet.closerThan(place, 2.0)) {
            return false;
        }
        Vec3 back = place.subtract(feet);
        Vec3 on = path.getEntityPosAtNode(this.mob, after).subtract(feet);
        boolean isNear = on.lengthSqr() < back.lengthSqr() || back.lengthSqr() < 0.5;
        return isNear && on.normalize().dot(back.normalize()) < 0.0;
    }

    /**
     * Corrects the place that vanilla walks to, the next path node. Near an open door the body
     * walks on the door's line instead, and in a turn it slows down. Call it after vanilla's tick,
     * while the path goes on.
     */
    void steer() {
        MoveControl<?> control = this.mob.getMoveControl();
        Vec3 aim =
                DoorAim.steer(
                        this.level,
                        this.navigation.getPath(),
                        this.mob.position(),
                        this.mob.getBbWidth());
        if (aim != null) {
            control.setWantedPosition(
                    aim.x, this.navigation.groundYAt(aim), aim.z, this.navigation.speedModifier());
        }
        if (this.mob instanceof Dinosaur dinosaur && control instanceof HerdMoveControl own) {
            this.aimIntoBend(dinosaur, own);
        }
    }

    /** Forgets the straight run: its path ended. */
    void stop() {
        this.straightPlace = null;
    }

    /**
     * Makes the farthest place of the path that the body can run straight at the next one. A path
     * goes from block centre to block centre, so behind prey that flees at a slant to the grid it
     * bends at most of its places. A body that turns slowly swings from side to side on it and
     * loses a tenth of its speed.
     */
    private void runStraight(Path path) {
        int next = path.getNextNodeIndex();
        for (int i = Math.min(next + STRAIGHT_BLOCKS, path.getNodeCount() - 1); i > next; i--) {
            if (this.isStraightWayFree(path.getEntityPosAtNode(this.mob, i))) {
                path.setNextNodeIndex(i);
                this.straightPlace = path.getNode(i);
                return;
            }
        }
        if (path.getNextNode() == this.straightPlace
                && !this.isStraightWayFree(path.getNextEntityPos(this.mob))) {
            // The body was pushed aside, or a block changed. Vanilla plans a new path at its next
            // tick.
            this.navigation.recomputePathLater();
        }
    }

    /**
     * Whether the way to a place is short, free and level, with ground under all of it and no block
     * that the path search avoids. The lane is the box round the way, so it is wider than the way
     * itself.
     */
    private boolean isStraightWayFree(Vec3 place) {
        Vec3 way = place.subtract(this.mob.position());
        if (!(this.mob instanceof Dinosaur dinosaur)
                || Math.abs(way.y) > LEVEL_BLOCKS
                || way.horizontalDistanceSqr() > STRAIGHT_BLOCKS * STRAIGHT_BLOCKS) {
            return false;
        }
        AABB lane = dinosaur.getBoundingBox().expandTowards(way.x, 0, way.z);
        BlockFilter filter = dinosaur.blockFilter();
        return BlockReads.isFreeFor(
                        this.level, dinosaur, lane, ThinCover.readAsAir(dinosaur), filter)
                && BlockReads.fullSupport(this.level, lane, filter)
                && !BlockReads.touchesHazard(this.level, lane, filter);
    }

    /**
     * Tells the move control what the way to the wanted position asks for: the speed for the next
     * bends ({@link BendBrake}), and whether the body would go on into a danger while it turns. A
     * body moves along its heading in a turn, so before a danger the control turns it on the spot.
     */
    private void aimIntoBend(Dinosaur dinosaur, HerdMoveControl control) {
        double dx = control.getWantedX() - dinosaur.getX();
        double dz = control.getWantedZ() - dinosaur.getZ();
        double yaw = Math.toDegrees(Mth.atan2(dz, dx)) - 90;
        double angle = Mth.wrapDegrees(yaw - dinosaur.getYRot());
        double modifier = this.navigation.speedModifier();
        double bendModifier =
                BendBrake.modifier(
                        dinosaur,
                        this.navigation.getPath(),
                        angle,
                        Math.sqrt(dx * dx + dz * dz),
                        modifier);
        boolean isDangerAhead =
                Math.abs(angle) > HerdMoveControl.TURN_DEGREES && this.rollsIntoDanger(dinosaur);
        control.walkOnPath(
                control.getWantedX(),
                control.getWantedY(),
                control.getWantedZ(),
                modifier,
                bendModifier,
                isDangerAhead);
    }

    /**
     * Whether the body would go on over an edge, or into a hazard that it does not touch yet,
     * before it comes to rest from its real speed. A body that stands is tested as if it walked at
     * its slowest, else it would creep to the edge while it turns. A swimmer cannot fall.
     *
     * <p>Above its walk also a wall ahead is a danger ({@link #meetsWall}): the straight run of a
     * hunter goes past the bend at the corner of a pen, and the body would swing into the fence. At
     * its walk an animal turns so tightly that it needs no such test.
     */
    private boolean rollsIntoDanger(Dinosaur dinosaur) {
        if (!Double.isNaN(this.swimRow())) {
            return false;
        }
        AABB body = dinosaur.getBoundingBox();
        BlockFilter filter = dinosaur.blockFilter();
        boolean isInHazard = BlockReads.touchesHazard(this.level, body, filter);
        double leastRoll =
                BendBrake.rollBlocks(
                        GroundSpeed.MIN_WALK_BLOCKS_PER_TICK, BodyMass.brakingTicks(dinosaur));
        double roll = Math.max(leastRoll, BendBrake.rollBlocks(dinosaur));
        boolean isFast = BendBrake.speedOf(dinosaur) > dinosaur.walkBlocksPerTick();
        Vec3 way = Vec3.directionFromRotation(0, dinosaur.getYRot()).scale(roll);
        int steps = Mth.ceil(roll / LOOK_AHEAD_STEP);
        for (int step = 1; step <= steps; step++) {
            AABB ahead = body.move(way.scale((double) step / steps));
            if (!BlockReads.fullSupport(this.level, ahead, filter)
                    || (!isInHazard && BlockReads.touchesHazard(this.level, ahead, filter))
                    || (isFast && this.meetsWall(dinosaur, ahead, filter))) {
                return true;
            }
        }
        return false;
    }

    /**
     * Whether a wall, a fence or a closed gate stands in a box. What the body can step onto is no
     * wall. An animal with a step higher than a fence, such as a Brachiosaurus, still does not step
     * onto one, so for it the blocks under its step count too when they stop a step.
     *
     * <p>Cost: the look ahead asks this 2 or 3 times in a tick, only while a body above its walk
     * has more than 15 degrees to turn. That reads at most 112 blocks (Velociraptor), 426
     * (Tyrannosaurus) or 608 (Brachiosaurus) in such a tick.
     */
    private boolean meetsWall(Dinosaur dinosaur, AABB box, BlockFilter filter) {
        double overStep = box.minY + dinosaur.maxUpStep();
        AABB body = box.setMinY(Math.min(overStep, box.maxY));
        if (!BlockReads.isFreeFor(
                this.level, dinosaur, body, ThinCover.readAsAir(dinosaur), filter)) {
            return true;
        }
        if (dinosaur.maxUpStep() <= FENCE_BLOCKS) {
            return false;
        }
        AABB under = box.setMaxY(body.minY).deflate(TOUCH_BLOCKS);
        for (BlockPos pos : BlockPos.betweenClosed(under)) {
            if (BlockReads.stopsStep(this.level, pos, filter)) {
                return true;
            }
        }
        return false;
    }
}
