package net.dumbcode.projectnublar.entity.dinosaur.ai.task;

import net.dumbcode.projectnublar.entity.dinosaur.ActReach;
import net.dumbcode.projectnublar.entity.dinosaur.ActReach.Aim;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.registry.MemoryModuleTypeInit;
import net.dumbcode.projectnublar.util.DinoNeedsUtils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.behavior.declarative.MemoryCondition;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.tslat.smartbrainlib.library.object.MemoryTest;
import net.tslat.smartbrainlib.util.BrainUtil;

import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.behavior.EntityTracker;

/** A hungry animal eats from a stack of food on the ground, one item with each bite ({@link RoundMeal}). */
public class Eat<E extends Dinosaur> extends RoundMeal<E> {
    private static final MemoryTest MEMORY_REQUIREMENTS =
            MemoryTest.builder(2).hasMemory(MemoryModuleType.NEAREST_VISIBLE_WANTED_ITEM)
                    .hasMemory(MemoryModuleTypeInit.IS_HUNGRY.get());

    /**
     * Eating reach: 3 blocks from the item to the side of the animal's body, so the width of the
     * species does not count against it. An animal that can eat an item begins no walk to it
     * ({@link SetWalkTargetToFoodItem}).
     */
    private static final double REACH_BLOCKS = 3.0D;

    /** Two scans of the sensor that finds food on the ground, one in each 20 ticks. */
    private static final int NEXT_BITE_TICKS = 40;

    private final HeldPlace place = new HeldPlace();
    private ItemEntity foodItem;

    @Override
    public Set<MemoryCondition<?, ?>> getMemoryRequirements() {
        return MEMORY_REQUIREMENTS;
    }

    @Override
    protected boolean checkExtraStartConditions(ServerLevel level, E dinosaur) {
        ItemEntity item =
                BrainUtil.getMemory(dinosaur, MemoryModuleType.NEAREST_VISIBLE_WANTED_ITEM);
        if (item == this.foodItem) {
            this.moveAim(item.position());
        } else {
            this.foodItem = item;
            this.setAim(item.position(), slack -> (animal, feet) -> isNear(animal, feet, item, slack));
        }
        return !dinosaur.isInterrupted() && this.canBegin(dinosaur);
    }

    /**
     * Whether the animal can eat the item where it stands ({@link ActReach#canAct}). It makes a new
     * aim on every call.
     */
    public static boolean inReach(Dinosaur dinosaur, ItemEntity item) {
        return ActReach.canAct(dinosaur, aimOf(item));
    }

    /** Returns an item, which can move ({@link Aim#at}), as the aim of an animal that eats it. */
    static Aim aimOf(ItemEntity item) {
        return new Aim(
                item.position(),
                (animal, feet) -> isNear(animal, feet, item, 0),
                ActReach.HALF_ANGLE);
    }

    private static boolean isNear(Dinosaur dinosaur, Vec3 feet, ItemEntity item, double slack) {
        double reach = REACH_BLOCKS + slack;
        AABB body = dinosaur.bodyBox().makeBoundingBox(feet);
        return body.distanceToSqr(item.position()) <= reach * reach;
    }

    /** An item can burn, and a data pack reload can take the food out of the diet, or the whole diet away. */
    @Override
    boolean isFoodThere(E dinosaur) {
        ItemStack stack = this.foodItem.getItem();
        return this.foodItem.isAlive() && !stack.isEmpty()
                && DinoNeedsUtils.inDiet(
                        dinosaur.getDinoDiet(), stack.getItem().getDescriptionId());
    }

    /** Water and other entities can move the item in the middle of a meal. */
    @Override
    boolean canGoOn(E dinosaur) {
        this.moveAim(this.foodItem.position());
        return super.canGoOn(dinosaur);
    }

    @Override
    BlockPos foodPos() {
        return this.foodItem.blockPosition();
    }

    /** No walk to the item is set while the animal eats, so the meal holds its place itself. */
    @Override
    protected void tick(E dinosaur) {
        super.tick(dinosaur);
        this.place.hold(dinosaur, new EntityTracker(this.foodItem, false));
    }

    /** Without a clip the walk to the item goes on, and it sets its target again. */
    @Override
    protected void stop(E dinosaur) {
        if (!dinosaur.isEating()) {
            this.place.leave(dinosaur);
        }
        super.stop(dinosaur);
    }

    @Override
    void eatPiece(E dinosaur) {
        ItemStack stack = this.foodItem.getItem();
        DinoNeedsUtils.feed(dinosaur, stack.getItem().getDescriptionId());
        stack.shrink(1);
    }

    @Override
    void leaveFood(E dinosaur) {
        BrainUtil.clearMemory(dinosaur, MemoryModuleType.NEAREST_VISIBLE_WANTED_ITEM);
        NeedLook.end(dinosaur, this.foodItem.blockPosition());
        // One meal eats from one stack. A hungry animal goes on with the next one, or looks for more.
        if (DinoNeedsUtils.isHungry(dinosaur)) {
            waitForNextBite(dinosaur);
            return;
        }
        // The walk to the item is over. Else the animal stands where its food was.
        BrainUtil.clearMemory(dinosaur, MemoryModuleType.WALK_TARGET);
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
