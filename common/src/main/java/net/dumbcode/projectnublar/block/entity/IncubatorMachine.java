package net.dumbcode.projectnublar.block.entity;

import java.util.List;
import net.dumbcode.projectnublar.api.dinosaur.DefaultBase;
import net.dumbcode.projectnublar.incubator.rule.IncubatorRules;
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

/** Footprint, parts, slots and upgrades of the Incubator. */
public final class IncubatorMachine {
    /** Registry name of the master. */
    public static final String NAME = "incubator";

    /** Part index of the pedestal. */
    public static final int BASE = 0;

    /** Part index of the tray with the bed. */
    public static final int NEST = 1;

    /** Part index of the glass dome with the lamp. */
    public static final int LID = 2;

    /** Part index of the tower that carries the arm. */
    public static final int ARM_BASE = 3;

    /** Part index of the arm. */
    public static final int ARM = 4;

    /** Upgrade index of the bulb. */
    public static final int BULB_UPGRADE = 0;

    /** Upgrade index of the container. */
    public static final int CONTAINER_UPGRADE = 1;

    /** Inventory slot of egg place 0; the other eight places follow it. */
    public static final int SLOT_FIRST_EGG = 0;

    /** Inventory slot of the plant matter that waits for room in the gauge. */
    public static final int SLOT_PLANT_MATTER = 9;

    /** Inventory slot of the bulb. */
    public static final int SLOT_BULB = 10;

    /** Inventory slot of the container. */
    public static final int SLOT_CONTAINER = 11;

    private static final UpgradeSlot BULB = new UpgradeSlot("bulb", SLOT_BULB, UpgradeKind.BULB);
    private static final UpgradeSlot CONTAINER =
            new UpgradeSlot("container", SLOT_CONTAINER, UpgradeKind.CONTAINER);

    /** The screen place of an egg slot until the menu moves it to its egg's marker. */
    private static final int BED_CORNER = 9;

    private static final int NO_SIDES = 0;
    private static final int RIG_PLANT_MATTER = 64;
    private static final float RIG_EGG_X = 13.5F;
    private static final float RIG_EGG_Z = 0;

    private static final double HIT_MARGIN = 1.0 / 256;
    private static final AABB LOWER_DOME =
            new AABB(-1.125, 1.1875, -0.125, 0.125, 1.5625, 1.125).inflate(HIT_MARGIN);
    private static final AABB UPPER_DOME =
            new AABB(-1.0625, 1.5625, -0.0625, 0.0625, 1.8125, 1.0625).inflate(HIT_MARGIN);
    private static final AABB CAP =
            new AABB(-0.8125, 1.8125, 0.1875, -0.1875, 1.9375, 0.8125).inflate(HIT_MARGIN);

    /** The twelve slots in menu and automation order. */
    public static final MachineLayout LAYOUT = layout();

    /** Shared registration and assembly rules. Task i incubates the egg of place i. */
    public static final MachineDefinition DEFINITION =
            MachineDefinition.builder(NAME)
                    .rows(2)
                    .columns(2)
                    .depth(1)
                    .part(new MachinePart("base", "body", 0, shape(BASE), true))
                    .part(new MachinePart("nest", "nest", 1 << BASE, shape(NEST), false))
                    .part(new MachinePart("lid", "cover", 1 << NEST, shape(LID), true))
                    .part(new MachinePart("arm_base", "arm_base", 1 << LID, shape(ARM_BASE), true))
                    .part(new MachinePart("arm", "RoboticHand1", 1 << ARM_BASE, shape(ARM), false))
                    .glassPart(LID)
                    .layout(LAYOUT)
                    .upgrade(BULB)
                    .upgrade(CONTAINER)
                    .bestUpgrades(
                            List.of(
                                    () -> ItemInit.HOT_BULB.get(),
                                    () -> ItemInit.LARGE_CONTAINER_UPGRADE.get()))
                    .rig(IncubatorMachine::rig)
                    .sounds(
                            new MachineSounds(
                                    SoundInit.INCUBATOR_START,
                                    SoundInit.INCUBATOR_HUM,
                                    SoundInit.INCUBATOR_EGG_DONE,
                                    SoundInit.INCUBATOR_POWER_DOWN))
                    .energyCapacityFe(1000)
                    .tasks(IncubatorRules.EGG_PLACES)
                    .raisedIssues(
                            MachineIssue.maskOf(
                                    MachineIssue.NO_POWER, MachineIssue.NO_PLANT_MATTER))
                    .build();

    private IncubatorMachine() {
        throw new AssertionError("No instances");
    }

    /**
     * Tests the closed glass dome in north-facing master coordinates, also while the lid is up. The
     * lamp cap on the dome is housing.
     */
    public static boolean isGlass(Vec3 local) {
        return (LOWER_DOME.contains(local) || UPPER_DOME.contains(local)) && !CAP.contains(local);
    }

