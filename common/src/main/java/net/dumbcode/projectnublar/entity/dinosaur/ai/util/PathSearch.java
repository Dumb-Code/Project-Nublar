package net.dumbcode.projectnublar.entity.dinosaur.ai.util;

import com.google.common.collect.MapMaker;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.dumbcode.projectnublar.entity.dinosaur.BlockReads;
import net.dumbcode.projectnublar.entity.dinosaur.BodyFit;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.PathCosts;
import net.dumbcode.projectnublar.entity.dinosaur.ProbeGrid;
import net.dumbcode.projectnublar.entity.dinosaur.TravelKeys;
import net.dumbcode.projectnublar.entity.dinosaur.WaterNodes;
import net.dumbcode.projectnublar.entity.dinosaur.ai.RouteReport;
import net.dumbcode.projectnublar.entity.dinosaur.ai.SearchCount;
import net.dumbcode.projectnublar.entity.dinosaur.ai.SearchResult;
import net.dumbcode.projectnublar.entity.dinosaur.ai.WaterSpots;
import net.dumbcode.projectnublar.world.SearchAdmission;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.PathNavigationRegion;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.Vec3;
import net.tslat.smartbrainlib.util.BrainUtil;
import org.jetbrains.annotations.Nullable;

/**
 * The search side of {@link FenceAwareNavigation}: vanilla's path search with the changes below.
 * Each search of a dinosaur goes through this class, which counts it ({@link SearchCount}).
 *
 * <ul>
 *   <li><b>Admission</b> (F2.2, {@link #admit}): only some searches run in one tick, so the game
 *       does not hitch when many animals want a path at once. A request that is refused reads
 *       {@link SearchResult#REFUSED}: the animal keeps its goal, asks again and waits in the line
 *       of {@link SearchAdmission}.
 *   <li><b>Throttle</b> (F2.2, {@link #isThrottled}): after a search that failed, the animal
 *       searches no way to another goal in the same tick.
 *   <li><b>Node cap</b> (F2.2, {@link #visitedShare}): a search on land looks at so many places as
 *       the species file says. One that comes to water in which the animal swims looks at {@value
 *       #SWIM_PLACES}: such water costs so much that the search looks along all of the shore first.
 *   <li><b>Limits of a journey</b> (F2.2, {@link #setJourneyLimits}): how high a way to one goal
 *       may jump, and whether it may swim.
 *   <li><b>Goal tolerance</b> (row B53b, {@link #reachRange}): a wide body reaches its goal when it
 *       is near it, because it cannot stand on a goal in a niche that is narrower than the body. In
 *       water in which the animal swims it comes no nearer than the surface.
 *   <li><b>Bank toll</b> (D743, {@link TollPathFinder}): a path pays for each step between land and
 *       water.
 *   <li><b>Second search near water</b> (D384, {@link #searchAgain}): a walk to food, to water or
 *       to prey that finds no way near water searches once more, with a low price for deep water
 *       and no toll. When that finds no way too, the next second search for the same goal waits
 *       {@value #RETRY_WAIT_TICKS} ticks. A second search that is refused is kept with the first
 *       result, and the next request for the goal begins with it.
 *   <li><b>Second search past a vehicle</b> (D1161, {@link #searchAgain}): a vehicle that the
 *       animal can push away is closed first, so the animal goes round it. A walk that finds no way
 *       and met one searches once more with such vehicles open, and the animal shoves it away.
 *   <li><b>Low pose</b> (F2.2, rule 12): a sprint order of an animal that ducks searches for its
 *       {@link LowPose} from the start, and so does each order of one that is under a low roof. Any
 *       other order gets one more search for it when an upright one found no way, or when its tries
 *       are used up ({@link #maySearchLow}). Such a path is marked ({@link #isLow}), and it is
 *       given back only to an order that may have it ({@link #isForBodyOf}).
 *   <li><b>Marks</b> ({@link #markPlaces}): the places of a new path that hold an open door, and
 *       those that the animal reaches by a jump. {@link AnimalWalk} reads them.
 * </ul>
 *
 * <p>All searches of one request run where vanilla's navigation calls its path finder ({@link
 * #search}). So vanilla has tested before whether it needs a search, and it notes a goal only for a
 * path that the request gives: after a refusal its goal and its clocks are those of the path in
 * use.
 */
final class PathSearch {
    /** The part of the swim price that counts in a second search. */
    private static final float RETRY_SWIM_SHARE = 0.25F;

    /**
     * The places that a search looks at when it comes to deep water: vanilla's number for an animal
     * that sees 35 blocks far. A swim place costs 9 times as much as one on land.
     */
    private static final int SWIM_PLACES = 560;

    /** A search so near a goal is one for the same goal. In blocks on each axis. */
    private static final int SAME_GOAL_BLOCKS = 1;

    /**
     * A search so near the prey belongs to the hunt: the prey moves while the hunter plans. In
     * blocks on each axis.
     */
    private static final int PREY_BLOCKS = 2;

    /**
     * Water so near the start or the goal of a search can be what stops it. In blocks on each axis.
     */
    private static final int NEAR_WATER_BLOCKS = 4;

    /**
     * So long after a second search that found no way there is no other one for the same goal. In
     * ticks.
     */
    private static final int RETRY_WAIT_TICKS = 40;

    /**
     * A path that shoves a vehicle away and ends before its goal must end so much nearer to it than
     * the one before it. A path round a truck ended 17 blocks earlier than the one through it, and
     * a path that a Jeep in the only way stopped 28 to 40. In blocks.
     */
    private static final float LEAST_GAIN = 24;

    /**
     * An animal that is in the ground of another one may leave it within so many times half the
     * width of that ground, and so may a path come to its goal there (a guess).
     */
    private static final double LEAVE_HALVES = 1.5;

    /** The number of no entity, for a walk to a place. */
    private static final int NO_PREY = -1;

    /** Vanilla's search looks at so many places for each block that the animal sees. */
    private static final int NODES_PER_BLOCK = 16;

