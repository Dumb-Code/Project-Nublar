package net.dumbcode.projectnublar.entity.dinosaur.ai.task;

import java.util.function.DoubleFunction;
import net.dumbcode.projectnublar.entity.dinosaur.ActReach;
import net.dumbcode.projectnublar.entity.dinosaur.ActReach.Aim;
import net.dumbcode.projectnublar.entity.dinosaur.ActReach.Reach;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.Linger;
import net.dumbcode.projectnublar.entity.dinosaur.behaviour.WriteLedger.Kind;
import net.dumbcode.projectnublar.entity.dinosaur.behaviour.WriteLedger.Owner;
import net.dumbcode.projectnublar.entity.dinosaur.behaviour.WriteLedger.Slot;
import net.dumbcode.projectnublar.registry.MemoryModuleTypeInit;
import net.dumbcode.projectnublar.util.ActionClips;
import net.dumbcode.projectnublar.util.DinoAnimationUtils;
import net.dumbcode.projectnublar.util.DinoNeedsUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.schedule.Activity;
import net.minecraft.world.phys.Vec3;
import net.tslat.smartbrainlib.api.core.behaviour.base.ExtendedBehaviour;
import net.tslat.smartbrainlib.util.BrainUtil;
import org.jetbrains.annotations.Nullable;

/**
 * A meal of whole rounds of the eat clip, with one piece of food each 3 seconds ({@link
 * MealRounds}): the animal comes to a stand at its food, and then it eats until it is full or the
 * food is gone. The round of the last piece plays to its end. A brain that does not run in every
 * tick takes the bites that fell due since its last tick one after the other, so the animal eats as
 * much.
 *
 * <p>The meal ends at once when somebody takes the food away, when the animal cannot eat it any
 * more from where it stands ({@link ActReach#canAct}), and when a hit or a startle takes the place
 * of its clip. What it ate counts. An animal that had enough, or ate all, stays there for a while
 * ({@link Linger}).
 *
 * <p>The memory {@code IS_EATING} holds from the start of the behaviour, the eat pose only while
 * the clip plays.
 *
 * <p>When the activity of the meal is left, the ledger of the animal ends the meal in that tick and
 * lands the bites that fell due until then ({@link #settle}). The stop that comes later then
 * changes nothing.
 *
 * @param <E> the animal
 */
abstract class RoundMeal<E extends Dinosaur> extends ExtendedBehaviour<E> {
    /** Both lengths of a round for a model with no eat clip: one bite. */
    private static final int TICKS_WITHOUT_CLIP = MealRounds.BITE_TICKS;

    /**
     * What the reach of a running meal is longer than at its start, in blocks. Others that hold an
     * animal back at the edge of its reach push it to and fro a little, and that does not end its
     * meal.
     */
    private static final double SLACK_BLOCKS = WalkToNearestFeeder.STILL_BLOCKS;

    /** Whose the walk, the look and the pose of this meal are. */
    final Owner owner;

    private final MealRounds rounds = new MealRounds();

    /** The animal of the run, from its start to its stop; null while no meal runs. */
    private @Nullable E eater;

    /** The clip of this run has begun. */
    private boolean hasClipBegun;

    /** What this run has earned is given. */
    private boolean isSettled;

    /** The game time from which the animal stood still for long enough to start its clip. */
    private long clipTime;

    /** Where the animal was when it last left a spot before its clip, and the game time of that. */
    private Vec3 spot = Vec3.ZERO;

    private long spotTime;

    /** The animal is full or ate the last piece: only the round that runs is left. */
    private boolean hasHadEnough;

    /** The food for an animal that begins to eat; null before the first food. */
    private @Nullable Aim firstAim;

    /** The food for an animal that eats: its reach is {@link #SLACK_BLOCKS} longer. */
    private @Nullable Aim mealAim;

    /**
     * Makes the meal.
     *
     * @param home the activity that it belongs to
     */
    RoundMeal(Activity home) {
        this.owner = new Owner(home, Kind.MEAL, this::settle);
        this.noTimeout();
    }

    /** Returns whether the clip of the run of now has begun: the animal eats. */
    final boolean hasClipBegun() {
        return this.hasClipBegun;
    }

    /** Returns whether the food is still there and in the diet of the animal. */
    abstract boolean isFoodThere(E animal);

    /**
     * Sets the food of the meal. Call it once for each food.
     *
     * @param place where the food is
     * @param reach gives the reach to it; it takes the blocks by which the reach is longer than at
     *     the start of a meal
     */
    final void setAim(Vec3 place, DoubleFunction<Reach> reach) {
        this.firstAim = new Aim(place, reach.apply(0), ActReach.HALF_ANGLE);
        this.mealAim = new Aim(place, reach.apply(SLACK_BLOCKS), ActReach.HALF_ANGLE);
    }

    /** Follows a food that can move. */
    final void moveAim(Vec3 place) {
        this.firstAim = this.firstAim.at(place);
        this.mealAim = this.mealAim.at(place);
    }

    /** Returns the food for an animal that begins to eat. There must be a food. */
    final Aim firstAim() {
        return this.firstAim;
    }

