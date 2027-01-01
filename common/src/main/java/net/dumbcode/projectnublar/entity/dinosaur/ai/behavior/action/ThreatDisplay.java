package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.action;

import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.behaviour.DelayedOnce;
import net.dumbcode.projectnublar.entity.dinosaur.behaviour.WriteLedger.Kind;
import net.dumbcode.projectnublar.entity.dinosaur.behaviour.WriteLedger.Owner;
import net.dumbcode.projectnublar.entity.dinosaur.behaviour.WriteLedger.Slot;
import net.dumbcode.projectnublar.registry.MemoryModuleTypeInit;
import net.dumbcode.projectnublar.registry.SoundInit;
import net.dumbcode.projectnublar.util.DinoAnimationUtils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.behavior.declarative.MemoryCondition;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.schedule.Activity;
import net.tslat.smartbrainlib.library.object.MemoryTest;
import net.tslat.smartbrainlib.util.BrainUtil;

import java.util.Set;

// TODO(DEAD): commented out of Dinosaur.getCoreTasks() ("needs to be made more situational");
// not wired into any activity group. Left unwired on purpose.
public class ThreatDisplay<E extends Dinosaur> extends DelayedOnce<E> {
    private static final MemoryTest MEMORY_REQUIREMENTS = MemoryTest.builder(1).hasMemory(MemoryModuleType.NEAREST_LIVING_ENTITIES);
    /** The roar of an adult: 10 is heard 160 blocks away. A younger animal roars at its growth volume of it. */
    private static final float ADULT_ROAR_VOLUME = 10.0F;

    private final Owner owner;

    /**
     * Makes the roar of the core activity.
     *
     * @param delayTicks the ticks of the roar
     */
    public ThreatDisplay(int delayTicks) {
        this(delayTicks, new Owner(Activity.CORE, Kind.OTHER));
    }

    /**
     * Makes the roar.
     *
     * @param delayTicks the ticks of the roar
     * @param owner whose the roar pose is
     */
    public ThreatDisplay(int delayTicks, Owner owner) {
        super(delayTicks);
        this.owner = owner;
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
        this.owner.begin();
        DinoAnimationUtils.setAnimationState(entity, "roar", true);
        entity.ledger().write(Slot.ROARING, this.owner, null);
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

    /** The pose of another roar that began meanwhile stays. */
    private void endRoar(Dinosaur entity) {
        if (this.owner.releasedAt() >= 0) {
            return;
        }
        if (entity.ledger().owns(Slot.ROARING, this.owner, null)) {
            DinoAnimationUtils.setAnimationState(entity, "roar", false);
        }
        BrainUtil.clearMemory(entity, MemoryModuleTypeInit.IS_ROARING.get());
    }
}
