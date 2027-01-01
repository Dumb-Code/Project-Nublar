package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.action;

import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.behaviour.WriteLedger.Kind;
import net.dumbcode.projectnublar.entity.dinosaur.behaviour.WriteLedger.Owner;
import net.dumbcode.projectnublar.entity.dinosaur.behaviour.WriteLedger.Slot;
import net.dumbcode.projectnublar.util.DinoAnimationUtils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.behavior.PositionTracker;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.schedule.Activity;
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
 *
 * <p>The animal has its attack pose from the start of the bite to its stop. Where the break of a
 * fence has taken the pose meanwhile, the bite leaves it to that.
 */
public final class BiteAttack extends AnimatableMeleeAttack<Dinosaur> {
    /** How far beyond the reach a bite that has started still lands, in blocks. */
    public static final double FOLLOW_THROUGH_BLOCKS = 1.0;

    private final Owner owner;

    /** The time of this bite has come: it landed or it missed. */
    private boolean isDone;

    /**
     * Makes the bite of the fight activity.
     *
     * @param delayTicks the ticks from the start of the bite to its damage
     */
    public BiteAttack(int delayTicks) {
        this(delayTicks, new Owner(Activity.FIGHT, Kind.FIGHT));
    }

    /**
     * Makes the bite.
     *
     * @param delayTicks the ticks from the start of the bite to its damage
     * @param owner whose the attack pose and the look at the target are
     */
    public BiteAttack(int delayTicks, Owner owner) {
        super(delayTicks);
        this.owner = owner;
    }

    /** The library swings, and it sets the look at the target. */
    @Override
    protected void start(Dinosaur biter) {
        this.owner.begin();
        DinoAnimationUtils.setAnimationState(biter, "attack", true);
        biter.ledger().write(Slot.ATTACKING, this.owner, null);
        this.isDone = false;
        PositionTracker look = BrainUtil.getMemory(biter, MemoryModuleType.LOOK_TARGET);
        super.start(biter);
        biter.noteLook(this.owner, look);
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

    /** Each stop starts the cooldown, also that of a bite whose activity was left. */
    @Override
    protected void stop(Dinosaur biter) {
        if (biter.ledger().owns(Slot.ATTACKING, this.owner, null)) {
            DinoAnimationUtils.setAnimationState(biter, "attack", false);
        }
        super.stop(biter);
    }
}
