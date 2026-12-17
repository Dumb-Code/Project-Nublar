package net.dumbcode.projectnublar.block.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import it.unimi.dsi.fastutil.doubles.DoubleList;
import java.util.List;
import java.util.Locale;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.machine.MachineDefinition;
import net.dumbcode.projectnublar.machine.MachinePart;
import net.dumbcode.projectnublar.machine.MachineShapes;
import net.dumbcode.projectnublar.machine.UpgradeKind;
import net.dumbcode.projectnublar.machine.UpgradeSlot;
import net.dumbcode.projectnublar.machine.layout.SlotEntry;
import net.dumbcode.projectnublar.machine.layout.SlotRole;
import net.dumbcode.projectnublar.machine.rule.MachineIssue;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The Sequencer's framework definition: footprint, parts and their order, slots and upgrades. */
class SequencerMachineTest {
    private static final MachineDefinition DEFINITION = SequencerMachine.DEFINITION;

    /** A tenth of a texture pixel, in blocks. */
    private static final double TENTH_PIXEL = 1.0 / 160.0;

    /**
     * The grid points that the assembled Sequencer's outline may have. It was 34 x 33 x 26 = 29,172
     * before Task 16 (5.0 ms of walk per frame on the test PC) and is 14 x 19 x 13 = 3,458 after it
     * (0.6 ms), below the Processor's 4,046.
     */
    private static final int MAX_GRID_POINTS = 3_500;

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @Test
    void theDefinitionBuilds() {
        assertEquals("sequencer", DEFINITION.name());
        assertEquals(2, DEFINITION.rows());
        assertEquals(2, DEFINITION.columns());
        assertEquals(2, DEFINITION.depth());
        assertEquals(2, DEFINITION.taskCount());
        assertEquals(1_000, DEFINITION.energyCapacityFe());
        assertEquals(
                "projectnublar:machine/tab_sequencer_active", DEFINITION.tabActive().toString());
        assertEquals(
                "projectnublar:machine/tab_sequencer_inactive",
                DEFINITION.tabInactive().toString());
        int issues =
                (1 << MachineIssue.NO_POWER.bit())
                        | (1 << MachineIssue.NO_INPUT.bit())
                        | (1 << MachineIssue.OUTPUT_FULL.bit());
        assertEquals(issues, DEFINITION.raisedIssues());
    }

    @Test
    void thePartsAreBaseDoorComputerMonitorWithTheirBones() {
        List<MachinePart> parts = DEFINITION.parts();

        assertEquals(4, parts.size());
        assertPart(parts.get(SequencerMachine.BASE), "base", "Sequencer");
        assertPart(parts.get(SequencerMachine.DOOR), "door", "Door");
        assertPart(parts.get(SequencerMachine.COMPUTER), "computer", "computer");
        assertPart(parts.get(SequencerMachine.MONITOR), "monitor", "monitor_primary");
        for (MachinePart part : parts) {
            assertFalse(part.shape().isEmpty(), "the shape of part " + part.name());
        }
    }

    @Test
    void theMonitorNeedsTheComputer() {
        assertEquals(
                1 << SequencerMachine.COMPUTER,
                DEFINITION.parts().get(SequencerMachine.MONITOR).requiresMask());
    }

    @Test
    void theDoorAndTheComputerNeedOnlyTheBase() {
        assertEquals(
                1 << SequencerMachine.BASE,
                DEFINITION.parts().get(SequencerMachine.DOOR).requiresMask());
        assertEquals(
                1 << SequencerMachine.BASE,
                DEFINITION.parts().get(SequencerMachine.COMPUTER).requiresMask());
        assertEquals(0, DEFINITION.parts().get(SequencerMachine.BASE).requiresMask());
    }

    @Test
    void theLayoutHasElevenEntriesAndEntryIHasIndexI() {
        List<SlotEntry> slots = DEFINITION.layout().slots();

        assertEquals(11, slots.size());
        assertEquals(SequencerMachine.SLOT_COUNT, slots.size());
        for (int i = 0; i < slots.size(); i++) {
            assertEquals(i, slots.get(i).index(), "the index of entry " + i);
        }
    }

    @Test
    void theTwoUpgradeSlotsAreEnvironmentEntries() {
        List<UpgradeSlot> upgrades = DEFINITION.upgrades();
        List<SlotEntry> slots = DEFINITION.layout().slots();

        assertEquals(2, upgrades.size());
        assertEquals(UpgradeKind.CHIP, upgrades.get(SequencerMachine.CHIP_UPGRADE).kind());
        assertEquals(UpgradeKind.TANK, upgrades.get(SequencerMachine.TANK_UPGRADE).kind());
        assertEquals(
                SequencerMachine.SLOT_CHIP, upgrades.get(SequencerMachine.CHIP_UPGRADE).slot());
        assertEquals(
                SequencerMachine.SLOT_TANK, upgrades.get(SequencerMachine.TANK_UPGRADE).slot());
        for (UpgradeSlot upgrade : upgrades) {
            assertEquals(
                    SlotRole.ENVIRONMENT,
                    slots.get(upgrade.slot()).role(),
                    "the role of upgrade slot " + upgrade.name());
        }
    }

