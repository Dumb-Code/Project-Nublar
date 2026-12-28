package net.dumbcode.projectnublar.entity.dinosaur.ai.util;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import net.dumbcode.projectnublar.entity.dinosaur.BendBrake;
import net.dumbcode.projectnublar.entity.dinosaur.BlockFilter;
import net.dumbcode.projectnublar.entity.dinosaur.BlockReads;
import net.dumbcode.projectnublar.entity.dinosaur.BodyMass;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.GroundSpeed;
import net.dumbcode.projectnublar.entity.dinosaur.HerdMoveControl;
import net.dumbcode.projectnublar.entity.dinosaur.JumpFlight;
import net.dumbcode.projectnublar.entity.dinosaur.JumpRules;
import net.dumbcode.projectnublar.entity.dinosaur.LabHatchling;
import net.dumbcode.projectnublar.entity.dinosaur.ProbeGrid;
import net.dumbcode.projectnublar.entity.dinosaur.ThinCover;
import net.dumbcode.projectnublar.entity.dinosaur.TravelKeys;
import net.dumbcode.projectnublar.entity.dinosaur.TurnCircle;
import net.dumbcode.projectnublar.entity.dinosaur.WaterNodes;
import net.dumbcode.projectnublar.registry.TagInit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.level.CollisionGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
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
 *   <li><b>Open gates</b> (BD-33, {@link #markGates}): the same line-up. The walk itself looks for
 *       the gates on the next places of its path.
 *   <li><b>Places of the path</b> ({@link #followThePath}): a wide body reaches a path node where
 *       it walks to, and it walks on to the last one.
 *   <li><b>Straight way</b> ({@link StraightWay}): on open ground an animal walks straight to a
 *       place farther on along its path, and not from block centre to block centre. On a new path
 *       it does so from its first tick, so it takes no step back to the first place (audit 47).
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

    /** The height of one stair, in blocks. */
    private static final double STAIR_BLOCKS = 1;

    /** A body this near a block does not lie in it, in blocks. */
    private static final double TOUCH_BLOCKS = 1.0E-4;

    /**
     * A body whose next place lies at most this far beside its heading goes straight to it. While
     * it comes to rest from a run it is then less beside its way than a straight way has to spare
     * ({@link StraightWay#SPARE_BLOCKS}). In degrees.
     */
    private static final double STRAIGHT_DEGREES = 3;

    /**
     * The curve of an animal has to come so near to a place of its path, as a share of the distance
     * from which the place counts as reached: a body that still brakes swings wider ({@code
     * TurnWalkTest}).
     */
    private static final double REACH_SHARE = 0.5;

    /** With more than this left of its turn an animal turns round. In degrees. */
    private static final double TURN_ROUND_DEGREES = 90;

    /**
     * An animal whose curve at the walk has a larger radius goes far on along its old way in each
     * turn, so a wall ahead counts in all of them. In blocks (start value): the Dilophosaurus, the
     * Tyrannosaurus and the Brachiosaurus. The Triceratops with its 1.13 would stop in each narrow
     * gap.
     */
    private static final double WIDE_CURVE_BLOCKS = 1.5;

    /**
     * Up to so many times its walk an animal looks for walls on its curve: a follower that catches
     * up goes 1.44 times its walk. A runner brakes for the wall right ahead of it.
     */
    private static final double CURVE_PACE = 1.5;

    /** The ticks between two looks for walls on the curve of a turn. */
    private static final int CURVE_LOOK_TICKS = 5;

    /**
     * A body that a block stops slides back to its lane from at most so far beside it, in blocks:
     * the reach of the nudge in the plan (D388).
     */
    private static final double LANE_BLOCKS = 0.25;

    /** How far a body slides back to its lane in one tick, in blocks (start value). */
    private static final double SLIDE_BLOCKS = 0.02;

    /** No place of the path. */
    private static final int NO_PLACE = -1;

    private static final Predicate<BlockState> IS_GATE =
            state -> state.is(TagInit.ALIGNED_PASSAGES);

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

    /** The straight way of a dinosaur; null for another mob. */
    private final @Nullable StraightWay straightWay;

    /** The path of the last look ahead, and its next place then ({@link #lookAhead}). */
    private @Nullable Path knownPath;

    private int knownPlace = NO_PLACE;

    /** The gates that the line-up knows, as they were at the last look ahead. */
    private DoorAim.Gates gates = DoorAim.Gates.NONE;

    /** Whether the body lined up with a door or a gate in the last tick. */
    private boolean isLinedUp;

    /** The last place that the body went past without coming to it. */
    private final CutCorner cutCorner = new CutCorner();

    /** For how many ticks in a row the animal has been at a take-off place and could not jump. */
    private int takeOffTicks;

    /** Game time of the next look for walls on the curve of a turn, and the last answer. */
    private long nextCurveTime;

    private boolean isCurveClosed;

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
        this.straightWay =
                mob instanceof Dinosaur dinosaur ? new StraightWay(navigation, dinosaur) : null;
    }

    /**
     * Vanilla's rule, with one change: each distance is measured from the place that the body walks
     * to ({@link ProbeGrid#placeOnPath}). Vanilla measures from the middle of the node's own block,
     * half a block or more beside that place for a body wider than a block, so a wide body can
     * circle a node that it already stood on. NeoForge corrects one of the two tests, so without
     * this the loaders also walk differently.
     *
     * <p>A wide body walks on to {@link #END_TOLERANCE} from the last node; vanilla's half body
     * width would end the path of the widest species more than a block before it. The last place
     * also counts from the next stair above it ({@link #isOnStairAbove}).
     *
     * <p>After that the next place is the farthest one that the body can walk straight to ({@link
     * #lookAhead}). A swimmer has its feet deep below the surface, where a swim node lies, so it
     * reaches each place under the surface that it swims over.
     *
     * <p>The place before a jump is reached only by the jump. The straight way to it is checked as
     * each other one.
     */
    void followThePath() {
        Path path = this.navigation.getPath();
        if (path != this.knownPath) {
            this.beginPath(path);
        }
        if (this.straightWay != null) {
            this.straightWay.check(path);
            if (this.navigation.isDone()) {
                return;
            }
            if (this.navigation.getPath() != path) {
                path = this.navigation.getPath();
                this.beginPath(path);
            }
        }
        float width = this.mob.getBbWidth();
        float reach = width > 0.75F ? width / 2.0F : 0.75F - width / 2.0F;
        this.cutCorner.walkOn(
                path,
                this.mob.position(),
                width,
                this.straightWay == null ? null : this.straightWay.wayFrom(path),
                reach,
                this.level.getGameTime());
        if (isLandingAt(path, path.getNextNodeIndex() + 1)) {
            this.walkToTakeOff(path);
            return;
        }
        this.takeOffTicks = 0;
        Vec3 feet = this.feet();
        Vec3 place = ProbeGrid.nextOnPath(path, this.mob);
        boolean isLast = path.getNextNodeIndex() == path.getNodeCount() - 1;
        if (width > 1.0F && isLast) {
            reach = END_TOLERANCE;
        }
        this.navigation.setMaxDistanceToWaypoint(reach);
        boolean isAtHeight =
                Math.abs(this.mob.getY() - place.y)
                                < this.navigation.getMaxVerticalDistanceToWaypoint()
                        || place.y <= this.swimRow()
                        || (isLast && this.isOnStairAbove(path));
        boolean isThere =
                isAtHeight
                        && Math.abs(this.mob.getX() - place.x) < reach
                        && Math.abs(this.mob.getZ() - place.z) < reach;
        if (isThere
                || (this.navigation.canCutCorner(path.getNextNode().type)
                        && this.isPast(path, feet, place))) {
            this.cutCorner.goOn(path, isThere, this.level.getGameTime());
            path.advance();
        } else if (isLandingAt(path, path.getNextNodeIndex()) && !this.isOver(place, reach)) {
            // Something stopped the jump beside its landing, and no step leads there.
            this.giveUpJump(path, path.getNextNodeIndex() - 1);
            return;
        }
        if (!path.isDone() && this.straightWay != null) {
            this.lookAhead(this.straightWay, path);
            this.slideToLane(path);
        }
        this.navigation.doStuckDetection(feet);
    }

    /**
     * Whether the body came up or level to the last place of its path and stands on the next stair,
     * at most a block above that place: a part of the body lies on the stair. For vanilla the place
     * is not reached, and a hunter went round it once more before it looked for a new way.
     *
     * <p>With a last step that leads down, or with no place before the last one, the body can still
     * lie on the ledge that it has to leave. Then it walks on until it stands at its place.
     */
    private boolean isOnStairAbove(Path path) {
        int last = path.getNodeCount() - 1;
        if (last == 0 || path.getNode(last - 1).y > path.getNode(last).y) {
            return false;
        }
        double above = this.mob.getY() - path.getNode(last).y;
        return this.mob.onGround() && above > 0 && above <= STAIR_BLOCKS;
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
        Vec3 place = ProbeGrid.nextOnPath(this.navigation.getPath(), this.mob);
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
     * the next plan of the path decides.
     */
    private void walkToTakeOff(Path path) {
        Vec3 place = ProbeGrid.nextOnPath(path, this.mob);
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
            // Beside the middle it first has to turn to it. That time does not count.
            this.takeOffTicks += control.isTurning() ? 0 : 1;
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
        Vec3 aim = ProbeGrid.placeOnPath(path, next + 1, this.mob);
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
        this.navigation.giveUpPath();
    }

    // Swimmers and turns.

    /**
     * Prepares vanilla's two checks that end the path of an animal that gets no further.
     *
     * <ul>
     *   <li><b>The time limit</b> starts again at each place, and it does not run while the animal
     *       turns or backs out of a lane. Vanilla counts the ticks of the whole path, but it takes
     *       the limit from the way to the middle of one node. For a body 3 blocks wide that way is
     *       a tenth of a block, so after some 100 ticks a Brachiosaurus stopped on its way.
     *   <li><b>The way of the last {@value #STUCK_CHECK_TICKS} ticks</b> is measured from the end
     *       of a turn: a Brachiosaurus needs 80 of them for a half turn on the spot. It is measured
     *       for a swimmer by its speed in water. Vanilla takes the speed on land, and so it also
     *       ended the path of a swimmer that got on well.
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
        boolean isTurning = false;
        boolean turnsOnPurpose = false;
        if (this.mob.getMoveControl() instanceof HerdMoveControl control) {
            isTurning = control.isTurning();
            turnsOnPurpose = control.turnsOnPurpose();
        }
        if (isTurning) {
            this.navigation.restartStuckCheckTicks();
            this.navigation.setStuckCheckPlace(feet);
        }
        if (isTurning || turnsOnPurpose || !this.navigation.isTimedNode(path.getNextNodePos())) {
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
        Vec3 on = ProbeGrid.placeOnPath(path, after, this.mob).subtract(feet);
        boolean isNear = on.lengthSqr() < back.lengthSqr() || back.lengthSqr() < 0.5;
        return isNear && on.normalize().dot(back.normalize()) < 0.0;
    }

    /**
     * Corrects the place that vanilla walks to: vanilla's middle of the next path node lies half a
     * block beside ours for a body of whole blocks ({@link ProbeGrid#nodeCentre}). Near an open
     * door the body walks on the door's line instead, and in a turn it slows down. Call it after
     * vanilla's tick, while the path goes on.
     */
    void steer() {
        MoveControl<?> control = this.mob.getMoveControl();
        Vec3 aim =
                DoorAim.steer(
                        this.level,
                        this.navigation.getPath(),
                        this.mob.position(),
                        this.mob.getBbWidth(),
                        this.mob.getKnownSpeed().horizontalDistance(),
                        this.gates);
        this.isLinedUp = aim != null;
        if (this.navigation.isDone()) {
            // On the line of a door the body went past the last place: its walk is over.
            return;
        }
        if (this.isLinedUp) {
            control.setWantedPosition(
                    aim.x, this.navigation.groundYAt(aim), aim.z, this.navigation.speedModifier());
        } else {
            this.aimAtNextPlace();
        }
        if (this.mob instanceof Dinosaur dinosaur && control instanceof HerdMoveControl own) {
            this.aimIntoBend(dinosaur, own);
        }
    }

    /** Returns the last corner that the body cut, also on a path before this one. */
    CutCorner cutCorner() {
        return this.cutCorner;
    }

    /** Forgets the path: it ended. */
    void stop() {
        this.beginPath(null);
    }

    // The straight way and the gates.

    /**
     * Looks for gates ({@link #markGates}) when the next place changed or the path is new, and then
     * for a straight way ({@link StraightWay#look}). A body that lines up with a door or a gate
     * looks for no straight way: it would leave the line.
     */
    private void lookAhead(StraightWay way, Path path) {
        boolean isNewPlace = path.getNextNodeIndex() != this.knownPlace;
        if (isNewPlace) {
            this.markGates(path);
        }
        if (!this.isLinedUp) {
            way.look(path, isNewPlace);
        }
        this.knownPlace = path.getNextNodeIndex();
    }

    private void beginPath(@Nullable Path path) {
        this.knownPath = path;
        this.knownPlace = NO_PLACE;
        this.gates = DoorAim.Gates.NONE;
        this.isLinedUp = false;
        if (this.straightWay != null) {
            this.straightWay.begin();
        }
    }

    /**
     * Moves a body that a block stops back to the middle of its lane, sideways and by a hair at a
     * time ({@value #SLIDE_BLOCKS} blocks). The search takes a gap that the body just fits, so a
     * body a hundredth of a block beside its lane is caught on the end of a wall. Its heading
     * brings it back ever more slowly, and vanilla drops a step below 0.0003 blocks ({@code
     * Entity.move}): without this it stands there for good.
     *
     * <p>The lane is the line from the place that the body left to the next one. A straight way
     * needs no such help, because it has room to spare.
     */
    private void slideToLane(Path path) {
        int next = path.getNextNodeIndex();
        if (!this.mob.horizontalCollision
                || next == 0
                || this.isLinedUp
                || this.straightWay.wayFrom(path) != null
                || !(this.mob instanceof Dinosaur dinosaur)) {
            return;
        }
        Vec3 aside =
                blocksToLane(
                        ProbeGrid.placeOnPath(path, next - 1, this.mob),
                        ProbeGrid.placeOnPath(path, next, this.mob),
                        this.mob.position());
        double blocks = aside.length();
        if (blocks == 0 || blocks > LANE_BLOCKS) {
            return;
        }
        Vec3 step = aside.scale(Math.min(1, SLIDE_BLOCKS / blocks));
        AABB box = this.mob.getBoundingBox().move(step).deflate(TOUCH_BLOCKS);
        if (BlockReads.isFreeFor(
                this.level, dinosaur, box, ThinCover.readAsAir(dinosaur), dinosaur.blockFilter())) {
            this.mob.setPos(this.mob.position().add(step));
        }
    }

    /**
     * Returns the horizontal way from a body straight to the side, to the line through two places.
     * A wide body reaches a place more than a block before it, so it can still be behind the first.
     */
    static Vec3 blocksToLane(Vec3 from, Vec3 to, Vec3 body) {
        Vec3 lane = to.subtract(from).multiply(1, 0, 1);
        if (lane.lengthSqr() == 0) {
            return Vec3.ZERO;
        }
        Vec3 way = body.subtract(from).multiply(1, 0, 1);
        return lane.scale(way.dot(lane) / lane.lengthSqr()).subtract(way);
    }

    private boolean isLoaded(double minX, double minZ, double maxX, double maxZ) {
        return isLoaded(this.level, minX, minZ, maxX, maxZ);
    }

    /** Whether an area lies in land that is loaded: no look ahead may load any. */
    static boolean isLoaded(
            CollisionGetter level, double minX, double minZ, double maxX, double maxZ) {
        int lastX = SectionPos.blockToSectionCoord(maxX);
        int lastZ = SectionPos.blockToSectionCoord(maxZ);
        for (int x = SectionPos.blockToSectionCoord(minX); x <= lastX; x++) {
            for (int z = SectionPos.blockToSectionCoord(minZ); z <= lastZ; z++) {
                if (level.getChunkForCollisions(x, z) == null) {
                    return false;
                }
            }
        }
        return true;
    }

    /**
     * Marks the places of the path that hold an open gate, as the search marks those with an open
     * door. {@link DoorAim} reads the marked ones that are near in each tick, so a gate that closes
     * ends the line-up at once.
     *
     * <p>It looks at all places to which a straight way can lead, because none may go past a gate,
     * and at the places that the line-up knows from the last of them ({@code
     * ai.path.gate_lookahead_nodes}).
     */
    private void markGates(Path path) {
        int placesAhead = TravelKeys.pathGateLookaheadNodes();
        if (placesAhead == 0 || !(this.mob instanceof Dinosaur dinosaur)) {
            return;
        }
        this.gates =
                new DoorAim.Gates(
                        IS_GATE,
                        dinosaur.blockFilter(),
                        placesAhead,
                        TravelKeys.pathGateAlignBlocks(),
                        TravelKeys.pathGateLateralBlocks());
        float width = dinosaur.getBbWidth();
        int next = path.getNextNodeIndex();
        int last = Math.min(next + StraightWay.MOST_BLOCKS + placesAhead, path.getNodeCount() - 1);
        for (int i = next; i <= last; i++) {
            Node node = path.getNode(i);
            if (!this.isLoaded(node.x, node.z, node.x + width, node.z + width)) {
                return;
            }
            if (!(node instanceof DoorAim.DoorNode)
                    && !(node instanceof JumpEdge.Landing)
                    && this.gates.isOpenGateAt(this.level, node.asBlockPos(), width)) {
                path.replaceNode(i, new DoorAim.GateNode(node));
            }
        }
    }

    /**
     * Tells the move control what the way to the wanted position asks for: the speed for the next
     * bends ({@link BendBrake}), and whether the body would go on into a danger while it turns. A
     * body moves along its heading in a turn, so before a danger the control turns it on the spot.
     */
    private void aimIntoBend(Dinosaur dinosaur, HerdMoveControl control) {
        // Through a door it walks on the line. Else each place counts from some way off.
        double reach =
                this.isLinedUp ? 0 : REACH_SHARE * this.navigation.getMaxDistanceToWaypoint();
        double dx = control.getWantedX() - dinosaur.getX();
        double dz = control.getWantedZ() - dinosaur.getZ();
        double yaw = Math.toDegrees(Mth.atan2(dz, dx)) - 90;
        double angle = Mth.wrapDegrees(yaw - dinosaur.getYRot());
        double modifier = this.navigation.speedModifier();
        double bendModifier =
                BendBrake.modifier(
                        dinosaur,
                        this.navigation.getPath(),
                        this.straightWay == null
                                ? null
                                : this.straightWay.wayFrom(this.navigation.getPath()),
                        angle,
                        Math.sqrt(dx * dx + dz * dz),
                        reach,
                        modifier);
        double left = Math.abs(angle);
        boolean isTurning = left > HerdMoveControl.TURN_DEGREES;
        boolean rollsIntoDanger = left > STRAIGHT_DEGREES && this.rollsIntoDanger(dinosaur, left);
        if (rollsIntoDanger && !isTurning) {
            // Too little of the turn is left to stop for it, but the body would still roll over the
            // corner of a hazard beside its way. A slow body turns at once.
            bendModifier = Math.min(bendModifier, BendBrake.slowestModifier(dinosaur));
        }
        boolean hasNoCurve =
                isTurning
                        && !rollsIntoDanger
                        && this.hasNoCurve(dinosaur, angle, Math.min(modifier, bendModifier));
        control.walkOnPath(
                control.getWantedX(),
                control.getWantedY(),
                control.getWantedZ(),
                modifier,
                bendModifier,
                rollsIntoDanger && isTurning);
        if (hasNoCurve) {
            control.closeCurve();
        }
        control.aimFor(control.getWantedX(), control.getWantedZ(), reach);
    }

    /**
     * Whether a wall stands on the curve that the animal would walk in its turn. Then it has no
     * room for the curve, and turns where it stands: at the end of a wall the curve led a
     * Brachiosaurus round to the other side, and it stood before the wall. Only for a wide curve.
     *
     * <p>Cost: every {@value #CURVE_LOOK_TICKS} ticks of a turn one read of the area round the
     * curve, at most some 1,700 blocks for a Brachiosaurus. Only when a wall stands in it, the body
     * is tested along the curve too, in steps of half its width: up to 9 places of 608 blocks. The
     * animals of a herd that begin to turn in one tick spread their looks from there on.
     *
     * @param angle how far it turns, in degrees; below 0 to its left
     * @param modifier the speed modifier at which it would walk the curve
     */
    private boolean hasNoCurve(Dinosaur dinosaur, double angle, double modifier) {
        double walk = dinosaur.walkBlocksPerTick();
        if (this.isLinedUp
                || !Double.isNaN(this.swimRow())
                || BendBrake.speedOf(dinosaur) > CURVE_PACE * walk) {
            return false;
        }
        double wanted =
                GroundSpeed.groundSpeed(
                        modifier, dinosaur.getAttributeValue(Attributes.MOVEMENT_SPEED));
        double radius = dinosaur.turnCircle().radiusBlocks(Math.min(wanted, walk));
        if (radius <= WIDE_CURVE_BLOCKS) {
            return false;
        }
        long now = this.level.getGameTime();
        if (now >= this.nextCurveTime) {
            this.nextCurveTime =
                    now
                            + CURVE_LOOK_TICKS
                            - Math.floorMod(now + dinosaur.getId(), CURVE_LOOK_TICKS);
            this.isCurveClosed = this.meetsWallOnCurve(dinosaur, angle, radius);
        }
        return this.isCurveClosed;
    }

    private boolean meetsWallOnCurve(Dinosaur dinosaur, double angle, double radius) {
        AABB body = dinosaur.getBoundingBox();
        BlockFilter filter = dinosaur.blockFilter();
        double blocks = Math.toRadians(Math.abs(angle)) * radius;
        int steps = Mth.ceil(blocks / Math.max(body.getXsize() / 2, TOUCH_BLOCKS));
        List<AABB> places = new ArrayList<>(steps);
        AABB area = body;
        for (int step = 1; step <= steps; step++) {
            double turned = angle * step / steps;
            Vec3 way = TurnCircle.wayOnCurve(dinosaur.getYRot(), turned, radius);
            AABB place = body.move(way);
            places.add(place);
            area = area.minmax(place);
        }
        // A data pack can ask for a curve of 32 blocks. No look may load land.
        if (!this.isLoaded(area.minX, area.minZ, area.maxX, area.maxZ)
                || !this.meetsWall(dinosaur, area, filter)) {
            return false;
        }
        for (AABB place : places) {
            if (this.meetsWall(dinosaur, place, filter)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Whether the body would go on over an edge, or into a hazard that is new to it ({@link
     * BlockReads#entersHazard}), before it comes to rest from its real speed. A body that stands is
     * tested as if it walked at its slowest, else it would creep to the edge while it turns. A
     * swimmer cannot fall. Land that is not loaded counts as a danger: after a hard push the look
     * goes that far.
     *
     * <p>Above its walk, on a wide curve, and in a turn to a place behind it, also a wall ahead is
     * a danger ({@link #meetsWall}): the straight run of a hunter goes past the bend at the corner
     * of a pen, and the curve of a Brachiosaurus swings 3 blocks wide. It would walk into the
     * fence.
     *
     * @param degreesLeft how much of the turn is left, 0 to 180
     */
    private boolean rollsIntoDanger(Dinosaur dinosaur, double degreesLeft) {
        return this.rollsInto(dinosaur, countsWalls(dinosaur, degreesLeft));
    }

    private static boolean countsWalls(Dinosaur dinosaur, double degreesLeft) {
        if (degreesLeft <= HerdMoveControl.TURN_DEGREES) {
            return false;
        }
        double walk = dinosaur.walkBlocksPerTick();
        return degreesLeft > TURN_ROUND_DEGREES
                || BendBrake.speedOf(dinosaur) > walk
                || dinosaur.turnCircle().radiusBlocks(walk) > WIDE_CURVE_BLOCKS;
    }

    /**
     * As {@link #rollsIntoDanger}, but no wall counts. For an animal that has no path: the guard of
     * its herd stops it 0.6 blocks before a wall in each tick, also in a turn.
     */
    boolean rollsOffLand(Dinosaur dinosaur) {
        return this.rollsInto(dinosaur, false);
    }

    private boolean rollsInto(Dinosaur dinosaur, boolean countsWalls) {
        if (!Double.isNaN(this.swimRow())) {
            return false;
        }
        AABB body = dinosaur.getBoundingBox();
        BlockFilter filter = dinosaur.blockFilter();
        double leastRoll =
                BendBrake.rollBlocks(
                        GroundSpeed.MIN_WALK_BLOCKS_PER_TICK, BodyMass.brakingTicks(dinosaur));
        // One move more: an animal that does not brake now does so in the next tick at best.
        double roll =
                Math.max(leastRoll, BendBrake.rollBlocks(dinosaur) + BendBrake.speedOf(dinosaur));
        Vec3 way = Vec3.directionFromRotation(0, dinosaur.getYRot()).scale(roll);
        AABB sweep = body.expandTowards(way);
        if (!this.isLoaded(sweep.minX, sweep.minZ, sweep.maxX, sweep.maxZ)) {
            return true;
        }
        int steps = Mth.ceil(roll / LOOK_AHEAD_STEP);
        for (int step = 1; step <= steps; step++) {
            AABB ahead = body.move(way.scale((double) step / steps));
            if (!BlockReads.fullSupport(this.level, ahead, filter)
                    || BlockReads.entersHazard(this.level, body, ahead, filter)
                    || (countsWalls && this.meetsWall(dinosaur, ahead, filter))) {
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
     * <p>Cost: the look ahead asks this 1 to 3 times in a tick, only while a body above its walk or
     * with a wide curve has more than 15 degrees to turn, or any body more than 90. That reads at
     * most 112 blocks (Velociraptor), 426 (Tyrannosaurus) or 608 (Brachiosaurus) in such a tick.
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
