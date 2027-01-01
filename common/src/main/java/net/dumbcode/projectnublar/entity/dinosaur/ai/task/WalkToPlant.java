package net.dumbcode.projectnublar.entity.dinosaur.ai.task;

import java.util.Set;
import net.dumbcode.projectnublar.entity.dinosaur.ActReach;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.FoodFinds;
import net.dumbcode.projectnublar.entity.dinosaur.FoodFinds.PlantFind;
import net.dumbcode.projectnublar.entity.dinosaur.ai.SearchControl;
import net.dumbcode.projectnublar.entity.dinosaur.behaviour.WriteLedger.Owner;
import net.dumbcode.projectnublar.registry.MemoryModuleTypeInit;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.behavior.declarative.MemoryCondition;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.tslat.smartbrainlib.api.core.behaviour.base.ExtendedBehaviour;
import net.tslat.smartbrainlib.library.object.MemoryTest;
import net.tslat.smartbrainlib.util.BrainUtil;
import org.jetbrains.annotations.Nullable;

/**
 * A hungry plant eater with no usable food item and no usable feeder walks to the plant that it
 * found ({@link FoodFinds#plant}), and {@link GrazePlant} eats it. A plant that it cannot get to is
 * no goal for a while ({@link net.dumbcode.projectnublar.entity.dinosaur.ai.FailedGoals}).
 *
 * <p>No animal claims a plant: two can walk to the same one, and the second finds it gone and looks
 * again.
 *
 * <p>Cost: one path search for each walk.
 *
 * @param <E> the animal
 */
public class WalkToPlant<E extends Dinosaur> extends ExtendedBehaviour<E> {
    /** No animal grazes on a hunt. What else comes before plants is asked of its finds. */
    static final MemoryTest MEMORY_REQUIREMENTS =
            MemoryTest.builder(2)
                    .hasMemory(MemoryModuleTypeInit.IS_HUNGRY.get())
                    .noMemory(MemoryModuleTypeInit.HUNTING.get());

    /**
     * The walks to one plant before the animal gives it up (start value). Vanilla ends a walk by
     * itself after 150 ticks or more, and a slow animal needs longer for the farthest plant.
     */
    private static final int MOST_WALKS = 3;

    /** The walk behaviour pauses for up to 39 ticks before it begins the next walk. */
    private static final int MOST_IDLE_TICKS = 40;

    private final GrazePlant<E> meal;
    private final Owner owner;
    private final WalkTry walkTry;

    /** The plant of this run; null while none runs. */
    private @Nullable PlantFind find;

    private @Nullable WalkTarget walk;
    private int walks;

    /** The game time at which it took the plant as its goal. */
    private long startedAt;

    /** The ticks in a row in which its walk has had no path. */
    private int idleTicks;

    /**
     * Makes the walk to the plants of a meal.
     *
     * @param meal the meal of the same animal, which looks at its plant from the start of the walk
     * @param owner whose the walk is
     */
    public WalkToPlant(GrazePlant<E> meal, Owner owner) {
        this.meal = meal;
        this.owner = owner;
        this.walkTry = new WalkTry(owner);
        // It ends by shouldKeepRunning, however long the walk takes.
        this.noTimeout();
    }

    @Override
    public Set<MemoryCondition<?, ?>> getMemoryRequirements() {
        return MEMORY_REQUIREMENTS;
    }

    /**
     * Starts only for a plant that is usable now. An animal in flight walks to none, and neither
     * does one that is down, is on its way to water or rides ({@link WalkTry#mayWalk}).
     */
    @Override
    protected boolean checkExtraStartConditions(ServerLevel level, E animal) {
        if (BrainUtil.hasMemory(animal, MemoryModuleType.IS_PANICKING)
                || !this.walkTry.mayWalk(animal)) {
            return false;
        }
        this.find = animal.foodFinds().plant(level, level.getGameTime());
        return this.find != null;
    }

