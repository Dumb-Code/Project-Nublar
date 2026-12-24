package net.dumbcode.projectnublar.entity.dinosaur.ai.util;

import java.util.List;
import java.util.Set;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.JumpRules;
import net.dumbcode.projectnublar.entity.dinosaur.LabHatchling;
import net.dumbcode.projectnublar.entity.dinosaur.PathCosts;
import net.dumbcode.projectnublar.entity.dinosaur.WaterNodes;
import net.dumbcode.projectnublar.entity.dinosaur.ai.NeedWalkNavigation;
import net.dumbcode.projectnublar.entity.dinosaur.ai.WaterSpots;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.BodyFit;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.HerdMoveControl;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.JumpFlight;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.MoveOperation;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.TurnBrake;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.PathNavigationRegion;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.pathfinder.PathFinder;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.tslat.smartbrainlib.util.BrainUtil;
import org.jetbrains.annotations.Nullable;

/**
 * The dinosaurs' navigation: vanilla's ground navigation with the mod's path search
 * ({@link FenceAwareNodeEvaluator}) and ten changes of its own.
 * <ul>
 *   <li><b>Goal tolerance</b> (row B53b, {@link #reachRange}): a wide body reaches its goal when it is near it,
 *       because it cannot stand on a goal in a niche that is narrower than the body. In water in which the animal
 *       swims it comes no nearer than the surface.</li>
 *   <li><b>Bank toll</b> (D743, {@link TollPathFinder}): a path pays for each step between land and water.</li>
 *   <li><b>Second search near water</b> (D384, {@link #searchAgain}): a walk to food, to water or to prey that finds no
 *       way near water searches once more, with a low price for deep water and no toll. When that finds no way too,
 *       the next second search for the same goal waits {@value #RETRY_WAIT_TICKS} ticks.</li>
 *   <li><b>Slow swimmers</b> ({@link #doStuckDetection}): a swimmer is stuck by its speed in water, not on land.</li>
 *   <li><b>Climb out of the water</b> and <b>jump</b> ({@link #isInAir}): the path waits for the end of it.</li>
 *   <li><b>Two-block jump</b> (D754, {@link #walkToTakeOff}, {@link JumpEdge}): at the last place before a jump the
 *       animal tests the flight again from where it stands, and jumps. When it cannot jump there, it plans another
 *       way.</li>
 *   <li><b>Open doors</b> (row B52b, {@link DoorAim}): the search marks each path node whose footprint holds an
 *       open door. From 3 blocks before such a node to 1 block past it the body walks on the middle line of the
 *       free part of the opening, beside the door's panel. The doors are read again in each of these ticks, so a
 *       door that closes ends this at once. A path with no marked node reads no block for it.</li>
 *   <li><b>Places of the path</b> ({@link #followThePath}): a wide body reaches a path node where it walks to, and it
 *       walks on to the last one.</li>
 *   <li><b>Straight run</b> ({@link #runStraight}): on open ground a hunter runs straight at a place farther
 *       on along its path, and not from block centre to block centre.</li>
 *   <li><b>Turns</b> ({@link #turnSpeed}, {@link TurnBrake}): an animal slows down when the next place lies inside its
 *       turning circle, and at an edge or a hazard it turns on the spot. Without this a large hunter walks round the
 *       place, also over an edge beside it.</li>
 * </ul>
 */
public class FenceAwareNavigation extends GroundPathNavigation implements NeedWalkNavigation {

