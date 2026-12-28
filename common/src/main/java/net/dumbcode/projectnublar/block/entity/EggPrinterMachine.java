package net.dumbcode.projectnublar.block.entity;

import java.util.List;
import java.util.function.Predicate;
import net.dumbcode.projectnublar.api.dinosaur.DefaultBase;
import net.dumbcode.projectnublar.item.SyringeItem;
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
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.dumbcode.projectnublar.registry.SoundInit;
import net.dumbcode.projectnublar.registry.TagInit;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Footprint, parts, slots and upgrades of the Egg Printer. */
public final class EggPrinterMachine {
    /** Registry name of the master. */
    public static final String NAME = "egg_printer";

    /** Part index for base. */
    public static final int BASE = 0;

    /** Part index for needle. */
    public static final int NEEDLE = 1;

    /** Part index for platform. */
    public static final int PLATFORM = 2;

    /** Part index for body. */
    public static final int BODY = 3;

    /** Upgrade index for chip. */
    public static final int CHIP_UPGRADE = 0;

    /** Upgrade index for sensor. */
    public static final int SENSOR_UPGRADE = 1;

    /** Task index for print. */
    public static final int PRINT_TASK = 0;

    /** Inventory slot index for syringe. */
    public static final int SLOT_SYRINGE = 0;

    /** Inventory slot index for bone meal. */
    public static final int SLOT_BONE_MEAL = 1;

    /** Inventory slot index for egg output. */
    public static final int SLOT_EGG_OUTPUT = 2;

    /** Inventory slot index for syringe output. */
    public static final int SLOT_SYRINGE_OUTPUT = 3;

    /** Inventory slot index for chip. */
    public static final int SLOT_CHIP = 4;

    /** Inventory slot index for sensor. */
    public static final int SLOT_SENSOR = 5;

    private static final UpgradeSlot CHIP = new UpgradeSlot("chip", SLOT_CHIP, UpgradeKind.CHIP);
    private static final UpgradeSlot SENSOR =
            new UpgradeSlot("sensor", SLOT_SENSOR, UpgradeKind.LEVELING_SENSOR);
    private static final double HIT_MARGIN = 1.0 / 256;
    private static final AABB FRONT =
            new AABB(-0.375, 0.625, -0.0625, 0.375, 0.875, 0).inflate(HIT_MARGIN);
    private static final AABB SLOPE =
            new AABB(-0.375, 0.875, -0.0625, 0.375, 1.0625, 0.0625).inflate(HIT_MARGIN);
    private static final AABB TOP =
            new AABB(-0.375, 1, 0.0625, 0.375, 1.0625, 0.875).inflate(HIT_MARGIN);

    /** The six slots in menu and automation order. */
    public static final MachineLayout LAYOUT = layout();

    /** Shared registration and assembly rules. */
    public static final MachineDefinition DEFINITION =
            MachineDefinition.builder(NAME)
                    .rows(1)
                    .columns(2)
                    .depth(1)
                    .part(new MachinePart("base", "base", 0, shape(BASE), true))
                    .part(new MachinePart("needle", "rail", 1 << BASE, shape(NEEDLE), false))
                    .part(new MachinePart("platform", "Panel", 1 << BASE, shape(PLATFORM), false))
                    .part(new MachinePart("body", "Body", 1 << BASE, shape(BODY), true))
                    .glassPart(BODY)
                    .layout(LAYOUT)
                    .upgrade(CHIP)
                    .upgrade(SENSOR)
                    .bestUpgrades(
                            List.of(
                                    () -> ItemInit.DIAMOND_COMPUTER_CHIP.get(),
                                    () -> ItemInit.LEVELING_SENSOR.get()))
                    .rig(EggPrinterMachine::rig)
                    .sounds(
                            new MachineSounds(
                                    SoundInit.EGG_PRINTER_START,
                                    SoundInit.EGG_PRINTER_PRINT,
                                    SoundInit.EGG_PRINTER_FINISHED,
                                    SoundInit.EGG_PRINTER_POWER_DOWN))
                    .energyCapacityFe(1000)
                    .tasks(1)
                    .raisedIssues(
                            MachineIssue.maskOf(
                                    MachineIssue.NO_POWER,
                                    MachineIssue.NO_INPUT,
                                    MachineIssue.OUTPUT_FULL))
                    .build();

