package net.dumbcode.projectnublar.entity.dinosaur.ai.task;

import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.Linger;
import net.dumbcode.projectnublar.registry.MemoryModuleTypeInit;
import net.dumbcode.projectnublar.util.ActionClips;
import net.dumbcode.projectnublar.util.DinoAnimationUtils;
import net.dumbcode.projectnublar.util.DinoNeedsUtils;
import net.tslat.smartbrainlib.api.core.behaviour.base.ExtendedBehaviour;
import net.tslat.smartbrainlib.util.BrainUtil;

/**
 * A meal of whole rounds of the eat clip, with one piece of food each 3 seconds ({@link
 * MealRounds}): the animal comes to a stand at its food, and then it eats until it is full or the
 * food is gone. The round of the last piece plays to its end.
 *
 * <p>The meal ends at once when somebody takes the food away, when the animal gets out of reach,
 * and when a hit or a startle takes the place of its clip. What it ate counts. An animal that had
 * enough, or ate all, stays there for a while ({@link Linger}).
 *
 * <p>The memory {@code IS_EATING} holds from the start of the behaviour, the eat pose only while
 * the clip plays.
 *
 * @param <E> the animal
 */
abstract class RoundMeal<E extends Dinosaur> extends ExtendedBehaviour<E> {
    /** Both lengths of a round for a model with no eat clip: one bite. */
    private static final int TICKS_WITHOUT_CLIP = MealRounds.BITE_TICKS;

    private final MealRounds rounds = new MealRounds();

    /** The game time from which the animal stood still for long enough to start its clip. */
    private long clipTime;

    /** The animal is full or ate the last piece: only the round that runs is left. */
    private boolean hasHadEnough;

    RoundMeal() {
        this.noTimeout();
    }

    /** Returns whether the food is still there, in the diet of the animal and in its reach. */
    abstract boolean isFoodInReach(E animal);

    /** Feeds the animal one piece of the food, which is in its reach. */
    abstract void eatPiece(E animal);

    /** Ends the walk to the food and the look at it, after a meal that the clip had begun. */
    abstract void leaveFood(E animal);

    @Override
    protected void start(E animal) {
        this.hasHadEnough = false;
        this.clipTime = animal.level().getGameTime() + MealRounds.SETTLE_TICKS;
        BrainUtil.setMemory(animal, MemoryModuleTypeInit.IS_EATING.get(), true);
    }

    /** This runs before each tick, the one of a bite included, so only food in reach feeds. */
    @Override
    protected boolean shouldKeepRunning(E animal) {
        if (animal.isInterrupted() || (!this.hasHadEnough && !this.isFoodInReach(animal))) {
            return false;
        }
        return !animal.isEating() || !this.rounds.isOver(animal.level().getGameTime());
    }

    @Override
    protected void tick(E animal) {
        long now = animal.level().getGameTime();
        if (animal.isEating()) {
            if (this.rounds.isBiteDue(now)) {
                this.bite(animal, now);
            }
        } else if (!animal.stoodInLastTick()) {
            this.clipTime = now + MealRounds.SETTLE_TICKS;
        } else if (now >= this.clipTime) {
            ActionClips.Round round = ActionClips.startMeal(animal, TICKS_WITHOUT_CLIP);
            DinoAnimationUtils.setAnimationState(animal, "eat", true);
            this.rounds.start(now, round.firstTicks(), round.clipTicks());
        }
    }

    private void bite(E animal, long now) {
        this.eatPiece(animal);
        if (!DinoNeedsUtils.isHungry(animal) || !this.isFoodInReach(animal)) {
            this.hasHadEnough = true;
            this.rounds.finish(now);
        }
    }

    @Override
    protected void stop(E animal) {
        BrainUtil.clearMemory(animal, MemoryModuleTypeInit.IS_EATING.get());
        if (!animal.isEating()) {
            // No clip began, so its way to the food goes on.
            return;
        }
        long now = animal.level().getGameTime();
        if (this.hasHadEnough && this.rounds.isOver(now)) {
            animal.linger()
                    .stayFor(
                            now,
                            animal.getSpeciesData().stats().stayAfterMealTicks(),
                            animal.getRandom());
        }
        DinoAnimationUtils.setAnimationState(animal, "eat", false);
        animal.getEntityData().set(Dinosaur.ACTION_VARIANT, (byte) 0);
        this.leaveFood(animal);
    }
}