    /** Vanilla takes at least this distance for the one that the animal sees, in blocks. */
    private static final double LEAST_RANGE = 16;

    /** A kept second search ends when nobody asked for it for longer than this. In ticks. */
    private static final int KEPT_TICKS = 20;

    private final FenceAwareNavigation navigation;
    private final Mob mob;
    private final Level level;
    private final TollPathFinder finder;
    private final FenceAwareNodeEvaluator evaluator;

    /** The goal of the last walk to food or water, or null before the first. */
    private @Nullable BlockPos needGoal;

    /** The walk target of that walk. The walk is over when the animal has another one, or none. */
    private @Nullable WalkTarget needWalk;

    /** The last second search that found no way, or null before the first. */
    private @Nullable Failure failedRetry;

    /** The last search for the low pose of a calm order that found no way, or null before it. */
    private @Nullable Failure failedLow;

    /**
     * The paths for the low pose, by identity, each with whether a calm order may keep it: it found
     * no upright way before, or it has asked for one since ({@link #askUprightWay}). Under a roof
     * it may not, for behind that it asks again. A path that nobody has any more leaves.
     */
    private final Map<Path, Boolean> lowPaths = new MapMaker().weakKeys().makeMap();

    /** The paths that may lead through a vehicle which the animal pushes away, by identity. */
    private final Set<Path> shovingPaths =
            Collections.newSetFromMap(new MapMaker().weakKeys().makeMap());

    /** The last search that found no way, or null before the first. */
    private @Nullable Failure failedSearch;

    /** The second search that was refused, or null for none. */
    private @Nullable KeptRetry keptRetry;

    /** The request that waits in a line, or null for none. */
    private @Nullable Goal waiting;

    /** The game time at which it asked last. */
    private long waitingAskTime;

    /** Whether it belongs to a walk target. Then it ends when the animal has none any more. */
    private boolean waitsForWalk;

    /** Whether it is one for a new path to the same goal ({@link PathReplan}). */
    private boolean waitsForReplan;

    /** Whether the request that runs now is such a one. */
    private boolean isReplan;

    /** The limits of the way to one goal, or null for none. */
    private @Nullable JourneyLimits limits;

    /**
     * The limits with which the path in use was searched, when another goal has the limits now. A
     * new plan of that path keeps them.
     */
    private @Nullable JourneyLimits limitsInUse;

    /** The cell that the request goes round, or null for none. */
    private @Nullable BlockPos avoided;

    /** The ground of each body that the request goes round. */
    private List<TakenWay> taken = List.of();

    /** The last path of some ticks ago that it gave back, and the place next to the animal. */
    private @Nullable Path oldPath;

    private int placeOnOldPath;

    /** The request that runs now. It is null while none does. */
    private @Nullable Request request;

    /** Whether the request that runs now is one of {@link #inspect}. */
    private boolean isInspecting;

    /** How the newest request ended. */
    private SearchResult lastResult = SearchResult.FAILED;

    /**
     * Where a request goes to.
     *
     * @param places the goals
     * @param preyId the number of the prey that the walk hunts, or {@link #NO_PREY}
     */
    private record Goal(Set<BlockPos> places, int preyId) {
        /** Whether another request has the same goal. Prey stays the same goal wherever it goes. */
        private boolean isSameAs(Goal other) {
            if (this.preyId != other.preyId) {
                return false;
            }
            return this.preyId != NO_PREY
                    || this.places.equals(other.places)
                    || (other.places.size() == 1 && this.isNear(other.places.iterator().next()));
        }

        /** Whether this is one place, and another one is at most a block away. */
        private boolean isNear(BlockPos place) {
            return this.places.size() == 1
                    && this.places.iterator().next().distChessboard(place) <= SAME_GOAL_BLOCKS;
        }
    }

    /**
     * A search that found no way.
     *
     * @param goal where it looked for one
     * @param time the game time of the search
     */
    private record Failure(Goal goal, long time) {}

    /**
     * A second search that was refused.
     *
     * @param goal where the walk goes to
     * @param first what the last search of the upright body gave
     * @param again what it allows
     * @param isLow whether it is one for the low pose
     * @param askTime the game time of the last request for it
     */
    private record KeptRetry(Goal goal, Path first, Again again, boolean isLow, long askTime) {}

    /**
     * What the second search of a walk allows that the first one did not.
     *
     * @param swims whether swim water has a low price and the banks have no toll (D384)
     * @param shoves whether the way may lead through the vehicles that the animal pushes away
     *     (D1161)
     */
    private record Again(boolean swims, boolean shoves) {
        private static final Again NOTHING = new Again(false, false);
        private static final Again TO_SHOVE = new Again(false, true);
    }

    /**
     * The limits of the way to one goal.
     *
     * @param goal the goal
     * @param jumpRise the highest rise that the way may jump, in blocks
     * @param stepRise the highest rise that the way may step up, in blocks
     * @param swimAllowed whether the way may lead through water in which the animal swims
     */
    private record JourneyLimits(
            BlockPos goal, double jumpRise, double stepRise, boolean swimAllowed) {}

    /** The request that runs now. */
    private static final class Request {
        private final Goal goal;
        private final BlockPos start;

        /** The longest path of a search with no toll, in blocks. */
        private final float maxPathLength;

        /** The second search with which this request goes on, or null for a new search. */
        private final @Nullable KeptRetry kept;

        /** Whether it searches for the low pose from the start. */
        private final boolean isLow;

        private boolean isRefused;

        private Request(
                Goal goal,
                BlockPos start,
                float maxPathLength,
                @Nullable KeptRetry kept,
                boolean isLow) {
            this.goal = goal;
            this.start = start;
            this.maxPathLength = maxPathLength;
            this.kept = kept;
            this.isLow = isLow;
        }
    }

