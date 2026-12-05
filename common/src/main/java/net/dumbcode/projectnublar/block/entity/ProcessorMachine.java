package net.dumbcode.projectnublar.block.entity;

import java.util.List;
import java.util.function.Predicate;
import net.dumbcode.projectnublar.item.FilterItem;
import net.dumbcode.projectnublar.item.FossilItem;
import net.dumbcode.projectnublar.item.TankItem;
import net.dumbcode.projectnublar.machine.AssembledMachineItem;
import net.dumbcode.projectnublar.machine.MachineBlockEntity;
import net.dumbcode.projectnublar.machine.MachineDefinition;
import net.dumbcode.projectnublar.machine.MachinePart;
import net.dumbcode.projectnublar.machine.MachineSounds;
import net.dumbcode.projectnublar.machine.UpgradeKind;
import net.dumbcode.projectnublar.machine.UpgradeSlot;
import net.dumbcode.projectnublar.machine.layout.MachineLayout;
import net.dumbcode.projectnublar.machine.layout.SlotEntry;
import net.dumbcode.projectnublar.machine.layout.SlotRole;
import net.dumbcode.projectnublar.machine.rule.MachineIssue;
import net.dumbcode.projectnublar.registry.DataComponentInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.dumbcode.projectnublar.registry.SoundInit;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Parts, inventory and upgrade contracts for the Fossil Processor. */
public final class ProcessorMachine {
    /** Registry name of the master. */
    public static final String NAME = "processor";

    /** Assembly index of the base. */
    public static final int BASE = 0;

    /** Assembly index of the body. */
    public static final int BODY = 1;

    /** Assembly index of the lid. */
    public static final int LID = 2;

    /** Assembly index of the tanks. */
    public static final int TANKS = 3;

    /** Upgrade index of the tank. */
    public static final int TANK_UPGRADE = 0;

    /** Upgrade index of the chip. */
    public static final int CHIP_UPGRADE = 1;

    private static final UpgradeSlot TANK_SLOT = new UpgradeSlot("tank", 13, UpgradeKind.TANK);
    private static final UpgradeSlot CHIP_SLOT = new UpgradeSlot("chip", 14, UpgradeKind.CHIP);
    private static final int RIG_RUNS = 4;

    /** Slot coordinates and accepted stacks, in inventory order. */
    public static final MachineLayout LAYOUT = layout();

    /** Shared registration and assembly definition. */
    public static final MachineDefinition DEFINITION =
            MachineDefinition.builder(NAME)
                    .rows(3)
                    .columns(2)
                    .depth(2)
                    .part(new MachinePart("base", "base", 0, base()))
                    .part(new MachinePart("body", "body", 1 << BASE, body()))
                    .part(new MachinePart("lid", "lid", (1 << BASE) | (1 << BODY), lid()))
                    .part(
                            new MachinePart(
                                    "tanks",
                                    "tanks",
                                    (1 << BASE) | (1 << BODY) | (1 << LID),
                                    tanks()))
                    .layout(LAYOUT)
                    .upgrade(TANK_SLOT)
                    .upgrade(CHIP_SLOT)
                    .bestUpgrades(
                            List.of(
                                    () -> ItemInit.DIAMOND_TANK_UPGRADE.get(),
                                    () -> ItemInit.DIAMOND_COMPUTER_CHIP.get()))
                    .onCreativePlace(ProcessorMachine::onCreativePlace)
                    .rig(ProcessorMachine::rig)
                    .sounds(
                            new MachineSounds(
                                    SoundInit.PROCESSOR_START,
                                    SoundInit.PROCESSOR_RUN,
                                    SoundInit.PROCESSOR_FINISHED,
                                    SoundInit.PROCESSOR_POWER_DOWN))
                    .energyCapacityFe(1000)
                    .tasks(1)
                    .raisedIssues(
                            (1 << MachineIssue.NO_POWER.bit())
                                    | (1 << MachineIssue.NO_INPUT.bit())
                                    | (1 << MachineIssue.WRONG_FILTER.bit())
                                    | (1 << MachineIssue.OUTPUT_FULL.bit()))
                    .build();

    private ProcessorMachine() {
        throw new AssertionError("No instances");
    }

    private static MachineLayout layout() {
        var builder = MachineLayout.builder(NAME).size(176, 222).inventoryAt(8, 140);
        builder.slot(slot(0, 22, 40, SlotRole.FLUID, stack -> stack.is(Items.WATER_BUCKET)));
        builder.slot(
                slot(1, 80, 18, SlotRole.INPUT, stack -> ProcessorInput.matching(stack) != null));
        builder.slot(slot(2, 136, 40, SlotRole.INPUT, ProcessorMachine::plainTube));
        for (int i = 0; i < ProcessorBlockEntity.OUTPUT_SLOT_COUNT; i++) {
            builder.slot(
                    slot(
                            ProcessorBlockEntity.OUTPUT_SLOT_START + i,
                            59 + 21 * (i % 3),
                            66 + 21 * (i / 3),
                            SlotRole.OUTPUT,
                            stack -> false));
        }
        builder.slot(
                slot(
                        12,
                        22,
                        19,
                        SlotRole.ENVIRONMENT,
                        stack -> stack.getItem() instanceof FilterItem));
        builder.slot(
                slot(
                        13,
                        136,
                        87,
                        SlotRole.ENVIRONMENT,
                        stack ->
                                stack.getItem() instanceof TankItem tank
                                        && tank.tier() >= 1
                                        && tank.tier() <= 3));
        builder.slot(slot(14, 136, 108, SlotRole.ENVIRONMENT, CHIP_SLOT::accepts));
        return builder.build();
    }

