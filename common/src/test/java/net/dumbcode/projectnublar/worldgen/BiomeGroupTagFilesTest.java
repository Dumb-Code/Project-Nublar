package net.dumbcode.projectnublar.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.dumbcode.projectnublar.RepositoryFiles;
import org.junit.jupiter.api.Test;

class BiomeGroupTagFilesTest {
    private static final Map<String, String> COMMON_TAGS = Map.of(
            "desert", "is_desert", "badlands", "is_badlands", "plains", "is_plains",
            "forest", "is_forest", "taiga", "is_taiga", "hills", "is_hill",
            "swamp", "is_swamp", "river", "is_river", "none", "is_snowy");

    @Test
    void onlyDripstoneAndLushCavesGiveCaveFossils() throws IOException {
        var caves = entries("caves");
        assertEquals(2, caves.size(), caves.toString());
        assertTrue(caves.contains(new JsonPrimitive("minecraft:dripstone_caves")));
        assertTrue(caves.contains(new JsonPrimitive("minecraft:lush_caves")));
    }

    @Test
    void everyGroupHasARequiredBiome() throws IOException {
        for (String name : COMMON_TAGS.keySet()) {
            assertTrue(entries(name).asList().stream().anyMatch(entry -> entry.isJsonPrimitive()
                    && entry.getAsString().startsWith("minecraft:")), name);
        }
    }

    @Test
    void everyCommonTagIsOptional() throws IOException {
        for (var group : COMMON_TAGS.entrySet()) {
            List<String> commonTags = new ArrayList<>();
            for (JsonElement entry : entries(group.getKey())) {
                if (entry.isJsonPrimitive()) {
                    assertFalse(entry.getAsString().startsWith("#c:"), entry.toString());
                } else {
                    JsonObject object = entry.getAsJsonObject();
                    String id = object.get("id").getAsString();
                    if (id.startsWith("#c:")) {
                        assertEquals(new JsonPrimitive(false), object.get("required"), id);
                        commonTags.add(id);
                    }
                }
            }
            assertEquals(List.of("#c:" + group.getValue()), commonTags, group.getKey());
        }
    }

    private static JsonArray entries(String name) throws IOException {
        Path directory = RepositoryFiles.resolve(Path.of("common/src/generated/resources",
                "data/projectnublar/tags/worldgen/biome/fossil_group"));
        return JsonParser.parseString(Files.readString(directory.resolve(name + ".json")))
                .getAsJsonObject().getAsJsonArray("values");
    }
}
