package net.dumbcode.projectnublar.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** The shipped crafting recipes for the Fossil Processor parts, filters, and test tube. */
class ProcessorRecipesTest {
    private static final String FOLDER = "/data/projectnublar/recipe/";
    private static final String IRON = "#c:ingots/iron";
    private static final String GOLD = "#c:ingots/gold";
    private static final String DIAMOND = "#c:gems/diamond";
    private static final String REDSTONE = "#c:dusts/redstone";
    private static final String GLASS = "#c:glass_blocks/colorless";
    private static final String IRON_BARS = "minecraft:iron_bars";

    private static final List<ShapedRow> SHAPED_ROWS =
            List.of(
                    new ShapedRow(
                            "processor_base",
                            List.of("IBI", "UUU"),
                            Map.of(
                                    "I",
                                    IRON,
                                    "B",
                                    "minecraft:bucket",
                                    "U",
                                    "minecraft:quartz_slab"),
                            1),
                    new ShapedRow(
                            "processor_body",
                            List.of(" O ", "IGI", "IRI"),
                            Map.of(
                                    "O",
                                    GOLD,
                                    "I",
                                    IRON,
                                    "G",
                                    "minecraft:grindstone",
                                    "R",
                                    REDSTONE),
                            1),
                    new ShapedRow("processor_lid", List.of(" I ", "III"), Map.of("I", IRON), 1),
                    new ShapedRow(
                            "processor_tanks",
                            List.of("LIL", "L L", "LIL"),
                            Map.of("L", GLASS, "I", IRON),
                            1),
                    new ShapedRow(
                            "iron_filter",
                            List.of(" I ", "IXI", " I "),
                            Map.of("I", IRON, "X", IRON_BARS),
                            1),
                    new ShapedRow(
                            "gold_filter",
                            List.of(" O ", "OXO", " O "),
                            Map.of("O", GOLD, "X", IRON_BARS),
                            1),
                    new ShapedRow(
                            "diamond_filter",
                            List.of(" D ", "OXO", " D "),
                            Map.of("D", DIAMOND, "O", GOLD, "X", IRON_BARS),
                            1),
                    new ShapedRow("test_tube", List.of("L", "L", "L"), Map.of("L", GLASS), 3));

    @Test
    void everyRowHasItsFile() throws IOException {
        for (ShapedRow row : SHAPED_ROWS) {
            JsonObject recipe = recipe(row.id());
            assertEquals(
                    "minecraft:crafting_shaped",
                    recipe.get("type").getAsString(),
                    row.id() + " recipe type");
            assertEquals(
                    row.pattern(),
                    recipe.getAsJsonArray("pattern").asList().stream()
                            .map(JsonElement::getAsString)
                            .toList(),
                    row.id() + " pattern");

            JsonObject key = new JsonObject();
            row.ingredients().forEach(key::addProperty);
            assertEquals(key, recipe.getAsJsonObject("key"), row.id() + " ingredients");

            JsonObject result = recipe.getAsJsonObject("result");
            assertEquals(
                    "projectnublar:" + row.id(),
                    result.get("id").getAsString(),
                    row.id() + " result");
            int count = result.has("count") ? result.get("count").getAsInt() : 1;
            assertEquals(row.count(), count, row.id() + " count");
        }
    }

    private static JsonObject recipe(String id) throws IOException {
        String path = FOLDER + id + ".json";
        InputStream stream = ProcessorRecipesTest.class.getResourceAsStream(path);
        assertNotNull(stream, path + " is missing from the test classpath");
        try (Reader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(reader).getAsJsonObject();
        }
    }

    private record ShapedRow(
            String id, List<String> pattern, Map<String, String> ingredients, int count) {}
}
