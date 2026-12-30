package net.dumbcode.projectnublar.entity.dinosaur.ai.util;

import java.util.Collection;
import java.util.Collections;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.dumbcode.projectnublar.entity.dinosaur.BodyRoom;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.ProbeGrid;
import net.dumbcode.projectnublar.entity.dinosaur.TravelKeys;
import net.dumbcode.projectnublar.entity.dinosaur.ai.SearchResult;
import net.dumbcode.projectnublar.world.FenceReports;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;
import net.tslat.smartbrainlib.util.BrainUtil;
import org.jetbrains.annotations.Nullable;

/**
 * A new path to the same goal, for an animal whose way changed (F2.2). In game an animal that walks
 * round a fence comes through the gap when a wire is cut before it, and a herd goes round a gate
 * that closes on its way before it gets there.
 *
 * <ul>
 *   <li><b>The mark</b> ({@link #noteChange}): a block that changed beside the rest of the way
 *       ({@link RouteCorridor}, {@code ai.path.invalidate_range_blocks}) marks the path. The game
 *       tells of a block whose shape changed; {@link FenceReports} tells of wires and power. A mark
 *       costs no search.
 *   <li><b>The ask</b> ({@link #tick}): at its next tick on the ground the animal asks one new path
 *       to the same goal, through all gates of its searches. It walks on along the old path until
 *       it gets the new one. A search that is refused is asked again in the next tick. While
 *       reports of a fence are on their way the ask waits one tick, so one change gives one search.
 *   <li><b>The waits</b> ({@link #mayAsk}): after a new plan the next one waits {@value
 *       #PLAN_GAP_TICKS} ticks, as in vanilla. After one that found no way to the goal the animal
 *       keeps its old path, and the next one to that goal waits {@value #FAILED_TICKS} ticks. A
 *       mark stays until its ask. On a path in doubt ({@link #isInDoubt}) the animal walks on until
 *       a block lies right before it.
 *   <li><b>A way round other animals</b> ({@link #askRound}) goes through the same ask. A path that
 *       leads through them all the same, as through the only gap, is no better than the old one,
 *       and the animal keeps that ({@link PathSearch#isBetterRound}).
 *   <li><b>A path that is given up</b> ({@link #giveUp}): a jump on it failed, or it leads into a
 *       danger right before the body. The animal asks at once and past the waits, and it takes what
 *       the search gives, also a path that ends before the goal. While that search is refused it
 *       stands and asks again in each tick: on the old path it would try the same jump again, or
 *       run into the lava. The navigation still has the old path then, because the library ends a
 *       walk with no path, and the animal would lose its goal.
 * </ul>
 *
 * <p>One per navigation. The server thread only.
 */
final class PathReplan {
    /** Vanilla plans a path again only so long after the last time. In ticks. */
    static final int PLAN_GAP_TICKS = 20;

    /** So long after a new plan that found no way there is no other one to the same goal. */
    static final int FAILED_TICKS = 40;

    /** A time so long ago that no wait counts from it. */
    static final long NEVER = Long.MIN_VALUE / 2;

    /**
     * The animals of each level that go along a path. Both hold weakly: an animal knows its level,
     * so it would keep a closed level alive. One that arrived leaves at the next report.
     */
    private static final Map<ServerLevel, Set<PathReplan>> WALKERS = new WeakHashMap<>();

    static {
        FenceReports.listen(PathReplan::tellWalkers);
    }

    private final FenceAwareNavigation navigation;
    private final PathSearch search;
    private final Mob mob;
    private final Level level;

    /** Whether the animal is one of {@link #WALKERS}. */
    private boolean isWalker;

    /** The corridor of a path, made at the first change; null before. */
    private @Nullable RouteCorridor corridor;

    /** The path of the corridor. */
    private @Nullable Path corridorPath;

    /**
     * So many rows over the range of the corridor a block still hangs in the head room of the
     * animal. In game a Brachiosaurus plans again when a roof 12 blocks up comes over its way.
     */
    private int headRows;

    /** The path that was given up and that is not walked any more, or null for none. */
    private @Nullable Path givenUp;

    /** Whether the ask of the last tick waited for the reports of a fence. It waits only once. */
    private boolean isHeldBack;

    /** The goal of the refused search that is asked again, or null for none. */
    private @Nullable BlockPos openGoal;

    private long lastPlanTime = NEVER;

    /** The goal of the last new plan that found no way, or null before the first. */
    private @Nullable BlockPos failedGoal;

    private long failedTime = NEVER;

    /** The path that stayed in use then, or null for none. */
    private @Nullable Path keptPath;

    /** The path that leads into other animals, and that wants a way round them; null for none. */
    private @Nullable Path pathIntoOthers;

    /**
     * Makes the new plans of a navigation.
     *
     * @param navigation the navigation, which keeps the path in use
     * @param search its searches
     * @param mob the animal
     * @param level its level
     */
    PathReplan(FenceAwareNavigation navigation, PathSearch search, Mob mob, Level level) {
        this.navigation = navigation;
        this.search = search;
        this.mob = mob;
        this.level = level;
    }

