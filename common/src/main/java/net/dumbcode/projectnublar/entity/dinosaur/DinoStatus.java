package net.dumbcode.projectnublar.entity.dinosaur;

import net.dumbcode.projectnublar.api.dinosaur.DinoActivity;
import net.dumbcode.projectnublar.api.dinosaur.UrgentNeed;
import net.dumbcode.projectnublar.registry.MemoryModuleTypeInit;
import net.dumbcode.projectnublar.util.DinoNeedsUtils;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.tslat.smartbrainlib.util.BrainUtil;

/**
 * Reads what an animal does and needs from its memories, states and need bars, for the two synced
 * status bytes. F2.0 replaces {@link #activityOf} with its activity ladder and F2.4 replaces {@link
 * #needOf}; the ids stay. Server only, on the game thread. It runs each tick for each animal, so it
 * allocates nothing.
 */
public final class DinoStatus {
    private DinoStatus() {
        throw new AssertionError("No DinoStatus instances");
    }

    /**
     * Returns what the animal does now, the first that holds: a fight (an attack target), a hunt,
     * feeding (it eats or drinks), rest (it rests or sits), travel with its herd, else idle.
     *
     * @param animal the animal
     * @return the activity
     */
    public static DinoActivity activityOf(Dinosaur animal) {
        if (BrainUtil.hasMemory(animal, MemoryModuleType.ATTACK_TARGET)) {
            return DinoActivity.FIGHT;
        }
        if (BrainUtil.hasMemory(animal, MemoryModuleTypeInit.HUNTING.get())) {
            return DinoActivity.HUNT;
        }
        if (animal.isEating() || animal.isDrinking()) {
            return DinoActivity.FEED;
        }
        if (animal.isResting() || animal.isSitting()) {
            return DinoActivity.REST;
        }
        return animal.herdTravels() ? DinoActivity.HERD_TRAVEL : DinoActivity.IDLE;
    }

    /**
     * Returns the most urgent need: of hunger, thirst and rest, the one whose flag is set and whose
     * bar has the lowest share of its maximum. With equal shares hunger comes first, then thirst.
     *
     * @param animal the animal
     * @return the need; {@link UrgentNeed#NONE} when no flag is set
     */
    public static UrgentNeed needOf(Dinosaur animal) {
        UrgentNeed need = UrgentNeed.NONE;
        double lowest = Double.POSITIVE_INFINITY;
        if (DinoNeedsUtils.isHungry(animal)) {
            need = UrgentNeed.HUNGER;
            lowest =
                    share(
                            DinoNeedsUtils.getCurrentHunger(animal),
                            DinoNeedsUtils.getMaxHunger(animal));
        }
        if (BrainUtil.hasMemory(animal, MemoryModuleTypeInit.IS_THIRSTY.get())) {
            double thirst =
                    share(
                            DinoNeedsUtils.getCurrentThirst(animal),
                            DinoNeedsUtils.getMaxThirst(animal));
            if (thirst < lowest) {
                need = UrgentNeed.THIRST;
                lowest = thirst;
            }
        }
        if (BrainUtil.hasMemory(animal, MemoryModuleTypeInit.IS_TIRED.get())) {
            double stamina =
                    share(
                            DinoNeedsUtils.getCurrentStamina(animal),
                            DinoNeedsUtils.getMaxStamina(animal));
            if (stamina < lowest) {
                need = UrgentNeed.REST;
            }
        }
        return need;
    }

    /** A bar with no maximum is empty. */
    private static double share(float current, float max) {
        return max > 0 ? (double) current / max : 0;
    }
}
