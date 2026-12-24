package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.need;

import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.registry.MemoryModuleTypeInit;
import net.dumbcode.projectnublar.util.DinoNeedsUtils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.behavior.declarative.MemoryCondition;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.NearestVisibleLivingEntities;
import net.minecraft.world.entity.item.ItemEntity;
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
     * Makes a hunt with its rule for a target. The rule must refuse a target behind a fence unless the hunter
     * starves, as {@code Dinosaur.isHuntTarget} does: this behaviour does not ask for the fence a
     * second time, and it does not ask the rule again for the prey that it picked.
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
        this.toTarget = this.bestPrey(visible);
        if (this.toTarget == null) {
            return false;
        }
        // Last, so the level is searched only when a hunt would start.
        return !foodOnTheGround(level, carnivore);
    }

    /**
     * The visible animal with the best food for its risk ({@link
     * DinoNeedsUtils#getHuntTargetValue}), or null.
     */
    private @Nullable LivingEntity bestPrey(NearestVisibleLivingEntities visible) {
        double bestValue = 0;
        @Nullable LivingEntity best = null;
        for (LivingEntity candidate : visible.findAll(this.canAttackPredicate)) {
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
        return !level.getEntitiesOfClass(ItemEntity.class, range, hunter::canTargetFoodItem).isEmpty();
    }

    /**
     * Starts the hunt. Only here the hunter gets the wish to break a fence, or loses an old one: a
     * hunt that does not start must leave none.
     */
    @Override
    protected void start(E entity) {
        // The predicate allows prey behind a fence only to a starving hunter, so no other one walks
        // the line again.
        if (DinoNeedsUtils.starving(entity)
                && !DinoNeedsUtils.isTargetInsideEnclosure(this.toTarget, entity)) {
            BrainUtil.setMemory(entity, MemoryModuleTypeInit.WANTS_TO_BREAK_FENCE.get(), true);
        } else {
            BrainUtil.clearMemory(entity, MemoryModuleTypeInit.WANTS_TO_BREAK_FENCE.get());
        }
        BrainUtil.setTargetOfEntity(entity, this.toTarget);
        entity.setHuntTarget(this.toTarget);
        this.toTarget = null;
        BrainUtil.clearMemory(entity, MemoryModuleType.CANT_REACH_WALK_TARGET_SINCE);
    }
}
