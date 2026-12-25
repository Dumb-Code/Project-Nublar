package net.dumbcode.projectnublar.world;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The work queue of one server level: work that would hold up a tick, such as the drops of many
 * broken leaves, waits here and runs {@value #UNITS_PER_TICK} units per tick, first in, first out.
 * When the server stops, the queue runs to its end before the last save, so no drop is lost.
 *
 * <p>Ask {@link #of} each time and keep no queue: the stop of a server drops them all.
 *
 * <p>The class also runs the steps that other classes do once per level and tick ({@link
 * #everyTick}). The entry point of each loader calls {@link #endLevelTick} and {@link #finishAll}.
 * Server thread only, but {@link #everyTick} may run on any thread.
 */
public final class LevelWork {
    /** The units of one level that run in one tick (start value). */
    static final int UNITS_PER_TICK = 8;

    private static final Logger LOG = LoggerFactory.getLogger(LevelWork.class);

    private static final Map<ServerLevel, LevelWork> BY_LEVEL = new HashMap<>();

    /** A step can load a class whose static initialiser adds another one. */
    private static final List<Consumer<ServerLevel>> STEPS = new CopyOnWriteArrayList<>();

    private final Deque<Unit> units = new ArrayDeque<>();

    /** The blocks for which a unit of {@link #addOnce} waits, as {@link BlockPos#asLong}. */
    private final LongSet waitingBlocks = new LongOpenHashSet();

    private final BiConsumer<BlockPos, ItemStack> world;

    /**
     * Makes an empty queue.
     *
     * @param world puts one stack into the world, at a block
     */
    LevelWork(BiConsumer<BlockPos, ItemStack> world) {
        this.world = world;
    }

    /** A small task. Its maker fills it with all that it needs. */
    @FunctionalInterface
    public interface Unit {
        /**
         * Does the task. It can run many ticks after it was added, and also at the stop of the
         * server, so it looks at the world again and loads no chunk. It may add units, but not one
         * that always adds another one: a stop would never end.
         *
         * @param drops takes the items that the task leaves in the world
         */
        void run(Drops drops);
    }

    /** Returns the queue of a level. It makes one when the level has none. */
    public static LevelWork of(ServerLevel level) {
        return BY_LEVEL.computeIfAbsent(
                level,
                key -> new LevelWork((place, stack) -> Block.popResource(key, place, stack)));
    }

    /** Adds a unit at the end of the queue. */
    public void add(Unit unit) {
        this.units.addLast(Objects.requireNonNull(unit, "unit"));
    }

    /**
     * Adds a unit that works on one block, but not while another unit of this method waits for the
     * same block.
     *
     * @return whether the unit was added
     */
    public boolean addOnce(BlockPos pos, Unit unit) {
        Objects.requireNonNull(unit, "unit");
        long key = pos.asLong();
        if (!this.waitingBlocks.add(key)) {
            return false;
        }
        this.add(drops -> {
            this.waitingBlocks.remove(key);
            unit.run(drops);
        });
        return true;
    }

    /** Returns whether a unit of {@link #addOnce} waits for a block. */
    public boolean isWaitingFor(BlockPos pos) {
        return this.waitingBlocks.contains(pos.asLong());
    }

    /** Returns how many units wait. */
    public int waiting() {
        return this.units.size();
    }

    /**
     * Makes a step run once per tick for each server level, at the end of the level's tick and
     * before the units of its queue. A class calls this in its static initialiser, so its steps
     * begin when the class is loaded, and they never end.
     */
    public static void everyTick(Consumer<ServerLevel> step) {
        STEPS.add(Objects.requireNonNull(step, "step"));
    }

    /**
     * Runs the steps and then the units of one tick. The loader calls it after the level's tick.
     */
    public static void endLevelTick(ServerLevel level) {
        for (Consumer<ServerLevel> step : STEPS) {
            step.accept(level);
        }
        LevelWork work = BY_LEVEL.get(level);
        if (work != null) {
            work.runTick();
        }
    }

    /**
     * The stop step: runs the queue of each level of a server to its end, also units that are added
     * meanwhile, and drops the queues. The loader calls it before the last save.
     */
    public static void finishAll(MinecraftServer server) {
        boolean hasWork = true;
        while (hasWork) {
            hasWork = false;
            for (ServerLevel level : server.getAllLevels()) {
                LevelWork work = BY_LEVEL.get(level);
                if (work != null && work.waiting() > 0) {
                    work.finish();
                    hasWork = true;
                }
            }
        }
        // All of them: a server that crashed on NeoForge has no stop step and leaves its queues.
        BY_LEVEL.clear();
    }

    /** Runs the units of one tick. Their drops appear also when one of them fails. */
    void runTick() {
        if (this.units.isEmpty()) {
            return;
        }
        Drops drops = new Drops();
        try {
            for (int i = 0; i < UNITS_PER_TICK && !this.units.isEmpty(); i++) {
                this.units.removeFirst().run(drops);
            }
        } finally {
            drops.appear(this.world);
        }
    }

    /**
     * Runs every unit, also those that are added meanwhile. A unit or a stack that fails goes to
     * the log and does not stop the others: an exception here would keep Fabric from the last save.
     */
    void finish() {
        Drops drops = new Drops();
        while (!this.units.isEmpty()) {
            Unit unit = this.units.removeFirst();
            try {
                unit.run(drops);
            } catch (RuntimeException e) {
                LOG.error("A unit of the work queue failed at the stop of the server", e);
            }
        }
        drops.appear((place, stack) -> {
            try {
                this.world.accept(place, stack);
            } catch (RuntimeException e) {
                LOG.error("{} at {} was lost at the stop of the server", stack, place, e);
            }
        });
    }

    /**
     * The items that the units of one tick leave. Equal items that lie near each other become one
     * stack, up to its limit, and all stacks appear in the world after the last unit.
     */
    public static final class Drops {
        /**
         * Equal items lie in one stack only when they are at most so far apart, in blocks (start
         * value). Two animals far from each other can break leaves in the same tick.
         */
        private static final double MERGE_BLOCKS = 8;

        private final List<Pile> piles = new ArrayList<>();

        /** The units get theirs from the queue. */
        private Drops() {}

        /**
         * Adds the items of a stack; the stack itself does not change.
         *
         * @param place the block that drops them
         */
        public void add(BlockPos place, ItemStack stack) {
            ItemStack rest = stack.copy();
            for (Pile pile : this.piles) {
                if (rest.isEmpty()) {
                    return;
                }
                if (pile.place.closerThan(place, MERGE_BLOCKS)) {
                    pile.fillFrom(rest);
                }
            }
            while (!rest.isEmpty()) {
                this.piles.add(new Pile(place.immutable(), rest.split(rest.getMaxStackSize())));
            }
        }

        private void appear(BiConsumer<BlockPos, ItemStack> world) {
            for (Pile pile : this.piles) {
                world.accept(pile.place, pile.stack);
            }
        }

        /** One stack, and the block at which it appears. */
        private record Pile(BlockPos place, ItemStack stack) {
            /** Moves as many items as fit from a stack of the same item. */
            void fillFrom(ItemStack other) {
                if (ItemStack.isSameItemSameComponents(this.stack, other)) {
                    int free = this.stack.getMaxStackSize() - this.stack.getCount();
                    int moved = Math.min(free, other.getCount());
                    this.stack.grow(moved);
                    other.shrink(moved);
                }
            }
        }
    }
}
