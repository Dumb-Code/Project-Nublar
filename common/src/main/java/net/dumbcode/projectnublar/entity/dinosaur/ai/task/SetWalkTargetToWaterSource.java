package net.dumbcode.projectnublar.entity.dinosaur.ai.task;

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
        boolean hasFailed =
                this.walkTry.hasFailed(entity, this.target) || this.standsAboveDeepWater(entity);
        if (hasFailed && !Drink.inReach(entity, this.target)) {
            entity.failedGoals().addWater(level, this.target, level.getGameTime());
            NeedLook.end(entity, this.target);
            if (this.standsAboveDeepWater(entity)) {
                BrainUtil.clearMemory(entity, MemoryModuleType.WALK_TARGET);
            }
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
     * The distance at which the walk ends, in steps along the axes. An animal that cannot drink
     * where it stands ({@link Drink#inReach}) goes one step nearer than wanted: 2 steps to the side
     * and 1 down are 2.5 blocks, too far for a drink, and an animal that stopped there stood beside
     * its water until it died of thirst. Not for water {@value #DEEP_BLOCKS} or more blocks below
     * its feet: one step nearer would be a jump into deep water.
     */
    private int closeEnough(E entity) {
        int wanted = this.closeEnoughDist.apply(entity, this.target);
        if (this.isDeep(entity) || Drink.inReach(entity, this.target)) {
            return wanted;
        }
        int steps = this.target.distManhattan(entity.blockPosition());
        return Math.max(0, Math.min(wanted, steps) - 1);
    }

    private boolean isDeep(E entity) {
        return entity.blockPosition().getY() - this.target.getY() >= DEEP_BLOCKS;
    }

    /**
     * Returns whether the walk is at its end above water that is too deep to drink from there: at
     * the edge of a pit, or over a cave with water in it. The game begins no path to a goal that is
     * so near, but it leaves the walk target, so nothing else would end this walk.
     */
    private boolean standsAboveDeepWater(E entity) {
        WalkTarget walk = BrainUtil.getMemory(entity, MemoryModuleType.WALK_TARGET);
        return walk != null
                && this.isDeep(entity)
                && !entity.getNavigation().isInProgress()
                && walk.getTarget().currentBlockPosition().equals(this.target)
                && this.target.distManhattan(entity.blockPosition()) <= walk.getCloseEnoughDist();
    }

    @Override
    protected void stop(E entity) {
        this.walkTry.note(entity);
        this.target = null;
    }

}
