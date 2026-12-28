package net.dumbcode.projectnublar.block.entity;

import net.dumbcode.projectnublar.incubator.rule.EggKind;
import net.dumbcode.projectnublar.incubator.rule.EggSpot;
import net.minecraft.world.entity.EntityType;
import org.jetbrains.annotations.Nullable;

/**
 * What one egg place of the bed holds beside its stack. The Incubator keeps one for each place and
 * changes it. A client has only the first six values.
 */
final class BedEgg {
    /** What the place shows. */
    EggKind kind = EggKind.NONE;

    /** Where the egg lies; null for an empty place and for an egg that no click put on the bed. */
    @Nullable EggSpot spot;

    /** The base species of the egg; a dead egg keeps the one it had. */
    @Nullable EntityType<?> species;

    /** Whether the shell has no printer stamp; a dead egg keeps the shell that it had. */
    boolean plain;

    /** The egg's turn about its long axis, in degrees. */
    float spin;

    /**
     * Another number for each stack that comes to the place, so a late drag never moves the next
     * egg. It counts on through {@link #clear}, and no save holds it.
     */
    int number;

    /** The ticks that the egg incubated since the arm last turned it. */
    int turnWait;

    /** The ticks in a row in which the egg did not incubate. */
    int stall;

    /** Empties the place. */
    void clear() {
        kind = EggKind.NONE;
        spot = null;
        species = null;
        plain = false;
        spin = 0;
        turnWait = 0;
        stall = 0;
    }
}
