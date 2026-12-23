package net.dumbcode.projectnublar.block.entity;

import net.dumbcode.projectnublar.incubator.rule.EggKind;
import net.dumbcode.projectnublar.incubator.rule.EggSpot;
import net.minecraft.world.entity.EntityType;
import org.jetbrains.annotations.Nullable;

/**
 * What one egg place of the bed holds beside its stack. The Incubator keeps one for each place and
 * changes it. A client has only the first four values.
 */
final class BedEgg {
    /** What the place shows. */
    EggKind kind = EggKind.NONE;

    /** Where the egg lies; null for an empty place and for an egg that no click put on the bed. */
    @Nullable EggSpot spot;

    /** The base species of the egg; a dead egg keeps the one it had. */
    @Nullable EntityType<?> species;

    /** The egg's turn about its long axis, in degrees. */
    float spin;

    /** The ticks that the egg incubated since the arm last turned it. */
    int turnWait;

    /** The ticks in a row in which the egg did not incubate. */
    int stall;

    /** Empties the place. */
    void clear() {
        kind = EggKind.NONE;
        spot = null;
        species = null;
        spin = 0;
        turnWait = 0;
        stall = 0;
    }
}
