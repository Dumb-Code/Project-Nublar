package net.dumbcode.projectnublar.entity.dinosaur.ai.task;

import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The blocks that all plant eaters of one level read in one tick when they look for plants: at most
 * {@value #MOST_PER_TICK}, however many animals look. A search asks first whether the tick has room
 * for the most that it can read ({@link #hasRoom}); one that finds no room asks again in the next
 * tick.
 *
 * <p>The server thread only.
 */
public final class GrazeReads {
    /** The block reads of one level in one tick. A guess. */
    public static final int MOST_PER_TICK = 2_000;

    /** An entry holds nothing of its level, so a closed level goes. */
    private static final Map<ServerLevel, GrazeReads> OF_LEVELS = new WeakHashMap<>();

    private long tick = Long.MIN_VALUE;
    private int spent;

    GrazeReads() {}

    /** Returns the block reads of a level. */
    public static GrazeReads of(ServerLevel level) {
        return OF_LEVELS.computeIfAbsent(level, key -> new GrazeReads());
    }

    /**
     * Returns the blocks that were read in a tick.
     *
     * @param gameTime the tick, not before the last one in which an animal looked
     */
    public int in(long gameTime) {
        return gameTime == this.tick ? this.spent : 0;
    }

    /**
     * Returns whether a search may run now, and begins the tick at the first ask in it.
     *
     * @param gameTime the game time now
     * @param mostReads the most blocks that the search reads
     */
    boolean hasRoom(long gameTime, int mostReads) {
        if (gameTime != this.tick) {
            this.tick = gameTime;
            this.spent = 0;
        }
        return this.spent + mostReads <= MOST_PER_TICK;
    }

    /** Reads one block of a search that {@link #hasRoom} let run in this tick. */
    BlockState read(BlockGetter level, BlockPos pos) {
        this.spent++;
        return level.getBlockState(pos);
    }
}
