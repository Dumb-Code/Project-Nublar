package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.action;

import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.minecraft.server.level.ServerLevel;
import net.tslat.smartbrainlib.api.core.behaviour.custom.attack.AnimatableMeleeAttack;
import net.tslat.smartbrainlib.util.BrainUtil;

/**
 * The bite of a dinosaur. It starts only on a target inside the reach and before the mouth ({@link
 * Dinosaur#canBite}), and it hurts the target a fixed time later. A target that runs is then a
 * little outside the reach, so a bite that has started lands up to {@link #FOLLOW_THROUGH_BLOCKS}
 * beyond it. It misses a target that got beside or behind the animal, or behind a wall.
 */
public final class BiteAttack extends AnimatableMeleeAttack<Dinosaur> {
    /** How far beyond the reach a bite that has started still lands, in blocks. */
    public static final double FOLLOW_THROUGH_BLOCKS = 1.0;

    /**
     * Makes the bite.
     *
     * @param delayTicks the ticks from the start of the bite to its damage
     */
    public BiteAttack(int delayTicks) {
        super(delayTicks);
    }

    @Override
    protected void doDelayedAction(Dinosaur biter) {
        if (this.target != null
                && this.target.isAlive()
                && BrainUtil.canSee(biter, this.target)
                && biter.canBite(this.target, FOLLOW_THROUGH_BLOCKS)) {
            biter.doHurtTarget((ServerLevel) biter.level(), this.target);
        }
    }
}
