package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.action;

import java.util.Set;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.LadderGates;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.behavior.declarative.MemoryCondition;
import net.tslat.smartbrainlib.api.core.behaviour.base.ExtendedBehaviour;

/**
 * Lets the gates of the activity ladder follow what the animal needs and knows ({@link
 * LadderGates}). It is the first behaviour of the core activity, so it runs in each brain tick
 * right after the sensors, before anything starts. It never starts itself.
 */
public final class RefreshGates extends ExtendedBehaviour<Dinosaur> {
    @Override
    public Set<MemoryCondition<?, ?>> getMemoryRequirements() {
        return Set.of();
    }

    @Override
    protected boolean checkExtraStartConditions(ServerLevel level, Dinosaur animal) {
        animal.ladderGates().refresh(level, level.getGameTime());
        return false;
    }
}
