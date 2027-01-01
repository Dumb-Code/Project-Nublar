package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.action;

import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.behaviour.WriteLedger.Owner;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.tslat.smartbrainlib.api.core.behaviour.custom.path.SetRandomWalkTarget;
import net.tslat.smartbrainlib.util.BrainUtil;

/**
 * The library's stroll to a random place, which writes down that the walk is its own. The library
 * calls its own callbacks before it sets the walk, so they cannot do that.
 */
public final class OwnedRandomWalk extends SetRandomWalkTarget<Dinosaur> {
    private final Owner owner;

    /**
     * Makes the stroll.
     *
     * @param owner whose the walk is
     */
    public OwnedRandomWalk(Owner owner) {
        this.owner = owner;
    }

    /** The library finds no place to go to now and then. Then there is no walk. */
    @Override
    protected void start(Dinosaur animal) {
        this.owner.begin();
        WalkTarget before = BrainUtil.getMemory(animal, MemoryModuleType.WALK_TARGET);
        super.start(animal);
        animal.noteWalk(this.owner, before);
    }
}
