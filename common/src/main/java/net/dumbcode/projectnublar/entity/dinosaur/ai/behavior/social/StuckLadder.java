package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

import java.util.List;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.entity.dinosaur.BlockFilter;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.LabHatchling;
import net.dumbcode.projectnublar.entity.dinosaur.TravelKeys;
import net.dumbcode.projectnublar.entity.dinosaur.ai.SearchControl;
import net.dumbcode.projectnublar.entity.dinosaur.ai.SearchResult;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.HerdMoveControl.StuckRung;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.StuckDetector.Doing;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.tslat.smartbrainlib.util.BrainUtil;
import org.jetbrains.annotations.Nullable;

/**
 * What an animal that blocks hold does to get free, in a herd or alone. The {@link StuckDetector}
 * tells that it is stuck. Then it goes up one rung after the other. Each rung has the {@value
 * StuckDetector#WINDOW_TICKS} counted ticks of a window to bring it on, a slow animal some more;
 * when it gets on, the ladder ends.
 *
 * <ol>
 *   <li><b>A new path</b> to the same goal, round the place that it did not get to ({@link
 *       #askPath}).
 *   <li><b>The free way</b>: it walks to the end of the longest free run of the 8 directions
 *       ({@link #longestRun}), also while it has a path.
 *   <li><b>The snap</b>: it is set on a free spot at most a block or so away ({@link SnapRung}).
 *       Then the ladder waits {@value #WAIT_TICKS} ticks and starts again.
 * </ol>
 *
 * <p>After the second and the third rung the animal stands in another place, and its path began in
 * the old one. So it asks a new path to the same goal there too.
 *
 * <p>An animal that stands on purpose, takes a turn, waits behind a mate, swims, rides, has a rider
 * or is on a lead is not stuck ({@link #doing}), and neither is one that has arrived or rests
 * ({@link #isAtRest}). The ladder has no goal of its own: each rung begins only while the animal
 * wants to get somewhere, and the new path goes to where it wants to go in that tick.
 *
 * <p>A part of {@link HerdMoveControl}, which keeps the order of the tick. The server thread only.
 *
 * <p>Cost: one look at the path and at the walk target every 2 ticks for each animal, so it grows
 * with their number. A rung costs more, once in {@value StuckDetector#WINDOW_TICKS} ticks for an
 * animal that stays stuck: one path search, or at most 64 stand tests, or one {@link SnapRung}.
 */
final class StuckLadder {
    /** The ticks after the last rung until the ladder starts again. */
    private static final int WAIT_TICKS = 200;

    /**
     * A target this much farther away than the width of the body is still to be reached, and a
     * steering point that is so far away ({@link #isSteeringOn}).
     */
    private static final double TARGET_BLOCKS = 2;

    /**
     * A path whose end is nearer than this is walked to its end (start value). A hunter at the foot
     * of a pillar gets one such path after the other, and no block holds it.
     */
    private static final double PATH_END_BLOCKS = 1;

    /**
     * An animal with no goal for so long rests. The walk of the library pauses for up to 39 ticks
     * before it takes the next target, and that is no rest.
     */
    private static final int REST_TICKS = 40;

    /** The most steps of a run, of a block each. */
    private static final int MAX_RUN_STEPS = 8;

    /** A run goes down at most so far in one step, in blocks. */
    private static final double MAX_RUN_DROP = 2;

    /** The animal walks to the end of a run for at most so many counted ticks. */
    private static final int RUN_TICKS = 60;

    /**
     * A run ends after so many ticks at the latest, also while a mate stands in its way: those
     * ticks do not count.
     */
    private static final int MAX_RUN_TICKS = 120;

    /**
     * A goal so far from the one at the start of a run is a new one, in blocks (start value: the
     * length of a run). A goal that moves, such as prey or a place in the herd, stays the same one.
     */
    private static final double NEW_GOAL_BLOCKS = 8;

    /** An animal so near the end of its run stands there, in blocks (start value). */
    private static final double RUN_END_BLOCKS = 0.5;

    /** The speed modifier of the walk to the end of a run: the walk of the animal. */
    private static final double RUN_MODIFIER = 1;

    /** The part of a slanted step along x and along z: the step is a block long too. */
    private static final double SLANT = Math.sqrt(0.5);

