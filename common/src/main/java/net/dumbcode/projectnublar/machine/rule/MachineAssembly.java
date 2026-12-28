package net.dumbcode.projectnublar.machine.rule;

import java.util.Objects;

/**
 * The order in which a player places the parts of a machine. A parts mask holds one bit per
 * part index: bit {@code i} is set when part {@code i} is placed. A part may go on only when every
 * part that it needs is placed, so parts with the same needs go on in any order.
 */
public final class MachineAssembly {
    /** The part index that stands for no part. */
    public static final int NO_PART = -1;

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
     *         {@code placedMask}, or {@link #NO_PART} when no needed part is missing
     */
    public static int firstMissing(int placedMask, int requiresMask) {
        int missing = requiresMask & ~placedMask;
        return missing == 0 ? NO_PART : Integer.numberOfTrailingZeros(missing);
    }

    /**
     * Returns the parts that can go on now ({@link #canPlace}).
     *
     * @param placedMask the parts that are placed, one bit per part index
     * @param requiresMasks for each part of the build, the parts that it needs
     * @return one bit per part that can go on, 0 when every part is placed
     */
    public static int placeableMask(int placedMask, int[] requiresMasks) {
        int placeable = 0;
        for (int part = 0; part < requiresMasks.length; part++) {
            if (canPlace(placedMask, part, requiresMasks[part])) {
                placeable |= 1 << part;
            }
        }
        return placeable;
    }

    /**
     * Returns the part to place next so that a held part can go on: the held part itself when it
     * fits now, else the lowest missing part on the way to it. That part can always go on now,
     * because a part needs only parts with a lower index.
     *
     * @param placedMask the parts that are placed, one bit per part index
     * @param heldPart the index of the part that the player holds
     * @param requiresMasks for each part of the build, the parts that it needs
     * @return the index of the part to place, or {@link #NO_PART} when the held part is placed
     *     already
     * @throws IndexOutOfBoundsException if the build has no part {@code heldPart}
     */
    public static int nextToward(int placedMask, int heldPart, int[] requiresMasks) {
        Objects.checkIndex(heldPart, requiresMasks.length);
        if ((placedMask & (1 << heldPart)) != 0) {
            return NO_PART;
        }
        int missing = 1 << heldPart;
        // From the held part down: the needs of a missing part all come later in this loop.
        for (int part = heldPart; part >= 0; part--) {
            if ((missing & (1 << part)) != 0) {
                missing |= requiresMasks[part] & ~placedMask;
            }
        }
        return Integer.numberOfTrailingZeros(missing);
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
