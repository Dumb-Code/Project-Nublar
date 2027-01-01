package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.need;

import java.util.Set;
import net.dumbcode.projectnublar.entity.dinosaur.ActReach;
import net.dumbcode.projectnublar.entity.dinosaur.ActReach.Aim;
import net.dumbcode.projectnublar.entity.dinosaur.CarcassEntity;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.FoodFinds;
import net.dumbcode.projectnublar.entity.dinosaur.ai.NeedWalkNavigation;
import net.dumbcode.projectnublar.entity.dinosaur.behaviour.WriteLedger.Kind;
import net.dumbcode.projectnublar.entity.dinosaur.behaviour.WriteLedger.Owner;
import net.dumbcode.projectnublar.entity.dinosaur.behaviour.WriteLedger.Slot;
import net.dumbcode.projectnublar.registry.MemoryModuleTypeInit;
import net.dumbcode.projectnublar.util.ActionClips;
import net.dumbcode.projectnublar.util.DinoAnimationUtils;
import net.dumbcode.projectnublar.util.DinoNeedsUtils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.behavior.EntityTracker;
import net.minecraft.world.entity.ai.behavior.declarative.MemoryCondition;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.schedule.Activity;
import net.tslat.smartbrainlib.api.core.behaviour.base.ExtendedBehaviour;
import net.tslat.smartbrainlib.library.object.MemoryTest;
import net.tslat.smartbrainlib.util.BrainUtil;
import org.jetbrains.annotations.Nullable;

/**
 * A hungry meat eater walks to the carcass that it found ({@link FoodFinds#carcass}) and eats from
 * it (F2.1): one share of its pool per second, until the animal is full or the meat is gone. An
 * animal of any age eats. A meat eater is an animal whose diet holds an item of {@code
 * minecraft:meat}.
 *
 * <p>After a walk that did not arrive the animal can hunt for a while, and then it takes another
 * carcass first ({@link FoodFinds#carcassFailed}).
 *
 * <p>On land the animal comes to a stand at the carcass before its eat clip starts. When it is full
 * or the carcass is empty, it takes no more, and the round of the clip that runs plays to its end.
 * The clip ends at once when the carcass is taken away or the animal cannot eat it any more from
 * where it stands ({@link ActReach#canAct}), and when a hit or a startle takes its place. After a
 * hit the animal begins a new meal. A brain that does not run in every tick takes the shares that
 * fell due since its last tick, as in the other meals.
 *
 * <p>When the activity of the meal is left, the ledger of the animal ends the walk and the meal in
 * that tick and lands the bites that fell due until then ({@link #settle}). The stop that comes
 * later then changes nothing.
 *
 * @param <E> the animal
 */
public class EatCarcass<E extends Dinosaur> extends ExtendedBehaviour<E> {
    private static final MemoryTest MEMORY_REQUIREMENTS =
            MemoryTest.builder(1).hasMemory(MemoryModuleTypeInit.IS_HUNGRY.get());

    /** The ticks from the start of the eat clip to the first bite, and from one to the next. */
    private static final int BITE_TICKS = 20;

    /** Both lengths of a round for a model with no eat clip, as for the other meals. */
    private static final int TICKS_WITHOUT_CLIP = 60;

    /**
     * The ticks at the carcass before the clip starts, as for the other meals ({@code MealRounds},
     * which this package cannot name without a package cycle). They also keep two meals so far
     * apart that a client sees the end of the first one.
     */
    private static final int SETTLE_TICKS = 3;

    /**
     * Eating reach, squared: 2 blocks from body to body (start value). With less, a Tyrannosaurus
     * cannot reach a newborn's carcass from every side.
     */
    private static final double REACH_SQR = 4.0;

    /**
     * A walk that takes longer has failed (start value). A carcass 20 blocks away takes about 150
     * ticks at the base speed of the species.
     */
    private static final int WALK_LIMIT_TICKS = 400;

    /**
     * The least ticks between two walks to the same carcass (start value). Vanilla's walk ends by
     * itself after a while, also when the way is open, and each new one is a path search.
     */
    private static final int NEXT_WALK_TICKS = 20;

    private final Owner owner;

    /** The carcass of this run; null while none runs. */
    private @Nullable CarcassEntity carcass;

    /** Where {@link #carcass} is, and the reach to it; null before the first carcass. */
    private @Nullable Aim aim;

    private long walkEndTime;
    private long nextWalkTime;

    /** The animal reached the carcass and has not left it: it settles there, or it eats. */
    private boolean atCarcass;

    /** The animal of the run, from its start to its stop; null while none runs. */
    private @Nullable E eater;

    /** The clip has begun since the animal reached the carcass. */
    private boolean hasClipBegun;

    /** What this run has earned is given. */
    private boolean isSettled;

    /** The game time at which the eat clip starts if the animal is ready for it until then. */
    private long clipTime;

    /** The ticks of each round of the eat clip after the first. */
    private int clipTicks;

    /** The game time at which the round of the eat clip that runs is over. */
    private long roundEndTime;

