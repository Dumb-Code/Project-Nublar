package net.dumbcode.projectnublar.entity.dinosaur.ai.task;

import net.dumbcode.projectnublar.entity.dinosaur.ActReach;
import net.dumbcode.projectnublar.entity.dinosaur.ActReach.Aim;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.ai.NeedWalkNavigation;
import net.dumbcode.projectnublar.entity.dinosaur.ai.WaterSpots;
import net.dumbcode.projectnublar.registry.MemoryModuleTypeInit;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.behavior.BlockPosTracker;
import net.minecraft.world.entity.ai.behavior.declarative.MemoryCondition;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.tslat.smartbrainlib.api.core.behaviour.base.ExtendedBehaviour;
import net.tslat.smartbrainlib.library.object.MemoryTest;
import net.tslat.smartbrainlib.util.BrainUtil;
import org.jetbrains.annotations.Nullable;


import java.util.Set;
import java.util.function.BiFunction;
import java.util.function.BiPredicate;

public class SetWalkTargetToWaterSource<E extends Dinosaur> extends ExtendedBehaviour<E> {

    private static final MemoryTest MEMORY_REQUIREMENTS = MemoryTest.builder(2)
            .hasMemory(MemoryModuleTypeInit.HAS_FOUND_WATER.get())
            .hasMemory(MemoryModuleTypeInit.IS_THIRSTY.get());


    protected BiPredicate<E, BlockPos> predicate = (entity, block) -> true;
    protected BiFunction<E, BlockPos, Float> speedMod = (owner, pos) -> 1f;
    protected BiFunction<E, BlockPos, Integer> closeEnoughDist = (entity, pos) -> 4;

    /** Water this far below the feet is out of drinking reach from its edge. */
    private static final int DEEP_BLOCKS = 3;

    /** The wait between two walks of an animal that finds no way, as for a calf that follows. */
    private static final int NO_WAY_COOLDOWN_TICKS = 40;

    protected BlockPos target = null;
    /** The water that it walked to last. */
    private @Nullable Aim aim;
    private final WalkTry walkTry = new WalkTry();

    /**
     * Makes the behaviour with its wait: without it, an animal at water behind a wall plans a path
     * every few ticks.
     */
    public SetWalkTargetToWaterSource() {
        cooldownFor(entity ->
                BrainUtil.hasMemory(entity, MemoryModuleType.CANT_REACH_WALK_TARGET_SINCE)
                        ? NO_WAY_COOLDOWN_TICKS
                        : 0);
    }

    @Override
    public Set<MemoryCondition<?, ?>> getMemoryRequirements() {
        return MEMORY_REQUIREMENTS;
    }
    public SetWalkTargetToWaterSource<E> predicate(final BiPredicate<E, BlockPos> predicate) {
        this.predicate = predicate;

        return this;
    }

    public SetWalkTargetToWaterSource<E> speedMod(BiFunction<E, BlockPos, Float> speedModifier) {
        this.speedMod = speedModifier;

        return this;
    }

    public SetWalkTargetToWaterSource<E> closeEnoughWhen(final BiFunction<E, BlockPos, Integer> function) {
        this.closeEnoughDist = function;

        return this;
    }

    @Override
    protected boolean checkExtraStartConditions(ServerLevel level, E entity) {
        this.target = WaterSpots.keepIfWater(entity, MemoryModuleTypeInit.HAS_FOUND_WATER.get());
        if (this.target == null) {
            return false;
        }
        if (this.aim == null || !BlockPos.containing(this.aim.place()).equals(this.target)) {
            this.aim = Drink.aimOf(this.target);
        }
        if (ActReach.canAct(entity, this.aim)) {
            // In reach is not walked to: it drinks.
            return false;
        }
        if (this.walkTry.hasFailed(entity, this.target)
                && !ActReach.needsTurnOnly(entity, this.aim)) {
            entity.failedGoals().addWater(level, this.target, level.getGameTime());
            NeedLook.end(entity, this.target);
            // The sensor's next scan finds another water.
            BrainUtil.clearMemory(entity, MemoryModuleTypeInit.HAS_FOUND_WATER.get());
            return false;
        }
        return this.walkTry.mayWalk(entity);
    }

    @Override
    protected void start(E entity) {
        this.walkTry.walk(
                entity,
                this.target,
                new WalkTarget(
                        this.target,
                        this.speedMod.apply(entity, this.target),
                        this.closeEnough(entity)));
        NeedWalkNavigation.name(entity, this.target);
        BrainUtil.setMemory(entity, MemoryModuleType.LOOK_TARGET, new BlockPosTracker(this.target));
    }

    /**
     * The distance at which the walk ends, in steps along the axes ({@link WalkTry#closeEnough}).
     * An animal goes no step nearer to water {@value #DEEP_BLOCKS} or more blocks below its feet:
     * that would be a jump into deep water.
     */
    private int closeEnough(E entity) {
        int wanted = this.closeEnoughDist.apply(entity, this.target);
        boolean isDeep = entity.blockPosition().getY() - this.target.getY() >= DEEP_BLOCKS;
        return isDeep ? wanted : WalkTry.closeEnough(entity, this.aim, wanted);
    }

    @Override
    protected void stop(E entity) {
        this.walkTry.note(entity);
        this.target = null;
    }

}