    /** The 8 directions of a run, x and z after each other. */
    private static final double[] DIRECTIONS = {
        1, 0, SLANT, SLANT, 0, 1, -SLANT, SLANT, -1, 0, -SLANT, -SLANT, 0, -1, SLANT, -SLANT
    };

    private final Dinosaur dinosaur;
    private final HerdMoveControl control;
    private final HerdSteering steering;
    private final BodyGuard guard;
    private final StuckDetector detector = new StuckDetector();
    private StuckRung rung = StuckRung.NONE;

    /** The walk target and the path of the last look at which the animal tried; else null. */
    private @Nullable WalkTarget lastWalk;

    private @Nullable Path lastPath;

    /** For how long the animal has had no goal, in ticks. */
    private int noGoalTicks;

    /** The animal was found stuck, and the next rung has not begun yet. */
    private boolean isRungDue;

    /** The place that the animal did not get to, which the new path goes round. */
    private BlockPos heldAt = BlockPos.ZERO;

    /** A new path is asked for, and no search has run for it yet. */
    private boolean asksPath;

    /** The goal of the last search that was refused, or null when none waits. */
    private @Nullable BlockPos askedGoal;

    /** The end of the run to which the animal walks, or null while it walks none. */
    private @Nullable Vec3 runEnd;

    private int runTicks;

    /** The game time at which the run ends, whatever holds the animal. */
    private long runLimit;

    /** Where the animal wanted to go when the run began. */
    private BlockPos runGoal = BlockPos.ZERO;

    /** The game time from which the ladder may start again after its last rung. */
    private long waitEnd;

    StuckLadder(
            Dinosaur dinosaur, HerdMoveControl control, HerdSteering steering, BodyGuard guard) {
        this.dinosaur = dinosaur;
        this.control = control;
        this.steering = steering;
        this.guard = guard;
    }

    /** Returns the rung on which the animal is, {@code NONE} while it is not stuck. */
    StuckRung rung() {
        return this.rung;
    }

    /**
     * Step 8 of the tick, after the body has its input. While a new path waits for its search the
     * counts stand still: the search is no failed rung.
     */
    void tick(ServerLevel level) {
        if (this.asksPath && this.gotOnBeforeItsPath()) {
            this.dropAsk();
        }
        if (this.asksPath) {
            this.askPath(level);
            if (this.asksPath) {
                return;
            }
        }
        if (this.runEnd != null && this.isRunOver(level)) {
            this.endRun();
        }
        if (this.detector.isDue()) {
            this.look(level);
        }
    }

    /**
     * Whether the animal got on while the new path of the first rung waits for its search. That
     * path would lead it round a place that does not hold it any more. After the other rungs the
     * animal stands in another place on purpose, and needs its new path.
     */
    private boolean gotOnBeforeItsPath() {
        return this.rung == StuckRung.NEW_PATH
                && this.detector.hasGotOn(this.dinosaur.position(), this.control.wantedPace());
    }

    private void look(ServerLevel level) {
        Doing doing = this.doing();
        if (this.isAtRest(doing)) {
            this.forget();
            return;
        }
        if (doing == Doing.TRIES) {
            this.lastWalk = this.walkTarget();
            this.lastPath = this.dinosaur.getNavigation().getPath();
        }
        if (doing == Doing.TRIES && this.runEnd != null) {
            this.runTicks += StuckDetector.LOOK_TICKS;
        }
        int windowTicks =
                StuckDetector.windowTicks(
                        this.dinosaur.getAttributeValue(Attributes.MOVEMENT_SPEED));
        switch (this.detector.look(
                this.dinosaur.position(), this.control.wantedPace(), windowTicks, doing)) {
            case NOTHING -> {}
            // A run goes on to its end, so that the animal is clear of the place that held it.
            case PROGRESS -> {
                this.leaveLadder();
                this.waitEnd = 0;
            }
            case CALM -> this.leaveLadder();
            case STUCK -> this.isRungDue = true;
        }
        if (this.isRungDue && (this.isBusy() || this.control.swims())) {
            this.isRungDue = false;
        }
        if (this.isRungDue && this.mayClimb(level, doing)) {
            this.isRungDue = false;
            this.climb(level);
        }
        if (this.runTicks >= RUN_TICKS) {
            this.endRun();
        }
    }

