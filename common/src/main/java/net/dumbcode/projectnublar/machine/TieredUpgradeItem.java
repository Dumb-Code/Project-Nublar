package net.dumbcode.projectnublar.machine;

import java.util.Objects;
import net.minecraft.world.item.Item;

/**
 * An upgrade item of a kind and a tier, which fits the framework machines' upgrade slots of its
 * kind ({@link UpgradeSlot}). It holds no numbers of an old machine, so an old machine that tests
 * for its own item class (a {@code TankItem}, a {@code ComputerChipItem}) does not take it. The old
 * chip and tank items extend it, so they fit both the old machines and the framework machines.
 * <p>
 * Immutable, as every item.
 */
public class TieredUpgradeItem extends Item implements MachineUpgrade {
    private final UpgradeKind kind;
    private final int tier;

    /**
     * Makes the item.
     *
     * @param properties the item properties, with the item's registry key
     * @param kind       the kind of upgrade slot that the item fits
     * @param tier       the tier: 1 or more
     * @throws IllegalArgumentException if the tier is below 1
     */
    public TieredUpgradeItem(Properties properties, UpgradeKind kind, int tier) {
        super(properties);
        this.kind = Objects.requireNonNull(kind, "kind");
        if (tier < 1) {
            throw new IllegalArgumentException("upgrade tier " + tier + " is below 1");
        }
        this.tier = tier;
    }

    @Override
    public UpgradeKind kind() {
        return this.kind;
    }

    @Override
    public int tier() {
        return this.tier;
    }
}
