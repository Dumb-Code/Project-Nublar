package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.ai.SearchControl;
import net.dumbcode.projectnublar.entity.dinosaur.ai.SearchResult;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.level.pathfinder.Path;
import net.tslat.smartbrainlib.util.BrainUtil;
import org.jetbrains.annotations.Nullable;

/**
 * How herd code asks a path itself and hands it to the walk behaviour (F2.2). In game an animal
 * whose search has to wait, because too many want a path now, goes on with what it does until it
 * holds its path.
 *
 * <p>The asker calls {@link #ask} once per tick, with the same goal, until the answer is not {@link
 * State#PENDING} any more. With {@link State#TAKEN} the navigation has the path, and the walk
 * target is written in the same tick; the walk behaviour then takes the path in use and runs no
 * second search.
 *
 * <p>One per asker. It holds the navigation of the animal while an ask is pending, so it lies with
 * the animal and never in a herd, which must not reach its level. The server thread only.
 */
final class PathAsk {
    /** How an ask stands. */
    enum State {
        /** Nothing is asked. */
        IDLE,
        /**
         * The search was refused, or the animal is in the air and can plan no path. Nothing has
         * changed; ask again in the next tick.
         */
        PENDING,
        /** The animal walks on the path, and its walk target is written. */
        TAKEN,
        /** There is no such path. Nothing has changed. */
        FAILED
    }

    private State state = State.IDLE;
    private long askTick = DinoGroup.UNSET;

    /** Whose request waits in a line; null while no ask is pending. */
    private @Nullable SearchControl waiting;

    /** The walk target of the last path that was taken, until its walk is over. */
    private @Nullable WalkTarget walk;

    /**
     * Asks for a path to a goal, at most once per tick: a second call in one tick only gives the
     * answer of the first.
     *
     * @param animal the animal that walks
     * @param goal the goal
     * @param speed the speed modifier of the walk
     * @param closeEnough how near the goal the walk ends, in blocks along the axes
     * @param mustReach whether a path that ends before the goal is no answer
     * @return {@link State#FAILED} also when the animal is close enough to the goal already: the
     *     walk behaviour would never start such a walk
     */
    State ask(Dinosaur animal, BlockPos goal, float speed, int closeEnough, boolean mustReach) {
        long now = animal.level().getGameTime();
        if (this.askTick == now) {
            return this.state;
        }
        this.askTick = now;
        if (goal.distManhattan(animal.blockPosition()) <= closeEnough) {
            this.cancel();
            this.state = State.FAILED;
            return this.state;
        }

        SearchControl control = SearchControl.of(animal);
        if (!animal.onGround() && !animal.isInLiquid() && !animal.isPassenger()) {
            this.settle(State.PENDING, control);
            return this.state;
        }
        PathNavigation navigation = animal.getNavigation();
        Path found = navigation.createPath(goal, 0);
        State next = next(endOf(control, found), found != null && found.canReach(), mustReach);
        if (next == State.TAKEN && !(isPathTo(found, goal) && navigation.moveTo(found, speed))) {
            next = State.FAILED;
        }
        this.settle(next, control, goal);
        if (next == State.TAKEN) {
            this.walk = new WalkTarget(goal, speed, closeEnough);
            BrainUtil.setMemory(animal, MemoryModuleType.WALK_TARGET, this.walk);
        }
        return next;
    }

    /** How the search ended. A navigation that is not the mod's refuses none. */
    private static SearchResult endOf(@Nullable SearchControl control, @Nullable Path found) {
        if (control != null) {
            return control.lastResult();
        }
        return found == null ? SearchResult.FAILED : SearchResult.PATH;
    }

    /**
     * Whether a path leads to the goal. Vanilla's navigation gives the path in use back for the
     * goal of its last search, also when the animal does not walk to that goal. Vanilla moves a
     * goal up or down to the ground, never to the side.
     */
    private static boolean isPathTo(@Nullable Path path, BlockPos goal) {
        return path != null
                && !path.isDone()
                && path.getTarget().getX() == goal.getX()
                && path.getTarget().getZ() == goal.getZ();
    }

    /**
     * Returns how an ask stands after its search.
     *
     * @param end how the search ended
     * @param reaches whether the path comes to the goal
     * @param mustReach whether it has to
     */
    static State next(SearchResult end, boolean reaches, boolean mustReach) {
        return switch (end) {
            case REFUSED -> State.PENDING;
            case FAILED -> State.FAILED;
            case PATH -> reaches || !mustReach ? State.TAKEN : State.FAILED;
        };
    }

    /**
     * Notes how the ask stands after its search. A pending ask that fails now leaves its line: when
     * the land of the goal is not loaded any more no search runs, and nothing else takes it out.
     */
    void settle(State next, @Nullable SearchControl control, BlockPos goal) {
        if (next == State.FAILED && this.waiting != null) {
            this.waiting.withdrawRequestTo(goal);
        }
        this.settle(next, control);
    }

    /** Notes how the ask stands, and whose request waits while it is pending. */
    void settle(State next, @Nullable SearchControl control) {
        this.state = next;
        this.waiting = next == State.PENDING ? control : null;
    }

    /** Returns how the last ask stands. */
    State state() {
        return this.state;
    }

    /**
     * Gives up what was asked. A pending request leaves its line, so it holds no place there and
     * delays no other animal. A walk that has begun goes on.
     */
    void cancel() {
        if (this.waiting != null) {
            this.waiting.withdrawRequest();
        }
        this.settle(State.IDLE, null);
    }

    /** Ends the walk on the last path, if the animal is still on it. A walk to a need goes on. */
    void dropWalk(Dinosaur animal) {
        if (this.walk != null
                && BrainUtil.getMemory(animal, MemoryModuleType.WALK_TARGET) == this.walk) {
            animal.getNavigation().stop();
            BrainUtil.clearMemory(animal, MemoryModuleType.WALK_TARGET);
        }
        this.walk = null;
    }

    /**
     * Takes the walk target of the last path away when that walk ended before the walk behaviour
     * began it. The behaviour pauses for up to 39 ticks after a walk that got stuck, and the animal
     * walks on its new path meanwhile. At the goal the behaviour does not start any more, and
     * nothing else would end the walk: the animal would stand there for ever. Call it in each tick
     * in which the asker would go on after the walk.
     *
     * @return whether it took a walk target away
     */
    boolean dropEndedWalk(Dinosaur animal) {
        if (this.walk == null) {
            return false;
        }
        if (BrainUtil.getMemory(animal, MemoryModuleType.WALK_TARGET) != this.walk) {
            // The walk behaviour has ended it, or another walk took its place.
            this.walk = null;
            return false;
        }
        if (animal.getNavigation().isInProgress()
                || BrainUtil.hasMemory(animal, MemoryModuleType.PATH)) {
            return false;
        }
        this.walk = null;
        BrainUtil.clearMemory(animal, MemoryModuleType.WALK_TARGET);
        return true;
    }
}