    /** Returns whether the animal can begin to eat where it stands. There must be a food. */
    final boolean canBegin(E animal) {
        return this.isFoodThere(animal) && ActReach.canAct(animal, this.firstAim);
    }

    /** Returns whether an animal that eats can take its next bite where it stands now. */
    boolean canGoOn(E animal) {
        return this.isFoodThere(animal) && ActReach.canAct(animal, this.mealAim);
    }

    /** Returns whether an animal on four legs must go up on two for the food. */
    boolean isFoodHigh() {
        return false;
    }

    /** Returns the block of the food. */
    abstract BlockPos foodPos();

    /** Feeds the animal one piece of the food, which it can eat where it stands. */
    abstract void eatPiece(E animal);

    /** Forgets the food and ends the walk to it, after a meal that the clip had begun. */
    abstract void leaveFood(E animal);

    @Override
    protected void start(E animal) {
        this.owner.begin();
        this.eater = animal;
        this.hasClipBegun = false;
        this.isSettled = false;
        this.hasHadEnough = false;
        this.spotTime = animal.level().getGameTime();
        this.spot = animal.position();
        this.clipTime = this.spotTime + MealRounds.SETTLE_TICKS;
        BrainUtil.setMemory(animal, MemoryModuleTypeInit.IS_EATING.get(), true);
        animal.ledger().write(Slot.EATING, this.owner, null);
    }

    /** This runs before each tick, the one of a bite included, so no bite feeds from elsewhere. */
    @Override
    protected boolean shouldKeepRunning(E animal) {
        if (animal.isInterrupted() || (!this.hasHadEnough && !this.canGoOn(animal))) {
            return false;
        }
        return !this.hasClipBegun || !this.rounds.isOver(animal.level().getGameTime());
    }

    @Override
    protected void tick(E animal) {
        long now = animal.level().getGameTime();
        if (this.hasClipBegun) {
            this.takeBites(animal, now);
        } else if (this.hasSettled(animal, now)) {
            this.startClip(animal, now);
        }
    }

    private void startClip(E animal, long now) {
        ActionClips.Round round =
                ActionClips.startMeal(animal, this.isFoodHigh(), TICKS_WITHOUT_CLIP);
        DinoAnimationUtils.setAnimationState(animal, "eat", true);
        this.hasClipBegun = true;
        this.rounds.start(now, round.firstTicks(), round.clipTicks());
        NeedLook.takeOver(animal, this.owner, this.foodPos());
    }

    /**
     * Returns whether the clip may start: the animal stood still for a moment, or others hold it
     * back at its food. One that is held back walks on and never stands still, so there its place
     * counts, as at the end of a walk to a feeder ({@link WalkToNearestFeeder}).
     */
    private boolean hasSettled(E animal, long now) {
        if (!animal.standsOrIsInWater()) {
            this.clipTime = now + MealRounds.SETTLE_TICKS;
        }
        if (!animal.position().closerThan(this.spot, WalkToNearestFeeder.STILL_BLOCKS)) {
            this.spot = animal.position();
            this.spotTime = now;
        }
        return now >= this.clipTime || now - this.spotTime >= WalkToNearestFeeder.STILL_TICKS;
    }

    /** A bite that ends the meal is the last one: the others that fell due are lost. */
    private void takeBites(E animal, long now) {
        int due = this.rounds.bitesDue(now);
        for (int taken = 0; taken < due && !this.hasHadEnough; taken++) {
            this.bite(animal, now);
        }
    }

    private void bite(E animal, long now) {
        this.eatPiece(animal);
        if (!DinoNeedsUtils.isHungry(animal) || !this.canGoOn(animal)) {
            this.finish(now);
        }
    }

    /** That was the last piece: no more bites, and the round that runs plays to its end. */
    final void finish(long now) {
        this.hasHadEnough = true;
        this.rounds.finish(now);
    }

    /**
     * Lands the bites that fell due and did not land yet, once: for a meal whose activity is left,
     * in that tick. An animal that is no longer at its food gets none. A run with no clip has
     * earned none, and no run has earned any after its stop.
     */
    private void settle(long now) {
        E animal = this.eater;
        if (animal == null || !this.hasClipBegun || this.isSettled) {
            return;
        }
        this.isSettled = true;
        if (!this.hasHadEnough && this.canGoOn(animal)) {
            this.takeBites(animal, now);
        }
        animal.getEntityData().set(Dinosaur.ACTION_VARIANT, (byte) 0);
    }

    /** A meal whose activity was left has ended already: what the animal does now stays. */
    @Override
    protected void stop(E animal) {
        if (this.owner.releasedAt() < 0) {
            this.end(animal);
        }
        this.eater = null;
    }

    private void end(E animal) {
        if (animal.ledger().owns(Slot.EATING, this.owner, null)) {
            BrainUtil.clearMemory(animal, MemoryModuleTypeInit.IS_EATING.get());
            DinoAnimationUtils.setAnimationState(animal, "eat", false);
            animal.ladderGates().mark();
        }
        if (!this.hasClipBegun) {
            // No clip began, so its way to the food goes on.
            animal.endWalk(this.owner);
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
        animal.getEntityData().set(Dinosaur.ACTION_VARIANT, (byte) 0);
        animal.endLook(this.owner);
        this.leaveFood(animal);
    }
}
