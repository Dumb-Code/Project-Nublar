package net.dumbcode.projectnublar.api.fossil;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import net.dumbcode.projectnublar.RepositoryFiles;
import org.junit.jupiter.api.Test;

class BiomeGroupTest {
    @Test
    void nineGroupsWithTheSpeciesFileNames() {
        assertEquals(List.of("desert", "badlands", "plains", "forest", "taiga", "hills",
                        "swamp", "river", "caves"),
                Arrays.stream(BiomeGroup.values()).map(BiomeGroup::getSerializedName).toList());
        for (BiomeGroup group : BiomeGroup.values()) {
            String name = group.getSerializedName();
            assertSame(group, BiomeGroup.byName(name));
            assertEquals("projectnublar:fossil_group/" + name, group.tag().location().toString());
        }
        assertNull(BiomeGroup.byName("none"));
    }

    @Test
    void byNameReadsEveryShippedSpeciesKey() throws IOException {
        Path directory = RepositoryFiles.resolve(Path.of(
                "common/src/main/resources/data/projectnublar/species"));
        for (String species : List.of("brachiosaurus", "dilophosaurus", "gallimimus",
                "parasaurolophus", "triceratops", "tyrannosaurus_rex", "velociraptor")) {
            String json = Files.readString(directory.resolve(species + ".json"));
            var biomes = JsonParser.parseString(json).getAsJsonObject()
                    .getAsJsonObject("fossil").getAsJsonObject("biomes");
            for (String name : biomes.keySet()) {
                assertNotNull(BiomeGroup.byName(name), species + ": " + name);
            }
        }
    }
}
