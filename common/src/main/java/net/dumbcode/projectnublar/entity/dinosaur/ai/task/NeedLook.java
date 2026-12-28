package net.dumbcode.projectnublar.entity.dinosaur.ai.task;

import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.behavior.BlockPosTracker;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.tslat.smartbrainlib.util.BrainUtil;
import org.jetbrains.annotations.Nullable;

/** The look at food or water that a walk for a need sets, and that the meal or the drink ends. */
final class NeedLook {
    private NeedLook() {
        throw new AssertionError("No NeedLook instances");
    }

    /**
     * Ends the look of an animal at a block. A look at another place stays: another behaviour set
     * it.
     *
     * @param animal the animal
     * @param spot the block of the food or the water, null for none
     */
    static void end(Dinosaur animal, @Nullable BlockPos spot) {
        if (BrainUtil.getMemory(animal, MemoryModuleType.LOOK_TARGET)
                        instanceof BlockPosTracker look
                && look.currentBlockPosition().equals(spot)) {
            BrainUtil.clearMemory(animal, MemoryModuleType.LOOK_TARGET);
        }
    }
}
