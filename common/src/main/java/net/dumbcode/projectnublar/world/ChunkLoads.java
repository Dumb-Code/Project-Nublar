package net.dumbcode.projectnublar.world;

import java.util.function.BiConsumer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import org.jetbrains.annotations.Nullable;

/**
 * Passes each chunk that a server level loads to one listener. The entry point of each loader calls
 * {@link #loaded}; in play nobody listens, so a chunk load costs one field test. The GameTests
 * listen, to find code that loads land.
 *
 * <p>Server thread only: both loaders finish a chunk load there.
 */
public final class ChunkLoads {
    private static @Nullable BiConsumer<ServerLevel, ChunkPos> listener;

    private ChunkLoads() {
        throw new AssertionError("no instances");
    }

    /**
     * Tells the listener that {@code level} has loaded the chunk at {@code pos}. The loader calls
     * it inside the load, so the stack still holds the call that asked for the chunk.
     */
    public static void loaded(ServerLevel level, ChunkPos pos) {
        BiConsumer<ServerLevel, ChunkPos> current = listener;
        if (current != null) {
            current.accept(level, pos);
        }
    }

    /**
     * Sets the one listener; it takes the place of the one before.
     *
     * @param newListener the listener, or null for none. It must read no block and no chunk: the
     *     chunk that it hears of is not ready yet
     */
    public static void listen(@Nullable BiConsumer<ServerLevel, ChunkPos> newListener) {
        listener = newListener;
    }
}
