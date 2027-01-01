package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.action;

import net.dumbcode.projectnublar.entity.dinosaur.ActReach;
import net.dumbcode.projectnublar.entity.dinosaur.DinoMoveControl;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.ai.SearchControl;
import net.dumbcode.projectnublar.registry.MemoryModuleTypeInit;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.behavior.EntityTracker;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;
import net.tslat.smartbrainlib.api.core.behaviour.custom.move.MoveToWalkTarget;
import net.tslat.smartbrainlib.util.BrainUtil;
import org.jetbrains.annotations.Nullable;

/**
 * The walk of a dinosaur to its walk target. It is the library's walk with five more rules.
 *
 * <ul>
 *   <li>A hunter that comes near the end of its path plans the next one as soon as its prey has
 *       moved a block.
 *   <li>The walk is an order ({@link DinoMoveControl#beginOrder}), and it goes on until the order
 *       ends: also through a path that ends short, and through the tries of the stuck steps. Only
 *       their "no way" sets the time since which the animal finds no way, not a path that ends
 *       short.
 *   <li>A search that is refused, because too many animals want a path now, is no failure: the
 *       animal keeps its walk target and the path that it has, and it asks again in the next tick
 *       ({@link #attemptNewPath}).
 *   <li>A walk to food, to water, to prey or to an adult arrives where the animal can do what it
 *       came for ({@link #isThere}).
 *   <li>It ends its own walk only. A walk that took the place of that one stays when this one
 *       stops, and the walker begins it at its next start ({@link #leaveTo}).
 * </ul>
 *
 * <p>The library plans a new path only when the target is more than 2 blocks from the place of the
 * last plan, and it has no setting for that. A hunter that is only a little faster than its prey
 * and has a short reach got to the end of its path first. There it stopped, and it lost much of
 * what it had gained.
 *
 * <p>Cost: at most one more path search per block that the prey moves, for a hunter in the last 2
 * blocks of a path that reaches its prey. An animal with no attack target costs nothing more.
 */
public final class ChaseWalk extends MoveToWalkTarget<Dinosaur> {
    /** How near the end of its path a hunter plans the next one, in blocks. */
    private static final double NEAR_END_BLOCKS = 2;

    /** The library plans a new path to a goal that is farther than this from its last one. */
    private static final double NEW_GOAL_BLOCKS = 2;

    /** How far away the library looks for another place when there is no path at all. */
    private static final int DETOUR_BLOCKS = 10;

    private static final int DETOUR_HEIGHT = 7;

    /**
     * The other place whose search was refused, or null for none. The next try takes the same one,
     * because a new place would lose the turn of the old one.
     */
    private @Nullable Vec3 detour;

    /** The walk target of that place. */
    private @Nullable WalkTarget detourWalk;

    /**
     * Returns whether an animal walks after an entity: its walk target follows the entity.
     *
     * @param entity the entity, or null, which nothing follows
     */
    public static boolean follows(Dinosaur animal, @Nullable Entity entity) {
        WalkTarget walk = BrainUtil.getMemory(animal, MemoryModuleType.WALK_TARGET);
        return walk != null
                && walk.getTarget() instanceof EntityTracker tracker
                && tracker.getEntity() == entity;
    }

    /**
     * Returns whether an animal is where a walk ends. A walk to an act has arrived when the animal
     * can act where it is ({@link ActReach#canAct}): in reach is not walked to, and it is not
     * enough. To eat or drink the animal must stand too. A hunter bites as it runs, and a young
     * comes to its rest beside its adult. For any other walk the library's rule holds.
     *
     * @param animal the animal
     * @param walk its walk target
     */
    public static boolean isThere(Dinosaur animal, WalkTarget walk) {
        ActReach.Aim aim = animal.walkAim();
        if (aim == null) {
            BlockPos goal = walk.getTarget().currentBlockPosition();
            return goal.distManhattan(animal.blockPosition()) <= walk.getCloseEnoughDist();
        }
        boolean mustStand = aim.halfAngle() < ActReach.ANY_SIDE && animal.getTarget() == null;
        return ActReach.canAct(animal, aim) && (!mustStand || animal.standsOrIsInWater());
    }

    @Override
    protected boolean hasReachedTarget(Dinosaur animal, WalkTarget walk) {
        return isThere(animal, walk);
    }

    /** The order goes on while the animal has no path: its next try brings one, or it ends. */
    @Override
    protected boolean shouldKeepRunning(Dinosaur animal) {
        WalkTarget walk = BrainUtil.getMemory(animal, MemoryModuleType.WALK_TARGET);
        return walk != null
                && animal.ownMoveControl().hasOrder()
                && !this.hasReachedTarget(animal, walk);
    }

    /** The clock of the order bounds the walk, and not that of the library. */
    @Override
    protected boolean timedOut(long gameTime) {
        return false;
    }

    @Override
    protected void tick(Dinosaur animal) {
        super.tick(animal);
        WalkTarget walk = BrainUtil.getMemory(animal, MemoryModuleType.WALK_TARGET);
        // The library plans to a new goal only while the animal has a path.
        boolean isNewGoal =
                animal.getNavigation().getPath() == null
                        && !walk.getTarget()
                                .currentBlockPosition()
                                .closerThan(this.lastTargetPos, NEW_GOAL_BLOCKS);
        if (isNewGoal || (follows(animal, animal.getTarget()) && this.isNearTheEnd(animal))) {
            this.planOn(animal, walk);
        }
    }

