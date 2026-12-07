package net.dumbcode.projectnublar.block.entity;

import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.DyeColor;
import org.jetbrains.annotations.Nullable;

/**
 * The dye colours of the Sequencers that the client has loaded, by master position. The idle block
 * model of a Sequencer takes its colour through the block tint, which the game asks on a section
 * build thread, where a block entity must not be read; so the Sequencer's block entity writes its
 * synced colour here on the client thread ({@link SequencerBlockEntity}), and the block tint reads
 * it here. A Sequencer with no colour has no entry, and a block entity that the client level
 * removes (its block broken, its chunk unloaded) takes its entry away.
 *
 * <p>Each loader's client set-up clears the cache when the client leaves a world or a server
 * ({@link #clear}), so no entry outlives the level whose chunks the client left loaded.
 *
 * <p>Thread-safe: one {@link ConcurrentHashMap}.
 */
public final class SequencerDyeCache {
    /** The client's cache: the client's Sequencers write it, and their block tint reads it. */
    private static final SequencerDyeCache client = new SequencerDyeCache();

    private final Map<BlockPos, DyeColor> colours = new ConcurrentHashMap<>();

    /** Makes an empty cache; the game uses {@link #client()}. */
    public SequencerDyeCache() {}

    /**
     * Returns the client's cache.
     *
     * @return the one cache of the client
     */
    public static SequencerDyeCache client() {
        return client;
    }

    /**
     * Returns the dye colour of the Sequencer whose master cell is at the position, or null for
     * none. Any thread may call it, with a mutable position too.
     *
     * @param master the master cell's position
     * @return the colour, or null
     */
    public @Nullable DyeColor colour(BlockPos master) {
        return this.colours.get(Objects.requireNonNull(master, "master"));
    }

    /**
     * Sets the dye colour of the Sequencer whose master cell is at the position; null takes its
     * entry away. The cache keeps its own copy of the position.
     *
     * @param master the master cell's position
     * @param colour the colour, or null for none
     * @return true when the colour at the position changed
     */
    public boolean put(BlockPos master, @Nullable DyeColor colour) {
        Objects.requireNonNull(master, "master");
        DyeColor before =
                colour == null
                        ? this.colours.remove(master)
                        : this.colours.put(master.immutable(), colour);
        return before != colour;
    }

    /**
     * Takes away the entry of the Sequencer whose master cell is at the position.
     *
     * @param master the master cell's position
     */
    public void remove(BlockPos master) {
        this.colours.remove(Objects.requireNonNull(master, "master"));
    }

    /** Takes away every entry; the client calls it when it leaves a world or a server. */
    public void clear() {
        this.colours.clear();
    }

    /** Returns the number of entries, for tests. */
    int size() {
        return this.colours.size();
    }
}