    private static void onCreativePlace(
            MachineBlockEntity machine, AssembledMachineItem.Variant variant) {
        if (variant == AssembledMachineItem.Variant.MAX_UPGRADED) {
            fillTank(machine);
        }
    }

    private static void rig(MachineBlockEntity machine) {
        machine.setItem(
                ProcessorBlockEntity.SLOT_FILTER, new ItemStack(ItemInit.IRON_FILTER.get()));
        machine.setItem(
                ProcessorBlockEntity.SLOT_TEST_TUBE,
                new ItemStack(ItemInit.TEST_TUBE_ITEM.get(), RIG_RUNS));
        machine.setItem(
                ProcessorBlockEntity.SLOT_INPUT,
                FossilItem.pristineRexSkull().copyWithCount(RIG_RUNS));
        fillTank(machine);
        var energy = machine.getEnergyStorage();
        energy.setEnergy(energy.getCapacity());
    }

    private static void fillTank(MachineBlockEntity machine) {
        var tank = machine.getFluidTank();
        tank.fill(0, Fluids.WATER, tank.getCapacity(0), false);
    }

    static boolean plainTube(ItemStack stack) {
        return stack.is(ItemInit.TEST_TUBE_ITEM.get())
                && !stack.has(DataComponentInit.DNA_DATA.get())
                && !stack.has(DataComponentInit.DINO_DATA.get())
                && !stack.has(DataComponentInit.EMBRYO.get());
    }

    private static SlotEntry slot(
            int index, int x, int y, SlotRole role, Predicate<ItemStack> accepts) {
        boolean insert =
                role == SlotRole.FLUID
                        || role == SlotRole.INPUT
                        || index == ProcessorBlockEntity.SLOT_FILTER;
        boolean extract = role == SlotRole.FLUID || role == SlotRole.OUTPUT;
        return new SlotEntry(index, x, y, role, accepts, insert, extract, SlotEntry.ALL_SIDES);
    }

    private static VoxelShape base() {
        return Shapes.or(
                Shapes.box(-0.75, 0, 0.375, 0.75, 0.75, 1.875),
                Shapes.box(0.75, 0, 0.375, 1.0625, 0.125, 1.875),
                Shapes.box(0.71875, 0.375, 0.40625, 1.03125, 0.5, 1.84375),
                Shapes.box(-0.5625, 0.0015625, 0.1875, -0.0625, 0.875, 0.5),
                Shapes.box(0.125, 0.0015625, 0.125, 0.5625, 0.75, 0.5),
                Shapes.box(-1.03125, 0.3125, 0.40625, -0.71875, 0.4375, 1.84375),
                Shapes.box(-1.0625, 0, 0.375, -0.75, 0.125, 1.875),
                Shapes.box(0.25, 0.25, 1.875, 0.75, 0.75, 2),
                Shapes.box(-0.75, 0.25, 1.875, -0.25, 0.75, 2));
    }

    private static VoxelShape body() {
        return Shapes.or(
                Shapes.box(-0.625, 0.75, 0.5, 0.625, 2.5625, 1.75),
                Shapes.box(-0.5625, 0.875, 0.375, -0.0625, 1.25, 0.5),
                Shapes.box(-0.5625, 1.5, 0.41875, -0.1875, 2, 0.54375),
                Shapes.box(-0.3125, 1.5625, 0.4140625, -0.25, 1.9375, 0.415625),
                Shapes.box(-0.5, 1.5625, 0.4140625, -0.4375, 1.9375, 0.415625),
                Shapes.box(-0.0625, 1.5, 0.4140625, 0.5625, 2, 0.415625),
                Shapes.box(-0.0625, 1.5, 0.41875, 0.5625, 2, 0.54375),
                Shapes.box(-0.5625, 0.875, 0.3125, -0.0625, 1, 0.375),
                Shapes.box(
                        -0.5640624999999999, 0.875, 0.1875, -0.06093749999999987, 1.29375, 0.3125),
                Shapes.box(0.12343749999999998, 0.75, 0.125, 0.5640624999999999, 1.1453125, 0.25),
                Shapes.box(0.4375, 0.9375, 0.4984375, 0.5625, 1.4375, 0.5),
                Shapes.box(0, 0.9375, 0.4984375, 0.125, 1.4375, 0.5));
    }

    private static VoxelShape lid() {
        return Shapes.box(-0.75, 2.5625, 0.375, 0.75, 2.75, 1.875);
    }

    private static VoxelShape tanks() {
        return Shapes.or(
                Shapes.box(0.75, 0.125, 0.4375, 1, 0.625, 0.6875),
                Shapes.box(-1, 0.125, 0.4375, -0.75, 0.625, 0.6875));
    }
}
