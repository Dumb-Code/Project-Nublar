package net.dumbcode.projectnublar.entity.dinosaur.ai.util;

import java.util.Set;
import net.dumbcode.projectnublar.entity.dinosaur.BlockFilter;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.PathCosts;
import net.dumbcode.projectnublar.entity.dinosaur.ai.NeedWalkNavigation;
import net.dumbcode.projectnublar.entity.dinosaur.ai.SearchControl;
import net.dumbcode.projectnublar.entity.dinosaur.ai.SearchResult;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.HerdMoveControl;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.MoveOperation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.pathfinder.PathFinder;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The dinosaurs' navigation: vanilla's ground navigation with the mod's path search
 * ({@link FenceAwareNodeEvaluator}) and changes of its own. {@link PathSearch} holds those of the
 * search, {@link PathFollow} those of the walk along the path. This class keeps what only a
 * subclass of vanilla's navigation can do: it takes vanilla's calls and passes them on, and it
 * gives the two classes vanilla's search and vanilla's protected fields.
 *
 * <p>While the body climbs out of the water or jumps ({@link #isInAir}) the path waits for the end
 * of it.
 */
public class FenceAwareNavigation extends GroundPathNavigation
        implements NeedWalkNavigation, SearchControl {

    /** Vanilla plans a path again only so long after the last time. In ticks. */
    private static final int PLAN_GAP_TICKS = 20;

    /** The path finder. Vanilla's constructor makes it, before the fields of this class: so it has no value here. */
    private TollPathFinder tollFinder;
    /** The prices of water and fire for this animal. */
    private final PathCosts.Cache pathCosts = new PathCosts.Cache();
    private final PathSearch search;
    private final PathFollow follow;

    public FenceAwareNavigation(Mob mob, Level level) {
        super(mob, level);
        FenceAwareNodeEvaluator evaluator = (FenceAwareNodeEvaluator) this.nodeEvaluator;
        this.search = new PathSearch(this, mob, level, this.tollFinder, evaluator);
        this.follow = new PathFollow(this, mob, level, evaluator);
    }

    @Override
    protected PathFinder createPathFinder(int maxVisitedNodes) {
        FenceAwareNodeEvaluator evaluator = new FenceAwareNodeEvaluator();
        evaluator.setCanPassDoors(true);
        this.nodeEvaluator = evaluator;
        this.tollFinder =
                new TollPathFinder(evaluator, maxVisitedNodes, evaluator::isWet, evaluator.stepPrices());
        return this.tollFinder;
    }

    /** Returns the place for the prices of this animal; only {@link PathCosts} reads and writes it. */
    public PathCosts.Cache pathCosts() {
        return this.pathCosts;
    }

    // The search.

    @Override
    public void needWalkGoal(BlockPos spot) {
        this.search.needWalkGoal(spot);
    }

    @Override
    public SearchResult lastResult() {
        return this.search.lastResult();
    }

    @Override
    public void withdrawRequest() {
        this.search.withdrawRequest();
    }

    @Override
    public void setJourneyLimits(BlockPos goal, double jumpRiseBlocks, boolean swimAllowed) {
        this.search.setJourneyLimits(goal, jumpRiseBlocks, swimAllowed);
    }

    @Override
    public void clearJourneyLimits() {
        this.search.clearJourneyLimits();
    }

    @Override
    public double jumpRiseBlocks() {
        JumpEdge.Jumper body = this.mob instanceof Dinosaur dinosaur ? JumpEdge.Jumper.of(dinosaur) : null;
        return body == null ? 0 : body.riseLimit();
    }

    @Override
    public @Nullable Path searchAvoiding(BlockPos target, BlockPos blocked) {
        Path inUse = this.path;
        Path found;
        this.search.avoid(blocked);
        try {
            found = this.createPath(target, 0);
        } finally {
            this.search.avoid(null);
        }
        boolean isOldBetter = found != null && !found.canReach() && inUse != null && !inUse.isDone()
                && inUse.getTarget().distChessboard(found.getTarget()) <= 1;
        return isOldBetter ? inUse : found;
    }

    /**
     * Vanilla takes the path in use away when it gets no new one. A lead asks for a way in each tick, so an animal on
     * a lead stood still whenever its search was refused. After a refusal it keeps its path.
     */
    @Override
    public boolean moveTo(@Nullable Path newPath, double speedModifier) {
        boolean isRefused = newPath == null && this.lastResult() == SearchResult.REFUSED;
        return !isRefused && super.moveTo(newPath, speedModifier);
    }

    @Override
    public @Nullable Path createPath(BlockPos pos, int reachRange) {
        this.search.beginRequest();
        BlockPos inLeaves = this.goalInLeaves(pos);
        return inLeaves == null
                ? super.createPath(pos, reachRange) : this.createPath(Set.of(inLeaves), reachRange);
    }

    /**
     * Returns the goal of a walk into leaves, or null for a goal that vanilla may move. Vanilla moves a goal in a solid
     * block up to the first place that is not solid. For it leaves are solid, so the goal came to lie on top of them,
     * where a body that goes through leaves finds no floor. Here the first block that the body goes through is the goal.
     */
    private @Nullable BlockPos goalInLeaves(BlockPos pos) {
        LevelChunk chunk = this.level.getChunkSource().getChunkNow(
                SectionPos.blockToSectionCoord(pos.getX()), SectionPos.blockToSectionCoord(pos.getZ()));
        if (chunk == null || !(this.mob instanceof Dinosaur dinosaur)) {
            return null;
        }
        BlockFilter filter = dinosaur.blockFilter();
        BlockPos.MutableBlockPos cell = pos.mutable();
        BlockState state = chunk.getBlockState(cell);
        while (state.isSolid() && !filter.readsAsAir(state) && cell.getY() < this.level.getMaxY()) {
            state = chunk.getBlockState(cell.move(Direction.UP));
        }
        return filter.readsAsAir(state) ? cell.immutable() : null;
    }

    @Override
    protected @Nullable Path createPath(
            Set<BlockPos> targets, int radiusOffset, boolean above, int reachRange, float maxPathLength) {
        return this.search.createPath(targets, radiusOffset, above, reachRange, maxPathLength);
    }

    /**
     * Runs vanilla's search, or gives the path in use back when it goes to one of the goals.
     * Vanilla notes the goal and the range of a new path for its next plan.
     *
     * @param visitedShare the part of the places that the search may look at
     * @param mayGiveBack  whether the path in use can be the answer
     */
    @Nullable Path searchAsVanilla(Set<BlockPos> targets, int radiusOffset, boolean above,
                                   int reachRange, float maxPathLength, float visitedShare,
                                   boolean mayGiveBack) {
        Path inUse = this.path;
        if (!mayGiveBack) {
            this.path = null;
        }
        this.setMaxVisitedNodesMultiplier(visitedShare);
        try {
            return super.createPath(targets, radiusOffset, above, reachRange, maxPathLength);
        } finally {
            this.resetMaxVisitedNodesMultiplier();
            this.path = inUse;
        }
    }

    /** Returns {@link PathSearch#reachRange}. */
    static int reachRange(int given, float width) {
        return PathSearch.reachRange(given, width);
    }

    /** Returns {@link PathSearch#swimReachRange}. */
    static int swimReachRange(int given, float width) {
        return PathSearch.swimReachRange(given, width);
    }

    /**
     * Whether the body climbs out of the water or jumps now, for at most some 20 ticks. In the air vanilla plans no
     * path, so a hunter whose prey moves would lose its walk, and vanilla takes a place for reached when the body is
     * above it.
     */
    boolean isInAir() {
        MoveOperation operation = this.mob.getMoveControl() instanceof HerdMoveControl control
                ? control.moveOperation() : MoveOperation.NONE;
        return operation == MoveOperation.CLIMB_OUT || operation == MoveOperation.JUMP;
    }

    /** Whether vanilla plans a path now: the body stands on the ground, is in a liquid or rides. */
    boolean canPlanNow() {
        return this.canUpdatePath();
    }

    /**
     * Vanilla plans the path again after a block change near it, and takes the old path away first. While the body
     * climbs out of the water or jumps the path waits, so the new plan waits too. It also waits for a search to
     * another goal that stands in the line.
     *
     * <p>A plan that is refused is still owed: the animal keeps the path that it had, or its walk would end, and it
     * asks again in the next tick.
     */
    @Override
    public void recomputePath() {
        if (this.isInAir() || this.search.isWaitingForOtherThan(this.getTargetPos())) {
            this.recomputePathLater();
            return;
        }
        boolean plansNow = this.level.getGameTime() - this.timeLastRecompute > PLAN_GAP_TICKS
                && this.canUpdatePath() && this.getTargetPos() != null;
        Path before = this.path;
        long lastPlan = this.timeLastRecompute;
        super.recomputePath();
        if (plansNow && this.lastResult() == SearchResult.REFUSED) {
            this.path = before;
            this.timeLastRecompute = lastPlan;
            this.recomputePathLater();
        }
    }

    /** Plans the path to the same goal again at the next tick for which vanilla allows it. */
    void recomputePathLater() {
        this.hasDelayedRecomputation = true;
    }

    /** Plans the path to the same goal again in this tick, however new the last plan is. */
    void recomputePathNow() {
        this.timeLastRecompute = this.level.getGameTime() - PLAN_GAP_TICKS - 1;
        this.recomputePath();
    }

    // The walk.

    /**
     * Vanilla walks to the next path node, and {@link PathFollow#steer} corrects that. While the
     * body climbs out of the water or jumps the path waits: no place is reached, and no walk is
     * stuck.
     */
    @Override
    public void tick() {
        if (this.isInAir()) {
            return;
        }
        if (this.follow.isFallingToTakeOff()) {
            this.follow.aimAtNextPlace();
            return;
        }
        super.tick();
        if (this.isDone() || this.isInAir()) {
            return;
        }
        this.follow.steer();
    }

    /**
     * Ends the path. Vanilla keeps a new plan that it still owes; here that plan belongs to the hunt that ends, and
     * the animal would walk to the old place of its prey.
     */
    @Override
    public void stop() {
        super.stop();
        this.hasDelayedRecomputation = false;
        this.follow.stop();
    }

    @Override
    protected void followThePath() {
        this.follow.followThePath();
    }

    @Override
    protected void doStuckDetection(Vec3 feet) {
        this.follow.easeStuckDetection(feet);
        super.doStuckDetection(feet);
    }

    @Override
    protected Vec3 getTempMobPos() {
        return this.follow.feet();
    }

    /** Returns vanilla's place of the animal on its path. */
    Vec3 feetAsVanilla() {
        return super.getTempMobPos();
    }

    /** Returns the height at which the body stands at a place of the path, as vanilla reads it. */
    double groundYAt(Vec3 place) {
        return this.getGroundY(place);
    }

    double speedModifier() {
        return this.speedModifier;
    }

    /**
     * Sets how near the body comes to a place of the path before it goes on, in blocks on each
     * axis.
     */
    void setMaxDistanceToWaypoint(float blocks) {
        this.maxDistanceToWaypoint = blocks;
    }

    // Vanilla's two checks of a walk that gets no further.

    int ticksSinceStuckCheck() {
        return this.tick - this.lastStuckCheck;
    }

    /** Returns where the animal was at the last check. */
    Vec3 stuckCheckPlace() {
        return this.lastStuckCheckPos;
    }

    void setStuckCheckPlace(Vec3 feet) {
        this.lastStuckCheckPos = feet;
    }

    void restartStuckCheckTicks() {
        this.lastStuckCheck = this.tick;
    }

    /** Whether vanilla counts the time of the way to this path node now. */
    boolean isTimedNode(BlockPos node) {
        return node.equals(this.timeoutCachedNode);
    }

    void restartNodeTimeout() {
        this.timeoutTimer = 0;
    }
}
