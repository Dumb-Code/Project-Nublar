package net.dumbcode.projectnublar.block.entity;

import java.util.List;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.function.Supplier;
import net.dumbcode.projectnublar.api.dinosaur.DNAData;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.DriveData;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.item.DiskStorageItem;
import net.dumbcode.projectnublar.item.SyringeItem;
import net.dumbcode.projectnublar.item.TestTubeItem;
import net.dumbcode.projectnublar.item.api.DNADataItem;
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
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.dumbcode.projectnublar.registry.SoundInit;
import net.dumbcode.projectnublar.registry.TagInit;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The Sequencer on the shared machine framework (F1.4): 2 rows, 2 columns and 2 deep, with four
 * parts, 11 slots, a 1,000 FE buffer and two tasks (sequencing, then synthesis). The player places
 * the base first. The door and the computer need the base. The monitor needs the computer.
 *
 * <p>The slots keep the indexes of the Sequencer before the framework (0 to 8); 9 and 10 are the
 * chip and the tank upgrade slots. Every slot sits at {@link #POPUP_SLOT_X}, {@link #POPUP_SLOT_Y}:
 * the screen shows one slot at a time there, in its pop-up, above the player inventory at {@link
 * #INVENTORY_X}, {@link #INVENTORY_Y}. The drive, the DNA input, the four ingredient slots and the
 * embryo input let a hopper put items in; the leftover slot and the synthesis output let a hopper
 * take items out, and the water slot gives out its empty bucket.
 *
 * <p>The part shapes, in master-local space for a machine that faces north, are the boxes of the
 * Sequencer shape of before the framework, split by part, and this class is their one home: the
 * base is the body column (column 1, behind the door); the door, the computer and the monitor are
 * the boxes of their model bones. The body stands in column 1, the computer and the monitor in the
 * master's column. The game outlines the whole machine under the crosshair and walks every point of
 * its shape's grid in each frame, so the shapes leave out the detail behind the closed door (the
 * rack's tubes and the plugs on the shelves) and no two planes are closer than a tenth of a pixel
 * (F1.4b Task 16): the grid fell from 29,172 to 3,458 points.
 *
 * <p>This class lives in {@code block.entity}, not in a package of its own: every class that it
 * names is in a package that {@code block.entity} already depends on, so it closes no new package
 * cycle ({@code ArchitectureTest}).
 *
 * <p>The linked-machine tab sprites are the builder's default for the name, {@code
 * projectnublar:machine/tab_sequencer_active} and {@code _inactive} (F1.10).
 *
 * <p>Nothing here touches a registry when the class loads, so unit tests can read the definition.
 */
public final class SequencerMachine {
    /** The machine's name and block id. */
    public static final String NAME = "sequencer";

    /** The index of the {@code base} part. */
    public static final int BASE = 0;

    /** The index of the {@code door} part. */
    public static final int DOOR = 1;

    /** The index of the {@code computer} part. */
    public static final int COMPUTER = 2;

    /** The index of the {@code monitor} part. */
    public static final int MONITOR = 3;

    /** The drive slot: a Hard Drive or an SSD. */
    public static final int SLOT_STORAGE = 0;

    /** The DNA input slot: a test tube or a syringe with DNA data. */
    public static final int SLOT_DNA_INPUT = 1;

    /** The leftover slot: the empty tube or syringe of a sequenced sample. */
    public static final int SLOT_EMPTY_VIAL_OUTPUT = 2;

    /** The water slot: a water bucket. */
    public static final int SLOT_WATER = 3;

    /** The bone matter slot. */
    public static final int SLOT_BONE_MATTER = 4;

    /** The sugar slot. */
    public static final int SLOT_SUGAR = 5;

    /** The plant matter slot. */
    public static final int SLOT_PLANT_MATTER = 6;

    /** The embryo input slot of synthesis: a bird Embryo Syringe. */
    public static final int SLOT_EMBRYO_INPUT = 7;

    /** The synthesis output slot: the dinosaur-embryo syringe. */
    public static final int SLOT_SYNTHESIS_OUTPUT = 8;

    /** The computer chip upgrade slot. */
    public static final int SLOT_CHIP = 9;

    /** The tank upgrade slot. */
    public static final int SLOT_TANK = 10;

    /** The number of machine slots. */
    public static final int SLOT_COUNT = 11;

    /** The index of the chip slot in the definition's upgrade slots, for {@code tier}. */
    public static final int CHIP_UPGRADE = 0;

    /** The index of the tank slot in the definition's upgrade slots, for {@code tier}. */
    public static final int TANK_UPGRADE = 1;

    /** The index of the sequencing task in {@code tasks()}. */
    public static final int SEQUENCE_TASK = 0;

    /** The index of the synthesis task in {@code tasks()}. */
    public static final int SYNTHESIS_TASK = 1;

    /** The language key of the sequencing task's name. */
    public static final String SEQUENCE_TASK_KEY = "task.projectnublar.sequencer.sequence";

    /** The language key of the synthesis task's name. */
    public static final String SYNTHESIS_TASK_KEY = "task.projectnublar.sequencer.synthesis";

    /** The energy buffer in FE (decision 9: the Sequencer keeps its 1,000 FE). */
    public static final int ENERGY_CAPACITY_FE = 1_000;

    /** The left edge of the screen's pop-up slot, where every machine slot sits. */
    public static final int POPUP_SLOT_X = 167;

    /** The top edge of the screen's pop-up slot. */
    public static final int POPUP_SLOT_Y = 61;

    /** The left edge of the player inventory in the screen's pop-up. */
    public static final int INVENTORY_X = 95;

    /** The top edge of the player inventory in the screen's pop-up. */
    public static final int INVENTORY_Y = 85;

    /** The width of the wide screen frame in GUI pixels. */
    public static final int SCREEN_WIDTH = 351;

    /** The height of the screen frame in GUI pixels. */
    public static final int SCREEN_HEIGHT = 199;

    /**
     * The items of each ingredient slot that the rig puts in, a fixture value: the stack of the
     * Sequencer GameTests, which fills each ingredient level of a machine with no tank.
     */
    public static final int RIG_INGREDIENT_COUNT = 16;

    /** The fossil quality whose DNA yield the rig's sample has. */
    private static final String RIG_SAMPLE_QUALITY = "pristine";

    /** The share of the species that the rig chooses on the Edit tab, in percent. */
    private static final double RIG_BASE_PERCENTAGE = 100.0;

    /** The share of a whole genome in a percent value. */
    private static final double PERCENT = 100.0;

    /** A whole genome as a sample's fraction. */
    private static final double WHOLE_GENOME = 1.0;

    /** The chip upgrade slot, on layout entry {@link #SLOT_CHIP}. */
    public static final UpgradeSlot CHIP_SLOT =
            new UpgradeSlot("chip", SLOT_CHIP, UpgradeKind.CHIP);

    /** The tank upgrade slot, on layout entry {@link #SLOT_TANK}. */
    public static final UpgradeSlot TANK_SLOT =
            new UpgradeSlot("tank", SLOT_TANK, UpgradeKind.TANK);

    // Each sound has its own supplier, so the Sequencer counts them
    // apart by identity (SequencerBlockEntity.soundsPlayed). A supplier reads its event only when
    // it plays, after registration, so this class loads no registry.

    /** The sound of the start of work. */
    public static final Supplier<SoundEvent> START_SOUND = () -> SoundInit.SEQUENCER_START.get();

    /** The loop that plays on the client while the Sequencer works. */
    public static final Supplier<SoundEvent> WORKING_SOUND =
            () -> SoundInit.SEQUENCER_WORKING.get();

    /** The sound of a sequencing run that ends with a result. */
    public static final Supplier<SoundEvent> FINISHED_SOUND =
            () -> SoundInit.SEQUENCER_FINISHED.get();

    /** The sound of a finished synthesis job. */
    public static final Supplier<SoundEvent> SYNTHESIS_FINISHED_SOUND =
            () -> SoundInit.SEQUENCER_SYNTHESIS_FINISHED.get();

    /** The sound of the loss of power. */
    public static final Supplier<SoundEvent> POWER_DOWN_SOUND =
            () -> SoundInit.SEQUENCER_POWER_DOWN.get();

    /** The sound of the door that swings open, when the first player opens the screen. */
    public static final Supplier<SoundEvent> DOOR_OPEN_SOUND =
            () -> SoundInit.SEQUENCER_DOOR_OPEN.get();

    /** The sound of the door that swings shut, when the last player closes the screen. */
    public static final Supplier<SoundEvent> DOOR_CLOSE_SOUND =
            () -> SoundInit.SEQUENCER_DOOR_CLOSE.get();

    /** The work sounds that the framework plays: start, the working loop, finished, power-down. */
    public static final MachineSounds SOUNDS =
            new MachineSounds(START_SOUND, WORKING_SOUND, FINISHED_SOUND, POWER_DOWN_SOUND);

    /**
     * The slot layout. The upgrade entries repeat their upgrade slot's kind test, so a slot takes
     * only its own kind of upgrade. The ingredient slots take what the intake uses: water buckets,
     * bone blocks and the {@code projectnublar:bone_matter}, {@code sugar} and {@code plant_matter}
     * tags.
     */
    public static final MachineLayout LAYOUT =
            MachineLayout.builder(NAME)
                    .size(SCREEN_WIDTH, SCREEN_HEIGHT)
                    .inventoryAt(INVENTORY_X, INVENTORY_Y)
                    .slot(
                            insertSlot(
                                    "drive",
                                    SLOT_STORAGE,
                                    SlotRole.STORAGE,
                                    stack -> stack.getItem() instanceof DiskStorageItem))
                    .slot(
                            insertSlot(
                                    "dna_input",
                                    SLOT_DNA_INPUT,
                                    SlotRole.INPUT,
                                    SequencerMachine::isSample))
                    .slot(extractSlot("empty_vial_output", SLOT_EMPTY_VIAL_OUTPUT, SlotRole.OUTPUT))
                    .slot(waterSlot())
                    .slot(
                            insertSlot(
                                    "bone_matter",
                                    SLOT_BONE_MATTER,
                                    SlotRole.INPUT,
                                    SequencerMachine::isBoneMatter))
                    .slot(
                            insertSlot(
                                    "sugar",
                                    SLOT_SUGAR,
                                    SlotRole.INPUT,
                                    stack -> stack.is(TagInit.SUGAR)))
                    .slot(
                            insertSlot(
                                    "plant_matter",
                                    SLOT_PLANT_MATTER,
                                    SlotRole.INPUT,
                                    stack -> stack.is(TagInit.PLANT_MATTER)))
                    .slot(
                            insertSlot(
                                    "embryo_input",
                                    SLOT_EMBRYO_INPUT,
                                    SlotRole.INPUT,
                                    DNADataItem::isBirdEmbryo))
                    .slot(extractSlot("synthesis_output", SLOT_SYNTHESIS_OUTPUT, SlotRole.RESULT))
                    .slot(upgradeSlot(CHIP_SLOT))
                    .slot(upgradeSlot(TANK_SLOT))
                    .build();

    /** The Sequencer's definition. */
    public static final MachineDefinition DEFINITION =
            MachineDefinition.builder(NAME)
                    .rows(2)
                    .columns(2)
                    .depth(2)
                    .part(new MachinePart("base", "Sequencer", 0, baseShape(), true))
                    .part(new MachinePart("door", "Door", 1 << BASE, doorShape(), true))
                    .part(new MachinePart("computer", "computer", 1 << BASE, computerShape(), true))
                    .part(
                            new MachinePart(
                                    "monitor",
                                    "monitor_primary",
                                    1 << COMPUTER,
                                    monitorShape(),
                                    false))
                    .layout(LAYOUT)
                    .upgrade(CHIP_SLOT)
                    .upgrade(TANK_SLOT)
                    .energyCapacityFe(ENERGY_CAPACITY_FE)
                    .raisedIssues(
                            (1 << MachineIssue.NO_POWER.bit())
                                    | (1 << MachineIssue.NO_INPUT.bit())
                                    | (1 << MachineIssue.OUTPUT_FULL.bit()))
                    .sounds(SOUNDS)
                    .tasks(2)
                    .rig(SequencerMachine::rig)
                    .bestUpgrades(
                            List.of(
                                    () -> ItemInit.DIAMOND_COMPUTER_CHIP.get(),
                                    () -> ItemInit.NETHERITE_TANK_UPGRADE.get()))
                    .build();

    private SequencerMachine() {
        throw new AssertionError("No instances");
    }

    /**
     * Returns true when the stack is a sample that the DNA input takes: a test tube or a syringe
     * with DNA data. An embryo syringe, of a bird or of a dinosaur, has no DNA data.
     *
     * @param stack the stack to test
     * @return true for a sample
     */
    public static boolean isSample(ItemStack stack) {
        return (stack.getItem() instanceof TestTubeItem || stack.getItem() instanceof SyringeItem)
                && stack.has(DataComponentInit.DNA_DATA.get());
    }

    /**
     * Returns true when the stack is bone matter for synthesis: an item of the {@code
     * projectnublar:bone_matter} tag, or a bone block, which counts as 9.
     *
     * @param stack the stack to test
     * @return true for bone matter
     */
    public static boolean isBoneMatter(ItemStack stack) {
        return stack.is(TagInit.BONE_MATTER) || stack.is(Items.BONE_BLOCK);
    }

    /**
     * Returns the rig's sample: one test tube of Tyrannosaurus DNA at the DNA yield of a pristine
     * fossil ({@code fossils.qualities.pristine.dna_yield}).
     *
     * @return a new stack
     */
    public static ItemStack rigSample() {
        return pristineSample(EntityInit.TYRANNOSAURUS_REX.get());
    }

    /**
     * Returns a sample that a Sequencer of {@link #rigSynthesis} can sequence beside its synthesis:
     * as {@link #rigSample}, of a Velociraptor, which the drive of that fixture does not hold.
     *
     * @return a new stack
     */
    public static ItemStack rigOtherSample() {
        return pristineSample(EntityInit.VELOCIRAPTOR.get());
    }

    private static ItemStack pristineSample(EntityType<?> species) {
        NublarConfig.QualityWeights pristine = NublarConfig.getQuality(RIG_SAMPLE_QUALITY);
        DNAData dna = new DNAData();
        dna.setEntityType(species);
        dna.setDnaPercentage(pristine == null ? 0.0 : pristine.yieldPercent() / PERCENT);
        ItemStack sample = new ItemStack(ItemInit.TEST_TUBE_ITEM.get());
        dna.saveTo(sample);
        return sample;
    }

    /**
     * Gives the Sequencer the rig's Edit data: the sample's species, the Tyrannosaurus, at 100 %,
     * as a player picks it on the Edit tab before Begin. Begin refuses Edit data with no dinosaur
     * base when the drive gives none at the clone threshold, so the GameTests that press Begin with
     * a drive of their own set it too.
     *
     * @param sequencer the Sequencer
     */
    public static void rigEditData(SequencerBlockEntity sequencer) {
        DinoData choice = new DinoData();
        choice.setBaseDino(EntityInit.TYRANNOSAURUS_REX.get());
        choice.setBasePercentage(RIG_BASE_PERCENTAGE);
        sequencer.setDinoData(choice);
    }

    /**
     * The rig ({@code /projectnublar machine rig sequencer}): a Hard Drive, the rig's sample
     * ({@link #rigSample}), the synthesis inputs ({@link #putSynthesisInputs}) and a full buffer.
     * The Edit tab's choice becomes the sample's species at 100 %, as a player picks it before
     * Begin. The drive is empty, so Begin waits until sequencing has put enough DNA on it.
     */
    private static void rig(MachineBlockEntity machine) {
        if (machine instanceof SequencerBlockEntity sequencer) {
            rigEditData(sequencer);
        }
        machine.setItem(SLOT_STORAGE, new ItemStack(ItemInit.HARD_DRIVE.get()));
        machine.setItem(SLOT_DNA_INPUT, rigSample());
        putSynthesisInputs(machine);
        machine.getEnergyStorage().setEnergy(machine.getEnergyStorage().getCapacity());
    }

    /**
     * Makes a finished Sequencer that can start a synthesis at its next tick, for the GameTests: a
     * Hard Drive with an id and all the DNA of the rig's dinosaur, the rig's Edit data ({@link
     * #rigEditData}), no sample, the synthesis inputs of the rig, an empty output slot and a full
     * buffer. The chip and the tank slot stay as they are.
     *
     * @param sequencer the Sequencer
     */
    public static void rigSynthesis(SequencerBlockEntity sequencer) {
        DNAData dna = new DNAData();
        dna.setEntityType(EntityInit.TYRANNOSAURUS_REX.get());
        dna.setDnaPercentage(WHOLE_GENOME);
        ItemStack drive = new ItemStack(ItemInit.HARD_DRIVE.get());
        DriveData.EMPTY.withSample(dna).withId(UUID.randomUUID()).saveTo(drive);

        rigEditData(sequencer);
        sequencer.setItem(SLOT_STORAGE, drive);
        sequencer.setItem(SLOT_DNA_INPUT, ItemStack.EMPTY);
        putSynthesisInputs(sequencer);
        sequencer.setItem(SLOT_SYNTHESIS_OUTPUT, ItemStack.EMPTY);
        sequencer.getEnergyStorage().setEnergy(sequencer.getEnergyStorage().getCapacity());
    }

    /**
     * Puts in a water bucket, {@link #RIG_INGREDIENT_COUNT} bone meal, sugar and oak leaves, and
     * one chicken Embryo Syringe.
     */
    private static void putSynthesisInputs(MachineBlockEntity machine) {
        machine.setItem(SLOT_WATER, new ItemStack(Items.WATER_BUCKET));
        machine.setItem(SLOT_BONE_MATTER, new ItemStack(Items.BONE_MEAL, RIG_INGREDIENT_COUNT));
        machine.setItem(SLOT_SUGAR, new ItemStack(Items.SUGAR, RIG_INGREDIENT_COUNT));
        machine.setItem(SLOT_PLANT_MATTER, new ItemStack(Items.OAK_LEAVES, RIG_INGREDIENT_COUNT));
        ItemStack embryo = new ItemStack(ItemInit.SYRINGE.get());
        embryo.set(DataComponentInit.EMBRYO.get(), true);
        embryo.set(DataComponentInit.EMBRYO_DONOR.get(), EntityTypes.CHICKEN);
        machine.setItem(SLOT_EMBRYO_INPUT, embryo);
    }

    /** Returns a slot that a hopper may fill on every face. */
    private static SlotEntry insertSlot(
            String id, int index, SlotRole role, Predicate<ItemStack> accepts) {
        return new SlotEntry(
                id,
                index,
                POPUP_SLOT_X,
                POPUP_SLOT_Y,
                role,
                accepts,
                true,
                false,
                SlotEntry.ALL_SIDES);
    }

    /**
     * Returns the water slot: a hopper may fill and empty it on every face, as on the Processor.
     * {@link SequencerBlockEntity#canTakeItemThroughFace} lets only an empty bucket out.
     */
    private static SlotEntry waterSlot() {
        return new SlotEntry(
                "water",
                SLOT_WATER,
                POPUP_SLOT_X,
                POPUP_SLOT_Y,
                SlotRole.FLUID,
                stack -> stack.is(Items.WATER_BUCKET),
                true,
                true,
                SlotEntry.ALL_SIDES);
    }

    /** Returns a slot that a hopper may empty on every face; nothing goes in. */
    private static SlotEntry extractSlot(String id, int index, SlotRole role) {
        return new SlotEntry(
                id,
                index,
                POPUP_SLOT_X,
                POPUP_SLOT_Y,
                role,
                stack -> false,
                false,
                true,
                SlotEntry.ALL_SIDES);
    }

    /** Returns the slot of an upgrade, which only a player fills. */
    private static SlotEntry upgradeSlot(UpgradeSlot upgrade) {
        return new SlotEntry(
                upgrade.name(),
                upgrade.slot(),
                POPUP_SLOT_X,
                POPUP_SLOT_Y,
                SlotRole.ENVIRONMENT,
                upgrade::accepts,
                false,
                false,
                SlotEntry.ALL_SIDES);
    }

    /**
     * Returns the base's shape: the frame, the shelves and the tube rack of column 1, without the
     * rack's 16 tubes and the eight small plugs on the shelf fronts (F1.4b Task 16, see the class
     * note). In blocks, master-local, for a machine that faces north.
     */
    private static VoxelShape baseShape() {
        return Shapes.or(
                Shapes.box(-0.9375, 0.4375, 1.125, -0.0625, 0.875, 1.6875),
                Shapes.box(-1.0, 0.4375, 0.375, -0.9375, 1.625, 1.6875),
                Shapes.box(-0.0625, 0.4375, 0.375, 0.0, 1.625, 1.6875),
                Shapes.box(-1.0, 1.625, 0.375, 0.0, 1.6875, 1.75),
                Shapes.box(-1.0, 0.0, 0.375, 0.0, 0.4375, 1.75),
                Shapes.box(-1.0, 0.4375, 1.6875, 0.0, 1.625, 1.75),
                Shapes.box(-0.75, 0.4375, 0.5, -0.25, 0.625, 1.0),
                Shapes.box(-0.9375, 1.375, 0.6875, -0.0625, 1.5625, 1.6875),
                Shapes.box(-0.9375, 1.125, 0.6875, -0.0625, 1.3125, 1.6875),
                Shapes.box(-0.9375, 0.875, 0.6875, -0.0625, 1.0625, 1.6875));
    }

    /**
     * Returns the door's shape: the door and its handle. In blocks, master-local, for a machine
     * that faces north.
     */
    private static VoxelShape doorShape() {
        return Shapes.or(
                Shapes.box(-1.0, 0.0, 0.25, 0.0, 1.6875, 0.375),
                Shapes.box(-0.125, 0.625, 0.1875, -0.0625, 0.9375, 0.25));
    }

    /**
     * Returns the computer's shape: the desk, the keyboard and the stand, with the 0.025 px offsets
     * of three boxes moved onto the planes beside them (F1.4b Task 16). In blocks, master-local,
     * for a machine that faces north.
     */
    private static VoxelShape computerShape() {
        return Shapes.or(
                Shapes.box(0.0, 0.625, 0.5, 0.8125, 0.75, 1.75),
                Shapes.box(0.8125, 0.625, 0.5, 1.0375, 0.75, 1.75),
                Shapes.box(0.0, 0.0, 0.5, 1.0, 0.625, 1.75),
                Shapes.box(0.875, 0.1875, 0.25, 0.9375, 0.375, 0.5),
                Shapes.box(0.875, 0.375, 0.25, 0.9375, 0.4640625, 0.5),
                Shapes.box(0.875, 0.0984375, 0.25, 0.9375, 0.1875, 0.5),
                Shapes.box(0.0, 0.125, 0.25, 0.875, 0.4375, 0.5),
                Shapes.box(0.25, 0.375, 0.1875, 0.8125, 0.4375, 0.5),
                Shapes.box(-0.0625, 0.90625, 0.625, 0.0625, 1.59375, 0.75));
    }

    /** Returns the monitor's shape. In blocks, master-local, for a machine that faces north. */
    private static VoxelShape monitorShape() {
        return Shapes.box(0.0, 0.9375, 0.6546875, 1.0, 1.5625, 0.7171875);
    }
}
