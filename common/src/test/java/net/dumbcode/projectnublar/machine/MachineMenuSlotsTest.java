package net.dumbcode.projectnublar.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.block.entity.ProcessorBlockEntity;
import net.dumbcode.projectnublar.block.entity.ProcessorMachine;
import net.dumbcode.projectnublar.block.entity.SequencerMachine;
import net.dumbcode.projectnublar.gametest.machine.TestMachine;
import net.dumbcode.projectnublar.machine.layout.SlotEntry;
import net.minecraft.core.Holder;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The machine slots of a menu come from the layout record: count, order, place and the rules. */
class MachineMenuSlotsTest {

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    /**
     * A stack whose item has no components. The item components are bound only when a world
     * loads, so {@code new ItemStack(Items.STONE)} fails in a unit test.
     */
    private static ItemStack stack(Item item) {
        return new ItemStack(Holder.direct(item), 1);
    }

    private static List<Slot> testMachineSlots() {
        return MachineMenu.machineSlots(TestMachine.DEFINITION, new SimpleContainer(4),
                slot -> true);
    }

    @Test
    void slotCountEqualsTheLayout() {
        SimpleContainer container = new SimpleContainer(4);

        List<Slot> slots = MachineMenu.machineSlots(TestMachine.DEFINITION, container,
                slot -> true);

        List<SlotEntry> entries = TestMachine.LAYOUT.slots();
        assertEquals(entries.size(), slots.size());
        for (int i = 0; i < slots.size(); i++) {
            Slot slot = slots.get(i);
            SlotEntry entry = entries.get(i);
            assertSame(container, slot.container, "the container of slot " + i);
            assertEquals(i, slot.getContainerSlot(), "the container index of slot " + i);
            assertEquals(entry.x(), slot.x, "x of slot " + i);
            assertEquals(entry.y(), slot.y, "y of slot " + i);
        }
    }

    @Test
    void anOutputSlotTakesNothing() {
        // The output entry accepts any item, so only its extract-only role can refuse.
        Slot output = testMachineSlots().get(TestMachine.SLOT_OUTPUT);

        assertFalse(output.mayPlace(stack(Items.STONE)));
        assertFalse(output.mayPlace(stack(Items.COBBLESTONE)));
    }

    @Test
    void anUpgradeSlotHoldsOneItem() {
        List<Slot> slots = testMachineSlots();

        assertEquals(MachineSlot.UPGRADE_STACK_LIMIT,
                slots.get(TestMachine.SLOT_CHIP).getMaxStackSize());
        assertEquals(MachineSlot.UPGRADE_STACK_LIMIT,
                slots.get(TestMachine.SLOT_TANK).getMaxStackSize());
        assertEquals(Item.ABSOLUTE_MAX_STACK_SIZE,
                slots.get(TestMachine.SLOT_INPUT).getMaxStackSize());
    }

    @Test
    void aChipIsAnUpgradeButAFilterAndADriveAreNot() {
        assertTrue(MachineMenu.isUpgradeSlot(ProcessorMachine.DEFINITION,
                ProcessorBlockEntity.SLOT_CHIP_UPGRADE));
        assertFalse(MachineMenu.isUpgradeSlot(ProcessorMachine.DEFINITION,
                ProcessorBlockEntity.SLOT_FILTER));
        assertTrue(MachineMenu.isUpgradeSlot(SequencerMachine.DEFINITION,
                SequencerMachine.SLOT_CHIP));
        assertFalse(MachineMenu.isUpgradeSlot(SequencerMachine.DEFINITION,
                SequencerMachine.SLOT_STORAGE));
    }

    @Test
    void theInputSlotTakesOnlyItsItem() {
        Slot input = testMachineSlots().get(TestMachine.SLOT_INPUT);

        assertTrue(input.mayPlace(stack(Items.COBBLESTONE)));
        assertFalse(input.mayPlace(stack(Items.STONE)));
        assertFalse(input.mayPlace(stack(Items.STICK)));
    }

    @Test
    void aSlotIsActiveWhileTheMenuHookSaysSo() {
        // The menu's hook, isSlotActive, gets the slot's index; here only the chip slot is off.
        List<Slot> slots = MachineMenu.machineSlots(TestMachine.DEFINITION, new SimpleContainer(4),
                slot -> slot != TestMachine.SLOT_CHIP);

        for (Slot slot : slots) {
            assertEquals(slot.getContainerSlot() != TestMachine.SLOT_CHIP, slot.isActive(),
                    "isActive of slot " + slot.getContainerSlot());
        }
    }
}
