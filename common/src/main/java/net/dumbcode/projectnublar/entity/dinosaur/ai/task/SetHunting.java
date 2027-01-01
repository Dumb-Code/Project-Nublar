package net.dumbcode.projectnublar.entity.dinosaur.ai.task;

import net.dumbcode.projectnublar.block.entity.DinosaurFeederBlockEntity;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.registry.MemoryModuleTypeInit;
import net.dumbcode.projectnublar.util.DinoNeedsUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.behavior.declarative.MemoryCondition;
import net.tslat.smartbrainlib.api.core.behaviour.base.ExtendedBehaviour;
import net.tslat.smartbrainlib.library.object.MemoryTest;
import net.tslat.smartbrainlib.util.BrainUtil;

import java.util.Set;
import java.util.function.Predicate;

/**
 * Gives a hungry adult the wish to hunt. Only the brain of a species that can hunt holds it
 * ({@code SpeciesCapabilities}).
 */
public class SetHunting<E extends Dinosaur> extends ExtendedBehaviour<E> {

    private static final MemoryTest MEMORY_REQUIREMENTS = MemoryTest.builder(3)
            .hasMemory(MemoryModuleTypeInit.IS_HUNGRY.get())
            .noMemory(MemoryModuleTypeInit.IS_DEHYDRATED.get())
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
        return !knowsFeederWithFood(level, entity);
    }

    /**
     * Returns whether the feeder that an animal remembers is open, holds food of its diet and is not one that it could
     * not get to. Plants in a feeder do not keep a meat-eater from its hunt. It loads no chunk.
     *
     * @param level the level of the animal
     * @param animal the animal
     */
    public static boolean knowsFeederWithFood(ServerLevel level, Dinosaur animal) {
        BlockPos feeder = BrainUtil.getMemory(animal, MemoryModuleTypeInit.HAS_FOUND_FEEDER.get());
        return feeder != null && level.isLoaded(feeder)
                && !animal.failedGoals().isFailedFeeder(feeder, level.getGameTime())
                && level.getBlockEntity(feeder) instanceof DinosaurFeederBlockEntity block
                && block.shouldDisplayFood && block.holdsFoodFor(animal);
    }

    @Override
    protected void start(E entity) {
        BrainUtil.setMemory(entity, MemoryModuleTypeInit.HUNTING.get(), true);
    }
}
