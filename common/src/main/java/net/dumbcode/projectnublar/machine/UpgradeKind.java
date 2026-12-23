package net.dumbcode.projectnublar.machine;

import java.util.Locale;
import net.dumbcode.projectnublar.Constants;

/**
 * The kind of an upgrade item. An upgrade slot takes only its own kind. A machine package adds
 * its own kinds when it needs them.
 */
public enum UpgradeKind {
    /** A computer chip: a higher tier runs faster and costs more power per run. */
    CHIP(true),
    /** A tank: a higher tier holds more fluid at no extra power cost. */
    TANK(false),
    /** A Leveling Sensor prevents the Egg Printer from cracking an egg at no extra power cost. */
    LEVELING_SENSOR(false),
    /**
     * An Incubator bulb: a higher tier incubates faster and gives more light. The Incubator reads
     * its draw per bulb from its own config keys, so the shared run-cost rule does not raise it.
     */
    BULB(false),
    /** An Incubator container: a higher tier holds more plant matter at no extra power cost. */
    CONTAINER(false);

    private final boolean raisesRunCost;
    private final String translationKey;

    UpgradeKind(boolean raisesRunCost) {
        this.raisesRunCost = raisesRunCost;
        this.translationKey = "upgrade_kind." + Constants.MODID + "."
                + name().toLowerCase(Locale.ROOT);
    }

    /** Returns true when a higher tier of this kind raises the power cost of a run. */
    public boolean raisesRunCost() {
        return this.raisesRunCost;
    }

    /**
     * Returns the language key of this kind's name, {@code upgrade_kind.projectnublar.<name>},
     * such as "Chip" in the hover box line "Chip: tier 2".
     */
    public String translationKey() {
        return this.translationKey;
    }
}
