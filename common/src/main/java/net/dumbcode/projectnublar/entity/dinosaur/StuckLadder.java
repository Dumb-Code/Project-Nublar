package net.dumbcode.projectnublar.entity.dinosaur;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.entity.dinosaur.DinoMoveControl.StuckRung;
import net.dumbcode.projectnublar.entity.dinosaur.ai.SearchResult;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.action.ChaseWalk;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.CurveStep;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.CurveStep.Curve;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.CurveStep.Limits;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.CurveStep.Pose;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.FenceAwareNavigation;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.FenceAwareNodeEvaluator;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.LowPose;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.OrderProgress;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.OrderProgress.Answer;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.SweptBody;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.Util;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.tslat.smartbrainlib.util.BrainUtil;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * What an animal does whose order does not get on (F2.2, rule 7). It keeps the order ({@link
 * OrderProgress}) of its walk target, or of the path that it goes along with no walk target: the
 * order begins, hears once per tick how far the animal is, and ends here. The order counts the
 * tries and their time; each of its three tries is another step:
 *
 * <ol>
 *   <li><b>A new path</b> to the same goal, round the place that it did not get to ({@link
 *       #askPath}).
 *   <li><b>The free way</b>: it walks to the end of the longest free run of the 8 directions to
 *       which it can turn ({@link #longestRun}), and asks its path from there. Outside a lane it
 *       goes straight back only when no other run is free and something holds it.
 *   <li><b>The snap</b>: it is set on a free spot at most a block or so away ({@link SnapRung}),
 *       and asks its path from there. That is for an animal that something holds: it did not get on
 *       along a whole path to its goal, or it has no way out to any side. One that got away on its
 *       free way, and one whose paths only end short of the goal, are not set anywhere.
 * </ol>
 *
 * <p>A try is due when the order is overdue, when a corner of its way failed, or when its path
 * ended short of the goal. A new path that ends no nearer to the goal than the last one is not
 * walked, and the next try follows in the next tick. With no try left an animal that ducks has one
 * more search ({@link FenceAwareNavigation#searchLast}). Then the order ends with "no way" ({@link
 * #endWithNoWay}).
 *
 * <p>The clock stands while the animal eats, drinks, attacks, rests, rides, has a rider, is on a
 * lead or waits for a search. A swimmer has no free way and no snap: each try of it is a new path.
 *
 * <p>A part of {@link DinoMoveControl}, which keeps the order of the tick. The server thread only.
 *
 * <p>Cost: one look at the path and at the walk target in each tick for each animal, so it grows
 * with their number. A try costs one path search, and the second one 64 stand tests at most and the
 * tests of a curve for each direction to which the animal cannot turn.
 */
final class StuckLadder {
    /**
     * The mod's logger, by its name: a read of {@code Constants.LOG} would close a new package
     * cycle.
     */
    private static final Logger LOG = LoggerFactory.getLogger(Constants.MOD_NAME);

    /** A path that ends so near to a goal on each axis is one to that goal: the library's rule. */
    private static final int SAME_GOAL_BLOCKS = 2;

    /** With its bends a longer way takes this many times the time of a straight one (a guess). */
    private static final double DETOUR_TIME = 2;

    /** An animal that walks so far on its free way is held by no block, in blocks (a guess). */
    private static final double FREED_BLOCKS = 2;

    /** A run of fewer steps is no way out, so an animal with no such run is held. */
    private static final int LEAST_RUN_STEPS = 2;

    /** Two bodies with a gap of this touch, in blocks (a guess): each tick they push apart. */
    private static final double TOUCH_BLOCKS = 0.1;

    /** The most steps of a run, of a block each. */
    private static final int MAX_RUN_STEPS = 8;

    /** A run goes down at most so far in one step, in blocks. */
    private static final double MAX_RUN_DROP = 2;

    /** The animal walks to the end of a run for at most so many ticks. */
    private static final int RUN_TICKS = 60;

    /** An animal so near the end of its run stands there, in blocks (start value). */
    private static final double RUN_END_BLOCKS = 0.5;

    /** A curve to the end of a run is tested in parts of this length, in blocks. */
    private static final double CURVE_STEP_BLOCKS = 0.25;

    /** The part of a slanted step along x and along z: the step is a block long too. */
    private static final double SLANT = Math.sqrt(0.5);

    /** The 8 directions of a run, x and z after each other. */
    private static final double[] DIRECTIONS = {
        1, 0, SLANT, SLANT, 0, 1, -SLANT, SLANT, -1, 0, -SLANT, -SLANT, 0, -1, SLANT, -SLANT
    };

    private final Dinosaur dinosaur;
    private final DinoMoveControl control;

    /** The number of the order that the fields below belong to ({@link OrderProgress#order}). */
    private int order;

    /** Where the animal was at the last look. */
    private Vec3 lastPlace = Vec3.ZERO;

    /** Where its goal was at the last look. */
    private BlockPos goal = BlockPos.ZERO;

    /**
     * How often its walk was stopped, at the last look and with the stops of the tries ({@link
     * FenceAwareNavigation#stops}). When it is more now, somebody else stopped it.
     */
    private int stops;

    /** How far the goal went away from the animal while it had a way to it, in blocks. */
    private double goalMoved;

    /** Whether this order had a path to its goal. */
    private boolean hadWay;

    /**
     * Whether an animal that had a path to its goal found no way there. Then the next such path
     * does not end the time since which it finds none: that order would fail again.
     */
    private boolean isWayUseless;

    /** The path of the last look, its next place then, and the way from there to the goal. */
    private @Nullable Path path;

    private int place;
    private double blocksBehindPlace;

    /** The path that a try brought and looked at ({@link OrderProgress#mayWalk}), or null. */
    private @Nullable Path judged;

    /** The goal of the last path that ended short of it. */
    private BlockPos shortGoal = BlockPos.ZERO;

    /** A new path is asked for, and no search has run for it yet. */
    private boolean asksPath;

    /** Whether that is the last search of the order. */
    private boolean isLastAsk;

    /** Whether the last search is for any path, and not only for a low one. */
    private boolean isLastForAny;

    /** Whether the last try brought nothing, so the next one is due. */
    private boolean hasTryFailed;

    /**
     * Whether the animal did not get on along a whole path to its goal since its last progress, and
     * no other body was in its way.
     */
    private boolean isHeld;

    /** The place that the animal did not get to, which the new path goes round. */
    private BlockPos heldAt = BlockPos.ZERO;

    /** The goal of the last search that was refused, or null when none waits. */
    private @Nullable BlockPos askedGoal;

    /** The end of the run to which the animal walks, or null while it walks none. */
    private @Nullable Vec3 runEnd;

    /** How far the animal walked on its run. */
    private double runBlocks;

    /** The game time at which the run ends, whatever holds the animal. */
    private long runLimit;

    /** Whether the run goes straight back. */
    private boolean isRunBack;

    /** How far it walked forward since it last went backward, over all its orders. */
    private double forwardBlocks = Double.POSITIVE_INFINITY;

    /** Whether the animal got away on its last run, and has no new way since. */
    private boolean hasRunFree;

    StuckLadder(Dinosaur dinosaur, DinoMoveControl control) {
        this.dinosaur = dinosaur;
        this.control = control;
    }

    /** Returns the try of the order that the animal is at, {@code NONE} while it gets on. */
    StuckRung rung() {
        OrderProgress order = this.dinosaur.orderProgress();
        if (!order.isRunning() && order.answer() != Answer.NO_WAY) {
            return StuckRung.NONE;
        }
        return switch (order.triesLeft()) {
            case 0 -> StuckRung.SNAP;
            case 1 -> StuckRung.FREE_WAY;
            case 2 -> StuckRung.NEW_PATH;
            default -> StuckRung.NONE;
        };
    }

    // The tick.

    /**
     * The last step of the tick, after the body has its own step.
     *
     * @param ownMove the signed way that the body made by its own power in the last tick
     */
    void tick(ServerLevel level, double ownMove) {
        OrderProgress order = this.dinosaur.orderProgress();
        long now = level.getGameTime();
        if (this.dinosaur.isPassenger()) {
            // Its navigation is now that of the mob that it rides.
            order.pause(now);
            return;
        }
        double way = this.wayMade(ownMove);
        this.forwardBlocks = way < 0 ? 0 : this.forwardBlocks + way;
        BlockPos goal = this.goal(order);
        if (goal == null || this.isThere(goal)) {
            this.rest(order, goal == null ? Answer.NONE : Answer.ARRIVED);
            return;
        }
        this.follow(order, goal, now);
        if (this.isBusy()) {
            order.pause(now);
            this.endRun(true);
            this.leaveLine();
            return;
        }
        if (this.navigation().isWaitingForSearch()) {
            order.pause(now);
        }
        this.noteWay(order, way, now);
        this.runBlocks += Math.abs(way);
        if (way < 0) {
            order.noteWentBack();
        }
        if (this.runEnd != null && this.isRunOver(now)) {
            this.endRun(true);
        }
        if (this.asksPath) {
            this.askPath(level);
        } else if (this.runEnd == null
                && !this.navigation().isBackingOut()
                && this.isTryDue(order, way, now)) {
            this.nextTry(level);
        }
    }

    /** The own way of the last tick, as far as it lasted: an animal that is set back made none. */
    private double wayMade(double ownMove) {
        Vec3 here = this.dinosaur.position();
        double moved = Math.hypot(here.x - this.lastPlace.x, here.z - this.lastPlace.z);
        double blocks = Math.min(Math.abs(ownMove), moved);
        this.lastPlace = here;
        return Math.copySign(blocks, ownMove);
    }

    /** Where the animal wants to go now, or null when it wants to go nowhere. */
    private @Nullable BlockPos goal(OrderProgress order) {
        WalkTarget walk = this.walkTarget();
        if (walk != null) {
            return walk.getTarget().currentBlockPosition();
        }
        Path path = this.navigation().getPath();
        if (path != null && !path.isDone()) {
            return path.getTarget();
        }
        return this.isBetweenPaths(order) ? this.goal : null;
    }

    /**
     * Whether a try took the path of a walk away that has no walk target. The order goes on over
     * the free run and the search after it, as with a walk target, until somebody stops the walk.
     */
    private boolean isBetweenPaths(OrderProgress order) {
        return (this.runEnd != null || this.asksPath || this.hasTryFailed)
                && order.owner() instanceof Path
                && this.navigation().stops() == this.stops;
    }

    /** Takes the path away for a try. The walk goes on. */
    private void leavePath() {
        this.navigation().stop();
        this.stops = this.navigation().stops();
    }

    private @Nullable WalkTarget walkTarget() {
        return BrainUtil.getMemory(this.dinosaur, MemoryModuleType.WALK_TARGET);
    }

    /** Whether the walk is over: by the rule of its behaviour, or at the end of a path to there. */
    private boolean isThere(BlockPos goal) {
        WalkTarget walk = this.walkTarget();
        if (walk != null && ChaseWalk.isThere(this.dinosaur, walk)) {
            return true;
        }
        Path path = this.navigation().getPath();
        return path != null && path.isDone() && path.canReach() && leadsTo(path, goal);
    }

    /** Whether a path is one to a goal, which can have moved a little since. */
    private static boolean leadsTo(Path path, BlockPos goal) {
        BlockPos target = path.getTarget();
        return Math.abs(target.getX() - goal.getX()) <= SAME_GOAL_BLOCKS
                && Math.abs(target.getZ() - goal.getZ()) <= SAME_GOAL_BLOCKS;
    }

    /** The animal wants to get nowhere now, or it is there. */
    private void rest(OrderProgress order, Answer answer) {
        this.hasTryFailed = false;
        this.dropAsk();
        this.endRun(false);
        this.path = null;
        if (order.isRunning()) {
            order.end(answer);
        }
    }

    /** Begins the order of a goal, or goes on with the one that runs. */
    private void follow(OrderProgress order, BlockPos goal, long now) {
        Object owner = this.walkTarget();
        if (owner == null) {
            Path path = this.navigation().getPath();
            owner = path == null ? order.owner() : path;
        }
        order.begin(owner, null, goal, now);
        this.stops = this.navigation().stops();
        if (order.order() != this.order) {
            this.order = order.order();
            this.goalMoved = 0;
            this.hadWay = false;
            this.isLastAsk = false;
            this.hasTryFailed = false;
            this.path = null;
            this.judged = null;
            this.dropAsk();
            // Its behaviour can have set it on its way to the new goal already.
            this.endRun(this.navigation().isDone());
            this.hasRunFree = false;
        } else if (this.path != null && this.path.canReach()) {
            this.goalMoved += this.blocksTo(goal) - this.blocksTo(this.goal);
        }
        this.goal = goal;
    }

    /** Returns how far the animal is from the middle of a block, on the level. */
    private double blocksTo(BlockPos pos) {
        double x = pos.getX() + 0.5 - this.dinosaur.getX();
        double z = pos.getZ() + 0.5 - this.dinosaur.getZ();
        return Math.hypot(x, z);
    }

    private static double levelDistance(BlockPos one, BlockPos other) {
        return Math.hypot(one.getX() - other.getX(), one.getZ() - other.getZ());
    }

    /** Whether something else has the animal: what it does on purpose, its rider or its lead. */
    private boolean isBusy() {
        return this.dinosaur.isVehicle()
                || this.dinosaur.isLeashed()
                || this.dinosaur.isStandingOnPurpose();
    }

    // How far it is.

    /**
     * Tells the order the way that is left: along the path, and from its end to the goal. The way
     * that the goal went away from an animal with a way to it does not count, so a hunter gets on
     * as long as it keeps up with its prey. Prey that walks to and fro goes nowhere. On a free run
     * the animal has no way to the goal.
     */
    private void noteWay(OrderProgress order, double way, long now) {
        Path path = this.navigation().getPath();
        if (path == null || path.isDone() || this.runEnd != null) {
            order.noteWayLeft(Double.POSITIVE_INFINITY, 0, now);
            return;
        }
        boolean isNew = path != this.path;
        if (isNew || path.getNextNodeIndex() != this.place) {
            this.path = path;
            this.place = path.getNextNodeIndex();
            this.blocksBehindPlace = blocksFrom(path, this.place);
        }
        double width = this.dinosaur.getBbWidth();
        Node next = path.getNextNode();
        double blocks =
                Math.hypot(
                                ProbeGrid.nodeCentre(next.x, width) - this.dinosaur.getX(),
                                ProbeGrid.nodeCentre(next.z, width) - this.dinosaur.getZ())
                        + this.blocksBehindPlace
                        + levelDistance(path.getEndNode().asBlockPos(), this.goal)
                        - this.goalMoved;
        if (isNew) {
            this.noteNewPath(order, blocks, now);
        }
        order.noteWayLeft(blocks, way, now);
    }

    private static double blocksFrom(Path path, int place) {
        double blocks = 0;
        for (int i = place + 1; i < path.getNodeCount(); i++) {
            Node from = path.getNode(i - 1);
            Node to = path.getNode(i);
            blocks += Math.hypot(to.x - from.x, to.z - from.z);
        }
        return blocks;
    }

    private void noteNewPath(OrderProgress order, double blocks, long now) {
        this.hasRunFree = false;
        // An effect can take all speed from an animal.
        double pace = Math.max(this.control.wantedPace(), GroundSpeed.MIN_WALK_BLOCKS_PER_TICK);
        order.grantDetour(blocks, DETOUR_TIME / pace, now);
        if (!this.path.canReach()) {
            this.noteShortPath(order);
            return;
        }
        if (this.walkTarget() == null || !leadsTo(this.path, this.goal)) {
            return;
        }
        this.hadWay = true;
        if (!BrainUtil.hasMemory(this.dinosaur, MemoryModuleType.CANT_REACH_WALK_TARGET_SINCE)) {
            this.isWayUseless = false;
        } else if (!this.isWayUseless) {
            BrainUtil.clearMemory(this.dinosaur, MemoryModuleType.CANT_REACH_WALK_TARGET_SINCE);
        }
    }

    /**
     * A new path that ends short uses the next try when its end is no nearer to the goal than the
     * last such end, whoever asked for it: a try, its behaviour, or a block that changed. The ends
     * of two ways to a goal that moved meanwhile tell nothing, and the clock bounds that walk.
     */
    private void noteShortPath(OrderProgress order) {
        BlockPos target = this.path.getTarget();
        boolean isSameGoal = target.distChessboard(this.shortGoal) <= 1;
        this.shortGoal = target;
        if (this.path != this.judged && !order.mayWalk(false, this.endBlocks(this.path))) {
            this.hasTryFailed |= isSameGoal;
        }
    }

    /** How far from the goal a path ends. */
    private double endBlocks(Path path) {
        return levelDistance(path.getEndNode().asBlockPos(), this.goal);
    }

    /**
     * Whether the next try is due: the last one brought nothing, the path ended short, or the order
     * has got no farther in its time. An animal in the middle of a long turn has the time of that
     * turn too, once.
     */
    private boolean isTryDue(OrderProgress order, double way, long now) {
        Path path = this.navigation().getPath();
        boolean endedShort = path != null && path.isDone() && !path.canReach();
        if (this.hasTryFailed || (endedShort && leadsTo(path, this.goal))) {
            return true;
        }
        if (!order.isOverdue(now)) {
            return false;
        }
        int turnTicks = way == 0 ? 0 : this.navigation().curveTicks();
        return turnTicks == 0 || !order.grantTime(turnTicks, now);
    }

    private FenceAwareNavigation navigation() {
        return this.dinosaur.ownNavigation();
    }

    // The tries.

    /** Uses the next try of the order. With none left the order ends. */
    private void nextTry(ServerLevel level) {
        OrderProgress order = this.dinosaur.orderProgress();
        Path path = this.navigation().getPath();
        boolean isHeldNow =
                !this.hasTryFailed
                        && path != null
                        && !path.isDone()
                        && path.canReach()
                        && !this.isBehindOther(path);
        this.isHeld = isHeldNow || (this.isHeld && order.triesLeft() < OrderProgress.TRIES);
        this.hasTryFailed = false;
        if (!order.useTry(level.getGameTime())) {
            this.askLast(level);
            return;
        }
        logEpisode(this.dinosaur, "does not get on; tries left: " + order.triesLeft());
        if (this.control.swims() || order.triesLeft() == 2) {
            this.askPathRound(level, this.placeAhead(this.goal));
        } else if (order.triesLeft() == 1) {
            this.startRun(level);
        } else {
            this.snap(level);
        }
    }

    /**
     * Whether another animal or a player touches this one, or stands in its next step along a path.
     * It goes away some time, so nothing sets this animal past it.
     */
    private boolean isBehindOther(Path path) {
        Vec3 next = ProbeGrid.placeOnPath(path, path.getNextNodeIndex(), this.dinosaur);
        Vec3 way = next.subtract(this.dinosaur.position()).horizontal();
        Vec3 step = way.length() > 1 ? way.normalize() : way;
        AABB room = this.dinosaur.bodyBoxInWorld().expandTowards(step).inflate(TOUCH_BLOCKS);
        return SweptBody.isBodyIn(this.dinosaur, room);
    }

    // A new path.

    /**
     * Returns the cell that the animal did not get into: the next place of its path, or the next
     * cell on the line to its goal. Its own cell would not do: each way out of it goes through a
     * neighbour of it, so each way would cost the same.
     */
    private BlockPos placeAhead(BlockPos goal) {
        BlockPos here = this.dinosaur.blockPosition();
        Path path = this.navigation().getPath();
        if (path != null && !path.isDone()) {
            int next = path.getNextNodeIndex();
            boolean isHere = path.getNodePos(next).equals(here);
            return path.getNodePos(isHere && next + 1 < path.getNodeCount() ? next + 1 : next);
        }
        Vec3 way = Vec3.atBottomCenterOf(goal).subtract(this.dinosaur.position());
        double blocks = way.horizontalDistance();
        return blocks < 1
                ? here
                : BlockPos.containing(
                        this.dinosaur.getX() + way.x / blocks,
                        this.dinosaur.getY(),
                        this.dinosaur.getZ() + way.z / blocks);
    }

    private void askPathRound(ServerLevel level, BlockPos cell) {
        this.heldAt = cell;
        this.asksPath = true;
        this.askPath(level);
    }

    /**
     * One more search, for an animal that ducks. Any other one has no way, unless its last path
     * just failed at a corner: that one is closed only now, and a way round it can be open. The
     * snap sets an animal on an edge, and its first path from there can lead along that edge.
     */
    private void askLast(ServerLevel level) {
        if (this.isLastAsk) {
            this.endWithNoWay(level);
            return;
        }
        Path path = this.navigation().getPath();
        this.isLastForAny = path != null && path.canReach() && this.navigation().hasPathFailed();
        this.leavePath();
        this.isLastAsk = true;
        this.asksPath = true;
        this.askPath(level);
    }

    /**
     * Asks for the new path to where the animal wants to go now. A search that the budget refused
     * is asked again in the next tick, and the animal keeps its old path until then; so does an
     * animal in the air. The walk behaviour takes the new path over from the navigation.
     */
    private void askPath(ServerLevel level) {
        FenceAwareNavigation search = this.navigation();
        if (!this.dinosaur.onGround() && !this.dinosaur.isInLiquid()) {
            return;
        }
        Path path;
        if (!this.isLastAsk) {
            path = search.searchAvoiding(this.goal, this.heldAt);
        } else if (this.isLastForAny) {
            path = search.createPath(this.goal, 0);
        } else {
            path = search.searchLast(this.goal);
        }
        OrderProgress order = this.dinosaur.orderProgress();
        if (search.lastResult() == SearchResult.REFUSED) {
            this.askedGoal = this.goal;
            order.pause(level.getGameTime());
            return;
        }
        this.asksPath = false;
        this.askedGoal = null;
        if (path == null
                || this.leadsThroughFence(level, path)
                || !order.mayWalk(path.canReach(), this.endBlocks(path))) {
            this.hasTryFailed = true;
            return;
        }
        WalkTarget walk = this.walkTarget();
        // The run was a calm walk, so with no walk target it is the pace of the last path.
        search.moveTo(path, walk == null ? search.speedModifier() : walk.getSpeedModifier());
        this.judged = search.getPath();
    }

    /**
     * The animal wants its new path no more. Only the request of the tries leaves the line: the
     * open one can be that of another asker.
     */
    private void dropAsk() {
        this.asksPath = false;
        this.leaveLine();
    }

    private void leaveLine() {
        if (this.askedGoal != null) {
            this.navigation().withdrawRequestTo(this.askedGoal);
            this.askedGoal = null;
        }
    }

    /**
     * Whether a path would take the animal through an electric fence. The search refuses each place
     * at a wire but the one where the animal stands. So it lets a small animal that stands beside a
     * wire go out under it. A jump is no such way: the search tested its flight, and the animal
     * tests it again at the launch. After a jump the animal stands beside no wire any more.
     */
    private boolean leadsThroughFence(ServerLevel level, Path path) {
        SnapRung.Body body = SnapRung.Body.of(level, this.dinosaur);
        Vec3 from = this.dinosaur.position();
        // The first place is where the animal stands.
        for (int i = 1; i < path.getNodeCount(); i++) {
            if (FenceAwareNodeEvaluator.isJumpLanding(path.getNode(i))) {
                return false;
            }
            Vec3 to = ProbeGrid.placeOnPath(path, i, this.dinosaur);
            if (SnapRung.crossesFence(level, body, from, to, StuckLadder::isElectricFence)) {
                return true;
            }
            from = to;
        }
        return false;
    }

    private static boolean isElectricFence(BlockGetter level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.is(BlockInit.ELECTRIC_FENCE.get())
                || state.is(BlockInit.LOW_SECURITY_ELECTRIC_FENCE_POST.get())
                || state.is(BlockInit.HIGH_SECURITY_ELECTRIC_FENCE_POST.get());
    }

    // The free way.

    private void startRun(ServerLevel level) {
        double radius = this.control.limits().radius();
        // After a way back it first has to get on, also with another order: else it would go back
        // again for each goal that it cannot reach.
        boolean mayGoBack = this.forwardBlocks >= radius;
        boolean isInLane = mayGoBack && this.navigation().isInLane(radius);
        Predicate<Vec3> canGoBackTo = this::mayGoStraightBackTo;
        Run run = this.freeRun(level, isInLane ? canGoBackTo.or(this::canTurnTo) : this::canTurnTo);
        boolean isBack = isInLane && this.mayGoStraightBackTo(run.end());
        if (run.steps() < LEAST_RUN_STEPS && mayGoBack && this.isHeld) {
            run = this.freeRun(level, canGoBackTo);
            isBack = true;
        }
        logEpisode(this.dinosaur, "has a longest free way of " + run.steps());
        if (run.steps() < LEAST_RUN_STEPS) {
            this.hasTryFailed = true;
            return;
        }
        this.leavePath();
        this.runBlocks = 0;
        this.runEnd = run.end();
        this.runLimit = level.getGameTime() + RUN_TICKS;
        this.isRunBack = isBack;
    }

    private Run freeRun(ServerLevel level, Predicate<Vec3> canDriveTo) {
        return longestRun(
                this.ground(level),
                canDriveTo,
                this.dinosaur.position(),
                this.dinosaur.getRandom());
    }

    /** Returns the ground on which the animal stands, for its steps to each side. */
    private Ground ground(ServerLevel level) {
        BodyFit fit = BodyFit.of(this.dinosaur);
        SnapRung.Body body = SnapRung.Body.of(level, this.dinosaur);
        // The runs to all 8 sides begin at this place.
        Vec3 start = this.dinosaur.position();
        double startRoom = this.headRoomAt(start);
        return (from, x, z) -> {
            double headRoom = from.equals(start) ? startRoom : this.headRoomAt(from);
            return this.nextFeet(level, fit, body, from, headRoom, x, z);
        };
    }

    private double headRoomAt(Vec3 feet) {
        return BodyRoom.headRoom(this.dinosaur, feet.x, feet.y, feet.z);
    }

    /**
     * Whether the animal can go to the end of a run on a curve of its smallest circle, on which
     * nothing stands in its way. In a narrow lane it cannot turn into another one.
     */
    private boolean canTurnTo(Vec3 end) {
        Pose from = this.control.pose();
        Limits limits = this.control.limits();
        double pace = limits.slowestPace();
        Curve curve = CurveStep.curveTo(from, end.x, end.z, Double.NaN, pace, 0, limits, false);
        if (curve == null) {
            return false;
        }
        Pose at = from;
        while (!CurveStep.isAtEnd(curve, at)) {
            Pose next = at;
            double way = 0;
            while (way < CURVE_STEP_BLOCKS && !CurveStep.isAtEnd(curve, next)) {
                next = CurveStep.along(curve, next, limits);
                way += next.speed();
            }
            if (!SweptBody.isFree(this.dinosaur, at, next, 0, false)) {
                return false;
            }
            at = next;
        }
        return true;
    }

    /**
     * Whether a place lies straight behind the animal, and its first step back is free. One that
     * went backward already goes back no second time, until it has got on.
     */
    private boolean mayGoStraightBackTo(Vec3 end) {
        Pose from = this.control.pose();
        double x = end.x - from.x();
        double z = end.z - from.z();
        double ahead = z * Math.cos(from.yaw()) - x * Math.sin(from.yaw());
        double beside = z * Math.sin(from.yaw()) + x * Math.cos(from.yaw());
        double pace = this.control.backPace();
        if (ahead >= 0
                || Math.abs(beside) > RUN_END_BLOCKS
                || pace == 0
                || this.dinosaur.orderProgress().hasGoneBack()) {
            return false;
        }
        double toX = from.x() + pace * Math.sin(from.yaw());
        double toZ = from.z() - pace * Math.cos(from.yaw());
        Pose to = new Pose(toX, toZ, from.yaw(), -pace, 0);
        return SweptBody.isFree(this.dinosaur, from, to, 0, LowPose.isOpenTo(this.dinosaur))
                && !SweptBody.meetsBody(this.dinosaur, from, to);
    }

    /**
     * Returns the height of the feet one step farther on, or NaN when a run ends before that place:
     * the body has no room, no head room or no ground there, it would come to a new hazard there or
     * on the way, or a fence lies between.
     *
     * @param headRoom the head room that the body needs from the place before on, in blocks
     */
    private double nextFeet(
            ServerLevel level,
            BodyFit fit,
            SnapRung.Body body,
            Vec3 from,
            double headRoom,
            double x,
            double z) {
        // Out of the patch in which it stands it may go. The test of the step keeps it in that one.
        boolean isInPatch = !BlockReads.harmAt(level, body.boxAt(from), body.filter()).isEmpty();
        BodyFit.Footing footing = isInPatch ? BodyFit.Footing.ESCAPE : BodyFit.Footing.DRY;
        double feet = fit.standY(level, this.dinosaur, x, from.y, z, footing);
        if (Double.isNaN(feet) || LabHatchling.blocksMove(this.dinosaur, x, z)) {
            return Double.NaN;
        }
        AABB box = BodyFit.boxAt(this.dinosaur, x, z, feet, feet + this.dinosaur.getBbHeight());
        Vec3 to = new Vec3(x, feet, z);
        boolean isSafe =
                fit.isFreeAt(level, this.dinosaur, x, feet, z, headRoom)
                        && isStepSafe(level, body.boxAt(from), box, from.y, body.filter())
                        && !cutsHazard(level, body, from, to)
                        && !SnapRung.crossesFence(level, body, from, to, body.isFence());
        return isSafe ? feet : Double.NaN;
    }

    /**
     * Whether a body may take a step of its run into a box: it goes down at most {@link
     * #MAX_RUN_DROP}, and it comes to no fire, cactus, honey, powder snow or other block that a
     * path never takes, but for the patch in which it stands ({@link BlockReads#entersHazard}).
     *
     * @param before the box of the body before the step
     * @param box the box of the body after the step, with its bottom at the feet
     * @param feetY the height of the feet before the step
     */
    static boolean isStepSafe(
            BlockGetter level, AABB before, AABB box, double feetY, BlockFilter filter) {
        return feetY - box.minY <= MAX_RUN_DROP
                && !BlockReads.entersHazard(level, before, box, filter);
    }

    /**
     * Whether a step of a run takes a body through a column with a hazard in it that is new to the
     * body: on a slanted step it cuts the corner of a block that neither end of the step touches.
     *
     * @param from where the feet are before the step
     * @param to where they are after it
     */
    static boolean cutsHazard(BlockGetter level, SnapRung.Body body, Vec3 from, Vec3 to) {
        double feet = Math.max(from.y, to.y);
        AABB before = body.boxAt(new Vec3(from.x, feet, from.z));
        AABB after = body.boxAt(new Vec3(to.x, feet, to.z));
        Vec3 way = new Vec3(to.x - from.x, 0, to.z - from.z);
        AABB zone = before.minmax(after);
        for (int bx = Mth.floor(zone.minX); bx <= Mth.floor(zone.maxX); bx++) {
            for (int bz = Mth.floor(zone.minZ); bz <= Mth.floor(zone.maxZ); bz++) {
                AABB column = new AABB(bx, zone.minY, bz, bx + 1, zone.maxY, bz + 1);
                if (!column.intersects(before)
                        && before.collidedAlongVector(way, List.of(column))
                        && BlockReads.entersHazard(level, before, column, body.filter())) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * A free way in one direction.
     *
     * @param steps how many steps of a block it has; 0 for none
     * @param end where the feet are after the last one
     */
    record Run(int steps, Vec3 end) {}

    /** Where the feet of a body are one step farther on. */
    @FunctionalInterface
    interface Ground {
        /**
         * Returns the height of the feet at a place, or NaN when the body cannot go there.
         *
         * @param from where the feet are before the step
         */
        double feetAt(Vec3 from, double x, double z);
    }

    /**
     * Returns the longest run of the 8 directions to whose end the body can go; one with no step
     * for none. Each direction is tested once and to at most {@link #MAX_RUN_STEPS} steps. Of equal
     * runs it takes one by chance, so that an animal does not try the same lane again and again.
     *
     * @param canDriveTo whether the body can go to the end of a run; asked for the longest first
     */
    static Run longestRun(
            Ground ground, Predicate<Vec3> canDriveTo, Vec3 from, RandomSource random) {
        List<Run> runs = new ArrayList<>();
        for (int i = 0; i < DIRECTIONS.length; i += 2) {
            runs.add(runAlong(ground, from, DIRECTIONS[i], DIRECTIONS[i + 1], MAX_RUN_STEPS));
        }
        Util.shuffle(runs, random);
        runs.sort(Comparator.comparingInt(Run::steps).reversed());
        for (Run run : runs) {
            if (run.steps() > 0 && canDriveTo.test(run.end())) {
                return run;
            }
        }
        return new Run(0, from);
    }

    /**
     * Returns whether a body has a way out: a run of {@value #LEAST_RUN_STEPS} steps in one of the
     * 8 directions, also in one to which it cannot turn.
     */
    static boolean hasWayOut(Ground ground, Vec3 from) {
        for (int i = 0; i < DIRECTIONS.length; i += 2) {
            Run run = runAlong(ground, from, DIRECTIONS[i], DIRECTIONS[i + 1], LEAST_RUN_STEPS);
            if (run.steps() == LEAST_RUN_STEPS) {
                return true;
            }
        }
        return false;
    }

    private static Run runAlong(Ground ground, Vec3 from, double dirX, double dirZ, int mostSteps) {
        Vec3 end = from;
        for (int step = 1; step <= mostSteps; step++) {
            double x = from.x + dirX * step;
            double z = from.z + dirZ * step;
            double feetY = ground.feetAt(end, x, z);
            if (Double.isNaN(feetY)) {
                return new Run(step - 1, end);
            }
            end = new Vec3(x, feetY, z);
        }
        return new Run(mostSteps, end);
    }

    /**
     * Returns the end of the run, to which the planner drives the animal; null with no run. It wins
     * over a path.
     */
    @Nullable
    Vec3 runEnd() {
        return this.runEnd;
    }

    /** Whether the run goes straight back: the animal keeps its facing, and turns after it. */
    boolean isRunBack() {
        return this.runEnd != null && this.isRunBack;
    }

    /** Whether the run has come to its end, or something broke it. */
    private boolean isRunOver(long now) {
        double x = this.runEnd.x - this.dinosaur.getX();
        double z = this.runEnd.z - this.dinosaur.getZ();
        return Math.hypot(x, z) <= RUN_END_BLOCKS || now >= this.runLimit || this.control.swims();
    }

    /**
     * Ends the run.
     *
     * @param goesOn whether the animal asks the way to its goal from here
     */
    private void endRun(boolean goesOn) {
        if (this.runEnd == null) {
            return;
        }
        this.runEnd = null;
        this.hasRunFree = this.runBlocks >= FREED_BLOCKS;
        // What held it is behind it. When that holds it again, it counts again.
        this.isHeld &= !this.hasRunFree;
        this.asksPath = goesOn;
    }

    // The last steps.

    private void snap(ServerLevel level) {
        Vec3 place = this.dinosaur.position();
        boolean needsSnap =
                !this.hasRunFree && (this.isHeld || !hasWayOut(this.ground(level), place));
        Vec3 spot =
                needsSnap
                        ? SnapRung.find(
                                level,
                                SnapRung.Body.of(level, this.dinosaur),
                                place,
                                Vec3.directionFromRotation(0, this.dinosaur.getYRot()),
                                TravelKeys.stuckSnapReachBlocks())
                        : null;
        logEpisode(this.dinosaur, spot == null ? "is set nowhere" : "is set on " + spot);
        if (spot == null) {
            this.hasTryFailed = true;
            return;
        }
        this.leavePath();
        this.control.setDown(spot);
        this.askPathRound(level, this.heldAt);
    }

    /**
     * Ends the order: its behaviour hears "no way" and leaves the goal for a while. It reads that
     * from the order, or by the time since which the animal finds no way. Only the walk target of
     * the order goes: another one is a walk that has not begun.
     */
    private void endWithNoWay(ServerLevel level) {
        logEpisode(this.dinosaur, "has no way to " + this.goal);
        this.dropAsk();
        this.isWayUseless |= this.hadWay;
        this.dinosaur.orderProgress().end(Answer.NO_WAY);
        this.navigation().stop();
        WalkTarget walk = this.walkTarget();
        if (walk == null || walk != this.dinosaur.orderProgress().owner()) {
            // Whoever set it on that path sees that it is gone.
            return;
        }
        BrainUtil.clearMemory(this.dinosaur, MemoryModuleType.WALK_TARGET);
        if (!BrainUtil.hasMemory(this.dinosaur, MemoryModuleType.CANT_REACH_WALK_TARGET_SINCE)) {
            BrainUtil.setMemory(
                    this.dinosaur,
                    MemoryModuleType.CANT_REACH_WALK_TARGET_SINCE,
                    level.getGameTime());
        }
    }

    /** Writes one line about an animal that gets no further, at the debug level. */
    static void logEpisode(Dinosaur animal, String event) {
        LOG.debug("[stuck] {} {}", animal.getUUID(), event);
    }
}
