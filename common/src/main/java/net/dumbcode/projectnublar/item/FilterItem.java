package net.dumbcode.projectnublar.item;

import net.minecraft.world.item.Item;

/** A Processor filter whose tier selects its configured boost and durability. */
public final class FilterItem extends Item {
    private final int tier;

    /** Creates a filter at the given tier, from iron (1) through diamond (3). */
    public FilterItem(Properties properties, int tier) {
        super(properties);
        this.tier = tier;
    }

    /** Returns the filter tier. */
    public int tier() {
        return this.tier;
    }
}
