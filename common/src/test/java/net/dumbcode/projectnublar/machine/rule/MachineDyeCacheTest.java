package net.dumbcode.projectnublar.machine.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.DyeColor;
import org.junit.jupiter.api.Test;

/** The client thread writes each sync and a section build thread reads the colours. */
class MachineDyeCacheTest {
    private static final BlockPos MASTER = new BlockPos(4, -60, 0);
    private static final MachineDye RED = new MachineDye(DyeColor.RED, null);
    private static final MachineDye BLUE = new MachineDye(DyeColor.BLUE, DyeColor.CYAN);

    @Test
    void aColourSetOnOneThreadIsReadOnAnother() throws InterruptedException, ExecutionException {
        MachineDyeCache cache = new MachineDyeCache();
        try (ExecutorService other = Executors.newSingleThreadExecutor()) {
            other.submit(() -> cache.put(MASTER, RED)).get();
            assertEquals(RED, cache.dye(MASTER));

            cache.put(MASTER, BLUE);
            // A section build asks with the mutable position of its block loop.
            Future<MachineDye> read = other.submit(() -> cache.dye(MASTER.mutable()));
            assertEquals(BLUE, read.get());
        }
    }

    @Test
    void aRemovedMachineLeavesNoEntry() {
        MachineDyeCache cache = new MachineDyeCache();
        cache.put(MASTER, RED);

        cache.remove(MASTER);

        assertEquals(MachineDye.NONE, cache.dye(MASTER));
        assertEquals(0, cache.size());
    }

    @Test
    void clearLeavesNoEntry() {
        MachineDyeCache cache = new MachineDyeCache();
        cache.put(MASTER, RED);
        cache.put(MASTER.above(4), BLUE);

        cache.clear();

        assertEquals(MachineDye.NONE, cache.dye(MASTER));
        assertEquals(0, cache.size());
    }

    @Test
    void noColourLeavesNoEntry() {
        MachineDyeCache cache = new MachineDyeCache();
        cache.put(MASTER, RED);

        assertTrue(cache.put(MASTER, MachineDye.NONE), "forgetting a colour is a change");
        assertEquals(MachineDye.NONE, cache.dye(MASTER));
        assertEquals(0, cache.size());
    }

    @Test
    void onlyANewColourIsAChange() {
        MachineDyeCache cache = new MachineDyeCache();

        assertFalse(cache.put(MASTER, MachineDye.NONE), "no colour over no colour");
        assertTrue(cache.put(MASTER, RED), "a first colour");
        assertFalse(cache.put(MASTER, RED), "the same colour");
        assertTrue(cache.put(MASTER, new MachineDye(DyeColor.LIME, null)), "another colour");
        assertTrue(cache.put(MASTER, new MachineDye(DyeColor.LIME, DyeColor.BLUE)), "new glass");
    }

    @Test
    void theCacheKeepsItsOwnCopyOfThePosition() {
        MachineDyeCache cache = new MachineDyeCache();
        BlockPos.MutableBlockPos position = MASTER.mutable();
        cache.put(position, RED);

        position.move(1, 0, 0);

        assertEquals(RED, cache.dye(MASTER));
        assertEquals(MachineDye.NONE, cache.dye(position));
    }

    @Test
    void anEqualValueFromANewObjectIsNoChange() {
        MachineDyeCache cache = new MachineDyeCache();
        cache.put(MASTER, BLUE);

        assertFalse(cache.put(MASTER, new MachineDye(DyeColor.BLUE, DyeColor.CYAN)));
        assertTrue(cache.put(MASTER, new MachineDye(null, null)));
        assertEquals(0, cache.size());
        assertFalse(cache.put(MASTER, new MachineDye(null, null)));
    }
}
