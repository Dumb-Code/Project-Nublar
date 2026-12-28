package net.dumbcode.projectnublar.entity.dinosaur.ai.task;

import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.minecraft.world.entity.ai.behavior.PositionTracker;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.tslat.smartbrainlib.util.BrainUtil;
import org.jetbrains.annotations.Nullable;

/**
 * Keeps an animal at the food or the water where it stands: its walk target is a walk there that is
 * over already. It takes the place of any other walk, so neither its herd nor a stroll moves the
 * animal off.
 */
final class HeldPlace {
    private @Nullable WalkTarget walk;

    /** Holds the place for this tick. Call it in each tick, because the animal can be pushed. */
    void hold(Dinosaur animal, PositionTracker goal) {
        int blocksAway = goal.currentBlockPosition().distManhattan(animal.blockPosition());
        this.walk = new WalkTarget(goal, 1F, blocksAway);
        BrainUtil.setMemory(animal, MemoryModuleType.WALK_TARGET, this.walk);
    }

    /** Ends the hold. A walk that another behaviour has set since then stays. */
    void leave(Dinosaur animal) {
        if (this.walk != null
                && BrainUtil.getMemory(animal, MemoryModuleType.WALK_TARGET) == this.walk) {
            BrainUtil.clearMemory(animal, MemoryModuleType.WALK_TARGET);
        }
        this.walk = null;
    }
}
