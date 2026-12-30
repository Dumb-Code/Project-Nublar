package net.dumbcode.projectnublar.entity.dinosaur.ai.task;

import java.util.Set;
import net.dumbcode.projectnublar.api.dinosaur.PlantFood;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.FoodWay;
import net.dumbcode.projectnublar.util.DinoNeedsUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.behavior.BlockPosTracker;
import net.minecraft.world.entity.ai.behavior.declarative.MemoryCondition;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.Vec3;
import net.tslat.smartbrainlib.util.BrainUtil;
import org.jetbrains.annotations.Nullable;

/**
 * A hungry plant eater eats a plant that {@link WalkToPlant} found, one block with each bite
 * ({@link RoundMeal}). From where it stands it goes on with the next plant in its reach, and when
 * there is none it ends its meal with the round of the clip that runs.
 *
 * <p>The plant is gone after the bite, and a grass block is dirt. With the game rule {@code
 * mob_griefing} off the plant stays, and the animal eats on from it. This is what a sheep does
 * ({@link net.minecraft.world.entity.ai.goal.EatBlockGoal}). No plant gives a drop.
 *
 * @param <E> the animal
 */
public class GrazePlant<E extends Dinosaur> extends RoundMeal<E> {
    /** What the animal eats, or null for no plant. */
    private @Nullable PlantFood food;

    /** The plant that it eats, or the one that it ate last while it {@link #seeksNext}. */
    private @Nullable BlockPos plant;

    /** The plant is eaten, and the animal has not looked for the next one yet. */
    private boolean seeksNext;

    /** The game time of the bite that ate the last plant. */
    private long eatenAt;

    /** The looks since the last bite of a first choice that gave the animal nothing. */
    private int emptyScans;

    @Override
    public Set<MemoryCondition<?, ?>> getMemoryRequirements() {
        return WalkToPlant.MEMORY_REQUIREMENTS;
    }

    /** Sets the plant that the animal goes to and eats next, and lets it look there. */
    void aimAt(E animal, PlantFood food, BlockPos plant) {
        this.food = food;
        this.plant = plant;
        this.seeksNext = false;
        BrainUtil.setMemory(animal, MemoryModuleType.LOOK_TARGET, new BlockPosTracker(plant));
    }

    /**
     * Returns how many looks in a row gave the animal nothing. Only a bite of its first choice sets
     * them back, because it can see leaves behind a fence all the time.
     */
    int emptyScans() {
        return this.emptyScans;
    }

    /** Counts a look that found no plant, or a plant that the animal could not get to. */
    void countEmptyScan() {
        this.emptyScans++;
    }

    /** Forgets the plant, and the look at it ends. */
    void forgetPlant(E animal) {
        NeedLook.end(animal, this.plant);
        this.food = null;
        this.plant = null;
        this.seeksNext = false;
    }

    /**
     * Returns whether the plant still stands: another animal can eat it first. One in a chunk that
     * is not loaded counts as gone. There must be a plant.
     */
    boolean isPlantThere(E animal) {
        return animal.level().isLoaded(this.plant)
                && animal.level().getBlockState(this.plant).is(this.food.blocks());
    }

    /** Returns whether the place of the plant is in eating reach. There must be a plant. */
    boolean isInReach(E animal) {
        return isInReach(animal, 0);
    }

    private boolean isInReach(E animal, double slack) {
        return isNear(animal, this.plant, slack)
                && GrazeScan.Band.of(this.food, animal.getY(), animal.getGrowthFraction())
                        .holds(this.plant.getY())
                && FoodWay.isFreeToBlock(animal, this.plant);
    }

    /** Whether the column of a plant is as near to the body as a feeder must be. */
    private static boolean isNear(Dinosaur animal, BlockPos plant, double slack) {
        double reach = EatFromMeatFeeder.reachBlocks(animal) + slack;
        Vec3 column = new Vec3(plant.getX() + 0.5, animal.getY(), plant.getZ() + 0.5);
        return animal.bodyBoxInWorld().distanceToSqr(column) <= reach * reach;
    }