    /**
     * Makes the search side of a navigation. From now on it runs each search of the finder.
     *
     * @param navigation the navigation, which keeps vanilla's search and the path in use
     * @param mob the animal
     * @param level its level
     * @param finder the path finder of the navigation
     * @param evaluator the node evaluator of that finder
     */
    PathSearch(
            FenceAwareNavigation navigation,
            Mob mob,
            Level level,
            TollPathFinder finder,
            FenceAwareNodeEvaluator evaluator) {
        this.navigation = navigation;
        this.mob = mob;
        this.level = level;
        this.finder = finder;
        this.evaluator = evaluator;
        finder.setEntry(this::search);
    }

    /** Names the goal of the walk to food or water that starts now. */
    void needWalkGoal(BlockPos spot) {
        this.needGoal = spot.immutable();
        this.needWalk = this.walkTarget();
    }

    /** Returns whether the walk target of the animal is still that of its walk to food or water. */
    boolean isNeedWalkOn() {
        return this.needWalk != null && this.walkTarget() == this.needWalk;
    }

    @Nullable
    WalkTarget walkTarget() {
        return BrainUtil.getMemory(this.mob, MemoryModuleType.WALK_TARGET);
    }

    // The request.

    /** Returns how the newest request for a path ended. */
    SearchResult lastResult() {
        return this.lastResult;
    }

    /**
     * Notes that a request begins: it has no path until {@link #createPath} gives one. Vanilla
     * gives up a request for a goal in a chunk that is not loaded before it comes to that method.
     */
    void beginRequest() {
        this.lastResult = SearchResult.FAILED;
    }

    /**
     * Returns a path to the nearest of the goals, or to the place nearest to them; null when the
     * animal can plan no path now, or when the search was refused. The parameters are those of
     * vanilla's {@code createPath}. A request for no goal at all fails, and it leaves an open
     * request as it is.
     */
    @Nullable
    Path createPath(
            Set<BlockPos> targets,
            int radiusOffset,
            boolean above,
            int reachRange,
            float maxPathLength) {
        if (targets.isEmpty()) {
            this.lastResult = SearchResult.FAILED;
            return null;
        }
        if (this.isInspecting) {
            return this.searchAside(targets, radiusOffset, reachRange, maxPathLength);
        }
        if (this.navigation.isInAir()) {
            Path inUse = this.navigation.getPath();
            this.lastResult = inUse == null ? SearchResult.FAILED : SearchResult.PATH;
            return inUse;
        }
        Goal goal = this.goalOf(targets);
        BlockPos start = above ? this.mob.blockPosition().above() : this.mob.blockPosition();
        boolean isLow = this.beginsLow();
        if (isLow && this.keptRetry != null && this.keptRetry.isLow()) {
            // The calm order is a hunt now, which begins with this search.
            this.keptRetry = null;
        }
        Request now = new Request(goal, start, maxPathLength, this.keptRetryFor(goal), isLow);
        this.request = now;
        try {
            Path found = this.askVanilla(targets, radiusOffset, above, reachRange, maxPathLength);
            if (now.isRefused) {
                this.lastResult = SearchResult.REFUSED;
            } else {
                this.lastResult = found == null ? SearchResult.FAILED : SearchResult.PATH;
            }
            if (found != null && !this.waitsForOther(goal, this.level.getGameTime())) {
                this.leaveLine();
            }
            return found;
        } finally {
            this.request = null;
        }
    }

    private @Nullable Path askVanilla(
            Set<BlockPos> targets,
            int radiusOffset,
            boolean above,
            int reachRange,
            float maxPathLength) {
        int range = this.rangeOf(targets, reachRange);
        double toll = PathCosts.bankToll();
        this.finder.setToll(toll);
        // A kept second search and a way round a cell are new ways to the goal of the path in use.
        // A path that was given up is no answer, and neither is one for the other pose or one with
        // a way that is closed now.
        boolean mayGiveBack =
                this.request.kept == null
                        && this.avoided == null
                        && this.taken.isEmpty()
                        && !this.navigation.waitsForNewPath()
                        && this.isForBodyOf(this.request, this.navigation.getPath())
                        && this.isOpen(this.navigation.getPath());
        return this.navigation.searchAsVanilla(
                targets,
                radiusOffset,
                above,
                range,
                TollPathFinder.lengthLimit(maxPathLength, toll),
                this.visitedShare(),
                mayGiveBack);
    }

    /** Returns whether no way of the rest of a path is closed for the order of the animal. */
    boolean isOpen(@Nullable Path path) {
        return path == null
                || !(this.mob instanceof Dinosaur dinosaur)
                || dinosaur.orderProgress().allows(path, path.getNextNodeIndex());
    }

    private Goal goalOf(Set<BlockPos> targets) {
        if (targets.size() > 1) {
            return new Goal(Set.copyOf(targets), NO_PREY);
        }
        BlockPos place = targets.iterator().next().immutable();
        return new Goal(Set.of(place), this.preyIdAt(place));
    }

    /** The refused second search of the walk to a goal, or null for none. */
    private @Nullable KeptRetry keptRetryFor(Goal goal) {
        KeptRetry kept = this.keptRetry;
        return kept != null && kept.goal().isSameAs(goal) && this.isStillWanted(kept) ? kept : null;
    }

    /** A new request never takes the place of an old one: that one ends. */
    private void dropOpenRequestsForOthers(Goal goal) {
        if (this.waiting != null && !this.waiting.isSameAs(goal)) {
            this.leaveLine();
        }
        this.keptRetry = this.keptRetryFor(goal);
    }

    /**
     * Whether the hunt or the walk of a kept second search still lasts. A walk counts by its goal
     * and not by its walk target: a thirsty animal gets a new one in each tick. A search of a large
     * species waits for the next tick each time, so it never came to its end.
     */
    private boolean isStillWanted(KeptRetry kept) {
        boolean lasts =
                kept.isLow()
                        || kept.again().shoves()
                        || kept.goal().preyId() != NO_PREY
                        || this.isNeedGoal(kept.goal());
        return lasts && this.level.getGameTime() - kept.askTime() <= KEPT_TICKS;
    }

    private void leaveLine() {
        if (this.waiting != null) {
            // Only a server makes a request wait.
            gateOf((ServerLevel) this.level).withdraw(this.mob.getUUID());
            this.waiting = null;
        }
    }

