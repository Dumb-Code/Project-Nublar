package net.dumbcode.projectnublar.entity.dinosaur.ai.task;

import java.util.List;
import java.util.Set;
import net.dumbcode.projectnublar.api.dinosaur.PlantFood;
import net.dumbcode.projectnublar.entity.dinosaur.ActReach;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.LabHatchling;
import net.dumbcode.projectnublar.entity.dinosaur.ai.NeedWalkNavigation;
import net.dumbcode.projectnublar.entity.dinosaur.ai.SearchControl;
import net.dumbcode.projectnublar.registry.MemoryModuleTypeInit;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.behavior.declarative.MemoryCondition;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.level.levelgen.Heightmap;
import net.tslat.smartbrainlib.api.core.behaviour.base.ExtendedBehaviour;
import net.tslat.smartbrainlib.library.object.MemoryTest;
import net.tslat.smartbrainlib.util.BrainUtil;
import org.jetbrains.annotations.Nullable;

/**
 * A hungry plant eater that knows no food item and no feeder with its food looks for a plant that
 * its head reaches, and walks to it ({@link GrazePlant} eats it). It looks in a few random columns
 * each {@value #SCAN_TICKS} ticks ({@link GrazeScan}), so it does not find each plant at once. A
 * plant that it cannot get to is no goal for a while ({@link
 * net.dumbcode.projectnublar.entity.dinosaur.ai.FailedGoals}).
 *
 * <p>No animal claims a plant: two can walk to the same one, and the second finds it gone and looks
 * again.
 *
 * <p>Cost: at most {@link GrazeScan#MOST_READS} block reads for each look, and one path search for
 * each walk. All animals of a level share the reads of one tick ({@link GrazeReads}).
 *
 * @param <E> the animal
 */
public class WalkToPlant<E extends Dinosaur> extends ExtendedBehaviour<E> {
    /** Food on the ground and feeders come before plants, and no animal grazes on a hunt. */
    static final MemoryTest MEMORY_REQUIREMENTS =
            MemoryTest.builder(4)
                    .hasMemory(MemoryModuleTypeInit.IS_HUNGRY.get())
                    .noMemory(MemoryModuleTypeInit.HUNTING.get())
                    .noMemory(MemoryModuleType.NEAREST_VISIBLE_WANTED_ITEM)
                    .noMemory(MemoryModuleTypeInit.HAS_FOUND_FEEDER.get());

    /** The ticks from one look for a plant to the next. */
    private static final int SCAN_TICKS = 40;

    /**
     * The walks to one plant before the animal gives it up (start value). Vanilla ends a walk by
     * itself after 150 ticks or more, and a slow animal needs longer for the farthest plant.
     */
    private static final int MOST_WALKS = 3;

    /** The walk behaviour pauses for up to 39 ticks before it begins the next walk. */
    private static final int MOST_IDLE_TICKS = 40;

    private static final float WALK_SPEED = 1F;

    private final GrazePlant<E> meal;
    private final WalkTry walkTry = new WalkTry();

    /** The time for a look has come, and the level had no room for it yet. */
    private boolean isLookDue;

    private @Nullable BlockPos plant;
    private @Nullable WalkTarget walk;
    private int walks;

    /** The ticks in a row in which its walk has had no path. */
    private int idleTicks;

    /**
     * Makes the walk to the plants of a meal.
     *
     * @param meal the meal of the same animal
     */
    public WalkToPlant(GrazePlant<E> meal) {
        this.meal = meal;
        // It ends by shouldKeepRunning, however long the walk takes.
        this.noTimeout();
    }

    @Override
    public Set<MemoryCondition<?, ?>> getMemoryRequirements() {
        return MEMORY_REQUIREMENTS;
    }

    /**
     * Looks for a plant when it is time for one, and starts only with a plant. An animal in flight
     * looks for none, and neither does one that is on its way to water or rides ({@link
     * WalkTry#mayWalk}).
     */
    @Override
    protected boolean checkExtraStartConditions(ServerLevel level, E animal) {
        if (BrainUtil.hasMemory(animal, MemoryModuleType.IS_PANICKING)
                || !this.walkTry.mayWalk(animal)) {
            return false;
        }
        long now = level.getGameTime();
        // A tick of its own for each animal of a herd.
        this.isLookDue |= Math.floorMod(now + animal.getId(), SCAN_TICKS) == 0;
        if (!this.isLookDue || GrazeScan.foodsOf(animal).isEmpty()) {
            return false;
        }
        GrazeReads reads = GrazeReads.of(level);
        if (!reads.hasRoom(now, GrazeScan.MOST_READS)) {
            return false;
        }
        this.isLookDue = false;
        return this.look(level, animal, reads);
    }