    @Test
    void hoppersFillTheInputsAndEmptyTheOutputs() {
        List<SlotEntry> slots = DEFINITION.layout().slots();
        List<Integer> fill =
                List.of(
                        SequencerMachine.SLOT_STORAGE,
                        SequencerMachine.SLOT_DNA_INPUT,
                        SequencerMachine.SLOT_WATER,
                        SequencerMachine.SLOT_BONE_MATTER,
                        SequencerMachine.SLOT_SUGAR,
                        SequencerMachine.SLOT_PLANT_MATTER,
                        SequencerMachine.SLOT_EMBRYO_INPUT);
        // The water slot gives out its empty bucket.
        List<Integer> empty =
                List.of(
                        SequencerMachine.SLOT_EMPTY_VIAL_OUTPUT,
                        SequencerMachine.SLOT_WATER,
                        SequencerMachine.SLOT_SYNTHESIS_OUTPUT);

        for (SlotEntry slot : slots) {
            boolean fills = fill.contains(slot.index());
            boolean empties = empty.contains(slot.index());
            assertEquals(fills, slot.outsideInsert(), "outside insert of slot " + slot.index());
            assertEquals(empties, slot.outsideExtract(), "outside extract of slot " + slot.index());
        }
        assertTrue(slots.get(SequencerMachine.SLOT_EMPTY_VIAL_OUTPUT).role().extractOnly());
        assertTrue(slots.get(SequencerMachine.SLOT_SYNTHESIS_OUTPUT).role().extractOnly());
    }

    /** A hopper brings a water bucket and takes the empty one, on every face. */
    @Test
    void theWaterSlotIsOpenBothWaysForAHopper() {
        SlotEntry water = DEFINITION.layout().slots().get(SequencerMachine.SLOT_WATER);

        assertTrue(water.outsideInsert(), "a hopper cannot fill the water slot");
        assertTrue(water.outsideExtract(), "a hopper cannot empty the water slot");
        assertEquals(SlotEntry.ALL_SIDES, water.sideMask(), "the open faces of the water slot");
        assertEquals(SlotRole.FLUID, water.role(), "the role of the water slot");
        assertFalse(water.role().extractOnly(), "a player cannot fill the water slot");
    }

    /**
     * The outline of the whole Sequencer stays cheap to draw (F1.4b Task 16), as the Processor's
     * does ({@code ProcessorMachineTest}): vanilla walks every point of the outlined shape's grid
     * in each frame while the crosshair is on the machine, and each cell's shape is the whole
     * machine.
     */
    @Test
    void theOutlineGridStaysWithinItsBudget() {
        VoxelShape shape = wholeMachine();
        int x = shape.getCoords(Direction.Axis.X).size();
        int y = shape.getCoords(Direction.Axis.Y).size();
        int z = shape.getCoords(Direction.Axis.Z).size();
        int points = x * y * z;
        assertTrue(
                points <= MAX_GRID_POINTS,
                String.format(
                        Locale.ROOT,
                        "the outline grid is %d x %d x %d = %d points, more than %d",
                        x,
                        y,
                        z,
                        points,
                        MAX_GRID_POINTS));
    }

    /** Two planes closer than a tenth of a pixel draw as one line, so they only add cost. */
    @Test
    void noTwoOutlinePlanesAreCloserThanATenthOfAPixel() {
        VoxelShape shape = wholeMachine();
        for (Direction.Axis axis : Direction.Axis.values()) {
            DoubleList coords = shape.getCoords(axis);
            for (int i = 1; i < coords.size(); i++) {
                double gap = coords.getDouble(i) - coords.getDouble(i - 1);
                assertTrue(
                        gap >= TENTH_PIXEL,
                        String.format(
                                Locale.ROOT,
                                "the %s planes %s and %s are %.3f px apart",
                                axis,
                                coords.getDouble(i - 1),
                                coords.getDouble(i),
                                gap * 16.0));
            }
        }
    }

    private static VoxelShape wholeMachine() {
        return new MachineShapes(DEFINITION)
                .cellShape(DEFINITION.fullPartsMask(), Direction.NORTH, 0);
    }

    private static void assertPart(MachinePart part, String name, String bone) {
        assertEquals(name, part.name(), "the part's name");
        assertEquals(bone, part.bone(), "the bone of part " + name);
    }
}
