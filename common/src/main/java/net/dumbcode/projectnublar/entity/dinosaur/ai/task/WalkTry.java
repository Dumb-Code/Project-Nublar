package net.dumbcode.projectnublar.entity.dinosaur.ai.task;

import net.dumbcode.projectnublar.entity.dinosaur.ActReach;
import net.dumbcode.projectnublar.entity.dinosaur.ActReach.Aim;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.ai.FailedGoals;
import net.dumbcode.projectnublar.entity.dinosaur.ai.NeedWalkNavigation;
import net.dumbcode.projectnublar.registry.MemoryModuleTypeInit;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.tslat.smartbrainlib.util.BrainUtil;
import org.jetbrains.annotations.Nullable;

/**
 * Says when the walks of one behaviour to one goal, water or food, have failed: a walk ended and it
 * had no way to the goal, or the walks took too long. The behaviour then puts the goal into {@link
 * FailedGoals}. A search that is refused for now is no failure.
 */
final class WalkTry {
    /** The most ticks of all walks to a goal together. */
    private static final int MOST_TICKS = 600;

    /** A walk to the same goal so soon after the last one goes on with the same try. */
    private static final int PAUSE_TICKS = 100;

    private @Nullable Object goal;
    private @Nullable WalkTarget walk;

    /** The ticks in which the animal was on its way to the goal. */
    private long walkedTicks;

    private long lastTime;
    private boolean hasNoWay;

    /**
     * Returns whether a walk to food or water may start now. A hunt, a fight, a rest and a ride go
     * first, and so does a walk to other food or water that is on its way. An animal that eats or
     * drinks ends that first: a walk also sets its look, and the standing body turns after it.
     */
    boolean mayWalk(Dinosaur animal) {
        if (BrainUtil.getTargetOfEntity(animal) != null
                || Rest.isDown(animal)
                || eatsOrDrinks(animal)
                || animal.isPassenger()) {
            return false;
        }
        return this.isOnItsWay(animal) || !NeedWalkNavigation.isOnNeedWalk(animal);
    }

    /**
     * Returns the distance at which the walk of an animal that cannot act where it stands ends, in
     * steps along the axes: one step nearer than wanted. 2 steps to the side and 1 down are 2.5
     * blocks, too far for a drink, and an animal that stopped there stood beside its water until it
     * died of thirst.
     *
     * @param animal the animal
     * @param aim its food or water
     * @param wanted how near the walk goes to a goal of its kind, in steps
     */
    static int closeEnough(Dinosaur animal, Aim aim, int wanted) {
        int steps = BlockPos.containing(aim.place()).distManhattan(animal.blockPosition());
        // TODO(W17, second half): remove. The walk is over where it stands, and its look turns it.
        if (ActReach.needsTurnOnly(animal, aim)) {
            return steps;
        }
        return Math.max(0, Math.min(wanted, steps) - 1);
    }

    /** Whether an animal eats or drinks where it is, from the moment at which it stops for that. */
    private static boolean eatsOrDrinks(Dinosaur animal) {
        return animal.isEating()
                || animal.isDrinking()
                || BrainUtil.hasMemory(animal, MemoryModuleTypeInit.IS_EATING.get())
                || BrainUtil.hasMemory(animal, MemoryModuleTypeInit.IS_DRINKING.get());
    }

    /**
     * Starts a walk, or sets the target of a running one again. Call it only when {@link #mayWalk}
     * says yes: the time since which a hunter finds no way to its prey stays.
     */
    void walk(Dinosaur animal, Object goal, WalkTarget walk) {
        long now = animal.level().getGameTime();
        if (!this.isGoingTo(goal, now)) {
            this.goal = goal;
            this.walkedTicks = 0;
            this.hasNoWay = false;
        } else if (this.isOnItsWay(animal)) {
            this.countTicks(animal, now);
        }
        if (!this.isOnItsWay(animal)) {
            // The failure of another walk.
            BrainUtil.clearMemory(animal, MemoryModuleType.CANT_REACH_WALK_TARGET_SINCE);
        }
        this.walk = walk;
        this.lastTime = now;
        BrainUtil.setMemory(animal, MemoryModuleType.WALK_TARGET, walk);
    }

    /** Reads whether the walk has a way. Call it when the behaviour stops. */
    void note(Dinosaur animal) {
        long now = animal.level().getGameTime();
        if (this.isOnItsWay(animal) || !BrainUtil.hasMemory(animal, MemoryModuleType.WALK_TARGET)) {
            this.countTicks(animal, now);
            this.hasNoWay =
                    BrainUtil.hasMemory(animal, MemoryModuleType.CANT_REACH_WALK_TARGET_SINCE);
        }
        this.lastTime = now;
    }

    /**
     * Returns whether the walks to a goal have failed. It judges a walk only at its end: the goal
     * can be in reach from the end of a path with no way, and a long walk can go well.
     */
    boolean hasFailed(Dinosaur animal, Object goal) {
        return this.isGoingTo(goal, animal.level().getGameTime())
                && !this.isOnItsWay(animal)
                && (this.hasNoWay || this.walkedTicks > MOST_TICKS);
    }

    private boolean isGoingTo(Object goal, long now) {
        return goal.equals(this.goal) && now - this.lastTime <= PAUSE_TICKS;
    }

    private boolean isOnItsWay(Dinosaur animal) {
        WalkTarget now = BrainUtil.getMemory(animal, MemoryModuleType.WALK_TARGET);
        return now != null && now == this.walk;
    }

    /** Counts the ticks since the last call, but not those of a meal or a drink on the way. */
    private void countTicks(Dinosaur animal, long now) {
        if (!BrainUtil.hasMemory(animal, MemoryModuleTypeInit.IS_EATING.get())
                && !BrainUtil.hasMemory(animal, MemoryModuleTypeInit.IS_DRINKING.get())) {
            this.walkedTicks += now - this.lastTime;
        }
    }
}
