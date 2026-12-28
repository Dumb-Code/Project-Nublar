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

/** The shipped crafting recipes of the Wrench and the parts of the Jeep and the truck. */
class VehicleRecipesTest {
    private static final String FOLDER = "/data/projectnublar/recipe/";
    private static final String IRON = "#c:ingots/iron";
    private static final String IRON_BLOCK = "#c:storage_blocks/iron";
    private static final String COPPER = "#c:ingots/copper";
    private static final String GLASS_PANE = "#c:glass_panes/colorless";
    private static final String TRAPDOOR = "minecraft:iron_trapdoor";

    private static final List<ShapedRow> SHAPED_ROWS =
            List.of(
                    new ShapedRow(
                            "wrench", List.of(" I ", " CI", "I  "), Map.of("I", IRON, "C", COPPER)),
                    new ShapedRow(
                            "vehicle_seats",
                            List.of("H H", "HHH"),
                            Map.of("H", "minecraft:leather")),
                    new ShapedRow(
                            "jeep_body",
                            List.of("IQI", "ITI", "I I"),
                            Map.of("I", IRON, "Q", GLASS_PANE, "T", TRAPDOOR)),
                    new ShapedRow(
                            "truck_chassis",
                            List.of("IBI", "TBT"),
                            Map.of("I", IRON, "B", IRON_BLOCK, "T", TRAPDOOR)),
                    new ShapedRow(
                            "truck_cab", List.of("III", "IQI"), Map.of("I", IRON, "Q", GLASS_PANE)),
                    new ShapedRow(
                            "jeep_door", List.of("II", "IQ"), Map.of("I", IRON, "Q", GLASS_PANE)),
                    new ShapedRow(
                            "truck_door",
                            List.of("III", "IQ "),
                            Map.of("I", IRON, "Q", GLASS_PANE)),
                    new ShapedRow(
                            "truck_deck",
                            List.of("III", " J "),
                            Map.of("I", IRON, "J", "minecraft:chest")));

    @Test
    void everyShapedRowHasItsFile() throws IOException {
        for (ShapedRow row : SHAPED_ROWS) {
            JsonObject recipe = recipe(row.id());
            assertEquals(
                    "minecraft:crafting_shaped",
                    recipe.get("type").getAsString(),
                    row.id() + " recipe type");
            assertEquals(row.pattern(), texts(recipe, "pattern"), row.id() + " pattern");

            JsonObject key = new JsonObject();
            row.ingredients().forEach(key::addProperty);
            assertEquals(key, recipe.getAsJsonObject("key"), row.id() + " ingredients");
            checkResult(recipe, row.id(), 1);
        }
    }

    @Test
    void aSlimeBlockAndAnIronIngotGiveFourWheels() throws IOException {
        JsonObject recipe = recipe("vehicle_wheel");
        assertEquals("minecraft:crafting_shapeless", recipe.get("type").getAsString());
        assertEquals(List.of("minecraft:slime_block", IRON), texts(recipe, "ingredients"));
        checkResult(recipe, "vehicle_wheel", 4);
    }

    private static void checkResult(JsonObject recipe, String id, int expectedCount) {
        JsonObject result = recipe.getAsJsonObject("result");
        assertEquals("projectnublar:" + id, result.get("id").getAsString(), id + " result");
        int count = result.has("count") ? result.get("count").getAsInt() : 1;
        assertEquals(expectedCount, count, id + " count");
    }

    private static List<String> texts(JsonObject recipe, String member) {
        return recipe.getAsJsonArray(member).asList().stream()
                .map(JsonElement::getAsString)
                .toList();
    }

    private static JsonObject recipe(String id) throws IOException {
        String path = FOLDER + id + ".json";
        InputStream stream = VehicleRecipesTest.class.getResourceAsStream(path);
        assertNotNull(stream, path + " is missing from the test classpath");
        try (Reader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(reader).getAsJsonObject();
        }
    }

    private record ShapedRow(String id, List<String> pattern, Map<String, String> ingredients) {
        private ShapedRow {
            pattern = List.copyOf(pattern);
            ingredients = Map.copyOf(ingredients);
        }
    }
}
