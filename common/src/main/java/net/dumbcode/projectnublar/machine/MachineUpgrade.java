package net.dumbcode.projectnublar.machine;

/**
 * What an upgrade item implements. The {@code machine} package reads upgrades through this
 * interface and never imports an item class, so the {@code item} and {@code machine} packages do
 * not form a cycle.
 */
public interface MachineUpgrade {
    /** Returns the kind of this upgrade, which decides the slots it fits. */
    UpgradeKind kind();

    /** Returns the tier of this upgrade: 1 or more. An empty upgrade slot counts as tier 0. */
    int tier();
}
