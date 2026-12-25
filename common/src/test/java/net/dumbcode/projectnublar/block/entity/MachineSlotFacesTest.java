package net.dumbcode.projectnublar.block.entity;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.machine.MachineDefinition;
import net.dumbcode.projectnublar.machine.layout.SlotEntry;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * Checks what the item lookup with no face of both loaders ({@code MachineItemLookup}) relies on:
 * it answers as one face, so all faces of a machine must have the same rules.
 */
class MachineSlotFacesTest {
    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @Test
    void eachSlotIsOpenOnEveryFaceOrOnNone() {
        List<MachineDefinition> machines =
                List.of(
                        ProcessorMachine.DEFINITION,
                        SequencerMachine.DEFINITION,
                        EggPrinterMachine.DEFINITION,
                        IncubatorMachine.DEFINITION);
        for (MachineDefinition machine : machines) {
            for (SlotEntry slot : machine.layout().slots()) {
                assertTrue(
                        slot.sideMask() == 0 || slot.sideMask() == SlotEntry.ALL_SIDES,
                        machine.name() + " slot " + slot.index() + " is open on some faces only");
            }
        }
    }
}
