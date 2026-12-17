package net.dumbcode.projectnublar.registry;

import java.util.Map;
import net.dumbcode.projectnublar.Constants;
import net.minecraft.resources.Identifier;

/**
 * Old id to new id for renamed blocks and items, so that a world saved with an old id still loads.
 *
 * <p>Vanilla has no id alias, but each loader adds one to the registry ({@code Registry.addAlias}).
 * Each loader entry point passes this table once to that method of the block registry and of the
 * item registry. A lookup of the old id then gives the renamed block or item, and the next save
 * writes the new id.
 *
 * <p>A rename adds one entry. A second rename of the same block also points the older entry at the
 * newest id, so that no entry points at an old id.
 *
 * <p>Immutable and thread-safe.
 */
public final class IdAliases {
    /** Saved id to the id it has now, for a block and the item of the same id. */
    public static final Map<Identifier, Identifier> BLOCKS_AND_ITEMS =
            Map.of(
                    Constants.modLoc("power_conduit"), Constants.modLoc("power_cable"),
                    Constants.modLoc("gold_power_conduit"), Constants.modLoc("gold_power_cable"));

    private IdAliases() {
        throw new AssertionError("No instances");
    }
}
