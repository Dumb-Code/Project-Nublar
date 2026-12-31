package net.dumbcode.projectnublar.entity.dinosaur.ai.util;

import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Predicate;
import net.dumbcode.projectnublar.entity.dinosaur.ActReach;
import net.dumbcode.projectnublar.entity.dinosaur.ActReach.Aim;
import net.dumbcode.projectnublar.entity.dinosaur.BlockFilter;
import net.dumbcode.projectnublar.entity.dinosaur.DinoMoveControl;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.PathCosts;
import net.dumbcode.projectnublar.entity.dinosaur.ProbeGrid;
import net.dumbcode.projectnublar.entity.dinosaur.ai.NeedWalkNavigation;
import net.dumbcode.projectnublar.entity.dinosaur.ai.RouteReport;
import net.dumbcode.projectnublar.entity.dinosaur.ai.SearchControl;
import net.dumbcode.projectnublar.entity.dinosaur.ai.SearchResult;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.behavior.EntityTracker;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.pathfinder.PathFinder;
import net.minecraft.world.phys.Vec3;
import net.tslat.smartbrainlib.util.BrainUtil;
import org.jetbrains.annotations.Nullable;

/**
 * The dinosaurs' navigation: vanilla's ground navigation with the mod's path search
 * ({@link FenceAwareNodeEvaluator}) and changes of its own. {@link PathSearch} holds those of the
 * search, {@link PathReplan} those of a new path to the same goal, {@link AnimalWalk} those of the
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
    private final AnimalWalk walk;

    /** What the animal acts on at the end of a walk, and the walk target of that walk. */
    private @Nullable Aim actAim;
    private @Nullable WalkTarget actWalk;
    /** The aim of the last hunt, and its prey. */
    private @Nullable Aim huntAim;
    private @Nullable LivingEntity prey;

    /** How often the walk was stopped ({@link #stops}). */
    private int stops;

    /**
     * Makes the navigation of an animal. It reads nothing of the animal yet.
     *
     * @param dinosaur the animal
     * @param level its level
     */
    public FenceAwareNavigation(Dinosaur dinosaur, Level level) {
        super(dinosaur, level);
        FenceAwareNodeEvaluator evaluator = (FenceAwareNodeEvaluator) this.nodeEvaluator;
        this.search = new PathSearch(this, dinosaur, level, this.tollFinder, evaluator);
        this.replan = new PathReplan(this, this.search, dinosaur, level);
        this.walk = new AnimalWalk(this, dinosaur, level, evaluator);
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

    /**
     * Names what the animal acts on at the end of the walk that it has now. Call it after the walk target is set: the
     * aim counts as long as the animal keeps that target.
     */
    public void actAim(Aim aim) {
        this.actAim = aim;
        this.actWalk = this.search.walkTarget();
    }

    /** Returns what the animal acts on at the end of its walk: its prey in a hunt. Null for any other walk. */
    public @Nullable Aim actAim() {
        WalkTarget target = this.search.walkTarget();
        if (target == null || target == this.actWalk) {
            return target == null ? null : this.actAim;
        }
        LivingEntity hunted = this.mob.getTarget();
        boolean isHunt = hunted != null && target.getTarget() instanceof EntityTracker tracker
                && tracker.getEntity() == hunted;
        return isHunt ? this.aimAt(hunted) : null;
    }

    private Aim aimAt(LivingEntity hunted) {
        if (this.prey != hunted || this.huntAim == null) {
            this.prey = hunted;
            this.huntAim = new Aim(hunted.position(),
                    (hunter, feet) -> hunter.isWithinBiteReach(hunted, 0, feet), ActReach.HALF_ANGLE);
        }
        this.huntAim = this.huntAim.at(hunted.position());
        return this.huntAim;
    }

    /** A walk whose search found no way to its goal counts only while the animal goes along a path. */
    @Override
    public boolean isOnNeedWalk() {
        boolean isToAct = this.actAim != null && this.actAim.halfAngle() < ActReach.ANY_SIDE
                && this.actWalk == this.search.walkTarget() && this.actWalk != null;
        return (isToAct || this.search.isNeedWalkOn())
                && (this.isInProgress() || !BrainUtil.hasMemory(this.mob, MemoryModuleType.CANT_REACH_WALK_TARGET_SINCE));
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
                && !this.waitsForNewPath() && this.search.isOpen(inUse)
                && inUse.getTarget().distChessboard(found.getTarget()) <= 1;
        return isOldBetter ? inUse : found;
    }

    /**
     * The last search of an order whose tries are used up ({@link OrderProgress#areTriesUsedUp}): for the low pose of
     * an animal that ducks.
     *
     * @param target the goal
     * @return a path for the low pose to the goal; null for none, for an animal that does not duck, and when the
     *     search was refused ({@link #lastResult} says which)
     */
    public @Nullable Path searchLast(BlockPos target) {
        this.search.beginRequest();
        if (!(this.mob instanceof Dinosaur dinosaur) || !LowPose.isOpenTo(dinosaur)) {
            return null;
        }
        Path found = this.createPath(target, 0);
        return found != null && found.canReach() && this.isLow(found) ? found : null;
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
        this.walk.forgetWhoLeft();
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
        MoveOperation operation = this.mob.getMoveControl() instanceof DinoMoveControl control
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

    /**
     * Lets the next searches lead round the places where other bodies are.
     *
     * @param taken the ground of each of them
     */
    void goRound(List<TakenWay> taken) {
        this.search.goRound(taken);
    }

    /** Asks one new path that leads round them. With none the animal goes on along its own. */
    void askPathRound() {
        this.replan.askRound();
    }

    /** Returns whether it still waits for the answer to {@link #askPathRound}. */
    boolean asksPathRound() {
        return this.replan.leadsIntoOthers();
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
     * Goes to a place in the world, as an animal on a lead does, with the middle of the body.
     * The goal of a path is the first cell of the body: with that at the place a wide animal walks
     * half its width beside its leader, and into the post of a gate.
     */
    @Override
    public boolean moveTo(double x, double y, double z, double speedModifier) {
        double middle = ProbeGrid.nodeCentre(0, this.mob.getBbWidth()) - 0.5;
        return super.moveTo(x - middle, y, z - middle, speedModifier);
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
        this.walk.lookAgain();
        return goes;
    }

    /** Returns whether a search of the animal was refused in this tick: it waits for its place. */
    public boolean isWaitingForSearch() {
        return this.search.isWaiting();
    }

    /** Returns {@link PathSearch#proposedPlace}. */
    int proposedPlace(Path path) {
        return this.search.proposedPlace(path);
    }

    /** Returns {@link PathSearch#isLow}. */
    boolean isLow(Path path) {
        return this.search.isLow(path);
    }

    /** Returns whether the animal walks a path that leads round each vehicle, and not through one that it shoves. */
    public boolean goesRoundVehicles() {
        return !this.isDone() && !this.search.isShoving(this.path);
    }

    /** Returns the path in use when it is one for the low pose ({@link #isLow}), else null. */
    @Nullable Path lowPath() {
        return this.isDone() || !this.search.isLow(this.path) ? null : this.path;
    }

    // The walk.

    /**
     * Lets the planner lead the animal ({@link AnimalWalk}). Vanilla's own steering never runs, and
     * only the planner moves a path on. Vanilla's two checks of a walk that gets no further do not
     * run either: the clock of the order bounds each walk ({@link OrderProgress}).
     *
     * <p>While the body climbs out of the water or jumps the path waits: no place is reached, and
     * no walk is stuck. It also waits while the animal goes out backward ({@link BackOut}). A new
     * path that is asked for on that way, as round the corner at which it had no room or through a
     * fence that opened, waits for the end of it. An animal that gave its path up stands until it
     * has a new one.
     */
    @Override
    public void tick() {
        this.search.tick();
        if (this.isInAir()) {
            this.walk.noteFlight();
            return;
        }
        this.walk.noteWay();
        if (this.walk.isBackingOut()) {
            this.tick++;
            this.replan.tick();
            this.walk.goOut();
            return;
        }
        this.replan.tick();
        if (this.replan.isWaiting()) {
            return;
        }
        this.tick++;
        this.walk.tick();
        this.replan.keepGivenUp();
    }

    /**
     * Asks for a walk straight to a place in the next tick, with no path. {@link
     * DinoMoveControl#setWantedPosition} calls it.
     *
     * @param x the place, in blocks
     * @param y the height of its floor, in blocks
     * @param z the place, in blocks
     * @param speedModifier the speed modifier of the walk
     */
    public void walkStraightTo(double x, double y, double z, double speedModifier) {
        this.walk.walkStraightTo(x, y, z, speedModifier);
    }

    /** Returns the curve on which the planner leads the animal now, or null for none. */
    CurveStep.@Nullable Curve keptCurve() {
        return this.walk.keptCurve();
    }

    /** Returns the state of the order of the animal: what became of its walk to one goal. */
    public OrderProgress orderProgress() {
        return this.walk.orderProgress();
    }

    /** Returns whether the animal goes out of a narrow place backward now, or on its curve out. */
    public boolean isBackingOut() {
        return this.walk.isBackingOut();
    }

    /** Lets a test hear why the planner of this animal refuses each way, from now on. */
    public void tellRefusals(Consumer<String> listener) {
        this.walk.tellRefusals(listener);
    }

    /** Returns {@link AnimalWalk#isBetweenWalls}. */
    boolean isBetweenWalls(double blocks) {
        return this.walk.isBetweenWalls(blocks);
    }

    /** Returns {@link AnimalWalk#isInLane}. */
    public boolean isInLane(double blocks) {
        return this.walk.isInLane(blocks);
    }

    /** Returns {@link AnimalWalk#isOffItsPath}. */
    boolean isOffItsPath() {
        return this.walk.isOffItsPath();
    }

    /** Returns {@link BackOut#comesTo}. */
    boolean comesToOnItsWayOut(double blocks, double partBlocks, Predicate<CurveStep.Pose> kind) {
        return this.walk.comesToOnItsWayOut(blocks, partBlocks, kind);
    }

    /** Returns what the animal does when it meets others. */
    Meetings meetings() {
        return this.walk.meetings();
    }

    /** Returns the ticks of the curves that the planner keeps, from their starts; 0 for none. */
    public int curveTicks() {
        return this.walk.curveTicks();
    }

    /** Returns whether the path in use failed: no curve leads on along it, and its corner is closed. */
    public boolean hasPathFailed() {
        return this.walk.hasPathFailed();
    }

    /**
     * Returns whether the animal goes along a path now. One that gave its path up, or whose path failed, stands and
     * waits, so it does not, but its walk is not over: {@link #isDone} says no too.
     */
    @Override
    public boolean isInProgress() {
        return super.isInProgress() && !this.replan.isWaiting() && !this.walk.hasPathFailed();
    }

    /** Ends the path, and the new plan that it still owes: that one belongs to the walk that ends. */
    @Override
    public void stop() {
        this.stops++;
        super.stop();
        this.replan.stop();
        this.walk.stop();
    }

    /** Returns how often the walk of this animal was stopped ({@link #stop}) so far. */
    public int stops() {
        return this.stops;
    }

    /** Vanilla's way to follow a path: the planner does it ({@link #tick}). */
    @Override
    protected void followThePath() {
        throw new IllegalStateException("only the planner follows a path");
    }

    @Override
    public @Nullable BlockPos lastCutCorner() {
        return this.walk.cutCorner().place(this.level.getGameTime());
    }

    @Override
    public int ticksSinceCutCorner() {
        return this.walk.cutCorner().age(this.level.getGameTime());
    }

    @Override
    protected Vec3 getTempMobPos() {
        return this.walk.feet();
    }

    /** Returns vanilla's place of the animal on its path. */
    Vec3 feetAsVanilla() {
        return super.getTempMobPos();
    }

    /** Returns the height at which the body stands at a place of the path, as vanilla reads it. */
    double groundYAt(Vec3 place) {
        return this.getGroundY(place);
    }

    /** Returns the speed modifier of the path in use, or of the last one. */
    public double speedModifier() {
        return this.speedModifier;
    }
}
