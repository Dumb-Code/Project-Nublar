package net.dumbcode.projectnublar.entity.dinosaur.ai.task;

import net.dumbcode.projectnublar.entity.dinosaur.ActReach;
import net.dumbcode.projectnublar.entity.dinosaur.ActReach.Aim;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.ai.WaterSpots;
import net.dumbcode.projectnublar.entity.dinosaur.behaviour.WriteLedger.Kind;
import net.dumbcode.projectnublar.entity.dinosaur.behaviour.WriteLedger.Owner;
import net.dumbcode.projectnublar.registry.ActivityInit;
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

/**
 * A thirsty animal walks to the water that it knows while that is usable
 * ({@link net.dumbcode.projectnublar.entity.dinosaur.FoodFinds#isUsableWater}). The behaviour ends in the tick in
 * which it sets the walk, and it sets it again in each tick of the way. So it looks after the walk that it left: see
 * {@link #canStart}.
 */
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
    /** The water of the walk that it left, until that walk is ended for a source that is gone. */
    private @Nullable BlockPos walkedTo;
    private final Owner owner;
    private final WalkTry walkTry;

    /** Makes the walk to water of the feed activity. */
    public SetWalkTargetToWaterSource() {
        this(new Owner(ActivityInit.FEED.get(), Kind.NEED_WALK));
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

    /**
     * The library asks this in each brain tick in which the activity runs, and it asks no start test while the animal
     * knows no water or the wait after a walk with no way goes on. So here the walk and the look that are left end when
     * their water is forgotten or no longer usable, each only while it is still this behaviour's.
     */
    @Override
    protected boolean canStart(ServerLevel level, E entity, long gameTime) {
        if (this.walkedTo != null
                && !(BrainUtil.hasMemory(entity, MemoryModuleTypeInit.HAS_FOUND_WATER.get())
                        && entity.foodFinds().isUsableWater(level, this.walkedTo, gameTime))) {
            this.walkedTo = null;
            entity.endWalk(this.owner);
            entity.endLook(this.owner);
        }
        return super.canStart(level, entity, gameTime);
    }

    @Override
    protected boolean checkExtraStartConditions(ServerLevel level, E entity) {
        this.target = WaterSpots.keepIfWater(entity, MemoryModuleTypeInit.HAS_FOUND_WATER.get());
        if (this.target == null
                || !entity.foodFinds().isUsableWater(level, this.target, level.getGameTime())) {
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
        this.walkedTo = this.target;
    }

    @Override
    protected void stop(E entity) {
        this.walkTry.note(entity);
        this.target = null;
    }

}
