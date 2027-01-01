package net.dumbcode.projectnublar.entity.dinosaur.ai.task;

import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.behaviour.WriteLedger.Kind;
import net.dumbcode.projectnublar.entity.dinosaur.behaviour.WriteLedger.Owner;
import net.dumbcode.projectnublar.entity.dinosaur.behaviour.WriteLedger.Slot;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.behavior.PositionTracker;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.tslat.smartbrainlib.util.BrainUtil;

/** The look at food or water that a walk for a need sets, and that the meal or the drink ends. */
final class NeedLook {
    private NeedLook() {
        throw new AssertionError("No NeedLook instances");
    }

    /**
     * Hands the look of the walk to a food or a water over to the meal or the drink there, so that
     * the look ends with it ({@link Dinosaur#endLook}). Call it when the clip begins: before that
     * the way to the goal goes on.
     *
     * <p>The look of a walk to other food or water ends here. That walk can begin one tick before
     * the meal, and the head would look there for the whole meal. A look that no walk for a need
     * has set stays as it is, also one at the same block.
     *
     * @param animal the animal
     * @param taker the meal or the drink
     * @param own the block of its food or its water
     */
    static void takeOver(Dinosaur animal, Owner taker, BlockPos own) {
        PositionTracker look = BrainUtil.getMemory(animal, MemoryModuleType.LOOK_TARGET);
        Owner looker = animal.ledger().ownerOf(Slot.LOOK, look);
        if (look == null || looker == null || looker.kind() != Kind.NEED_WALK) {
            return;
        }

        if (look.currentBlockPosition().equals(own)) {
            animal.ledger().write(Slot.LOOK, taker, look);
        } else {
            BrainUtil.clearMemory(animal, MemoryModuleType.LOOK_TARGET);
        }
    }
}
