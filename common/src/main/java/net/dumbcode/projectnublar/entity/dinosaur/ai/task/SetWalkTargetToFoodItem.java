package net.dumbcode.projectnublar.entity.dinosaur.ai.task;

import net.dumbcode.projectnublar.entity.dinosaur.ActReach;
import net.dumbcode.projectnublar.entity.dinosaur.ActReach.Aim;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.LabHatchling;
import net.dumbcode.projectnublar.entity.dinosaur.ai.NeedWalkNavigation;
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

public class SetWalkTargetToFoodItem<E extends Dinosaur> extends ExtendedBehaviour<E> {

    private static final MemoryTest MEMORY_REQUIREMENTS = MemoryTest.builder(2)
            .hasMemory(MemoryModuleType.NEAREST_VISIBLE_WANTED_ITEM)
            .hasMemory(MemoryModuleTypeInit.IS_HUNGRY.get());


    protected BiPredicate<E, ItemEntity> predicate = (entity, item) -> true;
    protected BiFunction<E, BlockPos, Float> speedMod = (owner, pos) -> 1f;
    protected BiFunction<E, BlockPos, Integer> closeEnoughDist = (entity, pos) -> 2;

    protected ItemEntity target = null;
    private @Nullable Aim aim;
    /** The item of {@link #aim}. */
    private @Nullable ItemEntity aimedItem;
    private final WalkTry walkTry = new WalkTry();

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

    public SetWalkTargetToFoodItem<E> closeEnoughWhen(final BiFunction<E, BlockPos, Integer> function) {
        this.closeEnoughDist = function;

        return this;
    }

    @Override
    protected boolean checkExtraStartConditions(ServerLevel level, E entity) {
        this.target = BrainUtil.getMemory(entity, MemoryModuleType.NEAREST_VISIBLE_WANTED_ITEM);
        // An alone lab hatchling does not leave its home for food.
        if (this.target == null || !LabHatchling.mayGoTo(entity, this.target.getX(), this.target.getZ())) {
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
        if (this.walkTry.hasFailed(entity, this.target)
                && !ActReach.needsTurnOnly(entity, this.aim)) {
            entity.failedGoals().addItem(this.target, level.getGameTime());
            NeedLook.end(entity, this.target.blockPosition());
            // It holds a hunt back no longer, and the sensor's next scan finds other food.
            BrainUtil.clearMemory(entity, MemoryModuleType.NEAREST_VISIBLE_WANTED_ITEM);
            return false;
        }
        return this.walkTry.mayWalk(entity);
    }

    @Override
    protected void start(E entity) {
        BlockPos place = this.target.blockPosition();
        int closeEnough =
                WalkTry.closeEnough(entity, this.aim, this.closeEnoughDist.apply(entity, place));
        this.walkTry.walk(entity, this.target,
                new WalkTarget(this.target, this.speedMod.apply(entity, place), closeEnough));
        NeedWalkNavigation.name(entity, place);
        // The item itself and not its block: a body beside it turns after this look.
        BrainUtil.setMemory(
                entity, MemoryModuleType.LOOK_TARGET, new BlockPosTracker(this.aim.place()));
    }

    @Override
    protected void stop(E entity) {
        this.walkTry.note(entity);
    }

}
