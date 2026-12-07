package net.dumbcode.projectnublar.client.processor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.block.entity.ProcessorBlockEntity;
import net.dumbcode.projectnublar.block.entity.ProcessorMachine;
import net.dumbcode.projectnublar.client.processor.ProcessorScreenPlaces.InputPlace;
import net.dumbcode.projectnublar.machine.layout.SlotEntry;
import net.dumbcode.projectnublar.processor.rule.ProcessorStatus.Kind;
import org.junit.jupiter.api.Test;

class ProcessorScreenPlacesTest {
    @Test
    void eachNextInputHasItsSlotAndItsLabel() {
        TestBootstrap.ensure();
        assertPlace(Kind.INSERT_FILTER, ProcessorBlockEntity.SLOT_FILTER, 43, 23, false);
        assertPlace(Kind.ADD_WATER, ProcessorBlockEntity.SLOT_WATER, 43, 44, false);
        assertPlace(Kind.INSERT_TEST_TUBE, ProcessorBlockEntity.SLOT_TEST_TUBE, 145, 62, true);
        assertPlace(Kind.INSERT_FOSSIL, ProcessorBlockEntity.SLOT_INPUT, 101, 23, false);
    }

    private static void assertPlace(
            Kind kind, int slotIndex, int labelX, int labelY, boolean centred) {
        SlotEntry slot = ProcessorMachine.LAYOUT.slots().get(slotIndex);
        assertEquals(
                new InputPlace(slot.x(), slot.y(), labelX, labelY, centred),
                ProcessorScreenPlaces.nextInput(kind));
    }

    @Test
    void processingAndDoneHaveNoNextInputPlace() {
        assertNull(ProcessorScreenPlaces.nextInput(Kind.PROCESSING));
        assertNull(ProcessorScreenPlaces.nextInput(Kind.DONE));
    }

    @Test
    void theChipAndTheMessageSitWhereTheMockUpPutsThem() {
        assertEquals(171, ProcessorScreenPlaces.CHIP_RIGHT);
        assertEquals(3, ProcessorScreenPlaces.CHIP_TOP);
        assertEquals(88, ProcessorScreenPlaces.MESSAGE_CENTRE);
        assertEquals(126, ProcessorScreenPlaces.MESSAGE_TOP);
    }
}