    private long nextBiteTime;

    /**
     * Creates the behaviour of one animal.
     *
     * @param home the activity that it belongs to
     */
    public EatCarcass(Activity home) {
        this.owner = new Owner(home, Kind.MEAL, this::settle);
        // It ends by shouldKeepRunning, however long the meal takes.
        this.noTimeout();
    }

    @Override
    public Set<MemoryCondition<?, ?>> getMemoryRequirements() {
        return MEMORY_REQUIREMENTS;
    }

    @Override
    protected boolean checkExtraStartConditions(ServerLevel level, E animal) {
        // As with the walks to food and water: a tired swimmer goes to its bank first, and a walk
        // to food or water ends first.
        if (animal.seeksBank()
                || animal.isInterrupted()
                || NeedWalkNavigation.isOnNeedWalk(animal)) {
            return false;
        }
        this.carcass = animal.foodFinds().carcass(level, level.getGameTime());
        return this.carcass != null;
    }

    @Override
    protected void start(E animal) {
        this.owner.begin();
        animal.foodFinds().setOnItsWay(true);
        this.eater = animal;
        this.hasClipBegun = false;
        this.isSettled = false;
        this.atCarcass = false;
        this.aim = aimOf(this.carcass);
        this.walkEndTime = animal.level().getGameTime() + WALK_LIMIT_TICKS;
        if (!ActReach.canAct(animal, this.aim)) {
            this.startWalk(animal);
        }
    }

    /**
     * Goes on while the animal is hungry and eats meat, the carcass is usable, and a walk to it can
     * still arrive. A meal ends with a round of its clip, or at a hit or a startle. These do not
     * end the walk to the carcass.
     */
    @Override
    protected boolean shouldKeepRunning(E animal) {
        if (this.atCarcass && animal.isInterrupted()) {
            return false;
        }
        if (this.hasClipBegun && animal.eatsMeat() && !isTakenAway(this.carcass)) {
            return this.canEat(animal) || animal.level().getGameTime() < this.roundEndTime;
        }
        return this.canEat(animal) && !this.walkFailed(animal);
    }

    @Override
    protected void tick(E animal) {
        long now = animal.level().getGameTime();
        // Something can push the carcass.
        this.aim = this.aim.at(this.carcass.position());
        if (!ActReach.canAct(animal, this.aim)) {
            if (this.atCarcass) {
                // Something pushed the animal or the carcass away.
                this.leaveCarcass(animal);
                if (this.canEat(animal)) {
                    this.walkEndTime = now + WALK_LIMIT_TICKS;
                    this.startWalk(animal);
                }
            } else if (now >= this.nextWalkTime
                    && !BrainUtil.hasMemory(animal, MemoryModuleType.WALK_TARGET)) {
                this.startWalk(animal);
            }
            return;
        }
        if (!this.atCarcass) {
            this.arrive(animal, now);
        }
        if (this.hasClipBegun) {
            this.eat(animal, now);
            return;
        }
        if (!animal.standsOrIsInWater()) {
            this.clipTime = now + SETTLE_TICKS;
        }
        if (now >= this.clipTime) {
            this.startEating(animal, now);
        } else {
            this.holdPlace(animal);
        }
    }

    /**
     * Lands the bites that fell due and did not land yet, once: for a meal whose activity is left,
     * in that tick. An animal that is no longer at its carcass gets none. A run with no clip has
     * earned none, and no run has earned any after its stop.
     */
    private void settle(long now) {
        E animal = this.eater;
        if (animal == null || !this.hasClipBegun || this.isSettled) {
            return;
        }
        this.isSettled = true;
        if (ActReach.canAct(animal, this.aim.at(this.carcass.position()))) {
            this.takeShares(animal, now);
        }
        animal.getEntityData().set(Dinosaur.ACTION_VARIANT, (byte) 0);
    }

    /** A run whose activity was left has ended already: what the animal does now stays. */
    @Override
    protected void stop(E animal) {
        if (this.owner.releasedAt() < 0) {
            if (this.walkFailed(animal)) {
                animal.foodFinds().carcassFailed(this.carcass, animal.level().getGameTime());
            }
            this.leaveCarcass(animal);
            animal.endWalk(this.owner);
            animal.endLook(this.owner);
        }
        animal.foodFinds().setOnItsWay(false);
        this.atCarcass = false;
        this.eater = null;
        this.carcass = null;
    }

    /** A data pack reload can take the meat out of the diet in the middle of a meal. */
    private boolean canEat(E animal) {
        return animal.foodFinds().isUsableCarcass(this.carcass)
                && animal.eatsMeat()
                && DinoNeedsUtils.isHungry(animal);
    }