    /**
     * Takes the first plant in the columns of any kind that counts now. In one column its first
     * choice comes first. So an animal that got nothing for a while eats low plants, however many
     * leaves it sees behind a fence.
     */
    private boolean look(ServerLevel level, E animal, GrazeReads reads) {
        long now = level.getGameTime();
        GrazeScan scan =
                new GrazeScan(
                        level,
                        reads,
                        GrazeScan.MOST_READS,
                        place ->
                                !animal.failedGoals().isFailedPlant(place, now)
                                        && LabHatchling.mayGoTo(
                                                animal, place.getX() + 0.5, place.getZ() + 0.5));
        List<PlantFood> foods = GrazeScan.foodsOf(animal);
        for (long column : GrazeScan.randomColumns(animal.blockPosition(), animal.getRandom())) {
            for (PlantFood food : foods) {
                if (food.afterEmptyScans() <= this.meal.emptyScans()) {
                    this.plant = findPlant(level, animal, scan, food, column);
                    if (this.plant != null) {
                        this.meal.aimAt(animal, food, this.plant);
                        return true;
                    }
                }
            }
        }
        this.meal.countEmptyScan();
        return false;
    }

    private static @Nullable BlockPos findPlant(
            ServerLevel level, Dinosaur animal, GrazeScan scan, PlantFood food, long column) {
        return scan.inColumn(
                state -> state.is(food.blocks()),
                GrazeScan.Band.of(food, animal.getY(), animal.getGrowthFraction()),
                column,
                (x, z) -> level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1);
    }

    @Override
    protected void start(E animal) {
        this.walks = 0;
        if (!this.meal.canBegin(animal)) {
            this.walk(animal);
        }
    }

    /** The walk goes to the block beside the plant, on the ground on which the animal stands. */
    private void walk(E animal) {
        this.walks++;
        this.idleTicks = 0;
        BlockPos spot =
                WalkToNearestFeeder.standingSpot(this.plant, animal).atY(animal.getBlockY());
        // TODO(W17, second half): always 0. A walk that is over where it stands only turns it.
        int closeEnough =
                ActReach.needsTurnOnly(animal, this.meal.firstAim())
                        ? spot.distManhattan(animal.blockPosition())
                        : 0;
        this.walk = new WalkTarget(spot, WALK_SPEED, closeEnough);
        this.walkTry.walk(animal, this.plant, this.walk);
        NeedWalkNavigation.name(animal, spot);
    }

    /**
     * Ends as soon as the animal can eat the plant or the plant is gone, and when the animal is
     * fed, sees food on the ground or a feeder, or goes to something else. When its walk is over
     * and it cannot eat the plant from there, it tries again, but not with no way to it.
     */
    @Override
    protected boolean shouldKeepRunning(E animal) {
        if (!this.hasRequiredMemories(animal)
                || !this.meal.isFoodThere(animal)
                || ActReach.canAct(animal, this.meal.firstAim())) {
            return false;
        }
        WalkTarget now = BrainUtil.getMemory(animal, MemoryModuleType.WALK_TARGET);
        if (now != null) {
            if (now != this.walk || !this.isWalkOver(animal)) {
                return now == this.walk;
            }
            BrainUtil.clearMemory(animal, MemoryModuleType.WALK_TARGET);
        }
        this.walkTry.note(animal);
        return !this.hasTriedEnough(animal) && this.walkTry.mayWalk(animal);
    }

    /**
     * Returns whether nothing will end the walk any more. The walk behaviour begins no walk to the
     * block on which the animal stands, and none with no path at all, but it leaves their walk
     * target: the animal would stand there for ever.
     */
    private boolean isWalkOver(E animal) {
        if (animal.getNavigation().isInProgress()
                || ActReach.needsTurnOnly(animal, this.meal.firstAim())) {
            return false;
        }
        BlockPos spot = this.walk.getTarget().currentBlockPosition();
        return spot.equals(animal.blockPosition()) || this.idleTicks > MOST_IDLE_TICKS;
    }

    private boolean hasTriedEnough(E animal) {
        return (this.walks >= MOST_WALKS || this.walkTry.hasFailed(animal, this.plant))
                && !ActReach.needsTurnOnly(animal, this.meal.firstAim());
    }

    @Override
    protected void tick(E animal) {
        if (!BrainUtil.hasMemory(animal, MemoryModuleType.WALK_TARGET)) {
            this.walk(animal);
        } else if (animal.getNavigation().isInProgress() || SearchControl.isRefused(animal)) {
            // A search that is refused for now runs in one of the next ticks.
            this.idleTicks = 0;
        } else {
            this.idleTicks++;
        }
    }

    @Override
    protected void stop(E animal) {
        WalkTarget now = BrainUtil.getMemory(animal, MemoryModuleType.WALK_TARGET);
        if (now == this.walk) {
            BrainUtil.clearMemory(animal, MemoryModuleType.WALK_TARGET);
        }
        if (!this.meal.canBegin(animal)) {
            if (now == null && this.meal.isFoodThere(animal) && this.hasTriedEnough(animal)) {
                animal.failedGoals().addPlant(this.plant, animal.level().getGameTime());
                this.meal.countEmptyScan();
            }
            this.meal.forgetPlant(animal);
        }
        this.walk = null;
        this.plant = null;
    }
}
