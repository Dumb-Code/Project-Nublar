package net.dumbcode.projectnublar.entity.dinosaur.ai.task;

import java.util.List;
import net.dumbcode.projectnublar.api.dinosaur.PlantFood;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.util.DinoNeedsUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The little food that a plant eater gets all the time where it stands on or beside a plant of its
 * diet: {@value #SHARE} of its bar each {@value #PERIOD_TICKS} ticks. The plant stays. In a day
 * that is 40 percent of the bar, and an animal loses 50 percent, so it gets hungry later.
 *
 * <p>One object per animal, for the server's game thread. It is not saved.
 */
public final class StandingGraze {
    /** The ticks from one bite to the next. A guess. */
    private static final int PERIOD_TICKS = 600;

    /** The part of the whole bar that a bite gives. */
    private static final float SHARE = 0.01F;

    /** The blocks at the feet and below them, for five columns, and some to spare. */
    private static final int MOST_READS = 12;

    /** The time for a bite has come, and the level had no room for the look yet. */
    private boolean isDue;

    /** One tick of an animal on the server. */
    public void tick(ServerLevel level, Dinosaur animal) {
        long now = level.getGameTime();
        // A tick of its own for each animal of a herd.
        this.isDue |= Math.floorMod(now + animal.getId(), PERIOD_TICKS) == 0;
        if (!this.isDue) {
            return;
        }
        List<PlantFood> foods = GrazeScan.foodsOf(animal);
        if (foods.isEmpty() || !animal.stoodInLastTick() || DinoNeedsUtils.isHungerFull(animal)) {
            this.isDue = false;
            return;
        }
        GrazeReads reads = GrazeReads.of(level);
        if (!reads.hasRoom(now, MOST_READS)) {
            return;
        }
        this.isDue = false;
        if (isAtPlant(level, reads, animal.blockPosition(), foods)) {
            DinoNeedsUtils.graze(animal, SHARE * DinoNeedsUtils.getMaxHunger(animal));
        }
    }

    /** Looks at the feet and at the ground, in the column of the animal and in the four beside. */
    private static boolean isAtPlant(
            ServerLevel level, GrazeReads reads, BlockPos feet, List<PlantFood> foods) {
        if (isPlantOn(level, reads, feet, foods)) {
            return true;
        }
        for (Direction side : Direction.Plane.HORIZONTAL) {
            if (isPlantOn(level, reads, feet.relative(side), foods)) {
                return true;
            }
        }
        return false;
    }

    private static boolean isPlantOn(
            ServerLevel level, GrazeReads reads, BlockPos feet, List<PlantFood> foods) {
        return isPlant(reads.read(level, feet), foods)
                || isPlant(reads.read(level, feet.below()), foods);
    }

    private static boolean isPlant(BlockState state, List<PlantFood> foods) {
        for (PlantFood food : foods) {
            if (state.is(food.blocks())) {
                return true;
            }
        }
        return false;
    }
}