    /**
     * Gives up the open request of a walk whose walk target is gone. Else it would hold back others
     * for 20 ticks. A calm animal can give up its low path too. Call it in each tick.
     */
    void tick() {
        if (this.waiting != null && this.waitsForWalk && this.walkTarget() == null) {
            this.withdrawRequest();
        }
        this.askUprightWay();
    }

    /** Gives up the open request of the animal: its place in a line and its kept second search. */
    void withdrawRequest() {
        this.leaveLine();
        this.keptRetry = null;
        if (this.lastResult == SearchResult.REFUSED) {
            this.lastResult = SearchResult.FAILED;
        }
    }

    /** Tells whether the requests from now on are for a new path to the same goal. */
    void setReplan(boolean isReplan) {
        this.isReplan = isReplan;
    }

    /** Gives up the open request of the animal ({@link #withdrawRequest}) if it goes to a place. */
    void withdrawRequestTo(BlockPos place) {
        Goal goal = this.goalOf(Set.of(place));
        boolean isForOther = this.waiting != null && !this.waiting.isSameAs(goal);
        boolean isKeptForOther = this.keptRetry != null && !this.keptRetry.goal().isSameAs(goal);
        if (!isForOther && !isKeptForOther) {
            this.withdrawRequest();
        }
    }

    /**
     * Returns whether a walk to another goal waits for its search now. A new plan of the old way
     * would take its place in the line.
     *
     * @param place the goal of the path in use, or null for none
     */
    boolean isWaitingForOtherThan(@Nullable BlockPos place) {
        return this.waiting != null
                && this.level.getGameTime() - this.waitingAskTime <= 1
                && (place == null || !this.waiting.isSameAs(this.goalOf(Set.of(place))));
    }

    /** Returns whether a request of the animal waits for its search now: it asked in this tick. */
    boolean isWaiting() {
        return this.waiting != null && this.waitingAskTime == this.level.getGameTime();
    }

    /** Sets the cell that the requests go round from now on; null for none. */
    void avoid(@Nullable BlockPos cell) {
        this.avoided = cell;
        this.evaluator.setAvoided(cell);
    }

    // The admission.

    /**
     * Whether a search may run now; if so, it must run. Each search asks this right before the path
     * finder runs.
     */
    private boolean admit(Request now) {
        long gameTime = this.level.getGameTime();
        if (this.isThrottled(now.goal, gameTime) || this.waitsForOther(now.goal, gameTime)) {
            this.refuse(now, gameTime);
            return false;
        }
        this.dropOpenRequestsForOthers(now.goal);
        if (this.level instanceof ServerLevel server
                && !gateOf(server).admit(this.mob.getUUID(), gameTime)) {
            this.waiting = now.goal;
            this.waitingAskTime = gameTime;
            this.waitsForWalk = this.walkTarget() != null;
            this.waitsForReplan = this.isReplan;
            this.refuse(now, gameTime);
            return false;
        }
        this.waiting = null;
        return true;
    }

    private void refuse(Request now, long gameTime) {
        now.isRefused = true;
        SearchCount.record(this.mob, gameTime, SearchCount.Outcome.REFUSED);
    }

    /**
     * Whether a search of this animal failed in this tick, and the next one has another goal. So an
     * animal with walls round it fails once in a tick, however many goals it tries.
     */
    private boolean isThrottled(Goal goal, long gameTime) {
        return this.failedSearch != null
                && this.failedSearch.time() == gameTime
                && !this.failedSearch.goal().isSameAs(goal);
    }

    /**
     * Whether the animal asked for a way to another goal in this tick already, and waits for it.
     * Two behaviours can each ask in every tick. If the second one took the place of the first, the
     * animal would start at the end of the line each time, and it would never get a way. A new path
     * to the old goal gives its place up: the animal wants to go elsewhere now.
     */
    private boolean waitsForOther(Goal goal, long gameTime) {
        return this.waiting != null
                && !this.waitsForReplan
                && this.waitingAskTime == gameTime
                && !this.waiting.isSameAs(goal);
    }

    /** The gate of the level, which each search passes. */
    private static SearchAdmission gateOf(ServerLevel level) {
        return SearchAdmission.of(level, TravelKeys.pathBudgetPerTick());
    }

    // The search.

    /**
     * Runs the searches of the request, when vanilla's navigation wants one. {@link
     * TollPathFinder.Entry} has the parameters.
     */
    private @Nullable Path search(
            PathNavigationRegion region,
            Set<BlockPos> targets,
            float maxPathLength,
            int reachRange,
            float visitedShare) {
        Request now = this.request;
        KeptRetry kept = now.kept;
        this.evaluator.setDucked(now.isLow);
        Path found;
        if (kept != null) {
            found =
                    kept.isLow()
                            ? kept.first()
                            : this.searchAgain(
                                    now,
                                    kept.first(),
                                    kept.again(),
                                    region,
                                    targets,
                                    reachRange,
                                    visitedShare);
        } else {
            if (!this.admit(now)) {
                return null;
            }
            found = this.run(now.goal, region, targets, maxPathLength, reachRange, visitedShare);
            if (found == null) {
                return null;
            }
            this.markPlaces(found);
            Again again = found.canReach() ? null : this.secondSearch(now, region, found);
            if (again != null) {
                found =
                        this.searchAgain(
                                now, found, again, region, targets, reachRange, visitedShare);
            }
        }
        if (found != null && this.maySearchLow(now, found)) {
            found =
                    this.searchLow(
                            now, found, region, targets, maxPathLength, reachRange, visitedShare);
        }
        if (kept != null && found == kept.first()) {
            this.oldPath = found;
            this.placeOnOldPath = this.nearestPlace(found);
        }
        return found;
    }