    // The mark.

    /** Gives the places of a tick to each animal of the level that goes along a path. */
    private static void tellWalkers(ServerLevel level, Collection<BlockPos> places) {
        Set<PathReplan> walkers = WALKERS.get(level);
        if (walkers == null || TravelKeys.pathInvalidateRangeBlocks() <= 0) {
            return;
        }
        BoundingBox around = BoundingBox.encapsulatingPositions(places).orElseThrow();
        walkers.removeIf(walker -> !walker.hears(places, around));
    }

    /**
     * Notes the places.
     *
     * @param around a box round all of them: an animal whose way leads elsewhere needs one test
     * @return false when the animal goes along no path any more
     */
    private boolean hears(Collection<BlockPos> places, BoundingBox around) {
        this.isWalker = !this.mob.isRemoved() && !this.navigation.isDone();
        if (!this.isWalker) {
            return false;
        }
        places.forEach(this.navigation.orderProgress()::noteChange);
        Path path = this.navigation.getPath();
        RouteCorridor route = this.corridorOf(path);
        Vec3 feet = this.navigation.getTempMobPos();
        if (!route.isMarked() && route.mayPass(around, feet)) {
            for (BlockPos place : places) {
                route.noteChange(place, feet, path.getNextNodeIndex());
            }
        }
        return true;
    }

    /** Notes the path on which the animal sets off, or null when there is none to go. */
    void noteWalk(@Nullable Path path) {
        if (path != this.givenUp) {
            this.givenUp = null;
        }
        if (path != null && !this.isWalker && this.level instanceof ServerLevel server) {
            WALKERS.computeIfAbsent(server, key -> Collections.newSetFromMap(new WeakHashMap<>()))
                    .add(this);
            this.isWalker = true;
        }
    }

    /**
     * Opens the ways of the order that a changed block can have opened, and marks the path in use
     * when the block lies beside the rest of its way.
     */
    void noteChange(BlockPos changed) {
        this.navigation.orderProgress().noteChange(changed);
        if (this.navigation.isDone() || TravelKeys.pathInvalidateRangeBlocks() <= 0) {
            return;
        }
        Path path = this.navigation.getPath();
        RouteCorridor route = this.corridorOf(path);
        Vec3 feet = this.navigation.getTempMobPos();
        if (!route.isMarked()) {
            route.noteChange(changed, feet, path.getNextNodeIndex());
        }
        if (this.headRows > 0) {
            route.noteChange(changed.below(this.headRows), feet, path.getNextNodeIndex());
        }
    }

    /** Marks the path in use: the animal wants a new one for a reason of its own. */
    void mark() {
        if (!this.navigation.isDone()) {
            this.corridorOf(this.navigation.getPath()).mark();
        }
    }

    /** Asks for a path round the animals that are in the way ({@link PathSearch#goRound}). */
    void askRound() {
        this.pathIntoOthers = this.navigation.isDone() ? null : this.navigation.getPath();
    }

    /** Returns whether the path in use leads into others and the search round them has not run. */
    boolean leadsIntoOthers() {
        return this.pathIntoOthers != null
                && this.pathIntoOthers == this.navigation.getPath()
                && !this.navigation.isDone();
    }

    private RouteCorridor corridorOf(Path path) {
        RouteCorridor known = this.corridor;
        if (known != null && path == this.corridorPath) {
            return known;
        }
        double[] places = new double[3 * path.getNodeCount()];
        for (int i = 0; i < path.getNodeCount(); i++) {
            Vec3 place = ProbeGrid.placeOnPath(path, i, this.mob);
            places[3 * i] = place.x;
            places[3 * i + 1] = place.y;
            places[3 * i + 2] = place.z;
        }
        double range = TravelKeys.pathInvalidateRangeBlocks();
        RouteCorridor made = new RouteCorridor(places, range);
        this.headRows =
                this.mob instanceof Dinosaur animal
                        ? Mth.ceil(Math.max(0, headRoom(animal) - range))
                        : 0;
        this.corridor = made;
        this.corridorPath = path;
        return made;
    }

    private static double headRoom(Dinosaur animal) {
        return BodyRoom.headRoom(animal, animal.getX(), animal.getY(), animal.getZ());
    }

    private boolean isMarked() {
        return !this.navigation.isDone()
                && this.corridor != null
                && this.navigation.getPath() == this.corridorPath
                && this.corridor.isMarked();
    }

    // The ask.

    /**
     * Asks for the new path that the animal wants, if it wants one. Call it in each tick of the
     * navigation in which the body is not in a jump or a climb.
     */
    void tick() {
        boolean isMarked = this.isMarked();
        if (!this.isWaiting() && !isMarked && !this.leadsIntoOthers()) {
            this.closeOpenAsk();
            return;
        }
        this.isHeldBack = isMarked && !this.isHeldBack && this.hearsMoreInThisTick();
        if (!this.isHeldBack) {
            this.ask();
        }
    }

