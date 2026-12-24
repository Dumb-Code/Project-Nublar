package net.dumbcode.projectnublar.entity.dinosaur.ai.util;

import java.util.Set;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.PathCosts;
import net.dumbcode.projectnublar.entity.dinosaur.WaterNodes;
import net.dumbcode.projectnublar.entity.dinosaur.ai.SearchCount;
import net.dumbcode.projectnublar.entity.dinosaur.ai.SearchResult;
import net.dumbcode.projectnublar.entity.dinosaur.ai.WaterSpots;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.BodyFit;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.PathNavigationRegion;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.Path;
import net.tslat.smartbrainlib.util.BrainUtil;
import org.jetbrains.annotations.Nullable;

/**
 * The search side of {@link FenceAwareNavigation}: vanilla's path search with four changes. Each
 * search of a dinosaur goes through this class, which counts it ({@link SearchCount}).
 *
 * <ul>
 *   <li><b>Goal tolerance</b> (row B53b, {@link #reachRange}): a wide body reaches its goal when it
 *       is near it, because it cannot stand on a goal in a niche that is narrower than the body. In
 *       water in which the animal swims it comes no nearer than the surface.
 *   <li><b>Bank toll</b> (D743, {@link TollPathFinder}): a path pays for each step between land and
 *       water.
 *   <li><b>Second search near water</b> (D384, {@link #searchAgain}): a walk to food, to water or
 *       to prey that finds no way near water searches once more, with a low price for deep water
 *       and no toll. When that finds no way too, the next second search for the same goal waits
 *       {@value #RETRY_WAIT_TICKS} ticks.
 *   <li><b>Marks</b> ({@link #markPlaces}): the places of a new path that hold an open door, and
 *       those that the animal reaches by a jump. {@link PathFollow} reads them.
 * </ul>
 */
final class PathSearch {
    /** The part of the swim price that counts in a second search. */
    private static final float RETRY_SWIM_SHARE = 0.25F;

    /** A search so near the goal of a need walk belongs to that walk. In blocks on each axis. */
    private static final int NEED_GOAL_BLOCKS = 1;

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

    /** The number of no entity, for a walk to a place. */
    private static final int NO_PREY = -1;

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
    private @Nullable FailedRetry failedRetry;

    /** How the newest request ended. */
    private SearchResult lastResult = SearchResult.FAILED;

    /**
     * A second search that found no way.
     *
     * @param goal where the walk goes to
     * @param preyId the number of the prey that the walk hunts, or {@link #NO_PREY}
     * @param time the game time of the search
     */
    private record FailedRetry(BlockPos goal, int preyId, long time) {
        /** Whether a walk has the same goal. Prey stays the same goal wherever it goes. */
        private boolean isFor(BlockPos otherGoal, int otherPreyId) {
            return this.preyId == otherPreyId
                    && (otherPreyId != NO_PREY
                            || this.goal.distChessboard(otherGoal) <= NEED_GOAL_BLOCKS);
        }
    }

    /**
     * Makes the search side of a navigation.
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
    }

    /** Names the goal of the walk to food or water that starts now. */
    void needWalkGoal(BlockPos spot) {
        this.needGoal = spot.immutable();
        this.needWalk = this.walkTarget();
    }

    private @Nullable WalkTarget walkTarget() {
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
     * animal can plan no path now. The parameters are those of vanilla's {@code createPath}.
     */
    @Nullable
    Path createPath(
            Set<BlockPos> targets,
            int radiusOffset,
            boolean above,
            int reachRange,
            float maxPathLength) {
        Path found = this.findPath(targets, radiusOffset, above, reachRange, maxPathLength);
        this.lastResult = found == null ? SearchResult.FAILED : SearchResult.PATH;
        return found;
    }

    private @Nullable Path findPath(
            Set<BlockPos> targets,
            int radiusOffset,
            boolean above,
            int reachRange,
            float maxPathLength) {
        if (this.navigation.isInAir()) {
            return this.navigation.getPath();
        }
        float width = this.mob.getBbWidth();
        int range =
                this.wouldSwimAtOneOf(targets)
                        ? swimReachRange(reachRange, width)
                        : reachRange(reachRange, width);
        double toll = PathCosts.bankToll();
        this.finder.setToll(toll);
        Path found =
                this.navigation.searchAsVanilla(
                        targets,
                        radiusOffset,
                        above,
                        range,
                        TollPathFinder.lengthLimit(maxPathLength, toll));
        // Vanilla gives the path in use back for the same target: no search ran, and its doors are
        // marked.
        if (found == null || found == this.navigation.getPath()) {
            return found;
        }
        this.count(found);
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
        PathNavigationRegion region =
                this.regionAround(start, (int) (maxPathLength + radiusOffset));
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

    /** Whether a search belongs to a walk to food or water that still lasts. */
    private boolean isNeedGoal(BlockPos goal) {
        return this.needGoal != null
                && this.needGoal.distChessboard(goal) <= NEED_GOAL_BLOCKS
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

    /** Whether the last second search for a goal found no way, and that was a short time ago. */
    private boolean waitsToRetry(BlockPos goal, int preyId) {
        return this.failedRetry != null
                && this.failedRetry.isFor(goal, preyId)
                && this.level.getGameTime() - this.failedRetry.time() < RETRY_WAIT_TICKS;
    }

    /** The blocks of a search: vanilla's cube round the start. It loads no chunk. */
    private PathNavigationRegion regionAround(BlockPos start, int radius) {
        return new PathNavigationRegion(
                this.level,
                start.offset(-radius, -radius, -radius),
                start.offset(radius, radius, radius));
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
     * The second search of a walk (D384): a low price for swim water and no bank toll. It asks the
     * path finder itself, because {@code createPath} gives the path in use back for the same
     * target. The prices and the toll are the normal ones again when it returns.
     *
     * @param maxPathLength the longest path, in blocks
     * @param visitedShare the part of the visited nodes that this search may look at
     */
    private @Nullable Path searchAgain(
            PathNavigationRegion region,
            Set<BlockPos> targets,
            int reachRange,
            float maxPathLength,
            float visitedShare) {
        this.evaluator.setSwimShare(RETRY_SWIM_SHARE);
        this.finder.setToll(0);
        try {
            Path second =
                    this.finder.findPath(
                            region, this.mob, targets, maxPathLength, reachRange, visitedShare);
            this.count(second);
            return second;
        } finally {
            this.evaluator.setSwimShare(1);
            this.finder.setToll(PathCosts.bankToll());
            if (this.mob instanceof Dinosaur dinosaur) {
                PathCosts.of(dinosaur).applyTo(dinosaur, 1);
            }
        }
    }

    // The result.

    /** Counts one run of the path finder for the tests. */
    private void count(@Nullable Path found) {
        SearchCount.record(this.mob, this.level.getGameTime(), outcomeOf(found));
    }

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