    /** Runs the path finder once and notes how the search ended. */
    private @Nullable Path run(
            Goal goal,
            PathNavigationRegion region,
            Set<BlockPos> targets,
            float maxPathLength,
            int reachRange,
            float visitedShare) {
        Path found = this.find(goal, region, targets, maxPathLength, reachRange, visitedShare);
        if (found != null && this.evaluator.isDucked()) {
            this.lowPaths.put(found, false);
        }
        long gameTime = this.level.getGameTime();
        SearchCount.record(this.mob, gameTime, outcomeOf(found));
        if (found == null || !found.canReach()) {
            this.failedSearch = new Failure(goal, gameTime);
        }
        return found;
    }

    /**
     * Runs the path finder once, with the limits of the goal. The evaluator ends a search on land
     * at its share of the places, because only the evaluator knows when a search comes to deep
     * water.
     */
    private @Nullable Path find(
            Goal goal,
            PathNavigationRegion region,
            Set<BlockPos> targets,
            float maxPathLength,
            int reachRange,
            float visitedShare) {
        JourneyLimits limit = this.limitsTo(goal);
        if (limit != null) {
            this.evaluator.setLimits(limit.jumpRise(), limit.stepRise(), limit.swimAllowed());
        } else {
            this.evaluator.setLimits(Double.POSITIVE_INFINITY, Double.POSITIVE_INFINITY, true);
        }
        int landPlaces = this.finder.nodesOf(visitedShare);
        this.evaluator.setLandNodes(landPlaces);
        float swimShare = this.swimShare(landPlaces);
        return this.finder.run(region, this.mob, targets, maxPathLength, reachRange, swimShare);
    }

    /** The part of vanilla's places at which a search looks after it came to deep water. */
    private float swimShare(int landPlaces) {
        return this.finder.shareOf(Math.max(landPlaces, this.swimPlaces()));
    }

    /** How many places a search may look at after it came to water in which the animal swims. */
    private int swimPlaces() {
        return this.mob instanceof Dinosaur dinosaur
                ? Math.max(SWIM_PLACES, PathCosts.nodeCap(dinosaur))
                : SWIM_PLACES;
    }

    /** The part of vanilla's places that a search of this animal on land may look at. */
    private float visitedShare() {
        return this.mob instanceof Dinosaur dinosaur
                ? visitedShare(
                        PathCosts.nodeCap(dinosaur),
                        this.mob.getAttributeValue(Attributes.FOLLOW_RANGE))
                : 1;
    }

    /**
     * Returns the part of vanilla's places that a search may look at so that it stops at a cap.
     *
     * @param cap the most places
     * @param followRange how far the animal sees, in blocks
     */
    static float visitedShare(int cap, double followRange) {
        double vanillaPlaces = Math.max(followRange, LEAST_RANGE) * NODES_PER_BLOCK;
        return (float) Math.min(1, cap / vanillaPlaces);
    }

