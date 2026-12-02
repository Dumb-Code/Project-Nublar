package net.dumbcode.projectnublar.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.function.Function;
import net.dumbcode.projectnublar.TestBootstrap;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** A lookup cache runs its lookup once per item and data load, and remembers a null result too. */
class MachineLookupCacheTest {

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @Test
    void theLookupRunsOncePerItem() {
        MachineLookupCache<Item> cache = new MachineLookupCache<>();
        CountingLookup lookup = new CountingLookup(Items.STONE);

        assertSame(Items.STONE, cache.get(Items.COBBLESTONE, lookup));
        assertSame(Items.STONE, cache.get(Items.COBBLESTONE, lookup));
        assertEquals(1, lookup.calls, "lookups after two gets of one item");

        cache.get(Items.STICK, lookup);
        cache.get(Items.STICK, lookup);
        assertEquals(2, lookup.calls, "lookups after two gets each of two items");
    }

    @Test
    void clearAllMakesItRunAgain() {
        MachineLookupCache<Item> cache = new MachineLookupCache<>();
        CountingLookup lookup = new CountingLookup(Items.STONE);
        cache.get(Items.COBBLESTONE, lookup);

        MachineLookupCache.clearAll();

        assertSame(Items.STONE, cache.get(Items.COBBLESTONE, lookup));
        assertEquals(2, lookup.calls, "lookups of one item with a clear between the gets");
        cache.get(Items.COBBLESTONE, lookup);
        assertEquals(2, lookup.calls, "lookups after a third get with no clear before it");
    }

    @Test
    void aNullResultIsCachedToo() {
        MachineLookupCache<Item> cache = new MachineLookupCache<>();
        CountingLookup lookup = new CountingLookup(null);

        assertNull(cache.get(Items.STICK, lookup));
        assertNull(cache.get(Items.STICK, lookup));
        assertEquals(1, lookup.calls, "lookups after two gets of an item with no result");
    }

    /** A lookup that gives the same result for every item and counts its calls. */
    private static final class CountingLookup implements Function<Item, Item> {
        private final @Nullable Item result;
        private int calls;

        CountingLookup(@Nullable Item result) {
            this.result = result;
        }

        @Override
        public @Nullable Item apply(Item input) {
            this.calls++;
            return this.result;
        }
    }
}
