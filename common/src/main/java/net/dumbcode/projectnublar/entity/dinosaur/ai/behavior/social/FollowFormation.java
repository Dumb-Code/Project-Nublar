package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.ai.SearchControl;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.profiling.Profiler;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.behavior.declarative.MemoryCondition;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.tslat.smartbrainlib.api.core.behaviour.base.ExtendedBehaviour;
import net.tslat.smartbrainlib.library.object.MemoryTest;
import net.tslat.smartbrainlib.util.BrainUtil;
import org.jetbrains.annotations.Nullable;

import java.util.Set;
import java.util.UUID;

/**
 * How a follower moves (spec: redesign). It only picks one of three ways by the state of the herd, and each way
 * hands a target to {@link HerdMoveControl}, which steers round blocks and members:
 * <ul>
 *   <li><b>Graze</b> ({@link GrazeFollow}): hold a reserved spot inside the herd area.</li>
 *   <li><b>Travel</b> ({@link TravelFollow}): walk to the own slot behind the leader. Also after the journey, for a
 *       member that came too late to its slot.</li>
 *   <li><b>Rest</b> ({@link RestFollow}): while the leader rests on a roaming journey in its sleep window or longer
 *       than {@link JourneyPolicy#SHORT_REST_PAUSE_TICKS}, lie down on a spot round it.</li>
 * </ul>
 * The three share no state. A follower that does not get on asks for a path to a fixed point ({@link Headway}) and
 * goes on steering until it holds it; the walk target of that path then ends this behaviour until the path is done.
 * <p>
 * Followers only: the leader moves by its own path. Each brain gets its own instance (task lists are built per
 * entity), so the fields below are per animal.
 */
public class FollowFormation<E extends Dinosaur> extends ExtendedBehaviour<E> {

    /** No walk target may be there, but one that nobody ends is taken away first ({@link PathAsk#dropEndedWalk}). */
    private static final MemoryTest MEMORY_REQUIREMENTS = MemoryTest.builder(1)
            .usesMemory(MemoryModuleType.WALK_TARGET);

    /** After the behaviour stops (a walk target was set, or the member stopped being idle) it starts again after this many ticks. */
    static final int RESTART_COOLDOWN_TICKS = 10;
    /**
     * No fallback this close to the target: beyond the path's close-enough ({@link #FALLBACK_CLOSE_ENOUGH},
     * Manhattan between block positions), so a granted path is never "already reached" when it starts.
     */
    static final double FALLBACK_MIN_DISTANCE = 4.0D;
    static final int FALLBACK_CLOSE_ENOUGH = 2;
    /** Lead decision 14: every heading masked by blocks for this many ticks is stuck at once, without the 40-tick window. */
    static final int BLOCKED_FALLBACK_TICKS = 10;

    /** One way in which a follower moves. It keeps what it knows for itself. */
    interface Follower {

        /** The herd changes to this way now, or begins it anew (another journey). */
        void enter(Dinosaur animal, DinoGroup group, long now);

        /** One tick of a follower that is free to move. */
        void tick(ServerLevel level, Dinosaur animal, DinoGroup group, Dinosaur leader, HerdMoveControl control, long now);

        /** How the animal gets on in this way. */
        Headway headway();
    }

    private final TravelFollow travel = new TravelFollow();
    private final GrazeFollow graze = new GrazeFollow();
    private final RestFollow rest = new RestFollow();
    private @Nullable Follower current;
    /** {@link DinoGroup#journeys()} when this instance last noticed a change, so a whole journey missed while not running still counts as one. */
    private int lastJourneys = -1;
    /** The herd of that number: each herd counts its own journeys, so after a merge the number can be the same. */
    private @Nullable UUID lastHerd;

    public FollowFormation() {
        noTimeout();
        cooldownFor(entity -> RESTART_COOLDOWN_TICKS);
    }

    @Override
    public Set<MemoryCondition<?, ?>> getMemoryRequirements() {
        return MEMORY_REQUIREMENTS;
    }

    @Override
    protected boolean checkExtraStartConditions(ServerLevel level, E entity) {
        DinoGroup group = GroupManager.groupOf(entity);
        if (this.current != null && group != null && !group.id().equals(this.lastHerd)) {
            // Its path leads to the trail or the area of the herd that it was in.
            this.current.headway().dropWalk(entity);
        }
        if (BrainUtil.hasMemory(entity, MemoryModuleType.WALK_TARGET)
                && (this.current == null || !this.current.headway().dropEndedWalk(entity))) {
            return false;
        }
        return canFollow(entity);
    }

    @Override
    protected boolean shouldKeepRunning(E entity) {
        return canFollow(entity) && !BrainUtil.hasMemory(entity, MemoryModuleType.WALK_TARGET);
    }

