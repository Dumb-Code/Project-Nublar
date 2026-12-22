package net.dumbcode.projectnublar.printer.rule;

import java.util.Objects;

/**
 * The immutable inputs and outputs of one printer at a rules check.
 *
 * @param hasSyringe whether the input holds a dinosaur embryo syringe
 * @param gauge the units of bone meal in the gauge
 * @param boneMealInSlot the bone meal items still in the input slot
 * @param perEgg the units that one successful print uses
 * @param eggOutput the contents of the egg output
 * @param syringeOutputHasRoom whether one empty syringe fits in the syringe output
 */
public record PrintFacts(
        boolean hasSyringe,
        int gauge,
        int boneMealInSlot,
        int perEgg,
        EggOutput eggOutput,
        boolean syringeOutputHasRoom) {

    /**
     * Checks the egg output and the bone meal counts.
     *
     * @throws NullPointerException if the egg output is null
     * @throws IllegalArgumentException if a count is negative or the cost cannot fit in the gauge
     */
    public PrintFacts {
        Objects.requireNonNull(eggOutput, "eggOutput");
        if (gauge < 0 || boneMealInSlot < 0 || perEgg < 1 || perEgg > PrintRules.GAUGE_UNITS) {
            throw new IllegalArgumentException(
                    "Invalid bone meal counts: gauge "
                            + gauge
                            + ", slot "
                            + boneMealInSlot
                            + ", per egg "
                            + perEgg);
        }
    }

    /** The three contents of the egg output that affect the screen state. */
    public enum EggOutput {
        /** The next egg has room. */
        EMPTY,
        /** An unincubated egg waits. */
        EGG,
        /** A cracked artificial egg or another item blocks the slot. */
        OTHER
    }
}
