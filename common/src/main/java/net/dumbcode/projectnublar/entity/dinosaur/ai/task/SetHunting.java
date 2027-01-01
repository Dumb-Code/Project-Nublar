package net.dumbcode.projectnublar.entity.dinosaur.ai.task;

import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.registry.MemoryModuleTypeInit;
import net.dumbcode.projectnublar.util.DinoNeedsUtils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.behavior.declarative.MemoryCondition;
import net.tslat.smartbrainlib.api.core.behaviour.base.ExtendedBehaviour;
import net.tslat.smartbrainlib.library.object.MemoryTest;
import net.tslat.smartbrainlib.util.BrainUtil;

import java.util.Set;
import java.util.function.Predicate;

/**
 * Gives a hungry adult the wish to hunt. Only the brain of a species that can hunt holds it
 * ({@code SpeciesCapabilities}). The gate of the hunt rung decides when it hunts ({@code LadderGates}).
 */
public class SetHunting<E extends Dinosaur> extends ExtendedBehaviour<E> {

    private static final MemoryTest MEMORY_REQUIREMENTS = MemoryTest.builder(2)
            .hasMemory(MemoryModuleTypeInit.IS_HUNGRY.get())
            .noMemory(MemoryModuleTypeInit.HUNTING.get());

    @Override
    public Set<MemoryCondition<?, ?>> getMemoryRequirements() {
        return MEMORY_REQUIREMENTS;
    }

    protected Predicate<E> canStartHuntingPredicate = (dinosaur) -> dinosaur.eatsMeat()
            && DinoNeedsUtils.isHungry(dinosaur);

    public SetHunting<E> canStartHuntingPredicate(final Predicate<E> predicate){
        this.canStartHuntingPredicate = predicate;

        return this;
    }

    @Override
    protected boolean checkExtraStartConditions(ServerLevel level, E entity) {
        // Only one with meat in its diet that wants food (IS_HUNGRY, set below 75 % hunger) hunts.
        if (!this.canStartHuntingPredicate.test(entity)) {
            return false;
        }
        // Before the feeder test: a known feeder does not let a young animal, or an animal that rests, eats, drinks or sees
        // meat on the ground, start a hunt (before Task 40 it skipped these guards).
        if (!entity.isAdult() || entity.isHuntingBlocked()) {
            return false;
        }

        //Check for feeder first before starting hunt
        return entity.foodFinds().usableFeeder(level, level.getGameTime()) == null;
    }

    @Override
    protected void start(E entity) {
        BrainUtil.setMemory(entity, MemoryModuleTypeInit.HUNTING.get(), true);
        entity.ladderGates().mark();
    }
}