    /** How near a wide body comes to the end of its path, in blocks on each axis. */
    private static final float END_TOLERANCE = 0.5F;
    /** The longest straight run of a hunter, in blocks. */
    private static final int STRAIGHT_BLOCKS = 4;
    /** A place of the path this much higher or lower than the body can lie on another floor. In blocks. */
    private static final double LEVEL_BLOCKS = 1.0;
    /** The part of the swim price that counts in a second search. */
    private static final float RETRY_SWIM_SHARE = 0.25F;
    /** A search so near the goal of a need walk belongs to that walk. In blocks on each axis. */
    private static final int NEED_GOAL_BLOCKS = 1;
    /** A search so near the prey belongs to the hunt: the prey moves while the hunter plans. In blocks on each axis. */
    private static final int PREY_BLOCKS = 2;
    /** Water so near the start or the goal of a search can be what stops it. In blocks on each axis. */
    private static final int NEAR_WATER_BLOCKS = 4;
    /** So long after a second search that found no way there is no other one for the same goal. In ticks. */
    private static final int RETRY_WAIT_TICKS = 40;
    /**
     * An animal jumps from here to the middle of its take-off place, in blocks on each axis. The guard of a herd stops
     * a Velociraptor 0.5 blocks before the middle, because the fence is in front of it.
     */
    private static final double TAKE_OFF_BLOCKS = 0.6;
    /** An animal so near the middle of its take-off place gets no nearer. In blocks on each axis. */
    private static final double MIDDLE_BLOCKS = 0.1;
    /** An animal that could not jump for so long at its take-off place takes another way. In ticks. */
    private static final int TAKE_OFF_TICKS = 20;
    /** So long after a jump that failed the animal does not jump from the same place. In ticks. */
    private static final int REFUSED_JUMP_TICKS = 100;
    /** Vanilla plans a path again only so long after the last time. In ticks. */
    private static final int PLAN_GAP_TICKS = 20;

    /** The number of no entity, for a walk to a place. */
    private static final int NO_PREY = -1;

    /** The ticks between two looks of vanilla at how far the animal came. */
    private static final int STUCK_CHECK_TICKS = 100;
    /** An animal that made less than this part of its way is stuck, as in vanilla. */
    private static final double STUCK_WAY_SHARE = 0.25;
    /**
     * The speed of a swimmer in blocks per tick, for a movement speed of 1: vanilla adds 0.02 of the movement speed in
     * each tick, and the water leaves four fifths of the motion.
     */
    private static final double SWIM_SPEED = 0.1;

    /** The path finder. Vanilla's constructor makes it, before the fields of this class: so it has no value here. */
    private TollPathFinder tollFinder;
    /** The prices of water and fire for this animal. */
    private final PathCosts.Cache pathCosts = new PathCosts.Cache();
    /** The goal of the last walk to food or water, or null before the first. */
    private @Nullable BlockPos needGoal;
    /** The walk target of that walk. The walk is over when the animal has another one, or none. */
    private @Nullable WalkTarget needWalk;
    /** The last second search that found no way, or null before the first. */
    private @Nullable FailedRetry failedRetry;
    /** The place that a hunter last chose for a straight run, on the path of that time. */
    private @Nullable Node straightPlace;
    /** For how many ticks in a row the animal has been at a take-off place and could not jump. */
    private int takeOffTicks;
    /** Game time from which the next jump may start. */
    private long nextJumpTime;

    /**
     * A second search that found no way.
     *
     * @param goal   where the walk goes to
     * @param preyId the number of the prey that the walk hunts, or {@link #NO_PREY}
     * @param time   the game time of the search
     */
    private record FailedRetry(BlockPos goal, int preyId, long time) {
        /** Whether a walk has the same goal. Prey stays the same goal wherever it goes. */
        private boolean isFor(BlockPos otherGoal, int otherPreyId) {
            return this.preyId == otherPreyId
                    && (otherPreyId != NO_PREY || this.goal.distChessboard(otherGoal) <= NEED_GOAL_BLOCKS);
        }
    }

    public FenceAwareNavigation(Mob mob, Level level) {
        super(mob, level);
    }

    @Override
    protected PathFinder createPathFinder(int maxVisitedNodes) {
        FenceAwareNodeEvaluator evaluator = new FenceAwareNodeEvaluator();
        evaluator.setCanPassDoors(true);
        this.nodeEvaluator = evaluator;
        this.tollFinder = new TollPathFinder(evaluator, maxVisitedNodes, evaluator::isWet);
        return this.tollFinder;
    }

    /** Returns the place for the prices of this animal; only {@link PathCosts} reads and writes it. */
    public PathCosts.Cache pathCosts() {
        return this.pathCosts;
    }

    @Override
    public void needWalkGoal(BlockPos spot) {
        this.needGoal = spot.immutable();
        this.needWalk = this.walkTarget();
    }

    private @Nullable WalkTarget walkTarget() {
        return BrainUtil.getMemory(this.mob, MemoryModuleType.WALK_TARGET);
    }

