package net.dumbcode.projectnublar.block.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.machine.MachineDefinition;
import net.dumbcode.projectnublar.machine.MachinePart;
import net.dumbcode.projectnublar.machine.UpgradeKind;
import net.dumbcode.projectnublar.machine.UpgradeSlot;
import net.dumbcode.projectnublar.machine.layout.SlotEntry;
import net.dumbcode.projectnublar.machine.layout.SlotRole;
import net.dumbcode.projectnublar.machine.rule.MachineIssue;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The Sequencer's framework definition: footprint, parts and their order, slots and upgrades. */
class SequencerMachineTest {
    private static final MachineDefinition DEFINITION = SequencerMachine.DEFINITION;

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
                        SequencerMachine.SLOT_EMPTY_TUBE_INPUT);
        List<Integer> empty =
                List.of(
                        SequencerMachine.SLOT_EMPTY_VIAL_OUTPUT,
                        SequencerMachine.SLOT_DNA_TEST_TUBE_OUTPUT);

        for (SlotEntry slot : slots) {
            boolean fills = fill.contains(slot.index());
            boolean empties = empty.contains(slot.index());
            assertEquals(fills, slot.outsideInsert(), "outside insert of slot " + slot.index());
            assertEquals(empties, slot.outsideExtract(), "outside extract of slot " + slot.index());
        }
        assertTrue(slots.get(SequencerMachine.SLOT_EMPTY_VIAL_OUTPUT).role().extractOnly());
        assertTrue(slots.get(SequencerMachine.SLOT_DNA_TEST_TUBE_OUTPUT).role().extractOnly());
    }

    private static void assertPart(MachinePart part, String name, String bone) {
        assertEquals(name, part.name(), "the part's name");
        assertEquals(bone, part.bone(), "the bone of part " + name);
    }
}