    private static MachineLayout layout() {
        MachineLayout.Builder builder =
                MachineLayout.builder(NAME).size(176, 222).inventoryAt(8, 140);
        for (int place = 0; place < IncubatorRules.EGG_PLACES; place++) {
            // An egg goes on the bed by a click on the bed, never through its slot.
            builder.slot(
                    new SlotEntry(
                            "egg_" + (place + 1),
                            SLOT_FIRST_EGG + place,
                            BED_CORNER,
                            BED_CORNER,
                            SlotRole.STORAGE,
                            stack -> false,
                            false,
                            false,
                            NO_SIDES));
        }
        return builder.slot(
                        new SlotEntry(
                                "plant_matter",
                                SLOT_PLANT_MATTER,
                                7,
                                110,
                                SlotRole.INPUT,
                                stack -> stack.is(TagInit.PLANT_MATTER),
                                true,
                                false,
                                SlotEntry.ALL_SIDES))
                .slot(upgradeSlot(BULB, 128))
                .slot(upgradeSlot(CONTAINER, 148))
                .build();
    }

    private static SlotEntry upgradeSlot(UpgradeSlot upgrade, int x) {
        return new SlotEntry(
                upgrade.name(),
                upgrade.slot(),
                x,
                109,
                SlotRole.ENVIRONMENT,
                upgrade::accepts,
                false,
                false,
                NO_SIDES);
    }

    private static void rig(MachineBlockEntity machine) {
        var energy = machine.getEnergyStorage();
        energy.setEnergy(energy.getCapacity());
        machine.setItem(SLOT_PLANT_MATTER, new ItemStack(Items.OAK_LEAVES, RIG_PLANT_MATTER));
        if (machine instanceof IncubatorBlockEntity incubator) {
            incubator.placeFirstFit(
                    unincubatedEgg(EntityInit.TYRANNOSAURUS_REX.get()), RIG_EGG_X, RIG_EGG_Z);
        }
    }

    /** Returns one printed egg with a clean genome of the species and no progress. */
    public static ItemStack unincubatedEgg(EntityType<?> species) {
        ItemStack egg = new ItemStack(ItemInit.UNINCUBATED_EGG.get());
        var genome = DefaultBase.cleanGenome(species);
        genome.setIncubationProgress(0);
        genome.saveTo(egg);
        return egg;
    }

    private static VoxelShape shape(int part) {
        return boxes(part).stream().reduce(Shapes::or).orElseThrow();
    }

    /**
     * Returns the boxes of one part in north-facing master blocks. A model pixel (x, y, z) is at
     * ((8 - x) / 16, y / 16, (z + 8) / 16). The elbow, the forearm in front of the cells, the hand,
     * the two tabs of the lid and the cable port have no box.
     */
    static List<VoxelShape> boxes(int part) {
        return switch (part) {
            case BASE ->
                    List.of(
                            Shapes.box(-1, 0, -0.0625, 0, 0.0625, 1.0625),
                            Shapes.box(-0.9375, 0.0625, 0.0625, -0.0625, 1.0625, 0.9375));
            case NEST ->
                    List.of(
                            Shapes.box(-1.125, 1.0625, -0.125, 0.125, 1.1875, 1.125),
                            Shapes.box(-1.0625, 1, -0.3125, -0.75, 1.1875, -0.125));
            case LID ->
                    List.of(
                            Shapes.box(-1.125, 1.1875, -0.125, 0.125, 1.5625, 1.125),
                            Shapes.box(-1.0625, 1.5625, -0.0625, 0.0625, 1.8125, 1.0625),
                            Shapes.box(-0.8125, 1.8125, 0.1875, -0.1875, 1.9375, 0.8125));
            case ARM_BASE ->
                    // Two boxes follow the brace. The screen uses the existing grid planes.
                    List.of(
                            Shapes.box(-0.0625, 0, 0.25, 0.8125, 0.25, 0.75),
                            Shapes.box(0.4375, 0.25, 0.3125, 0.75, 1.1875, 0.6875),
                            Shapes.box(0.125, 0.25, 0.3125, 0.4375, 0.5625, 0.6875),
                            Shapes.box(0.3125, 0.5625, 0.3125, 0.4375, 1, 0.6875),
                            Shapes.box(0.4375, 0.5625, 0.0625, 0.75, 1.0625, 0.3125));
            case ARM ->
                    List.of(
                            Shapes.box(0.4375, 1.1875, 0.25, 0.75, 1.4375, 0.875),
                            Shapes.box(0.5, 1.4375, 0.25, 0.6875, 2, 0.5),
                            Shapes.box(0.5, 1.875, 0, 0.6875, 2, 0.25));
            default -> throw new IndexOutOfBoundsException(part);
        };
    }
}
