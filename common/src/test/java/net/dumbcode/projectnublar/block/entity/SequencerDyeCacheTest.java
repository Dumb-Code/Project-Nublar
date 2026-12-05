package net.dumbcode.projectnublar.block.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.DyeColor;
import org.junit.jupiter.api.Test;

/**
 * The client cache that gives a Sequencer's dye colour to the block tint of its idle block model
 * (F1.4 Task 9): the client thread writes it when a sync arrives, and a section build thread reads
 * it.
 */
class SequencerDyeCacheTest {
    private static final BlockPos MASTER = new BlockPos(4, -60, 0);

    /** A colour set on one thread is read on another, at a mutable copy of the position too. */
    @Test
    void aColourSetOnOneThreadIsReadOnAnother() throws InterruptedException, ExecutionException {
        SequencerDyeCache cache = new SequencerDyeCache();
        ExecutorService other = Executors.newSingleThreadExecutor();
        try {
            other.submit(() -> cache.put(MASTER, DyeColor.RED)).get();
            assertEquals(DyeColor.RED, cache.colour(MASTER));

            cache.put(MASTER, DyeColor.BLUE);
            // A section build asks with the mutable position of its block loop.
            Future<DyeColor> read = other.submit(() -> cache.colour(MASTER.mutable()));
            assertEquals(DyeColor.BLUE, read.get());
        } finally {
            other.shutdown();
        }
    }

    /** A removed machine leaves no entry, and no colour shows at its place. */
    @Test
    void aRemovedMachineLeavesNoEntry() {
        SequencerDyeCache cache = new SequencerDyeCache();
        cache.put(MASTER, DyeColor.RED);

        cache.remove(MASTER);

        assertNull(cache.colour(MASTER));
        assertEquals(0, cache.size());
    }

    /** Leaving a world or a server clears every entry. */
    @Test
    void clearLeavesNoEntry() {
        SequencerDyeCache cache = new SequencerDyeCache();
        cache.put(MASTER, DyeColor.RED);
        cache.put(MASTER.above(4), DyeColor.BLUE);

        cache.clear();

        assertNull(cache.colour(MASTER));
        assertEquals(0, cache.size());
    }

    /** A sync with no colour leaves no entry either. */
    @Test
    void noColourLeavesNoEntry() {
        SequencerDyeCache cache = new SequencerDyeCache();
        cache.put(MASTER, DyeColor.RED);

        assertTrue(cache.put(MASTER, null), "forgetting a colour is a change");

        assertNull(cache.colour(MASTER));
        assertEquals(0, cache.size());
    }

    /**
     * Only a new colour is a change, so a sync that keeps the colour asks for no rebuild of the
     * chunk section.
     */
    @Test
    void onlyANewColourIsAChange() {
        SequencerDyeCache cache = new SequencerDyeCache();

        assertFalse(cache.put(MASTER, null), "no colour over no colour");
        assertTrue(cache.put(MASTER, DyeColor.RED), "a first colour");
        assertFalse(cache.put(MASTER, DyeColor.RED), "the same colour");
        assertTrue(cache.put(MASTER, DyeColor.LIME), "another colour");
    }

    /** The cache keeps its own copy of a mutable position, so a later move changes nothing. */
    @Test
    void theCacheKeepsItsOwnCopyOfThePosition() {
        SequencerDyeCache cache = new SequencerDyeCache();
        BlockPos.MutableBlockPos position = MASTER.mutable();
        cache.put(position, DyeColor.RED);

        position.move(1, 0, 0);

        assertEquals(DyeColor.RED, cache.colour(MASTER));
        assertNull(cache.colour(position));
    }
}
