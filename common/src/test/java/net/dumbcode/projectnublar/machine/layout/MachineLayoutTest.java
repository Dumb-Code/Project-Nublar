package net.dumbcode.projectnublar.machine.layout;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import net.dumbcode.projectnublar.TestBootstrap;
import net.minecraft.core.Holder;
import net.minecraft.core.NonNullList;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The layout record of a machine: the index rule, the extract-only roles and the resize rule. */
class MachineLayoutTest {
    private static final Predicate<ItemStack> ANY = stack -> true;

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    /**
     * A stack whose item has no components. The item components are bound only when a world
     * loads, so {@code new ItemStack(Items.STONE)} fails in a unit test.
     */
    private static ItemStack stack(Item item, int count) {
        return new ItemStack(Holder.direct(item), count);
    }

    private static SlotEntry input(int index) {
        return input("input_" + index, index);
    }

    private static SlotEntry input(String id, int index) {
        return new SlotEntry(id, index, 10 + index * 18, 20, SlotRole.INPUT, ANY, true, false,
                SlotEntry.ALL_SIDES);
    }

    private static MachineLayout layoutOf(int slotCount) {
        MachineLayout.Builder builder = MachineLayout.builder("fitting");
        for (int i = 0; i < slotCount; i++) {
            builder.slot(input(i));
        }
        return builder.build();
    }

    @Test
    void entryIMustHaveIndexI() {
        IllegalArgumentException thrown = assertThrows(IllegalArgumentException.class,
                () -> MachineLayout.builder("gapped").slot(input(0)).slot(input(2)).build());

        assertTrue(thrown.getMessage().contains("gapped"), thrown.getMessage());
        assertTrue(thrown.getMessage().contains("entry 1"), thrown.getMessage());
    }

    @Test
    void twoSlotsWithOneIdAreRefused() {
        var builder = MachineLayout.builder("pair").slot(input("left", 0));
        assertDoesNotThrow(() -> builder.slot(input("right", 1)).build());

        assertThrows(IllegalArgumentException.class, () -> MachineLayout.builder("pair")
                .slot(input("left", 0)).slot(input("left", 1)).build());
    }

    @Test
    void aSlotIdCannotBeBlank() {
        assertDoesNotThrow(() -> input("input", 0));
        assertThrows(IllegalArgumentException.class, () -> input("  ", 0));
    }

    @Test
    void outputSlotRefusesOutsideInsert() {
        assertThrows(IllegalArgumentException.class, () -> new SlotEntry("output", 0, 0, 0,
                SlotRole.OUTPUT, ANY, true, true, SlotEntry.ALL_SIDES));
        assertThrows(IllegalArgumentException.class, () -> new SlotEntry("result", 0, 0, 0,
                SlotRole.RESULT, ANY, true, false, SlotEntry.ALL_SIDES));
        assertDoesNotThrow(() -> new SlotEntry("output", 0, 0, 0, SlotRole.OUTPUT, ANY, false, true,
                SlotEntry.ALL_SIDES));
    }

    @Test
    void defaultsAre176By166() {
        MachineLayout layout = MachineLayout.builder("plain").build();

        assertEquals(176, layout.width());
        assertEquals(166, layout.height());
        assertEquals(8, layout.inventoryX());
        assertEquals(84, layout.inventoryY());
        assertTrue(layout.slots().isEmpty());
    }

    @Test
    void theSlotListIsACopy() {
        List<SlotEntry> entries = new ArrayList<>(List.of(input(0)));
        MachineLayout layout = new MachineLayout("copied", 176, 166, entries, 8, 84);

        entries.add(input(1));

        assertEquals(1, layout.slots().size());
    }

