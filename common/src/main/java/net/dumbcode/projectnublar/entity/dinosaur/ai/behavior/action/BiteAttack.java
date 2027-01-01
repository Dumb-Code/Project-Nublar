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
 *
 * <p>A bite lands in the first brain tick at or after its time, once for each start, as a {@code
 * DelayedOnce} does. A bite that stops before that does no damage.
 */
public final class BiteAttack extends AnimatableMeleeAttack<Dinosaur> {
    /** How far beyond the reach a bite that has started still lands, in blocks. */
    public static final double FOLLOW_THROUGH_BLOCKS = 1.0;

    /** The time of this bite has come: it landed or it missed. */
    private boolean isDone;

    /**
     * Makes the bite.
     *
     * @param delayTicks the ticks from the start of the bite to its damage
     */
    public BiteAttack(int delayTicks) {
        super(delayTicks);
    }

    @Override
    protected void start(Dinosaur biter) {
        this.isDone = false;
        super.start(biter);
    }

    /** SmartBrainLib's own test drops a bite when the brain does not run in its very tick. */
    @Override
    protected boolean shouldKeepRunning(Dinosaur biter) {
        return !this.isDone;
    }

    @Override
    protected void doDelayedAction(Dinosaur biter) {
        this.isDone = true;
        if (this.target != null
                && this.target.isAlive()
                && BrainUtil.canSee(biter, this.target)
                && biter.canBite(this.target, FOLLOW_THROUGH_BLOCKS)) {
            biter.doHurtTarget((ServerLevel) biter.level(), this.target);
        }
    }
}