    @Override
    protected void start(E entity) {
        SearchControl search = SearchControl.of(entity);
        if (search != null) {
            // The walk of the last path is over, and its limits with it.
            search.clearJourneyLimits();
        }
        if (this.current != null) {
            this.current.headway().restart(entity.level().getGameTime());
        }
    }

    @Override
    protected void stop(E entity) {
        if (this.current != null) {
            this.current.headway().giveUpAsk();
        }
        HerdMoveControl control = control(entity);
        if (control != null) {
            control.stopSteering();
            control.setSwimAllowed(false);
            control.setInFile(false);
        }
    }

    @Override
    protected void tick(E entity) {
        ServerLevel level = (ServerLevel) entity.level();
        long start = System.nanoTime();
        Profiler.get().push("herdFollow");
        follow(level, entity);
        Profiler.get().pop();
        HerdTimings.record(level.getGameTime(), System.nanoTime() - start);
    }

    /**
     * A follower of a group, idle and not sitting down, that does not stay with a held young. {@code isIdle} ignores
     * the ~69-tick sit phase of {@code Rest} (it has many other callers), so the sit-down is checked here: a follower
     * that sits down stands still and is not steered (playtest 4 fix P12b, lead decision).
     */
    static boolean canFollow(Dinosaur dinosaur) {
        DinoGroup group = GroupManager.groupOf(dinosaur);
        return group != null && !group.isLeader(dinosaur.getUUID()) && dinosaur.isIdle() && !dinosaur.isSitting()
                && !group.journey().guardsYoung(dinosaur.getUUID()) && HerdSpacing.applies(dinosaur);
    }

    static @Nullable HerdMoveControl control(Dinosaur dinosaur) {
        return dinosaur.getMoveControl() instanceof HerdMoveControl control ? control : null;
    }

    private void follow(ServerLevel level, E entity) {
        DinoGroup group = GroupManager.groupOf(entity);
        HerdMoveControl control = control(entity);
        if (group == null || control == null) {
            return;
        }
        Dinosaur leader = GroupManager.leaderOf(group, level);
        if (leader == null || leader == entity) {
            control.stopSteering();
            return;
        }
        long now = level.getGameTime();
        Follower wanted = wayOf(entity, group);
        if (wanted != this.current || group.journeys() != this.lastJourneys || !group.id().equals(this.lastHerd)) {
            // Also when the way is the same again: a whole journey went by while this member was not running (a long
            // need action), so it enters GRAZE with the stagger like the others did. Or it is in another herd now, and
            // what it asked for leads to the trail or the area of the old one.
            if (this.current != null) {
                this.current.headway().giveUpAsk();
            }
            this.current = wanted;
            this.lastJourneys = group.journeys();
            this.lastHerd = group.id();
            control.setSwimAllowed(false);
            control.setInFile(false);
            wanted.headway().restart(now);
            wanted.enter(entity, group, now);
        }
        wanted.tick(level, entity, group, leader, control, now);
    }

    private Follower wayOf(E entity, DinoGroup group) {
        if (RoomRecords.isCutOff(entity)) {
            return this.graze;
        }
        if (group.state() == HerdState.TRAVEL) {
            return group.herdSpread() ? this.rest : this.travel;
        }
        return group.journey().isLate(entity.getUUID()) ? this.travel : this.graze;
    }

    static double horizontalDistance(Dinosaur entity, double x, double z) {
        return Math.hypot(x - entity.getX(), z - entity.getZ());
    }

    /**
     * How one follower gets on to its target, and the path that it asks for when it does not (spec "Stuck and
     * re-path", F2.2). Stuck means less than 0.5 blocks of progress in 40 ticks (longer for a slow animal, {@link
     * ProgressMonitor#windowTicks}) while not waiting, or every heading masked by blocks for {@link
     * #BLOCKED_FALLBACK_TICKS} (lead decision 14). Waiting means held back on purpose or yielding to members, and a
     * yield counts as blocked after {@link ContextSteering#MAX_WAIT_TICKS} ({@link HerdMoveControl#isWaiting}), so a
     * stop behind members always ends here.
     * <p>
     * A path that is asked and refused changes nothing: the follower steers on, and asks for the same goal again in
     * the next tick. It gives the ask up when it gets on by itself.
     */
    static final class Headway {

        private final ProgressMonitor progress = new ProgressMonitor();
        private final PathAsk path;
        /** The goal of the pending ask; null while none is pending. */
        private @Nullable BlockPos goal;
        /** The progress of the animal when it began to ask. */
        private double askedAt;
        /** After an ask that found no path, no other one before this tick: the animal must fail once more first. */
        private long nextAskTick = DinoGroup.UNSET;

