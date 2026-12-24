package net.dumbcode.projectnublar.clientgametest;

import java.util.concurrent.TimeUnit;
import net.dumbcode.projectnublar.Constants;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerChunkEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.storage.SerializableChunkData;
import org.jetbrains.annotations.Nullable;

/**
 * Counts and logs the loads and unloads of one chunk of the overworld until {@link #close}, and
 * keeps the longest server tick of that time. One watch at a time.
 *
 * <p>Fabric tells of an unload just before the game saves the chunk ({@code
 * ChunkMap.scheduleUnload}). So a load in the middle of the unload comes after the unload in the
 * log, in the same server tick, and has the save on its stack.
 *
 * <p>The methods are synchronized, because another mod can load a chunk on a thread of its own.
 */
final class ChunkUnloadWatch implements AutoCloseable {
    private static final StackWalker STACK =
            StackWalker.getInstance(StackWalker.Option.RETAIN_CLASS_REFERENCE);

    /** The game's events keep a listener for ever, so there is one of each for all watches. */
    private static volatile @Nullable ChunkUnloadWatch active;

    static {
        ServerChunkEvents.CHUNK_LOAD.register((level, chunk, _) -> {
            ChunkUnloadWatch watch = active;
            if (watch != null && watch.isWatched(level, chunk)) {
                watch.loaded(level, chunk);
            }
        });
        ServerChunkEvents.CHUNK_UNLOAD.register((level, chunk) -> {
            ChunkUnloadWatch watch = active;
            if (watch != null && watch.isWatched(level, chunk)) {
                watch.unloaded(level, chunk);
            }
        });
        ServerTickEvents.START_SERVER_TICK.register(_ -> {
            ChunkUnloadWatch watch = active;
            if (watch != null) {
                watch.tickStarted();
            }
        });
        ServerTickEvents.END_SERVER_TICK.register(_ -> {
            ChunkUnloadWatch watch = active;
            if (watch != null) {
                watch.tickEnded();
            }
        });
    }

    private final ChunkPos pos;
    private final String label;
    private final long startNanos = System.nanoTime();
    private boolean isInTick;
    private long tickStartNanos;
    private long longestTickNanos;
    private int loads;
    private int loadsInsideSave;
    private int unloads;

    /**
     * Starts the watch.
     *
     * @param pos the chunk
     * @param label the name in each line of the log
     */
    ChunkUnloadWatch(ChunkPos pos, String label) {
        this.pos = pos;
        this.label = label;
        active = this;
    }

    private boolean isWatched(ServerLevel level, LevelChunk chunk) {
        return level.dimension() == Level.OVERWORLD && chunk.getPos().equals(this.pos);
    }

    private synchronized void loaded(ServerLevel level, LevelChunk chunk) {
        this.loads++;
        boolean isInsideSave =
                STACK.walk(frames -> frames.anyMatch(ChunkUnloadWatch::isSaveOfChunk));
        if (isInsideSave) {
            this.loadsInsideSave++;
        }
        log(level.getServer(), isInsideSave ? "load inside the save" : "load", chunk);
    }

    private synchronized void unloaded(ServerLevel level, LevelChunk chunk) {
        this.unloads++;
        log(level.getServer(), "unload", chunk);
    }

    private static boolean isSaveOfChunk(StackWalker.StackFrame frame) {
        return frame.getDeclaringClass() == SerializableChunkData.class
                && frame.getMethodName().equals("copyOf");
    }

    private void log(MinecraftServer server, String event, LevelChunk chunk) {
        long now = System.nanoTime();
        Constants.LOG.info(
                "fence_unload_event | {} | {} | server tick {} | nanoTime {} | {} us after the"
                        + " start | unsaved {} | thread {}",
                this.label,
                event,
                server.getTickCount(),
                now,
                TimeUnit.NANOSECONDS.toMicros(now - this.startNanos),
                chunk.isUnsaved(),
                Thread.currentThread().getName());
    }

    private synchronized void tickStarted() {
        this.isInTick = true;
        this.tickStartNanos = System.nanoTime();
    }

    private synchronized void tickEnded() {
        // The watch can start in the middle of a tick.
        if (this.isInTick) {
            this.isInTick = false;
            this.longestTickNanos =
                    Math.max(this.longestTickNanos, System.nanoTime() - this.tickStartNanos);
        }
    }

    /** Returns the loads so far, with those inside a save. */
    synchronized int loads() {
        return this.loads;
    }

    /** Returns the loads so far that ran while the game wrote the data of a chunk for a save. */
    synchronized int loadsInsideSave() {
        return this.loadsInsideSave;
    }

    /** Returns the unloads so far. */
    synchronized int unloads() {
        return this.unloads;
    }

    /** Returns the time of the longest server tick that ended so far, in milliseconds. */
    synchronized double longestTickMillis() {
        return this.longestTickNanos / (double) TimeUnit.MILLISECONDS.toNanos(1);
    }

    @Override
    public void close() {
        active = null;
    }
}
