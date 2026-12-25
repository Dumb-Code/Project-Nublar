package net.dumbcode.projectnublar.data;

import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;
import net.dumbcode.projectnublar.RepositoryFiles;
import org.junit.jupiter.api.Test;

/** The generated relocation tag must protect masters, part cells and generators (audit 456). */
final class RelocationTagFileTest {
    @Test
    void theTagNamesEachMachineAndGenerator() throws IOException {
        Path tag =
                RepositoryFiles.resolve(
                        Path.of(
                                "common/src/generated/resources/data/c/tags/block/"
                                        + "relocation_not_supported.json"));
        assertTrue(Files.isRegularFile(tag), "Missing generated tag " + tag);
        var values = JsonParser.parseString(Files.readString(tag)).getAsJsonObject();
        Set<String> blocks = new HashSet<>();
        for (var entry : values.getAsJsonArray("values")) {
            blocks.add(entry.getAsString());
        }
        for (String machine :
                Set.of("processor", "sequencer", "egg_printer", "incubator", "gametest_machine")) {
            assertTrue(blocks.contains("projectnublar:" + machine), machine);
            assertTrue(blocks.contains("projectnublar:" + machine + "_part"), machine + "_part");
        }
        for (String generator :
                Set.of("basic_generator", "creative_generator", "advanced_generator")) {
            assertTrue(blocks.contains("projectnublar:" + generator), generator);
        }
    }
}
