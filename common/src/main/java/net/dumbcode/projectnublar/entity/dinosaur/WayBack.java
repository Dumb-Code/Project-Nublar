package net.dumbcode.projectnublar.entity.dinosaur;

import net.dumbcode.projectnublar.entity.dinosaur.ai.FailedGoals;
import net.dumbcode.projectnublar.entity.dinosaur.behaviour.WriteLedger.Kind;
import net.dumbcode.projectnublar.entity.dinosaur.behaviour.WriteLedger.Owner;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.schedule.Activity;
import org.jetbrains.annotations.Nullable;

/**
 * The walk of an animal back to where it belongs: of an adult to its young ({@link YoungGuard}),
 * and of a lone lab hatchling to its home ({@link LabHatchling}). After an order that ended with
 * "no way" the animal does not set out again for {@link FailedGoals#KEEP_TICKS} ticks, as with food
 * and water.
 *
 * <p>One object per animal. It is not saved. Times are game times. For the server thread only.
 */
final class WayBack {
    /** It is no behaviour: no activity ends its walk. */
    private final Owner owner = new Owner(Activity.CORE, Kind.OTHER);

    private @Nullable WalkTarget walk;

    /** The time at which the animal may set out again. */
    private long waitEnd;

    WayBack() {}

    /** Sends the animal on its way. */
    void walk(Dinosaur animal, WalkTarget goal) {
        this.walk = goal;
        this.owner.begin();
        animal.setWalk(this.owner, goal);
    }

    /**
     * Reads whether the last walk had no way. Call it before the animal can begin another walk: the
     * order of that one takes the answer away.
     */
    void note(Dinosaur animal, long now) {
        if (this.walk != null && animal.ownMoveControl().hasNoWay(this.walk)) {
            this.walk = null;
            this.waitEnd = now + FailedGoals.KEEP_TICKS;
        }
    }

    /** Returns whether there was no way a short time ago, so that the animal must not set out. */
    boolean isWaiting(long now) {
        return now < this.waitEnd;
    }
}