    /** The distance to one of the goals at which a search of this animal ends, in blocks. */
    private int rangeOf(Set<BlockPos> targets, int given) {
        float width = this.mob.getBbWidth();
        return this.wouldSwimAtOneOf(targets)
                ? swimReachRange(given, width)
                : reachRange(given, width);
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
     * Returns the distance to its goal at which a search ends: at least half the block columns of
     * the body.
     *
     * @param given the distance that the caller asked for, in blocks
     * @param width the hitbox width, in blocks
     */
    static int reachRange(int given, float width) {
        return Math.max(given, BodyFit.cells(width) / 2);
    }

    /**
     * Returns {@link #reachRange} for a goal in water in which the animal swims: one block more
     * than half the columns. It does not add the block to what the caller asked for: vanilla gives
     * the range of a path back for its next plan, so the range would grow with each plan.
     *
     * @param given the distance that the caller asked for, in blocks
     * @param width the hitbox width, in blocks
     */
    static int swimReachRange(int given, float width) {
        return Math.max(given, reachRange(0, width) + 1);
    }

    // The second search.

    /** The second search of a walk that found no way, or null for none. */
    private @Nullable Again secondSearch(Request now, PathNavigationRegion region, Path found) {
        if (this.waitsToRetry(this.failedRetry, now.goal)) {
            return null;
        }
        boolean shoves = this.evaluator.metOneThatGivesWay();
        boolean swims = this.maySwimMore(now, region, found);
        return shoves || swims ? new Again(swims, shoves) : null;
    }

    private boolean maySwimMore(Request now, PathNavigationRegion region, Path found) {
        Goal goal = now.goal;
        return goal.places().size() == 1
                && (goal.preyId() != NO_PREY || this.isNeedGoal(goal))
                && (isNearWater(region, now.start) || isNearWater(region, found.getTarget()));
    }

    /** Whether a search belongs to a walk to food or water that still lasts. */
    private boolean isNeedGoal(Goal goal) {
        return this.needGoal != null
                && goal.isNear(this.needGoal)
                && this.walkTarget() == this.needWalk;
    }

    /**
     * The number of the prey that a search belongs to, or {@link #NO_PREY} for one that is no part
     * of a hunt.
     */
    private int preyIdAt(BlockPos goal) {
        LivingEntity prey = this.mob.getTarget();
        return prey != null && prey.blockPosition().distChessboard(goal) <= PREY_BLOCKS
                ? prey.getId()
                : NO_PREY;
    }

    /** Whether the last second search of a kind was for this goal, and a short time ago. */
    private boolean waitsToRetry(@Nullable Failure last, Goal goal) {
        return last != null
                && last.goal().isSameAs(goal)
                && this.level.getGameTime() - last.time() < RETRY_WAIT_TICKS;
    }

    private static boolean isNearWater(PathNavigationRegion region, BlockPos pos) {
        int near = NEAR_WATER_BLOCKS;
        for (BlockPos cell :
                BlockPos.betweenClosed(
                        pos.offset(-near, -near, -near), pos.offset(near, near, near))) {
            if (WaterSpots.isWater(region.getBlockState(cell))) {
                return true;
            }
        }
        return false;
    }

    /**
     * The second search of a walk. The prices, the toll and the closed vehicles are the normal ones
     * again when it returns.
     *
     * @param first what the first search gave
     * @param again what this one allows
     * @return the better one of the two paths, mostly the one that reaches the goal; null when the
     *     search is refused, and then it is kept. A first path that is out of date is never the
     *     better one
     */
    private @Nullable Path searchAgain(
            Request now,
            Path first,
            Again again,
            PathNavigationRegion region,
            Set<BlockPos> targets,
            int reachRange,
            float visitedShare) {
        if (!this.admit(now)) {
            this.keptRetry = new KeptRetry(now.goal, first, again, false, this.level.getGameTime());
            return null;
        }
        this.keptRetry = null;
        this.evaluator.setShoving(again.shoves());
        float longest = TollPathFinder.lengthLimit(now.maxPathLength, PathCosts.bankToll());
        if (again.swims()) {
            this.evaluator.setSwimShare(RETRY_SWIM_SHARE);
            this.finder.setToll(0);
            longest = now.maxPathLength;
        }
        Path second;
        try {
            second = this.run(now.goal, region, targets, longest, reachRange, visitedShare);
        } finally {
            this.evaluator.setShoving(false);
            this.evaluator.setSwimShare(1);
            this.finder.setToll(PathCosts.bankToll());
            if (this.mob instanceof Dinosaur dinosaur) {
                PathCosts.of(dinosaur).applyTo(dinosaur, 1);
            }
        }
        if (second == null
                || !(second.canReach() || (again.shoves() && leadsPast(second, first)))) {
            this.failedRetry = new Failure(now.goal, this.level.getGameTime());
            if (now.kept == null || !this.isOutOfDate(first, now.goal)) {
                return first;
            }
        }
        if (second != null) {
            this.markPlaces(second);
            if (again.shoves()) {
                this.shovingPaths.add(second);
            }
        }
        return second;
    }

    /**
     * Sets where other bodies are, for the next searches: they go round them when there is another
     * way.
     *
     * @param grounds the ground of each of them
     */
    void goRound(List<TakenWay> grounds) {
        this.taken = grounds;
        this.evaluator.setTaken(grounds);
    }

    /**
     * Returns whether a new path leads round the others: over none of their ground, but where the
     * animal itself or its goal is in it. Over the ground of one that comes at the animal it may
     * lead, but not as far as the path in use: two that want through one opening from both sides
     * can only pass each other beside it.
     */
    boolean isBetterRound(Path found, Path inUse) {
        for (TakenWay ground : this.taken) {
            int steps = this.stepsOver(ground, found);
            if (steps > 0 && !(ground.isPassing() && steps < this.stepsOver(ground, inUse))) {
                return false;
            }
        }
        return true;
    }

    /** Returns how many places of a path lie in the ground of another body. */
    private int stepsOver(TakenWay ground, Path path) {
        Vec3 end = ProbeGrid.placeOnPath(path, path.getNodeCount() - 1, this.mob);
        double near = LEAVE_HALVES * ground.half();
        int steps = 0;
        for (int i = path.getNextNodeIndex(); i < path.getNodeCount(); i++) {
            Vec3 place = ProbeGrid.placeOnPath(path, i, this.mob);
            boolean isTaken =
                    ground.holds(place.x, place.y, place.z)
                            && !place.closerThan(this.mob.position(), near)
                            && !place.closerThan(end, near);
            steps += isTaken ? 1 : 0;
        }
        return steps;
    }

    /** Returns whether a path may lead through a vehicle: the animal pushes it away (D1161). */
    boolean isShoving(Path path) {
        return this.shovingPaths.contains(path);
    }

    /**
     * Whether a path that shoves a vehicle away ends so much nearer to its goal than the one before
     * it ({@value #LEAST_GAIN} blocks) that this one had no way past the vehicle. No path reaches a
     * goal that is 45 blocks away, so that alone does not say it.
     */
    private static boolean leadsPast(Path shoving, Path before) {
        return shoving.getDistToTarget() < before.getDistToTarget() - LEAST_GAIN;
    }

    // The low pose.

    /** Returns whether a path is one for the low pose: the upright body need not fit along it. */
    boolean isLow(Path path) {
        return this.lowPaths.containsKey(path);
    }

    private boolean isSprintOrder() {
        return this.mob instanceof Dinosaur dinosaur && dinosaur.ownMoveControl().isSprintOrder();
    }

    /** Whether a request of now searches for the low pose from the start. */
    private boolean beginsLow() {
        return this.mob instanceof Dinosaur dinosaur
                && LowPose.isOpenTo(dinosaur)
                && (this.isSprintOrder() || LowPose.isUnderLowRoof(dinosaur));
    }

    /**
     * Whether a request may get the path in use back. One for the low pose takes no upright path.
     * An upright one takes the low path of a calm order that found no other way, but not that of a
     * hunt or of an order that began under a roof.
     */
    private boolean isForBodyOf(Request now, @Nullable Path inUse) {
        if (inUse == null) {
            return true;
        }
        Boolean mayKeep = this.lowPaths.get(inUse);
        return now.isLow ? mayKeep != null : mayKeep == null || mayKeep;
    }

    /**
     * Asks for a new path once when a calm animal with a low path is out from under the roof. The
     * path began under it, or in a hunt, so nothing looked for an upright way; or it had to go
     * under that roof, and behind it an upright way can lead on.
     */
    private void askUprightWay() {
        Path inUse = this.navigation.getPath();
        Boolean mayKeep = inUse == null ? null : this.lowPaths.get(inUse);
        if (mayKeep == null || this.isSprintOrder()) {
            return;
        }
        boolean isUnderRoof = LowPose.isUnderLowRoof((Dinosaur) this.mob);
        if (isUnderRoof == mayKeep) {
            this.lowPaths.put(inUse, !isUnderRoof);
            if (!isUnderRoof) {
                this.navigation.recomputePath();
            }
        }
    }

    /**
     * Whether an order gets a search for the low pose: it found no upright way, or it used up its
     * tries on one. This is the one place that decides it.
     */
    private boolean maySearchLow(Request now, Path upright) {
        return (!upright.canReach() || this.areTriesUsedUp())
                && !now.isLow
                && this.mob instanceof Dinosaur dinosaur
                && LowPose.isOpenTo(dinosaur)
                && !this.waitsToRetry(this.failedLow, now.goal);
    }

    private boolean areTriesUsedUp() {
        return this.mob instanceof Dinosaur dinosaur && dinosaur.orderProgress().areTriesUsedUp();
    }

    /**
     * The search for the low pose of a calm order. Low too, the animal pushes a vehicle away only
     * where no way leads round that: then one more search follows. Each of the two can be refused.
     * The next request goes on with that one, and does not run the one before it again.
     *
     * @param upright the best path of the upright body, which ends before the goal
     * @return a low path to the goal, else the upright one; null when the search is refused, and
     *     then it is kept
     */
    private @Nullable Path searchLow(
            Request now,
            Path upright,
            PathNavigationRegion region,
            Set<BlockPos> targets,
            float maxPathLength,
            int reachRange,
            float visitedShare) {
        boolean shoves = now.kept != null && now.kept.isLow() && now.kept.again().shoves();
        Path low = null;
        if (!shoves) {
            if (!this.beginLow(now, upright, Again.NOTHING)) {
                return null;
            }
            low = this.run(now.goal, region, targets, maxPathLength, reachRange, visitedShare);
            shoves = (low == null || !low.canReach()) && this.evaluator.metOneThatGivesWay();
        }
        if (shoves) {
            if (!this.beginLow(now, upright, Again.TO_SHOVE)) {
                return null;
            }
            this.evaluator.setShoving(true);
            try {
                low = this.run(now.goal, region, targets, maxPathLength, reachRange, visitedShare);
            } finally {
                this.evaluator.setShoving(false);
            }
            if (low != null) {
                this.shovingPaths.add(low);
            }
        }
        if (low != null) {
            this.lowPaths.put(low, true);
        }
        if (low == null || !low.canReach()) {
            this.failedLow = new Failure(now.goal, this.level.getGameTime());
            if (now.kept == null || !this.isOutOfDate(upright, now.goal)) {
                return upright;
            }
        }
        if (low != null) {
            this.markPlaces(low);
        }
        return low;
    }

    /** Whether the search that comes now may run, for the low pose. One that may not is kept. */
    private boolean beginLow(Request now, Path upright, Again again) {
        if (!this.admit(now)) {
            this.keptRetry =
                    new KeptRetry(now.goal, upright, again, true, this.level.getGameTime());
            return false;
        }
        this.keptRetry = null;
        this.evaluator.setDucked(true);
        return true;
    }

    /**
     * Whether a path of some ticks ago is no way to a goal any more: the prey went elsewhere
     * meanwhile, or the way now has limits that the path breaks.
     */
    private boolean isOutOfDate(Path path, Goal goal) {
        JourneyLimits limit = this.limitsTo(goal);
        return !goal.isNear(path.getTarget()) || (limit != null && this.breaksLimits(path, limit));
    }

    /**
     * Returns the place of a path at which the planner may take it up ({@link WalkPlanner#adopt}).
     * For a path of some ticks ago it is the one that is nearest to the animal: it can have walked
     * on while its second search waited.
     */
    int proposedPlace(Path path) {
        return path == this.oldPath
                ? Math.max(this.placeOnOldPath, path.getNextNodeIndex())
                : path.getNextNodeIndex();
    }

    private int nearestPlace(Path path) {
        Vec3 here = this.mob.position();
        int nearest = 0;
        double least = Double.POSITIVE_INFINITY;
        for (int i = 0; i < path.getNodeCount(); i++) {
            double way = ProbeGrid.placeOnPath(path, i, this.mob).distanceToSqr(here);
            if (way < least) {
                nearest = i;
                least = way;
            }
        }
        return nearest;
    }

    // The search of the route command.

    /**
     * Searches a way once and gives no path away. The goal moves as that of a walk does, and then
     * {@link #createPath} comes to {@link #searchAside}. The caller gets the report of what it
     * found.
     */
    RouteReport inspect(BlockPos target) {
        SearchResult resultBefore = this.lastResult;
        this.isInspecting = true;
        try {
            Path found = this.navigation.createPath(target, 0);
            if (found == null) {
                return this.lastResult == SearchResult.REFUSED
                        ? RouteReport.REFUSED
                        : RouteReport.NO_PATH;
            }
            int places = this.evaluator.visitedNodes();
            int landPlaces = this.finder.nodesOf(this.visitedShare());
            return RouteReport.of(
                    found,
                    places,
                    this.evaluator.cameToWater()
                            ? this.finder.nodesOf(this.swimShare(landPlaces))
                            : landPlaces);
        } finally {
            this.isInspecting = false;
            this.lastResult = resultBefore;
        }
    }

    /**
     * Runs one search beside those of the animal. It does not go through vanilla's navigation,
     * which would note the goal for its next plan and start its clocks again. The places are those
     * of a walk.
     *
     * <p>While the game is frozen its time stands still, so no place comes back. Then the search
     * takes none. Only an animal that a player rides still ticks meanwhile, and its own searches go
     * through the gate as always.
     *
     * @return the path; null when the animal can plan none now, or when the level has no place left
     *     in this tick
     */
    private @Nullable Path searchAside(
            Set<BlockPos> targets, int radiusOffset, int reachRange, float maxPathLength) {
        if (!(this.level instanceof ServerLevel server)
                || this.navigation.isInAir()
                || !this.navigation.canPlanNow()
                || this.mob.getY() < this.level.getMinY()) {
            return null;
        }
        if (server.tickRateManager().runsNormally()
                && !gateOf(server).admitNoQueue(this.mob.getUUID(), server.getGameTime())) {
            this.lastResult = SearchResult.REFUSED;
            return null;
        }
        this.evaluator.setDucked(this.beginsLow());
        double toll = PathCosts.bankToll();
        this.finder.setToll(toll);
        float longest = TollPathFinder.lengthLimit(maxPathLength, toll);
        int radius = (int) (longest + radiusOffset);
        BlockPos start = this.mob.blockPosition();
        PathNavigationRegion region =
                new PathNavigationRegion(
                        this.level,
                        start.offset(-radius, -radius, -radius),
                        start.offset(radius, radius, radius));
        return this.find(
                this.goalOf(targets),
                region,
                targets,
                longest,
                this.rangeOf(targets, reachRange),
                this.visitedShare());
    }

    // The limits of a journey.

    /**
     * Sets the limits of each search to a goal. A path in use to that goal whose rest breaks them
     * is given up now.
     */
    void setJourneyLimits(BlockPos goal, double jumpRise, double stepRise, boolean swimAllowed) {
        JourneyLimits limit = new JourneyLimits(goal.immutable(), jumpRise, stepRise, swimAllowed);
        Path path = this.navigation.getPath();
        JourneyLimits last = this.limits;
        if (path == null || path.isDone()) {
            this.limitsInUse = null;
        } else if (last != null
                && path.getTarget().distChessboard(last.goal()) <= SAME_GOAL_BLOCKS) {
            this.limitsInUse = last;
        }
        this.limits = limit;
        if (path != null
                && !path.isDone()
                && path.getTarget().distChessboard(goal) <= SAME_GOAL_BLOCKS
                && this.breaksLimits(path, limit)) {
            this.navigation.stop();
        }
    }

    /** The limits that a search to a goal keeps, or null for none. */
    private @Nullable JourneyLimits limitsTo(Goal goal) {
        if (this.limits != null && goal.isNear(this.limits.goal())) {
            return this.limits;
        }
        return this.limitsInUse != null && goal.isNear(this.limitsInUse.goal())
                ? this.limitsInUse
                : null;
    }

    /** Ends the limits of {@link #setJourneyLimits}. */
    void clearJourneyLimits() {
        this.limits = null;
        this.limitsInUse = null;
    }

    /** Whether the rest of a path has a jump, a step or a swim that the limits forbid. */
    private boolean breaksLimits(Path path, JourneyLimits limit) {
        boolean hasStepLimit = limit.stepRise() < this.mob.maxUpStep();
        for (int i = path.getNextNodeIndex(); i < path.getNodeCount(); i++) {
            Node node = path.getNode(i);
            if (!limit.swimAllowed() && node.type == PathType.WATER) {
                return true;
            }
            if (i == path.getNextNodeIndex()) {
                // The jump or the step to the next place of the path has begun already.
                continue;
            }
            if (node instanceof JumpEdge.Landing) {
                if (!StepRule.allowed(this.riseOfJump(path, i), limit.jumpRise())) {
                    return true;
                }
            } else if (hasStepLimit
                    && !StepRule.allowed(this.riseOfStep(path, i), limit.stepRise())) {
                return true;
            }
        }
        return false;
    }

    /**
     * How much higher a place of a path lies than the one before it, as the blocks are now; 0 for a
     * way out of the water, or when its land is not loaded.
     */
    private double riseOfStep(Path path, int number) {
        // A wide body stands up to 1.5 blocks beside the block of its node.
        Vec3 from = ProbeGrid.placeOnPath(path, number - 1, this.mob);
        Vec3 to = ProbeGrid.placeOnPath(path, number, this.mob);
        boolean isKnown =
                path.getNode(number - 1).type != PathType.WATER
                        && this.level.isLoaded(BlockPos.containing(from))
                        && this.level.isLoaded(BlockPos.containing(to));
        return isKnown ? this.navigation.groundYAt(to) - this.navigation.groundYAt(from) : 0;
    }

    /**
     * The rise of a jump of a path, as the blocks are now; infinity when there is no such jump any
     * more, or when its land is not loaded.
     *
     * @param landing the number of the place where it ends
     */
    private double riseOfJump(Path path, int landing) {
        BlockPos from = path.getNodePos(landing - 1);
        BlockPos to = path.getNodePos(landing);
        JumpEdge.Jumper body =
                this.mob instanceof Dinosaur dinosaur ? JumpEdge.Jumper.of(dinosaur) : null;
        if (body == null || !this.isLoadedRound(from, to, body.columns())) {
            return Double.POSITIVE_INFINITY;
        }
        double feet = this.navigation.groundYAt(ProbeGrid.placeOnPath(path, landing - 1, this.mob));
        JumpEdge edge = JumpEdge.findBetween(this.level, FenceJump.IN_WORLD, body, from, feet, to);
        return edge == null ? Double.POSITIVE_INFINITY : edge.top() - feet;
    }

    /**
     * Whether the land under a body at two nodes, and one block more on each side, is loaded: the
     * test of a jump onto a fence reads the ground behind the fence too.
     */
    private boolean isLoadedRound(BlockPos from, BlockPos to, int columns) {
        return BlockReads.isLoaded(
                this.level,
                Math.min(from.getX(), to.getX()) - 1,
                Math.min(from.getZ(), to.getZ()) - 1,
                Math.max(from.getX(), to.getX()) + columns,
                Math.max(from.getZ(), to.getZ()) + columns);
    }

    // The result.

    private static SearchCount.Outcome outcomeOf(@Nullable Path found) {
        if (found == null || (!found.canReach() && found.getNodeCount() <= 1)) {
            return SearchCount.Outcome.UNREACHABLE;
        }
        return found.canReach() ? SearchCount.Outcome.FOUND : SearchCount.Outcome.PARTIAL;
    }

    /**
     * Marks the places of a new path that hold an open door, and those that the animal reaches by a
     * jump.
     */
    private void markPlaces(Path found) {
        for (int i = 0; i < found.getNodeCount(); i++) {
            Node node = found.getNode(i);
            if (this.evaluator.holdsOpenDoor(node)) {
                found.replaceNode(i, new DoorAim.DoorNode(node));
            } else if (i > 0 && this.evaluator.isJump(found.getNode(i - 1), node)) {
                found.replaceNode(i, new JumpEdge.Landing(node));
            }
        }
    }
}
