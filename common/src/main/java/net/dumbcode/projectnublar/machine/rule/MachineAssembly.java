package net.dumbcode.projectnublar.machine.rule;

import java.util.Objects;

/**
 * The order in which a player places the parts of a machine. A parts mask holds one bit per
 * part index: bit {@code i} is set when part {@code i} is placed. A part may go on only when every
 * part that it needs is placed, so parts with the same needs go on in any order.
 */
public final class MachineAssembly {
    /** The bits of a parts mask; bit 31 is left out, so a mask of placed parts is never below 0. */
    private static final int MASK_BITS = Integer.SIZE - 1;

    private MachineAssembly() {
        throw new AssertionError("No instances");
    }

    /**
     * Returns whether a part can go on the machine now: it is not placed yet, and every part that
     * it needs is placed.
     *
     * @param placedMask   the parts that are placed, one bit per part index
     * @param part         the index of the part to place, 0 to 30
     * @param requiresMask the parts that this part needs, one bit per part index
     * @return true when the part's bit is clear and every bit of {@code requiresMask} is set
     * @throws IndexOutOfBoundsException if {@code part} is below 0 or above 30
     */
    public static boolean canPlace(int placedMask, int part, int requiresMask) {
        Objects.checkIndex(part, MASK_BITS);
        boolean placed = (placedMask & (1 << part)) != 0;
        return !placed && (placedMask & requiresMask) == requiresMask;
    }

    /**
     * Returns the lowest part index that is needed but not placed: the part that a refused
     * placement names to the player.
     *
     * @param placedMask   the parts that are placed, one bit per part index
     * @param requiresMask the parts that are needed, one bit per part index
     * @return the index of the lowest bit that is set in {@code requiresMask} and clear in
     *         {@code placedMask}, or -1 when no needed part is missing
     */
    public static int firstMissing(int placedMask, int requiresMask) {
        int missing = requiresMask & ~placedMask;
        return missing == 0 ? -1 : Integer.numberOfTrailingZeros(missing);
    }

    /**
     * Returns whether every part of a machine is placed. Bits for part indices at or above
     * {@code partCount} do not count: a command can set any value in a block state.
     *
     * @param placedMask the parts that are placed, one bit per part index
     * @param partCount  the number of parts of the machine, 1 to 31
     * @return true when bits 0 to {@code partCount - 1} are all set
     * @throws IllegalArgumentException if {@code partCount} is below 1 or above 31
     */
    public static boolean isComplete(int placedMask, int partCount) {
        if (partCount < 1 || partCount > MASK_BITS) {
            throw new IllegalArgumentException("part count " + partCount
                    + "; a parts mask holds 1 to " + MASK_BITS + " parts");
        }
        int allParts = (1 << partCount) - 1;
        return (placedMask & allParts) == allParts;
    }
}
