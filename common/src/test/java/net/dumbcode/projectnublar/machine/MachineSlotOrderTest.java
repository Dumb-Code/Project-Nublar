package net.dumbcode.projectnublar.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.block.entity.EggPrinterMachine;
import net.dumbcode.projectnublar.block.entity.IncubatorMachine;
import net.dumbcode.projectnublar.block.entity.ProcessorMachine;
import net.dumbcode.projectnublar.block.entity.SequencerMachine;
import net.dumbcode.projectnublar.machine.layout.MachineLayout;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** A saved slot must still hold the same kind of item after an update. */
class MachineSlotOrderTest {
    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @Test
    void theSlotOrderOfEachMachineBeginsWithTheSavedList() throws IOException {
        String path = "/saves/v1/machine_slots.json";
        JsonObject saved;
        try (var stream = MachineSlotOrderTest.class.getResourceAsStream(path)) {
            assertNotNull(stream, path);
            String json = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
            saved = JsonParser.parseString(json).getAsJsonObject();
        }

        List<MachineLayout> layouts =
                List.of(
                        ProcessorMachine.LAYOUT,
                        SequencerMachine.LAYOUT,
                        EggPrinterMachine.LAYOUT,
                        IncubatorMachine.LAYOUT);
        assertEquals(layouts.size(), saved.size());
        for (MachineLayout layout : layouts) {
            var ids = saved.getAsJsonArray(layout.name());
            assertNotNull(ids, layout.name());
            assertTrue(layout.slots().size() >= ids.size(), layout.name());
            for (int i = 0; i < ids.size(); i++) {
                assertEquals(
                        ids.get(i).getAsString(),
                        layout.slots().get(i).id(),
                        layout.name() + " slot " + i);
            }
        }
    }
}