    /**
     * The library's end of a walk, but for two things. The library ends any walk target: here only
     * that of the order goes, and another one is a walk that has not begun. And it forgets the time
     * since which the animal finds no way with a walk target that is gone, while "no way" takes the
     * walk target away.
     */
    @Override
    protected void stop(Dinosaur animal) {
        DinoMoveControl control = animal.ownMoveControl();
        WalkTarget walk = BrainUtil.getMemory(animal, MemoryModuleType.WALK_TARGET);
        boolean isThere = walk != null && this.hasReachedTarget(animal, walk);
        Long since = BrainUtil.getMemory(animal, MemoryModuleType.CANT_REACH_WALK_TARGET_SINCE);
        if (walk != null && !control.isOrderOf(walk)) {
            this.leaveTo(animal, isThere);
        } else {
            if (isThere) {
                control.endOrderThere();
            }
            super.stop(animal);
        }
        if (control.hasNoWay(null) && since != null) {
            BrainUtil.setMemory(animal, MemoryModuleType.CANT_REACH_WALK_TARGET_SINCE, since);
        }
    }

    /**
     * Ends the run and leaves the animal to a walk that took the place of its own: that walk stays,
     * and so does the path, which can be one to the new goal already. The walker may begin it in
     * the next brain tick.
     *
     * <p>The path ends all the same when nothing walks on: the animal is at the end of that walk,
     * as with the place that a meal holds, or it drinks, eats or rests. Its last step can have
     * taken it a block past the place that a drink holds, so that place alone does not tell.
     *
     * @param isThere whether the animal is at the end of that walk
     */
    private void leaveTo(Dinosaur animal, boolean isThere) {
        if (isThere) {
            BrainUtil.clearMemory(animal, MemoryModuleType.CANT_REACH_WALK_TARGET_SINCE);
        }
        if (isThere || drinksOrEats(animal) || this.stopCondition.test(animal)) {
            animal.getNavigation().stop();
        }
        // The library's note that a walker runs: with it in the memory none can begin.
        BrainUtil.clearMemory(animal, MemoryModuleType.PATH);
        this.path = null;
        this.cooldownFinishedAt = 0;
    }

    /** From the moment at which the animal stops for that: its pose comes some ticks later. */
    private static boolean drinksOrEats(Dinosaur animal) {
        return BrainUtil.hasMemory(animal, MemoryModuleTypeInit.IS_DRINKING.get())
                || BrainUtil.hasMemory(animal, MemoryModuleTypeInit.IS_EATING.get());
    }

    /**
     * The library's method, with two changes. The order begins before its first search, so it ends
     * by its tries also when that finds nothing. And a request that is refused changes nothing.
     */
    @Override
    protected boolean attemptNewPath(Dinosaur animal, WalkTarget walk, boolean hasReached) {
        BlockPos goal = walk.getTarget().currentBlockPosition();
        animal.ownMoveControl().beginOrder(walk);
        Path found = animal.getNavigation().createPath(goal, 0);
        if (SearchControl.isRefused(animal)) {
            return false;
        }
        this.speedModifier = walk.getSpeedModifier();
        if (hasReached) {
            BrainUtil.clearMemory(animal, MemoryModuleType.CANT_REACH_WALK_TARGET_SINCE);
        }
        if (hasReached || found != null) {
            this.path = found;
            return !hasReached;
        }
        return this.findDetour(animal, walk, goal);
    }

    /** With no path at all, the library walks to some place on the way to the target. */
    private boolean findDetour(Dinosaur animal, WalkTarget walk, BlockPos goal) {
        Vec3 place = this.detourWalk == walk ? this.detour : null;
        if (place == null) {
            Vec3 aim = Vec3.atBottomCenterOf(goal);
            place =
                    DefaultRandomPos.getPosTowards(
                            animal, DETOUR_BLOCKS, DETOUR_HEIGHT, aim, Math.PI / 2);
        }
        Path found =
                place == null
                        ? null
                        : animal.getNavigation().createPath(place.x, place.y, place.z, 0);
        boolean isRefused = place != null && SearchControl.isRefused(animal);
        this.detour = isRefused ? place : null;
        this.detourWalk = isRefused ? walk : null;
        if (!isRefused) {
            this.path = found;
        }
        return found != null;
    }

    /** Whether the path reaches the prey and the animal has run almost all of it. */
    private boolean isNearTheEnd(Dinosaur animal) {
        if (this.path == null || !this.path.canReach()) {
            return false;
        }
        Node end = this.path.getEndNode();
        return end != null
                && end.distanceToSqr(animal.blockPosition()) <= NEAR_END_BLOCKS * NEAR_END_BLOCKS;
    }

    /** Plans a new path when the goal is in another block than at the last plan. */
    private void planOn(Dinosaur animal, WalkTarget walk) {
        BlockPos place = walk.getTarget().currentBlockPosition();
        if (place.equals(this.lastTargetPos) || this.hasReachedTarget(animal, walk)) {
            return;
        }
        if (this.attemptNewPath(animal, walk, false)) {
            this.lastTargetPos = place;
            this.startOnNewPath(animal, this.path);
        }
    }
}
