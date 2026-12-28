package net.dumbcode.projectnublar.entity.dinosaur.ai.task;

import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.SwimEffort;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.Companion;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.HerdNeeds;
import net.dumbcode.projectnublar.registry.MemoryModuleTypeInit;
import net.dumbcode.projectnublar.util.DinoAnimationUtils;
import net.dumbcode.projectnublar.util.DinoNeedsUtils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.behavior.declarative.MemoryCondition;
import net.tslat.smartbrainlib.api.core.behaviour.base.DelayedBehaviour;
import net.tslat.smartbrainlib.util.BrainUtil;

import java.util.Set;
import java.util.function.ToIntFunction;

/**
 * The animal sits down, then rests. It starts when the animal is tired, or when its sleep window has begun
 * ({@link HerdNeeds#sleepsNow}, Task 42). In its sleep window it sleeps on until the window ends; outside it, it
 * gets up at full stamina. A starving or dehydrated animal gets up at once, in its window too, to
 * eat or drink; a tired one ({@link DinoNeedsUtils#isTired}) first rests until it is no longer
 * tired. An animal that is tired from a swim ({@link Dinosaur#isWaterTired}) counts as tired until it may swim again,
 * also a starving one: its food can lie behind the water. An animal that swims does not rest (F2.1).
 *
 * <p>A young with a companion first walks to the side of the companion when it wants to rest in its sleep window
 * ({@link Companion#isReadyToRest}), so the two lie side by side (F2.2).
 *
 * @param <E> the dinosaur that rests
 */
public class Rest<E extends Dinosaur> extends DelayedBehaviour<E> {

    /**
     * Creates the behaviour.
     *
     * @param sitTicks gives the ticks in which an animal lies down before it rests, asked at each
     *     start
     */
    public Rest(ToIntFunction<E> sitTicks) {
        super(sitTicks);
    }

    @Override
    protected boolean checkExtraStartConditions(ServerLevel level, E dinosaur) {
        // Nobody lies down in deep water. A rest that the water reaches ends in SwimEffort.
        if (SwimEffort.swims(dinosaur)) {
            return false;
        }
        boolean waterTired = dinosaur.isWaterTired();
        boolean tired = waterTired || BrainUtil.hasMemory(dinosaur, MemoryModuleTypeInit.IS_TIRED.get());
        if (BrainUtil.hasMemory(dinosaur, MemoryModuleTypeInit.IS_DEHYDRATED.get()) || BrainUtil.hasMemory(dinosaur, MemoryModuleTypeInit.IS_STARVING.get())){
            return waterTired || tired && BrainUtil.hasMemory(dinosaur, MemoryModuleTypeInit.IS_EXHAUSTED.get());
        }
        boolean sleeps = HerdNeeds.sleepsNow(dinosaur);
        return (tired || sleeps) && !BrainUtil.hasMemory(dinosaur, MemoryModuleTypeInit.IS_RESTING.get())
                // Last, because it starts the walk to the companion. One that may not swim rests at once.
                && (!sleeps || waterTired || dinosaur.companion().isReadyToRest());
    }

    @Override
    protected void tick(E dinosaur) {
        super.tick(dinosaur);

        // Hunger or thirst at zero gets the animal up, in its sleep window too (Task 42), so it goes to eat or drink.
        // Not while it is tired (F2.1): a starving hunter that ran its stamina empty would never get
        // stamina back. Nor while it may not swim: it would stand at the water and rest no more.
        if (DinoNeedsUtils.isDehydratedOrStarving(dinosaur) && !DinoNeedsUtils.isTired(dinosaur)
                && !dinosaur.isWaterTired()) {
            BrainUtil.clearMemory(dinosaur, MemoryModuleTypeInit.IS_RESTING.get());
            BrainUtil.setMemory(dinosaur, MemoryModuleTypeInit.GETTING_UP.get(), true);
            DinoAnimationUtils.setAnimationState(dinosaur, "rest", false);
        }
        // In its sleep window (backlog F2.0) the animal sleeps on; outside it, the rest ends once it is rested.
        if (!dinosaur.getSpeciesData().inSleepWindow(dinosaur.level().getOverworldClockTime())
                && DinoNeedsUtils.getCurrentStamina(dinosaur) >= DinoNeedsUtils.getMaxStamina(dinosaur)) {
            BrainUtil.clearMemory(dinosaur, MemoryModuleTypeInit.IS_RESTING.get());
        }
    }


    @Override
    public Set<MemoryCondition<?, ?>> getMemoryRequirements() {
        // No tired memory needed: the sleep window starts a rest too (checkExtraStartConditions).
        return Set.of();
    }

    @Override
    protected void start(E dinosaur) {
        BrainUtil.setMemory(dinosaur, MemoryModuleTypeInit.IS_RESTING.get(), true);
        BrainUtil.setMemory(dinosaur, MemoryModuleTypeInit.IS_SITTING.get(), true);
    }

    @Override
    protected void doDelayedAction(E entity) {
        super.doDelayedAction(entity);
        BrainUtil.clearMemory(entity, MemoryModuleTypeInit.IS_SITTING.get());
        DinoAnimationUtils.setAnimationState(entity,"sit",false);
        DinoAnimationUtils.setAnimationState(entity,"rest",true);
    }

    @Override
    protected boolean shouldKeepRunning(E entity) {
        return BrainUtil.hasMemory(entity, MemoryModuleTypeInit.IS_RESTING.get());
    }

    @Override
    protected boolean timedOut(long gameTime) {
        return false;
    }

    @Override
    protected void stop(E entity) {
        super.stop(entity);
        BrainUtil.clearMemory(entity, MemoryModuleTypeInit.IS_TIRED.get());
        BrainUtil.clearMemory(entity, MemoryModuleTypeInit.IS_RESTING.get());
        BrainUtil.setMemory(entity, MemoryModuleTypeInit.GETTING_UP.get(), true);
        DinoAnimationUtils.setAnimationState(entity, "rest", false);
    }
}
