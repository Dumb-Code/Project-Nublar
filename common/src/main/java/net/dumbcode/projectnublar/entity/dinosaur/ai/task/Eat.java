package net.dumbcode.projectnublar.entity.dinosaur.ai.task;

import net.dumbcode.projectnublar.api.dinosaur.DinoDietData;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.ReverseMove;
import net.dumbcode.projectnublar.registry.MemoryModuleTypeInit;
import net.dumbcode.projectnublar.util.DinoNeedsUtils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.behavior.declarative.MemoryCondition;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.tslat.smartbrainlib.api.core.behaviour.base.DelayedBehaviour;
import net.tslat.smartbrainlib.library.object.MemoryTest;
import net.tslat.smartbrainlib.util.BrainUtil;

import java.util.Set;
import java.util.function.BiPredicate;

public class Eat<E extends Dinosaur> extends DelayedBehaviour<E> {
    private static final MemoryTest MEMORY_REQUIREMENTS =
            MemoryTest.builder(2).hasMemory(MemoryModuleType.NEAREST_VISIBLE_WANTED_ITEM)
                    .hasMemory(MemoryModuleTypeInit.IS_HUNGRY.get());

    /**
     * Eating reach, squared: 3 blocks from the item to the side of the animal's body, so the width of the species
     * does not count against it. The walk to an item ({@link SetWalkTargetToFoodItem}) ends when the feet are two
     * blocks from the item's block, so up to 3 blocks from the item, for an animal of any size. The 2 blocks of a
     * narrow body at a feeder ({@link EatFromMeatFeeder}) are too short for that.
     */
    private static final double REACH_SQR = 9.0D;

    /** Two scans of the sensor that finds food on the ground, one in each 20 ticks. */
    private static final int NEXT_BITE_TICKS = 40;

    protected BiPredicate<E,? extends ItemEntity> targetPredicate = (dinosaur, foodItem) -> true ;

    private ItemEntity foodItem;

    public Eat(int delayTicks) {
        super(delayTicks);
    }

    @Override
    public Set<MemoryCondition<?, ?>> getMemoryRequirements() {
        return MEMORY_REQUIREMENTS;
    }

    /**
     * Starts only for food of the animal's diet within reach ({@link #REACH_SQR}). An animal with no diet does not
     * start: a data pack reload can take the diet away while the wanted-item memory remains.
     */
    @Override
    protected boolean checkExtraStartConditions(ServerLevel level, E dinosaur) {
        foodItem = BrainUtil.getMemory(dinosaur, MemoryModuleType.NEAREST_VISIBLE_WANTED_ITEM);
        String food = foodItem.getItem().getItem().getDescriptionId();
        if (!DinoNeedsUtils.inDiet(dinosaur.getDinoDiet(), food)) {
            return false;
        }
        return inReach(dinosaur, foodItem);
    }

    /** Whether the animal's body is in eating reach of the item ({@link #REACH_SQR}). */
    public static boolean inReach(Dinosaur dinosaur, ItemEntity item) {
        return dinosaur.getBoundingBox().distanceToSqr(item.position()) <= REACH_SQR;
    }

    /**
     * Eats the item: feeds the animal and uses one item up. Nothing happens when a reload took
     * the diet, or this food out of it, away during the delay.
     */
    @Override
    protected void doDelayedAction(E dinosaur) {
        DinoDietData diet = dinosaur.getDinoDiet();
        if (foodItem == null || diet == null) {
            return;
        }
        ItemStack foodItemstack = foodItem.getItem();
        //Check to prevent bug where air sometimes ends up in the feed method.
        if (DinoNeedsUtils.inDiet(diet, foodItemstack.getItem().getDescriptionId())) {
            DinoNeedsUtils.feed(dinosaur, foodItemstack.getItem().getDescriptionId());
            foodItemstack.shrink(1);
        }
    }

    @Override
    protected void start(E dinosaur) {
      BrainUtil.setMemory(dinosaur, MemoryModuleTypeInit.IS_EATING.get(), true);
    }

    @Override
    protected void stop(E dinosaur) {
        BrainUtil.clearMemory(dinosaur, MemoryModuleTypeInit.IS_EATING.get());
        BrainUtil.clearMemory(dinosaur, MemoryModuleType.NEAREST_VISIBLE_WANTED_ITEM);
        // One run eats one item. A hungry animal goes on with the next one, or looks for more.
        if (DinoNeedsUtils.isHungry(dinosaur)) {
            waitForNextBite(dinosaur);
            return;
        }
        // The walk to the item is over. Else the animal goes back to it after the reverse.
        BrainUtil.clearMemory(dinosaur, MemoryModuleType.WALK_TARGET);
        ReverseMove.tryStart(
                dinosaur, ReverseMove.Trigger.DEPARTURE, this.foodItem.blockPosition());
    }

    /**
     * Lets the walk to the eaten item end a little later. With no walk target the animal strolls
     * off before it sees the next bite. With one that stays it stands there when no food is left.
     */
    private static void waitForNextBite(Dinosaur dinosaur) {
        WalkTarget walk = BrainUtil.getMemory(dinosaur, MemoryModuleType.WALK_TARGET);
        if (walk != null) {
            BrainUtil.setForgettableMemory(
                    dinosaur, MemoryModuleType.WALK_TARGET, walk, NEXT_BITE_TICKS);
        }
    }

}
