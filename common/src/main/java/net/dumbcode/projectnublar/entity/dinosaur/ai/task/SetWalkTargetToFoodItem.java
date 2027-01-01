package net.dumbcode.projectnublar.entity.dinosaur.ai.task;

import net.dumbcode.projectnublar.entity.dinosaur.ActReach;
import net.dumbcode.projectnublar.entity.dinosaur.ActReach.Aim;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.behaviour.WriteLedger.Owner;
import net.dumbcode.projectnublar.registry.MemoryModuleTypeInit;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.behavior.BlockPosTracker;
import net.minecraft.world.entity.ai.behavior.declarative.MemoryCondition;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.item.ItemEntity;
import net.tslat.smartbrainlib.api.core.behaviour.base.ExtendedBehaviour;
import net.tslat.smartbrainlib.library.object.MemoryTest;
import net.tslat.smartbrainlib.util.BrainUtil;
import org.jetbrains.annotations.Nullable;

import java.util.Set;
import java.util.function.BiFunction;
import java.util.function.BiPredicate;

/**
 * A hungry animal walks to the food on the ground that it knows while that is usable
 * ({@link net.dumbcode.projectnublar.entity.dinosaur.FoodFinds#isUsableItem}). The behaviour ends in the tick in which
 * it sets the walk, and it sets it again in each tick of the way. So it looks after the walk that it left: see
 * {@link #canStart}.
 */
public class SetWalkTargetToFoodItem<E extends Dinosaur> extends ExtendedBehaviour<E> {

    private static final MemoryTest MEMORY_REQUIREMENTS = MemoryTest.builder(2)
            .hasMemory(MemoryModuleType.NEAREST_VISIBLE_WANTED_ITEM)
            .hasMemory(MemoryModuleTypeInit.IS_HUNGRY.get());


    protected BiPredicate<E, ItemEntity> predicate = (entity, item) -> true;
    protected BiFunction<E, BlockPos, Float> speedMod =
            (owner, pos) -> owner.paceModifier(Dinosaur.STROLL);

    protected ItemEntity target = null;
    private @Nullable Aim aim;
    /** The item of {@link #aim}. */
    private @Nullable ItemEntity aimedItem;
    /** The item of the walk that it left, until that walk is ended for a source that is gone. */
    private @Nullable ItemEntity walkedTo;
    private final Owner owner;
    private final WalkTry walkTry;

    /**
     * Makes the walk to food on the ground.
     *
     * @param owner whose the walk and the look at the food are
     */
    public SetWalkTargetToFoodItem(Owner owner) {
        this.owner = owner;
        this.walkTry = new WalkTry(owner);
    }

    @Override
    public Set<MemoryCondition<?, ?>> getMemoryRequirements() {
        return MEMORY_REQUIREMENTS;
    }

    public SetWalkTargetToFoodItem<E> predicate(final BiPredicate<E, ItemEntity> predicate) {
        this.predicate = predicate;

        return this;
    }

    public SetWalkTargetToFoodItem<E> speedMod(BiFunction<E, BlockPos, Float> speedModifier) {
        this.speedMod = speedModifier;

        return this;
    }

    /**
     * The library asks this in each brain tick in which the activity runs, and it asks no start test while the animal
     * knows no food on the ground. So here the walk and the look that are left end when their item is forgotten or no
     * longer usable, each only while it is still this behaviour's.
     */
    @Override
    protected boolean canStart(ServerLevel level, E entity, long gameTime) {
        if (this.walkedTo != null
                && !(BrainUtil.hasMemory(entity, MemoryModuleType.NEAREST_VISIBLE_WANTED_ITEM)
                        && entity.foodFinds().isUsableItem(this.walkedTo, gameTime))) {
            this.walkedTo = null;
            entity.endWalk(this.owner);
            entity.endLook(this.owner);
        }
        return super.canStart(level, entity, gameTime);
    }

    @Override
    protected boolean checkExtraStartConditions(ServerLevel level, E entity) {
        this.target = entity.foodFinds().usableItem(level.getGameTime());
        if (this.target == null) {
            return false;
        }
        this.aim =
                this.aimedItem == this.target
                        ? this.aim.at(this.target.position())
                        : Eat.aimOf(this.target);
        this.aimedItem = this.target;
        if (ActReach.canAct(entity, this.aim)) {
            // In reach is not walked to: it eats.
            return false;
        }
        if (this.walkTry.hasFailed(entity, this.target)) {
            entity.failedGoals().addItem(this.target, level.getGameTime());
            entity.endLook(this.owner);
            // It holds a hunt back no longer, and the sensor's next scan finds other food.
            BrainUtil.clearMemory(entity, MemoryModuleType.NEAREST_VISIBLE_WANTED_ITEM);
            return false;
        }
        return this.walkTry.mayWalk(entity);
    }

    /**
     * The behaviour ends in this tick. Its walk and its look stay its own: the look ends with the
     * meal to which it leads ({@link NeedLook}), or when the walk has failed.
     */
    @Override
    protected void start(E entity) {
        this.owner.begin();
        BlockPos place = this.target.blockPosition();
        this.walkTry.walk(entity, this.target,
                new WalkTarget(this.target, this.speedMod.apply(entity, place), 0), this.aim);
        entity.setLook(this.owner, new BlockPosTracker(this.aim.place()));
        this.walkedTo = this.target;
    }

    @Override
    protected void stop(E entity) {
        this.walkTry.note(entity);
    }

}
