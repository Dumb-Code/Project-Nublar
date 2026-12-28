package net.dumbcode.projectnublar.client.machine;

import net.dumbcode.projectnublar.machine.MachineDefinition;
import net.dumbcode.projectnublar.machine.rule.MachineDye;
import net.minecraft.world.item.DyeColor;

/**
 * The passes that draw the dye mask of one machine in a frame: one for each colour that its parts
 * have. A machine of one colour has one pass of the whole model, and a machine without dye has
 * none. A renderer reuses one instance, so a frame makes no objects. Render thread only.
 */
final class DyePasses {
    /** The {@link #parts} of a pass that draws every bone. */
    static final int WHOLE_MODEL = -1;

    private final int[] parts = new int[MachineDefinition.MAX_PARTS];
    private final DyeColor[] colours = new DyeColor[MachineDefinition.MAX_PARTS];
    private int count;

    /**
     * Works out the passes of this frame, in the order of their first parts.
     *
     * @param dye the colours of the machine
     * @param painted the placed parts that take a dye, one bit per part index
     */
    void select(MachineDye dye, int painted) {
        count = 0;
        int left = painted;
        while (left != 0) {
            DyeColor colour = dye.body(Integer.numberOfTrailingZeros(left));
            int same = 0;
            for (int part = 0; part < parts.length; part++) {
                if ((left & 1 << part) != 0 && dye.body(part) == colour) {
                    same |= 1 << part;
                }
            }
            left &= ~same;
            if (colour != null) {
                parts[count] = same == painted ? WHOLE_MODEL : same;
                colours[count] = colour;
                count++;
            }
        }
    }

    /** Returns the number of passes in this frame. */
    int count() {
        return count;
    }

    /** Returns the parts that a pass draws, one bit per part index, or {@link #WHOLE_MODEL}. */
    int parts(int pass) {
        return parts[pass];
    }

    /** Returns the dye of a pass. */
    DyeColor colour(int pass) {
        return colours[pass];
    }
}
