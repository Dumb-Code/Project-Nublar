package net.dumbcode.projectnublar.entity.dinosaur.ai.task;

import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.registry.MemoryModuleTypeInit;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.behavior.BlockPosTracker;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.item.ItemEntity;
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

    /**
     * Ends the look of an animal at food or water that it knows, other than that at which it eats
     * or drinks now. A walk to it can begin one tick before the meal, and the standing body would
     * turn after the look for the whole meal.
     *
     * @param animal the animal
     * @param own the block of the food or the water at which it is, null for none
     */
    static void endOther(Dinosaur animal, @Nullable BlockPos own) {
        ItemEntity item =
                BrainUtil.getMemory(animal, MemoryModuleType.NEAREST_VISIBLE_WANTED_ITEM);
        endOther(animal, item == null ? null : item.blockPosition(), own);
        endOther(
                animal,
                BrainUtil.getMemory(animal, MemoryModuleTypeInit.HAS_FOUND_WATER.get()),
                own);
        endOther(
                animal,
                BrainUtil.getMemory(animal, MemoryModuleTypeInit.HAS_FOUND_FEEDER.get()),
                own);
    }

    private static void endOther(
            Dinosaur animal, @Nullable BlockPos known, @Nullable BlockPos own) {
        if (known != null && !known.equals(own)) {
            end(animal, known);
        }
    }
}
