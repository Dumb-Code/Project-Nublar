package net.dumbcode.projectnublar.machine;

/**
 * The kind of an upgrade item. An upgrade slot takes only its own kind. A machine package adds
 * its own kinds (bulb, container, plant tank, Leveling Sensor) when it needs them.
 */
public enum UpgradeKind {
    /** A computer chip: a higher tier runs faster and costs more power per run. */
    CHIP(true),
    /** A tank: a higher tier holds more fluid at no extra power cost. */
    TANK(false);

    private final boolean raisesRunCost;

    UpgradeKind(boolean raisesRunCost) {
        this.raisesRunCost = raisesRunCost;
    }

    /** Returns true when a higher tier of this kind raises the power cost of a run. */
    public boolean raisesRunCost() {
        return this.raisesRunCost;
    }
}
