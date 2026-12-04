package net.dumbcode.projectnublar.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ProcessorGeoBonesTest {
    private static final String MODEL =
            "/assets/projectnublar/geckolib/models/block/processor.geo.json";
    private static final String ORIGINAL_CUBES_SHA256 =
            "6421f915593ebcbacc80d95195898e0434d328db1fb4a10d17cf3c185cf9b75a";
    private final Map<String, JsonObject> bones = new HashMap<>();
    private JsonObject description;

    @BeforeEach
    void loadModel() throws IOException {
        try (var stream = getClass().getResourceAsStream(MODEL)) {
            assertNotNull(stream, MODEL);
            JsonObject geometry =
                    JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8))
                            .getAsJsonObject()
                            .getAsJsonArray("minecraft:geometry")
                            .get(0)
                            .getAsJsonObject();
            description = geometry.getAsJsonObject("description");
            for (JsonElement element : geometry.getAsJsonArray("bones")) {
                JsonObject bone = element.getAsJsonObject();
                bones.put(bone.get("name").getAsString(), bone);
            }
        }
    }

    private static JsonArray cubes(JsonObject bone) {
        return bone.has("cubes") ? bone.getAsJsonArray("cubes") : new JsonArray();
    }

    @Test
    void theRootHoldsNoCube() {
        JsonObject root = bones.get("FossilProcessor");
        assertNotNull(root, "FossilProcessor");
        assertEquals(0, cubes(root).size());
    }

    @Test
    void eachPartHasItsBone() {
        for (var part : Map.of("base", 8, "body", 12, "lid", 1, "tanks", 0).entrySet()) {
            JsonObject bone = bones.get(part.getKey());
            assertNotNull(bone, part.getKey());
            assertEquals("FossilProcessor", bone.get("parent").getAsString());
            assertEquals(JsonParser.parseString("[0,0,0]"), bone.get("pivot"));
            assertFalse(bone.has("rotation"));
            assertEquals(part.getValue().intValue(), cubes(bone).size(), part.getKey());
            for (JsonElement cube : cubes(bone)) {
                double y = cube.getAsJsonObject().getAsJsonArray("origin").get(1).getAsDouble();
                String expectedPart = y < 12 ? "base" : y < 41 ? "body" : "lid";
                assertEquals(expectedPart, part.getKey(), cube::toString);
            }
        }
        Set<String> tankChildren = new HashSet<>();
        for (var entry : bones.entrySet()) {
            JsonElement parent = entry.getValue().get("parent");
            if (parent != null && parent.getAsString().equals("tanks")) {
                tankChildren.add(entry.getKey());
            }
        }
        assertEquals(
                Set.of("base_tanks", "iron_tanks", "gold_tanks", "diamond_tanks"), tankChildren);
    }

    @Test
    void thePortsHangOnTheBase() {
        for (String port : List.of("water_port", "power_port")) {
            JsonObject bone = bones.get(port);
            assertNotNull(bone, port);
            assertEquals("base", bone.get("parent").getAsString(), port);
        }
    }

    @Test
    void theCubesAreUnchanged() throws NoSuchAlgorithmException {
        List<String> sortedCubes = new ArrayList<>();
        for (JsonObject bone : bones.values()) {
            for (JsonElement cube : cubes(bone)) {
                sortedCubes.add(withSortedKeys(cube).toString());
            }
        }
        assertEquals(38, sortedCubes.size());
        sortedCubes.sort(null);
        String compactJson = "[" + String.join(",", sortedCubes) + "]";
        byte[] hash =
                MessageDigest.getInstance("SHA-256")
                        .digest(compactJson.getBytes(StandardCharsets.UTF_8));
        assertEquals(ORIGINAL_CUBES_SHA256, HexFormat.of().formatHex(hash));
    }

    private static JsonElement withSortedKeys(JsonElement value) {
        if (value.isJsonObject()) {
            JsonObject sorted = new JsonObject();
            new TreeMap<>(value.getAsJsonObject().asMap())
                    .forEach((key, child) -> sorted.add(key, withSortedKeys(child)));
            return sorted;
        }
        if (value.isJsonArray()) {
            JsonArray array = new JsonArray();
            for (JsonElement child : value.getAsJsonArray()) {
                array.add(withSortedKeys(child));
            }
            return array;
        }
        return value;
    }

    @Test
    void theVisibleBoundsAreUnchanged() {
        assertEquals(JsonParser.parseString("4"), description.get("visible_bounds_width"));
        assertEquals(JsonParser.parseString("4.5"), description.get("visible_bounds_height"));
        assertEquals(
                JsonParser.parseString("[0,1.75,0]"), description.get("visible_bounds_offset"));
    }
}
