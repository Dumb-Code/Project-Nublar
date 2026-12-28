package net.dumbcode.projectnublar.gametest.machine;

import java.util.List;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.machine.MachineBlockEntity;
import net.dumbcode.projectnublar.machine.MachineDefinition;
import net.dumbcode.projectnublar.machine.MachinePart;
import net.dumbcode.projectnublar.machine.MachineSounds;
import net.dumbcode.projectnublar.machine.UpgradeKind;
import net.dumbcode.projectnublar.machine.UpgradeSlot;
import net.dumbcode.projectnublar.machine.layout.MachineLayout;
import net.dumbcode.projectnublar.machine.layout.SlotEntry;
import net.dumbcode.projectnublar.machine.layout.SlotRole;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.shapes.Shapes;

/**
 * The definition of the GameTest-only test machine ({@code projectnublar:gametest_machine}, T7):
 * 2 rows, 1 column and 1 deep; the {@code base} part on the master cell and the {@code top} part
 * on the cell above, which needs the base. Its slots: 0 input (cobblestone only, a hopper may put
 * it in), 1 output (a hopper may take it out), 2 chip and 3 tank (upgrades). Energy buffer
 * 6,000 FE. One task ({@code TestMachineBlockEntity}). Vanilla click sounds stand for its work
 * sounds, and the Processor's tab sprites stand for its linked-machine tab. Its rig
 * ({@code /projectnublar machine rig}) puts {@link #RIG_COBBLESTONE} cobblestone in slot 0 and
 * fills the buffer; its best upgrades are the diamond chip and the diamond tank. These are fixture
 * values, not game balance; the slot positions are the vanilla furnace's.
 * <p>
 * Nothing here touches a registry when the class loads, so unit tests can read the layout.
 */
public final class TestMachine {
    /** The machine's name and block id. */
    public static final String NAME = "gametest_machine";
    /** The index of the {@code base} part. */
    public static final int BASE = 0;
    /** The index of the {@code top} part. */
    public static final int TOP = 1;
    /** The input slot: cobblestone only. */
    public static final int SLOT_INPUT = 0;
    /** The output slot. */
    public static final int SLOT_OUTPUT = 1;
    /** The computer chip upgrade slot. */
    public static final int SLOT_CHIP = 2;
    /** The tank upgrade slot. */
    public static final int SLOT_TANK = 3;
    /**
     * The energy buffer in FE, a fixture value. At the default draw (20 FE per tick) it holds 300
     * ticks of the base draw, more than the 100 ticks ({@code power.unpowered_run_ticks}) that a
     * machine runs on its own charge (lead, 2026-12-02). So with no energy coming in, the
     * five-second rule stops a base-tier job, not an empty buffer, and a test that runs a whole
     * 200-tick job needs a supply.
     */
    public static final int ENERGY_CAPACITY_FE = 6_000;

    /** The cobblestone that the rig puts in slot 0, a fixture value. */
    public static final int RIG_COBBLESTONE = 8;

    /** The index of the chip slot in the definition's upgrade slots, for {@code tier}. */
    public static final int CHIP_UPGRADE = 0;

    /** The chip upgrade slot, on layout entry {@link #SLOT_CHIP}. */
    public static final UpgradeSlot CHIP_SLOT =
            new UpgradeSlot("chip", SLOT_CHIP, UpgradeKind.CHIP);
    /** The tank upgrade slot, on layout entry {@link #SLOT_TANK}. */
    public static final UpgradeSlot TANK_SLOT =
            new UpgradeSlot("tank", SLOT_TANK, UpgradeKind.TANK);

    /**
     * The work sounds: four vanilla clicks, fixture values (T7). Each is its own supplier, so the
     * test machine tells them apart by identity. A supplier reads its event only when it plays.
     */
    public static final MachineSounds SOUNDS = new MachineSounds(
            () -> SoundEvents.STONE_BUTTON_CLICK_ON,
            () -> SoundEvents.UI_BUTTON_CLICK.value(),
            () -> SoundEvents.LEVER_CLICK,
            () -> SoundEvents.STONE_BUTTON_CLICK_OFF);

    /**
     * The slot layout. The upgrade entries repeat their upgrade slot's kind test, so a slot takes
     * only its own kind of upgrade.
     */
    public static final MachineLayout LAYOUT = MachineLayout.builder(NAME)
            .slot(new SlotEntry("input", SLOT_INPUT, 56, 17, SlotRole.INPUT,
                    stack -> stack.is(Items.COBBLESTONE), true, false, SlotEntry.ALL_SIDES))
            .slot(new SlotEntry("output", SLOT_OUTPUT, 116, 35, SlotRole.OUTPUT,
                    stack -> true, false, true, SlotEntry.ALL_SIDES))
            .slot(new SlotEntry("chip", SLOT_CHIP, 56, 53, SlotRole.ENVIRONMENT,
                    CHIP_SLOT::accepts, false, false, SlotEntry.ALL_SIDES))
            .slot(new SlotEntry("tank", SLOT_TANK, 8, 53, SlotRole.ENVIRONMENT,
                    TANK_SLOT::accepts, false, false, SlotEntry.ALL_SIDES))
            .build();

    /** The test machine's definition. */
    public static final MachineDefinition DEFINITION = MachineDefinition.builder(NAME)
            .rows(2)
            .part(new MachinePart("base", "base", 0, Shapes.box(0, 0, 0, 1, 1, 1),
                    false))
            .part(new MachinePart("top", "top", 1 << BASE, Shapes.box(0, 1, 0, 1, 2, 1),
                    false))
            .layout(LAYOUT)
            .upgrade(CHIP_SLOT)
            .upgrade(TANK_SLOT)
            .energyCapacityFe(ENERGY_CAPACITY_FE)
            .tasks(1)
            .sounds(SOUNDS)
            .tabSprites(Constants.modLoc("machine/tab_processor_active"),
                    Constants.modLoc("machine/tab_processor_inactive"))
            .rig(TestMachine::rig)
            .bestUpgrades(List.of(
                    () -> ItemInit.DIAMOND_COMPUTER_CHIP.get(),
                    () -> ItemInit.DIAMOND_TANK_UPGRADE.get()))
            .build();

    private TestMachine() {
        throw new AssertionError("No instances");
    }

    /** The rig: {@link #RIG_COBBLESTONE} cobblestone in slot 0 and a full energy buffer. */
    private static void rig(MachineBlockEntity machine) {
        machine.setItem(SLOT_INPUT, new ItemStack(Items.COBBLESTONE, RIG_COBBLESTONE));
        machine.getEnergyStorage().setEnergy(ENERGY_CAPACITY_FE);
    }
}
