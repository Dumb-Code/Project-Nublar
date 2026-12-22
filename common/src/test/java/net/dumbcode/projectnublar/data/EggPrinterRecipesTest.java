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

/** The shipped crafting recipes for the Egg Printer parts and cracked egg. */
class EggPrinterRecipesTest {
    private static final String FOLDER = "/data/projectnublar/recipe/";
    private static final String IRON = "#c:ingots/iron";
    private static final String GOLD = "#c:ingots/gold";
    private static final String REDSTONE = "#c:dusts/redstone";
    private static final String GLASS_PANE = "#c:glass_panes/colorless";
    private static final String QUARTZ_SLAB = "minecraft:quartz_slab";

    private static final List<ShapedRow> SHAPED_ROWS =
            List.of(
                    new ShapedRow(
                            "egg_printer_base",
                            List.of("IXI", "UUU"),
                            Map.of("I", IRON, "X", "minecraft:dropper", "U", QUARTZ_SLAB)),
                    new ShapedRow(
                            "egg_printer_needle",
                            List.of("O", "R", "I"),
                            Map.of("O", GOLD, "R", REDSTONE, "I", IRON)),
                    new ShapedRow(
                            "egg_printer_platform",
                            List.of("UUU", "IPI"),
                            Map.of("U", QUARTZ_SLAB, "I", IRON, "P", "minecraft:piston")),
                    new ShapedRow(
                            "egg_printer_body",
                            List.of("QQQ", "U U", "IRI"),
                            Map.of("Q", GLASS_PANE, "U", QUARTZ_SLAB, "I", IRON, "R", REDSTONE)));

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
            assertEquals(1, count, row.id() + " count");
        }
    }

    @Test
    void theCrackedEggGivesThreeBoneMeal() throws IOException {
        JsonObject recipe = recipe("bone_meal_from_cracked_artificial_egg");
        assertEquals("minecraft:crafting_shapeless", recipe.get("type").getAsString());
        assertEquals(
                List.of("projectnublar:cracked_artificial_egg"),
                recipe.getAsJsonArray("ingredients").asList().stream()
                        .map(JsonElement::getAsString)
                        .toList());

        JsonObject result = recipe.getAsJsonObject("result");
        assertEquals("minecraft:bone_meal", result.get("id").getAsString());
        assertEquals(3, result.get("count").getAsInt());
    }

    private static JsonObject recipe(String id) throws IOException {
        String path = FOLDER + id + ".json";
        InputStream stream = EggPrinterRecipesTest.class.getResourceAsStream(path);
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
