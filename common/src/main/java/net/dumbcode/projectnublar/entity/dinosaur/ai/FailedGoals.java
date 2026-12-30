package net.dumbcode.projectnublar.entity.dinosaur.ai;

import it.unimi.dsi.fastutil.longs.Long2LongLinkedOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayFIFOQueue;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/**
 * The food, water and prey that one animal could not get to. It looks for another one until {@value
 * #KEEP_TICKS} ticks after the failure, and then it may try the old one again. Each failure is that
 * of the target alone: a feeder or a pond right beside a failed one, on the near side of a fence,
 * stays a goal.
 *
 * <p>The server's only. It is not saved. Times are game times.
 */
public final class FailedGoals {
    /** How long a goal that failed is no goal. */
    public static final int KEEP_TICKS = 600;

    /** The most blocks of one water that a failure marks. A guess. */
    public static final int WATER_BLOCKS = 128;

    /** The most feeders, items, plants or prey that an animal keeps, each. A guess. */
    private static final int MOST_TARGETS = 16;

    /** The time of a goal that never failed. */
    private static final long NEVER = Long.MIN_VALUE / 2;

    private static final Direction[] SIDES = Direction.values();

    /** The time of the last failure of each goal, the oldest first. Null before the first one. */
    private @Nullable Long2LongLinkedOpenHashMap feeders;

    private @Nullable Long2LongLinkedOpenHashMap items;
    private @Nullable Long2LongLinkedOpenHashMap plants;
    private @Nullable Long2LongLinkedOpenHashMap prey;
    private @Nullable Long2LongLinkedOpenHashMap waters;

    /** Notes that the animal could not get to a feeder. */
    public void addFeeder(BlockPos feeder, long now) {
        this.feeders = add(this.feeders, feeder.asLong(), now);
    }

    /** Notes that the animal could not get to an item. */
    public void addItem(Entity item, long now) {
        this.items = add(this.items, item.getId(), now);
    }

    /** Notes that the animal could not get to a plant block. */
    public void addPlant(BlockPos plant, long now) {
        this.plants = add(this.plants, plant.asLong(), now);
    }

    /** Notes that the animal could not get to its prey. */
    public void addPrey(Entity target, long now) {
        this.prey = add(this.prey, target.getId(), now);
    }

    /**
     * Notes that the animal could not get to a water block. The failure holds for the water that is
     * joined to it too, block to block, for the {@value #WATER_BLOCKS} blocks with the fewest steps
     * from it. Blocks that failed before do not count, so a large water fails piece by piece. It
     * loads no chunk.
     */
    public void addWater(BlockGetter level, BlockPos water, long now) {
        if (this.waters == null) {
            this.waters = newTimes();
        }
        Long2LongLinkedOpenHashMap times = this.waters;
        dropEnded(times, now);
        LongArrayFIFOQueue open = new LongArrayFIFOQueue();
        times.putAndMoveToLast(water.asLong(), now);
        open.enqueue(water.asLong());
        int marked = 1;
        BlockPos.MutableBlockPos place = new BlockPos.MutableBlockPos();
        while (!open.isEmpty() && marked < WATER_BLOCKS) {
            long from = open.dequeueLong();
            for (Direction side : SIDES) {
                long next = BlockPos.offset(from, side);
                if (marked < WATER_BLOCKS
                        && hasEnded(times.get(next), now)
                        && isWater(level, place.set(next))) {
                    times.putAndMoveToLast(next, now);
                    open.enqueue(next);
                    marked++;
                }
            }
        }
    }

    /** Returns whether a feeder is no goal now. */
    public boolean isFailedFeeder(BlockPos feeder, long now) {
        return isFailed(this.feeders, feeder.asLong(), now);
    }

    /** Returns whether an item is no goal now. */
    public boolean isFailedItem(Entity item, long now) {
        return isFailed(this.items, item.getId(), now);
    }

    /** Returns whether a plant block is no goal now. */
    public boolean isFailedPlant(BlockPos plant, long now) {
        return isFailed(this.plants, plant.asLong(), now);
    }

    /** Returns whether an animal or a player is no prey now. */
    public boolean isFailedPrey(Entity target, long now) {
        return isFailed(this.prey, target.getId(), now);
    }

    /** Returns whether a water block is no goal now. */
    public boolean isFailedWater(BlockPos water, long now) {
        if (this.waters != null) {
            dropEnded(this.waters, now);
        }
        return isFailed(this.waters, water.asLong(), now);
    }

    /** Drops the failures that are over. The list of the water has no other limit. */
    private static void dropEnded(Long2LongLinkedOpenHashMap times, long now) {
        while (!times.isEmpty() && hasEnded(times.get(times.firstLongKey()), now)) {
            times.removeFirstLong();
        }
    }

    private static boolean isWater(BlockGetter level, BlockPos pos) {
        return level instanceof Level world
                ? WaterSpots.isWater(world, pos)
                : WaterSpots.isWater(level.getBlockState(pos));
    }

    private static Long2LongLinkedOpenHashMap add(
            @Nullable Long2LongLinkedOpenHashMap times, long goal, long now) {
        Long2LongLinkedOpenHashMap changed = times == null ? newTimes() : times;
        changed.putAndMoveToLast(goal, now);
        if (changed.size() > MOST_TARGETS) {
            changed.removeFirstLong();
        }
        return changed;
    }

    private static Long2LongLinkedOpenHashMap newTimes() {
        Long2LongLinkedOpenHashMap times = new Long2LongLinkedOpenHashMap();
        times.defaultReturnValue(NEVER);
        return times;
    }

    private static boolean isFailed(
            @Nullable Long2LongLinkedOpenHashMap times, long goal, long now) {
        return times != null && !hasEnded(times.get(goal), now);
    }

    private static boolean hasEnded(long failureTime, long now) {
        return now - failureTime > KEEP_TICKS;
    }
}