    private EggPrinterMachine() {
        throw new AssertionError("No instances");
    }

    /** Tests the closed windows in north-facing master coordinates, even with the lid up. */
    public static boolean isGlass(Vec3 local) {
        return FRONT.contains(local) || SLOPE.contains(local) || TOP.contains(local);
    }

    private static MachineLayout layout() {
        return MachineLayout.builder(NAME)
                .size(176, 230)
                .inventoryAt(8, 148)
                .slot(
                        slot(
                                "syringe",
                                SLOT_SYRINGE,
                                15,
                                110,
                                SlotRole.INPUT,
                                EggPrinterBlockEntity::takesSyringe))
                .slot(
                        slot(
                                "bone_meal",
                                SLOT_BONE_MEAL,
                                15,
                                80,
                                SlotRole.INPUT,
                                stack -> stack.is(TagInit.BONE_MATTER)))
                .slot(slot("egg_output", SLOT_EGG_OUTPUT, 148, 60, SlotRole.OUTPUT, stack -> false))
                .slot(
                        slot(
                                "syringe_output",
                                SLOT_SYRINGE_OUTPUT,
                                148,
                                110,
                                SlotRole.OUTPUT,
                                stack -> false))
                .slot(slot(CHIP.name(), SLOT_CHIP, 61, 104, SlotRole.ENVIRONMENT, CHIP::accepts))
                .slot(
                        slot(
                                SENSOR.name(),
                                SLOT_SENSOR,
                                99,
                                104,
                                SlotRole.ENVIRONMENT,
                                SENSOR::accepts))
                .build();
    }

    private static SlotEntry slot(
            String id, int index, int x, int y, SlotRole role, Predicate<ItemStack> accepts) {
        return new SlotEntry(
                id,
                index,
                x,
                y,
                role,
                accepts,
                role == SlotRole.INPUT,
                role == SlotRole.OUTPUT,
                SlotEntry.ALL_SIDES);
    }

    private static void rig(MachineBlockEntity machine) {
        machine.setItem(SLOT_SYRINGE, embryoSyringe(EntityInit.TYRANNOSAURUS_REX.get()));
        machine.setItem(SLOT_BONE_MEAL, new ItemStack(Items.BONE_MEAL, 64));
        var energy = machine.getEnergyStorage();
        energy.setEnergy(energy.getCapacity());
    }

    /** Returns one embryo syringe with a clean genome of the species. */
    public static ItemStack embryoSyringe(EntityType<?> species) {
        return SyringeItem.dinoEmbryo(DefaultBase.cleanGenome(species));
    }

    private static VoxelShape shape(int part) {
        return boxes(part).stream().reduce(Shapes::or).orElseThrow();
    }

    // The original boxes are distinct even when vanilla merges their adjoining faces.
    static List<VoxelShape> boxes(int part) {
        return switch (part) {
            case BASE ->
                    List.of(
                            Shapes.box(-0.5, 0, 0, 0.5, 0.125, 1),
                            Shapes.box(0.5, 0, -0.125, 0.8125, 0.25, 1),
                            Shapes.box(-0.8125, 0, -0.125, -0.5, 0.25, 1),
                            Shapes.box(-0.5, 0, -0.0625, 0.5, 0.25, 0));
            case NEEDLE -> List.of(Shapes.box(-0.5, 0.875, 0.4375, 0.5, 1, 0.5625));
            case PLATFORM -> List.of(Shapes.box(-0.5, 0.125, 0, 0.5, 0.25, 0.875));
            case BODY ->
                    List.of(
                            Shapes.box(0.5, 0.25, -0.125, 0.8125, 1, 1),
                            Shapes.box(-0.8125, 0.25, -0.125, -0.5, 1, 1),
                            Shapes.box(-0.5, 0.125, 0.875, 0.5, 1, 1),
                            Shapes.box(-0.5, 0.25, -0.0625, 0.5, 0.875, 0),
                            Shapes.box(-0.5, 0.875, -0.0625, 0.5, 1.0625, 0.0625),
                            Shapes.box(-0.5, 1, 0.0625, 0.5, 1.0625, 1));
            default -> throw new IndexOutOfBoundsException(part);
        };
    }
}
