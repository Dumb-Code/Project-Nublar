package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.action;

import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.behaviour.WriteLedger.Owner;
import net.dumbcode.projectnublar.entity.dinosaur.behaviour.WriteLedger.Slot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.behavior.BehaviorUtils;
import net.minecraft.world.entity.ai.behavior.PositionTracker;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.tslat.smartbrainlib.api.core.behaviour.custom.path.SetWalkTargetToAttackTarget;
import net.tslat.smartbrainlib.util.BrainUtil;

/**
 * The library's walk to the attack target, with two more rules: it writes down that the walk and
 * the look are its own, and beside its target it ends its own walk only. The library ends any walk
 * there, also one that another behaviour has just set.
 */
public final class OwnedAttackWalk extends SetWalkTargetToAttackTarget<Dinosaur> {
    /** The library's margin of the attack range. It counts only for a ranged weapon. */
    private static final int RANGE_MARGIN = 1;

    private final Owner owner;

    /**
     * Makes the walk.
     *
     * @param owner whose the walk and the look at the target are
     */
    public OwnedAttackWalk(Owner owner) {
        this.owner = owner;
    }

    /** As in the library: it starts anew in each tick of the fight, and it ends in that tick. */
    @Override
    protected void start(Dinosaur attacker) {
        LivingEntity target = BrainUtil.getTargetOfEntity(attacker);
        if (target == null) {
            return;
        }

        WalkTarget walk = BrainUtil.getMemory(attacker, MemoryModuleType.WALK_TARGET);
        if (attacker.getSensing().hasLineOfSight(target)
                && BehaviorUtils.isWithinAttackRange(attacker, target, RANGE_MARGIN)) {
            // The walk that it set in an earlier tick.
            if (attacker.ledger().ownerOf(Slot.WALK, walk) == this.owner) {
                BrainUtil.clearMemory(attacker, MemoryModuleType.WALK_TARGET);
            }
            return;
        }

        PositionTracker look = BrainUtil.getMemory(attacker, MemoryModuleType.LOOK_TARGET);
        this.owner.begin();
        super.start(attacker);
        attacker.noteWalk(this.owner, walk);
        attacker.noteLook(this.owner, look);
    }
}
