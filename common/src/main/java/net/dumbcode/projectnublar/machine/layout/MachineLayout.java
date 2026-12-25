package net.dumbcode.projectnublar.machine.layout;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.function.Consumer;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.world.item.ItemStack;

/**
 * The slot layout of one machine. One record drives the menu, the screen, the item handler and
 * any recipe viewer. Build one with {@link #builder(String)}.
 * <p>
 * A save identifies each slot by its index. Add new slots only at the end of the list.
 * Never change a slot's id or move it to another index.
 *
 * @param name       the layout's name, for warnings and the debug command
 * @param width      the screen width in GUI pixels
 * @param height     the screen height in GUI pixels
 * @param slots      the machine slots; entry i has index i
 * @param inventoryX the left edge of the player inventory on the screen, in GUI pixels
 * @param inventoryY the top edge of the player inventory on the screen, in GUI pixels
 */
public record MachineLayout(String name, int width, int height, List<SlotEntry> slots,
        int inventoryX, int inventoryY) {
    /** The vanilla container screen width. */
    public static final int DEFAULT_WIDTH = 176;
    /** The vanilla container screen height. */
    public static final int DEFAULT_HEIGHT = 166;
    /** The left edge of the player inventory on a vanilla container screen. */
    public static final int DEFAULT_INVENTORY_X = 8;
    /** The top edge of the player inventory on a vanilla container screen. */
    public static final int DEFAULT_INVENTORY_Y = 84;

    /**
     * Copies the slot list and checks the indices and ids.
     *
     * @throws IllegalArgumentException when entry i does not have index i, two ids are the same
     *                                  or the screen size is below 1 pixel
     */
    public MachineLayout {
        Objects.requireNonNull(name, "name");
        slots = List.copyOf(slots);
        if (width < 1 || height < 1) {
            throw new IllegalArgumentException(
                    "layout " + name + ": screen size " + width + " x " + height);
        }
        Set<String> ids = HashSet.newHashSet(slots.size());
        for (int i = 0; i < slots.size(); i++) {
            SlotEntry slot = slots.get(i);
            int index = slot.index();
            if (index != i) {
                throw new IllegalArgumentException(
                        "layout " + name + ": entry " + i + " has index " + index);
            }
            if (!ids.add(slot.id())) {
                throw new IllegalArgumentException(
                        "layout " + name + ": duplicate slot id " + slot.id());
            }
        }
    }

    /**
     * Starts a layout with the vanilla container screen size (176 × 166), the player inventory at
     * 8, 84 and no slots.
     *
     * @param name the layout's name
     * @return a new builder
     */
    public static Builder builder(String name) {
        return new Builder(name);
    }

    /**
     * Returns the nonempty stacks past the last slot, in saved order.
     *
     * @param saved the inventory as it was saved
     * @return an unmodifiable list of the original stacks to drop
     */
    public List<ItemStack> beyond(NonNullList<ItemStack> saved) {
        int size = this.slots.size();
        if (saved.size() <= size) {
            return List.of();
        }
        return saved.subList(size, saved.size()).stream()
                .filter(stack -> !stack.isEmpty())
                .toList();
    }

    /**
     * Fits a saved inventory to this layout. The result has one stack per slot of the layout.
     * Use {@link #beyond} to keep any extra stacks. Missing slots start empty. If the counts
     * differ, {@code warn} gets one message with the layout name and both counts. The stacks
     * are not copied.
     *
     * @param saved the inventory as it was saved
     * @param warn  gets the warning, at most once
     * @return a new list of {@code slots().size()} stacks
     */
    public NonNullList<ItemStack> fit(NonNullList<ItemStack> saved, Consumer<String> warn) {
        int size = this.slots.size();
        NonNullList<ItemStack> fitted = NonNullList.withSize(size, ItemStack.EMPTY);
        int kept = Math.min(size, saved.size());
        for (int i = 0; i < kept; i++) {
            fitted.set(i, saved.get(i));
        }
        if (saved.size() != size) {
            warn.accept("layout " + this.name + ": the saved inventory has " + saved.size()
                    + " slots and the layout has " + size + "; resized");
        }
        return fitted;
    }

    /**
     * Describes the slots for the debug command: one line per slot with its index, position,
     * role, outside insert and extract flags and the faces of its side mask.
     *
     * @return the lines, joined by {@code \n}; empty for a layout with no slots
     */
    public String describe() {
        StringBuilder text = new StringBuilder();
        for (SlotEntry entry : this.slots) {
            if (!text.isEmpty()) {
                text.append('\n');
            }
            text.append("slot ").append(entry.index())
                    .append(": x ").append(entry.x())
                    .append(", y ").append(entry.y())
                    .append(", ").append(entry.role())
                    .append(", outside insert ").append(entry.outsideInsert() ? "yes" : "no")
                    .append(", outside extract ").append(entry.outsideExtract() ? "yes" : "no")
                    .append(", sides ");
            appendSides(text, entry.sideMask());
        }
        return text.toString();
    }

    private static void appendSides(StringBuilder text, int sideMask) {
        if (sideMask == SlotEntry.ALL_SIDES) {
            text.append("all");
            return;
        }
        if (sideMask == 0) {
            text.append("none");
            return;
        }
        boolean first = true;
        for (Direction direction : Direction.values()) {
            if ((sideMask & (1 << direction.get3DDataValue())) == 0) {
                continue;
            }
            if (!first) {
                text.append(' ');
            }
            text.append(direction.getName());
            first = false;
        }
    }

    /** Builds a {@link MachineLayout}. A builder can build more than one layout. */
    public static final class Builder {
        private final String name;
        private final List<SlotEntry> slots = new ArrayList<>();
        private int width = DEFAULT_WIDTH;
        private int height = DEFAULT_HEIGHT;
        private int inventoryX = DEFAULT_INVENTORY_X;
        private int inventoryY = DEFAULT_INVENTORY_Y;

        private Builder(String name) {
            this.name = Objects.requireNonNull(name, "name");
        }

        /**
         * Sets the screen size in GUI pixels.
         *
         * @param width  the screen width
         * @param height the screen height
         * @return this builder
         */
        public Builder size(int width, int height) {
            this.width = width;
            this.height = height;
            return this;
        }

        /**
         * Sets the top-left corner of the player inventory on the screen, in GUI pixels.
         *
         * @param x the left edge
         * @param y the top edge
         * @return this builder
         */
        public Builder inventoryAt(int x, int y) {
            this.inventoryX = x;
            this.inventoryY = y;
            return this;
        }

        /**
         * Adds the next slot. Its index must be the number of slots added before it.
         *
         * @param entry the slot
         * @return this builder
         */
        public Builder slot(SlotEntry entry) {
            this.slots.add(Objects.requireNonNull(entry, "entry"));
            return this;
        }

        /**
         * Builds the layout.
         *
         * @return the layout
         * @throws IllegalArgumentException when a slot breaks the index or id rule
         */
        public MachineLayout build() {
            return new MachineLayout(this.name, this.width, this.height, this.slots,
                    this.inventoryX, this.inventoryY);
        }
    }
}