    /** Forgets a plant that is gone, and one that the animal has moved away from. */
    @Override
    protected boolean checkExtraStartConditions(ServerLevel level, E animal) {
        if (this.plant == null || animal.isInterrupted()) {
            return false;
        }
        if (this.isFoodInReach(animal, 0)) {
            return true;
        }
        this.forgetPlant(animal);
        return false;
    }

    /** Food whose reach does not begin at the ground hangs on a tree. */
    @Override
    boolean isFoodHigh() {
        return this.food != null && this.food.reachBlocks().minInclusive() > 0;
    }

    @Override
    BlockPos foodPos() {
        return this.plant;
    }

    /** The look for the next plant does not end the meal. */
    @Override
    boolean isFoodInReach(E animal, double slack) {
        return this.seeksNext || this.isInReach(animal, slack) && this.isPlantThere(animal);
    }

    @Override
    void eatPiece(E animal) {
        if (this.seeksNext) {
            // Too many animals look for plants now: it eats nothing before it has its next plant.
            return;
        }
        DinoNeedsUtils.feedAmount(animal, this.food.points());
        if (this.food.afterEmptyScans() == 0) {
            this.emptyScans = 0;
        }
        ServerLevel level = (ServerLevel) animal.level();
        if (level.getGameRules().get(GameRules.MOB_GRIEFING)) {
            takeAway(level, animal, this.plant);
            this.seeksNext = true;
            this.eatenAt = level.getGameTime();
        }
    }

    /** As {@link net.minecraft.world.entity.ai.goal.EatBlockGoal} does it. */
    private static void takeAway(ServerLevel level, Dinosaur animal, BlockPos plant) {
        if (level.getBlockState(plant).is(Blocks.GRASS_BLOCK)) {
            level.levelEvent(
                    LevelEvent.PARTICLES_DESTROY_BLOCK,
                    plant,
                    Block.getId(Blocks.GRASS_BLOCK.defaultBlockState()));
            level.setBlock(plant, Blocks.DIRT.defaultBlockState(), Block.UPDATE_CLIENTS);
        } else {
            level.destroyBlock(plant, false, animal);
        }
    }

    /**
     * Until the clip starts, a walk that is over where the animal stands takes the place of any
     * other, as at a feeder. While it eats, it has no walk at all.
     */
    @Override
    protected void tick(E animal) {
        if (this.seeksNext && DinoNeedsUtils.isHungry(animal)) {
            this.seekNext((ServerLevel) animal.level(), animal);
        }
        super.tick(animal);
        if (animal.isEating()) {
            BrainUtil.clearMemory(animal, MemoryModuleType.WALK_TARGET);
        } else {
            BrainUtil.setMemory(
                    animal,
                    MemoryModuleType.WALK_TARGET,
                    new WalkTarget(animal.blockPosition(), 1F, 0));
        }
    }

    private void seekNext(ServerLevel level, E animal) {
        long now = level.getGameTime();
        GrazeReads reads = GrazeReads.of(level);
        if (!reads.hasRoom(now, GrazeScan.MOST_NEXT_READS)) {
            return;
        }
        this.seeksNext = false;
        GrazeScan scan =
                new GrazeScan(
                        level,
                        reads,
                        GrazeScan.MOST_NEXT_READS,
                        place ->
                                isNear(animal, place, 0)
                                        && !animal.failedGoals().isFailedPlant(place, now));
        BlockPos next =
                scan.nextTo(
                        state -> state.is(this.food.blocks()),
                        GrazeScan.Band.of(this.food, animal.getY(), animal.getGrowthFraction()),
                        this.plant,
                        place -> FoodWay.isFreeToBlock(animal, place));
        if (next == null) {
            // The meal ends with the round of its last bite, not with an empty one after it.
            this.finish(this.eatenAt);
        } else {
            this.aimAt(animal, this.food, next);
        }
    }

    /** The plant goes too when no clip began: the animal looks for one again. */
    @Override
    protected void stop(E animal) {
        super.stop(animal);
        this.forgetPlant(animal);
        BrainUtil.clearMemory(animal, MemoryModuleType.WALK_TARGET);
    }

    @Override
    void leaveFood(E animal) {
        this.forgetPlant(animal);
    }
}
