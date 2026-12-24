package net.dumbcode.projectnublar.data;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.TreeSet;
import net.dumbcode.projectnublar.RepositoryFiles;
import org.junit.jupiter.api.Test;

/**
 * Checks the generated common tag that keeps mods such as Carry On from lifting one cell of a
 * machine, which would lose the machine's parts (audit 456). Every block with a block entity is in
 * it; the ores are not.
 */
final class RelocationTagFileTest {
    private static final Path TAG =
            RepositoryFiles.resolve(
                    Path.of(
                            "common/src/generated/resources/data/c/tags/block/"
                                    + "relocation_not_supported.json"));

    @Test
    void theTagHoldsEveryBlockWithABlockEntity() throws IOException {
        Set<String> blocks = new TreeSet<>();
        for (JsonElement entry :
                JsonParser.parseString(Files.readString(TAG))
                        .getAsJsonObject()
                        .getAsJsonArray("values")) {
            blocks.add(entry.getAsString().replaceFirst("^projectnublar:", ""));
        }

        Set<String> expected =
                new TreeSet<>(
                        Set.of(
                                "basic_generator",
                                "carnivore_feeder_one",
                                "creative_generator",
                                "egg_printer",
                                "egg_printer_part",
                                "electric_fence",
                                "gold_power_cable",
                                "high_security_electric_fence_post",
                                "incubator",
                                "incubator_part",
                                "large_generator",
                                "low_security_electric_fence_post",
                                "power_cable",
                                "processor",
                                "processor_part",
                                "sequencer",
                                "sequencer_part"));
        assertEquals(expected, blocks, "run :neoforge:runData");
    }
}