    @Override
    protected void start(E animal) {
        this.owner.begin();
        animal.foodFinds().setOnItsWay(true);
        this.walks = 0;
        this.startedAt = animal.level().getGameTime();
        this.meal.aimAt(animal, this.find.food(), this.find.pos());
        if (!this.meal.canBegin(animal)) {
            this.walk(animal);
        }
    }

    /** The walk goes to the block beside the plant, on the ground on which the animal stands. */
    private void walk(E animal) {
        this.walks++;
        this.idleTicks = 0;
        BlockPos plant = this.find.pos();
        BlockPos spot = WalkToNearestFeeder.standingSpot(plant, animal).atY(animal.getBlockY());
        this.walk = new WalkTarget(spot, animal.paceModifier(Dinosaur.STROLL), 0);
        this.walkTry.walk(animal, plant, this.walk, this.meal.firstAim());
    }

    /**
     * Ends as soon as the animal can eat the plant or the plant is no longer usable, and when the
     * animal is fed, knows a usable item or feeder, or goes to something else. When its walk is
     * over and it cannot eat the plant from there, it goes on for the next try, but not with no way
     * to it. {@link #tick} keeps the record of the walk.
     */
    @Override
    protected boolean shouldKeepRunning(E animal) {
        ServerLevel level = (ServerLevel) animal.level();
        long now = level.getGameTime();
        FoodFinds finds = animal.foodFinds();
        if (!this.hasRequiredMemories(animal)
                || !finds.mayGraze(level, now)
                || !finds.isUsablePlant(level, this.find, now)
                || ActReach.canAct(animal, this.meal.firstAim())) {
            return false;
        }
        WalkTarget walkNow = BrainUtil.getMemory(animal, MemoryModuleType.WALK_TARGET);
        return walkNow == null
                ? !this.hasTriedEnough(animal) && this.walkTry.mayWalk(animal)
                : walkNow == this.walk;
    }

    private boolean hasTriedEnough(E animal) {
        return this.walks >= MOST_WALKS || this.walkTry.hasFailed(animal, this.find.pos());
    }

    /**
     * Begins the next walk when the last one is over. It ends a walk that nothing will end any
     * more: the walk behaviour begins none with no path at all, but it leaves the walk target, and
     * the animal would stand there for ever.
     */
    @Override
    protected void tick(E animal) {
        if (!BrainUtil.hasMemory(animal, MemoryModuleType.WALK_TARGET)) {
            this.walk(animal);
            return;
        }
        this.walkTry.note(animal);
        if (animal.getNavigation().isInProgress() || SearchControl.isRefused(animal)) {
            // A search that is refused for now runs in one of the next ticks.
            this.idleTicks = 0;
            return;
        }
        this.idleTicks++;
        if (this.idleTicks > MOST_IDLE_TICKS) {
            animal.endWalk(this.owner);
        }
    }

    /**
     * A walk whose activity was left has not failed: the plant stays a goal. One with no way has.
     * When the animal has another walk by now, there is no next try, so a walk that ended with no
     * path has failed too: a young follows its adult again in the next tick, before this stop.
     */
    @Override
    protected void stop(E animal) {
        boolean hasFailed =
                BrainUtil.hasMemory(animal, MemoryModuleType.WALK_TARGET)
                        ? this.idleTicks > MOST_IDLE_TICKS
                                || this.walkTry.hasFailed(animal, this.find.pos())
                        : this.hasTriedEnough(animal);
        animal.endWalk(this.owner);
        animal.foodFinds().setOnItsWay(false);
        if (!this.meal.canBegin(animal)) {
            if (hasFailed && this.owner.releasedAt() < 0 && this.meal.isFoodThere(animal)) {
                long now = animal.level().getGameTime();
                animal.foodFinds().plantFailed(this.find.pos(), now - this.startedAt, now);
            }
            this.meal.forgetPlant(animal);
        }
        this.walk = null;
        this.find = null;
    }
}
