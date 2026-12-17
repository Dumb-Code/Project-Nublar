package net.dumbcode.projectnublar.registry;

import static org.junit.jupiter.api.Assertions.assertFalse;

import org.junit.jupiter.api.Test;

/** The rename table of blocks and items. */
final class IdAliasesTest {
    @Test
    void noAliasPointsAtAnOldId() {
        assertFalse(IdAliases.BLOCKS_AND_ITEMS.isEmpty());
        IdAliases.BLOCKS_AND_ITEMS.forEach((oldId, newId) -> {
            assertFalse(
                    IdAliases.BLOCKS_AND_ITEMS.containsKey(newId),
                    oldId + " points at the old id " + newId);
        });
    }
}