    /**
     * Whether the walk to a carcass that the animal still wants failed: another behaviour sent the
     * animal elsewhere, its last path ended and could not reach the carcass, or it took too long. A
     * walk whose activity was left has not failed.
     */
    private boolean walkFailed(E animal) {
        if (this.atCarcass
                || this.owner.releasedAt() >= 0
                || !this.canEat(animal)
                || ActReach.canAct(animal, this.aim)) {
            return false;
        }
        WalkTarget target = BrainUtil.getMemory(animal, MemoryModuleType.WALK_TARGET);
        boolean isFailed =
                target == null
                        ? BrainUtil.hasMemory(animal, MemoryModuleType.CANT_REACH_WALK_TARGET_SINCE)
                        : !animal.ledger().owns(Slot.WALK, this.owner, target);
        return isFailed || animal.level().getGameTime() > this.walkEndTime;
    }

    private void startWalk(E animal) {
        this.nextWalkTime = animal.level().getGameTime() + NEXT_WALK_TICKS;
        animal.setWalk(this.owner, this.walkTo(animal, 0));
        animal.aimWalkAt(this.aim);
        animal.setLook(this.owner, new EntityTracker(this.carcass, false));
    }

    private WalkTarget walkTo(E animal, int closeEnough) {
        return new WalkTarget(this.carcass, animal.paceModifier(Dinosaur.STROLL), closeEnough);
    }

    /** How far away the carcass is, in steps along the axes. */
    private int steps(E animal) {
        return this.carcass.blockPosition().distManhattan(animal.blockPosition());
    }

    private void arrive(E animal, long now) {
        this.atCarcass = true;
        this.clipTime = now + SETTLE_TICKS;
        animal.setLook(this.owner, new EntityTracker(this.carcass, false));
        // As the other meals: no hunt starts while the animal eats.
        BrainUtil.setMemory(animal, MemoryModuleTypeInit.IS_EATING.get(), true);
        animal.ledger().write(Slot.EATING, this.owner, null);
    }

    /**
     * Until the clip starts, a walk to the carcass that is over where the animal stands takes the
     * place of any other, as at a feeder. So the animal comes to a stand, and its parent does not
     * draw it off before it eats.
     */
    private void holdPlace(E animal) {
        animal.setWalk(this.owner, this.walkTo(animal, this.steps(animal)));
    }

    private void startEating(E animal, long now) {
        // Also a walk of another behaviour: while it eats, the animal has no walk.
        BrainUtil.clearMemory(animal, MemoryModuleType.WALK_TARGET);
        this.nextBiteTime = now + BITE_TICKS;
        // The clip before the state: then both reach a client in one packet.
        ActionClips.Round round = ActionClips.startMeal(animal, TICKS_WITHOUT_CLIP);
        DinoAnimationUtils.setAnimationState(animal, "eat", true);
        this.hasClipBegun = true;
        this.roundEndTime = now + round.firstTicks();
        this.clipTicks = round.clipTicks();
    }

    /** With enough, or with no meat left, no new round begins. */
    private void eat(E animal, long now) {
        // A tick after the end of a round is in the next one: else the meal would have ended.
        while (now > this.roundEndTime) {
            this.roundEndTime += this.clipTicks;
        }
        this.takeShares(animal, now);
        // After the bite: the last one can come in the last tick of a round.
        if (now >= this.roundEndTime && this.canEat(animal)) {
            this.roundEndTime += this.clipTicks;
        }
    }

    /**
     * Takes each share that fell due, one after the other. With enough, or with no meat left, it
     * takes none.
     */
    private void takeShares(E animal, long now) {
        while (now >= this.nextBiteTime) {
            this.nextBiteTime += BITE_TICKS;
            if (this.canEat(animal)) {
                DinoNeedsUtils.feedAmount(animal, this.carcass.takeShare());
            }
        }
    }

    /** Ends the meal, if there is one. */
    private void leaveCarcass(E animal) {
        if (this.atCarcass && animal.ledger().owns(Slot.EATING, this.owner, null)) {
            BrainUtil.clearMemory(animal, MemoryModuleTypeInit.IS_EATING.get());
            DinoAnimationUtils.setAnimationState(animal, "eat", false);
            animal.ladderGates().mark();
        }
        if (this.hasClipBegun) {
            animal.getEntityData().set(Dinosaur.ACTION_VARIANT, (byte) 0);
        }
        this.atCarcass = false;
        this.hasClipBegun = false;
    }

    /**
     * Whether the carcass went with its meat. One that is eaten up drops its bones and goes too.
     */
    private static boolean isTakenAway(CarcassEntity carcass) {
        return carcass.isRemoved() && carcass.stagesLeft() > 0;
    }

    /**
     * Returns whether the animal can eat from a carcass where it is ({@link ActReach#canAct}). It
     * makes a new aim on every call.
     */
    public static boolean inReach(Dinosaur animal, CarcassEntity carcass) {
        return ActReach.canAct(animal, aimOf(carcass));
    }

    private static Aim aimOf(CarcassEntity carcass) {
        return new Aim(
                carcass.position(),
                (animal, feet) ->
                        animal.bodyBox()
                                        .makeBoundingBox(feet)
                                        .distanceToSqr(carcass.getBoundingBox())
                                <= REACH_SQR,
                ActReach.HALF_ANGLE);
    }
}
