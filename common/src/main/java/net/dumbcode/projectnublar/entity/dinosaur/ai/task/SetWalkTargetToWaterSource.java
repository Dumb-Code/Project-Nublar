package net.dumbcode.projectnublar.entity.dinosaur.ai.task;

import net.dumbcode.projectnublar.entity.dinosaur.ActReach;
import net.dumbcode.projectnublar.entity.dinosaur.ActReach.Aim;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.ai.WaterSpots;
import net.dumbcode.projectnublar.entity.dinosaur.behaviour.WriteLedger.Kind;
import net.dumbcode.projectnublar.entity.dinosaur.behaviour.WriteLedger.Owner;
import net.dumbcode.projectnublar.registry.MemoryModuleTypeInit;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.behavior.BlockPosTracker;
import net.minecraft.world.entity.ai.behavior.declarative.MemoryCondition;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.schedule.Activity;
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
    protected BiFunction<E, BlockPos, Float> speedMod =
            (owner, pos) -> owner.paceModifier(Dinosaur.STROLL);

    /** The wait between two walks of an animal that finds no way, as for a calf that follows. */
    private static final int NO_WAY_COOLDOWN_TICKS = 40;

    protected BlockPos target = null;
    /** The water that it walked to last. */
    private @Nullable Aim aim;
    private final Owner owner;
    private final WalkTry walkTry;

    /** Makes the walk to water of the core activity. */
    public SetWalkTargetToWaterSource() {
        this(new Owner(Activity.CORE, Kind.NEED_WALK));
    }

    /**
     * Makes the behaviour with its wait: without it, an animal at water behind a wall plans a path
     * every few ticks.
     *
     * @param owner whose the walk and the look at the water are
     */
    public SetWalkTargetToWaterSource(Owner owner) {
        this.owner = owner;
        this.walkTry = new WalkTry(owner);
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
        if (this.walkTry.hasFailed(entity, this.target)) {
            entity.failedGoals().addWater(level, this.target, level.getGameTime());
            entity.endLook(this.owner);
            // The sensor's next scan finds another water.
            BrainUtil.clearMemory(entity, MemoryModuleTypeInit.HAS_FOUND_WATER.get());
            return false;
        }
        return this.walkTry.mayWalk(entity);
    }

    /**
     * The behaviour ends in this tick. Its walk and its look stay its own: the look ends with the
     * drink to which it leads ({@link NeedLook}), or when the walk has failed.
     */
    @Override
    protected void start(E entity) {
        this.owner.begin();
        this.walkTry.walk(entity, this.target,
                new WalkTarget(this.target, this.speedMod.apply(entity, this.target), 0), this.aim);
        entity.setLook(this.owner, new BlockPosTracker(this.target));
    }

    @Override
    protected void stop(E entity) {
        this.walkTry.note(entity);
        this.target = null;
    }

}
