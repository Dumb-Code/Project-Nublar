package net.dumbcode.projectnublar.machine.layout;

import java.util.Objects;
import java.util.function.Predicate;
import net.minecraft.world.item.ItemStack;

/**
 * One slot of a machine layout: where the screen draws it, what it is for and what outside code
 * (a hopper, a pipe) may do with it.
 *
 * @param id             the permanent lower snake case name of the slot, unique in the layout
 * @param index          the slot's index in the machine inventory; entry i of a layout has index i
 * @param x              the slot's left edge on the screen, in GUI pixels from the screen's left
 * @param y              the slot's top edge on the screen, in GUI pixels from the screen's top
 * @param role           what the slot is for
 * @param accepts        the test an item must pass to go into the slot
 * @param outsideInsert  true when outside code may put items in; never for an extract-only role
 * @param outsideExtract true when outside code may take items out
 * @param sideMask       the world faces that outside code may use, one bit per
 *                       {@code Direction.get3DDataValue()}; {@link #ALL_SIDES} for every face
 */
public record SlotEntry(String id, int index, int x, int y, SlotRole role,
        Predicate<ItemStack> accepts, boolean outsideInsert, boolean outsideExtract, int sideMask) {
    /** The side mask that opens the slot on all six faces. */
    public static final int ALL_SIDES = 0b111111;

    /**
     * Checks the entry.
     *
     * @throws IllegalArgumentException when the id is blank, an extract-only role takes outside
     *                                  insert or the side mask has a bit outside {@link #ALL_SIDES}
     */
    public SlotEntry {
        if (Objects.requireNonNull(id, "id").isBlank()) {
            throw new IllegalArgumentException("slot " + index + " has a blank id");
        }
        Objects.requireNonNull(role, "role");
        Objects.requireNonNull(accepts, "accepts");
        if (role.extractOnly() && outsideInsert) {
            throw new IllegalArgumentException(
                    "slot " + index + ": role " + role + " is extract only, so no outside insert");
        }
        if ((sideMask & ~ALL_SIDES) != 0) {
            throw new IllegalArgumentException(
                    "slot " + index + ": side mask " + Integer.toBinaryString(sideMask)
                            + " has a bit above the six faces");
        }
    }

    /**
     * Returns true when the slot lets the item in: the role is not extract only and the
     * {@code accepts} test passes. The machine's container ({@code canPlaceItem}), which hoppers
     * and the loaders' item wrappers ask, and the player's menu slot ({@code MachineSlot}) both
     * use it.
     *
     * @param stack the item to put in
     * @return true when the slot takes the item
     */
    public boolean canInsert(ItemStack stack) {
        return !this.role.extractOnly() && this.accepts.test(stack);
    }
}