    @Override
    protected @Nullable Path createPath(
            Set<BlockPos> targets, int radiusOffset, boolean above, int reachRange, float maxPathLength) {
        if (this.isInAir()) {
            return this.path;
        }
        float width = this.mob.getBbWidth();
        int range = this.wouldSwimAtOneOf(targets)
                ? swimReachRange(reachRange, width) : reachRange(reachRange, width);
        double toll = PathCosts.bankToll();
        this.tollFinder.setToll(toll);
        Path found = super.createPath(targets, radiusOffset, above, range,
                TollPathFinder.lengthLimit(maxPathLength, toll));
        // Vanilla gives the path in use back for the same target: no search ran, and its doors are marked.
        if (found == null || found == this.path) {
            return found;
        }
        this.markPlaces(found);
        if (found.canReach() || targets.size() != 1) {
            return found;
        }
        BlockPos goal = targets.iterator().next();
        int preyId = this.preyIdAt(goal);
        if ((preyId == NO_PREY && !this.isNeedGoal(goal)) || this.waitsToRetry(goal, preyId)) {
            return found;
        }
        BlockPos start = above ? this.mob.blockPosition().above() : this.mob.blockPosition();
        PathNavigationRegion region = this.regionAround(start, (int) (maxPathLength + radiusOffset));
        if (!isNearWater(region, start) && !isNearWater(region, found.getTarget())) {
            return found;
        }
        Path second = this.searchAgain(region, targets, range, maxPathLength, 1);
        if (second == null || !second.canReach()) {
            this.failedRetry = new FailedRetry(goal, preyId, this.level.getGameTime());
            return found;
        }
        this.markPlaces(second);
        return second;
    }

    /**
     * Whether the body climbs out of the water or jumps now, for at most some 20 ticks. In the air vanilla plans no
     * path, so a hunter whose prey moves would lose its walk, and vanilla takes a place for reached when the body is
     * above it.
     */
    private boolean isInAir() {
        MoveOperation operation = this.mob.getMoveControl() instanceof HerdMoveControl control
                ? control.moveOperation() : MoveOperation.NONE;
        return operation == MoveOperation.CLIMB_OUT || operation == MoveOperation.JUMP;
    }

