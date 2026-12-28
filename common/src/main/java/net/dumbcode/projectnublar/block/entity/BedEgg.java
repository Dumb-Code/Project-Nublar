package net.dumbcode.projectnublar.block.entity;

import net.dumbcode.projectnublar.incubator.rule.ArmEvent;
import net.dumbcode.projectnublar.incubator.rule.EggKind;
import net.dumbcode.projectnublar.incubator.rule.EggSpot;
import net.minecraft.util.RandomSource;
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

    /**
     * The egg's turn about its long axis at rest: 0, 90, 180 or 270 degrees. The boxes of an egg
     * are the same at all four, so the fit rule holds at each.
     */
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

    /** Gives the egg one of the four turns about its long axis in which it can rest. */
    void drawSpin(RandomSource random) {
        spin = random.nextInt(4) * ArmEvent.QUARTER_TURN;
    }

    /**
     * Writes the spots of the bed with no gap.
     *
     * @param skippedPlace a place whose egg is left out, or -1
     * @param spots gets the spots
     * @return the number of spots
     */
    static int writeSpots(BedEgg[] bed, int skippedPlace, EggSpot[] spots) {
        int count = 0;
        for (int place = 0; place < bed.length; place++) {
            EggSpot spot = bed[place].spot;
            if (spot != null && place != skippedPlace) {
                spots[count++] = spot;
            }
        }
        return count;
    }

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