    @Test
    void aSavedInventoryOfAnotherSizeFitsAndWarnsOnce() {
        MachineLayout layout = layoutOf(4);
        ItemStack cobblestone = stack(Items.COBBLESTONE, 5);
        ItemStack stone = stack(Items.STONE, 2);
        NonNullList<ItemStack> savedTwo = NonNullList.withSize(2, ItemStack.EMPTY);
        savedTwo.set(0, cobblestone);
        savedTwo.set(1, stone);
        List<String> warnings = new ArrayList<>();

        NonNullList<ItemStack> fitted = layout.fit(savedTwo, warnings::add);

        assertEquals(4, fitted.size());
        assertSame(cobblestone, fitted.get(0));
        assertSame(stone, fitted.get(1));
        assertTrue(fitted.get(2).isEmpty());
        assertTrue(fitted.get(3).isEmpty());
        assertEquals(1, warnings.size());
        String warning = warnings.get(0);
        assertTrue(warning.contains("fitting") &&warning.contains("2") && warning.contains("4"),
                warning);

        warnings.clear();
        NonNullList<ItemStack> sameSize = layout.fit(NonNullList.withSize(4, ItemStack.EMPTY),
                warnings::add);

        assertEquals(4, sameSize.size());
        assertTrue(warnings.isEmpty());
    }

    @Test
    void aLongerSavedInventoryKeepsTheFirstSlots() {
        MachineLayout layout = layoutOf(1);
        ItemStack cobblestone = stack(Items.COBBLESTONE, 5);
        NonNullList<ItemStack> savedThree = NonNullList.withSize(3, ItemStack.EMPTY);
        savedThree.set(0, cobblestone);
        List<String> warnings = new ArrayList<>();

        NonNullList<ItemStack> fitted = layout.fit(savedThree, warnings::add);

        assertEquals(1, fitted.size());
        assertSame(cobblestone, fitted.get(0));
        assertEquals(1, warnings.size());
    }

    @Test
    void beyondGivesTheStacksPastTheLastSlot() {
        MachineLayout layout = layoutOf(2);
        NonNullList<ItemStack> saved = NonNullList.withSize(5, ItemStack.EMPTY);
        saved.set(1, stack(Items.STONE, 1));
        ItemStack first = stack(Items.COBBLESTONE, 5);
        ItemStack last = stack(Items.STONE, 2);
        saved.set(2, first);
        saved.set(4, last);

        List<ItemStack> beyond = layout.beyond(saved);

        assertEquals(List.of(first, last), beyond);
        assertThrows(UnsupportedOperationException.class, beyond::clear);
    }

    @Test
    void beyondOfAShorterSaveIsEmpty() {
        NonNullList<ItemStack> saved = NonNullList.withSize(1, stack(Items.STONE, 3));
        assertTrue(layoutOf(2).beyond(saved).isEmpty());
        assertTrue(layoutOf(1).beyond(saved).isEmpty());
    }

    @Test
    void describeNamesEverySlot() {
        MachineLayout layout = MachineLayout.builder("described")
                .slot(new SlotEntry("input", 0, 56, 35, SlotRole.INPUT, ANY, true, false,
                        SlotEntry.ALL_SIDES))
                .slot(new SlotEntry("output", 1, 116, 35, SlotRole.OUTPUT, ANY, false, true, 1))
                .slot(new SlotEntry("chip", 2, 8, 8, SlotRole.ENVIRONMENT, ANY, false, false, 0))
                .build();

        String[] lines = layout.describe().split("\n");

        assertEquals(3, lines.length);
        assertTrue(lines[0].startsWith("slot 0:") && lines[0].contains("x 56")
                && lines[0].contains("y 35") && lines[0].contains("INPUT")
                && lines[0].contains("outside insert yes") && lines[0].contains("sides all"),
                lines[0]);
        assertTrue(lines[1].startsWith("slot 1:") && lines[1].contains("x 116")
                && lines[1].contains("OUTPUT") && lines[1].contains("outside extract yes")
                && lines[1].contains("sides down"), lines[1]);
        assertTrue(lines[2].startsWith("slot 2:") && lines[2].contains("ENVIRONMENT")
                && lines[2].contains("sides none"), lines[2]);
    }
}
