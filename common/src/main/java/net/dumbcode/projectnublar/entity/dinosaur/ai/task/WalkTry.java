package net.dumbcode.projectnublar.entity.dinosaur.ai.task;

import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.ai.FailedGoals;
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
    /** The most ticks from the first walk to a goal to the arrival. */
    private static final int MOST_TICKS = 600;

    /** A walk to the same goal so soon after the last one goes on with the same try. */
    private static final int PAUSE_TICKS = 100;

    private @Nullable Object goal;
    private @Nullable WalkTarget walk;
    private long startTime;
    private long lastTime;
    private boolean hasNoWay;

    /** Starts a walk, or sets the target of a running one again. */
    void walk(Dinosaur animal, Object goal, WalkTarget walk) {
        long now = animal.level().getGameTime();
        if (!this.isGoingTo(goal, now)) {
            this.goal = goal;
            this.startTime = now;
            this.hasNoWay = false;
        }
        WalkTarget before = BrainUtil.getMemory(animal, MemoryModuleType.WALK_TARGET);
        if (before == null || before != this.walk) {
            // The failure of another walk.
            BrainUtil.clearMemory(animal, MemoryModuleType.CANT_REACH_WALK_TARGET_SINCE);
        }
        this.walk = walk;
        this.lastTime = now;
        BrainUtil.setMemory(animal, MemoryModuleType.WALK_TARGET, walk);
    }

    /** Reads whether the walk has a way. Call it when the behaviour stops. */
    void note(Dinosaur animal) {
        this.lastTime = animal.level().getGameTime();
        WalkTarget now = BrainUtil.getMemory(animal, MemoryModuleType.WALK_TARGET);
        if (now == null || now == this.walk) {
            this.hasNoWay =
                    BrainUtil.hasMemory(animal, MemoryModuleType.CANT_REACH_WALK_TARGET_SINCE);
        }
    }

    /**
     * Returns whether the walks to a goal have failed. A walk with no way goes on to the end of its
     * path first, because the goal can be in reach from there.
     */
    boolean hasFailed(Dinosaur animal, Object goal) {
        long now = animal.level().getGameTime();
        if (!this.isGoingTo(goal, now)) {
            return false;
        }
        boolean isOver = BrainUtil.getMemory(animal, MemoryModuleType.WALK_TARGET) != this.walk;
        return this.hasNoWay && isOver || now - this.startTime > MOST_TICKS;
    }

    private boolean isGoingTo(Object goal, long now) {
        return goal.equals(this.goal) && now - this.lastTime <= PAUSE_TICKS;
    }
}