        Headway() {
            this(new PathAsk());
        }

        /** Makes one that asks with this ask, for unit tests. */
        Headway(PathAsk path) {
            this.path = path;
        }

        /** The target changed: what was measured against the old one must not count, and nothing is asked for it. */
        void restart(long now) {
            giveUpAsk();
            this.nextAskTick = DinoGroup.UNSET;
            this.progress.reset(Double.NaN, now);
        }

        /** The animal stands or eases in on purpose: that is no lack of progress, and it needs no path. */
        void rest(HerdMoveControl control, double measure, long now) {
            giveUpAsk();
            this.progress.reset(measure, now);
            control.markProgress(now);
        }

        void giveUpAsk() {
            this.goal = null;
            this.path.cancel();
        }

        boolean dropEndedWalk(Dinosaur animal) {
            return this.path.dropEndedWalk(animal);
        }

        void dropWalk(Dinosaur animal) {
            this.path.dropWalk(animal);
        }

        /** Whether an ask is pending. */
        boolean isAsking() {
            return this.goal != null;
        }

        /** The goal of the pending ask: ask for the same one again, or its turn in the line is lost. */
        @Nullable BlockPos pendingGoal() {
            return this.goal;
        }

        /**
         * The stuck rule alone: this tick's progress measured, no path asked for.
         *
         * @param measure a number that grows as the member gets on, in blocks
         */
        boolean isStuck(Dinosaur animal, HerdMoveControl control, double measure, long now) {
            return isStuck(animal, control, measure, control.isWaiting(), now);
        }

        private boolean isStuck(Dinosaur animal, HerdMoveControl control, double measure, boolean isWaiting, long now) {
            if (control.isTurning()) {
                this.progress.holdForTurn();
            }
            boolean isStuck = this.progress.update(measure, isWaiting, now, stuckWindow(animal))
                    || control.blockedTicks() >= BLOCKED_FALLBACK_TICKS;
            control.markProgress(this.progress.lastProgressTick());
            return isStuck;
        }

        /** {@link #isStuck}, and whether the member asks for a path in this tick, because it is stuck or asks already. */
        boolean wantsPath(Dinosaur animal, HerdMoveControl control, double measure, long now) {
            return wantsPath(animal, control, measure, control.isWaiting(), now);
        }

        /**
         * {@link #wantsPath(Dinosaur, HerdMoveControl, double, long)} for a caller that knows better than the move
         * control whether the member waits on purpose.
         */
        boolean wantsPath(Dinosaur animal, HerdMoveControl control, double measure, boolean isWaiting, long now) {
            boolean isStuck = isStuck(animal, control, measure, isWaiting, now);
            if (!isAsking()) {
                this.askedAt = measure;
                return isStuck && mayAsk(now);
            }
            if (measure - this.askedAt >= ProgressMonitor.MIN_PROGRESS) {
                giveUpAsk();
                return false;
            }
            return true;
        }

        /** There is no place for a goal now: it looks again after the time that a failed ask costs. */
        void findsNoGoal(Dinosaur animal, long now) {
            this.nextAskTick = now + stuckWindow(animal);
        }

        /** Whether the last ask that found no path is long enough ago. */
        boolean mayAsk(long now) {
            return now >= this.nextAskTick;
        }

        /**
         * Asks for a path to a fixed point: a trail point in travel, the spot in graze; never a moving slot. When the
         * path is there, the steering stops and the walk takes over. Call it once per tick, after the steering of the
         * tick is set.
         *
         * @param wanted the goal; while an ask is pending the same one ({@link #pendingGoal})
         * @return how the ask stands; {@link PathAsk.State#PENDING}: steer on and ask again
         */
        PathAsk.State ask(Dinosaur animal, HerdMoveControl control, BlockPos wanted, double speed, long now) {
            this.goal = wanted;
            // Right before each ask: the move control forgets the goal in each tick with no path and no walk target.
            // The path to this goal is a herd fallback path: the guard's hold may end it, and the herd counts it.
            control.fallbackRequested(wanted);
            PathAsk.State state = this.path.ask(animal, wanted, (float) speed, FALLBACK_CLOSE_ENOUGH, false);
            if (state == PathAsk.State.PENDING) {
                return state;
            }
            this.goal = null;
            if (state == PathAsk.State.TAKEN) {
                control.stopSteering();
                this.progress.reset(Double.NaN, now);
            } else {
                this.nextAskTick = now + stuckWindow(animal);
            }
            return state;
        }

        /** The stuck window for the animal's own pace. */
        private static int stuckWindow(Dinosaur animal) {
            return ProgressMonitor.windowTicks(animal.getAttributeValue(Attributes.MOVEMENT_SPEED));
        }
    }
}