    /**
     * Whether a fence of the level changed and the animals hear of it at the end of this tick. A
     * cut wire can take its block with it: the game tells of the block at once, and a path of now
     * would be marked again when the report of the wire comes.
     */
    private boolean hearsMoreInThisTick() {
        return this.level instanceof ServerLevel server && FenceReports.areWaiting(server);
    }

    /**
     * Marks the path in use and asks for the new one now.
     *
     * @return whether the animal goes along a new path
     */
    boolean request() {
        this.mark();
        return this.isMarked() && this.ask();
    }

    /**
     * Gives up the path in use, because the animal must not go on along it, and asks for a new one
     * now. When the search is refused the navigation has no path for the rest of this tick ({@link
     * #keepGivenUp}).
     */
    void giveUp() {
        this.givenUp = this.navigation.getPath();
        if (!this.ask() && this.isWaiting()) {
            this.navigation.takePath(null);
        }
    }

    /** Gives a path that was given up in this tick back to the navigation. It is not walked. */
    void keepGivenUp() {
        if (this.givenUp != null && this.navigation.getPath() == null) {
            this.navigation.takePath(this.givenUp);
        }
    }

    /** Whether the animal stands and waits for a new path, because it gave its old one up. */
    boolean isWaiting() {
        return this.givenUp != null && this.givenUp == this.navigation.getPath();
    }

    /**
     * Whether what changed can close the path in use: it is marked and has no answer yet, or the
     * last new plan found no way round. The animal then looks at the blocks before it.
     */
    boolean isInDoubt() {
        return this.isMarked()
                || (this.keptPath != null && this.keptPath == this.navigation.getPath());
    }

    /** Forgets all: the walk ended. */
    void stop() {
        this.givenUp = null;
        this.keptPath = null;
        this.pathIntoOthers = null;
        this.forgetCorridor();
        this.closeOpenAsk();
    }

    private void forgetCorridor() {
        this.corridor = null;
        this.corridorPath = null;
    }

    /** The animal wants no new path any more, so it holds back nobody in a line. */
    private void closeOpenAsk() {
        if (this.openGoal != null) {
            this.search.withdrawRequestTo(this.openGoal);
            this.openGoal = null;
        }
    }

    /**
     * Runs the new plan if it may run now. The navigation has a path in use.
     *
     * @return whether the animal goes along a new path
     */
    private boolean ask() {
        long now = this.level.getGameTime();
        BlockPos goal = this.navigation.getPath().getTarget();
        boolean takesAny = this.isWaiting();
        // A request for another goal that stands in the line would lose its place there.
        if (this.navigation.isInAir()
                || !this.navigation.canPlanNow()
                || this.search.isWaitingForOtherThan(goal)
                || !(takesAny || this.mayAskFor(goal, now))) {
            return false;
        }
        Path found = this.navigation.planAgain();
        if (this.search.lastResult() == SearchResult.REFUSED) {
            this.openGoal = goal;
            return false;
        }
        this.openGoal = null;
        this.lastPlanTime = now;
        this.pathIntoOthers = null;
        boolean isMarked = this.isMarked();
        boolean isBetter =
                this.leadsToGoal(found)
                        && (isMarked
                                || this.search.isBetterRound(found, this.navigation.getPath()));
        if (!takesAny && !isBetter) {
            this.failedGoal = goal;
            this.failedTime = now;
            if (isMarked) {
                this.keptPath = this.navigation.getPath();
                // The path stays, and so does its corridor.
                this.corridor.clearMark();
            }
            return false;
        }
        this.givenUp = null;
        this.forgetCorridor();
        this.navigation.takePath(found);
        return found != null;
    }

    private boolean mayAskFor(BlockPos goal, long now) {
        long lastFailure = goal.equals(this.failedGoal) ? this.failedTime : NEVER;
        return mayAsk(now, this.lastPlanTime, lastFailure);
    }

    /**
     * Whether a marked path may be planned again now.
     *
     * @param now the game time
     * @param lastPlan the game time of the last new plan of the animal, or {@link #NEVER}
     * @param lastFailure the game time of the last one to this goal that found no way, or {@link
     *     #NEVER}
     */
    static boolean mayAsk(long now, long lastPlan, long lastFailure) {
        return now - lastPlan > PLAN_GAP_TICKS && now - lastFailure >= FAILED_TICKS;
    }

    /** Whether a path comes so near its goal that the walk of the animal would end there. */
    private boolean leadsToGoal(@Nullable Path path) {
        if (path == null || path.canReach()) {
            return path != null;
        }
        WalkTarget walk = BrainUtil.getMemory(this.mob, MemoryModuleType.WALK_TARGET);
        Node end = path.getEndNode();
        return walk != null
                && end != null
                && end.distanceManhattan(walk.getTarget().currentBlockPosition())
                        <= walk.getCloseEnoughDist();
    }
}
