package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.action;

import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.behaviour.DelayedOnce;
import net.dumbcode.projectnublar.registry.MemoryModuleTypeInit;
import net.minecraft.world.entity.ai.behavior.declarative.MemoryCondition;
import net.tslat.smartbrainlib.library.object.MemoryTest;
import net.tslat.smartbrainlib.util.BrainUtil;

import java.util.Set;
import java.util.function.ToIntFunction;

/**
 * Gets an animal up from its rest: its rising state lasts for a number of ticks, and then it stands. It belongs to the
 * core activity, so an animal whose rest was cut gets up in every rung.
 */
public class GettingUpFromRestBehaviour <E extends Dinosaur> extends DelayedOnce<E> {
    private static final MemoryTest MEMORY_REQUIREMENTS = MemoryTest.builder(1).hasMemory(MemoryModuleTypeInit.GETTING_UP.get());

    /**
     * Creates the behaviour.
     *
     * @param delayTicks gives the ticks in which an animal gets up, asked at each start
     */
    public GettingUpFromRestBehaviour(ToIntFunction<E> delayTicks) {
        super(delayTicks);
    }


    @Override
    public Set<MemoryCondition<?, ?>> getMemoryRequirements() {
        return MEMORY_REQUIREMENTS;
    }

    @Override
    protected void actOnce(E entity) {
        BrainUtil.clearMemory(entity, MemoryModuleTypeInit.GETTING_UP.get());
        entity.ladderGates().mark();
    }

    @Override
    protected void stop(E entity) {
        super.stop(entity);
        BrainUtil.clearMemory(entity, MemoryModuleTypeInit.GETTING_UP.get());
        // Only now it stands: its rising state lasts until this stop.
        entity.ladderGates().mark();
    }
}