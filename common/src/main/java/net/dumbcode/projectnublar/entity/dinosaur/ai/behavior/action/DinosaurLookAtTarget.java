package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.action;

import net.dumbcode.projectnublar.entity.dinosaur.DinoBodyRotationControl;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.behavior.declarative.MemoryCondition;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.tslat.smartbrainlib.api.core.behaviour.base.ExtendedBehaviour;
import net.tslat.smartbrainlib.library.object.MemoryTest;
import net.tslat.smartbrainlib.util.BrainUtil;

import java.util.Set;

/**
 * Look at the look target for as long as it is present. A newcomer of the herd comes first, for as long as the look at
 * it lasts ({@link Dinosaur#newcomerToLookAt}); that look does not read or change the look target. An animal that is
 * down looks at newcomers only: the walk to water or food that it did before leaves its look target behind.
 * @param <E> The entity
 */
public class DinosaurLookAtTarget<E extends Dinosaur> extends ExtendedBehaviour<E> {
	private static final MemoryTest MEMORY_REQUIREMENTS = MemoryTest.builder(1).usesMemory(MemoryModuleType.LOOK_TARGET);

	public DinosaurLookAtTarget() {
		noTimeout();
	}

	@Override
	public Set<MemoryCondition<?, ?>> getMemoryRequirements() {
		return MEMORY_REQUIREMENTS;
	}

	@Override
	protected boolean checkExtraStartConditions(ServerLevel level, E entity) {
		return hasLook(entity);
	}

	@Override
	protected boolean shouldKeepRunning(E entity) {
		return hasLook(entity);
	}

	@Override
	protected void tick(E entity) {
		Dinosaur newcomer = entity.newcomerToLookAt();
		if (newcomer != null) {
			entity.getLookControl().setLookAt(newcomer);
		} else {
			BrainUtil.withMemory(entity, MemoryModuleType.LOOK_TARGET, target -> entity.getLookControl().setLookAt(target.currentPosition()));
		}
	}

	private static boolean hasLook(Dinosaur animal) {
		return animal.newcomerToLookAt() != null
				|| !DinoBodyRotationControl.isDown(animal) && BrainUtil.hasMemory(animal, MemoryModuleType.LOOK_TARGET);
	}
}