    /**
     * Whether the next rung may begin now: the animal wants to get somewhere, and the wait after
     * the last rung is over.
     */
    private boolean mayClimb(ServerLevel level, Doing doing) {
        boolean isFirstRung = this.rung == StuckRung.NONE || this.rung == StuckRung.SNAP;
        return doing == Doing.TRIES
                && this.goal() != null
                && (!isFirstRung || level.getGameTime() >= this.waitEnd);
    }

    private void leaveLadder() {
        this.rung = StuckRung.NONE;
        this.isRungDue = false;
    }

    /** The animal is not stuck: both counts begin again, and nothing of its last walk is kept. */
    private void forget() {
        this.leaveLadder();
        this.lastWalk = null;
        this.lastPath = null;
        this.detector.restart(this.dinosaur.position());
    }

    // What the animal does.

    private Doing doing() {
        if (this.control.swims()) {
            return Doing.SWIMS;
        }
        if (this.isBusy()
                || waitsForItsTurn(this.control.turnVerdict())
                || this.waitsBehindMate()) {
            return Doing.WAITS;
        }
        return this.isTrying() ? Doing.TRIES : Doing.RESTS;
    }

    /**
     * Whether the animal has a part of its turn left. It hardly gets on then, and no block holds
     * it. A Brachiosaurus that turned and set off in the open used up its window with that.
     */
    static boolean waitsForItsTurn(TurnGate.Verdict verdict) {
        return verdict != TurnGate.Verdict.WALK;
    }

    /**
     * Whether something else has the animal: what it does on purpose, its seat, its rider or its
     * lead.
     */
    private boolean isBusy() {
        return this.dinosaur.isPassenger()
                || this.dinosaur.isVehicle()
                || this.dinosaur.isLeashed()
                || this.dinosaur.isStandingOnPurpose();
    }

    /**
     * Whether the animal has arrived or rests, so that no block holds it. It has arrived when its
     * goal is near, or when its last walk ended there. A walk that ended elsewhere can be one that
     * was held, so it is a rest only when no other one follows.
     */
    private boolean isAtRest(Doing doing) {
        if (doing != Doing.RESTS) {
            this.noGoalTicks = 0;
            return false;
        }
        if (this.hasGoal() || this.hasEndedItsWalk()) {
            return true;
        }
        this.noGoalTicks += StuckDetector.LOOK_TICKS;
        return this.noGoalTicks >= REST_TICKS;
    }

    /** Whether the last walk came to its goal, by the rule of the library or by its path. */
    private boolean hasEndedItsWalk() {
        if (this.lastPath != null && this.lastPath.isDone() && this.lastPath.canReach()) {
            return true;
        }
        return this.lastWalk != null
                && this.lastWalk
                                .getTarget()
                                .currentBlockPosition()
                                .distManhattan(this.dinosaur.blockPosition())
                        <= this.lastWalk.getCloseEnoughDist();
    }

    private boolean hasGoal() {
        return this.walkTarget() != null
                || this.dinosaur.getNavigation().isInProgress()
                || this.steering.isRequested();
    }

    /** Where the animal wants to go now, or null when it wants to go nowhere. */
    private @Nullable BlockPos goal() {
        WalkTarget walk = this.walkTarget();
        if (walk != null) {
            return walk.getTarget().currentBlockPosition();
        }
        Path path = this.dinosaur.getNavigation().getPath();
        if (path != null && !path.isDone()) {
            return path.getTarget();
        }
        return this.steering.isRequested()
                ? BlockPos.containing(
                        this.steering.lastTargetX(),
                        this.dinosaur.getY(),
                        this.steering.lastTargetZ())
                : null;
    }

    /**
     * Whether mates hold the animal, or its place in the herd does. A wait behind a mate stays a
     * wait however long it takes: the herd path of {@link ProgressMonitor} ends it. An animal that
     * steps away from mates waits for its walk too.
     */
    private boolean waitsBehindMate() {
        return this.guard.blocker() != null
                || this.control.overriding()
                || this.steering.isWaiting()
                || (this.steering.isRequested() && this.steering.yieldTimedOut());
    }

