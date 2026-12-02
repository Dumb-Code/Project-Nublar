/**
 * The slot layout of a machine: {@code MachineLayout} holds the screen size, the player inventory
 * position and one {@code SlotEntry} per slot, and each entry has a {@code SlotRole}. One layout
 * record drives the menu, the screen, the item handler and any recipe viewer.
 * <p>
 * Entry i of a layout has index i; the record refuses a list that breaks this. A saved inventory
 * of another size goes through {@code MachineLayout.fit}, which resizes it and warns once.
 * <p>
 * This package never imports {@code net.dumbcode.projectnublar.machine}: the machine package
 * uses the layout, not the other way round.
 * <p>
 * Types in this package are not null unless marked {@code @Nullable}; NullAway checks this at
 * compile time.
 */
@NullMarked
package net.dumbcode.projectnublar.machine.layout;

import org.jspecify.annotations.NullMarked;
