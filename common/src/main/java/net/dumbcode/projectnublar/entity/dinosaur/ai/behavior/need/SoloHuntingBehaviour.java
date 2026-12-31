package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.need;

import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.ai.FailedGoals;
import net.dumbcode.projectnublar.registry.MemoryModuleTypeInit;
import net.dumbcode.projectnublar.util.DinoNeedsUtils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.behavior.declarative.MemoryCondition;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.NearestVisibleLivingEntities;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.phys.AABB;
import net.tslat.smartbrainlib.api.core.behaviour.base.ExtendedBehaviour;
import net.tslat.smartbrainlib.library.object.MemoryTest;
import net.tslat.smartbrainlib.util.BrainUtil;
import org.jetbrains.annotations.Nullable;

import java.lang.ref.WeakReference;
import java.util.Set;
import java.util.function.Predicate;

public class SoloHuntingBehaviour<E extends Dinosaur> extends ExtendedBehaviour<E> {
    private static final MemoryTest MEMORY_REQUIREMENTS = MemoryTest.builder(5).noMemory(MemoryModuleType.ATTACK_TARGET)
            .usesMemory(MemoryModuleType.NEAREST_ATTACKABLE).usesMemory(MemoryModuleType.NEAREST_VISIBLE_LIVING_ENTITIES)
            .hasMemory(MemoryModuleTypeInit.HUNTING.get())
            .hasMemory(MemoryModuleTypeInit.IS_HUNGRY.get());

    private final Predicate<LivingEntity> canAttackPredicate;
    protected LivingEntity toTarget = null;
    /**
     * The visible animals that the last pick judged: the same object until the next scan of the
     * sensor. A weak reference, so a fed hunter does not keep animals that are long gone.
     */
    private WeakReference<NearestVisibleLivingEntities> lastJudged = new WeakReference<>(null);
    protected MemoryModuleType<? extends LivingEntity> priorityTargetMemory = MemoryModuleType.NEAREST_ATTACKABLE;

    /**
     * Makes a hunt with its rule for a target. The rule must refuse a target behind a fence, as
     * {@code Dinosaur.isHuntTarget} does: this behaviour does not ask for the fence, and it does not
     * ask the rule again for the prey that it picked.
     *
     * @param canAttackPredicate whether a visible animal may become the prey
     */
    public SoloHuntingBehaviour(Predicate<LivingEntity> canAttackPredicate) {
        this.canAttackPredicate = canAttackPredicate;
    }

    public SoloHuntingBehaviour<E> useMemory(MemoryModuleType<? extends LivingEntity> memory) {
        this.priorityTargetMemory = memory;

        return this;
    }

    @Override
    public Set<MemoryCondition<?, ?>> getMemoryRequirements() {return MEMORY_REQUIREMENTS;}

    /**
     * Picks the prey once for each scan of the entity sensor, which makes a new list of visible
     * animals every 20 ticks. A hunter that finds no prey in a list does not judge that list again
     * in the next tick.
     */
    @Override
    protected boolean checkExtraStartConditions(ServerLevel level, E carnivore) {
        // Only an adult hunts, and not while it rests, eats, drinks or sees meat on the ground
        // (isHuntingBlocked).
        if (!carnivore.isAdult() || carnivore.isHuntingBlocked()) {
            return false;
        }
        Brain<?> brain = carnivore.getBrain();
        if (BrainUtil.getMemory(brain, this.priorityTargetMemory) != null) {
            return false;
        }
        @Nullable NearestVisibleLivingEntities visible =
                BrainUtil.getMemory(brain, MemoryModuleType.NEAREST_VISIBLE_LIVING_ENTITIES);
        if (visible == null || visible == this.lastJudged.get()) {
            return false;
        }
        this.lastJudged = new WeakReference<>(visible);
        this.toTarget = this.bestPrey(level, carnivore, visible);
        if (this.toTarget == null) {
            return false;
        }
        // Last, so the level is searched only when a hunt would start.
        return !foodOnTheGround(level, carnivore);
    }

    /**
     * The visible animal with the best food for its risk ({@link
     * DinoNeedsUtils#getHuntTargetValue}), or null. Prey to which the hunter had no way a short
     * time ago ({@link FailedGoals}) counts only when it was the last to hit the hunter.
     */
    private @Nullable LivingEntity bestPrey(
            ServerLevel level, E hunter, NearestVisibleLivingEntities visible) {
        FailedGoals failedGoals = hunter.failedGoals();
        long now = level.getGameTime();
        double bestValue = 0;
        @Nullable LivingEntity best = null;
        for (LivingEntity candidate :
                visible.findAll(
                        animal ->
                                (animal == hunter.getLastHurtByMob()
                                                || !failedGoals.isFailedPrey(animal, now))
                                        && this.canAttackPredicate.test(animal))) {
            double value = DinoNeedsUtils.getHuntTargetValue(candidate);
            if (value > bestValue) {
                bestValue = value;
                best = candidate;
            }
        }
        return best;
    }

    /**
     * Whether food of the hunter's diet lies on the ground within its food-item range, so it eats that first (backlog:
     * "a raptor with dropped meat in range eats the meat first"). Read from the level, not from the food-item memory:
     * {@code Eat} clears that memory after each item, and the sensor sets it again only at its next scan, up to 20
     * ticks later, long enough for a hunt to start between two items of the same kill.
     */
    private static boolean foodOnTheGround(ServerLevel level, Dinosaur hunter) {
        AABB range = hunter.bodyBoxInWorld().inflate(Dinosaur.FOOD_ITEM_RANGE);
        return level.hasEntities(
                EntityTypeTest.forClass(ItemEntity.class), range, hunter::canTargetFoodItem);
    }

    /** Starts the hunt. No hunt gives the wish to break a fence. */
    @Override
    protected void start(E entity) {
        LivingEntity prey = this.toTarget;
        this.toTarget = null;
        BrainUtil.setTargetOfEntity(entity, prey);
        entity.setHuntTarget(prey);
        BrainUtil.clearMemory(entity, MemoryModuleType.CANT_REACH_WALK_TARGET_SINCE);
    }
}