    private boolean wouldSwimAtOneOf(Set<BlockPos> targets) {
        for (BlockPos target : targets) {
            if (this.mob instanceof Dinosaur dinosaur && WaterNodes.wouldSwimAt(dinosaur, target)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Returns the distance to its goal at which a search ends: at least half the block columns of the body.
     *
     * @param given the distance that the caller asked for, in blocks
     * @param width the hitbox width, in blocks
     */
    static int reachRange(int given, float width) {
        return Math.max(given, BodyFit.cells(width) / 2);
    }

    /**
     * Returns {@link #reachRange} for a goal in water in which the animal swims: one block more than half the columns.
     * It does not add the block to what the caller asked for: vanilla gives the range of a path back for its next
     * plan, so the range would grow with each plan.
     *
     * @param given the distance that the caller asked for, in blocks
     * @param width the hitbox width, in blocks
     */
    static int swimReachRange(int given, float width) {
        return Math.max(given, reachRange(0, width) + 1);
    }

    /** Whether a search belongs to a walk to food or water that still lasts. */
    private boolean isNeedGoal(BlockPos goal) {
        return this.needGoal != null && this.needGoal.distChessboard(goal) <= NEED_GOAL_BLOCKS
                && this.walkTarget() == this.needWalk;
    }

    /** The number of the prey that a search belongs to, or {@link #NO_PREY} for one that is no part of a hunt. */
    private int preyIdAt(BlockPos goal) {
        LivingEntity prey = this.mob.getTarget();
        return prey != null && prey.blockPosition().distChessboard(goal) <= PREY_BLOCKS ? prey.getId() : NO_PREY;
    }

    /** Whether the last second search for a goal found no way, and that was a short time ago. */
    private boolean waitsToRetry(BlockPos goal, int preyId) {
        return this.failedRetry != null && this.failedRetry.isFor(goal, preyId)
                && this.level.getGameTime() - this.failedRetry.time() < RETRY_WAIT_TICKS;
    }

    /**
     * Vanilla plans the path again after a block change near it, and takes the old path away first. While the body
     * climbs out of the water or jumps the path waits, so the new plan waits too.
     */
    @Override
    public void recomputePath() {
        if (this.isInAir()) {
            this.hasDelayedRecomputation = true;
            return;
        }
        super.recomputePath();
    }

    /** The blocks of a search: vanilla's cube round the start. It loads no chunk. */
    private PathNavigationRegion regionAround(BlockPos start, int radius) {
        return new PathNavigationRegion(this.level, start.offset(-radius, -radius, -radius),
                start.offset(radius, radius, radius));
    }

    private static boolean isNearWater(PathNavigationRegion region, BlockPos pos) {
        int near = NEAR_WATER_BLOCKS;
        for (BlockPos cell : BlockPos.betweenClosed(pos.offset(-near, -near, -near), pos.offset(near, near, near))) {
            if (WaterSpots.isWater(region.getBlockState(cell))) {
                return true;
            }
        }
        return false;
    }

    /**
     * The second search of a walk (D384): a low price for swim water and no bank toll. It asks the path finder itself,
     * because {@code createPath} gives the path in use back for the same target. The prices and the toll are the
     * normal ones again when it returns.
     *
     * @param maxPathLength the longest path, in blocks
     * @param visitedShare  the part of the visited nodes that this search may look at
     */
    private @Nullable Path searchAgain(PathNavigationRegion region, Set<BlockPos> targets, int reachRange,
                                       float maxPathLength, float visitedShare) {
        FenceAwareNodeEvaluator evaluator = (FenceAwareNodeEvaluator) this.nodeEvaluator;
        evaluator.setSwimShare(RETRY_SWIM_SHARE);
        this.tollFinder.setToll(0);
        try {
            return this.tollFinder.findPath(region, this.mob, targets, maxPathLength, reachRange, visitedShare);
        } finally {
            evaluator.setSwimShare(1);
            this.tollFinder.setToll(PathCosts.bankToll());
            if (this.mob instanceof Dinosaur dinosaur) {
                PathCosts.of(dinosaur).applyTo(dinosaur, 1);
            }
        }
    }

    /** Marks the places of a new path that hold an open door, and those that the animal reaches by a jump. */
    private void markPlaces(Path found) {
        FenceAwareNodeEvaluator evaluator = (FenceAwareNodeEvaluator) this.nodeEvaluator;
        for (int i = 0; i < found.getNodeCount(); i++) {
            Node node = found.getNode(i);
            if (evaluator.holdsOpenDoor(node)) {
                found.replaceNode(i, new DoorAim.DoorNode(node));
            } else if (i > 0 && evaluator.isJump(found.getNode(i - 1), node)) {
                found.replaceNode(i, new JumpEdge.Landing(node));
            }
        }
    }

    /**
     * Vanilla's rule, with one change: each distance is measured from the place that the body walks to
     * ({@link Path#getEntityPosAtNode}). Vanilla measures from the middle of the node's own block, half a block or more
     * beside that place for a body wider than a block, so a wide body can circle a node that it already stood on.
     * NeoForge corrects one of the two tests, so without this the loaders also walk differently.
     *
     * <p>A wide body walks on to {@link #END_TOLERANCE} from the last node; vanilla's half body width would end the
     * path of the widest species more than a block before it.
     *
     * <p>For a hunter the next place is the farthest one that it can run straight at. A swimmer has its feet deep
     * below the surface, where a swim node lies, so it reaches each place under the surface that it swims over.
     *
     * <p>The place before a jump is reached only by the jump.
     */
    @Override
    protected void followThePath() {
        if (this.isLandingAt(this.path.getNextNodeIndex() + 1)) {
            this.walkToTakeOff();
            return;
        }
        this.takeOffTicks = 0;
        if (this.mob.getTarget() != null) {
            this.runStraight();
        }
        Vec3 feet = this.getTempMobPos();
        Vec3 place = this.path.getNextEntityPos(this.mob);
        float width = this.mob.getBbWidth();
        this.maxDistanceToWaypoint = width > 0.75F ? width / 2.0F : 0.75F - width / 2.0F;
        if (width > 1.0F && this.path.getNextNodeIndex() == this.path.getNodeCount() - 1) {
            this.maxDistanceToWaypoint = END_TOLERANCE;
        }
        boolean isAtHeight = Math.abs(this.mob.getY() - place.y) < this.getMaxVerticalDistanceToWaypoint()
                || place.y <= this.swimRow();
        boolean isThere = isAtHeight && Math.abs(this.mob.getX() - place.x) < this.maxDistanceToWaypoint
                && Math.abs(this.mob.getZ() - place.z) < this.maxDistanceToWaypoint;
        if (isThere || this.canCutCorner(this.path.getNextNode().type) && this.isPast(feet, place)) {
            this.path.advance();
        } else if (this.isLandingAt(this.path.getNextNodeIndex()) && !this.isOver(place)) {
            // Something stopped the jump beside its landing, and no step leads there.
            this.giveUpJump(this.path.getNextNodeIndex() - 1);
            return;
        }
        this.doStuckDetection(feet);
    }

    // The jump.

    private boolean isLandingAt(int index) {
        return index < this.path.getNodeCount() && this.path.getNode(index) instanceof JumpEdge.Landing;
    }

    /**
     * Whether the body is in the air over the way to its take-off place, as after a step down. For a body in the air
     * vanilla takes the place below it for reached, and the path would go on to the landing without a jump.
     */
    private boolean isFallingToTakeOff() {
        return !this.isDone() && !this.canUpdatePath() && this.isLandingAt(this.path.getNextNodeIndex() + 1);
    }

    /** Whether the body is over a place, on its way down to it. */
    private boolean isOver(Vec3 place) {
        return this.mob.getY() > place.y && this.isWithin(place, this.maxDistanceToWaypoint);
    }

    private boolean isWithin(Vec3 place, double blocks) {
        return Math.abs(this.mob.getX() - place.x) <= blocks && Math.abs(this.mob.getZ() - place.z) <= blocks;
    }

    /**
     * Walks to the place from which the path jumps, and starts the jump there. It starts as soon as the flight from
     * where the body stands is free, and not before {@code movement.jump_gap_ticks} after the last start. A flight that
     * is still not free in the middle of the place, or after {@value #TAKE_OFF_TICKS} ticks, is given up: the animal
     * plans again and leaves out the jumps from this place for {@value #REFUSED_JUMP_TICKS} ticks. While another
     * operation has the body, vanilla's next plan decides.
     */
    private void walkToTakeOff() {
        Vec3 place = this.path.getNextEntityPos(this.mob);
        boolean isThere = Math.abs(this.mob.getY() - place.y) < this.getMaxVerticalDistanceToWaypoint()
                && this.isWithin(place, TAKE_OFF_BLOCKS);
        if (isThere && this.mob.onGround() && this.level.getGameTime() >= this.nextJumpTime
                && this.mob.getMoveControl() instanceof HerdMoveControl control
                && this.mob instanceof Dinosaur dinosaur && !dinosaur.isSitting() && !dinosaur.isResting()) {
            if (control.moveOperation() != MoveOperation.NONE) {
                this.recomputePath();
                return;
            }
            if (this.startJump(dinosaur, control)) {
                this.path.advance();
                this.takeOffTicks = 0;
                return;
            }
            this.takeOffTicks++;
            if (this.takeOffTicks >= TAKE_OFF_TICKS || this.isWithin(place, MIDDLE_BLOCKS)) {
                this.giveUpJump(this.path.getNextNodeIndex());
                return;
            }
        }
        this.doStuckDetection(this.getTempMobPos());
    }

    /** Starts the jump to the next but one place of the path when its flight is free now. */
    private boolean startJump(Dinosaur dinosaur, HerdMoveControl control) {
        int next = this.path.getNextNodeIndex();
        Vec3 aim = this.path.getEntityPosAtNode(this.mob, next + 1);
        JumpEdge.Jumper body = JumpEdge.Jumper.of(dinosaur);
        if (body == null || LabHatchling.blocksMove(dinosaur, aim.x, aim.z)) {
            return false;
        }
        JumpEdge edge = JumpEdge.findBetween(this.level, FenceJump.IN_WORLD, body, this.path.getNodePos(next),
                dinosaur.getY(), this.path.getNodePos(next + 1));
        if (edge == null) {
            return false;
        }
        List<AABB> plan = edge.plan(body, dinosaur.getBoundingBox());
        if (!JumpEdge.isWayFree(this.level, FenceJump.IN_WORLD, plan)
                || !control.request(MoveOperation.JUMP, new JumpFlight(plan))) {
            return false;
        }
        this.nextJumpTime = this.level.getGameTime() + JumpRules.gapTicks();
        return true;
    }

    /** Plans the path to the same goal again in this tick, with no jump from a place of the path. */
    private void giveUpJump(int takeOff) {
        long now = this.level.getGameTime();
        this.takeOffTicks = 0;
        ((FenceAwareNodeEvaluator) this.nodeEvaluator).refuseJumpsFrom(
                this.path.getNodePos(Math.max(takeOff, 0)), now + REFUSED_JUMP_TICKS);
        this.timeLastRecompute = now - PLAN_GAP_TICKS - 1;
        this.recomputePath();
    }

    // Swimmers and turns.

    /**
     * Vanilla's two checks that end the path of an animal that gets no further. Both count with the speed on land, and
     * so they also end the path of a swimmer that gets on well. For a swimmer the way of the last
     * {@value #STUCK_CHECK_TICKS} ticks is measured by its speed in water, and the time limit, which vanilla counts
     * for the whole path, starts again at each place.
     */
    @Override
    protected void doStuckDetection(Vec3 feet) {
        if (!Double.isNaN(this.swimRow())) {
            if (this.tick - this.lastStuckCheck > STUCK_CHECK_TICKS) {
                double way = STUCK_CHECK_TICKS * SWIM_SPEED * this.mob.getSpeed();
                if (feet.distanceTo(this.lastStuckCheckPos) >= STUCK_WAY_SHARE * way) {
                    this.lastStuckCheck = this.tick;
                }
                // Without a new start of the ticks, vanilla looks now, sees no way at all and ends the path.
                this.lastStuckCheckPos = feet;
            }
            if (!this.path.isDone() && !this.path.getNextNodePos().equals(this.timeoutCachedNode)) {
                this.timeoutTimer = 0;
            }
        }
        super.doStuckDetection(feet);
    }

    /** The row of the swim node in which the animal swims; NaN, which no place is below, while it does not swim. */
    private double swimRow() {
        return this.mob instanceof Dinosaur dinosaur ? WaterNodes.swimRow(dinosaur) : Double.NaN;
    }

    /** Vanilla's place of the animal on its path. A swimmer is at the surface, as the swim nodes are. */
    @Override
    protected Vec3 getTempMobPos() {
        double row = this.swimRow();
        return Double.isNaN(row) ? super.getTempMobPos() : new Vec3(this.mob.getX(), row, this.mob.getZ());
    }

    /** Vanilla's test whether the body went past a place: the place lies behind it, on the way to the one after. */
    private boolean isPast(Vec3 feet, Vec3 place) {
        int after = this.path.getNextNodeIndex() + 1;
        if (after >= this.path.getNodeCount() || !feet.closerThan(place, 2.0)) {
            return false;
        }
        Vec3 back = place.subtract(feet);
        Vec3 on = this.path.getEntityPosAtNode(this.mob, after).subtract(feet);
        boolean isNear = on.lengthSqr() < back.lengthSqr() || back.lengthSqr() < 0.5;
        return isNear && on.normalize().dot(back.normalize()) < 0.0;
    }

    /**
     * Vanilla walks to the next path node. Near an open door the body walks on the door's line instead, and in a turn
     * it slows down. While the body climbs out of the water or jumps the path waits: no place is reached, and no walk
     * is stuck.
     */
    @Override
    public void tick() {
        if (this.isInAir()) {
            return;
        }
        if (this.isFallingToTakeOff()) {
            Vec3 place = this.path.getNextEntityPos(this.mob);
            this.mob.getMoveControl().setWantedPosition(place.x, this.getGroundY(place), place.z, this.speedModifier);
            return;
        }
        super.tick();
        if (this.isDone() || this.isInAir()) {
            return;
        }
        MoveControl<?> control = this.mob.getMoveControl();
        Vec3 aim = DoorAim.steer(this.level, this.path, this.mob.position(), this.mob.getBbWidth());
        if (aim != null) {
            control.setWantedPosition(aim.x, this.getGroundY(aim), aim.z, this.speedModifier);
        }
        if (this.mob instanceof Dinosaur dinosaur) {
            control.setWantedPosition(control.getWantedX(), control.getWantedY(), control.getWantedZ(),
                    this.turnSpeed(dinosaur, control.getWantedX(), control.getWantedZ()));
        }
    }

    /**
     * Ends the path. Vanilla keeps a new plan that it still owes; here that plan belongs to the hunt that ends, and
     * the animal would walk to the old place of its prey.
     */
    @Override
    public void stop() {
        super.stop();
        this.hasDelayedRecomputation = false;
        this.straightPlace = null;
    }

    /**
     * Makes the farthest place of the path that the body can run straight at the next one. A path goes from block
     * centre to block centre, so behind prey that flees at a slant to the grid it bends at most of its places. A body
     * that turns slowly swings from side to side on it and loses a tenth of its speed.
     */
    private void runStraight() {
        int next = this.path.getNextNodeIndex();
        for (int i = Math.min(next + STRAIGHT_BLOCKS, this.path.getNodeCount() - 1); i > next; i--) {
            if (this.isStraightWayFree(this.path.getEntityPosAtNode(this.mob, i))) {
                this.path.setNextNodeIndex(i);
                this.straightPlace = this.path.getNode(i);
                return;
            }
        }
        if (this.path.getNextNode() == this.straightPlace
                && !this.isStraightWayFree(this.path.getNextEntityPos(this.mob))) {
            // The body was pushed aside, or a block changed. Vanilla plans a new path at its next tick.
            this.hasDelayedRecomputation = true;
        }
    }

    /**
     * Whether the way to a place is short, free and level, with ground under all of it and no block that the path
     * search avoids. The lane is the box round the way, so it is wider than the way itself.
     */
    private boolean isStraightWayFree(Vec3 place) {
        Vec3 way = place.subtract(this.mob.position());
        if (Math.abs(way.y) > LEVEL_BLOCKS || way.horizontalDistanceSqr() > STRAIGHT_BLOCKS * STRAIGHT_BLOCKS) {
            return false;
        }
        AABB lane = this.mob.getBoundingBox().expandTowards(way.x, 0, way.z);
        return this.level.noCollision(this.mob, lane) && BodyFit.fullSupport(this.level, lane)
                && !BodyFit.touchesHazard(this.level, lane);
    }

    /**
     * Returns the speed modifier for the way to a place. A body moves along its heading while it turns, so a turn that
     * takes more than one tick is made on the spot before an edge or a hazard; elsewhere {@link TurnBrake} gives the
     * speed.
     */
    private double turnSpeed(Dinosaur dinosaur, double x, double z) {
        double dx = x - dinosaur.getX();
        double dz = z - dinosaur.getZ();
        double yaw = Math.toDegrees(Mth.atan2(dz, dx)) - 90;
        double angle = Mth.wrapDegrees(yaw - dinosaur.getYRot());
        double maxTurn = dinosaur.maxTurnDegrees();
        double speed = dinosaur.getAttributeValue(Attributes.MOVEMENT_SPEED);
        if (Math.abs(angle) > maxTurn && this.rollsIntoDanger(dinosaur, speed)) {
            return 0;
        }
        return TurnBrake.modifier(this.speedModifier, speed, maxTurn, angle, Math.sqrt(dx * dx + dz * dz));
    }

    /** Whether the body would go on over an edge, or into a hazard that it does not touch yet. A swimmer cannot. */
    private boolean rollsIntoDanger(Dinosaur dinosaur, double speed) {
        if (!Double.isNaN(this.swimRow())) {
            return false;
        }
        AABB body = dinosaur.getBoundingBox();
        double roll = TurnBrake.rollBlocks(this.speedModifier, speed);
        AABB ahead = body.move(Vec3.directionFromRotation(0, dinosaur.getYRot()).scale(roll));
        return !BodyFit.fullSupport(this.level, ahead)
                || (BodyFit.touchesHazard(this.level, ahead) && !BodyFit.touchesHazard(this.level, body));
    }
}
