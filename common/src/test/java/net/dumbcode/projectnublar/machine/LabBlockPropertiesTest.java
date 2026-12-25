package net.dumbcode.projectnublar.machine;

import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import net.dumbcode.projectnublar.RepositoryFiles;
import org.junit.jupiter.api.Test;

/** Checks the generated tag without starting a loader. */
final class LabBlockPropertiesTest {
    @Test
    void theLabBlocksAreInThePickaxeTag() throws IOException {
        Path tag =
                RepositoryFiles.resolve(
                        Path.of(
                                "common/src/generated/resources/data/minecraft",
                                "tags/block/mineable/pickaxe.json"));
        var values =
                JsonParser.parseString(Files.readString(tag))
                        .getAsJsonObject()
                        .getAsJsonArray("values");
        for (String name :
                List.of(
                        "processor",
                        "processor_part",
                        "sequencer",
                        "sequencer_part",
                        "egg_printer",
                        "egg_printer_part",
                        "incubator",
                        "incubator_part",
                        "basic_generator",
                        "creative_generator",
                        "advanced_generator",
                        "power_cable",
                        "gold_power_cable")) {
            String id = "projectnublar:" + name;
            assertTrue(
                    values.contains(new JsonPrimitive(id)), "Missing from the pickaxe tag: " + id);
        }
    }
}