    /**
     * Whether the animal wants to get somewhere: it has a part of its path before it, or its target
     * is not near. Distances to a target are measured over the ground, because no walk brings an
     * animal nearer to what is above it.
     */
    private boolean isTrying() {
        if (this.runEnd != null) {
            return true;
        }
        Path path = this.dinosaur.getNavigation().getPath();
        if (path != null && !path.isDone()) {
            Vec3 end = path.getEntityPosAtNode(this.dinosaur, path.getNodeCount() - 1);
            if (this.isBeyond(end, PATH_END_BLOCKS)
                    || Math.abs(end.y - this.dinosaur.getY()) > PATH_END_BLOCKS) {
                return true;
            }
        }
        double near = this.dinosaur.getBbWidth() + TARGET_BLOCKS;
        WalkTarget walk = this.walkTarget();
        if (walk != null && this.isBeyond(walk.getTarget().currentPosition(), near)) {
            return true;
        }
        return this.steering.isRequested()
                && isSteeringOn(
                        this.steering.lastTargetX() - this.dinosaur.getX(),
                        this.steering.lastTargetZ() - this.dinosaur.getZ());
    }

    /**
     * Whether a follower still has to get to the point to which its herd steers it. That point is
     * no goal: it lies at most {@link TravelOrder#LOOK_AHEAD} blocks ahead on the trail, however
     * wide the body is. With the width in the measure, as for a walk target, a Triceratops in its
     * lane never tried to get on.
     *
     * @param dx the way to the point along x, in blocks
     * @param dz the way to the point along z, in blocks
     */
    static boolean isSteeringOn(double dx, double dz) {
        return dx * dx + dz * dz > TARGET_BLOCKS * TARGET_BLOCKS;
    }

    private @Nullable WalkTarget walkTarget() {
        return BrainUtil.getMemory(this.dinosaur, MemoryModuleType.WALK_TARGET);
    }

    /** Whether a place is farther away over the ground than some blocks. */
    private boolean isBeyond(Vec3 place, double blocks) {
        return this.isBeyond(place.x, place.z, blocks);
    }

    private boolean isBeyond(double x, double z, double blocks) {
        double dx = x - this.dinosaur.getX();
        double dz = z - this.dinosaur.getZ();
        return dx * dx + dz * dz > blocks * blocks;
    }

    // The rungs.

    /** Goes up to the next rung. */
    private void climb(ServerLevel level) {
        this.endRun();
        switch (this.rung) {
            case NONE, SNAP -> this.startNewPath();
            case NEW_PATH -> this.startRun(level);
            case FREE_WAY -> this.snap(level);
        }
    }

    /** Rung 1. */
    private void startNewPath() {
        this.rung = StuckRung.NEW_PATH;
        this.heldAt = this.placeAhead(this.goal());
        this.asksPath = true;
        logEpisode(this.dinosaur, "is stuck and asks a new path");
    }

