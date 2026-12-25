package net.dumbcode.projectnublar.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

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

/** The shipped crafting recipes for the Basic Generator, Advanced Generator and Power Cable. */
class PowerRecipesTest {
    private static final String FOLDER = "/data/projectnublar/recipe/";
    private static final String IRON = "#c:ingots/iron";
    private static final String COPPER = "#c:ingots/copper";
    private static final String REDSTONE = "#c:dusts/redstone";
    private static final String FURNACE = "minecraft:furnace";

    private static final List<ShapedRow> SHAPED_ROWS =
            List.of(
                    new ShapedRow(
                            "basic_generator",
                            List.of("III", "CFC", "IRI"),
                            Map.of("I", IRON, "C", COPPER, "R", REDSTONE, "F", FURNACE),
                            1),
                    new ShapedRow(
                            "advanced_generator",
                            List.of("OOO", "BXB", "III"),
                            Map.of(
                                    "O", "#c:ingots/gold",
                                    "B", "projectnublar:basic_generator",
                                    "X", "#c:storage_blocks/redstone",
                                    "I", IRON),
                            1),
                    new ShapedRow(
                            "power_cable",
                            List.of("CCC", "RRR", "CCC"),
                            Map.of("C", COPPER, "R", REDSTONE),
                            16));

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
                            .map(element -> element.getAsString())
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
        InputStream stream = PowerRecipesTest.class.getResourceAsStream(path);
        assertNotNull(stream, path + " is missing from the test classpath");
        try (Reader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(reader).getAsJsonObject();
        }
    }

    private record ShapedRow(
            String id, List<String> pattern, Map<String, String> ingredients, int count) {}
}
