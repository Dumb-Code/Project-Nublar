package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.action;

import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.behaviour.DelayedOnce;
import net.dumbcode.projectnublar.registry.MemoryModuleTypeInit;
import net.dumbcode.projectnublar.registry.SoundInit;
import net.dumbcode.projectnublar.util.DinoAnimationUtils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.behavior.declarative.MemoryCondition;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.tslat.smartbrainlib.library.object.MemoryTest;
import net.tslat.smartbrainlib.util.BrainUtil;

import java.util.Set;

// TODO(DEAD): commented out of Dinosaur.getCoreTasks() ("needs to be made more situational");
// not wired into any activity group. Left unwired on purpose.
public class ThreatDisplay<E extends Dinosaur> extends DelayedOnce<E> {
    private static final MemoryTest MEMORY_REQUIREMENTS = MemoryTest.builder(1).hasMemory(MemoryModuleType.NEAREST_LIVING_ENTITIES);
    /** The roar of an adult: 10 is heard 160 blocks away. A younger animal roars at its growth volume of it. */
    private static final float ADULT_ROAR_VOLUME = 10.0F;

    public ThreatDisplay(int delayTicks) {
        super(delayTicks);
    }

    @Override
    public Set<MemoryCondition<?, ?>> getMemoryRequirements() {
        return MEMORY_REQUIREMENTS;
    }

    @Override
    protected boolean checkExtraStartConditions(ServerLevel level, E entity) {
        if(!BrainUtil.hasMemory(entity, MemoryModuleTypeInit.IS_ROARING.get())){
            return false;
        }
        return !entity.isRoaring();
    }

    @Override
    protected void start(E entity) {
        DinoAnimationUtils.setAnimationState(entity, "roar", true);
        entity.playSound(SoundInit.TYRANNOSAUR_ROAR.get(), ADULT_ROAR_VOLUME * entity.growthVolume(), 1);
    }

    @Override
    protected void actOnce(E entity) {
        endRoar(entity);
    }

    /** Also a roar that something cuts leaves no pose and no wish to roar. */
    @Override
    protected void stop(E entity) {
        endRoar(entity);
    }

    private static void endRoar(Dinosaur entity) {
        DinoAnimationUtils.setAnimationState(entity, "roar", false);
        BrainUtil.clearMemory(entity, MemoryModuleTypeInit.IS_ROARING.get());
    }
}
