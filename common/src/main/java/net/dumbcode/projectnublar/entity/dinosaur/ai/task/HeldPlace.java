package net.dumbcode.projectnublar.entity.dinosaur.ai.task;

import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.behaviour.WriteLedger.Owner;
import net.minecraft.world.entity.ai.behavior.PositionTracker;
import net.minecraft.world.entity.ai.memory.WalkTarget;

/**
 * Keeps an animal at the food or the water where it stands: its walk target is a walk there that is
 * over already. It takes the place of any other walk, so neither its herd nor a stroll moves the
 * animal off. {@link Dinosaur#endWalk} ends the hold.
 */
final class HeldPlace {
    private HeldPlace() {
        throw new AssertionError("No HeldPlace instances");
    }

    /**
     * Holds the place for this tick. Call it in each tick, because the animal can be pushed.
     *
     * @param animal the animal
     * @param owner the meal or the drink
     * @param goal where the animal stands, or what it stands at
     */
    static void hold(Dinosaur animal, Owner owner, PositionTracker goal) {
        int blocksAway = goal.currentBlockPosition().distManhattan(animal.blockPosition());
        animal.setWalk(owner, new WalkTarget(goal, 1F, blocksAway));
    }
}