    /**
     * Returns the cell that the animal did not get into: the next place of its path, or the next
     * cell on the line to its goal. Its own cell would not do: each way out of it goes through a
     * neighbour of it, so each way would cost the same.
     */
    private BlockPos placeAhead(BlockPos goal) {
        BlockPos here = this.dinosaur.blockPosition();
        Path path = this.dinosaur.getNavigation().getPath();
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

    /**
     * Asks for the new path to where the animal wants to go now. A search that the budget refused
     * is asked again in the next tick, and the animal keeps its old path until then. An animal that
     * wants to go nowhere any more gets no path. The walk behaviour takes the new path over from
     * the navigation when the animal has a walk target. A follower that is steered has none, and
     * its path is a herd fallback path like the one that it asks for itself: it passes its mates,
     * and the guard ends it when it is held ({@link BodyGuard#holdPath}). Without that nobody owned
     * the path: a mate held the body on it, and it stood there for ever, before its leader.
     */
    private void askPath(ServerLevel level) {
        SearchControl search = SearchControl.of(this.dinosaur);
        if (search == null) {
            this.asksPath = false;
            return;
        }
        BlockPos goal = this.goal();
        if (goal == null || this.isBusy() || this.control.swims()) {
            this.dropAsk();
            return;
        }
        if (this.walkTarget() == null && this.steering.isRequested()) {
            // Its herd steers it, so this is a fallback path of the herd: the search asks its
            // gates.
            // Any other walk has the limits of its asker.
            this.guard.fallbackRequested(goal);
            LeaderJourney.limitOwnPath(this.dinosaur, goal);
        }
        Path path = search.searchAvoiding(goal, this.heldAt);
        if (search.lastResult() == SearchResult.REFUSED) {
            this.askedGoal = goal;
            return;
        }
        this.asksPath = false;
        this.askedGoal = null;
        if (path != null && !this.leadsThroughFence(level, path)) {
            WalkTarget walk = this.walkTarget();
            double speed = walk == null ? this.control.wantedModifier() : walk.getSpeedModifier();
            if (this.dinosaur.getNavigation().moveTo(path, speed) && walk == null) {
                this.guard.fallbackRequested(path.getTarget());
            }
        }
    }

    /**
     * The animal wants its new path no more. Only the request of the ladder leaves the line: the
     * open one can be that of another asker, such as the next leg of a leader.
     */
    private void dropAsk() {
        this.asksPath = false;
        SearchControl search = SearchControl.of(this.dinosaur);
        if (search != null && this.askedGoal != null) {
            search.withdrawRequestTo(this.askedGoal);
        }
        this.askedGoal = null;
    }

    /**
     * Whether a path would take the animal through an electric fence. The search refuses each place
     * at a wire but the one where the animal stands. So it lets a small animal that stands beside a
     * wire go out under it. A path of an animal that breaks out for hunger counts too: the ladder
     * starts no such walk.
     */
    private boolean leadsThroughFence(ServerLevel level, Path path) {
        SnapRung.Body body = SnapRung.Body.of(level, this.dinosaur);
        Vec3 from = this.dinosaur.position();
        // The first place is where the animal stands.
        for (int i = 1; i < path.getNodeCount(); i++) {
            Vec3 to = path.getEntityPosAtNode(this.dinosaur, i);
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

    /** Rung 2: a run of one step is no way out. */
    private void startRun(ServerLevel level) {
        this.rung = StuckRung.FREE_WAY;
        this.runTicks = 0;
        this.runLimit = level.getGameTime() + MAX_RUN_TICKS;
        this.runGoal = this.goal();
        BodyFit fit = BodyFit.of(this.dinosaur);
        SnapRung.Body body = SnapRung.Body.of(level, this.dinosaur);
        Run run =
                longestRun(
                        (from, x, z) -> this.nextFeet(level, fit, body, from, x, z),
                        this.dinosaur.position(),
                        this.dinosaur.getRandom());
        this.runEnd = run.steps() > 1 ? run.end() : null;
        logEpisode(this.dinosaur, "is still stuck; its longest free way has " + run.steps());
    }

    /**
     * Returns the height of the feet one step farther on, or NaN when a run ends before that place:
     * the body has no room or no ground there, it would touch a hazard there or on the way, or a
     * fence lies between.
     */
    private double nextFeet(
            ServerLevel level, BodyFit fit, SnapRung.Body body, Vec3 from, double x, double z) {
        double feet = fit.standY(level, this.dinosaur, x, from.y, z);
        if (Double.isNaN(feet) || LabHatchling.blocksMove(this.dinosaur, x, z)) {
            return Double.NaN;
        }
        AABB box = BodyFit.boxAt(this.dinosaur, x, z, feet, feet + this.dinosaur.getBbHeight());
        Vec3 to = new Vec3(x, feet, z);
        boolean isSafe =
                isStepSafe(level, box, from.y, this.dinosaur.blockFilter())
                        && !cutsHazard(level, body, from, to)
                        && !SnapRung.crossesFence(level, body, from, to, body.isFence());
        return isSafe ? feet : Double.NaN;
    }

    /**
     * Whether a body may take a step of its run into a box: it goes down at most {@link
     * #MAX_RUN_DROP}, and it touches no fire, cactus, honey, powder snow or other block that a path
     * never takes.
     *
     * @param box the box of the body after the step, with its bottom at the feet
     * @param feetY the height of the feet before the step
     */
    static boolean isStepSafe(BlockGetter level, AABB box, double feetY, BlockFilter filter) {
        return feetY - box.minY <= MAX_RUN_DROP && !BlockReads.touchesHazard(level, box, filter);
    }

    /**
     * Whether a step of a run takes a body through a column with a hazard in it that the body does
     * not touch before the step: on a slanted step it cuts the corner of a block that neither end
     * of the step touches.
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
                        && BlockReads.touchesHazard(level, column, body.filter())) {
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
     * Returns the longest run of the 8 directions, each tested once and to at most {@link
     * #MAX_RUN_STEPS} steps. Of equal runs it takes one by chance, so that an animal does not try
     * the same lane again and again.
     */
    static Run longestRun(Ground ground, Vec3 from, RandomSource random) {
        Run best = new Run(0, from);
        int equal = 0;
        for (int i = 0; i < DIRECTIONS.length; i += 2) {
            Run run = runAlong(ground, from, DIRECTIONS[i], DIRECTIONS[i + 1]);
            if (run.steps() > best.steps()) {
                best = run;
                equal = 1;
            } else if (run.steps() == best.steps() && random.nextInt(++equal) == 0) {
                best = run;
            }
        }
        return best;
    }

    private static Run runAlong(Ground ground, Vec3 from, double dirX, double dirZ) {
        Vec3 end = from;
        for (int step = 1; step <= MAX_RUN_STEPS; step++) {
            double x = from.x + dirX * step;
            double z = from.z + dirZ * step;
            double feetY = ground.feetAt(end, x, z);
            if (Double.isNaN(feetY)) {
                return new Run(step - 1, end);
            }
            end = new Vec3(x, feetY, z);
        }
        return new Run(MAX_RUN_STEPS, end);
    }

    /**
     * Whether rung 2 leads the walk of this tick. It wins over a path and over the herd, and it
     * takes neither the path nor the walk target away.
     */
    boolean leadsWalk() {
        return this.runEnd != null && !this.control.swims() && !this.isBusy();
    }

    /**
     * Step 3 of the tick, after all others: gives the end of the run as the place to walk to. The
     * way beside the run is not tested, so the animal turns on the spot as before a danger, and
     * then walks.
     */
    void leadToRunEnd() {
        Vec3 end = this.runEnd;
        this.control.walkOnPath(end.x, end.y, end.z, RUN_MODIFIER, Double.POSITIVE_INFINITY, true);
    }

    /**
     * Whether the run has come to its end, or something broke it. After a lead, a seat, a swim or a
     * rest its line begins in another place, which nothing has tested. A goal that is gone breaks
     * no run: the walk behaviour pauses between two walks.
     */
    private boolean isRunOver(ServerLevel level) {
        if (!this.isBeyond(this.runEnd, RUN_END_BLOCKS)
                || level.getGameTime() >= this.runLimit
                || this.isBusy()
                || this.control.swims()) {
            return true;
        }
        BlockPos goal = this.goal();
        return goal != null && !goal.closerThan(this.runGoal, NEW_GOAL_BLOCKS);
    }

    private void endRun() {
        this.runTicks = 0;
        if (this.runEnd != null) {
            this.runEnd = null;
            this.askPathFromHere();
        }
    }

    /** A path in use began in another place, so the animal asks the way to its goal again. */
    private void askPathFromHere() {
        this.asksPath = this.dinosaur.getNavigation().isInProgress();
    }

    /** Rung 3. With no spot the animal stays where it is. */
    private void snap(ServerLevel level) {
        this.rung = StuckRung.SNAP;
        this.waitEnd = level.getGameTime() + WAIT_TICKS;
        Vec3 spot =
                SnapRung.find(
                        level,
                        SnapRung.Body.of(level, this.dinosaur),
                        this.dinosaur.position(),
                        TravelKeys.stuckSnapReachBlocks());
        logEpisode(
                this.dinosaur, spot == null ? "finds no spot to be set on" : "is set on " + spot);
        if (spot != null) {
            this.control.setDown(spot);
            this.detector.restart(spot);
            this.askPathFromHere();
        }
    }

    /**
     * Writes one line about an animal that gets no further. In the log only while the debug visuals
     * of its herd are on; for an animal with no herd at the debug level.
     */
    static void logEpisode(Dinosaur animal, String event) {
        DinoGroup herd = GroupManager.groupOf(animal);
        if (herd == null) {
            Constants.LOG.debug("[stuck] {} {}", animal.getUUID(), event);
        } else if (herd.debugVisuals()) {
            Constants.LOG.info("[herd debug] member {} {}", animal.getUUID(), event);
        }
    }
}
