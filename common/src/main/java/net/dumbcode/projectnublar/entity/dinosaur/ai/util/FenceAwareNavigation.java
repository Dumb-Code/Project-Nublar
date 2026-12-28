package net.dumbcode.projectnublar.entity.dinosaur.ai.util;

import java.util.Set;
import net.dumbcode.projectnublar.entity.dinosaur.BlockFilter;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.PathCosts;
import net.dumbcode.projectnublar.entity.dinosaur.ai.NeedWalkNavigation;
import net.dumbcode.projectnublar.entity.dinosaur.ai.RouteReport;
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
 * search, {@link PathReplan} those of a new path to the same goal, {@link PathFollow} those of the
 * walk along the path. This class keeps what only a subclass of vanilla's navigation can do: it
 * takes vanilla's calls and passes them on, and it gives the other classes vanilla's search and
 * vanilla's protected fields.
 *
 * <p>While the body climbs out of the water or jumps ({@link #isInAir}) the path waits for the end
 * of it.
 */
public class FenceAwareNavigation extends GroundPathNavigation
        implements NeedWalkNavigation, SearchControl {

    /** The path finder. Vanilla's constructor makes it, before the fields of this class: so it has no value here. */
    private TollPathFinder tollFinder;
    /** The prices of water and fire for this animal. */
    private final PathCosts.Cache pathCosts = new PathCosts.Cache();
    private final PathSearch search;
    private final PathReplan replan;
    private final PathFollow follow;

    public FenceAwareNavigation(Mob mob, Level level) {
        super(mob, level);
        FenceAwareNodeEvaluator evaluator = (FenceAwareNodeEvaluator) this.nodeEvaluator;
        this.search = new PathSearch(this, mob, level, this.tollFinder, evaluator);
        this.replan = new PathReplan(this, this.search, mob, level);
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
    public boolean isOnNeedWalk() {
        return this.isInProgress() && this.search.isNeedWalkOn();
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
    public void withdrawRequestTo(BlockPos goal) {
        this.search.withdrawRequestTo(goal);
    }

    @Override
    public void setJourneyLimits(
            BlockPos goal, double jumpRiseBlocks, double stepRiseBlocks, boolean swimAllowed) {
        this.search.setJourneyLimits(goal, jumpRiseBlocks, stepRiseBlocks, swimAllowed);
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
                && !this.waitsForNewPath() && inUse.getTarget().distChessboard(found.getTarget()) <= 1;
        return isOldBetter ? inUse : found;
    }

    @Override
    public RouteReport inspect(BlockPos target) {
        return this.search.inspect(target);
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
     * Vanilla notes the goal and the range of a new path for its next plan. It takes the noted goal for that of the
     * path in use, also when the animal only looked for that path and never set off on it. Then the path in use is
     * no answer.
     *
     * @param visitedShare the part of the places that the search may look at
     * @param mayGiveBack  whether the path in use can be the answer
     */
    @Nullable Path searchAsVanilla(Set<BlockPos> targets, int radiusOffset, boolean above,
                                   int reachRange, float maxPathLength, float visitedShare,
                                   boolean mayGiveBack) {
        Path inUse = this.path;
        boolean goesToNotedGoal = inUse != null && inUse.getTarget().equals(this.getTargetPos());
        if (!mayGiveBack || !goesToNotedGoal) {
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

    // A new path to the same goal.

    /**
     * Hears of each block of the level whose shape changed. A change beside the way marks the path ({@link
     * PathReplan}). The answer is always no: on a yes the game would search at once, outside the gates of the
     * searches.
     */
    @Override
    public boolean shouldRecomputePath(BlockPos pos) {
        this.replan.noteChange(pos);
        return false;
    }

    /** Marks the path in use. It runs no search: the animal asks one new path at its next tick. */
    @Override
    public void recomputePath() {
        this.replan.mark();
    }

    @Override
    public boolean requestReplacement() {
        return this.replan.request();
    }

    /**
     * Gives the path in use up and asks a new one now: the animal cannot make its jump, or the path leads into a
     * danger right before the body. While the search is refused the animal stands.
     */
    void giveUpPath() {
        this.replan.giveUp();
    }

    /** Whether a change can have closed the path in use, and the animal has no other one yet. */
    boolean isInDoubt() {
        return this.replan.isInDoubt();
    }

    /** Whether the animal gave its path up and stands until it gets a new one. */
    boolean waitsForNewPath() {
        return this.replan.isWaiting();
    }

    /**
     * Searches a new path to the goal of the path in use, which stays and is no answer. It is vanilla's new plan, so it
     * comes as near to the goal as the old path had to. But vanilla plans to the goal of its last search, and the
     * animal can have looked for a way to another place since then. Call it only when the animal can plan now ({@link
     * #canPlanNow}).
     *
     * @return the path, or null when there is none now; {@link #lastResult} says why
     */
    @Nullable Path planAgain() {
        Path inUse = this.path;
        // Vanilla waits 20 ticks after its last plan. The waits of a dinosaur are those of PathReplan.
        this.timeLastRecompute = PathReplan.NEVER;
        this.search.setReplan(true);
        try {
            if (inUse.getTarget().equals(this.getTargetPos())) {
                super.recomputePath();
            } else {
                this.path = null;
                this.path = this.createPath(inUse.getTarget(), 0);
            }
            return this.path;
        } finally {
            this.search.setReplan(false);
            this.path = inUse;
        }
    }

    /** Puts a path in the place of the one in use; null for none. The walk goes on at its speed. */
    void takePath(@Nullable Path next) {
        this.path = next;
    }

    /**
     * Vanilla takes the path in use away when it gets no new one. A lead asks for a way in each tick, so an animal on
     * a lead stood still whenever its search was refused. After a refusal it keeps its path.
     */
    @Override
    public boolean moveTo(@Nullable Path newPath, double speedModifier) {
        if (newPath == null && this.lastResult() == SearchResult.REFUSED) {
            return false;
        }
        boolean goes = super.moveTo(newPath, speedModifier);
        this.replan.noteWalk(goes ? this.path : null);
        return goes;
    }

    // The walk.

    /**
     * Vanilla walks to the next path node, and {@link PathFollow#steer} corrects that. While the
     * body climbs out of the water or jumps the path waits: no place is reached, and no walk is
     * stuck. An animal that gave its path up stands until it has a new one.
     */
    @Override
    public void tick() {
        this.search.tick();
        if (this.isInAir()) {
            return;
        }
        this.replan.tick();
        if (this.replan.isWaiting()) {
            return;
        }
        if (this.follow.isFallingToTakeOff()) {
            this.follow.aimAtNextPlace();
            return;
        }
        super.tick();
        this.replan.keepGivenUp();
        if (this.isDone() || this.isInAir() || this.replan.isWaiting()) {
            return;
        }
        this.follow.steer();
    }

    /**
     * Whether the animal would go on over an edge or into a hazard before it comes to rest. It counts no walls, and it
     * needs no path.
     */
    public boolean rollsOffLand() {
        return this.mob instanceof Dinosaur dinosaur && this.follow.rollsOffLand(dinosaur);
    }

    /**
     * Returns whether the animal goes along a path now. One that gave its path up stands and waits, so it does not,
     * but its walk is not over: {@link #isDone} says no too.
     */
    @Override
    public boolean isInProgress() {
        return super.isInProgress() && !this.replan.isWaiting();
    }

    /** Ends the path, and the new plan that it still owes: that one belongs to the walk that ends. */
    @Override
    public void stop() {
        super.stop();
        this.replan.stop();
        this.follow.stop();
    }

    @Override
    protected void followThePath() {
        this.follow.followThePath();
    }

    @Override
    public @Nullable BlockPos lastCutCorner() {
        return this.follow.cutCorner().place(this.level.getGameTime());
    }

    @Override
    public int ticksSinceCutCorner() {
        return this.follow.cutCorner().age(this.level.getGameTime());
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
